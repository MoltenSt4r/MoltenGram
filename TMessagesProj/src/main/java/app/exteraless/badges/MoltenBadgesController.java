package app.exteraless.badges;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.LongSparseArray;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import app.exteraless.general.GeneralConfig;

/**
 * Transparent, open-registry badge controller for MoltenGram.
 *
 * Fetches {@code badges.json} from the public GitHub repository
 * {@code AltSquad/MoltenGram-Badges} (via jsDelivr CDN with raw.githubusercontent.com fallback),
 * caches both the registry JSON (with ETag) and resolved custom emoji document IDs from the
 * official {@code t.me/addemoji/MoltenGram} sticker set, and provides O(1) lookups with zero
 * reflection overhead.
 */
public final class MoltenBadgesController {

    public static final String REGISTRY_HTML_URL = "https://github.com/AltSquad/MoltenGram-Badges/blob/main/badges.json";
    public static final String DEFAULT_PACK_SHORT_NAME = "MoltenGram";

    private static final String[] REGISTRY_URLS = new String[]{
            "https://cdn.jsdelivr.net/gh/AltSquad/MoltenGram-Badges@main/badges.json",
            "https://raw.githubusercontent.com/AltSquad/MoltenGram-Badges/main/badges.json"
    };

    public static final int DISPLAY_MODE_AFTER_NAME = 0;   // emoji_status (exteraGram style)
    public static final int DISPLAY_MODE_BEFORE_NAME = 1;  // bot_verification_icon
    public static final int DISPLAY_MODE_BOTH = 2;         // both positions

    private static final String PREFS_NAME = "molten_badges_registry_v1";
    private static final String KEY_JSON = "badges_json";
    private static final String KEY_ETAG = "badges_etag";
    private static final String KEY_LAST_SYNC_MS = "badges_last_sync_ms";
    private static final String KEY_PACK_DOCS = "pack_doc_ids";
    private static final String KEY_PACK_NAME = "pack_name";

    private static final long SYNC_INTERVAL_MS = 10L * 60L * 1000L;
    private static final int HTTP_TIMEOUT_MS = 12_000;

    private static final int UPDATE_MASK_BADGE_REFRESH =
            MessagesController.UPDATE_MASK_NAME
                    | MessagesController.UPDATE_MASK_STATUS
                    | MessagesController.UPDATE_MASK_EMOJI_STATUS;

    public static final class BadgeInfo {
        public final long entityId;
        public final String entityType;
        public final String role;
        public final int packIndex;
        public final long explicitDocumentId;
        public final String text;
        public final int number;

        public BadgeInfo(long entityId, String entityType, String role, int packIndex,
                         long explicitDocumentId, String text, int number) {
            this.entityId = entityId;
            this.entityType = entityType;
            this.role = role;
            this.packIndex = packIndex;
            this.explicitDocumentId = explicitDocumentId;
            this.text = text;
            this.number = number;
        }
    }

    private static final Object LOCK = new Object();
    private static volatile boolean initialized = false;
    private static final AtomicBoolean syncingRegistry = new AtomicBoolean(false);
    private static final AtomicBoolean resolvingPack = new AtomicBoolean(false);

    private static LongSparseArray<BadgeInfo> badgesMap = new LongSparseArray<>();
    private static HashMap<String, Integer> roleToPackIndex = new HashMap<>();
    private static HashMap<String, String> roleToTitle = new HashMap<>();
    private static volatile String packShortName = DEFAULT_PACK_SHORT_NAME;
    private static volatile long[] packDocumentIds = new long[0];
    private static volatile long lastSyncMs = 0L;

    static {
        roleToPackIndex.put("VERIFIED", 0);
        roleToPackIndex.put("OFFICIAL", 1);
        roleToPackIndex.put("DEVELOPER", 2);
        roleToPackIndex.put("DESIGNER", 3);
        roleToPackIndex.put("PLUGIN_DEV", 4);
        roleToPackIndex.put("SUPPORTER", 5);

        roleToTitle.put("VERIFIED", "Подтверждённый аккаунт MoltenGram");
        roleToTitle.put("OFFICIAL", "Официальный ресурс MoltenGram");
        roleToTitle.put("DEVELOPER", "Разработчик MoltenGram");
        roleToTitle.put("DESIGNER", "Дизайнер MoltenGram");
        roleToTitle.put("PLUGIN_DEV", "Разработчик плагинов MoltenGram");
        roleToTitle.put("SUPPORTER", "Поддерживает MoltenGram");
    }

