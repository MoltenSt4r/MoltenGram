package app.exteraless.feed;

import android.text.TextUtils;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ChatObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_feed;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 100% client-side backend-free data loader for Telegram 13.4.4's native NewsActivity.
 *
 * Replaces server-gated feed.* RPCs with standard open MTProto methods:
 * - Subscriptions (page 1): MessagesController dialogs + batched messages.getHistory
 * - For You (page 0): channels.getChannelRecommendations + batched messages.getHistory
 * - Search (page 2): messages.searchGlobal (broadcasts_only = true)
 */
public final class ClientNewsFeedLoader {

    private static final int MAX_SUBSCRIPTION_CHANNELS = 24;
    private static final int SUBSCRIPTION_CONCURRENCY = 4;
    private static final int FOR_YOU_BATCH_CHANNELS = 6;
    private static final int FOR_YOU_POSTS_PER_CHANNEL = 5;
    private static final int FOR_YOU_CONCURRENCY = 3;
    private static final int FOR_YOU_SEED_CHANNELS = 3;
    private static final long RECS_CACHE_TTL_MS = 6L * 60L * 60L * 1000L;

    private static final ForYouCache[] forYouCaches = new ForYouCache[UserConfig.MAX_ACCOUNT_COUNT];

    private static final class ForYouCache {
        final ArrayList<TLRPC.Chat> channels = new ArrayList<>();
        long loadedAt;
        int cursor;
        boolean loading;
    }

    private ClientNewsFeedLoader() {
    }

    private static ForYouCache getForYouCache(int account) {
        if (account < 0 || account >= forYouCaches.length) {
            return new ForYouCache();
        }
        synchronized (forYouCaches) {
            if (forYouCaches[account] == null) {
                forYouCaches[account] = new ForYouCache();
            }
            return forYouCaches[account];
        }
    }

    public static void invalidateForYouCache(int account) {
        if (account < 0 || account >= forYouCaches.length) {
            return;
        }
        synchronized (forYouCaches) {
            if (forYouCaches[account] != null) {
                forYouCaches[account].loadedAt = 0;
                forYouCaches[account].cursor = 0;
                forYouCaches[account].channels.clear();
            }
        }
    }

    private static final class SubscribedChannel {
        final long dialogId;
        final TLRPC.Chat chat;
        final int lastDate;

        SubscribedChannel(long dialogId, TLRPC.Chat chat, int lastDate) {
            this.dialogId = dialogId;
            this.chat = chat;
            this.lastDate = lastDate;
        }
    }

    private static ArrayList<SubscribedChannel> collectSubscribedChannels(int account, boolean respectFeedConfig) {
        MessagesController mc = MessagesController.getInstance(account);
        FeedConfig config = FeedConfig.getInstance(account);
        boolean includeArchived = !respectFeedConfig || config.getIncludeArchived();
        ArrayList<TLRPC.Dialog> dialogs = new ArrayList<>(mc.getAllDialogs());
        ArrayList<SubscribedChannel> result = new ArrayList<>();
        HashSet<Long> seen = new HashSet<>();
        for (int i = 0; i < dialogs.size(); i++) {
            TLRPC.Dialog d = dialogs.get(i);
            if (d == null || d.id >= 0) continue;
            if (!includeArchived && d.folder_id == 1) continue;
            if (respectFeedConfig && config.isHiddenFromAll(d.id)) continue;
            if (!seen.add(d.id)) continue;
            TLRPC.Chat chat = mc.getChat(-d.id);
            if (chat == null || !ChatObject.isChannelAndNotMegaGroup(chat) || ChatObject.isNotInChat(chat)) continue;
            result.add(new SubscribedChannel(d.id, chat, d.last_message_date));
        }
        Collections.sort(result, (a, b) -> Integer.compare(b.lastDate, a.lastDate));
        return result;
    }

