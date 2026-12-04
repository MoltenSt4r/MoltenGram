package app.exteraless.backup;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.Utilities;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.EnumSet;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import app.exteraless.plugins.Plugin;
import app.exteraless.plugins.PluginsController;
import tw.nekomimi.nekogram.helpers.SettingsBackupHelper;
import tw.nekomimi.nekogram.utils.FileUtil;
import tw.nekomimi.nekogram.utils.GsonUtil;

/**
 * Единый безопасный бэкап MoltenGram (.molten) + экспорт в формат exteraless (.exteraless.json).
 *
 * Формат .molten — ZIP-архив:
 *   - manifest.json  (версия, список разделов, метаданные плагинов)
 *   - settings.json  (настройки клиента, прошедшие строгий фильтр безопасности)
 *   - plugins/<id>.<ext> (опционально: файлы плагинов без переноса разрешений)
 */
public final class MoltenBackup {

    public static final String EXTENSION = ".molten";
    public static final String EXTERALESS_EXTENSION = ".exteraless.json";
    public static final String FORMAT = "moltengram-backup";

    private static final String MANIFEST_ENTRY = "manifest.json";
    private static final String SETTINGS_ENTRY = "settings.json";
    private static final int MAX_ENTRIES = 200;
    private static final long MAX_ENTRY_SIZE = 32L * 1024 * 1024;
    private static final long MAX_TOTAL_SIZE = 64L * 1024 * 1024;
    private static final long MAX_MANIFEST_SIZE = 8L * 1024 * 1024;
    private static final String[] PLUGIN_EXTENSIONS = {".elyx", ".eaf", ".plugin", ".py"};

    public enum Section {
        APPEARANCE_GENERAL("general", "Основные и оформление", "General & Appearance"),
        MEDIA_PLAYER("media", "Медиа, плеер и субтитры", "Media, Player & Subtitles"),
        PLUGINS("plugins", "Плагины и их настройки", "Plugins & Plugin Settings"),
        TOOLS_NETWORK("tools", "Инструменты, Tor, Shizuku и OTA", "Tools, Tor, Shizuku & OTA"),
        NOTIFICATIONS_AI("notifications_ai", "Уведомления и ИИ", "Notifications & AI");

        public final String id;
        private final String titleRu;
        private final String titleEn;

        Section(String id, String titleRu, String titleEn) {
            this.id = id;
            this.titleRu = titleRu;
            this.titleEn = titleEn;
        }

        public String getTitle(boolean isRu) {
            return isRu ? titleRu : titleEn;
        }

        public static Section fromSpSection(String spSection) {
            if (SettingsBackupHelper.SECTION_MEDIA.equals(spSection)) return MEDIA_PLAYER;
            if (SettingsBackupHelper.SECTION_PLUGINS.equals(spSection)) return PLUGINS;
            if (SettingsBackupHelper.SECTION_TOR.equals(spSection)
                    || SettingsBackupHelper.SECTION_SHIZUKU.equals(spSection)) return TOOLS_NETWORK;
            if (SettingsBackupHelper.SECTION_NOTIFICATIONS.equals(spSection)
                    || SettingsBackupHelper.SECTION_AI.equals(spSection)) return NOTIFICATIONS_AI;
            return APPEARANCE_GENERAL;
        }

        public void addSpSections(Set<String> out) {
            switch (this) {
                case APPEARANCE_GENERAL:
                    out.add(SettingsBackupHelper.SECTION_GENERAL);
                    break;
                case MEDIA_PLAYER:
                    out.add(SettingsBackupHelper.SECTION_MEDIA);
                    break;
                case PLUGINS:
                    out.add(SettingsBackupHelper.SECTION_PLUGINS);
                    break;
                case TOOLS_NETWORK:
                    out.add(SettingsBackupHelper.SECTION_TOR);
                    out.add(SettingsBackupHelper.SECTION_SHIZUKU);
                    break;
                case NOTIFICATIONS_AI:
                    out.add(SettingsBackupHelper.SECTION_NOTIFICATIONS);
                    out.add(SettingsBackupHelper.SECTION_AI);
                    break;
            }
        }
    }

    public static final class PluginEntry {
        public final String id;
        public final String name;
        public final String file;
        public final boolean enabled;
        public final String settings;