    private MoltenBadgesController() {
    }

    public static boolean isEnabled() {
        GeneralConfig.init();
        return GeneralConfig.moltenBadgesEnabled.Bool();
    }

    public static int getDisplayMode() {
        GeneralConfig.init();
        int mode = GeneralConfig.moltenBadgesDisplayMode.Int();
        if (mode < DISPLAY_MODE_AFTER_NAME || mode > DISPLAY_MODE_BOTH) {
            return DISPLAY_MODE_AFTER_NAME;
        }
        return mode;
    }

    public static void ensureInitialized() {
        if (initialized) {
            maybeScheduleSync(false);
            return;
        }
        synchronized (LOCK) {
            if (initialized) {
                return;
            }
            loadFromDiskLocked();
            initialized = true;
        }
        maybeScheduleSync(false);
        maybeResolveEmojiPack(false);
    }

    public static long normalizeEntityId(long rawId) {
        if (rawId == 0L) return 0L;
        if (rawId < 0L) {
            long abs = Math.abs(rawId);
            String s = Long.toString(abs);
            if (s.startsWith("100") && s.length() > 10) {
                try {
                    return Long.parseLong(s.substring(3));
                } catch (Exception ignored) {
                }
            }
            return abs;
        }
        return rawId;
    }

    public static BadgeInfo getBadge(long rawEntityId) {
        if (!isEnabled() || rawEntityId == 0L) {
            return null;
        }
        ensureInitialized();
        long id = normalizeEntityId(rawEntityId);
        synchronized (LOCK) {
            return badgesMap.get(id);
        }
    }

    public static long resolveDocumentId(BadgeInfo info) {
        if (info == null) return 0L;
        if (info.explicitDocumentId > 0L) {
            return info.explicitDocumentId;
        }
        int idx = info.packIndex;
        if (idx < 0 && !TextUtils.isEmpty(info.role)) {
            Integer mapped = roleToPackIndex.get(info.role.toUpperCase(Locale.US));
            if (mapped != null) {
                idx = mapped;
            }
        }
        long[] docs = packDocumentIds;
        if (idx >= 0 && idx < docs.length && docs[idx] > 0L) {
            return docs[idx];
        }
        if (docs.length == 0) {
            maybeResolveEmojiPack(false);
        }
        return 0L;
    }

    /** Returns badge documentId for after-name (emoji_status) slot, or 0 if not applicable. */
    public static long getEmojiStatusBadgeId(long rawEntityId) {
        if (!isEnabled() || rawEntityId == 0L) return 0L;
        int mode = getDisplayMode();
        if (mode != DISPLAY_MODE_AFTER_NAME && mode != DISPLAY_MODE_BOTH) {
            return 0L;
        }
        BadgeInfo info = getBadge(rawEntityId);
        return resolveDocumentId(info);
    }

    /** Returns badge documentId for before-name (bot_verification_icon) slot, or 0 if not applicable. */
    public static long getVerificationBadgeId(long rawEntityId) {
        if (!isEnabled() || rawEntityId == 0L) return 0L;
        int mode = getDisplayMode();
        if (mode != DISPLAY_MODE_BEFORE_NAME && mode != DISPLAY_MODE_BOTH) {
            return 0L;
        }
        BadgeInfo info = getBadge(rawEntityId);
        return resolveDocumentId(info);
    }

    public static int getLoadedCount() {
        ensureInitialized();
        synchronized (LOCK) {
            return badgesMap.size();
        }
    }

    public static String formatDescription(BadgeInfo info, String entityName, boolean isChat) {
        if (info == null) return "";
        String safeName = entityName == null ? "" : entityName.trim();
        String subject = TextUtils.isEmpty(safeName) ? (isChat ? "Ресурс" : "Пользователь") : safeName;
        if (!TextUtils.isEmpty(info.text)) {
            return info.text.replace("{name}", subject);
        }
        String role = info.role == null ? "" : info.role.toUpperCase(Locale.US);
        switch (role) {
            case "OFFICIAL":
                return subject + " является официальным ресурсом MoltenGram.";
            case "DEVELOPER":
                return subject + " является разработчиком MoltenGram.";
            case "SUPPORTER":
                return subject + " поддерживает MoltenGram.";
            case "DESIGNER":
                return subject + " является дизайнером MoltenGram.";
            case "PLUGIN_DEV":
                return subject + " является разработчиком плагинов MoltenGram.";
            case "VERIFIED":
                return subject + " подтверждён в MoltenGram.";
            default: {
                String roleTitle = !TextUtils.isEmpty(role) ? roleToTitle.get(role) : null;
                return !TextUtils.isEmpty(roleTitle)
                        ? (subject + " — " + roleTitle + ".")
                        : (subject + " подтверждён в MoltenGram.");
            }
        }
    }