    /**
     * Loads a chronological page of posts from the user's subscribed channels.
     */
    public static void loadSubscriptionsFeed(
            int account,
            TL_feed.FeedPosition offset,
            int limit,
            Utilities.Callback<TL_feed.TL_feedMessages> callback
    ) {
        ArrayList<SubscribedChannel> allChannels = collectSubscribedChannels(account, true);
        if (allChannels.isEmpty()) {
            TL_feed.TL_feedMessages empty = new TL_feed.TL_feedMessages();
            AndroidUtilities.runOnUIThread(() -> callback.run(empty));
            return;
        }

        int channelCount = Math.min(allChannels.size(), MAX_SUBSCRIPTION_CHANNELS);
        ArrayList<SubscribedChannel> targets = new ArrayList<>(allChannels.subList(0, channelCount));
        int perChannelLimit = Math.max(4, Math.min(12, (limit * 2) / Math.max(1, Math.min(channelCount, 12))));
        int offsetDate = offset != null ? offset.date : 0;

        MessagesController mc = MessagesController.getInstance(account);
        ConnectionsManager cm = ConnectionsManager.getInstance(account);

        final Object lock = new Object();
        final ArrayList<TLRPC.Message> collected = new ArrayList<>();
        final HashMap<Long, TLRPC.Chat> chatsMap = new HashMap<>();
        final HashMap<Long, TLRPC.User> usersMap = new HashMap<>();
        for (SubscribedChannel sc : targets) {
            chatsMap.put(sc.chat.id, sc.chat);
        }

        final AtomicInteger nextIndex = new AtomicInteger(0);
        final AtomicInteger completed = new AtomicInteger(0);
        final int total = targets.size();

        Runnable finish = () -> {
            HashSet<String> seenKeys = new HashSet<>();
            ArrayList<TLRPC.Message> filtered = new ArrayList<>();
            synchronized (lock) {
                for (int i = 0; i < collected.size(); i++) {
                    TLRPC.Message msg = collected.get(i);
                    if (msg == null || msg.id <= 0 || msg.peer_id == null) continue;
                    if (msg instanceof TLRPC.TL_messageService || msg instanceof TLRPC.TL_messageEmpty) continue;
                    if (offsetDate > 0 && msg.date >= offsetDate) continue;
                    String key = MessageObject.getDialogId(msg) + ":" + msg.id;
                    if (seenKeys.add(key)) {
                        filtered.add(msg);
                    }
                }
            }

            Collections.sort(filtered, (a, b) -> {
                int cmp = Integer.compare(b.date, a.date);
                if (cmp != 0) return cmp;
                return Integer.compare(b.id, a.id);
            });

            int targetSize = Math.max(limit, 30);
            ArrayList<TLRPC.Message> pageMessages = new ArrayList<>(Math.min(filtered.size(), targetSize + 10));
            long lastGroupedId = 0;
            for (int i = 0; i < filtered.size(); i++) {
                TLRPC.Message msg = filtered.get(i);
                if (pageMessages.size() >= targetSize) {
                    if (lastGroupedId != 0 && msg.grouped_id == lastGroupedId) {
                        pageMessages.add(msg);
                        continue;
                    }
                    break;
                }
                pageMessages.add(msg);
                lastGroupedId = msg.grouped_id;
            }

            TL_feed.TL_feedMessages result = new TL_feed.TL_feedMessages();
            result.messages.addAll(pageMessages);
            synchronized (lock) {
                result.chats.addAll(chatsMap.values());
                result.users.addAll(usersMap.values());
            }
            if (!pageMessages.isEmpty()) {
                TLRPC.Message first = pageMessages.get(0);
                result.max_position = new TL_feed.FeedPosition();
                result.max_position.date = first.date;
                result.max_position.peer = first.peer_id;
                result.max_position.id = first.id;

                TLRPC.Message last = pageMessages.get(pageMessages.size() - 1);
                result.min_position = new TL_feed.FeedPosition();
                result.min_position.date = last.date;
                result.min_position.peer = last.peer_id;
                result.min_position.id = last.id;
            }

            AndroidUtilities.runOnUIThread(() -> callback.run(result));
        };

        Runnable[] pump = new Runnable[1];
        pump[0] = () -> {
            int idx = nextIndex.getAndIncrement();
            if (idx >= total) {
                return;
            }
            SubscribedChannel sc = targets.get(idx);
            TLRPC.InputPeer inputPeer = mc.getInputPeer(sc.dialogId);
            if (inputPeer == null || inputPeer instanceof TLRPC.TL_inputPeerEmpty) {
                if (completed.incrementAndGet() == total) {
                    finish.run();
                } else {
                    pump[0].run();
                }
                return;
            }

            TLRPC.TL_messages_getHistory req = new TLRPC.TL_messages_getHistory();
            req.peer = inputPeer;
            req.offset_date = offsetDate;
            req.limit = perChannelLimit;
            cm.sendRequest(req, (response, error) -> {
                if (response instanceof TLRPC.messages_Messages) {
                    TLRPC.messages_Messages res = (TLRPC.messages_Messages) response;
                    synchronized (lock) {
                        if (res.messages != null) collected.addAll(res.messages);
                        if (res.chats != null) {
                            for (TLRPC.Chat c : res.chats) chatsMap.put(c.id, c);
                        }
                        if (res.users != null) {
                            for (TLRPC.User u : res.users) usersMap.put(u.id, u);
                        }
                    }
                }
                if (completed.incrementAndGet() == total) {
                    finish.run();
                } else {
                    pump[0].run();
                }
            });
        };

        int initialWorkers = Math.min(SUBSCRIPTION_CONCURRENCY, total);
        for (int i = 0; i < initialWorkers; i++) {
            pump[0].run();
        }
    }