        PluginEntry(String id, String name, String file, boolean enabled, String settings) {
            this.id = id;
            this.name = name;
            this.file = file;
            this.enabled = enabled;
            this.settings = settings;
        }
    }

    public static final class ParsedMolten {
        public final String appVersion;
        public final long createdAt;
        public final boolean includesPersonalData;
        public final JsonObject settingsJson;
        public final Set<Section> availableSections;
        public final List<PluginEntry> plugins;

        ParsedMolten(String appVersion, long createdAt, boolean includesPersonalData,
                     JsonObject settingsJson, Set<Section> availableSections, List<PluginEntry> plugins) {
            this.appVersion = appVersion;
            this.createdAt = createdAt;
            this.includesPersonalData = includesPersonalData;
            this.settingsJson = settingsJson;
            this.availableSections = availableSections;
            this.plugins = plugins;
        }
    }

    public interface ImportCallback {
        void onComplete(boolean settingsImported, int pluginsImported, int pluginsTotal);
    }

    private MoltenBackup() {
    }

    public static File exportMolten(Set<Section> sections, boolean includePersonalData) throws Exception {
        if (sections == null || sections.isEmpty()) {
            throw new IllegalArgumentException("No sections selected");
        }
        Set<String> spSections = new HashSet<>();
        for (Section s : sections) {
            s.addSpSections(spSections);
        }

        String settingsStr = SettingsBackupHelper.backupSettingsJson(false, 2, includePersonalData, spSections);
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(new Date());
        File out = new File(AndroidUtilities.getCacheDir(), "moltengram-" + stamp + EXTENSION);

        try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(out))) {
            zip.putNextEntry(new ZipEntry(SETTINGS_ENTRY));
            zip.write(settingsStr.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();

            JSONArray pluginsArray = new JSONArray();
            if (sections.contains(Section.PLUGINS)) {
                PluginsController controller = PluginsController.getInstance();
                for (Plugin plugin : controller.getPluginsSnapshot()) {
                    if (plugin == null || !isSafePluginId(plugin.id)) {
                        continue;
                    }
                    String path = controller.getPluginPath(plugin.id);
                    File file = path == null ? null : new File(path);
                    String ext = file != null && file.isFile() ? pluginExtensionOf(file.getName()) : null;
                    if (ext == null || file.length() > MAX_ENTRY_SIZE) {
                        continue;
                    }
                    String entryName = "plugins/" + plugin.id + ext;
                    zip.putNextEntry(new ZipEntry(entryName));
                    try (InputStream in = new FileInputStream(file)) {
                        copyBounded(in, zip, MAX_ENTRY_SIZE);
                    }
                    zip.closeEntry();

                    JSONObject item = new JSONObject();
                    item.put("id", plugin.id);
                    item.put("name", plugin.getDisplayName());
                    item.put("version", plugin.getVersion());
                    item.put("file", entryName);
                    item.put("enabled", plugin.enabled);
                    try {
                        String exportedSettings = controller.exportPluginSettings(plugin.id);
                        if (exportedSettings != null && !exportedSettings.isEmpty()) {
                            item.put("settings", new JSONObject(exportedSettings));
                        }
                    } catch (Throwable ignored) {
                    }
                    pluginsArray.put(item);
                }
            }

            JSONArray secArray = new JSONArray();
            for (Section s : sections) {
                secArray.put(s.id);
            }

            JSONObject manifest = new JSONObject();
            manifest.put("format", FORMAT);
            manifest.put("version", 1);
            manifest.put("appVersion", BuildConfig.BUILD_VERSION_STRING);
            manifest.put("createdAt", System.currentTimeMillis());
            manifest.put("includesPersonalData", includePersonalData);
            manifest.put("sections", secArray);
            manifest.put("plugins", pluginsArray);

            zip.putNextEntry(new ZipEntry(MANIFEST_ENTRY));
            zip.write(manifest.toString(2).getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        } catch (Exception e) {
            out.delete();
            throw e;
        }
        return out;
    }

    public static File exportExteraless(boolean includePersonalData) throws Exception {
        String json = SettingsBackupHelper.backupExteralessJson(2, includePersonalData);
        String stamp = new SimpleDateFormat("yyyy-MM-dd_HH-mm", Locale.US).format(new Date());
        File out = new File(AndroidUtilities.getCacheDir(), "exteraless-" + stamp + EXTERALESS_EXTENSION);
        FileUtil.writeUtf8String(json, out);
        return out;
    }

    public static ParsedMolten readMolten(File archive) {
        if (archive == null || !archive.isFile()) {
            return null;
        }
        try (ZipFile zip = new ZipFile(archive)) {
            int entryCount = 0;
            long totalSize = 0L;
            Enumeration<? extends ZipEntry> all = zip.entries();
            while (all.hasMoreElements()) {
                ZipEntry e = all.nextElement();
                entryCount++;
                if (entryCount > MAX_ENTRIES) {
                    return null;
                }
                String name = e.getName();
                if (name == null || name.contains("..") || name.startsWith("/") || name.contains("\\")) {
                    return null;
                }
                if (e.getSize() > MAX_ENTRY_SIZE) {
                    return null;
                }
                if (e.getSize() > 0) {
                    totalSize += e.getSize();
                    if (totalSize > MAX_TOTAL_SIZE) {
                        return null;
                    }
                }
            }

            ZipEntry manifestEntry = zip.getEntry(MANIFEST_ENTRY);
            if (manifestEntry == null) {
                return null;
            }
            JSONObject manifest = new JSONObject(readEntryUtf8(zip, manifestEntry, MAX_MANIFEST_SIZE));
            if (!FORMAT.equals(manifest.optString("format"))) {
                return null;
            }

            JsonObject settingsJson = null;
            Set<Section> available = EnumSet.noneOf(Section.class);
            ZipEntry settingsEntry = zip.getEntry(SETTINGS_ENTRY);
            if (settingsEntry != null) {
                String raw = readEntryUtf8(zip, settingsEntry, MAX_MANIFEST_SIZE);
                settingsJson = GsonUtil.toJsonObject(raw);
                if (settingsJson != null) {
                    for (String spName : settingsJson.keySet()) {
                        if (SettingsBackupHelper.isAllowedBackupSp(spName)) {
                            available.add(Section.fromSpSection(SettingsBackupHelper.getSectionForSp(spName)));
                        }
                    }
                }
            }

            List<PluginEntry> plugins = new ArrayList<>();
            JSONArray list = manifest.optJSONArray("plugins");
            if (list != null) {
                for (int i = 0; i < list.length(); i++) {
                    JSONObject item = list.optJSONObject(i);
                    if (item == null) continue;
                    String id = item.optString("id");
                    String file = item.optString("file");
                    String ext = pluginExtensionOf(file);
                    if (!isSafePluginId(id) || ext == null || !file.equals("plugins/" + id + ext)) {
                        continue;
                    }
                    if (zip.getEntry(file) == null) {
                        continue;
                    }
                    JSONObject settings = item.optJSONObject("settings");
                    plugins.add(new PluginEntry(
                            id,
                            item.optString("name", id),
                            file,
                            item.optBoolean("enabled", false),
                            settings == null ? null : settings.toString()
                    ));
                }
            }
            if (!plugins.isEmpty()) {
                available.add(Section.PLUGINS);
            }
            if (available.isEmpty()) {
                return null;
            }

            return new ParsedMolten(
                    manifest.optString("appVersion", ""),
                    manifest.optLong("createdAt", 0L),
                    manifest.optBoolean("includesPersonalData", false),
                    settingsJson,
                    available,
                    plugins
            );
        } catch (Throwable e) {
            FileLog.e("MoltenBackup: not a valid .molten archive", e);
            return null;
        }
    }

    public static void importMolten(File archive, ParsedMolten parsed, Set<Section> selected, ImportCallback callback) {
        Utilities.globalQueue.postRunnable(() -> {
            boolean settingsOk = false;
            try {
                if (parsed.settingsJson != null) {
                    Set<String> allowedSpSections = new HashSet<>();
                    for (Section s : selected) {
                        s.addSpSections(allowedSpSections);
                    }
                    JsonObject filtered = new JsonObject();
                    for (Map.Entry<String, JsonElement> entry : parsed.settingsJson.entrySet()) {
                        String spName = entry.getKey();
                        if (!SettingsBackupHelper.isAllowedBackupSp(spName)) {
                            continue;
                        }
                        String spSec = SettingsBackupHelper.getSectionForSp(spName);
                        if (allowedSpSections.contains(spSec)) {
                            filtered.add(spName, entry.getValue());
                        }
                    }
                    if (filtered.size() > 0) {
                        SettingsBackupHelper.importSettings(filtered);
                        settingsOk = true;
                    }
                }
            } catch (Throwable e) {
                FileLog.e("MoltenBackup: settings import failed", e);
            }

            final boolean finalSettingsOk = settingsOk;
            if (!selected.contains(Section.PLUGINS) || parsed.plugins.isEmpty()) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (callback != null) callback.onComplete(finalSettingsOk, 0, 0);
                });
                return;
            }

            List<PluginEntry> ready = new ArrayList<>();
            List<File> files = new ArrayList<>();
            File dir = new File(AndroidUtilities.getCacheDir(), "molten_plugins_import");
            dir.mkdirs();
            long extractedTotal = 0L;
            try (ZipFile zip = new ZipFile(archive)) {
                for (int i = 0; i < parsed.plugins.size(); i++) {
                    PluginEntry entry = parsed.plugins.get(i);
                    ZipEntry zipEntry = zip.getEntry(entry.file);
                    if (zipEntry == null) continue;
                    String ext = pluginExtensionOf(entry.file);
                    if (ext == null) continue;
                    File target = new File(dir, "plugin_" + i + ext);
                    try (InputStream in = zip.getInputStream(zipEntry);
                         OutputStream out = new FileOutputStream(target)) {
                        extractedTotal += copyBounded(in, out, Math.min(MAX_ENTRY_SIZE, MAX_TOTAL_SIZE - extractedTotal));
                    } catch (Throwable e) {
                        FileLog.e("MoltenBackup: failed extracting " + entry.file, e);
                        target.delete();
                        continue;
                    }
                    ready.add(entry);
                    files.add(target);
                }
            } catch (Throwable e) {
                FileLog.e("MoltenBackup: archive read error", e);
            }

            if (ready.isEmpty()) {
                AndroidUtilities.runOnUIThread(() -> {
                    if (callback != null) callback.onComplete(finalSettingsOk, 0, parsed.plugins.size());
                });
                return;
            }

            PluginsController controller = PluginsController.getInstance();
            final int total = ready.size();
            final int[] doneCount = {0};
            final int[] okCount = {0};
            for (int i = 0; i < total; i++) {
                final PluginEntry entry = ready.get(i);
                final File file = files.get(i);
                // Security: permissions are NEVER restored from backup; only plugin file + settings.
                if (entry.settings != null) {
                    try {
                        controller.replacePluginSettings(entry.id, entry.settings);
                    } catch (Throwable ignored) {
                    }
                }
                controller.installPlugin(file, entry.enabled, false, (ok, error, plugin) -> {
                    file.delete();
                    synchronized (doneCount) {
                        doneCount[0]++;
                        if (ok) {
                            okCount[0]++;
                        }
                        if (doneCount[0] >= total) {
                            final int imported = okCount[0];
                            AndroidUtilities.runOnUIThread(() -> {
                                if (callback != null) {
                                    callback.onComplete(finalSettingsOk, imported, total);
                                }
                            });
                        }
                    }
                });
            }
        });
    }

    private static boolean isSafePluginId(String id) {
        return id != null && !id.isEmpty() && id.length() <= 128 && id.matches("[a-zA-Z0-9._-]+");
    }

    private static String pluginExtensionOf(String name) {
        if (name == null) return null;
        String lower = name.toLowerCase(Locale.ROOT);
        for (String ext : PLUGIN_EXTENSIONS) {
            if (lower.endsWith(ext)) return ext;
        }
        return null;
    }

    private static String readEntryUtf8(ZipFile zip, ZipEntry entry, long limit) throws IOException {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (InputStream in = zip.getInputStream(entry)) {
            copyBounded(in, buffer, limit);
        }
        return new String(buffer.toByteArray(), StandardCharsets.UTF_8);
    }

    private static long copyBounded(InputStream in, OutputStream out, long limit) throws IOException {
        byte[] buf = new byte[8192];
        long total = 0L;
        int read;
        while ((read = in.read(buf)) > 0) {
            total += read;
            if (total > limit) {
                throw new IOException("Archive entry exceeds safe size limit");
            }
            out.write(buf, 0, read);
        }
        return total;
    }
}