    public static void showBadgeInfoDialog(BaseFragment fragment, long rawEntityId, String entityName, boolean isChat) {
        if (fragment == null || fragment.getParentActivity() == null) return;
        BadgeInfo info = getBadge(rawEntityId);
        if (info == null) return;
        String desc = formatDescription(info, entityName, isChat);
        String roleLabel = !TextUtils.isEmpty(info.role) ? info.role : "VERIFIED";
        String body = desc + "\n\nРоль: " + roleLabel + "\nИсточник: открытый реестр AltSquad/MoltenGram-Badges";
        AlertDialog.Builder builder = new AlertDialog.Builder(fragment.getParentActivity(), fragment.getResourceProvider());
        builder.setTitle("MoltenGram Badges");
        builder.setMessage(body);
        builder.setPositiveButton("Открыть реестр", (dialog, which) ->
                Browser.openUrl(fragment.getParentActivity(), REGISTRY_HTML_URL));
        builder.setNegativeButton("Закрыть", null);
        fragment.showDialog(builder.create());
    }

    public static void forceSync(Runnable onComplete) {
        ensureInitialized();
        maybeResolveEmojiPack(true);
        syncRegistryAsync(true, onComplete);
    }

    private static void maybeScheduleSync(boolean force) {
        long now = System.currentTimeMillis();
        if (!force && lastSyncMs > 0L && (now - lastSyncMs) < SYNC_INTERVAL_MS) {
            return;
        }
        syncRegistryAsync(force, null);
    }