    /**
     * Loads a page of recommended posts from similar/recommended public channels.
     */
    public static void loadForYouFeed(
            int account,
            boolean refresh,
            int limit,
            Utilities.Callback<TL_feed.ForYouFeed> callback
    ) {
        ForYouCache cache = getForYouCache(account);
        long now = System.currentTimeMillis();
        boolean cacheValid = !cache.channels.isEmpty() && (now - cache.loadedAt) < RECS_CACHE_TTL_MS;

        if (cacheValid) {
            if (refresh) {
                cache.cursor = 0;
                Collections.shuffle(cache.channels, Utilities.random);
            }
            fetchForYouBatch(account, cache, callback);
            return;
        }

        // Fetch fresh recommended channels using channels.getChannelRecommendations
        ArrayList<SubscribedChannel> subscribed = collectSubscribedChannels(account, false);
        HashSet<Long> subscribedChatIds = new HashSet<>();
        ArrayList<TLRPC.Chat> seeds = new ArrayList<>();
        for (int i = 0; i < subscribed.size(); i++) {
            TLRPC.Chat c = subscribed.get(i).chat;
            subscribedChatIds.add(c.id);
            if (seeds.size() < FOR_YOU_SEED_CHANNELS && c.access_hash != 0) {
                seeds.add(c);
            }
        }

        ConnectionsManager cm = ConnectionsManager.getInstance(account);
        MessagesController mc = MessagesController.getInstance(account);

        int totalReqs = 1 + seeds.size();
        final AtomicInteger done = new AtomicInteger(0);
        final Object lock = new Object();
        final LinkedHashMap<Long, TLRPC.Chat> recMap = new LinkedHashMap<>();

        Runnable onAllRecsDone = () -> {
            ArrayList<TLRPC.Chat> recList = new ArrayList<>(recMap.values());
            Collections.shuffle(recList, Utilities.random);
            if (!recList.isEmpty()) {
                mc.putChats(recList, false);
            }
            synchronized (cache) {
                cache.channels.clear();
                cache.channels.addAll(recList);
                cache.loadedAt = System.currentTimeMillis();
                cache.cursor = 0;
            }
            fetchForYouBatch(account, cache, callback);
        };

        // 1. General recommendations for current user (channel == null)
        TLRPC.TL_channels_getChannelRecommendations generalReq = new TLRPC.TL_channels_getChannelRecommendations();
        generalReq.flags = 0;
        cm.sendRequest(generalReq, (response, error) -> {
            if (response instanceof TLRPC.messages_Chats) {
                TLRPC.messages_Chats res = (TLRPC.messages_Chats) response;
                synchronized (lock) {
                    if (res.chats != null) {
                        for (TLRPC.Chat c : res.chats) {
                            if (c != null && !subscribedChatIds.contains(c.id)
                                    && ChatObject.isChannelAndNotMegaGroup(c) && c.access_hash != 0) {
                                recMap.put(c.id, c);
                            }
                        }
                    }
                }
            }
            if (done.incrementAndGet() == totalReqs) {
                onAllRecsDone.run();
            }
        });

        // 2. Seed recommendations based on user's most active channels
        for (int i = 0; i < seeds.size(); i++) {
            TLRPC.Chat seed = seeds.get(i);
            TLRPC.TL_channels_getChannelRecommendations seedReq = new TLRPC.TL_channels_getChannelRecommendations();
            seedReq.flags = 1;
            TLRPC.TL_inputChannel inputChannel = new TLRPC.TL_inputChannel();
            inputChannel.channel_id = seed.id;
            inputChannel.access_hash = seed.access_hash;
            seedReq.channel = inputChannel;
            cm.sendRequest(seedReq, (response, error) -> {
                if (response instanceof TLRPC.messages_Chats) {
                    TLRPC.messages_Chats res = (TLRPC.messages_Chats) response;
                    synchronized (lock) {
                        if (res.chats != null) {
                            for (TLRPC.Chat c : res.chats) {
                                if (c != null && !subscribedChatIds.contains(c.id)
                                        && ChatObject.isChannelAndNotMegaGroup(c) && c.access_hash != 0) {
                                    recMap.put(c.id, c);
                                }
                            }
                        }
                    }
                }
                if (done.incrementAndGet() == totalReqs) {
                    onAllRecsDone.run();
                }
            });
        }
    }

