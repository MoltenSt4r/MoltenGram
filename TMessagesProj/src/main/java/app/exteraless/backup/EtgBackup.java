package app.exteraless.backup;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.Utilities;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

import app.exteraless.OpenExteraConfig;
import app.exteraless.accounts.AccountLimits;
import app.exteraless.appearance.AppearanceConfig;
import app.exteraless.chats.ChatsConfig;
import app.exteraless.drawer.MainMenuLayout;
import app.exteraless.general.GeneralConfig;
import app.exteraless.glyph.GlyphConfig;
import app.exteraless.icons.IconPacksConfig;
import app.exteraless.pillstack.PillStackConfig;
import app.exteraless.plugins.PluginsConstants;
import app.exteraless.utils.UtilsConfig;
import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.config.ConfigItem;
import xyz.nextalone.nagram.NaConfig;

/**
 * Импорт и экспорт настроек в формате exteraGram («.extera»).
 *
 * Формат задан com/exteragram/messenger/backup/PreferencesUtils.java 12.9.0: JSON, ключи верхнего
 * уровня — имена файлов SharedPreferences (exteraconfig, pillstackconfig, mainconfig), внутри —
 * имена свойств ExteraConfig. Файл обёрнут {@link InvisibleEncryptor}.
 *
 * Наши ключи называются иначе и часть настроек живёт в NagramX, поэтому связь задаётся таблицей
 * ниже: для каждого ключа exteraGram — чтение нашего значения и запись обратно, с проверкой
 * диапазонов теми же правилами, что у exteraGram (чужой файл считается недоверенным).
 */
public final class EtgBackup {

    public static final String EXTENSION = ".extera";

    private static final String SECTION_EXTERA = "exteraconfig";
    private static final String SECTION_PILLS = "pillstackconfig";
    private static final String SECTION_MAIN = "mainconfig";

    private static final int KIND_BOOL = 0;
    private static final int KIND_INT = 1;
    private static final int KIND_FLOAT = 2;
    private static final int KIND_STRING = 3;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final int RECENT_STICKERS_DEFAULT = 20;
    private static final int RECENT_STICKERS_MAX = 200;

    private static final long MAX_BACKUP_BYTES = 8L * 1024 * 1024;
    private static final int MAX_DECODED_CHARS = 4 * 1024 * 1024;
    private static final int MAX_TOTAL_KEYS = 2000;
    private static final int MAX_STRING_LEN = 16384;

    private static final Pattern SENSITIVE_KEY_PATTERN = Pattern.compile(
            "(user_?id|account|phone|username|nick|lastfm|dialog_?id|chat_?id|channel_?id|peer_?id|owner_?id|"
                    + "token|api_?key|apikey|secret|password|passwd|auth|credential|private_?key|public_?key|"
                    + "push_?service|proxy_?user|proxy_?pass|openai|gemini|claude|deepl|translate_?key|"
                    + "history|search_?history|settings_?helper|save_?path|download_?path|file_?path|dir_?path|"
                    + "device_?id|android_?id|imei|mac_?address|serial|uuid|fcm|ip_?address|"
                    + "custom_emoji_status_user_|bot_sync_|profile_invisible_meta_self_)",
            Pattern.CASE_INSENSITIVE);

