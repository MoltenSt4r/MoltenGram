package app.exteraless.plugins.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.net.Uri;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.ConnectionsManager;
import org.telegram.tgnet.TLObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_chatlists;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.ActionBarMenu;
import org.telegram.ui.ActionBar.ActionBarMenuItem;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.FragmentFloatingButton;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.Components.UniversalRecyclerView;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import app.exteraless.plugins.Plugin;
import app.exteraless.plugins.PluginAutoConverter;
import app.exteraless.plugins.PluginInstallHelper;
import app.exteraless.plugins.PluginsConstants;
import app.exteraless.plugins.PluginsController;
import app.exteraless.utils.UIUtil;
import org.telegram.ui.LaunchActivity;

/**
 * Built-in Plugin Store for exteraGram / exteraless.
 * Fetches verified open-source community plugins from community channels.
 */
public class PluginStoreActivity extends BaseFragment {

    private static final String CACHE_FILE_NAME = "packit_plugins_cache.json";
    private static final String CHANNELS_FOLDER_SLUG = "MsGEKKJgoGlkOGM0";

    private static final int MENU_SEARCH = 0;
    private static final int MENU_SORT = 1;
    private static final int MENU_SETTINGS = 2;
    private static final int MENU_REFRESH = 3;
    private static final int MENU_MORE = 4;
    private static final int MENU_CHECK_UPDATES = 5;

    private static final int SUB_SORT_DATE_DESC = 10;
    private static final int SUB_SORT_DATE_ASC = 11;
    private static final int SUB_SORT_NAME_ASC = 12;
    private static final int SUB_SORT_NAME_DESC = 13;
    private static final int SUB_SORT_SIZE_DESC = 14;

    private static final int FILTER_ALL = 0;
    private static final int FILTER_OPEN_SOURCE = 1;
    private static final int FILTER_UI = 2;
    private static final int FILTER_TWEAKS = 3;
    private static final int FILTER_TOOLS = 4;
    private static final int FILTER_MEDIA = 5;
    private static final int FILTER_CHATS = 6;
    private static final int FILTER_DEV = 7;
    public static final int FILTER_UPDATES = 8;