    private static void fetchForYouBatch(
            int account,
            ForYouCache cache,
            Utilities.Callback<TL_feed.ForYouFeed> callback
    ) {
        ArrayList<TLRPC.Chat> batch = new ArrayList<>();
        synchronized (cache) {
            int start = cache.cursor;
            int end = Math.min(cache.channels.size(), start + FOR_YOU_BATCH_CHANNELS);
            for (int i = start; i < end; i++) {
                batch.add(cache.channels.get(i));
            }
            cache.cursor = end;
        }

        if (batch.isEmpty()) {
            TL_feed.ForYouFeed empty = new TL_feed.ForYouFeed();
            AndroidUtilities.runOnUIThread(() -> callback.run(empty));
            return;
        }

        ConnectionsManager cm = ConnectionsManager.getInstance(account);
        final Object lock = new Object();
        final ArrayList<ArrayList<TL_feed.FeedItem>> perChannelItems = new ArrayList<>(batch.size());
        for (int i = 0; i < batch.size(); i++) {
            perChannelItems.add(new ArrayList<>());
        }
        final HashMap<Long, TLRPC.Chat> chatsMap = new HashMap<>();
        final HashMap<Long, TLRPC.User> usersMap = new HashMap<>();
        for (TLRPC.Chat c : batch) {
            chatsMap.put(c.id, c);
        }

        final AtomicInteger nextIndex = new AtomicInteger(0);
        final AtomicInteger completed = new AtomicInteger(0);
        final int total = batch.size();

        Runnable finish = () -> {
            TL_feed.ForYouFeed feed = new TL_feed.ForYouFeed();
            synchronized (lock) {
                // Round-robin interleave so posts from different channels alternate naturally.
                int maxLen = 0;
                for (ArrayList<TL_feed.FeedItem> list : perChannelItems) {
                    if (list.size() > maxLen) maxLen = list.size();
                }
                for (int round = 0; round < maxLen; round++) {
                    for (int ch = 0; ch < perChannelItems.size(); ch++) {
                        ArrayList<TL_feed.FeedItem> list = perChannelItems.get(ch);
                        if (round < list.size()) {
                            feed.items.add(list.get(round));
                        }
                    }
                }
                feed.chats.addAll(chatsMap.values());
                feed.users.addAll(usersMap.values());
            }
            AndroidUtilities.runOnUIThread(() -> callback.run(feed));
        };

        Runnable[] pump = new Runnable[1];
        pump[0] = () -> {
            int idx = nextIndex.getAndIncrement();
            if (idx >= total) {
                return;
            }
            TLRPC.Chat chat = batch.get(idx);
            TLRPC.TL_inputPeerChannel peer = new TLRPC.TL_inputPeerChannel();
            peer.channel_id = chat.id;
            peer.access_hash = chat.access_hash;

            TLRPC.TL_messages_getHistory req = new TLRPC.TL_messages_getHistory();
            req.peer = peer;
            req.limit = FOR_YOU_POSTS_PER_CHANNEL;
            cm.sendRequest(req, (response, error) -> {
                if (response instanceof TLRPC.messages_Messages) {
                    TLRPC.messages_Messages res = (TLRPC.messages_Messages) response;
                    ArrayList<TL_feed.FeedItem> grouped = groupMessagesToFeedItems(res.messages);
                    synchronized (lock) {
                        perChannelItems.set(idx, grouped);
                        if (res.chats != null) {
                            for (TLRPC.Chat c : res.chats) chatsMap.put(c.id, c);
                        }
                        if (res.users != null) {
                            for (TLRPC.User u : res.users) usersMap.put(u.id, u);
                        }
                    }
                }
                if (completed.incrementAndGet() == total) {
                    finish.run();
                } else {
                    pump[0].run();
                }
            });
        };

        int initialWorkers = Math.min(FOR_YOU_CONCURRENCY, total);
        for (int i = 0; i < initialWorkers; i++) {
            pump[0].run();
        }
    }