    private static void syncRegistryAsync(boolean force, Runnable onComplete) {
        if (!syncingRegistry.compareAndSet(false, true)) {
            if (onComplete != null) {
                AndroidUtilities.runOnUIThread(onComplete);
            }
            return;
        }
        Utilities.globalQueue.postRunnable(() -> {
            boolean updated = false;
            try {
                SharedPreferences prefs = getPrefs();
                String savedEtag = force || prefs == null ? null : prefs.getString(KEY_ETAG, null);

                for (String urlStr : REGISTRY_URLS) {
                    HttpURLConnection conn = null;
                    try {
                        URL url = new URL(urlStr);
                        conn = (HttpURLConnection) url.openConnection();
                        conn.setConnectTimeout(HTTP_TIMEOUT_MS);
                        conn.setReadTimeout(HTTP_TIMEOUT_MS);
                        conn.setRequestMethod("GET");
                        conn.setRequestProperty("Accept", "application/json");
                        conn.setRequestProperty("User-Agent", "MoltenGram/13.4.4");
                        if (!TextUtils.isEmpty(savedEtag)) {
                            conn.setRequestProperty("If-None-Match", savedEtag);
                        }
                        int code = conn.getResponseCode();
                        if (code == HttpURLConnection.HTTP_NOT_MODIFIED) {
                            lastSyncMs = System.currentTimeMillis();
                            if (prefs != null) {
                                prefs.edit().putLong(KEY_LAST_SYNC_MS, lastSyncMs).apply();
                            }
                            break;
                        }
                        if (code >= 200 && code < 300) {
                            StringBuilder sb = new StringBuilder();
                            try (BufferedReader reader = new BufferedReader(
                                    new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
                                String line;
                                while ((line = reader.readLine()) != null) {
                                    sb.append(line).append('\n');
                                }
                            }
                            String jsonText = sb.toString();
                            String etag = conn.getHeaderField("ETag");
                            synchronized (LOCK) {
                                if (parseRegistryJsonLocked(jsonText)) {
                                    lastSyncMs = System.currentTimeMillis();
                                    if (prefs != null) {
                                        SharedPreferences.Editor ed = prefs.edit()
                                                .putString(KEY_JSON, jsonText)
                                                .putLong(KEY_LAST_SYNC_MS, lastSyncMs);
                                        if (!TextUtils.isEmpty(etag)) {
                                            ed.putString(KEY_ETAG, etag);
                                        }
                                        ed.apply();
                                    }
                                    updated = true;
                                }
                            }
                            break;
                        }
                    } catch (Throwable e) {
                        FileLog.e("MoltenBadgesController sync failed for " + urlStr, e);
                    } finally {
                        if (conn != null) {
                            try {
                                conn.disconnect();
                            } catch (Throwable ignored) {
                            }
                        }
                    }
                }
            } finally {
                syncingRegistry.set(false);
                maybeResolveEmojiPack(false);
                if (updated) {
                    notifyAllAccountsUiRefresh();
                }
                if (onComplete != null) {
                    AndroidUtilities.runOnUIThread(onComplete);
                }
            }
        });
    }

    private static void maybeResolveEmojiPack(boolean force) {
        if (!force && packDocumentIds.length > 0) {
            return;
        }
        if (!resolvingPack.compareAndSet(false, true)) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            try {
                int account = UserConfig.selectedAccount;
                if (!UserConfig.getInstance(account).isClientActivated()) {
                    resolvingPack.set(false);
                    return;
                }
                String shortName = TextUtils.isEmpty(packShortName) ? DEFAULT_PACK_SHORT_NAME : packShortName;
                TLRPC.TL_messages_getStickerSet req = new TLRPC.TL_messages_getStickerSet();
                TLRPC.TL_inputStickerSetShortName input = new TLRPC.TL_inputStickerSetShortName();
                input.short_name = shortName;
                req.stickerset = input;
                ConnectionsManager.getInstance(account).sendRequest(req, (response, error) -> {
                    boolean changed = false;
                    try {
                        if (response instanceof TLRPC.TL_messages_stickerSet) {
                            TLRPC.TL_messages_stickerSet set = (TLRPC.TL_messages_stickerSet) response;
                            if (set.documents != null && !set.documents.isEmpty()) {
                                long[] ids = new long[set.documents.size()];
                                StringBuilder csv = new StringBuilder();
                                for (int i = 0; i < set.documents.size(); i++) {
                                    TLRPC.Document doc = set.documents.get(i);
                                    ids[i] = doc != null ? doc.id : 0L;
                                    if (i > 0) csv.append(',');
                                    csv.append(ids[i]);
                                }
                                packDocumentIds = ids;
                                SharedPreferences prefs = getPrefs();
                                if (prefs != null) {
                                    prefs.edit()
                                            .putString(KEY_PACK_NAME, shortName)
                                            .putString(KEY_PACK_DOCS, csv.toString())
                                            .apply();
                                }
                                changed = true;
                            }
                        }
                    } catch (Throwable e) {
                        FileLog.e("MoltenBadgesController resolve pack error", e);
                    } finally {
                        resolvingPack.set(false);
                        if (changed) {
                            notifyAllAccountsUiRefresh();
                        }
                    }
                });
            } catch (Throwable e) {
                resolvingPack.set(false);
                FileLog.e("MoltenBadgesController resolve pack dispatch error", e);
            }
        });
    }

    private static void loadFromDiskLocked() {
        // Seed built-in fallback entry so developer badge works even offline on first launch
        badgesMap.put(8451302032L, new BadgeInfo(
                8451302032L, "USER", "DEVELOPER", 2, 0L, "{name} — разработчик MoltenGram", 1));
        badgesMap.put(8673163423L, new BadgeInfo(
                8673163423L, "USER", "DEVELOPER", 2, 0L, "{name} — разработчик MoltenGram", 2));
        badgesMap.put(3901438388L, new BadgeInfo(
                3901438388L, "CHANNEL", "OFFICIAL", 1, 0L, "{name} — официальный канал MoltenGram", 0));
        badgesMap.put(3874815541L, new BadgeInfo(
                3874815541L, "CHANNEL", "OFFICIAL", 1, 0L, "{name} — официальный чат MoltenGram", 0));
        badgesMap.put(5774929090L, new BadgeInfo(
                5774929090L, "CHANNEL", "OFFICIAL", 1, 0L, "{name} — официальный канал AltSquad", 0));
        badgesMap.put(8877945448L, new BadgeInfo(
                8877945448L, "USER", "OFFICIAL", 1, 0L, "{name} — официальный бот техподдержки MoltenGram", 0));
        badgesMap.put(8688424653L, new BadgeInfo(
                8688424653L, "USER", "OFFICIAL", 1, 0L, "{name} — официальный бот облачного хранилища MoltenGram", 0));
        badgesMap.put(5923660205L, new BadgeInfo(
                5923660205L, "USER", "SUPPORTER", 5, 0L, "{name} поддерживает MoltenGram", 1));
        badgesMap.put(8639261352L, new BadgeInfo(
                8639261352L, "USER", "SUPPORTER", 5, 0L, "{name} поддерживает MoltenGram", 2));

        SharedPreferences prefs = getPrefs();
        if (prefs == null) return;
        lastSyncMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L);

        String savedPackName = prefs.getString(KEY_PACK_NAME, DEFAULT_PACK_SHORT_NAME);
        if (!TextUtils.isEmpty(savedPackName)) {
            packShortName = savedPackName;
        }
        String docsCsv = prefs.getString(KEY_PACK_DOCS, null);
        if (!TextUtils.isEmpty(docsCsv)) {
            String[] parts = docsCsv.split(",");
            long[] ids = new long[parts.length];
            for (int i = 0; i < parts.length; i++) {
                try {
                    ids[i] = Long.parseLong(parts[i].trim());
                } catch (Exception ignored) {
                }
            }
            packDocumentIds = ids;
        }

        String cachedJson = prefs.getString(KEY_JSON, null);
        if (!TextUtils.isEmpty(cachedJson)) {
            parseRegistryJsonLocked(cachedJson);
        }
    }

    private static boolean parseRegistryJsonLocked(String jsonText) {
        if (TextUtils.isEmpty(jsonText)) return false;
        try {
            JSONObject root = new JSONObject(jsonText);
            String pack = root.optString("pack", DEFAULT_PACK_SHORT_NAME);
            if (!TextUtils.isEmpty(pack)) {
                packShortName = pack.trim();
            }

            JSONObject rolesObj = root.optJSONObject("roles");
            if (rolesObj != null) {
                Iterator<String> keys = rolesObj.keys();
                while (keys.hasNext()) {
                    String roleKey = keys.next();
                    JSONObject roleVal = rolesObj.optJSONObject(roleKey);
                    if (roleVal != null) {
                        String normKey = roleKey.trim().toUpperCase(Locale.US);
                        if (roleVal.has("packIndex")) {
                            roleToPackIndex.put(normKey, roleVal.optInt("packIndex", -1));
                        }
                        String title = roleVal.optString("title", "");
                        if (!TextUtils.isEmpty(title)) {
                            roleToTitle.put(normKey, title);
                        }
                    }
                }
            }

            LongSparseArray<BadgeInfo> parsed = new LongSparseArray<>();
            JSONArray profiles = root.optJSONArray("profiles");
            if (profiles != null) {
                for (int i = 0; i < profiles.length(); i++) {
                    JSONObject item = profiles.optJSONObject(i);
                    if (item == null || item.optBoolean("deleted", false)) continue;
                    long id = normalizeEntityId(item.optLong("id", 0L));
                    if (id == 0L) continue;
                    String type = item.optString("type", "USER").trim().toUpperCase(Locale.US);
                    String role = item.optString("role", item.optString("status", "VERIFIED")).trim().toUpperCase(Locale.US);
                    int packIdx = item.has("packIndex") ? item.optInt("packIndex", -1) : -1;
                    long docId = item.optLong("documentId", 0L);
                    String text = item.optString("text", "");
                    int number = item.optInt("number", 0);
                    parsed.put(id, new BadgeInfo(id, type, role, packIdx, docId, text, number));
                }
            }
            if (parsed.size() > 0) {
                badgesMap = parsed;
            }
            return true;
        } catch (Throwable e) {
            FileLog.e("MoltenBadgesController parse error", e);
            return false;
        }
    }

    private static SharedPreferences getPrefs() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return null;
        return ctx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static void notifyAllAccountsUiRefresh() {
        AndroidUtilities.runOnUIThread(() -> {
            for (int a = 0; a < UserConfig.MAX_ACCOUNT_COUNT; a++) {
                if (UserConfig.getInstance(a).isClientActivated()) {
                    NotificationCenter.getInstance(a).postNotificationName(
                            NotificationCenter.updateInterfaces, UPDATE_MASK_BADGE_REFRESH);
                }
            }
        });
    }
}