    private static final Pattern PATH_VALUE_PATTERN = Pattern.compile(
            "(/storage/|/sdcard/|/data/|/mnt/|file://|content://|[A-Za-z]:\\\\)",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern PHONE_VALUE_PATTERN = Pattern.compile("^\\+?[0-9]{7,15}$");
    private static final Pattern HANDLE_OR_LINK_PATTERN = Pattern.compile(
            "(^|\\s)@[A-Za-z0-9_]{3,}|https?://t\\.me/|t\\.me/",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SECRET_VALUE_PATTERN = Pattern.compile(
            "(sk-[A-Za-z0-9]{16,}|AIza[A-Za-z0-9_-]{20,}|ghp_[A-Za-z0-9]{20,}|"
                    + "\\b\\d{6,12}:[A-Za-z0-9_-]{20,}\\b|Bearer\\s+[A-Za-z0-9._-]+|eyJ[A-Za-z0-9_-]{10,}\\.)",
            Pattern.CASE_INSENSITIVE);

    public enum Category {
        GENERAL("general", R.string.OEGeneralTitle, "General"),
        CHATS("chats", R.string.OpenExteraChats, "Chats"),
        APPEARANCE("appearance", R.string.OEAppearanceTitle, "Appearance"),
        PLAYER("player", R.string.OEPlayerStyleTitle, "Player"),
        GLYPH("glyph", R.string.OEGlyphTitle, "Nothing Glyph"),
        PLUGINS("plugins", R.string.PluginsEngineTitle, "Plugins");

        public final String id;
        private final int titleRes;
        private final String fallbackTitle;

        Category(String id, int titleRes, String fallbackTitle) {
            this.id = id;
            this.titleRes = titleRes;
            this.fallbackTitle = fallbackTitle;
        }

        public String getTitle() {
            try {
                String localized = LocaleController.getString(titleRes);
                if (!TextUtils.isEmpty(localized)) {
                    return localized;
                }
            } catch (Exception ignored) {
            }
            return fallbackTitle;
        }
    }

    private static List<Entry> entries;

    private EtgBackup() {
    }

    private interface Reader {
        JsonElement read();
    }

    private interface Applier {
        void apply(JsonElement value);
    }

    private static final class Entry {
        final Category category;
        final String section;
        final String key;
        final int kind;
        final double min;
        final double max;
        final Predicate<String> stringCheck;
        final Reader reader;
        final Applier applier;

        Entry(Category category, String section, String key, int kind, double min, double max,
              Predicate<String> stringCheck, Reader reader, Applier applier) {
            this.category = category;
            this.section = section;
            this.key = key;
            this.kind = kind;
            this.min = min;
            this.max = max;
            this.stringCheck = stringCheck;
            this.reader = reader;
            this.applier = applier;
        }
    }

    // ---- Публичное API ----

    /** Собирает бэкап в формате exteraGram (все категории). */
    public static String buildBackup(boolean encrypt) {
        return buildBackup(encrypt, EnumSet.allOf(Category.class));
    }

    /** Собирает бэкап только для выбранных категорий со строгой анонимностью. */
    public static String buildBackup(boolean encrypt, Set<Category> categories) {
        ensureConfigsLoaded();
        Set<Category> selected = (categories == null || categories.isEmpty())
                ? EnumSet.noneOf(Category.class)
                : categories;
        JsonObject root = new JsonObject();
        for (Entry entry : entries()) {
            if (!selected.contains(entry.category) || isSensitiveKey(entry.key)) {
                continue;
            }
            JsonElement value;
            try {
                value = entry.reader.read();
            } catch (Exception e) {
                FileLog.e(e);
                continue;
            }
            if (!isSafeToExport(entry, value)) {
                continue;
            }
            JsonObject section = root.getAsJsonObject(entry.section);
            if (section == null) {
                section = new JsonObject();
                root.add(entry.section, section);
            }
            section.add(entry.key, value);
        }
        String json = GSON.toJson(root);
        return encrypt ? InvisibleEncryptor.encode(json) : json;
    }

    public static String generateBackupName() {
        return "exteraless-" + Utilities.generateRandomString(4) + EXTENSION;
    }

    /** Файл похож на бэкап exteraGram: расширение на месте и внутри есть хоть один знакомый ключ. */
    public static boolean isBackup(File file) {
        if (file == null || !file.getName().toLowerCase(Locale.ROOT).endsWith(EXTENSION)) {
            return false;
        }
        JsonObject root = readBackup(file);
        return root != null && countKnownKeys(root) > 0;
    }

    public static JsonObject readBackup(File file) {
        try {
            String content = readAndDecrypt(file);
            if (TextUtils.isEmpty(content)) {
                return null;
            }
            JsonElement parsed = GSON.fromJson(content, JsonElement.class);
            if (parsed == null || !parsed.isJsonObject()) {
                return null;
            }
            JsonObject root = parsed.getAsJsonObject();
            return validateSchema(root) ? root : null;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    /** Сводка по категориям и количеству валидных ключей в импортируемом бэкапе. */
    public static Map<Category, Integer> summarizeBackup(JsonObject root) {
        Map<Category, Integer> summary = new EnumMap<>(Category.class);
        if (!validateSchema(root)) {
            return summary;
        }
        for (Entry entry : entries()) {
            if (isSensitiveKey(entry.key)) {
                continue;
            }
            JsonElement value = valueOf(root, entry);
            if (isSafeToImport(entry, value)) {
                summary.put(entry.category, summary.getOrDefault(entry.category, 0) + 1);
            }
        }
        return summary;
    }

    /** Сколько настроек в файле мы понимаем — заодно проверка, что файл вообще наш. */
    public static int countKnownKeys(JsonObject root) {
        int count = 0;
        for (Integer value : summarizeBackup(root).values()) {
            count += value;
        }
        return count;
    }

    /** Применяет все категории, прошедшие проверку. Возвращает число применённых настроек. */
    public static int applyBackup(JsonObject root) {
        return applyBackup(root, EnumSet.allOf(Category.class));
    }

    /** Применяет только выбранные категории, прошедшие проверку. */
    public static int applyBackup(JsonObject root, Set<Category> categories) {
        if (!validateSchema(root) || categories == null || categories.isEmpty()) {
            return 0;
        }
        ensureConfigsLoaded();
        int applied = 0;
        for (Entry entry : entries()) {
            if (!categories.contains(entry.category) || isSensitiveKey(entry.key)) {
                continue;
            }
            JsonElement value = valueOf(root, entry);
            if (!isSafeToImport(entry, value)) {
                continue;
            }
            try {
                entry.applier.apply(value);
                applied++;
            } catch (Exception e) {
                FileLog.e(e);
            }
        }
        return applied;
    }

    // ---- Чтение и валидация схемы ----

    private static String readAndDecrypt(File file) throws Exception {
        if (file == null || !file.isFile() || !file.canRead()) {
            return null;
        }
        long length = file.length();
        if (length <= 0 || length > MAX_BACKUP_BYTES) {
            return null;
        }
        StringBuilder builder = new StringBuilder((int) Math.min(length, 65536));
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            char[] buf = new char[4096];
            int total = 0;
            int read;
            while ((read = reader.read(buf)) != -1) {
                total += read;
                if (total > MAX_DECODED_CHARS) {
                    return null;
                }
                builder.append(buf, 0, read);
            }
        }
        String content = builder.toString();
        if (InvisibleEncryptor.isEncrypted(content)) {
            String decoded = InvisibleEncryptor.decode(content);
            if (TextUtils.isEmpty(decoded) || decoded.equals(content) || decoded.length() > MAX_DECODED_CHARS) {
                return null;
            }
            return decoded;
        }
        return content;
    }

    private static boolean validateSchema(JsonObject root) {
        if (root == null || root.size() == 0 || root.size() > 32) {
            return false;
        }
        int totalKeys = 0;
        for (Map.Entry<String, JsonElement> sectionEntry : root.entrySet()) {
            JsonElement sectionValue = sectionEntry.getValue();
            if (sectionValue == null || !sectionValue.isJsonObject()) {
                return false;
            }
            JsonObject sectionObj = sectionValue.getAsJsonObject();
            totalKeys += sectionObj.size();
            if (totalKeys > MAX_TOTAL_KEYS) {
                return false;
            }
        }
        return totalKeys > 0;
    }

    private static JsonElement valueOf(JsonObject root, Entry entry) {
        JsonObject section = sectionOf(root, entry.section);
        return section == null ? null : section.get(entry.key);
    }

    /**
     * Секция по имени. У mainconfig бывает суффикс аккаунта (mainconfig2) — exteraGram берёт
     * первую подходящую, повторяем.
     */
    private static JsonObject sectionOf(JsonObject root, String name) {
        if (root == null) {
            return null;
        }
        if (root.has(name) && root.get(name).isJsonObject()) {
            return root.getAsJsonObject(name);
        }
        if (!SECTION_MAIN.equals(name)) {
            return null;
        }
        for (String key : root.keySet()) {
            if (key.matches("^mainconfig\\d+$") && root.get(key).isJsonObject()) {
                return root.getAsJsonObject(key);
            }
        }
        return null;
    }

    // ---- Проверка значений и защита от утечки персональных данных ----

    private static boolean isSensitiveKey(String key) {
        return TextUtils.isEmpty(key) || SENSITIVE_KEY_PATTERN.matcher(key).find();
    }

    private static boolean isSensitiveValue(String value) {
        if (TextUtils.isEmpty(value)) {
            return false;
        }
        return PATH_VALUE_PATTERN.matcher(value).find()
                || PHONE_VALUE_PATTERN.matcher(value.trim()).matches()
                || HANDLE_OR_LINK_PATTERN.matcher(value).find()
                || SECRET_VALUE_PATTERN.matcher(value).find();
    }

    private static boolean isSafeToExport(Entry entry, JsonElement element) {
        return isSafeValue(entry, element);
    }

    private static boolean isSafeToImport(Entry entry, JsonElement element) {
        return isSafeValue(entry, element);
    }

    private static boolean isSafeValue(Entry entry, JsonElement element) {
        if (entry == null || element == null || !isExpected(entry, element)) {
            return false;
        }
        if (entry.kind == KIND_STRING) {
            String str = element.getAsString();
            return !isSensitiveValue(str);
        }
        return true;
    }

    private static boolean isExpected(Entry entry, JsonElement element) {
        if (element == null || !element.isJsonPrimitive()) {
            return false;
        }
        JsonPrimitive primitive = element.getAsJsonPrimitive();
        switch (entry.kind) {
            case KIND_BOOL:
                return primitive.isBoolean();
            case KIND_INT: {
                Integer value = exactInteger(primitive);
                return value != null && value >= entry.min && value <= entry.max;
            }
            case KIND_FLOAT: {
                if (!primitive.isNumber()) {
                    return false;
                }
                float value = primitive.getAsFloat();
                return !Float.isNaN(value) && !Float.isInfinite(value)
                        && value >= entry.min && value <= entry.max;
            }
            case KIND_STRING: {
                if (!primitive.isString()) {
                    return false;
                }
                String value = primitive.getAsString();
                if (value.length() > MAX_STRING_LEN) {
                    return false;
                }
                return entry.stringCheck == null ? !TextUtils.isEmpty(value) : entry.stringCheck.test(value);
            }
            default:
                return false;
        }
    }

    private static Integer exactInteger(JsonPrimitive primitive) {
        if (!primitive.isNumber()) {
            return null;
        }
        try {
            return new BigDecimal(primitive.getAsString()).intValueExact();
        } catch (ArithmeticException | NumberFormatException e) {
            return null;
        }
    }

    // ---- Загрузка наших конфигов ----

    private static void ensureConfigsLoaded() {
        try {
            OpenExteraConfig.init();
            AppearanceConfig.init();
            ChatsConfig.init();
            GeneralConfig.init();
            GlyphConfig.init();
            IconPacksConfig.init();
            UtilsConfig.init();
            PillStackConfig.init();
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    private static SharedPreferences mainPreferences() {
        return ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE);
    }

    private static SharedPreferences pluginPreferences() {
        return ApplicationLoader.applicationContext
                .getSharedPreferences(PluginsConstants.PREFS_NAME, Context.MODE_PRIVATE);
    }

    // ---- Таблица соответствий ----

    private static synchronized List<Entry> entries() {
        if (entries != null) {
            return entries;
        }
        ArrayList<Entry> list = new ArrayList<>();

        bool(list, Category.GENERAL, "disableNumberRounding", NekoConfig.disableNumberRounding);
        bool(list, Category.GENERAL, "formatTimeWithSeconds", NekoConfig.showSeconds);
        bool(list, Category.GENERAL, "relativeLastSeen", OpenExteraConfig.relativeLastSeen);
        bool(list, Category.GENERAL, "filterZalgo", NaConfig.INSTANCE.getZalgoFilter());
        bool(list, Category.GENERAL, "uploadSpeedBoost", NekoConfig.uploadBoost);
        bool(list, Category.GENERAL, "hidePhoneNumber", NekoConfig.hidePhone);
        bool(list, Category.GENERAL, "hideArchiveFolder", NaConfig.INSTANCE.getHideArchive());
        bool(list, Category.GENERAL, "archiveOnPull", NekoConfig.openArchiveOnPull);
        bool(list, Category.GENERAL, "disableUnarchiveSwipe", NaConfig.INSTANCE.getDoNotUnarchiveBySwipe());
        integer(list, Category.GENERAL, "doNotUseProxy", OpenExteraConfig.proxyDisableConditions, 0, 7);
        bool(list, Category.APPEARANCE, "singleCornerRadius", AppearanceConfig.singleCornerRadius);
        bool(list, Category.APPEARANCE, "hideActionBarStatus", AppearanceConfig.hideActionBarStatus);
        bool(list, Category.APPEARANCE, "centerTitle", NaConfig.INSTANCE.getCenterActionBarTitle());
        bool(list, Category.APPEARANCE, "hideStories", NaConfig.INSTANCE.getHideStoriesFromHeader());
        bool(list, Category.APPEARANCE, "hideFloatingButton", NaConfig.INSTANCE.getDisableDialogsFloatingButton());
        bool(list, Category.APPEARANCE, "hideDialogsSearchBar", NaConfig.INSTANCE.getHideDialogsSearchField());
        bool(list, Category.APPEARANCE, "senderMiniAvatars", AppearanceConfig.senderMiniAvatars);
        bool(list, Category.APPEARANCE, "hideAllChats", NekoConfig.hideAllTab);
        bool(list, Category.APPEARANCE, "squareFab", AppearanceConfig.squareFab);
        bool(list, Category.APPEARANCE, "sectionsSeparatedHeaders", AppearanceConfig.separateHeaders);
        bool(list, Category.APPEARANCE, "newLoadingStyle", AppearanceConfig.newLoadingStyle);
        bool(list, Category.APPEARANCE, "newChatHeaderStyle", AppearanceConfig.newChatHeaderStyle);
        bool(list, Category.APPEARANCE, "iosChatHeader", AppearanceConfig.iosChatHeader);
        bool(list, Category.APPEARANCE, "newNavigationBarStyle", AppearanceConfig.newNavigationBarStyle);
        bool(list, Category.APPEARANCE, "iosNavigationBarStyle", AppearanceConfig.iosNavigationBarStyle);
        bool(list, Category.APPEARANCE, "iosFirstFolderOnTabTap", AppearanceConfig.iosFirstFolderOnTabTap);
        bool(list, Category.APPEARANCE, "useSystemFonts", NekoConfig.typeface);
        bool(list, Category.APPEARANCE, "ndotFontHeaders", AppearanceConfig.ndotFontHeaders);
        bool(list, Category.APPEARANCE, "gooeyAvatarAnimation", AppearanceConfig.gooeyAvatarAnimation);
        bool(list, Category.APPEARANCE, "customThemes", AppearanceConfig.customThemes);
        bool(list, Category.APPEARANCE, "glassMessageMenu", AppearanceConfig.glassMessageMenu);
        bool(list, Category.APPEARANCE, "navigationDrawer", AppearanceConfig.navigationDrawer);
        bool(list, Category.APPEARANCE, "immersiveDrawerAnimation", AppearanceConfig.immersiveDrawerAnimation);
        bool(list, Category.APPEARANCE, "showFeedTab", AppearanceConfig.showFeedTab);
        bool(list, Category.CHATS, "hideStickerTime", NekoConfig.hideTimeForSticker);
        bool(list, Category.CHATS, "replyColors", ChatsConfig.replyColors);
        bool(list, Category.CHATS, "replyEmoji", ChatsConfig.replyEmoji);
        bool(list, Category.CHATS, "replyBackground", ChatsConfig.replyBackground);
        bool(list, Category.CHATS, "hideReactionsInPrivateChats", ChatsConfig.hideReactionsInPrivate);
        bool(list, Category.CHATS, "hideReactionsInChannels", ChatsConfig.hideReactionsInChannels);
        bool(list, Category.CHATS, "hideReactionsInGroups", ChatsConfig.hideReactionsInGroups);
        bool(list, Category.CHATS, "disableGreetingSticker", NekoConfig.dontSendGreetingSticker);
        bool(list, Category.CHATS, "hideKeyboardOnScroll", NekoConfig.hideKeyboardOnChatScroll);
        bool(list, Category.CHATS, "addCommaAfterMention", OpenExteraConfig.addCommaAfterMention);
        bool(list, Category.CHATS, "inlineResults", ChatsConfig.inlineMathResult);
        bool(list, Category.CHATS, "inlineMathResult", ChatsConfig.inlineMathCalculator);
        bool(list, Category.CHATS, "inlineCurrencyRates", ChatsConfig.inlineMathCurrency);
        bool(list, Category.CHATS, "inlineUnitConversion", ChatsConfig.inlineMathUnits);
        bool(list, Category.CHATS, "inlineTimeZones", ChatsConfig.inlineMathTimeZones);
        bool(list, Category.CHATS, "inlineDigitGrouping", ChatsConfig.inlineMathGrouping);
        bool(list, Category.CHATS, "hideSendAsPeer", NekoConfig.hideSendAsChannel);
        bool(list, Category.CHATS, "removeMessageTail", ChatsConfig.removeMessageTail);
        bool(list, Category.CHATS, "replaceEditedWithIcon", NaConfig.INSTANCE.getUseEditedIcon());
        bool(list, Category.CHATS, "showOnlineStatus", NaConfig.INSTANCE.getShowOnlineStatus());
        bool(list, Category.CHATS, "hideShareButton", NaConfig.INSTANCE.getHideShareButtonInChannel());
        bool(list, Category.CHATS, "wideChannelPosts", ChatsConfig.wideChannelPosts);
        bool(list, Category.CHATS, "wideFeedPosts", ChatsConfig.wideFeedPosts);
        bool(list, Category.CHATS, "showResultsBeforeVoting", ChatsConfig.showResultsBeforeVoting);
        bool(list, Category.CHATS, "showCopyPhotoButton", NaConfig.INSTANCE.getShowCopyPhoto());
        bool(list, Category.CHATS, "showSaveMessageButton", NekoConfig.showAddToSavedMessages);
        bool(list, Category.CHATS, "showRepeatMessageButton", NekoConfig.showRepeat);
        bool(list, Category.CHATS, "showClearButton", NekoConfig.showDeleteDownloadedFile);
        bool(list, Category.CHATS, "showHistoryButton", NekoConfig.showViewHistory);
        bool(list, Category.CHATS, "showReportButton", NekoConfig.showReport);
        bool(list, Category.CHATS, "showDetailsButton", NekoConfig.showMessageDetails);
        bool(list, Category.CHATS, "groupMessageMenu", NaConfig.INSTANCE.getGroupedMessageMenu());
        bool(list, Category.CHATS, "extendedFramesPerSecond", ChatsConfig.extendedFramesPerSecond);
        bool(list, Category.CHATS, "cameraStabilization", ChatsConfig.cameraStabilization);
        bool(list, Category.CHATS, "cameraMirrorMode", ChatsConfig.cameraMirrorMode);
        bool(list, Category.CHATS, "rememberLastUsedCamera", ChatsConfig.rememberLastUsedCamera);
        bool(list, Category.CHATS, "startWithWideAngleCamera", ChatsConfig.startWithWideAngleCamera);
        bool(list, Category.CHATS, "staticZoom", ChatsConfig.staticZoom);
        bool(list, Category.CHATS, "alwaysSendInHD", ChatsConfig.alwaysSendInHD);
        bool(list, Category.CHATS, "hideCameraTile", ChatsConfig.hideCameraTile);
        bool(list, Category.CHATS, "preferOriginalQuality", ChatsConfig.preferOriginalQuality);
        bool(list, Category.CHATS, "swipeToPip", ChatsConfig.swipeToPip);
        bool(list, Category.CHATS, "unmuteWithVolumeButtons", ChatsConfig.unmuteWithVolumeButtons);
        bool(list, Category.CHATS, "pauseOnMinimizeVideo", NekoConfig.autoPauseVideo);
        bool(list, Category.CHATS, "pauseOnMinimizeVoice", ChatsConfig.pauseOnMinimizeVoice);
        bool(list, Category.CHATS, "pauseOnMinimizeRound", ChatsConfig.pauseOnMinimizeRound);
        bool(list, Category.APPEARANCE, "useSystemIconShape", IconPacksConfig.useSystemIconShape);
        bool(list, Category.GENERAL, "infiniteScrolling", PillStackConfig.infiniteScrolling);

        bool(list, Category.GENERAL, "useGoogleCrashlytics", GeneralConfig.crashReports);

        // Инверсия: у exteraGram тумблер «включено», у NagramX — «выключено».
        boolInverted(list, Category.GENERAL, "inAppVibration", NekoConfig.disableVibration);

        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "tabCounter", KIND_BOOL, 0, 0, null,
                () -> new JsonPrimitive(NaConfig.INSTANCE.getIgnoreUnreadCount().Int()
                        != NekoConfig.DIALOG_FILTER_EXCLUDE_ALL),
                value -> NaConfig.INSTANCE.getIgnoreUnreadCount().setConfigInt(value.getAsBoolean()
                        ? NekoConfig.DIALOG_FILTER_EXCLUDE_NONE
                        : NekoConfig.DIALOG_FILTER_EXCLUDE_ALL)));

        integer(list, Category.APPEARANCE, "titleText", AppearanceConfig.titleText, 0, 3);
        integer(list, Category.GENERAL, "downloadSpeedBoost", GeneralConfig.downloadSpeedBoost, 0, 2);
        list.add(new Entry(Category.GENERAL, SECTION_EXTERA, "maxAccountCount", KIND_INT,
                AccountLimits.MIN_LIMIT, AccountLimits.MAX_LIMIT, null,
                () -> new JsonPrimitive(UserConfig.getMaxAccountCount()),
                value -> UserConfig.setMaxAccountCount(value.getAsInt())));
        integer(list, Category.GENERAL, "tabletMode", NekoConfig.tabletMode, 0, 2);
        integer(list, Category.APPEARANCE, "glassOutlineStyle", AppearanceConfig.glassOutlineStyle, 0, 2);
        bool(list, Category.APPEARANCE, "glassMessages", AppearanceConfig.glassMessages);
        integer(list, Category.APPEARANCE, "glassMessagesOpacity", AppearanceConfig.glassMessagesOpacity, AppearanceConfig.GLASS_MESSAGES_OPACITY_MIN, AppearanceConfig.GLASS_MESSAGES_OPACITY_MAX);
        integer(list, Category.APPEARANCE, "glassMessagesRefraction", AppearanceConfig.glassMessagesRefraction, AppearanceConfig.GLASS_MESSAGES_REFRACTION_MIN, AppearanceConfig.GLASS_MESSAGES_REFRACTION_MAX);
        bool(list, Category.APPEARANCE, "chat3dScroll", AppearanceConfig.chat3dScroll);
        integer(list, Category.APPEARANCE, "chat3dScrollAngle", AppearanceConfig.chat3dScrollAngle, AppearanceConfig.CHAT_3D_SCROLL_ANGLE_MIN, AppearanceConfig.CHAT_3D_SCROLL_ANGLE_MAX);
        integer(list, Category.APPEARANCE, "chat3dScrollSize", AppearanceConfig.chat3dScrollSize, AppearanceConfig.CHAT_3D_SCROLL_SIZE_MIN, AppearanceConfig.CHAT_3D_SCROLL_SIZE_MAX);
        integer(list, Category.APPEARANCE, "chat3dScrollIntensity", AppearanceConfig.chat3dScrollIntensity, 0, 2);
        integer(list, Category.CHATS, "stickerShape", ChatsConfig.stickerShape, 0, 2);
        integer(list, Category.CHATS, "doubleTapSeekDuration", ChatsConfig.doubleTapSeekDuration, 0, 3);
        integer(list, Category.CHATS, "cameraType", ChatsConfig.cameraType, 0, 2);
        integer(list, Category.CHATS, "videoMessagesCamera", NaConfig.INSTANCE.getCameraInVideoMessages(), 0, 2);

        // Провайдеры перевода нумерованы по-разному: 0/1/2/3 у exteraGram против 8/1/3/7 у NagramX.
        remap(list, Category.GENERAL, "translationProvider", NekoConfig.translationProvider, 0, 3,
                new int[]{8, 1, 3, 7}, new int[][]{{8, 0}, {1, 1}, {3, 2}, {7, 3}});
        // Вкладки: exteraGram 0 иконки+текст, 1 текст, 2 иконки; NagramX 0 текст, 1 иконки, 2 микс.
        remap(list, Category.APPEARANCE, "tabIcons", NekoConfig.tabsTitleType, 0, 2,
                new int[]{2, 0, 1}, new int[][]{{0, 1}, {1, 2}, {2, 0}});
        // Действия по двойному тапу: наборы не совпадают, переносим только общие.
        remap(list, Category.CHATS, "doubleTapAction", NaConfig.INSTANCE.getDoubleTapAction(), 0, 8,
                new int[]{0, 2, 4, -1, -1, 5, 6, 10, 3},
                new int[][]{{0, 0}, {1, 1}, {2, 1}, {3, 8}, {4, 2}, {5, 5}, {6, 6}, {10, 7}});
        remap(list, Category.CHATS, "doubleTapActionOutOwner", NaConfig.INSTANCE.getDoubleTapActionOut(), 0, 9,
                new int[]{0, 2, 4, -1, -1, 8, 5, 6, 10, 3},
                new int[][]{{0, 0}, {1, 1}, {2, 1}, {3, 9}, {4, 2}, {5, 6}, {6, 7}, {8, 5}, {10, 8}});

        floatToInt(list, Category.APPEARANCE, "avatarCorners", AppearanceConfig.avatarCorners, 0, 28, 1f);
        floatToInt(list, Category.APPEARANCE, "sectionRadius", AppearanceConfig.sectionRadius, 0, 28, 1f);
        floatToInt(list, Category.APPEARANCE, "predictiveBackIntensity", UtilsConfig.predictiveBackIntensity, 0, 5, 100f);
        floatToInt(list, Category.CHATS, "flashWarmth", ChatsConfig.flashWarmth, 0, 1, 100f);
        floatToInt(list, Category.CHATS, "flashIntensity", ChatsConfig.flashIntensity, 0, 1, 100f);

        decimal(list, Category.CHATS, "stickerSize", NekoConfig.stickerSize, 4, 20);

        text(list, Category.GENERAL, SECTION_EXTERA, "gramTargetCurrency", PillStackConfig.gramTargetCurrency, EtgBackup::isCurrency);
        text(list, Category.GENERAL, SECTION_EXTERA, "btcTargetCurrency", PillStackConfig.btcTargetCurrency, EtgBackup::isCurrency);
        text(list, Category.GENERAL, SECTION_EXTERA, "usdTargetCurrency", PillStackConfig.usdTargetCurrency, EtgBackup::isCurrency);
        text(list, Category.GENERAL, SECTION_EXTERA, "ethTargetCurrency", PillStackConfig.ethTargetCurrency, EtgBackup::isCurrency);
        text(list, Category.GENERAL, SECTION_EXTERA, "eurTargetCurrency", PillStackConfig.eurTargetCurrency, EtgBackup::isCurrency);
        text(list, Category.GENERAL, SECTION_EXTERA, "goldTargetCurrency", PillStackConfig.goldTargetCurrency, EtgBackup::isCurrency);
        text(list, Category.GENERAL, SECTION_PILLS, "activePills", PillStackConfig.activePillsRaw, EtgBackup::isPillsLayout);
        text(list, Category.GENERAL, SECTION_PILLS, "hiddenPills", PillStackConfig.hiddenPillsRaw, EtgBackup::isPillsLayout);

        // «app» у exteraGram и «» у NagramX означают одно и то же — язык приложения.
        list.add(new Entry(Category.GENERAL, SECTION_EXTERA, "targetLang", KIND_STRING, 0, 0,
                value -> value.equalsIgnoreCase("app") || value.matches("^[a-zA-Z]{1,8}(-[a-zA-Z0-9]{1,8})*$"),
                () -> {
                    String value = NekoConfig.translateToLang.String();
                    return new JsonPrimitive(TextUtils.isEmpty(value) ? "app" : value);
                },
                value -> {
                    String text = value.getAsString();
                    NekoConfig.translateToLang.setConfigString("app".equalsIgnoreCase(text) ? "" : text);
                }));

        addMainMenuEntries(list);
        addCompositeEntries(list);
        addPlayerEntries(list);
        addGlyphEntries(list);
        addPluginEntries(list);
        addMainConfigEntries(list);

        entries = list;
        return entries;
    }

    private static void addCompositeEntries(List<Entry> list) {
        // showIdAndDc: 0 скрыть, 1 Telegram API, 2 Bot API. У нас только тумблер.
        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "showIdAndDc", KIND_INT, 0, 2, null,
                () -> new JsonPrimitive(NaConfig.INSTANCE.getIdDcType().Int()),
                value -> NaConfig.INSTANCE.getIdDcType().setConfigInt(value.getAsInt())));

        // springAnimations у нас стало стилем анимации «назад»: 1 — пружина.
        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "springAnimations", KIND_BOOL, 0, 0, null,
                () -> new JsonPrimitive(NaConfig.INSTANCE.getBackAnimationStyle().Int() == 1),
                value -> NaConfig.INSTANCE.getBackAnimationStyle().setConfigInt(value.getAsBoolean() ? 1 : 0)));

        // Стили MD3 у NagramX трёхпозиционные: 0 стандарт, 1 modern, 2 MD3.
        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "newSliderStyle", KIND_BOOL, 0, 0, null,
                () -> new JsonPrimitive(NaConfig.INSTANCE.getSliderStyle().Int() == 2),
                value -> NaConfig.INSTANCE.getSliderStyle().setConfigInt(value.getAsBoolean() ? 2 : 0)));
        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "newSwitchStyle", KIND_BOOL, 0, 0, null,
                () -> new JsonPrimitive(NaConfig.INSTANCE.getSwitchStyle().Int() >= 2),
                value -> NaConfig.INSTANCE.getSwitchStyle().setConfigInt(value.getAsBoolean() ? 3 : 0)));

        // Разделители: 0 скрыт, 1 линия, 2 сегменты. Ноль дублируется в рабочий ключ NagramX.
        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "dividerStyle", KIND_INT, 0, 2, null,
                () -> new JsonPrimitive(AppearanceConfig.dividerStyle.Int()),
                value -> {
                    int style = value.getAsInt();
                    AppearanceConfig.dividerStyle.setConfigInt(style);
                    NaConfig.INSTANCE.getHideDividers().setConfigBool(style == 0);
                }));

        // Кнопка внизу канала: 0 скрыть, 1 «Без звука», 2 «Обсудить».
        list.add(new Entry(Category.CHATS, SECTION_EXTERA, "bottomButton", KIND_INT, 0, 2, null,
                () -> new JsonPrimitive(ChatsConfig.bottomButton.Int()),
                value -> {
                    int index = value.getAsInt();
                    ChatsConfig.bottomButton.setConfigInt(index);
                    NaConfig.INSTANCE.getDisableChannelMuteButton()
                            .setConfigBool(index == ChatsConfig.BOTTOM_BUTTON_HIDE);
                }));

        // Нижняя панель: 0 обычная, 1 скрыта, 2 плавающая. Плавающей у нас нет — она обычная.
        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "bottomNavigationBarMode", KIND_INT, 0, 2, null,
                () -> new JsonPrimitive(NaConfig.INSTANCE.getHideBottomNavigationBar().Bool() ? 1 : 0),
                value -> NaConfig.INSTANCE.getHideBottomNavigationBar()
                        .setConfigBool(value.getAsInt() == 1)));

        // Безлимит недавних стикеров — один тумблер поверх двух ключей NagramX.
        list.add(new Entry(Category.CHATS, SECTION_EXTERA, "unlimitedRecentStickers", KIND_BOOL, 0, 0, null,
                () -> new JsonPrimitive(NekoConfig.maxRecentStickerCount.Int() > RECENT_STICKERS_DEFAULT),
                value -> NekoConfig.maxRecentStickerCount.setConfigInt(
                        value.getAsBoolean() ? RECENT_STICKERS_MAX : RECENT_STICKERS_DEFAULT)));

        // Быстрые действия администратора — поверх пяти пунктов меню чата и пункта меню сообщения.
        list.add(new Entry(Category.CHATS, SECTION_EXTERA, "quickAdminShortcuts", KIND_BOOL, 0, 0, null,
                () -> {
                    for (ConfigItem item : adminShortcutItems()) {
                        if (item.Bool()) {
                            return new JsonPrimitive(true);
                        }
                    }
                    return new JsonPrimitive(false);
                },
                value -> {
                    boolean enabled = value.getAsBoolean();
                    for (ConfigItem item : adminShortcutItems()) {
                        item.setConfigBool(enabled);
                    }
                }));
    }

    private static ConfigItem[] adminShortcutItems() {
        return new ConfigItem[]{
                NaConfig.INSTANCE.getShortcutsAdministrators(),
                NaConfig.INSTANCE.getShortcutsRecentActions(),
                NaConfig.INSTANCE.getShortcutsStatistics(),
                NaConfig.INSTANCE.getShortcutsPermissions(),
                NaConfig.INSTANCE.getShortcutsMembers(),
                NekoConfig.showAdminActions
        };
    }

    /**
     * Боковое меню. У exteraGram два JSON-массива, у нас одна строка «видимые;скрытые»,
     * поэтому обе половины пишутся и читаются согласованно.
     */
    private static void addMainMenuEntries(List<Entry> list) {
        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "mainMenuLayout", KIND_STRING, 0, 0,
                value -> isIdArray(value, true),
                () -> new JsonPrimitive(GSON.toJson(MainMenuLayout.getLayout())),
                value -> MainMenuLayout.save(parseIds(value.getAsString()), MainMenuLayout.getHiddenItems())));
        list.add(new Entry(Category.APPEARANCE, SECTION_EXTERA, "mainMenuHiddenItems", KIND_STRING, 0, 0,
                value -> isIdArray(value, false),
                () -> new JsonPrimitive(GSON.toJson(MainMenuLayout.getHiddenItems())),
                value -> MainMenuLayout.save(MainMenuLayout.getLayout(), parseIds(value.getAsString()))));
    }

    private static void addPlayerEntries(List<Entry> list) {
        bool(list, Category.PLAYER, "OEAppearanceMd3Player", AppearanceConfig.md3Player);
        bool(list, Category.PLAYER, "OEAppearanceMd3MiniPlayer", AppearanceConfig.md3MiniPlayer);
        bool(list, Category.PLAYER, "OEPlayerLrclibAllowed", AppearanceConfig.lrclibAllowed);
        integer(list, Category.PLAYER, "OEPlayerCoverStyle", AppearanceConfig.playerCoverStyle, 0, 3);
        integer(list, Category.PLAYER, "OEPlayerCoverSize", AppearanceConfig.playerCoverSize, 60, 100);
        integer(list, Category.PLAYER, "OEPlayerCoverRadius", AppearanceConfig.playerCoverRadius, 0, 48);
        bool(list, Category.PLAYER, "OEPlayerDiscSpin", AppearanceConfig.playerDiscSpin);
        bool(list, Category.PLAYER, "OEPlayerCoverSwipe", AppearanceConfig.playerCoverSwipe);
        bool(list, Category.PLAYER, "OEPlayerCoverExtend", AppearanceConfig.playerCoverExtend);
        integer(list, Category.PLAYER, "OEPlayerTitleAlign", AppearanceConfig.playerTitleAlign, 0, 1);
        integer(list, Category.PLAYER, "OEPlayerTitleSize", AppearanceConfig.playerTitleSize, 0, 2);
        bool(list, Category.PLAYER, "OEPlayerTitleAbove", AppearanceConfig.playerTitleAbove);
        text(list, Category.PLAYER, SECTION_EXTERA, "OEPlayerOrder", AppearanceConfig.playerOrder,
                value -> value.matches("^$|^[0-2](,[0-2]){0,2}$"));
        bool(list, Category.PLAYER, "OEPlayerShowActions", AppearanceConfig.playerShowActions);
        bool(list, Category.PLAYER, "OEPlayerShowModes", AppearanceConfig.playerShowModes);
        bool(list, Category.PLAYER, "OEPlayerShowLike", AppearanceConfig.playerShowLike);
        bool(list, Category.PLAYER, "OEPlayerShowSource", AppearanceConfig.playerShowSource);
        bool(list, Category.PLAYER, "OEPlayerWavy", AppearanceConfig.playerWavy);
        integer(list, Category.PLAYER, "OEPlayerControlsSize", AppearanceConfig.playerControlsSize, 0, 2);
        integer(list, Category.PLAYER, "OEPlayerActionsStyle", AppearanceConfig.playerActionsStyle, 0, 1);
        integer(list, Category.PLAYER, "OEPlayerColors", AppearanceConfig.playerColors, 0, 1);
        integer(list, Category.PLAYER, "OEPlayerBackground", AppearanceConfig.playerBackground, 0, 2);
        integer(list, Category.PLAYER, "OEAppearancePlayerBackgroundStyle", AppearanceConfig.playerBackgroundStyle, 0, 2);
        integer(list, Category.PLAYER, "OEAppearancePlayerSeekbarStyle", AppearanceConfig.playerSeekbarStyle, 0, 1);
        integer(list, Category.PLAYER, "OEPlayerSeekbarIndicator", AppearanceConfig.playerSeekbarIndicator, 0, 2);
        integer(list, Category.PLAYER, "OEPlayerSeekbarThickness", AppearanceConfig.playerSeekbarThickness, 2, 16);
        integer(list, Category.PLAYER, "OEPlayerWaveAmplitude", AppearanceConfig.playerWaveAmplitude, 1, 16);
        integer(list, Category.PLAYER, "OEPlayerWaveSpeed", AppearanceConfig.playerWaveSpeed, 1, 20);
        integer(list, Category.PLAYER, "OEPlayerMiniCover", AppearanceConfig.playerMiniCover, 0, 2);
        integer(list, Category.PLAYER, "OEPlayerMiniShape", AppearanceConfig.playerMiniShape, 0, 2);
        integer(list, Category.PLAYER, "OEPlayerMiniProgress", AppearanceConfig.playerMiniProgress, 0, 3);
        integer(list, Category.PLAYER, "OEPlayerMiniColors", AppearanceConfig.playerMiniColors, 0, 1);
        bool(list, Category.PLAYER, "OEPlayerMiniCompact", AppearanceConfig.playerMiniCompact);
        bool(list, Category.PLAYER, "OEPlayerMiniArtist", AppearanceConfig.playerMiniArtist);
        bool(list, Category.PLAYER, "OEPlayerMiniPrevious", AppearanceConfig.playerMiniPrevious);
        bool(list, Category.PLAYER, "OEPlayerMiniNext", AppearanceConfig.playerMiniNext);
        bool(list, Category.PLAYER, "OEPlayerMiniClose", AppearanceConfig.playerMiniClose);
        bool(list, Category.PLAYER, "OEPlayerMiniWavy", AppearanceConfig.playerMiniWavy);
        bool(list, Category.PLAYER, "OEPlayerMiniTop", AppearanceConfig.playerMiniTop);
        text(list, Category.PLAYER, SECTION_EXTERA, "OEPlayerActionButtons", AppearanceConfig.playerActionButtons,
                value -> value.matches("^[a-z_,]{1,128}$"));
        bool(list, Category.PLAYER, "OEAppearanceChatMediaSeekbarEnabled", AppearanceConfig.chatMediaSeekbarEnabled);
        bool(list, Category.PLAYER, "OEAppearanceClassicPlayerSeekbarEnabled", AppearanceConfig.classicPlayerSeekbarEnabled);
    }

    private static void addGlyphEntries(List<Entry> list) {
        bool(list, Category.GLYPH, "OEGlyphEnabled", GlyphConfig.enabled);
        bool(list, Category.GLYPH, "OEGlyphNewMessage", GlyphConfig.onNewMessage);
        bool(list, Category.GLYPH, "OEGlyphRecording", GlyphConfig.onRecording);
        bool(list, Category.GLYPH, "OEGlyphCalls", GlyphConfig.onCall);
        bool(list, Category.GLYPH, "OEGlyphScreenOff", GlyphConfig.screenOffOnly);
        bool(list, Category.GLYPH, "OEGlyphMatrixShowIcon", GlyphConfig.matrixShowIcon);
        bool(list, Category.GLYPH, "OEGlyphVideoRecording", GlyphConfig.onVideoRecording);
        bool(list, Category.GLYPH, "OEGlyphRedIndicator", GlyphConfig.redRecordingIndicator);
        integer(list, Category.GLYPH, "OEGlyphCallAnim", GlyphConfig.callAnimationStyle, 0, 2);
        integer(list, Category.GLYPH, "OEGlyphRecordAnim", GlyphConfig.recordingAnimationStyle, 0, 2);
        integer(list, Category.GLYPH, "OEGlyphMessageAnim", GlyphConfig.messageAnimationStyle, 0, 3);
    }

    private static void addPluginEntries(List<Entry> list) {
        pluginFlag(list, Category.PLUGINS, "pluginsSafeMode", PluginsConstants.KEY_SAFE_MODE);
        pluginFlag(list, Category.PLUGINS, "pluginsDevMode", PluginsConstants.KEY_DEVELOPER_MODE);
        pluginFlag(list, Category.PLUGINS, "pluginsCompactView", PluginsConstants.KEY_COMPACT_VIEW);
        pluginFlag(list, Category.PLUGINS, "pluginsDisableArtOpts", PluginsConstants.KEY_COMPATIBILITY_MODE);
        bool(list, Category.PLUGINS, "OEPluginCommandSuggestions", OpenExteraConfig.pluginCommandSuggestions);
        text(list, Category.PLUGINS, SECTION_EXTERA, "OEPluginCommandPrefixes", OpenExteraConfig.pluginCommandPrefixes,
                value -> !TextUtils.isEmpty(value) && value.length() <= 32
                        && value.matches("^[^\\s/@\\\\]{1,32}$"));
    }

    /**
     * mainconfig — настройки самого Telegram. Пишем в тот же файл, что и SharedConfig,
     * и обновляем поля в памяти: перечитывания у SharedConfig нет.
     */
    private static void addMainConfigEntries(List<Entry> list) {
        list.add(new Entry(Category.GENERAL, SECTION_MAIN, "ChatSwipeAction", KIND_INT, 0, 5, null,
                () -> {
                    int value = mainPreferences().getInt("ChatSwipeAction", -1);
                    return value < 0 ? null : new JsonPrimitive(value);
                },
                value -> SharedConfig.updateChatListSwipeSetting(value.getAsInt())));
        list.add(new Entry(Category.APPEARANCE, SECTION_MAIN, "mediaColumnsCount", KIND_INT, 2, 9, null,
                () -> new JsonPrimitive(SharedConfig.mediaColumnsCount),
                value -> SharedConfig.setMediaColumnsCount(value.getAsInt())));
        list.add(new Entry(Category.APPEARANCE, SECTION_MAIN, "bubbleRadius", KIND_INT, 0, 17, null,
                () -> new JsonPrimitive(SharedConfig.bubbleRadius),
                value -> {
                    SharedConfig.bubbleRadius = value.getAsInt();
                    mainPreferences().edit().putInt("bubbleRadius", SharedConfig.bubbleRadius).apply();
                }));
        list.add(new Entry(Category.APPEARANCE, SECTION_MAIN, "fons_size", KIND_INT, 12, 30, null,
                () -> new JsonPrimitive(SharedConfig.fontSize),
                value -> {
                    SharedConfig.fontSize = value.getAsInt();
                    SharedConfig.fontSizeIsDefault = false;
                    mainPreferences().edit().putInt("fons_size", SharedConfig.fontSize).apply();
                }));
    }

    // ---- Строители записей ----

    private static void bool(List<Entry> list, Category category, String key, ConfigItem item) {
        list.add(new Entry(category, SECTION_EXTERA, key, KIND_BOOL, 0, 0, null,
                () -> new JsonPrimitive(item.Bool()),
                value -> item.setConfigBool(value.getAsBoolean())));
    }

    private static void boolInverted(List<Entry> list, Category category, String key, ConfigItem item) {
        list.add(new Entry(category, SECTION_EXTERA, key, KIND_BOOL, 0, 0, null,
                () -> new JsonPrimitive(!item.Bool()),
                value -> item.setConfigBool(!value.getAsBoolean())));
    }

    private static void integer(List<Entry> list, Category category, String key, ConfigItem item, int min, int max) {
        list.add(new Entry(category, SECTION_EXTERA, key, KIND_INT, min, max, null,
                () -> new JsonPrimitive(item.Int()),
                value -> item.setConfigInt(value.getAsInt())));
    }

    /**
     * Значение с разной нумерацией. {@code toOurs} — таблица «значение exteraGram → наше»
     * ({@code -1} = переносить нечего), {@code toEtg} — пары «наше значение, значение exteraGram».
     */
    private static void remap(List<Entry> list, Category category, String key, ConfigItem item, int min, int max,
                              int[] toOurs, int[][] toEtg) {
        list.add(new Entry(category, SECTION_EXTERA, key, KIND_INT, min, max, null,
                () -> {
                    int current = item.Int();
                    for (int[] pair : toEtg) {
                        if (pair[0] == current) {
                            return new JsonPrimitive(pair[1]);
                        }
                    }
                    return null;
                },
                value -> {
                    int index = value.getAsInt();
                    if (index >= 0 && index < toOurs.length && toOurs[index] >= 0) {
                        item.setConfigInt(toOurs[index]);
                    }
                }));
    }

    /** Дробное значение exteraGram против целого у нас: {@code наше = etg * scale}. */
    private static void floatToInt(List<Entry> list, Category category, String key, ConfigItem item,
                                   float min, float max, float scale) {
        list.add(new Entry(category, SECTION_EXTERA, key, KIND_FLOAT, min, max, null,
                () -> new JsonPrimitive(item.Int() / scale),
                value -> item.setConfigInt(Math.round(value.getAsFloat() * scale))));
    }

    private static void decimal(List<Entry> list, Category category, String key, ConfigItem item, float min, float max) {
        list.add(new Entry(category, SECTION_EXTERA, key, KIND_FLOAT, min, max, null,
                () -> new JsonPrimitive(item.Float()),
                value -> item.setConfigFloat(value.getAsFloat())));
    }

    private static void text(List<Entry> list, Category category, String section, String key, ConfigItem item,
                             Predicate<String> check) {
        list.add(new Entry(category, section, key, KIND_STRING, 0, 0, check,
                () -> new JsonPrimitive(item.String()),
                value -> item.setConfigString(value.getAsString())));
    }

    private static void pluginFlag(List<Entry> list, Category category, String key, String prefsKey) {
        list.add(new Entry(category, SECTION_EXTERA, key, KIND_BOOL, 0, 0, null,
                () -> new JsonPrimitive(pluginPreferences().getBoolean(prefsKey, false)),
                value -> pluginPreferences().edit().putBoolean(prefsKey, value.getAsBoolean()).apply()));
    }

    // ---- Проверки строковых значений ----

    private static boolean isCurrency(String value) {
        return value.matches("^[A-Z]{3,5}$");
    }

    private static boolean isPillsLayout(String value) {
        if (TextUtils.isEmpty(value)) {
            return true;
        }
        if (value.length() > 4096) {
            return false;
        }
        ArrayList<Integer> seen = new ArrayList<>();
        for (String part : value.split(",")) {
            int id;
            try {
                id = Integer.parseInt(part.trim());
            } catch (NumberFormatException e) {
                return false;
            }
            if (id <= 0 || id > 100000 || seen.contains(id)) {
                return false;
            }
            seen.add(id);
        }
        return seen.size() <= 100;
    }

    private static boolean isIdArray(String value, boolean allowDivider) {
        try {
            JsonElement parsed = GSON.fromJson(value, JsonElement.class);
            if (parsed == null || !parsed.isJsonArray() || parsed.getAsJsonArray().size() > 100) {
                return false;
            }
            ArrayList<Integer> seen = new ArrayList<>();
            for (JsonElement element : parsed.getAsJsonArray()) {
                if (!element.isJsonPrimitive()) {
                    return false;
                }
                Integer id = exactInteger(element.getAsJsonPrimitive());
                if (id == null) {
                    return false;
                }
                if (id == -1) {
                    if (!allowDivider) {
                        return false;
                    }
                } else if (seen.contains(id)) {
                    return false;
                } else {
                    seen.add(id);
                }
            }
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private static List<Integer> parseIds(String value) {
        ArrayList<Integer> ids = new ArrayList<>();
        try {
            JsonElement parsed = GSON.fromJson(value, JsonElement.class);
            if (parsed != null && parsed.isJsonArray()) {
                for (JsonElement element : parsed.getAsJsonArray()) {
                    Integer id = exactInteger(element.getAsJsonPrimitive());
                    if (id != null) {
                        ids.add(id);
                    }
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return ids;
    }
}