    /**
     * Searches global broadcast channel posts via standard messages.searchGlobal.
     */
    public static void loadSearchFeed(
            int account,
            String query,
            int limit,
            Utilities.Callback<TL_feed.ForYouFeed> callback
    ) {
        if (TextUtils.isEmpty(query)) {
            TL_feed.ForYouFeed empty = new TL_feed.ForYouFeed();
            AndroidUtilities.runOnUIThread(() -> callback.run(empty));
            return;
        }
        TLRPC.TL_messages_searchGlobal req = new TLRPC.TL_messages_searchGlobal();
        req.flags = 2; // broadcasts_only bit
        req.broadcasts_only = true;
        req.q = query;
        req.filter = new TLRPC.TL_inputMessagesFilterEmpty();
        req.offset_peer = new TLRPC.TL_inputPeerEmpty();
        req.limit = Math.max(limit, 30);

        ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> {
            TL_feed.ForYouFeed feed = new TL_feed.ForYouFeed();
            if (response instanceof TLRPC.messages_Messages) {
                TLRPC.messages_Messages res = (TLRPC.messages_Messages) response;
                feed.items.addAll(groupMessagesToFeedItems(res.messages));
                if (res.chats != null) feed.chats.addAll(res.chats);
                if (res.users != null) feed.users.addAll(res.users);
            }
            AndroidUtilities.runOnUIThread(() -> callback.run(feed));
        });
    }

    private static ArrayList<TL_feed.FeedItem> groupMessagesToFeedItems(List<TLRPC.Message> messages) {
        ArrayList<TL_feed.FeedItem> items = new ArrayList<>();
        if (messages == null || messages.isEmpty()) {
            return items;
        }
        LinkedHashMap<Long, TL_feed.TL_feedItemMessageGroup> groups = new LinkedHashMap<>();
        for (int i = 0; i < messages.size(); i++) {
            TLRPC.Message msg = messages.get(i);
            if (msg == null || msg.id <= 0 || msg.peer_id == null) continue;
            if (msg instanceof TLRPC.TL_messageService || msg instanceof TLRPC.TL_messageEmpty) continue;
            if (msg.grouped_id != 0) {
                TL_feed.TL_feedItemMessageGroup group = groups.get(msg.grouped_id);
                if (group == null) {
                    group = new TL_feed.TL_feedItemMessageGroup();
                    groups.put(msg.grouped_id, group);
                    items.add(group);
                }
                group.messages.add(msg);
            } else {
                TL_feed.TL_feedItemMessage item = new TL_feed.TL_feedItemMessage();
                item.message = msg;
                items.add(item);
            }
        }
        return items;
    }
}