    private static final java.util.regex.Pattern EXT_PATTERN = java.util.regex.Pattern.compile("\\.[^.]+$");
    private static final java.util.regex.Pattern NON_ALNUM_ASCII_PATTERN = java.util.regex.Pattern.compile("[^a-zA-Z0-9]");
    private static final java.util.regex.Pattern COMPACT_STRIP_PATTERN = java.util.regex.Pattern.compile("[^a-z0-9а-я]");
    private static final java.util.regex.Pattern WORD_SPLIT_PATTERN = java.util.regex.Pattern.compile("[^a-zA-Z0-9а-яА-ЯёЁ]+");
    private static final java.util.regex.Pattern WHITESPACE_SPLIT_PATTERN = java.util.regex.Pattern.compile("\\s+");
    private static final java.util.regex.Pattern DASH_UNDERSCORE_PATTERN = java.util.regex.Pattern.compile("[-_]");
    private static final java.util.regex.Pattern NORM_VERSION_SUFFIX_PATTERN = java.util.regex.Pattern.compile("(?:_|-|\\s+)(?:v|rel|ver)?\\s*[0-9]+(?:\\.[0-9]+)*(?:_rel_[0-9.]+)?.*$");
    private static final java.util.regex.Pattern NORM_PARENS_SUFFIX_PATTERN = java.util.regex.Pattern.compile("\\s*\\([0-9]+\\)$");
    private static final java.util.regex.Pattern ICON_ATTR_PATTERN = java.util.regex.Pattern.compile("(?:__icon__|icon|иконка|значок)\\s*[=:]\\s*[\"']?([^\"'\r\n\t ]+)[\"']?", java.util.regex.Pattern.CASE_INSENSITIVE | java.util.regex.Pattern.UNICODE_CASE);
    private static final java.util.regex.Pattern ICON_STICKER_URL_PATTERN = java.util.regex.Pattern.compile("(?:https?://)?t\\.me/addstickers/([a-zA-Z0-9_]+)(?:/([0-9]+))?", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern ICON_TG_STICKER_PATTERN = java.util.regex.Pattern.compile("tg://addstickers\\?set=([a-zA-Z0-9_]+)(?:&index=([0-9]+))?", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern VER_TEXT_LABELED_PATTERN = java.util.regex.Pattern.compile("(?:version|версия|ver|v)\\.?\\s*[:=\\s]\\s*[\"']?([0-9]+(?:\\.[0-9]+)*)[\"']?", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern VER_TEXT_PREFIX_PATTERN = java.util.regex.Pattern.compile("(?:^|\\s)[vV]\\.?([0-9]+(?:\\.[0-9]+)+)", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern VER_TEXT_DOTTED_PATTERN = java.util.regex.Pattern.compile("\\b([0-9]+\\.[0-9]+(?:\\.[0-9]+)*)\\b");
    private static final java.util.regex.Pattern VER_FNAME_SEP_PATTERN = java.util.regex.Pattern.compile("(?:_|-|\\s+)(?:v|ver)?([0-9]+(?:\\.[0-9]+)*)", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern VER_FNAME_ANY_PATTERN = java.util.regex.Pattern.compile("(?:v|ver)?([0-9]+(?:\\.[0-9]+)+)", java.util.regex.Pattern.CASE_INSENSITIVE);
    private static final java.util.regex.Pattern NON_DIGITS_PATTERN = java.util.regex.Pattern.compile("[^0-9]");

    private static volatile int installedCacheGeneration = 1;
    private static volatile long lastInstalledSnapTime = 0L;
    private static final Map<String, Plugin> installedByExactId = new HashMap<>();
    private static final Map<String, Plugin> installedByNormId = new HashMap<>();
    private static final Map<String, Plugin> installedByStrippedId = new HashMap<>();
    private static final Map<String, Plugin> installedByNameLower = new HashMap<>();
    private static final Map<String, Long> installedPathLastModified = new HashMap<>();

    public static synchronized void invalidateInstalledPluginsCache() {
        lastInstalledSnapTime = 0L;
        installedCacheGeneration++;
    }

    private static synchronized void ensureInstalledPluginsSnap() {
        long now = android.os.SystemClock.uptimeMillis();
        Map<String, Plugin> map = PluginsController.getInstance().getPlugins();
        int currentSize = map != null ? map.size() : 0;
        if (now - lastInstalledSnapTime < 1500L && installedByExactId.size() == currentSize) {
            return;
        }
        lastInstalledSnapTime = now;
        installedCacheGeneration++;
        installedByExactId.clear();
        installedByNormId.clear();
        installedByStrippedId.clear();
        installedByNameLower.clear();
        if (map == null || map.isEmpty()) {
            return;
        }
        for (Plugin p : map.values()) {
            if (p == null) continue;
            String pid = p.getId();
            if (!TextUtils.isEmpty(pid)) {
                installedByExactId.put(pid, p);
                String pNorm = normalizePluginId(pid).toLowerCase(Locale.ROOT);
                installedByNormId.put(pNorm, p);
                String pStripped = NON_ALNUM_ASCII_PATTERN.matcher(pNorm).replaceAll("");
                if (!pStripped.isEmpty()) {
                    installedByStrippedId.put(pStripped, p);
                }
            }
            if (!TextUtils.isEmpty(p.name)) {
                installedByNameLower.put(p.name.trim().toLowerCase(Locale.ROOT), p);
            }
            if (!TextUtils.isEmpty(p.path) && !installedPathLastModified.containsKey(p.path)) {
                try {
                    File f = new File(p.path);
                    installedPathLastModified.put(p.path, f.exists() ? f.lastModified() : 0L);
                } catch (Exception ignored) {
                    installedPathLastModified.put(p.path, 0L);
                }
            }
        }
    }

    public static class StorePlugin {
        public String id;
        public String name;
        public String author;
        public String sourceChannel;
        public String channelPost;
        public String version;
        public String icon;
        public String link;
        public String size;
        public String description;
        public String updateDate;
        public String format = ".plugin";
        public String category = "";
        public boolean isOpenSource = true;
        public List<String> tags = new ArrayList<>();
        public boolean downloading = false;
        public TLRPC.Document document;
        public TLRPC.Message message;
        public TLRPC.Chat chat;
        public final List<StorePlugin> versions = new ArrayList<>();

        private transient String cachedNormId;
        private transient String cachedStrippedNormId;
        private transient String cachedSearchKey;
        private transient String cachedFullText;
        private transient String cachedCompactFull;
        private transient String[] cachedWordsInPlugin;
        private transient int cachedInstallGen = -1;
        private transient Plugin cachedInstalledPlugin;
        private transient boolean cachedHasUpdate;
        private transient int cachedMsgDateForUpdate = -1;
        private transient String cachedVersionForUpdate;

        public String getNormalizedId() {
            if (cachedNormId == null) {
                cachedNormId = normalizePluginId(id).toLowerCase(Locale.ROOT);
            }
            return cachedNormId;
        }

        public String getStrippedNormalizedId() {
            if (cachedStrippedNormId == null) {
                cachedStrippedNormId = NON_ALNUM_ASCII_PATTERN.matcher(getNormalizedId()).replaceAll("");
            }
            return cachedStrippedNormId;
        }

        public Plugin findInstalledPlugin() {
            ensureInstalledPluginsSnap();
            int gen = installedCacheGeneration;
            if (cachedInstallGen == gen) {
                return cachedInstalledPlugin;
            }
            Plugin found = null;
            synchronized (PluginStoreActivity.class) {
                if (!TextUtils.isEmpty(id)) {
                    found = installedByExactId.get(id);
                }
                if (found == null) {
                    found = installedByNormId.get(getNormalizedId());
                }
                if (found == null) {
                    String stripped = getStrippedNormalizedId();
                    if (!stripped.isEmpty()) {
                        found = installedByStrippedId.get(stripped);
                    }
                }
                if (found == null && !TextUtils.isEmpty(name)) {
                    found = installedByNameLower.get(name.trim().toLowerCase(Locale.ROOT));
                }
            }
            cachedInstalledPlugin = found;
            cachedHasUpdate = computeHasUpdate(found);
            cachedMsgDateForUpdate = message != null ? message.date : 0;
            cachedVersionForUpdate = version;
            cachedInstallGen = gen;
            return found;
        }

        private boolean computeHasUpdate(Plugin installed) {
            if (installed == null) return false;
            if (!TextUtils.isEmpty(installed.version) && !TextUtils.isEmpty(version)) {
                return compareVersions(version, installed.version) > 0;
            }
            if (message != null && message.date > 0 && installed.path != null) {
                Long lastMod;
                synchronized (PluginStoreActivity.class) {
                    lastMod = installedPathLastModified.get(installed.path);
                }
                if (lastMod == null) {
                    File f = new File(installed.path);
                    lastMod = f.exists() ? f.lastModified() : 0L;
                    synchronized (PluginStoreActivity.class) {
                        installedPathLastModified.put(installed.path, lastMod);
                    }
                }
                if (lastMod > 0L) {
                    return ((long) message.date * 1000L) > (lastMod + 60000L);
                }
            }
            return false;
        }

        public boolean isInstalled() {
            return findInstalledPlugin() != null;
        }

        public boolean hasUpdate() {
            Plugin installed = findInstalledPlugin();
            if (installed == null) return false;
            int msgDate = message != null ? message.date : 0;
            if (cachedMsgDateForUpdate != msgDate || !TextUtils.equals(cachedVersionForUpdate, version)) {
                cachedHasUpdate = computeHasUpdate(installed);
                cachedMsgDateForUpdate = msgDate;
                cachedVersionForUpdate = version;
            }
            return cachedHasUpdate;
        }
    }

    private static final List<StorePlugin> cachedCatalog = new ArrayList<>();

    public static boolean hasAnyUpdatesAvailable() {
        synchronized (cachedCatalog) {
            for (StorePlugin p : cachedCatalog) {
                if (p != null && p.isInstalled() && p.hasUpdate()) {
                    return true;
                }
            }
        }
        return false;
    }

    public static int getCachedUpdatesCount() {
        int count = 0;
        synchronized (cachedCatalog) {
            for (StorePlugin p : cachedCatalog) {
                if (p != null && p.isInstalled() && p.hasUpdate()) {
                    count++;
                }
            }
        }
        return count;
    }

    public int countAvailableUpdates() {
        int count = 0;
        synchronized (allPlugins) {
            for (StorePlugin p : allPlugins) {
                if (p != null && p.isInstalled() && p.hasUpdate()) {
                    count++;
                }
            }
        }
        return count;
    }

    private int initialFilter = -1;
    private int displayedCount = PluginStoreConfig.DEFAULT_PAGE_SIZE;

    public void setInitialFilter(int filter) {
        this.initialFilter = filter;
        this.currentFilter = filter;
        this.displayedCount = config.getPageSize();
    }

    private void loadMorePlugins() {
        int pageSize = config.getPageSize();
        displayedCount += pageSize;
        updateRows();
    }

    private UniversalRecyclerView listView;
    private LinearLayout chipsLayout;
    private final List<StorePlugin> allPlugins = new ArrayList<>();
    private final List<NotificationCenter.NotificationCenterDelegate> activeObservers = new ArrayList<>();
    private final PluginStoreConfig config = PluginStoreConfig.getInstance();
    private final List<TLRPC.Chat> activeSourceChats = new ArrayList<>();
    private final Map<Long, Integer> channelMinMsgId = new HashMap<>();
    private final Set<Long> channelsAtEnd = new HashSet<>();
    private final Set<String> autoUpdatedPluginIds = new HashSet<>();
    private String searchQuery;
    private int currentFilter = FILTER_ALL;
    private boolean loading = false;
    private boolean loadingNextPage = false;
    private Runnable deepSearchRunnable;
    private ActionBarMenuItem searchItem;

    private final StorePluginDelegate pluginDelegate = new StorePluginDelegate() {
        @Override
        public void onInstallClick(StorePlugin plugin) {
            downloadAndInstall(plugin);
        }

        @Override
        public void onInstalledClick(StorePlugin plugin) {
            showInstalledOptions(plugin);
        }

        @Override
        public void onAuthorClick(StorePlugin plugin) {
            if (plugin == null) return;
            String target = !TextUtils.isEmpty(plugin.channelPost) ? plugin.channelPost :
                    (!TextUtils.isEmpty(plugin.sourceChannel) ? plugin.sourceChannel : plugin.author);
            openTelegramLinkSafely(target, plugin, false);
        }

        @Override
        public void onCardClick(StorePlugin plugin) {
            presentFragment(new PluginDetailsActivity(plugin, PluginStoreActivity.this, allPlugins));
        }
    };

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle(getString(R.string.PluginsStoreTitle));
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                } else if (id == MENU_SETTINGS) {
                    presentFragment(new PluginStoreSettingsActivity());
                } else if (id == MENU_CHECK_UPDATES) {
                    checkForUpdates(true);
                } else if (id == MENU_REFRESH) {
                    BulletinFactory.of(PluginStoreActivity.this)
                            .createSimpleBulletin(R.drawable.msg_retry, getString(R.string.PluginsStoreLoading))
                            .show();
                    channelMinMsgId.clear();
                    channelsAtEnd.clear();
                    checkFolderChannelsOnline();
                } else if (id == SUB_SORT_DATE_DESC) {
                    config.setSortMode(PluginStoreConfig.SORT_DATE_DESC);
                    updateRows();
                } else if (id == SUB_SORT_DATE_ASC) {
                    config.setSortMode(PluginStoreConfig.SORT_DATE_ASC);
                    updateRows();
                } else if (id == SUB_SORT_NAME_ASC) {
                    config.setSortMode(PluginStoreConfig.SORT_NAME_ASC);
                    updateRows();
                } else if (id == SUB_SORT_NAME_DESC) {
                    config.setSortMode(PluginStoreConfig.SORT_NAME_DESC);
                    updateRows();
                } else if (id == SUB_SORT_SIZE_DESC) {
                    config.setSortMode(PluginStoreConfig.SORT_SIZE_DESC);
                    updateRows();
                }
            }
        });

        ActionBarMenu menu = actionBar.createMenu();
        searchItem = menu.addItem(MENU_SEARCH, R.drawable.msg_search);
        searchItem.setIsSearchField(true)
                .setActionBarMenuItemSearchListener(new ActionBarMenuItem.ActionBarMenuItemSearchListener() {
                    @Override
                    public void onSearchCollapse() {
                        searchQuery = null;
                        displayedCount = config.getPageSize();
                        updateRows();
                    }

                    @Override
                    public void onTextChanged(android.widget.EditText editText) {
                        searchQuery = editText.getText().toString();
                        displayedCount = config.getPageSize();
                        updateRows();
                        scheduleDeepSearch(searchQuery);
                    }
                });
        searchItem.setSearchFieldHint(getString(R.string.PluginsStoreSearch));

        ActionBarMenuItem sortItem = menu.addItem(MENU_SORT, R.drawable.contacts_sort_time);
        sortItem.addSubItem(SUB_SORT_DATE_DESC, R.drawable.contacts_sort_time, getString(R.string.PluginsStoreSortDateDesc));
        sortItem.addSubItem(SUB_SORT_DATE_ASC, R.drawable.contacts_sort_time, getString(R.string.PluginsStoreSortDateAsc));
        sortItem.addSubItem(SUB_SORT_NAME_ASC, R.drawable.contacts_sort_name, getString(R.string.PluginsStoreSortNameAsc));
        sortItem.addSubItem(SUB_SORT_NAME_DESC, R.drawable.contacts_sort_name, getString(R.string.PluginsStoreSortNameDesc));
        sortItem.addSubItem(SUB_SORT_SIZE_DESC, R.drawable.msg_media, getString(R.string.PluginsStoreSortSizeDesc));

        ActionBarMenuItem moreItem = menu.addItem(MENU_MORE, R.drawable.ic_ab_other);
        moreItem.addSubItem(MENU_CHECK_UPDATES, R.drawable.msg_retry, getString(R.string.PluginsStoreCheckUpdates));
        moreItem.addSubItem(MENU_REFRESH, R.drawable.msg_retry, getString(R.string.PluginsStoreRetry));
        moreItem.addSubItem(MENU_SETTINGS, R.drawable.msg_settings_old, getString(R.string.PluginsStoreSettings));

        LinearLayout contentView = new LinearLayout(context);
        contentView.setOrientation(LinearLayout.VERTICAL);
        contentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        // Chips bar (MD3 Expressive tabs matching Avatar Shapes style)
        HorizontalScrollView chipsScroll = new HorizontalScrollView(context);
        chipsScroll.setHorizontalScrollBarEnabled(false);
        chipsScroll.setClipToPadding(false);
        chipsScroll.setPadding(dp(14), dp(10), dp(14), dp(10));
        chipsScroll.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));

        chipsLayout = new LinearLayout(context);
        chipsLayout.setOrientation(LinearLayout.HORIZONTAL);
        chipsLayout.setGravity(Gravity.CENTER_VERTICAL);
        chipsScroll.addView(chipsLayout, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.MATCH_PARENT));
        contentView.addView(chipsScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        displayedCount = config.getPageSize();
        if (initialFilter >= 0) {
            currentFilter = initialFilter;
        }
        buildChips(context);

        // RecyclerView (App Store Grid Layout)
        listView = new UniversalRecyclerView(this, this::fillItems, null, null);
        listView.adapter.setApplyBackground(false);
        final int spanCount = AndroidUtilities.isTablet() ? 6 : 4;
        GridLayoutManager gridLayoutManager = new GridLayoutManager(context, spanCount);
        gridLayoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                if (!TextUtils.isEmpty(searchQuery)) {
                    return spanCount;
                }
                if (listView.adapter != null) {
                    UItem item = listView.adapter.getItem(position);
                    if (item != null && item.instanceOf(StorePluginItemFactory.class)) {
                        return 1;
                    }
                }
                return spanCount;
            }
        });
        listView.setLayoutManager(gridLayoutManager);
        listView.setClipToPadding(false);
        listView.setPadding(dp(6), dp(6), dp(6), dp(88));
        listView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 && !loading && !loadingNextPage) {
                    RecyclerView.LayoutManager lm = recyclerView.getLayoutManager();
                    if (lm instanceof LinearLayoutManager) {
                        int last = ((LinearLayoutManager) lm).findLastVisibleItemPosition();
                        int count = recyclerView.getAdapter() != null ? recyclerView.getAdapter().getItemCount() : 0;
                        if (count > 0 && last >= count - 8) {
                            loadNextPage();
                        }
                    }
                }
            }
        });
        contentView.addView(listView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
        actionBar.setAdaptiveBackground(listView);

        FrameLayout rootLayout = new FrameLayout(context);
        rootLayout.addView(contentView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        // MD3 Customizable Search FAB matching main app FAB & photo picker camera FAB
        FragmentFloatingButton fab = new FragmentFloatingButton(context, resourceProvider);
        fab.setImageResource(R.drawable.msg_search);
        fab.setContentDescription(getString(R.string.Search));
        fab.setOnClickListener(v -> {
            if (searchItem != null) {
                searchItem.openSearch(true);
            }
        });
        rootLayout.addView(fab, FragmentFloatingButton.createDefaultLayoutParams());
        loadInitialCatalog();

        fragmentView = rootLayout;
        return fragmentView;
    }

    public void checkForUpdates(boolean manual) {
        if (manual) {
            BulletinFactory.of(this)
                    .createSimpleBulletin(R.drawable.msg_retry, getString(R.string.PluginsStoreLoading))
                    .show();
        }
        channelMinMsgId.clear();
        channelsAtEnd.clear();
        checkFolderChannelsOnline();
        currentFilter = FILTER_UPDATES;
        displayedCount = config.getPageSize();
        if (chipsLayout != null && getContext() != null) {
            buildChips(getContext());
        }
        updateRows();

        AndroidUtilities.runOnUIThread(() -> {
            int count = countAvailableUpdates();
            if (chipsLayout != null && getContext() != null) {
                buildChips(getContext());
            }
            updateRows();
            if (manual) {
                if (count > 0) {
                    BulletinFactory.of(this)
                            .createSimpleBulletin(R.drawable.msg_retry, LocaleController.formatString(R.string.PluginsStoreUpdatesFound, count))
                            .show();
                } else {
                    BulletinFactory.of(this)
                            .createSimpleBulletin(R.drawable.msg_retry, getString(R.string.PluginsStoreAllUpToDate))
                            .show();
                }
            }
        }, 1500);
    }

    private void buildChips(Context context) {
        if (chipsLayout == null || context == null) return;
        chipsLayout.removeAllViews();
        int updatesCount = countAvailableUpdates();
        int[] filterIds = {
                FILTER_ALL,
                FILTER_UPDATES,
                FILTER_OPEN_SOURCE,
                FILTER_UI,
                FILTER_TWEAKS,
                FILTER_TOOLS,
                FILTER_MEDIA,
                FILTER_CHATS,
                FILTER_DEV
        };
        int[] titleResIds = {
                R.string.PluginsStoreFilterAll,
                R.string.PluginsStoreFilterUpdates,
                R.string.PluginsStoreFilterOpenSource,
                R.string.PluginsStoreFilterUi,
                R.string.PluginsStoreFilterTweaks,
                R.string.PluginsStoreFilterTools,
                R.string.PluginsStoreFilterMedia,
                R.string.PluginsStoreFilterChats,
                R.string.PluginsStoreFilterDev
        };
        int[] iconResIds = {
                R.drawable.baseline_extension_24,
                R.drawable.msg_retry,
                R.drawable.trusted_mini,
                R.drawable.msg_theme,
                R.drawable.msg_settings,
                R.drawable.msg_customize_s,
                R.drawable.msg_photos,
                R.drawable.msg_discussion,
                R.drawable.msg_log
        };

        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        if (accent == 0) accent = 0xff00d2b4;
        int onAccent = UIUtil.getOnAccentColor(accent);
        int textColor = Theme.getColor(Theme.key_windowBackgroundWhiteBlackText);
        int subTextColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);

        final boolean showClosed = config.isShowClosedSourceEnabled();
        for (int i = 0; i < filterIds.length; i++) {
            final int fId = filterIds[i];
            if (fId == FILTER_OPEN_SOURCE && !showClosed) {
                continue;
            }
            boolean active = (currentFilter == fId);

            LinearLayout chip = new LinearLayout(context);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER);
            chip.setPadding(dp(14), dp(8), dp(14), dp(8));

            int chipBgColor;
            int chipFgColor;
            if (active) {
                chipBgColor = accent;
                chipFgColor = onAccent;
            } else if (fId == FILTER_UPDATES && updatesCount > 0) {
                chipBgColor = Theme.multAlpha(accent, 0.14f);
                chipFgColor = accent;
            } else {
                chipBgColor = Theme.multAlpha(textColor, 0.06f);
                chipFgColor = subTextColor;
            }

            chip.setBackground(Theme.createSimpleSelectorRoundRectDrawable(
                    dp(18),
                    chipBgColor,
                    Theme.multAlpha(active ? onAccent : accent, 0.16f)
            ));

            ImageView chipIcon = new ImageView(context);
            chipIcon.setImageResource(iconResIds[i]);
            chipIcon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            chipIcon.setColorFilter(new PorterDuffColorFilter(chipFgColor, PorterDuff.Mode.SRC_IN));
            chip.addView(chipIcon, LayoutHelper.createLinear(18, 18, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));

            TextView chipText = new TextView(context);
            String title = getString(titleResIds[i]);
            if (fId == FILTER_UPDATES && updatesCount > 0) {
                title += " (" + updatesCount + ")";
            }
            chipText.setText(title);
            chipText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            chipText.setTypeface(AndroidUtilities.bold());
            chipText.setTextColor(chipFgColor);
            chipText.setSingleLine(true);
            chip.addView(chipText, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

            LinearLayout.LayoutParams lp = LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 36);
            if (i < filterIds.length - 1) {
                lp.rightMargin = dp(8);
            }
            chip.setOnClickListener(v -> {
                if (currentFilter != fId) {
                    currentFilter = fId;
                    displayedCount = config.getPageSize();
                    buildChips(context);
                    updateRows();
                }
            });
            chipsLayout.addView(chip, lp);
        }
    }

    private void loadInitialCatalog() {
        Activity act = getParentActivity();
        if (act == null) return;

        Utilities.globalQueue.postRunnable(() -> {
            List<StorePlugin> loaded = new ArrayList<>();
            // 1. Try disk cache
            File cache = new File(act.getCacheDir(), CACHE_FILE_NAME);
            if (cache.exists() && cache.length() > 0) {
                try (FileInputStream in = new FileInputStream(cache)) {
                    String json = readStream(in);
                    List<StorePlugin> list = parseCatalogJson(json);
                    if (list != null && !list.isEmpty()) {
                        loaded.addAll(list);
                    }
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }

            // 2. If still empty, load bundled community plugins from assets
            if (loaded.isEmpty()) {
                try (InputStream in = act.getAssets().open("packit_plugins.json")) {
                    String json = readStream(in);
                    List<StorePlugin> list = parseCatalogJson(json);
                    if (list != null && !list.isEmpty()) {
                        loaded.addAll(list);
                    }
                } catch (Exception e) {
                    FileLog.e(e);
                }
            }

            AndroidUtilities.runOnUIThread(() -> {
                if (!loaded.isEmpty()) {
                    mergePlugins(loaded);
                }
                updateRows();

                // 3. Scan folder channels (https://t.me/addlist/MsGEKKJgoGlkOGM0) for latest community plugins
                checkFolderChannelsOnline();
            });
        });
    }

    private void checkFolderChannelsOnline() {
        TL_chatlists.TL_chatlists_checkChatlistInvite req = new TL_chatlists.TL_chatlists_checkChatlistInvite();
        req.slug = CHANNELS_FOLDER_SLUG;
        ConnectionsManager.getInstance(currentAccount).sendRequest(req, (response, error) -> {
            ArrayList<TLRPC.Chat> chats = null;
            if (response instanceof TL_chatlists.chatlist_ChatlistInvite) {
                TL_chatlists.chatlist_ChatlistInvite inv = (TL_chatlists.chatlist_ChatlistInvite) response;
                if (inv instanceof TL_chatlists.TL_chatlists_chatlistInvite) {
                    chats = ((TL_chatlists.TL_chatlists_chatlistInvite) inv).chats;
                } else if (inv instanceof TL_chatlists.TL_chatlists_chatlistInviteAlready) {
                    chats = ((TL_chatlists.TL_chatlists_chatlistInviteAlready) inv).chats;
                }
            }

            final ArrayList<TLRPC.Chat> folderChats = chats != null ? new ArrayList<>(chats) : new ArrayList<>();
            AndroidUtilities.runOnUIThread(() -> {
                int delay = 0;
                for (TLRPC.Chat c : folderChats) {
                    if (c != null && !isBlockedChannel(c) && !containsChat(activeSourceChats, c)) {
                        activeSourceChats.add(c);
                        final TLRPC.Chat chatToSearch = c;
                        AndroidUtilities.runOnUIThread(() -> searchChatBatch(chatToSearch, 0, null, null), delay);
                        delay += 120;
                    }
                }
                AndroidUtilities.runOnUIThread(this::resolveKnownChannels, delay + 150);
            });
        });
    }

    private static boolean isBlockedChannel(TLRPC.Chat c) {
        if (c == null) return true;
        if (c.username != null) {
            String u = c.username.toLowerCase(Locale.ROOT);
            if (u.equals("exteraplugins") || u.equals("exerealplugins")) return true;
        }
        if (c.title != null) {
            String t = c.title.toLowerCase(Locale.ROOT);
            if (t.contains("exteraplugins") || t.contains("exerealplugins")) return true;
        }
        return false;
    }

    private static boolean containsChat(List<TLRPC.Chat> list, TLRPC.Chat chat) {
        for (TLRPC.Chat c : list) {
            if (c != null && chat != null && c.id == chat.id) return true;
        }
        return false;
    }

    private void resolveKnownChannels() {
        List<String> sourceChannels = config.getSourceChannels();
        for (String rawIdentifier : sourceChannels) {
            if (TextUtils.isEmpty(rawIdentifier)) continue;
            long parsedId = 0;
            try {
                parsedId = Long.parseLong(rawIdentifier.trim());
            } catch (Exception ignored) {}

            if (parsedId != 0) {
                final long targetId = parsedId;
                boolean already = false;
                for (TLRPC.Chat c : activeSourceChats) {
                    if (c != null && c.id == targetId) {
                        already = true;
                        break;
                    }
                }
                if (already) continue;

                TLRPC.Chat cached = MessagesController.getInstance(currentAccount).getChat(targetId);
                if (cached != null) {
                    if (!isBlockedChannel(cached) && !containsChat(activeSourceChats, cached)) {
                        activeSourceChats.add(cached);
                        final TLRPC.Chat chatToSearch = cached;
                        AndroidUtilities.runOnUIThread(() -> searchChatBatch(chatToSearch, 0, null, null));
                    }
                    continue;
                }

                String knownUsername = PluginStoreConfig.getKnownUsernameForId(targetId);
                if (!TextUtils.isEmpty(knownUsername)) {
                    TLRPC.TL_contacts_resolveUsername req = new TLRPC.TL_contacts_resolveUsername();
                    req.username = knownUsername;
                    ConnectionsManager.getInstance(currentAccount).sendRequest(req, (res, err) -> {
                        if (res instanceof TLRPC.TL_contacts_resolvedPeer) {
                            TLRPC.TL_contacts_resolvedPeer r = (TLRPC.TL_contacts_resolvedPeer) res;
                            if (r != null && !r.chats.isEmpty()) {
                                TLRPC.Chat c = r.chats.get(0);
                                AndroidUtilities.runOnUIThread(() -> {
                                    if (!isBlockedChannel(c) && !containsChat(activeSourceChats, c)) {
                                        activeSourceChats.add(c);
                                        searchChatBatch(c, 0, null, null);
                                    }
                                });
                            }
                        }
                    });
                }
            } else {
                String username = rawIdentifier.trim();
                if (username.startsWith("@")) username = username.substring(1);
                final String finalUsername = username;
                boolean already = false;
                for (TLRPC.Chat c : activeSourceChats) {
                    if (c != null && c.username != null && c.username.equalsIgnoreCase(finalUsername)) {
                        already = true;
                        break;
                    }
                }
                if (!already) {
                    TLRPC.TL_contacts_resolveUsername req = new TLRPC.TL_contacts_resolveUsername();
                    req.username = finalUsername;
                    ConnectionsManager.getInstance(currentAccount).sendRequest(req, (res, err) -> {
                        if (res instanceof TLRPC.TL_contacts_resolvedPeer) {
                            TLRPC.TL_contacts_resolvedPeer r = (TLRPC.TL_contacts_resolvedPeer) res;
                            if (r != null && !r.chats.isEmpty()) {
                                TLRPC.Chat c = r.chats.get(0);
                                AndroidUtilities.runOnUIThread(() -> {
                                    if (!isBlockedChannel(c) && !containsChat(activeSourceChats, c)) {
                                        activeSourceChats.add(c);
                                        searchChatBatch(c, 0, null, null);
                                    }
                                });
                            }
                        }
                    });
                }
            }
        }
    }

    private void searchChatBatch(TLRPC.Chat chat, int offsetId, String query, Runnable onComplete) {
        if (chat == null) {
            if (onComplete != null) onComplete.run();
            return;
        }
        TLRPC.InputPeer inputPeer = MessagesController.getInstance(currentAccount).getInputPeer(chat);
        if (inputPeer == null) {
            if (onComplete != null) onComplete.run();
            return;
        }

        TLRPC.TL_messages_search sReq = new TLRPC.TL_messages_search();
        sReq.peer = inputPeer;
        sReq.filter = new TLRPC.TL_inputMessagesFilterDocument();
        sReq.q = query != null ? query : "";
        sReq.offset_id = offsetId;
        sReq.limit = 100;

        ConnectionsManager.getInstance(currentAccount).sendRequest(sReq, (res, err) -> {
            List<StorePlugin> discovered = new ArrayList<>();
            int minId = Integer.MAX_VALUE;
            boolean hasFewerThan20 = false;
            if (res instanceof TLRPC.messages_Messages) {
                TLRPC.messages_Messages mRes = (TLRPC.messages_Messages) res;
                for (TLRPC.Message msg : mRes.messages) {
                    if (msg == null) continue;
                    if (msg.id < minId) minId = msg.id;

                    if (msg.media instanceof TLRPC.TL_messageMediaDocument) {
                        TLRPC.Document doc = msg.media.document;
                        String fName = FileLoader.getDocumentFileName(doc);
                        if (fName != null && (fName.endsWith(".plugin") || fName.endsWith(".py") || fName.endsWith(".eaf"))) {
                            String id = fName.replaceAll("\\.[^.]+$", "").toLowerCase(Locale.ROOT).replace(" ", "_");
                            StorePlugin sp = new StorePlugin();
                            sp.id = id;
                            sp.name = cleanPluginName(fName);
                            String authorName = !TextUtils.isEmpty(chat.username) ? "@" + chat.username : (chat.title != null ? chat.title : "");
                            sp.author = authorName;
                            sp.sourceChannel = authorName;
                            sp.channelPost = !TextUtils.isEmpty(chat.username) ? "https://t.me/" + chat.username + "/" + msg.id : null;
                            sp.format = fName.endsWith(".py") ? ".py" : (fName.endsWith(".eaf") ? ".eaf" : ".plugin");
                            sp.isOpenSource = !sp.format.endsWith(".eaf");
                            sp.description = msg.message;
                            sp.size = AndroidUtilities.formatFileSize(doc.size);
                            sp.version = extractVersion(fName, msg.message);
                            sp.document = doc;
                            sp.message = msg;
                            sp.chat = chat;
                            sp.icon = parseIconFromText(msg.message);
                            if (TextUtils.isEmpty(sp.icon)) {
                                sp.icon = ApplicationLoader.applicationContext
                                        .getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE)
                                        .getString("plugin_icon_" + sp.id, null);
                                if (TextUtils.isEmpty(sp.icon)) {
                                    sp.icon = ApplicationLoader.applicationContext
                                            .getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE)
                                            .getString("plugin_icon_" + sp.getNormalizedId(), null);
                                }
                            }
                            if (TextUtils.isEmpty(sp.icon)) {
                                try {
                                    File localFile = FileLoader.getInstance(currentAccount).getPathToMessage(msg);
                                    if (localFile == null || !localFile.exists()) {
                                        localFile = FileLoader.getInstance(currentAccount).getPathToAttach(doc, true);
                                    }
                                    if (localFile != null && localFile.exists()) {
                                        sp.icon = PluginIcons.extractIconFromFile(localFile);
                                        if (!TextUtils.isEmpty(sp.icon)) {
                                            persistPluginIcon(sp);
                                        }
                                    }
                                } catch (Exception ignored) {}
                            }
                            sp.tags.add(sp.isOpenSource ? "OpenSource" : "Binary");
                            categorizePlugin(sp);
                            discovered.add(sp);
                        }
                    }
                }

                if (mRes.messages.size() < 20) {
                    hasFewerThan20 = true;
                }
            }

            final int finalMinId = minId;
            final boolean finalHasFewer = hasFewerThan20;
            AndroidUtilities.runOnUIThread(() -> {
                if (query == null) {
                    if (finalMinId != Integer.MAX_VALUE && finalMinId > 1) {
                        channelMinMsgId.put(chat.id, finalMinId);
                    }
                    if (finalHasFewer) {
                        channelsAtEnd.add(chat.id);
                    }
                }

                if (!discovered.isEmpty()) {
                    mergePlugins(discovered);
                    scheduleSaveCache();
                }
                if (onComplete != null) {
                    onComplete.run();
                }
            });
        });
    }

    private void loadNextPage() {
        if (loadingNextPage || activeSourceChats.isEmpty()) return;
        List<TLRPC.Chat> pendingChats = new ArrayList<>();
        for (TLRPC.Chat c : activeSourceChats) {
            if (!channelsAtEnd.contains(c.id)) {
                pendingChats.add(c);
            }
        }
        if (pendingChats.isEmpty()) return;

        loadingNextPage = true;
        final int[] remaining = new int[]{pendingChats.size()};
        for (TLRPC.Chat chat : pendingChats) {
            int offset = channelMinMsgId.containsKey(chat.id) ? channelMinMsgId.get(chat.id) : 0;
            searchChatBatch(chat, offset, null, () -> {
                remaining[0]--;
                if (remaining[0] <= 0) {
                    loadingNextPage = false;
                }
            });
        }
    }

    private void scheduleDeepSearch(String query) {
        if (deepSearchRunnable != null) {
            AndroidUtilities.cancelRunOnUIThread(deepSearchRunnable);
            deepSearchRunnable = null;
        }
        if (TextUtils.isEmpty(query) || query.trim().length() < 2 || !config.isDeepSearchEnabled()) {
            return;
        }
        final String q = query.trim();
        deepSearchRunnable = () -> performDeepSearch(q);
        AndroidUtilities.runOnUIThread(deepSearchRunnable, 400);
    }

    private void performDeepSearch(String query) {
        if (activeSourceChats.isEmpty() || TextUtils.isEmpty(query)) return;
        List<String> terms = getSearchQueryExpansions(query);
        for (TLRPC.Chat chat : activeSourceChats) {
            for (String term : terms) {
                searchChatBatch(chat, 0, term, null);
            }
        }
    }

    public static List<String> getSearchQueryExpansions(String query) {
        List<String> list = new ArrayList<>();
        if (TextUtils.isEmpty(query)) return list;
        String q = query.trim().toLowerCase(Locale.ROOT);
        list.add(q);

        List<String> aliases = getAliases(q);
        for (String a : aliases) {
            if (!list.contains(a)) {
                list.add(a);
            }
        }

        String translit = transliterateToLatin(q);
        if (!TextUtils.isEmpty(translit) && !list.contains(translit)) {
            list.add(translit);
        }

        if (list.size() > 4) {
            return list.subList(0, 4);
        }
        return list;
    }

    public static boolean matchPluginFuzzy(StorePlugin p, String query) {
        if (p == null || TextUtils.isEmpty(query)) return true;
        String rawQuery = query.toLowerCase(Locale.ROOT).trim();
        if (rawQuery.isEmpty()) return true;

        String searchKey = (p.name != null ? p.name : "") + "|" + (p.id != null ? p.id : "") + "|" + (p.description != null ? p.description.length() : 0);
        if (p.cachedFullText == null || !searchKey.equals(p.cachedSearchKey)) {
            String name = p.name != null ? p.name.toLowerCase(Locale.ROOT) : "";
            String cleanName = cleanPluginName(p.name).toLowerCase(Locale.ROOT);
            String id = p.id != null ? p.id.toLowerCase(Locale.ROOT) : "";
            String normId = p.getNormalizedId();
            String author = p.author != null ? p.author.toLowerCase(Locale.ROOT) : "";
            String channel = p.sourceChannel != null ? p.sourceChannel.toLowerCase(Locale.ROOT) : "";
            String desc = p.description != null ? p.description.toLowerCase(Locale.ROOT) : "";
            StringBuilder tagsBuilder = new StringBuilder();
            if (p.tags != null) {
                for (String t : p.tags) {
                    tagsBuilder.append(t).append(" ");
                }
            }
            String tags = tagsBuilder.toString().toLowerCase(Locale.ROOT);
            p.cachedFullText = name + " " + cleanName + " " + id + " " + normId + " " + author + " " + channel + " " + desc + " " + tags;
            p.cachedCompactFull = toCompact(p.cachedFullText);
            p.cachedWordsInPlugin = WORD_SPLIT_PATTERN.split(p.cachedFullText);
            p.cachedSearchKey = searchKey;
        }

        String fullText = p.cachedFullText;
        String compactFull = p.cachedCompactFull;
        String compactQuery = toCompact(rawQuery);

        if (compactQuery.length() >= 2 && compactFull.contains(compactQuery)) {
            return true;
        }

        if (fullText.contains(rawQuery)) {
            return true;
        }

        String[] tokens = WHITESPACE_SPLIT_PATTERN.split(rawQuery);
        List<String> meaningfulTokens = new ArrayList<>();
        for (String t : tokens) {
            String trimmed = t.trim();
            if (trimmed.isEmpty()) continue;
            if (tokens.length > 1 && isStopWord(trimmed)) continue;
            meaningfulTokens.add(trimmed);
        }
        if (meaningfulTokens.isEmpty()) {
            meaningfulTokens.addAll(Arrays.asList(tokens));
        }

        String[] wordsInPlugin = p.cachedWordsInPlugin;

        for (String token : meaningfulTokens) {
            if (!matchSingleToken(token, compactFull, wordsInPlugin)) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchSingleToken(String token, String compactFull, String[] wordsInPlugin) {
        String tokenCompact = toCompact(token);
        if (tokenCompact.isEmpty()) return true;

        if (compactFull.contains(tokenCompact)) {
            return true;
        }

        String translitLatin = transliterateToLatin(token);
        String compactLatin = toCompact(translitLatin);
        if (!compactLatin.isEmpty() && compactFull.contains(compactLatin)) {
            return true;
        }

        String translitCyr = transliterateToCyrillic(token);
        String compactCyr = toCompact(translitCyr);
        if (!compactCyr.isEmpty() && compactFull.contains(compactCyr)) {
            return true;
        }

        List<String> aliases = getAliases(token);
        for (String alias : aliases) {
            String compactAlias = toCompact(alias);
            if (!compactAlias.isEmpty() && compactFull.contains(compactAlias)) {
                return true;
            }
        }

        for (String word : wordsInPlugin) {
            if (word.isEmpty()) continue;
            if (word.startsWith(token) || (token.length() >= 4 && token.startsWith(word))) {
                return true;
            }
            if (!compactLatin.isEmpty() && (word.startsWith(compactLatin) || (compactLatin.length() >= 4 && compactLatin.startsWith(word)))) {
                return true;
            }
            if (!compactCyr.isEmpty() && (word.startsWith(compactCyr) || (compactCyr.length() >= 4 && compactCyr.startsWith(word)))) {
                return true;
            }

            if (token.length() >= 4) {
                int maxDist = token.length() <= 5 ? 1 : 2;
                if (Math.abs(word.length() - token.length()) <= maxDist) {
                    if (levenshteinDistance(word, token) <= maxDist) {
                        return true;
                    }
                }
                if (!compactLatin.isEmpty() && Math.abs(word.length() - compactLatin.length()) <= maxDist) {
                    if (levenshteinDistance(word, compactLatin) <= maxDist) {
                        return true;
                    }
                }
            }
        }

        return false;
    }

    private static String toCompact(String s) {
        if (s == null) return "";
        return COMPACT_STRIP_PATTERN.matcher(s.toLowerCase(Locale.ROOT).replace('ё', 'е')).replaceAll("");
    }

    private static boolean isStopWord(String word) {
        switch (word.toLowerCase(Locale.ROOT)) {
            case "in":
            case "the":
            case "for":
            case "to":
            case "a":
            case "an":
            case "of":
            case "and":
            case "by":
            case "with":
            case "on":
            case "в":
            case "на":
            case "с":
            case "для":
            case "и":
            case "к":
            case "по":
            case "из":
            case "о":
            case "об":
            case "от":
            case "до":
                return true;
            default:
                return false;
        }
    }

    public static List<String> getAliases(String token) {
        List<String> res = new ArrayList<>();
        String t = token.toLowerCase(Locale.ROOT).replace('ё', 'е');

        if (t.contains("плеер") || t.contains("плейер") || t.contains("музык") || t.contains("песн") || t.contains("аудио") || t.contains("звук")) {
            res.addAll(Arrays.asList("player", "music", "audio", "sound", "track", "mp3"));
        }
        if (t.contains("player") || t.contains("music") || t.contains("audio") || t.contains("sound") || t.contains("track")) {
            res.addAll(Arrays.asList("плеер", "музыка", "аудио", "звук", "песня", "трек"));
        }
        if (t.contains("перевод") || t.contains("транслейт")) {
            res.addAll(Arrays.asList("translate", "translator", "deepl", "translation", "google"));
        }
        if (t.contains("translat") || t.contains("deepl")) {
            res.addAll(Arrays.asList("перевод", "переводчик"));
        }
        if (t.contains("шрифт")) {
            res.addAll(Arrays.asList("font", "fonts", "typography", "typeface"));
        }
        if (t.contains("font")) {
            res.addAll(Arrays.asList("шрифт", "шрифты"));
        }
        if (t.contains("кастом") || t.contains("настройк") || t.contains("стил") || t.contains("тем") || t.contains("вид") || t.contains("интерфейс")) {
            res.addAll(Arrays.asList("custom", "customize", "customization", "style", "theme", "appearance", "ui", "interface", "settings"));
        }
        if (t.contains("custom") || t.contains("theme") || t.contains("style") || t.contains("appear") || t.contains("interface") || t.contains("ui")) {
            res.addAll(Arrays.asList("кастом", "настройки", "стиль", "тема", "вид", "интерфейс"));
        }
        if (t.contains("скач") || t.contains("загруз") || t.contains("сохран")) {
            res.addAll(Arrays.asList("download", "downloader", "save", "saver"));
        }
        if (t.contains("download") || t.contains("save")) {
            res.addAll(Arrays.asList("скачать", "загрузка", "сохранить"));
        }
        if (t.contains("чат") || t.contains("диалог") || t.contains("сообщен")) {
            res.addAll(Arrays.asList("chat", "dialog", "message", "msg"));
        }
        if (t.contains("chat") || t.contains("message")) {
            res.addAll(Arrays.asList("чат", "сообщение", "диалог"));
        }
        if (t.contains("скрыт") || t.contains("невидим") || t.contains("призрак")) {
            res.addAll(Arrays.asList("hide", "hidden", "stealth", "ghost", "invisible"));
        }
        if (t.contains("ghost") || t.contains("hide") || t.contains("stealth")) {
            res.addAll(Arrays.asList("скрыть", "невидимка", "призрак"));
        }
        if (t.contains("вангард")) {
            res.addAll(Arrays.asList("vanguard", "vg"));
        }
        if (t.contains("vanguard")) {
            res.addAll(Arrays.asList("вангард"));
        }
        if (t.contains("пакит") || t.contains("пак")) {
            res.addAll(Arrays.asList("packit", "pack"));
        }
        if (t.contains("packit") || t.contains("pack")) {
            res.addAll(Arrays.asList("пакит", "пак"));
        }
        if (t.contains("экстера")) {
            res.addAll(Arrays.asList("extera", "exteragram"));
        }
        if (t.contains("неко")) {
            res.addAll(Arrays.asList("neko", "nekogram"));
        }
        if (t.contains("стикер")) {
            res.addAll(Arrays.asList("sticker", "stickers"));
        }
        if (t.contains("эмодзи") || t.contains("смайл")) {
            res.addAll(Arrays.asList("emoji", "smile", "emoticon"));
        }
        if (t.contains("реакц")) {
            res.addAll(Arrays.asList("reaction", "reactions"));
        }
        if (t.contains("кнопк")) {
            res.addAll(Arrays.asList("button", "btn"));
        }
        if (t.contains("бот")) {
            res.addAll(Arrays.asList("bot", "bots"));
        }
        if (t.contains("анимац")) {
            res.addAll(Arrays.asList("animation", "anim", "lottie"));
        }
        if (t.contains("заметк")) {
            res.addAll(Arrays.asList("note", "notes"));
        }
        if (t.contains("шпион") || t.contains("слежк")) {
            res.addAll(Arrays.asList("spy", "stalker"));
        }
        if (t.contains("кэш") || t.contains("кеш")) {
            res.addAll(Arrays.asList("cache", "cleaner"));
        }
        return res;
    }

    public static String transliterateToLatin(String s) {
        if (TextUtils.isEmpty(s)) return "";
        StringBuilder sb = new StringBuilder();
        String lower = s.toLowerCase(Locale.ROOT);
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            switch (c) {
                case 'а': sb.append("a"); break;
                case 'б': sb.append("b"); break;
                case 'в': sb.append("v"); break;
                case 'г': sb.append("g"); break;
                case 'д': sb.append("d"); break;
                case 'е':
                case 'ё': sb.append("e"); break;
                case 'ж': sb.append("zh"); break;
                case 'з': sb.append("z"); break;
                case 'и': sb.append("i"); break;
                case 'й': sb.append("y"); break;
                case 'к': sb.append("k"); break;
                case 'л': sb.append("l"); break;
                case 'м': sb.append("m"); break;
                case 'н': sb.append("n"); break;
                case 'о': sb.append("o"); break;
                case 'п': sb.append("p"); break;
                case 'р': sb.append("r"); break;
                case 'с': sb.append("s"); break;
                case 'т': sb.append("t"); break;
                case 'у': sb.append("u"); break;
                case 'ф': sb.append("f"); break;
                case 'х': sb.append("h"); break;
                case 'ц': sb.append("ts"); break;
                case 'ч': sb.append("ch"); break;
                case 'ш': sb.append("sh"); break;
                case 'щ': sb.append("shch"); break;
                case 'ъ': break;
                case 'ы': sb.append("y"); break;
                case 'ь': break;
                case 'э': sb.append("e"); break;
                case 'ю': sb.append("yu"); break;
                case 'я': sb.append("ya"); break;
                default: sb.append(c); break;
            }
        }
        return sb.toString();
    }

    public static String transliterateToCyrillic(String s) {
        if (TextUtils.isEmpty(s)) return "";
        String lower = s.toLowerCase(Locale.ROOT);
        lower = lower.replace("shch", "щ")
                .replace("ch", "ч")
                .replace("sh", "ш")
                .replace("zh", "ж")
                .replace("ts", "ц")
                .replace("yu", "ю")
                .replace("ya", "я")
                .replace("ph", "ф")
                .replace("th", "т");

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < lower.length(); i++) {
            char c = lower.charAt(i);
            switch (c) {
                case 'a': sb.append('а'); break;
                case 'b': sb.append('б'); break;
                case 'c': sb.append('к'); break;
                case 'd': sb.append('д'); break;
                case 'e': sb.append('е'); break;
                case 'f': sb.append('ф'); break;
                case 'g': sb.append('г'); break;
                case 'h': sb.append('х'); break;
                case 'i': sb.append('и'); break;
                case 'j': sb.append('ж'); break;
                case 'k': sb.append('к'); break;
                case 'l': sb.append('л'); break;
                case 'm': sb.append('м'); break;
                case 'n': sb.append('н'); break;
                case 'o': sb.append('о'); break;
                case 'p': sb.append('п'); break;
                case 'q': sb.append('к'); break;
                case 'r': sb.append('р'); break;
                case 's': sb.append('с'); break;
                case 't': sb.append('т'); break;
                case 'u': sb.append('у'); break;
                case 'v': sb.append('в'); break;
                case 'w': sb.append('в'); break;
                case 'x': sb.append("кс"); break;
                case 'y': sb.append('й'); break;
                case 'z': sb.append('з'); break;
                default: sb.append(c); break;
            }
        }
        return sb.toString();
    }

    public static int levenshteinDistance(String s1, String s2) {
        if (s1.equals(s2)) return 0;
        int len1 = s1.length();
        int len2 = s2.length();
        if (len1 == 0) return len2;
        if (len2 == 0) return len1;

        int[] prev = new int[len2 + 1];
        int[] curr = new int[len2 + 1];
        for (int j = 0; j <= len2; j++) prev[j] = j;

        for (int i = 1; i <= len1; i++) {
            curr[0] = i;
            char c1 = s1.charAt(i - 1);
            for (int j = 1; j <= len2; j++) {
                char c2 = s2.charAt(j - 1);
                int cost = (c1 == c2) ? 0 : 1;
                curr[j] = Math.min(Math.min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost);
            }
            System.arraycopy(curr, 0, prev, 0, len2 + 1);
        }
        return prev[len2];
    }

    public static String cleanPluginName(String fName) {
        if (TextUtils.isEmpty(fName)) return "";
        String base = EXT_PATTERN.matcher(fName).replaceAll("").trim();
        if (base.contains("_") || base.contains("-")) {
            base = DASH_UNDERSCORE_PATTERN.matcher(base).replaceAll(" ").trim();
            String[] words = WHITESPACE_SPLIT_PATTERN.split(base);
            StringBuilder sb = new StringBuilder();
            for (String w : words) {
                if (w.isEmpty()) continue;
                if (sb.length() > 0) sb.append(" ");
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
            return sb.toString();
        }
        return base;
    }

    public static String parseIconFromText(String text) {
        if (TextUtils.isEmpty(text)) return null;
        try {
            java.util.regex.Matcher m = ICON_ATTR_PATTERN.matcher(text);
            if (m.find()) {
                String val = m.group(1);
                if (!TextUtils.isEmpty(val)) {
                    val = val.replaceAll("^[\"']+|[\"']+$", "").trim();
                    if (val.contains("t.me/addstickers/")) {
                        java.util.regex.Matcher sm = ICON_STICKER_URL_PATTERN.matcher(val);
                        if (sm.find()) {
                            String pack = sm.group(1);
                            String idx = sm.group(2);
                            return pack + "/" + (idx != null ? idx : "0");
                        }
                    } else if (val.startsWith("tg://addstickers")) {
                        java.util.regex.Matcher tgm = ICON_TG_STICKER_PATTERN.matcher(val);
                        if (tgm.find()) {
                            String pack = tgm.group(1);
                            String idx = tgm.group(2);
                            return pack + "/" + (idx != null ? idx : "0");
                        }
                    }
                    return val;
                }
            }
            m = ICON_STICKER_URL_PATTERN.matcher(text);
            if (m.find()) {
                String pack = m.group(1);
                String idx = m.group(2);
                return pack + "/" + (idx != null ? idx : "0");
            }
            m = ICON_TG_STICKER_PATTERN.matcher(text);
            if (m.find()) {
                String pack = m.group(1);
                String idx = m.group(2);
                return pack + "/" + (idx != null ? idx : "0");
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static void categorizePlugin(StorePlugin sp) {
        String text = (sp.name + " " + (sp.description != null ? sp.description : "")).toLowerCase(Locale.ROOT);
        if (text.contains("ui") || text.contains("интерфейс") || text.contains("вид") || text.contains("style") || text.contains("theme") || text.contains("дизайн") || text.contains("стил") || text.contains("drawer") || text.contains("icon")) {
            if (!sp.tags.contains("Interface")) sp.tags.add("Interface");
            if (TextUtils.isEmpty(sp.category)) sp.category = "Interface";
        }
        if (text.contains("tool") || text.contains("инструмент") || text.contains("download") || text.contains("скач") || text.contains("viewer") || text.contains("log") || text.contains("bot") || text.contains("бот") || text.contains("api") || text.contains("утилит")) {
            if (!sp.tags.contains("Tools")) sp.tags.add("Tools");
            if (TextUtils.isEmpty(sp.category)) sp.category = "Tools";
        }
        if (text.contains("tweak") || text.contains("настройк") || text.contains("mod") || text.contains("custom") || text.contains("кастомизац") || text.contains("hide") || text.contains("скры")) {
            if (!sp.tags.contains("Tweaks")) sp.tags.add("Tweaks");
            if (TextUtils.isEmpty(sp.category)) sp.category = "Tweaks";
        }
        if (text.contains("media") || text.contains("плеер") || text.contains("player") || text.contains("audio") || text.contains("видео") || text.contains("video") || text.contains("музык") || text.contains("music") || text.contains("sound") || text.contains("voice") || text.contains("звук") || text.contains("mp3") || text.contains("stream")) {
            if (!sp.tags.contains("Media")) sp.tags.add("Media");
            if (TextUtils.isEmpty(sp.category)) sp.category = "Media";
        }
        if (text.contains("chat") || text.contains("сообщен") || text.contains("чат") || text.contains("диалог") || text.contains("msg") || text.contains("message") || text.contains("перевод") || text.contains("translate") || text.contains("forward") || text.contains("spam") || text.contains("reply")) {
            if (!sp.tags.contains("Chats")) sp.tags.add("Chats");
            if (TextUtils.isEmpty(sp.category)) sp.category = "Chats";
        }
        if (text.contains("dev") || text.contains("отладк") || text.contains("hook") || text.contains("dex") || text.contains("script") || text.contains("debug") || text.contains("eval") || text.contains("разработ")) {
            if (!sp.tags.contains("Dev")) sp.tags.add("Dev");
            if (TextUtils.isEmpty(sp.category)) sp.category = "Dev";
        }
        if (TextUtils.isEmpty(sp.category) && sp.tags != null) {
            for (String t : sp.tags) {
                if (!"OpenSource".equalsIgnoreCase(t) && !"Binary".equalsIgnoreCase(t)) {
                    sp.category = t;
                    break;
                }
            }
        }
    }

    public static String normalizePluginId(String fName) {
        if (TextUtils.isEmpty(fName)) return "";
        String base = EXT_PATTERN.matcher(fName).replaceAll("").trim().toLowerCase(Locale.ROOT);
        base = NORM_VERSION_SUFFIX_PATTERN.matcher(base).replaceAll("");
        base = NORM_PARENS_SUFFIX_PATTERN.matcher(base).replaceAll("").trim();
        base = base.replace(" ", "_");
        if (base.isEmpty()) {
            base = EXT_PATTERN.matcher(fName).replaceAll("").toLowerCase(Locale.ROOT).replace(" ", "_");
        }
        return base;
    }

    public static String extractVersion(String fName, String msgText) {
        if (!TextUtils.isEmpty(msgText)) {
            try {
                java.util.regex.Matcher m = VER_TEXT_LABELED_PATTERN.matcher(msgText);
                if (m.find()) {
                    return m.group(1);
                }
            } catch (Exception ignored) {}
            try {
                java.util.regex.Matcher m = VER_TEXT_PREFIX_PATTERN.matcher(msgText);
                if (m.find()) {
                    return m.group(1);
                }
            } catch (Exception ignored) {}
            try {
                java.util.regex.Matcher m = VER_TEXT_DOTTED_PATTERN.matcher(msgText);
                if (m.find()) {
                    return m.group(1);
                }
            } catch (Exception ignored) {}
        }
        if (!TextUtils.isEmpty(fName)) {
            try {
                java.util.regex.Matcher m = VER_FNAME_SEP_PATTERN.matcher(fName);
                if (m.find()) {
                    return m.group(1);
                }
            } catch (Exception ignored) {}
            try {
                java.util.regex.Matcher m = VER_FNAME_ANY_PATTERN.matcher(fName);
                if (m.find()) {
                    return m.group(1);
                }
            } catch (Exception ignored) {}
        }
        return null;
    }

    public static int compareVersions(String v1, String v2) {
        if (v1 == null) return v2 == null ? 0 : -1;
        if (v2 == null) return 1;
        v1 = v1.trim();
        v2 = v2.trim();
        if (v1.startsWith("v") || v1.startsWith("V")) v1 = v1.substring(1);
        if (v2.startsWith("v") || v2.startsWith("V")) v2 = v2.substring(1);
        String[] parts1 = v1.split("\\.");
        String[] parts2 = v2.split("\\.");
        int len = Math.max(parts1.length, parts2.length);
        for (int i = 0; i < len; i++) {
            int num1 = 0, num2 = 0;
            if (i < parts1.length) {
                try { num1 = Integer.parseInt(NON_DIGITS_PATTERN.matcher(parts1[i]).replaceAll("")); } catch (Exception ignored) {}
            }
            if (i < parts2.length) {
                try { num2 = Integer.parseInt(NON_DIGITS_PATTERN.matcher(parts2[i]).replaceAll("")); } catch (Exception ignored) {}
            }
            if (num1 != num2) {
                return Integer.compare(num1, num2);
            }
        }
        return 0;
    }

    private static boolean isNewer(StorePlugin candidate, StorePlugin existing) {
        if (!TextUtils.isEmpty(candidate.version) && !TextUtils.isEmpty(existing.version)) {
            int cmp = compareVersions(candidate.version, existing.version);
            if (cmp > 0) return true;
            if (cmp < 0) return false;
        }
        int candDate = candidate.message != null ? candidate.message.date : 0;
        int existDate = existing.message != null ? existing.message.date : 0;
        if (candDate > 0 && existDate > 0) {
            return candDate > existDate;
        }
        if (candidate.chat != null && existing.chat != null && candidate.chat.id == existing.chat.id) {
            int candId = candidate.message != null ? candidate.message.id : 0;
            int existId = existing.message != null ? existing.message.id : 0;
            return candId > existId;
        }
        return false;
    }

    private Runnable uiRefreshRunnable;
    private void scheduleUiRefresh() {
        if (uiRefreshRunnable != null) {
            return;
        }
        uiRefreshRunnable = () -> {
            uiRefreshRunnable = null;
            if (chipsLayout != null && getContext() != null) {
                buildChips(getContext());
            }
            updateRows();
        };
        AndroidUtilities.runOnUIThread(uiRefreshRunnable, 120);
    }

    private void mergePlugins(List<StorePlugin> newPlugins) {
        if (newPlugins == null || newPlugins.isEmpty()) return;
        boolean changed = false;
        boolean hideOld = config.isHideOldVersionsEnabled();

        synchronized (allPlugins) {
            for (StorePlugin np : newPlugins) {
                if (np == null || TextUtils.isEmpty(np.id)) continue;
                String normNpId = np.getNormalizedId();
                boolean found = false;

                for (int i = 0; i < allPlugins.size(); i++) {
                    StorePlugin existing = allPlugins.get(i);
                    String normExistingId = existing.getNormalizedId();

                    if (existing.id.equalsIgnoreCase(np.id) || (hideOld && normExistingId.equalsIgnoreCase(normNpId))) {
                        found = true;
                        if (isNewer(np, existing)) {
                            if (!containsVersion(np.versions, existing)) {
                                np.versions.add(existing);
                            }
                            for (StorePlugin v : existing.versions) {
                                if (!containsVersion(np.versions, v)) {
                                    np.versions.add(v);
                                }
                            }
                            if (TextUtils.isEmpty(np.icon) && !TextUtils.isEmpty(existing.icon)) {
                                np.icon = existing.icon;
                            } else if (!TextUtils.isEmpty(np.icon)) {
                                existing.icon = np.icon;
                            }
                            if (np.chat == null && existing.chat != null) np.chat = existing.chat;
                            allPlugins.set(i, np);
                            changed = true;
                        } else {
                            if (!containsVersion(existing.versions, np)) {
                                existing.versions.add(np);
                            }
                            if (existing.document == null && np.document != null) existing.document = np.document;
                            if (existing.message == null && np.message != null) existing.message = np.message;
                            if (existing.chat == null && np.chat != null) existing.chat = np.chat;
                            if (TextUtils.isEmpty(existing.icon) && !TextUtils.isEmpty(np.icon)) {
                                existing.icon = np.icon;
                            } else if (!TextUtils.isEmpty(existing.icon) && TextUtils.isEmpty(np.icon)) {
                                np.icon = existing.icon;
                            }
                            if (TextUtils.isEmpty(existing.channelPost) && !TextUtils.isEmpty(np.channelPost)) existing.channelPost = np.channelPost;
                            if (TextUtils.isEmpty(existing.description) && !TextUtils.isEmpty(np.description)) existing.description = np.description;
                        }
                        break;
                    }
                }
                if (!found) {
                    allPlugins.add(np);
                    changed = true;
                }
            }
        }
        synchronized (cachedCatalog) {
            cachedCatalog.clear();
            cachedCatalog.addAll(allPlugins);
        }
        if (changed) {
            scheduleUiRefresh();
        }
    }

    public List<StorePlugin> getPluginVersions(StorePlugin plugin) {
        List<StorePlugin> list = new ArrayList<>();
        if (plugin == null) return list;
        list.add(plugin);
        for (StorePlugin v : plugin.versions) {
            if (v != null && !containsVersion(list, v)) {
                list.add(v);
            }
        }
        String normId = normalizePluginId(plugin.id);
        synchronized (allPlugins) {
            for (StorePlugin p : allPlugins) {
                if (p != null && normalizePluginId(p.id).equalsIgnoreCase(normId)) {
                    if (!containsVersion(list, p)) {
                        list.add(p);
                    }
                    for (StorePlugin pv : p.versions) {
                        if (pv != null && !containsVersion(list, pv)) {
                            list.add(pv);
                        }
                    }
                }
            }
        }
        list.sort((a, b) -> {
            if (isNewer(a, b)) return -1;
            if (isNewer(b, a)) return 1;
            return 0;
        });
        return list;
    }

    private static boolean containsVersion(List<StorePlugin> list, StorePlugin item) {
        if (list == null || item == null) return false;
        for (StorePlugin p : list) {
            if (p == item) return true;
            if (p.message != null && item.message != null && p.message.id == item.message.id && p.chat != null && item.chat != null && p.chat.id == item.chat.id) return true;
            if (!TextUtils.isEmpty(p.version) && !TextUtils.isEmpty(item.version) && p.version.equalsIgnoreCase(item.version) && TextUtils.equals(p.link, item.link)) return true;
        }
        return false;
    }

    private List<StorePlugin> parseCatalogJson(String jsonStr) {
        if (TextUtils.isEmpty(jsonStr)) return null;
        try {
            JSONObject root = new JSONObject(jsonStr);
            JSONArray arr = root.optJSONArray("plugins");
            if (arr == null) return null;

            List<StorePlugin> list = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.optJSONObject(i);
                if (obj == null) continue;

                StorePlugin p = new StorePlugin();
                p.id = obj.optString("id");
                p.name = obj.optString("name");
                p.author = obj.optString("author");
                p.sourceChannel = obj.optString("source_channel", p.author);
                p.channelPost = obj.optString("channel_post");
                p.format = obj.optString("format", ".plugin");
                p.isOpenSource = obj.optBoolean("is_open_source", !p.format.endsWith(".eaf") && !p.format.endsWith(".elyx"));
                p.version = obj.optString("version");
                p.icon = obj.optString("icon");
                p.link = obj.optString("link");
                p.size = obj.optString("size");
                p.description = obj.optString("description");
                p.updateDate = obj.optString("update_date");

                JSONArray tagsArr = obj.optJSONArray("tags");
                if (tagsArr != null) {
                    for (int j = 0; j < tagsArr.length(); j++) {
                        Object tagObj = tagsArr.opt(j);
                        if (tagObj instanceof JSONArray) {
                            JSONArray sub = (JSONArray) tagObj;
                            if (sub.length() > 0) p.tags.add(sub.optString(0));
                        } else if (tagObj instanceof String) {
                            p.tags.add((String) tagObj);
                        }
                    }
                }
                categorizePlugin(p);
                list.add(p);
            }
            return list;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    private void mergeCatalogJson(String jsonStr) {
        List<StorePlugin> list = parseCatalogJson(jsonStr);
        if (list != null && !list.isEmpty()) {
            mergePlugins(list);
        }
    }

    private Runnable saveCacheRunnable;
    private void scheduleSaveCache() {
        if (saveCacheRunnable != null) {
            AndroidUtilities.cancelRunOnUIThread(saveCacheRunnable);
        }
        saveCacheRunnable = this::saveCache;
        AndroidUtilities.runOnUIThread(saveCacheRunnable, 1200);
    }

    private void saveCache() {
        Activity act = getParentActivity();
        if (act == null || allPlugins.isEmpty()) return;
        Utilities.globalQueue.postRunnable(() -> {
            try {
                JSONObject root = new JSONObject();
                JSONArray arr = new JSONArray();
                List<StorePlugin> snapshot;
                synchronized (allPlugins) {
                    snapshot = new ArrayList<>(allPlugins);
                }
                for (StorePlugin sp : snapshot) {
                    JSONObject obj = new JSONObject();
                    obj.put("id", sp.id);
                    obj.put("name", sp.name);
                    obj.put("author", sp.author);
                    obj.put("source_channel", sp.sourceChannel);
                    obj.put("channel_post", sp.channelPost);
                    obj.put("format", sp.format);
                    obj.put("is_open_source", sp.isOpenSource);
                    obj.put("version", sp.version != null ? sp.version : "");
                    obj.put("size", sp.size != null ? sp.size : "");
                    obj.put("description", sp.description != null ? sp.description : "");
                    if (!TextUtils.isEmpty(sp.icon)) obj.put("icon", sp.icon);
                    if (!TextUtils.isEmpty(sp.link)) obj.put("link", sp.link);
                    JSONArray tags = new JSONArray();
                    for (String t : sp.tags) tags.put(t);
                    obj.put("tags", tags);
                    arr.put(obj);
                }
                root.put("plugins", arr);
                File cache = new File(act.getCacheDir(), CACHE_FILE_NAME);
                try (FileOutputStream out = new FileOutputStream(cache)) {
                    out.write(root.toString().getBytes("UTF-8"));
                }
            } catch (Exception e) {
                FileLog.e(e);
            }
        });
    }

    private boolean hasTag(StorePlugin p, String... targets) {
        if (p.tags == null) return false;
        for (String t : p.tags) {
            for (String target : targets) {
                if (t.equalsIgnoreCase(target)) return true;
            }
        }
        return false;
    }

    private List<StorePlugin> getFilteredPlugins() {
        List<StorePlugin> result = new ArrayList<>();
        String q = (searchQuery != null) ? searchQuery.toLowerCase(Locale.ROOT).trim() : null;

        List<StorePlugin> listCopy;
        synchronized (allPlugins) {
            listCopy = new ArrayList<>(allPlugins);
        }

        final boolean showClosedSource = config.isShowClosedSourceEnabled();
        for (StorePlugin p : listCopy) {
            if (!showClosedSource && !p.isOpenSource) {
                continue;
            }
            // Check filter
            if (currentFilter == FILTER_UPDATES) {
                if (!p.isInstalled() || !p.hasUpdate()) continue;
            } else if (currentFilter == FILTER_OPEN_SOURCE) {
                if (!p.isOpenSource) continue;
            } else if (currentFilter == FILTER_UI) {
                if (!hasTag(p, "UI", "Interface", "Player", "Customization", "Appearance")) continue;
            } else if (currentFilter == FILTER_TWEAKS) {
                if (!hasTag(p, "Tweaks", "Customization", "Tweak")) continue;
            } else if (currentFilter == FILTER_TOOLS) {
                if (!hasTag(p, "Tools", "Utility", "Library")) continue;
            } else if (currentFilter == FILTER_MEDIA) {
                if (!hasTag(p, "Media", "Player", "Audio", "Music")) continue;
            } else if (currentFilter == FILTER_CHATS) {
                if (!hasTag(p, "Chats", "Messages", "Chat", "Translate")) continue;
            } else if (currentFilter == FILTER_DEV) {
                if (!hasTag(p, "Dev", "DevTools", "Debug", "Dex")) continue;
            }

            // Check search query
            if (!TextUtils.isEmpty(q)) {
                if (!matchPluginFuzzy(p, q)) {
                    continue;
                }
            }

            result.add(p);
        }

        int sortMode = config.getSortMode();
        Collections.sort(result, (p1, p2) -> {
            switch (sortMode) {
                case PluginStoreConfig.SORT_DATE_ASC: {
                    int d1 = p1.message != null ? p1.message.date : 0;
                    int d2 = p2.message != null ? p2.message.date : 0;
                    return Integer.compare(d1, d2);
                }
                case PluginStoreConfig.SORT_NAME_ASC: {
                    return p1.name.compareToIgnoreCase(p2.name);
                }
                case PluginStoreConfig.SORT_NAME_DESC: {
                    return p2.name.compareToIgnoreCase(p1.name);
                }
                case PluginStoreConfig.SORT_SIZE_DESC: {
                    long s1 = p1.document != null ? p1.document.size : 0;
                    long s2 = p2.document != null ? p2.document.size : 0;
                    return Long.compare(s2, s1);
                }
                case PluginStoreConfig.SORT_DATE_DESC:
                default: {
                    int d1 = p1.message != null ? p1.message.date : 0;
                    int d2 = p2.message != null ? p2.message.date : 0;
                    return Integer.compare(d2, d1);
                }
            }
        });

        return result;
    }

    private void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        Context context = getContext();
        if (context == null) {
            context = getParentActivity();
        }
        if (context == null) {
            return;
        }

        List<StorePlugin> list = getFilteredPlugins();
        if (list.isEmpty()) {
            if (loading) {
                items.add(UItem.asShadow(getString(R.string.PluginsStoreLoading)));
            } else {
                View emptyView = createAuroraEmptyCell(context);
                if (emptyView != null) {
                    items.add(UItem.asCustom(emptyView));
                }
            }
            return;
        }

        int pageSize = config.getPageSize();
        if (displayedCount < pageSize) {
            displayedCount = pageSize;
        }

        int countToShow = Math.min(displayedCount, list.size());
        for (int i = 0; i < countToShow; i++) {
            items.add(StorePluginItemFactory.of(list.get(i), pluginDelegate, !TextUtils.isEmpty(searchQuery)));
        }

        if (list.size() > countToShow) {
            boolean isSearching = !TextUtils.isEmpty(searchQuery);
            int textRes = isSearching ? R.string.PluginsStoreOtherSearchResults : R.string.ShowMore;
            items.add(LoadMorePillItemFactory.of(textRes, this::loadMorePlugins));
        }
    }

    private View createAuroraEmptyCell(Context context) {
        if (context == null) {
            return null;
        }
        LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setPadding(dp(32), dp(64), dp(32), dp(64));

        ImageView iconView = new ImageView(context);
        iconView.setImageResource(R.drawable.msg_retry);
        iconView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iconView.setColorFilter(new PorterDuffColorFilter(Theme.getColor(Theme.key_featuredStickers_addButton), PorterDuff.Mode.SRC_IN));
        layout.addView(iconView, LayoutHelper.createLinear(56, 56, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 16));

        TextView textView = new TextView(context);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        textView.setTypeface(AndroidUtilities.bold());
        textView.setGravity(Gravity.CENTER);
        textView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));

        String emptyText;
        String btnText;
        if (!TextUtils.isEmpty(searchQuery)) {
            emptyText = getString(R.string.PluginsNotFound);
            btnText = "Сбросить поиск";
        } else if (currentFilter == FILTER_UPDATES) {
            emptyText = getString(R.string.PluginsStoreAllUpToDate);
            btnText = getString(R.string.PluginsStoreCheckUpdates);
        } else {
            emptyText = getString(R.string.PluginsNotFound);
            btnText = getString(R.string.PluginsStoreRetry);
        }
        textView.setText(emptyText);
        layout.addView(textView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 16));

        TextView button = new TextView(context);
        button.setText(btnText);
        button.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        button.setTypeface(AndroidUtilities.bold());
        button.setGravity(Gravity.CENTER);
        GradientDrawable btnBg = new GradientDrawable();
        btnBg.setCornerRadius(dp(20));
        int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
        if (accent == 0) accent = 0xff00d2b4;
        btnBg.setColor(accent);
        button.setTextColor(UIUtil.getOnAccentColor(accent));
        button.setBackground(btnBg);
        button.setPadding(dp(24), dp(10), dp(24), dp(10));
        button.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(searchQuery)) {
                searchQuery = null;
                if (actionBar != null) {
                    actionBar.closeSearchField(true);
                }
                updateRows();
            } else if (currentFilter == FILTER_UPDATES) {
                checkForUpdates(true);
            } else {
                channelMinMsgId.clear();
                channelsAtEnd.clear();
                checkFolderChannelsOnline();
            }
        });
        layout.addView(button, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 40, Gravity.CENTER_HORIZONTAL));

        return layout;
    }

    private void onItemClick(UItem item, View view, int position, float x, float y) {
        if (item != null && item.object instanceof StorePlugin) {
            presentFragment(new PluginDetailsActivity((StorePlugin) item.object, PluginStoreActivity.this, allPlugins));
        }
    }

    private static final java.util.Map<String, java.util.List<Runnable>> prefetchCallbacks = new java.util.HashMap<>();

    public static void prefetchPluginIcon(int currentAccount, StorePlugin plugin, Runnable onReady) {
        if (plugin == null) {
            return;
        }
        if (!TextUtils.isEmpty(plugin.icon) && (plugin.icon.startsWith("/") || plugin.icon.startsWith("http://")
                || plugin.icon.startsWith("https://") || plugin.icon.startsWith("emoji/")
                || plugin.icon.startsWith("data:") || plugin.icon.contains("/"))) {
            return;
        }

        Context context = ApplicationLoader.applicationContext;
        SharedPreferences prefs = context != null ? context.getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE) : null;
        if (prefs != null) {
            String saved = prefs.getString("plugin_icon_" + plugin.id, null);
            if (TextUtils.isEmpty(saved)) {
                saved = prefs.getString("plugin_icon_" + plugin.getNormalizedId(), null);
            }
            if (!TextUtils.isEmpty(saved) && (saved.startsWith("/") || saved.startsWith("http") || saved.contains("/"))) {
                plugin.icon = saved;
                if (onReady != null) {
                    onReady.run();
                }
                return;
            }
        }

        Plugin installed = plugin.findInstalledPlugin();
        if (installed != null) {
            if (!TextUtils.isEmpty(installed.icon)) {
                plugin.icon = installed.icon;
            } else if (!TextUtils.isEmpty(installed.path)) {
                File instFile = new File(installed.path);
                if (instFile.exists()) {
                    String extracted = PluginIcons.extractIconFromFile(instFile);
                    if (!TextUtils.isEmpty(extracted)) {
                        plugin.icon = extracted;
                        installed.icon = extracted;
                    }
                }
            }
            if (!TextUtils.isEmpty(plugin.icon)) {
                if (prefs != null) {
                    prefs.edit()
                            .putString("plugin_icon_" + plugin.id, plugin.icon)
                            .putString("plugin_icon_" + plugin.getNormalizedId(), plugin.icon)
                            .apply();
                }
                if (onReady != null) {
                    onReady.run();
                }
                return;
            }
        }

        TLRPC.Document doc = plugin.document;
        TLRPC.Message msg = plugin.message;
        if (doc == null && plugin.versions != null) {
            for (StorePlugin v : plugin.versions) {
                if (v != null && v.document != null) {
                    doc = v.document;
                    if (msg == null) msg = v.message;
                    break;
                }
            }
        }

        if (doc == null || doc.size > 15 * 1024 * 1024) {
            return;
        }

        File localFile = null;
        if (msg != null) {
            localFile = FileLoader.getInstance(currentAccount).getPathToMessage(msg);
        }
        if (localFile == null || !localFile.exists() || localFile.length() == 0) {
            localFile = FileLoader.getInstance(currentAccount).getPathToAttach(doc, true);
        }

        if (localFile != null && localFile.exists() && localFile.length() > 0) {
            final File f = localFile;
            Utilities.globalQueue.postRunnable(() -> {
                String extracted = PluginIcons.extractIconFromFile(f, plugin.icon);
                if (!TextUtils.isEmpty(extracted)) {
                    plugin.icon = extracted;
                    if (prefs != null) {
                        prefs.edit()
                                .putString("plugin_icon_" + plugin.id, extracted)
                                .putString("plugin_icon_" + plugin.getNormalizedId(), extracted)
                                .apply();
                    }
                    AndroidUtilities.runOnUIThread(() -> {
                        if (onReady != null) onReady.run();
                    });
                }
            });
            return;
        }

        final String attachFileName = FileLoader.getAttachFileName(doc);
        if (TextUtils.isEmpty(attachFileName)) {
            return;
        }

        synchronized (prefetchCallbacks) {
            java.util.List<Runnable> list = prefetchCallbacks.get(attachFileName);
            if (list != null) {
                if (onReady != null) {
                    list.add(onReady);
                }
                return;
            }
            list = new java.util.ArrayList<>();
            if (onReady != null) {
                list.add(onReady);
            }
            prefetchCallbacks.put(attachFileName, list);
        }

        final TLRPC.Document finalDoc = doc;
        final TLRPC.Message finalMsg = msg;
        final String targetId = plugin.id;
        final String targetNormId = plugin.getNormalizedId();

        final NotificationCenter.NotificationCenterDelegate[] holder = new NotificationCenter.NotificationCenterDelegate[1];
        NotificationCenter.NotificationCenterDelegate observer = (id, account, args) -> {
            if (args == null || args.length == 0) return;
            String location = (String) args[0];
            if (!attachFileName.equals(location)) return;

            NotificationCenter.getInstance(currentAccount).removeObserver(holder[0], NotificationCenter.fileLoaded);
            NotificationCenter.getInstance(currentAccount).removeObserver(holder[0], NotificationCenter.fileLoadFailed);
            final java.util.List<Runnable> callbacks;
            synchronized (prefetchCallbacks) {
                callbacks = prefetchCallbacks.remove(attachFileName);
            }

            if (id == NotificationCenter.fileLoaded) {
                Utilities.globalQueue.postRunnable(() -> {
                    File file = null;
                    if (finalMsg != null) {
                        file = FileLoader.getInstance(currentAccount).getPathToMessage(finalMsg);
                    }
                    if (file == null || !file.exists() || file.length() == 0) {
                        file = FileLoader.getInstance(currentAccount).getPathToAttach(finalDoc, true);
                    }
                    if (file != null && file.exists() && file.length() > 0) {
                        String icon = PluginIcons.extractIconFromFile(file, plugin.icon);
                        if (!TextUtils.isEmpty(icon)) {
                            plugin.icon = icon;
                            if (prefs != null) {
                                prefs.edit()
                                        .putString("plugin_icon_" + targetId, icon)
                                        .putString("plugin_icon_" + targetNormId, icon)
                                        .apply();
                            }
                            if (callbacks != null && !callbacks.isEmpty()) {
                                AndroidUtilities.runOnUIThread(() -> {
                                    for (Runnable cb : callbacks) {
                                        if (cb != null) cb.run();
                                    }
                                });
                            }
                        }
                    }
                });
            }
        };
        holder[0] = observer;
        NotificationCenter.getInstance(currentAccount).addObserver(observer, NotificationCenter.fileLoaded);
        NotificationCenter.getInstance(currentAccount).addObserver(observer, NotificationCenter.fileLoadFailed);

        Object parentObject = msg != null ? new MessageObject(currentAccount, msg, false, false) : "plugin_store_icon";
        FileLoader.getInstance(currentAccount).loadFile(finalDoc, parentObject, FileLoader.PRIORITY_LOW, 1);
    }

    private void persistPluginIcon(StorePlugin plugin) {
        if (plugin != null && !TextUtils.isEmpty(plugin.icon)) {
            SharedPreferences.Editor ed = ApplicationLoader.applicationContext
                    .getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE)
                    .edit();
            if (!TextUtils.isEmpty(plugin.id)) {
                ed.putString("plugin_icon_" + plugin.id, plugin.icon);
            }
            String norm = plugin.getNormalizedId();
            if (!TextUtils.isEmpty(norm)) {
                ed.putString("plugin_icon_" + norm, plugin.icon);
            }
            ed.apply();
        }
    }

    private StorePlugin findCandidateWithDocument(StorePlugin plugin) {
        if (plugin == null) return null;
        if (plugin.document != null) return plugin;
        if (plugin.versions != null) {
            for (StorePlugin v : plugin.versions) {
                if (v != null && v.document != null) {
                    return v;
                }
            }
        }
        String normId = plugin.getNormalizedId();
        String strippedId = plugin.getStrippedNormalizedId();
        synchronized (allPlugins) {
            for (StorePlugin p : allPlugins) {
                if (p == null) continue;
                boolean match = (!TextUtils.isEmpty(plugin.id) && plugin.id.equalsIgnoreCase(p.id))
                        || (!TextUtils.isEmpty(normId) && normId.equalsIgnoreCase(p.getNormalizedId()))
                        || (!TextUtils.isEmpty(strippedId) && strippedId.equalsIgnoreCase(p.getStrippedNormalizedId()));
                if (match) {
                    if (p.document != null) return p;
                    if (p.versions != null) {
                        for (StorePlugin pv : p.versions) {
                            if (pv != null && pv.document != null) {
                                return pv;
                            }
                        }
                    }
                }
            }
        }
        return null;
    }

    private void copyResolvedMedia(StorePlugin dst, StorePlugin src) {
        if (dst == null || src == null || dst == src) return;
        if (src.document != null) dst.document = src.document;
        if (src.message != null) dst.message = src.message;
        if (src.chat != null) dst.chat = src.chat;
        if (!TextUtils.isEmpty(src.sourceChannel)) dst.sourceChannel = src.sourceChannel;
        if (!TextUtils.isEmpty(src.channelPost)) dst.channelPost = src.channelPost;
        if (TextUtils.isEmpty(dst.icon) && !TextUtils.isEmpty(src.icon)) dst.icon = src.icon;
    }

    private void triggerInstallDialogForFile(File file) {
        if (file == null || !file.exists() || file.length() <= 0) return;
        String lower = file.getName().toLowerCase(Locale.ROOT);
        final File finalFile = PluginsController.getInstance().isBetaImportPyEnabled() && lower.endsWith(".py")
                ? PluginAutoConverter.autoConvertIfNeeded(file)
                : file;
        AndroidUtilities.runOnUIThread(() -> {
            BaseFragment targetFragment = (getParentActivity() != null && !isFinished) ? this : null;
            PluginsController.getInstance().showInstallDialog(targetFragment, finalFile.getAbsolutePath(), false);
        });
    }

    private void downloadDocumentAndInstall(StorePlugin plugin, StorePlugin docSource) {
        if (plugin == null || docSource == null || docSource.document == null) return;
        persistPluginIcon(plugin);
        copyResolvedMedia(plugin, docSource);

        File path = null;
        if (docSource.message != null) {
            path = FileLoader.getInstance(currentAccount).getPathToMessage(docSource.message);
        }
        if (path == null || !path.exists() || path.length() == 0) {
            path = FileLoader.getInstance(currentAccount).getPathToAttach(docSource.document, true);
        }
        if (path != null && path.exists() && path.length() > 0) {
            plugin.downloading = false;
            updateRows();
            triggerInstallDialogForFile(path);
            return;
        }

        plugin.downloading = true;
        updateRows();

        final String attachFileName = FileLoader.getAttachFileName(docSource.document);
        final TLRPC.Document targetDoc = docSource.document;
        final TLRPC.Message targetMsg = docSource.message;

        final NotificationCenter.NotificationCenterDelegate[] delegateHolder = new NotificationCenter.NotificationCenterDelegate[1];
        NotificationCenter.NotificationCenterDelegate observer = (id, account, args) -> {
            if (args == null || args.length == 0) return;
            String location = (String) args[0];
            if (location == null || !location.equals(attachFileName)) return;

            if (id == NotificationCenter.fileLoaded) {
                NotificationCenter.getInstance(currentAccount).removeObserver(delegateHolder[0], NotificationCenter.fileLoaded);
                NotificationCenter.getInstance(currentAccount).removeObserver(delegateHolder[0], NotificationCenter.fileLoadFailed);
                activeObservers.remove(delegateHolder[0]);
                plugin.downloading = false;
                updateRows();

                File loaded = null;
                if (targetMsg != null) {
                    loaded = FileLoader.getInstance(currentAccount).getPathToMessage(targetMsg);
                }
                if (loaded == null || !loaded.exists() || loaded.length() == 0) {
                    loaded = FileLoader.getInstance(currentAccount).getPathToAttach(targetDoc, true);
                }
                if (loaded != null && loaded.exists() && loaded.length() > 0) {
                    triggerInstallDialogForFile(loaded);
                }
            } else if (id == NotificationCenter.fileLoadFailed) {
                NotificationCenter.getInstance(currentAccount).removeObserver(delegateHolder[0], NotificationCenter.fileLoaded);
                NotificationCenter.getInstance(currentAccount).removeObserver(delegateHolder[0], NotificationCenter.fileLoadFailed);
                activeObservers.remove(delegateHolder[0]);
                plugin.downloading = false;
                updateRows();
                if (getParentActivity() != null) {
                    BulletinFactory.of(this)
                            .createErrorBulletin(getString(R.string.PluginsInstallReadError))
                            .show();
                }
            }
        };
        delegateHolder[0] = observer;
        activeObservers.add(observer);
        NotificationCenter.getInstance(currentAccount).addObserver(observer, NotificationCenter.fileLoaded);
        NotificationCenter.getInstance(currentAccount).addObserver(observer, NotificationCenter.fileLoadFailed);

        Object parentObject = targetMsg != null ? new MessageObject(currentAccount, targetMsg, false, false) : "plugin_store";
        FileLoader.getInstance(currentAccount).loadFile(targetDoc, parentObject, FileLoader.PRIORITY_HIGH, 1);
    }

    private static String[] parseTelegramUsernameAndPostId(String raw) {
        if (TextUtils.isEmpty(raw)) return null;
        String s = raw.trim();
        if (s.startsWith("@")) {
            String u = s.substring(1).trim();
            int slash = u.indexOf('/');
            if (slash > 0) {
                return new String[]{u.substring(0, slash), u.substring(slash + 1)};
            }
            return u.isEmpty() ? null : new String[]{u, null};
        }
        String lower = s.toLowerCase(Locale.ROOT);
        int idx = -1;
        if (lower.startsWith("https://t.me/")) idx = "https://t.me/".length();
        else if (lower.startsWith("http://t.me/")) idx = "http://t.me/".length();
        else if (lower.startsWith("t.me/")) idx = "t.me/".length();
        else if (lower.startsWith("https://telegram.me/")) idx = "https://telegram.me/".length();
        else if (lower.startsWith("http://telegram.me/")) idx = "http://telegram.me/".length();
        if (idx > 0) {
            String rest = s.substring(idx);
            int qIdx = rest.indexOf('?');
            if (qIdx >= 0) rest = rest.substring(0, qIdx);
            int hIdx = rest.indexOf('#');
            if (hIdx >= 0) rest = rest.substring(0, hIdx);
            while (rest.startsWith("/")) rest = rest.substring(1);
            if (rest.startsWith("s/")) rest = rest.substring(2);
            if (rest.isEmpty() || rest.startsWith("+") || rest.startsWith("joinchat/") || rest.startsWith("addstickers/") || rest.startsWith("addlist/") || rest.startsWith("c/")) {
                return null;
            }
            String[] parts = rest.split("/");
            if (parts.length >= 2) {
                return new String[]{parts[0], parts[1]};
            } else if (parts.length == 1 && !parts[0].isEmpty()) {
                return new String[]{parts[0], null};
            }
        }
        if (!s.contains("/") && !s.contains(":") && !s.contains(" ")) {
            return new String[]{s, null};
        }
        return null;
    }

    /**
     * Resolves a Telegram username/post link via TL_contacts_resolveUsername without triggering
     * MessagesController.openByUserName's "No such account" (NoUsernameFound) error bulletin.
     * If the channel/account was renamed or deleted, automatically searches active mirror channels!
     */
    public void openTelegramLinkSafely(String targetUrlOrUsername, StorePlugin fallbackPlugin, boolean installOnResolve) {
        if (TextUtils.isEmpty(targetUrlOrUsername) && fallbackPlugin == null) return;
        Activity act = getParentActivity();
        if (act == null) act = LaunchActivity.instance;
        final Activity finalAct = act;

        String[] parsed = parseTelegramUsernameAndPostId(targetUrlOrUsername);
        if (parsed == null && fallbackPlugin != null) {
            parsed = parseTelegramUsernameAndPostId(fallbackPlugin.channelPost);
            if (parsed == null) parsed = parseTelegramUsernameAndPostId(fallbackPlugin.sourceChannel);
            if (parsed == null) parsed = parseTelegramUsernameAndPostId(fallbackPlugin.link);
            if (parsed == null) parsed = parseTelegramUsernameAndPostId(fallbackPlugin.author);
        }

        if (parsed == null) {
            if (!TextUtils.isEmpty(targetUrlOrUsername) && (targetUrlOrUsername.startsWith("http://") || targetUrlOrUsername.startsWith("https://"))) {
                String lower = targetUrlOrUsername.toLowerCase(Locale.ROOT);
                if (!lower.contains("t.me/") && !lower.contains("telegram.me/")) {
                    if (finalAct != null) {
                        Browser.openUrl(finalAct, targetUrlOrUsername);
                    }
                    return;
                }
            }
            if (fallbackPlugin != null) {
                searchPluginAcrossMirrors(fallbackPlugin, installOnResolve);
            }
            return;
        }

        final String username = parsed[0];
        int parsedMsgId = 0;
        if (!TextUtils.isEmpty(parsed[1])) {
            try {
                parsedMsgId = Integer.parseInt(NON_DIGITS_PATTERN.matcher(parsed[1]).replaceAll(""));
            } catch (Exception ignored) {}
        }
        if (parsedMsgId <= 0 && fallbackPlugin != null && fallbackPlugin.message != null && fallbackPlugin.message.id > 0) {
            parsedMsgId = fallbackPlugin.message.id;
        }
        final int msgId = parsedMsgId;

        if (fallbackPlugin != null && installOnResolve) {
            fallbackPlugin.downloading = true;
            updateRows();
        }

        TLRPC.TL_contacts_resolveUsername req = new TLRPC.TL_contacts_resolveUsername();
        req.username = username;
        ConnectionsManager.getInstance(currentAccount).sendRequest(req, (response, error) -> AndroidUtilities.runOnUIThread(() -> {
            TLRPC.Chat resolvedChat = null;
            TLRPC.User resolvedUser = null;
            if (response instanceof TLRPC.TL_contacts_resolvedPeer) {
                TLRPC.TL_contacts_resolvedPeer peer = (TLRPC.TL_contacts_resolvedPeer) response;
                MessagesController.getInstance(currentAccount).putUsers(peer.users, false);
                MessagesController.getInstance(currentAccount).putChats(peer.chats, false);
                if (!peer.chats.isEmpty()) {
                    resolvedChat = peer.chats.get(0);
                } else if (!peer.users.isEmpty()) {
                    resolvedUser = peer.users.get(0);
                }
            }

            if (resolvedChat != null) {
                final TLRPC.Chat chat = resolvedChat;
                if (fallbackPlugin != null) {
                    fallbackPlugin.chat = chat;
                }
                if (installOnResolve && fallbackPlugin != null) {
                    fetchPluginFromResolvedChat(chat, msgId, fallbackPlugin);
                } else {
                    Bundle args = new Bundle();
                    args.putLong("chat_id", chat.id);
                    if (msgId > 0) {
                        args.putInt("message_id", msgId);
                    }
                    presentFragment(new ChatActivity(args));
                }
            } else if (resolvedUser != null && !installOnResolve) {
                Bundle args = new Bundle();
                args.putLong("user_id", resolvedUser.id);
                presentFragment(new ChatActivity(args));
            } else {
                // Username no longer exists ("Нет такого аккаунта" avoided!) -> fallback to mirror search
                if (fallbackPlugin != null) {
                    searchPluginAcrossMirrors(fallbackPlugin, installOnResolve);
                } else if (getParentActivity() != null) {
                    BulletinFactory.of(this)
                            .createSimpleBulletin(R.drawable.msg_info, "Канал @" + username + " переехал или удалён")
                            .show();
                }
            }
        }));
    }

    private void fetchPluginFromResolvedChat(TLRPC.Chat chat, int msgId, StorePlugin plugin) {
        if (chat == null || plugin == null) return;
        if (msgId > 0) {
            TLRPC.TL_channels_getMessages getReq = new TLRPC.TL_channels_getMessages();
            getReq.channel = MessagesController.getInstance(currentAccount).getInputChannel(chat);
            getReq.id.add(msgId);
            ConnectionsManager.getInstance(currentAccount).sendRequest(getReq, (res, err) -> AndroidUtilities.runOnUIThread(() -> {
                if (res instanceof TLRPC.messages_Messages) {
                    TLRPC.messages_Messages mRes = (TLRPC.messages_Messages) res;
                    for (TLRPC.Message msg : mRes.messages) {
                        if (msg != null && msg.media instanceof TLRPC.TL_messageMediaDocument && msg.media.document != null) {
                            plugin.chat = chat;
                            plugin.message = msg;
                            plugin.document = msg.media.document;
                            downloadDocumentAndInstall(plugin, plugin);
                            return;
                        }
                    }
                }
                // Message had no document or was deleted -> search channel & mirrors by plugin ID/name
                searchPluginAcrossMirrors(plugin, true);
            }));
        } else {
            searchPluginAcrossMirrors(plugin, true);
        }
    }

    private void searchPluginAcrossMirrors(StorePlugin plugin, boolean installWhenFound) {
        if (plugin == null) return;

        // First check if another channel already populated it in allPlugins
        StorePlugin existingDoc = findCandidateWithDocument(plugin);
        if (existingDoc != null && existingDoc.document != null) {
            copyResolvedMedia(plugin, existingDoc);
            plugin.downloading = false;
            updateRows();
            if (installWhenFound) {
                downloadDocumentAndInstall(plugin, existingDoc);
            } else if (plugin.chat != null && plugin.message != null) {
                Bundle args = new Bundle();
                args.putLong("chat_id", plugin.chat.id);
                args.putInt("message_id", plugin.message.id);
                presentFragment(new ChatActivity(args));
            }
            return;
        }

        List<TLRPC.Chat> chatsToSearch = new ArrayList<>(activeSourceChats);
        if (chatsToSearch.isEmpty()) {
            // Resolve configured source channels first, then search
            List<String> sourceChannels = config.getSourceChannels();
            if (sourceChannels.isEmpty()) {
                plugin.downloading = false;
                updateRows();
                if (getParentActivity() != null) {
                    BulletinFactory.of(this)
                            .createSimpleBulletin(R.drawable.msg_info, "Канал автора переехал или удалён, плагин не найден в зеркалах")
                            .show();
                }
                return;
            }
            final int[] pendingResolve = new int[]{sourceChannels.size()};
            for (String chName : sourceChannels) {
                TLRPC.TL_contacts_resolveUsername req = new TLRPC.TL_contacts_resolveUsername();
                req.username = chName;
                ConnectionsManager.getInstance(currentAccount).sendRequest(req, (res, err) -> AndroidUtilities.runOnUIThread(() -> {
                    if (res instanceof TLRPC.TL_contacts_resolvedPeer) {
                        TLRPC.TL_contacts_resolvedPeer r = (TLRPC.TL_contacts_resolvedPeer) res;
                        if (r != null && !r.chats.isEmpty()) {
                            TLRPC.Chat c = r.chats.get(0);
                            if (!containsChat(activeSourceChats, c)) {
                                activeSourceChats.add(c);
                            }
                        }
                    }
                    pendingResolve[0]--;
                    if (pendingResolve[0] <= 0) {
                        executeMirrorSearchForPlugin(plugin, new ArrayList<>(activeSourceChats), installWhenFound);
                    }
                }));
            }
            return;
        }

        executeMirrorSearchForPlugin(plugin, chatsToSearch, installWhenFound);
    }

    private void executeMirrorSearchForPlugin(StorePlugin plugin, List<TLRPC.Chat> chats, boolean installWhenFound) {
        if (chats == null || chats.isEmpty()) {
            plugin.downloading = false;
            updateRows();
            if (getParentActivity() != null) {
                BulletinFactory.of(this)
                        .createSimpleBulletin(R.drawable.msg_info, "Канал автора переехал или удалён, плагин не найден в зеркалах")
                        .show();
            }
            return;
        }

        List<String> queries = new ArrayList<>();
        if (!TextUtils.isEmpty(plugin.id)) {
            queries.add(plugin.getNormalizedId());
        }
        if (!TextUtils.isEmpty(plugin.name)) {
            String clean = cleanPluginName(plugin.name);
            if (!TextUtils.isEmpty(clean) && !queries.contains(clean.toLowerCase(Locale.ROOT))) {
                queries.add(clean);
            }
        }
        if (queries.isEmpty()) {
            queries.add("");
        }
        final String primaryQuery = queries.get(0);

        final int[] remaining = new int[]{chats.size()};
        final boolean[] handled = new boolean[]{false};

        for (TLRPC.Chat chat : chats) {
            searchChatBatch(chat, 0, primaryQuery, () -> {
                if (handled[0]) return;
                StorePlugin cand = findCandidateWithDocument(plugin);
                if (cand != null && cand.document != null) {
                    handled[0] = true;
                    copyResolvedMedia(plugin, cand);
                    plugin.downloading = false;
                    updateRows();
                    if (installWhenFound) {
                        downloadDocumentAndInstall(plugin, cand);
                    } else if (plugin.chat != null && plugin.message != null) {
                        Bundle args = new Bundle();
                        args.putLong("chat_id", plugin.chat.id);
                        args.putInt("message_id", plugin.message.id);
                        presentFragment(new ChatActivity(args));
                    }
                    return;
                }
                remaining[0]--;
                if (remaining[0] <= 0 && !handled[0]) {
                    plugin.downloading = false;
                    updateRows();
                    if (getParentActivity() != null) {
                        BulletinFactory.of(this)
                                .createSimpleBulletin(R.drawable.msg_info, "Канал автора переехал или удалён, плагин временно недоступен")
                                .show();
                    }
                }
            });
        }
    }

    public void openPluginMessage(StorePlugin plugin) {
        if (plugin == null) return;
        persistPluginIcon(plugin);

        StorePlugin docCandidate = findCandidateWithDocument(plugin);
        if (docCandidate != null) {
            copyResolvedMedia(plugin, docCandidate);
        }

        // 1. If we have chat and message objects, open the message directly in-app
        if (plugin.chat != null && plugin.message != null && plugin.message.id > 0) {
            Bundle args = new Bundle();
            args.putLong("chat_id", plugin.chat.id);
            args.putInt("message_id", plugin.message.id);
            presentFragment(new ChatActivity(args));
            return;
        }

        // 2. If we have a document directly, download & install it in-app without navigating to a dead link
        if (plugin.document != null) {
            downloadDocumentAndInstall(plugin, plugin);
            return;
        }

        // 3. Safely resolve channel post / sourceChannel / link / author with automatic mirror fallback
        String target = !TextUtils.isEmpty(plugin.channelPost) ? plugin.channelPost :
                (!TextUtils.isEmpty(plugin.link) ? plugin.link :
                        (!TextUtils.isEmpty(plugin.sourceChannel) ? plugin.sourceChannel : plugin.author));
        openTelegramLinkSafely(target, plugin, true);
    }

    public void downloadAndInstall(StorePlugin plugin) {
        if (plugin == null) return;
        persistPluginIcon(plugin);

        StorePlugin docCandidate = findCandidateWithDocument(plugin);
        if (docCandidate != null && docCandidate.document != null) {
            downloadDocumentAndInstall(plugin, docCandidate);
            return;
        }

        String target = !TextUtils.isEmpty(plugin.channelPost) ? plugin.channelPost :
                (!TextUtils.isEmpty(plugin.link) ? plugin.link :
                        (!TextUtils.isEmpty(plugin.sourceChannel) ? plugin.sourceChannel : plugin.author));
        openTelegramLinkSafely(target, plugin, true);
    }

    public void installInBackground(StorePlugin plugin, Runnable onComplete) {
        if (plugin == null) {
            if (onComplete != null) onComplete.run();
            return;
        }
        persistPluginIcon(plugin);

        StorePlugin docCandidate = findCandidateWithDocument(plugin);
        if (docCandidate == null || docCandidate.document == null) {
            if (onComplete != null) onComplete.run();
            return;
        }

        copyResolvedMedia(plugin, docCandidate);

        File path = null;
        if (docCandidate.message != null) {
            path = FileLoader.getInstance(currentAccount).getPathToMessage(docCandidate.message);
        }
        if (path == null || !path.exists() || path.length() == 0) {
            path = FileLoader.getInstance(currentAccount).getPathToAttach(docCandidate.document, true);
        }
        if (path != null && path.exists() && path.length() > 0) {
            executeBackgroundInstall(plugin, path, onComplete);
            return;
        }

        plugin.downloading = true;
        updateRows();

        final String attachFileName = FileLoader.getAttachFileName(docCandidate.document);
        final TLRPC.Document targetDoc = docCandidate.document;
        final TLRPC.Message targetMsg = docCandidate.message;

        final NotificationCenter.NotificationCenterDelegate[] delegateHolder = new NotificationCenter.NotificationCenterDelegate[1];
        NotificationCenter.NotificationCenterDelegate observer = (id, account, args) -> {
            if (args == null || args.length == 0) return;
            String location = (String) args[0];
            if (location == null || !location.equals(attachFileName)) return;

            if (id == NotificationCenter.fileLoaded) {
                NotificationCenter.getInstance(currentAccount).removeObserver(delegateHolder[0], NotificationCenter.fileLoaded);
                NotificationCenter.getInstance(currentAccount).removeObserver(delegateHolder[0], NotificationCenter.fileLoadFailed);
                activeObservers.remove(delegateHolder[0]);
                plugin.downloading = false;
                updateRows();

                File loaded = null;
                if (targetMsg != null) {
                    loaded = FileLoader.getInstance(currentAccount).getPathToMessage(targetMsg);
                }
                if (loaded == null || !loaded.exists() || loaded.length() == 0) {
                    loaded = FileLoader.getInstance(currentAccount).getPathToAttach(targetDoc, true);
                }
                if (loaded != null && loaded.exists() && loaded.length() > 0) {
                    executeBackgroundInstall(plugin, loaded, onComplete);
                } else {
                    if (onComplete != null) onComplete.run();
                }
            } else if (id == NotificationCenter.fileLoadFailed) {
                NotificationCenter.getInstance(currentAccount).removeObserver(delegateHolder[0], NotificationCenter.fileLoaded);
                NotificationCenter.getInstance(currentAccount).removeObserver(delegateHolder[0], NotificationCenter.fileLoadFailed);
                activeObservers.remove(delegateHolder[0]);
                plugin.downloading = false;
                updateRows();
                if (onComplete != null) onComplete.run();
            }
        };
        delegateHolder[0] = observer;
        activeObservers.add(observer);
        NotificationCenter.getInstance(currentAccount).addObserver(observer, NotificationCenter.fileLoaded);
        NotificationCenter.getInstance(currentAccount).addObserver(observer, NotificationCenter.fileLoadFailed);

        Object parentObject = targetMsg != null ? new MessageObject(currentAccount, targetMsg, false, false) : "plugin_store";
        FileLoader.getInstance(currentAccount).loadFile(targetDoc, parentObject, FileLoader.PRIORITY_HIGH, 1);
    }

    private void executeBackgroundInstall(StorePlugin plugin, File file, Runnable onComplete) {
        String lower = file.getName().toLowerCase(Locale.ROOT);
        final File finalFile = PluginsController.getInstance().isBetaImportPyEnabled() && lower.endsWith(".py")
                ? PluginAutoConverter.autoConvertIfNeeded(file)
                : file;
        PluginsController.getInstance().installPlugin(finalFile, true, true, (ok, error, installed) -> {
            AndroidUtilities.runOnUIThread(() -> {
                invalidateInstalledPluginsCache();
                updateRows();
                if (ok && installed != null) {
                    if (getParentActivity() != null) {
                        try {
                            BulletinFactory.of(this)
                                    .createSimpleBulletin(R.raw.done, "Плагин «" + (installed.name != null ? installed.name : plugin.name) + "» обновлён")
                                    .show();
                        } catch (Exception ignored) {}
                    }
                }
                if (onComplete != null) onComplete.run();
            });
        });
    }

    public static void checkBackgroundUpdates(int currentAccount, boolean silent, Utilities.Callback<Integer> onComplete) {
        PluginStoreConfig cfg = PluginStoreConfig.getInstance();
        List<String> channels = cfg.getSourceChannels();
        if (channels == null || channels.isEmpty()) {
            if (onComplete != null) onComplete.run(0);
            return;
        }

        ensureInstalledPluginsSnap();
        if (installedByExactId.isEmpty()) {
            if (onComplete != null) onComplete.run(0);
            return;
        }

        final int[] pending = new int[]{channels.size()};
        final int[] updatesFound = new int[]{0};

        for (String ch : channels) {
            String clean = ch.startsWith("@") ? ch.substring(1) : ch;
            TLObject obj = MessagesController.getInstance(currentAccount).getUserOrChat(clean);
            if (obj instanceof TLRPC.Chat) {
                TLRPC.Chat chat = (TLRPC.Chat) obj;
                TLRPC.InputPeer inputPeer = MessagesController.getInstance(currentAccount).getInputPeer(chat);
                if (inputPeer != null) {
                    TLRPC.TL_messages_search sReq = new TLRPC.TL_messages_search();
                    sReq.peer = inputPeer;
                    sReq.filter = new TLRPC.TL_inputMessagesFilterDocument();
                    sReq.q = "";
                    sReq.offset_id = 0;
                    sReq.limit = 40;
                    ConnectionsManager.getInstance(currentAccount).sendRequest(sReq, (res, err) -> {
                        if (res instanceof TLRPC.messages_Messages) {
                            TLRPC.messages_Messages mRes = (TLRPC.messages_Messages) res;
                            for (TLRPC.Message msg : mRes.messages) {
                                if (msg != null && msg.media instanceof TLRPC.TL_messageMediaDocument) {
                                    TLRPC.Document doc = ((TLRPC.TL_messageMediaDocument) msg.media).document;
                                    String fName = FileLoader.getDocumentFileName(doc);
                                    if (fName != null && (fName.endsWith(".plugin") || fName.endsWith(".py") || fName.endsWith(".eaf") || fName.endsWith(".elyx"))) {
                                        StorePlugin sp = new StorePlugin();
                                        sp.id = fName.replaceAll("\\.[^.]+$", "").toLowerCase(Locale.ROOT).replace(" ", "_");
                                        sp.name = cleanPluginName(fName);
                                        sp.version = extractVersion(fName, msg.message);
                                        sp.document = doc;
                                        sp.message = msg;
                                        sp.chat = chat;
                                        if (sp.isInstalled() && sp.hasUpdate()) {
                                            updatesFound[0]++;
                                            if (cfg.isAutoUpdateEnabled()) {
                                                FileLoader.getInstance(currentAccount).loadFile(doc, new MessageObject(currentAccount, msg, false, false), FileLoader.PRIORITY_LOW, 1);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        AndroidUtilities.runOnUIThread(() -> {
                            pending[0]--;
                            if (pending[0] <= 0) {
                                if (onComplete != null) onComplete.run(updatesFound[0]);
                            }
                        });
                    });
                    continue;
                }
            }
            pending[0]--;
            if (pending[0] <= 0) {
                if (onComplete != null) onComplete.run(updatesFound[0]);
            }
        }
    }



    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        if (uiRefreshRunnable != null) {
            AndroidUtilities.cancelRunOnUIThread(uiRefreshRunnable);
            uiRefreshRunnable = null;
        }
        if (deepSearchRunnable != null) {
            AndroidUtilities.cancelRunOnUIThread(deepSearchRunnable);
            deepSearchRunnable = null;
        }
        if (saveCacheRunnable != null) {
            AndroidUtilities.cancelRunOnUIThread(saveCacheRunnable);
            saveCacheRunnable = null;
        }
        for (NotificationCenter.NotificationCenterDelegate obs : activeObservers) {
            NotificationCenter.getInstance(currentAccount).removeObserver(obs, NotificationCenter.fileLoaded);
            NotificationCenter.getInstance(currentAccount).removeObserver(obs, NotificationCenter.fileLoadFailed);
        }
        activeObservers.clear();
    }

    public void showInstalledOptions(StorePlugin plugin) {
        Activity act = getParentActivity();
        if (act == null) return;

        CharSequence[] items = new CharSequence[]{
                getString(R.string.PluginSettingsTitle),
                getString(R.string.PluginPermissions),
                getString(R.string.PluginsInstallAction)
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(act);
        builder.setTitle(plugin.name != null ? plugin.name : plugin.id);
        builder.setItems(items, (dialog, which) -> {
            if (which == 0) {
                Plugin p = PluginsController.getInstance().getPlugin(plugin.id);
                if (p == null) {
                    String norm = normalizePluginId(plugin.id);
                    for (Plugin pl : PluginsController.getInstance().getPlugins().values()) {
                        if (pl != null && normalizePluginId(pl.getId()).equalsIgnoreCase(norm)) {
                            p = pl;
                            break;
                        }
                    }
                }
                if (p != null) {
                    app.exteraless.plugins.PythonPluginsEngine.getInstance().openPluginSettings(p, this);
                }
            } else if (which == 1) {
                String targetId = plugin.id;
                if (PluginsController.getInstance().getPlugin(targetId) == null) {
                    String norm = normalizePluginId(targetId);
                    for (Plugin pl : PluginsController.getInstance().getPlugins().values()) {
                        if (pl != null && normalizePluginId(pl.getId()).equalsIgnoreCase(norm)) {
                            targetId = pl.getId();
                            break;
                        }
                    }
                }
                presentFragment(new PluginPermissionsActivity(targetId));
            } else if (which == 2) {
                downloadAndInstall(plugin);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void updateRows() {
        if (getContext() == null && getParentActivity() == null) {
            return;
        }
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        invalidateInstalledPluginsCache();
        resolveKnownChannels();
        if (chipsLayout != null && getContext() != null) {
            buildChips(getContext());
        }
        updateRows();
    }

    private static String readStream(InputStream in) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int read;
        while ((read = in.read(buf)) > 0) {
            out.write(buf, 0, read);
        }
        return out.toString("UTF-8");
    }

    public interface StorePluginDelegate {
        void onInstallClick(StorePlugin plugin);
        void onInstalledClick(StorePlugin plugin);
        void onAuthorClick(StorePlugin plugin);
        void onCardClick(StorePlugin plugin);
    }

    private static final class StorePluginItemFactory extends UItem.UItemFactory<StorePluginCell> {
        static {
            setup(new StorePluginItemFactory());
        }

        @Override
        public StorePluginCell createView(Context context, RecyclerListView listView,
                                          int currentAccount, int classGuid,
                                          Theme.ResourcesProvider resourcesProvider) {
            return new StorePluginCell(context);
        }

        @Override
        public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter,
                             UniversalRecyclerView listView) {
            if (view instanceof StorePluginCell && item.object instanceof StorePlugin) {
                StorePluginCell cell = (StorePluginCell) view;
                StorePlugin p = (StorePlugin) item.object;
                cell.bind(p, (StorePluginDelegate) item.object2, item.checked);
            }
        }

        @Override
        public boolean equals(UItem first, UItem second) {
            return first.id == second.id;
        }

        @Override
        public boolean contentsEquals(UItem first, UItem second) {
            if (first.object instanceof StorePlugin && second.object instanceof StorePlugin) {
                StorePlugin p1 = (StorePlugin) first.object;
                StorePlugin p2 = (StorePlugin) second.object;
                return first.checked == second.checked
                        && p1.downloading == p2.downloading
                        && TextUtils.equals(p1.version, p2.version)
                        && TextUtils.equals(p1.name, p2.name)
                        && TextUtils.equals(p1.description, p2.description);
            }
            return false;
        }

        static UItem of(StorePlugin p, StorePluginDelegate delegate, boolean listMode) {
            UItem item = UItem.ofFactory(StorePluginItemFactory.class);
            item.object = p;
            item.object2 = delegate;
            item.checked = listMode;
            item.id = p.id != null ? p.id.hashCode() : 0;
            item.transparent = true;
            return item;
        }
    }

    public static class LoadMorePillCell extends FrameLayout {
        private final TextView textView;
        private final ImageView arrowView;
        private final LinearLayout pillContainer;

        public LoadMorePillCell(Context context) {
            super(context);
            setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(8), AndroidUtilities.dp(16), AndroidUtilities.dp(16));

            pillContainer = new LinearLayout(context);
            pillContainer.setOrientation(LinearLayout.HORIZONTAL);
            pillContainer.setGravity(Gravity.CENTER);
            pillContainer.setPadding(AndroidUtilities.dp(20), AndroidUtilities.dp(12), AndroidUtilities.dp(20), AndroidUtilities.dp(12));

            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            if (accent == 0) accent = 0xff00d2b4;
            int accentPressed = Theme.getColor(Theme.key_featuredStickers_addButtonPressed);
            if (accentPressed == 0) accentPressed = 0x3300d2b4;
            pillContainer.setBackground(Theme.createSimpleSelectorRoundRectDrawable(AndroidUtilities.dp(22), accent, accentPressed));

            int textColor = UIUtil.getOnAccentColor(accent);

            textView = new TextView(context);
            textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            textView.setTypeface(AndroidUtilities.bold());
            textView.setTextColor(textColor);
            textView.setGravity(Gravity.CENTER);
            pillContainer.addView(textView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

            arrowView = new ImageView(context);
            arrowView.setImageResource(R.drawable.baseline_keyboard_arrow_down_24);
            arrowView.setColorFilter(new PorterDuffColorFilter(textColor, PorterDuff.Mode.SRC_IN));
            arrowView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            pillContainer.addView(arrowView, LayoutHelper.createLinear(20, 20, Gravity.CENTER_VERTICAL, 6, 0, 0, 0));

            addView(pillContainer, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 44, Gravity.CENTER));
        }

        public void bind(int textResId, Runnable onClick) {
            textView.setText(textResId);
            pillContainer.setOnClickListener(v -> {
                if (onClick != null) {
                    onClick.run();
                }
            });
        }
    }

    private static final class LoadMorePillItemFactory extends UItem.UItemFactory<LoadMorePillCell> {
        static {
            setup(new LoadMorePillItemFactory());
        }

        @Override
        public LoadMorePillCell createView(Context context, RecyclerListView listView,
                                          int currentAccount, int classGuid,
                                          Theme.ResourcesProvider resourcesProvider) {
            return new LoadMorePillCell(context);
        }

        @Override
        public void bindView(View view, UItem item, boolean divider, UniversalAdapter adapter,
                             UniversalRecyclerView listView) {
            if (view instanceof LoadMorePillCell) {
                LoadMorePillCell cell = (LoadMorePillCell) view;
                int textRes = item.intValue;
                Runnable onClick = (Runnable) item.object;
                cell.bind(textRes, onClick);
            }
        }

        @Override
        public boolean equals(UItem first, UItem second) {
            return first.id == second.id;
        }

        @Override
        public boolean contentsEquals(UItem first, UItem second) {
            return first.intValue == second.intValue;
        }

        static UItem of(int textResId, Runnable onClick) {
            UItem item = UItem.ofFactory(LoadMorePillItemFactory.class);
            item.id = -999;
            item.intValue = textResId;
            item.object = onClick;
            item.transparent = true;
            return item;
        }
    }

    public static class StorePluginCell extends FrameLayout {
        private final LinearLayout card;
        private final FrameLayout iconContainer;
        private final LinearLayout textColumn;
        private final BackupImageView iconView;
        private final ImageView defaultIconView;
        private final TextView nameView;
        private boolean listMode = false;
        private final TextView typeBadge;
        private final TextView subView;
        private final TextView descView;
        private final TextView tagsView;
        private final TextView actionButton;
        private final TextView openButton;
        private StorePlugin plugin;
        private StorePluginDelegate delegate;
        private boolean isIconLoaded = false;

        public StorePluginCell(Context context) {
            super(context);
            setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
            setPadding(dp(4), dp(4), dp(4), dp(4));

            card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setGravity(Gravity.LEFT);
            int cardRippleColor = Theme.multAlpha(Theme.getColor(Theme.key_featuredStickers_addButton), 0.10f);
            card.setBackground(Theme.createSimpleSelectorRoundRectDrawable(dp(16), Color.TRANSPARENT, cardRippleColor));
            card.setPadding(dp(6), dp(6), dp(6), dp(6));
            card.setOnClickListener(v -> {
                if (delegate != null && plugin != null) {
                    delegate.onCardClick(plugin);
                }
            });
            addView(card, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            // Aurora / Play Store squircle icon
            iconContainer = new FrameLayout(context);
            GradientDrawable iconBg = new GradientDrawable();
            iconBg.setCornerRadius(dp(16));
            iconBg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
            iconContainer.setBackground(iconBg);

            defaultIconView = new ImageView(context);
            int accentInit = Theme.getColor(Theme.key_featuredStickers_addButton);
            if (accentInit == 0) accentInit = 0xff00d2b4;
            defaultIconView.setImageDrawable(PluginIcons.createCategoryFallbackDrawable(context, null, accentInit, 16));
            defaultIconView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            iconContainer.addView(defaultIconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            iconView = new BackupImageView(context);
            iconView.setRoundRadius(dp(16));
            iconView.setVisibility(GONE);
            iconContainer.addView(iconView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));
            card.addView(iconContainer, LayoutHelper.createLinear(68, 68, Gravity.LEFT));

            textColumn = new LinearLayout(context);
            textColumn.setOrientation(LinearLayout.VERTICAL);
            card.addView(textColumn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));

            // Plugin Title (left-aligned under icon, max 2 lines — Aurora Store 5280.png)
            nameView = new TextView(context);
            nameView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            nameView.setTypeface(AndroidUtilities.bold());
            nameView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
            nameView.setGravity(Gravity.LEFT);
            nameView.setLines(2);
            nameView.setMaxLines(2);
            nameView.setEllipsize(TextUtils.TruncateAt.END);
            textColumn.addView(nameView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            // Subtitle shown ONLY in search list mode (5282.png)
            subView = new TextView(context);
            subView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            subView.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            subView.setSingleLine(true);
            subView.setEllipsize(TextUtils.TruncateAt.END);
            subView.setVisibility(GONE);
            textColumn.addView(subView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 2, 0, 0));

            // Unused legacy views kept detached/hidden
            typeBadge = new TextView(context);
            typeBadge.setVisibility(GONE);
            descView = new TextView(context);
            descView.setVisibility(GONE);
            tagsView = new TextView(context);
            tagsView.setVisibility(GONE);
            openButton = new TextView(context);
            openButton.setVisibility(GONE);
            actionButton = new TextView(context);
            actionButton.setVisibility(GONE);
        }

        @Override
        protected void onAttachedToWindow() {
            super.onAttachedToWindow();
            if (plugin != null && !isIconLoaded) {
                loadIcon();
            }
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            unloadIcon();
        }

        private void unloadIcon() {
            isIconLoaded = false;
            iconView.setTag(null);
            iconView.clearImage();
            iconView.setColorFilter(null);
            iconView.setEmojiColorFilter(null);
            iconView.setAnimatedEmojiDrawable(null);
            iconView.setImageDrawable(null);
            iconView.setVisibility(GONE);
            defaultIconView.setVisibility(VISIBLE);
        }

        private void loadIcon() {
            if (plugin == null) {
                return;
            }
            if (!isAttachedToWindow()) {
                return;
            }
            if (isIconLoaded && iconView.getImageReceiver().getDrawable() != null) {
                return;
            }

            isIconLoaded = true;
            iconView.setTag(null);

            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            if (accent == 0) accent = 0xff00d2b4;
            Drawable categoryFallback = PluginIcons.createCategoryFallbackDrawable(getContext(), plugin.category, accent, 18);
            defaultIconView.setImageDrawable(categoryFallback);

            boolean iconApplied = false;
            if (!TextUtils.isEmpty(plugin.icon)) {
                iconApplied = PluginIcons.apply(iconView, plugin.icon, categoryFallback, () -> {
                    iconView.setVisibility(VISIBLE);
                    defaultIconView.setVisibility(GONE);
                });
                if (iconApplied) {
                    iconView.setVisibility(VISIBLE);
                    defaultIconView.setVisibility(GONE);
                }
            }

            if (!iconApplied) {
                if (plugin.document != null && plugin.document.thumbs != null && !plugin.document.thumbs.isEmpty()) {
                    TLRPC.PhotoSize thumbSize = FileLoader.getClosestPhotoSizeWithSize(plugin.document.thumbs, 120);
                    if (thumbSize != null) {
                        iconView.setImage(ImageLocation.getForDocument(thumbSize, plugin.document), "50_50", categoryFallback, plugin.document);
                        iconView.setVisibility(VISIBLE);
                        defaultIconView.setVisibility(GONE);
                        iconApplied = true;
                    }
                }
            }

            if (!iconApplied) {
                String savedIcon = ApplicationLoader.applicationContext.getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE)
                        .getString("plugin_icon_" + plugin.id, null);
                if (TextUtils.isEmpty(savedIcon)) {
                    savedIcon = ApplicationLoader.applicationContext.getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE)
                            .getString("plugin_icon_" + plugin.getNormalizedId(), null);
                }
                if (!TextUtils.isEmpty(savedIcon)) {
                    plugin.icon = savedIcon;
                    iconApplied = PluginIcons.apply(iconView, savedIcon, categoryFallback, () -> {
                        iconView.setVisibility(VISIBLE);
                        defaultIconView.setVisibility(GONE);
                    });
                    if (iconApplied) {
                        iconView.setVisibility(VISIBLE);
                        defaultIconView.setVisibility(GONE);
                    }
                }
            }

            if (!iconApplied) {
                Plugin installed = plugin.findInstalledPlugin();
                if (installed != null) {
                    if (!TextUtils.isEmpty(installed.icon)) {
                        plugin.icon = installed.icon;
                    } else if (!TextUtils.isEmpty(installed.path)) {
                        File instFile = new File(installed.path);
                        if (instFile.exists()) {
                            String extracted = PluginIcons.extractIconFromFile(instFile);
                            if (!TextUtils.isEmpty(extracted)) {
                                plugin.icon = extracted;
                                installed.icon = extracted;
                            }
                        }
                    }
                    if (!TextUtils.isEmpty(plugin.icon)) {
                        iconApplied = PluginIcons.apply(iconView, plugin.icon, categoryFallback, () -> {
                            iconView.setVisibility(VISIBLE);
                            defaultIconView.setVisibility(GONE);
                        });
                        if (iconApplied) {
                            iconView.setVisibility(VISIBLE);
                            defaultIconView.setVisibility(GONE);
                        }
                    }
                }
            }

            if (!iconApplied) {
                prefetchPluginIcon(UserConfig.selectedAccount, plugin, () -> {
                    if (isAttachedToWindow() && this.plugin == plugin) {
                        isIconLoaded = false;
                        loadIcon();
                    }
                });
            }

            if (!iconApplied) {
                iconView.setVisibility(GONE);
                defaultIconView.setVisibility(VISIBLE);
            }
        }

        private void applyLayoutMode(boolean isList) {
            if (this.listMode == isList) return;
            this.listMode = isList;
            if (isList) {
                setPadding(dp(8), dp(2), dp(8), dp(2));
                card.setOrientation(LinearLayout.HORIZONTAL);
                card.setGravity(Gravity.CENTER_VERTICAL);
                card.setPadding(dp(8), dp(8), dp(8), dp(8));
                iconContainer.setLayoutParams(LayoutHelper.createLinear(52, 52, Gravity.CENTER_VERTICAL));
                textColumn.setLayoutParams(LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, 14, 0, 0, 0));
                nameView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
                nameView.setLines(1);
                nameView.setMaxLines(1);
                subView.setVisibility(VISIBLE);
            } else {
                setPadding(dp(4), dp(4), dp(4), dp(4));
                card.setOrientation(LinearLayout.VERTICAL);
                card.setGravity(Gravity.LEFT);
                card.setPadding(dp(6), dp(6), dp(6), dp(6));
                iconContainer.setLayoutParams(LayoutHelper.createLinear(68, 68, Gravity.LEFT));
                textColumn.setLayoutParams(LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 6, 0, 0));
                nameView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
                nameView.setLines(2);
                nameView.setMaxLines(2);
                subView.setVisibility(GONE);
            }
        }

        public void bind(StorePlugin p, StorePluginDelegate d, boolean isListMode) {
            applyLayoutMode(isListMode);
            boolean pluginChanged = (this.plugin != p);
            if (pluginChanged) {
                unloadIcon();
            }
            this.plugin = p;
            this.delegate = d;
            nameView.setText(p.name != null ? p.name : p.id);

            int accent = Theme.getColor(Theme.key_featuredStickers_addButton);
            if (accent == 0) accent = 0xff00d2b4;
            int onAccent = UIUtil.getOnAccentColor(accent);

            GradientDrawable tbBg = new GradientDrawable();
            tbBg.setCornerRadius(dp(8));
            if (p.isOpenSource) {
                int badgeColor = Theme.getColor(Theme.key_windowBackgroundWhiteGreenText);
                if (badgeColor == 0) badgeColor = accent;
                tbBg.setColor(Theme.multAlpha(badgeColor, 0.14f));
                typeBadge.setTextColor(badgeColor);
                typeBadge.setText(p.format != null ? p.format : ".plugin");
            } else {
                int grayColor = Theme.getColor(Theme.key_windowBackgroundWhiteGrayText);
                tbBg.setColor(Theme.multAlpha(grayColor, 0.14f));
                typeBadge.setTextColor(grayColor);
                typeBadge.setText(p.format != null ? p.format : ".eaf");
            }
            typeBadge.setBackground(tbBg);

            StringBuilder sub = new StringBuilder();
            if (!TextUtils.isEmpty(p.version)) {
                sub.append("v").append(p.version);
            }
            if (!TextUtils.isEmpty(p.author)) {
                if (sub.length() > 0) sub.append(" • ");
                sub.append(p.author);
            } else if (!TextUtils.isEmpty(p.size)) {
                if (sub.length() > 0) sub.append(" • ");
                sub.append(p.size);
            }
            subView.setText(sub.toString());

            String descText = p.description != null ? p.description.trim() : "";
            descView.setText(!TextUtils.isEmpty(descText) ? descText : (p.size != null ? p.size : ""));
            descView.setVisibility(VISIBLE);

            GradientDrawable btnBg = new GradientDrawable();
            btnBg.setCornerRadius(dp(18));

            if (p.downloading) {
                btnBg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
                actionButton.setBackground(btnBg);
                actionButton.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                actionButton.setText(getString(R.string.PluginsStoreDownloading));
                actionButton.setEnabled(false);
            } else if (p.isInstalled()) {
                if (p.hasUpdate()) {
                    btnBg.setColor(accent);
                    actionButton.setBackground(btnBg);
                    actionButton.setTextColor(onAccent);
                    actionButton.setText(getString(R.string.PluginsStoreUpdate));
                    actionButton.setEnabled(true);
                    actionButton.setOnClickListener(v -> {
                        if (delegate != null) delegate.onInstallClick(p);
                    });
                } else {
                    btnBg.setColor(Theme.getColor(Theme.key_windowBackgroundGray));
                    actionButton.setBackground(btnBg);
                    actionButton.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
                    actionButton.setText(getString(R.string.PluginsStoreInstalled));
                    actionButton.setEnabled(true);
                    actionButton.setOnClickListener(v -> {
                        if (delegate != null) delegate.onInstalledClick(p);
                    });
                }
            } else {
                btnBg.setColor(accent);
                actionButton.setBackground(btnBg);
                actionButton.setTextColor(onAccent);
                actionButton.setText(getString(R.string.PluginsStoreInstall));
                actionButton.setEnabled(true);
                actionButton.setOnClickListener(v -> {
                    if (delegate != null) delegate.onInstallClick(p);
                });
            }

            if (isAttachedToWindow()) {
                if (pluginChanged || !isIconLoaded || (p != null && !TextUtils.isEmpty(p.icon) && iconView.getImageReceiver().getDrawable() == null)) {
                    isIconLoaded = false;
                    loadIcon();
                }
            } else {
                unloadIcon();
            }
        }
    }
}
