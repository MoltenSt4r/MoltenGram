package app.exteraless.backup;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.net.Uri;
import android.provider.OpenableColumns;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.gson.JsonObject;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import app.exteraless.plugins.PluginsBackup;
import app.exteraless.plugins.PluginsController;
import tw.nekomimi.nekogram.helpers.AppRestartHelper;
import tw.nekomimi.nekogram.helpers.SettingsBackupHelper;
import tw.nekomimi.nekogram.utils.AlertUtil;
import tw.nekomimi.nekogram.utils.FileUtil;
import tw.nekomimi.nekogram.utils.GsonUtil;
import tw.nekomimi.nekogram.utils.ShareUtil;

/**
 * Единый UI экспорта и импорта резервных копий MoltenGram:
 * - MoltenGram (.molten) — все настройки + плагины в одном файле
 * - exteraless (.exteraless.json) — только настройки exteraless
 * - exteraGram (.extera) — только настройки exteraGram
 */
public final class MoltenBackupUi {

    private static final long MAX_INCOMING_BACKUP_BYTES = 64L * 1024 * 1024;

    private MoltenBackupUi() {
    }

    private static boolean isRu() {
        String lang = LocaleController.getInstance().getCurrentLocaleInfo().getLangCode();
        return lang != null && lang.toLowerCase(Locale.ROOT).startsWith("ru");
    }

    public static void showExportChooser(BaseFragment fragment) {
        Activity activity = fragment == null ? null : fragment.getParentActivity();
        if (activity == null) return;
        Theme.ResourcesProvider rp = fragment.getResourceProvider();
        boolean ru = isRu();

        CharSequence[] items = new CharSequence[]{
                ru ? "MoltenGram (.molten) — всё в одном файле" : "MoltenGram (.molten) — all-in-one",
                ru ? "exteraless (.exteraless.json)" : "exteraless (.exteraless.json)",
                ru ? "exteraGram (.extera)" : "exteraGram (.extera)"
        };

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, rp);
        builder.setTitle(getString(R.string.OEGeneralExportEtgSettings));
        builder.setItems(items, (dialog, which) -> {
            if (which == 0) {
                showMoltenExportDialog(fragment);
            } else if (which == 1) {
                showExteralessExportDialog(fragment);
            } else {
                EtgBackupUi.export(fragment);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        fragment.showDialog(builder.create());
    }

    private static void showMoltenExportDialog(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        Theme.ResourcesProvider rp = fragment.getResourceProvider();
        boolean ru = isRu();

        ScrollView scrollView = new ScrollView(activity);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(4), 0, dp(4));
        scrollView.addView(list);

        int pluginCount = 0;
        try {
            pluginCount = PluginsController.getInstance().getPluginsSnapshot().size();
        } catch (Throwable ignored) {
        }

        Map<MoltenBackup.Section, CheckBoxCell> cells = new EnumMap<>(MoltenBackup.Section.class);
        for (MoltenBackup.Section section : MoltenBackup.Section.values()) {
            String title = section.getTitle(ru);
            if (section == MoltenBackup.Section.PLUGINS && pluginCount > 0) {
                title += " (" + pluginCount + ")";
            }
            CheckBoxCell cell = createCheckCell(activity, rp, title, true);
            list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
            cells.put(section, cell);
        }

        View divider = new View(activity);
        divider.setBackgroundColor(Theme.getColor(Theme.key_divider, rp));
        list.addView(divider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1, 16, 6, 16, 6));

        CheckBoxCell personalCell = createCheckCell(
                activity,
                rp,
                ru ? "Личные данные (API-ключи, секреты)" : "Personal data (API keys, secrets)",
                false
        );
        list.addView(personalCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        TextView hint = new TextView(activity);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, rp));
        hint.setGravity(LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT);
        hint.setText(ru
                ? "Пароли, сессии, база AyuGram и разрешения плагинов никогда не сохраняются — файлом .molten безопасно делиться."
                : "Passcodes, sessions, AyuGram history, and plugin permissions are never saved — .molten files are safe to share.");
        list.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 20, 4, 20, 8));

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, rp);
        builder.setTitle(ru ? "Экспорт в .molten" : "Export to .molten");
        builder.setView(scrollView);
        builder.setPositiveButton(ru ? "Экспортировать" : "Export", (dialog, which) -> {
            Set<MoltenBackup.Section> selected = EnumSet.noneOf(MoltenBackup.Section.class);
            for (Map.Entry<MoltenBackup.Section, CheckBoxCell> e : cells.entrySet()) {
                if (e.getValue().isChecked()) {
                    selected.add(e.getKey());
                }
            }
            if (selected.isEmpty()) return;
            boolean includePersonal = personalCell.isChecked();

            AlertDialog progress = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
            progress.setCanCancel(false);
            progress.show();

            Utilities.globalQueue.postRunnable(() -> {
                try {
                    File out = MoltenBackup.exportMolten(selected, includePersonal);
                    AndroidUtilities.runOnUIThread(() -> {
                        try { progress.dismiss(); } catch (Throwable ignored) {}
                        ShareUtil.shareFile(activity, out);
                    });
                } catch (Throwable e) {
                    FileLog.e(e);
                    AndroidUtilities.runOnUIThread(() -> {
                        try { progress.dismiss(); } catch (Throwable ignored) {}
                        AlertUtil.showSimpleAlert(activity, e);
                    });
                }
            });
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        fragment.showDialog(builder.create());
    }

    private static void showExteralessExportDialog(BaseFragment fragment) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) return;
        Theme.ResourcesProvider rp = fragment.getResourceProvider();
        boolean ru = isRu();

        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(4), 0, dp(4));

        CheckBoxCell personalCell = createCheckCell(
                activity,
                rp,
                ru ? "Личные данные (API-ключи, секреты)" : "Personal data (API keys, secrets)",
                false
        );
        list.addView(personalCell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));

        TextView hint = new TextView(activity);
        hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        hint.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, rp));
        hint.setText(ru
                ? "Сохранятся только настройки, совместимые с exteraless (без Tor, Shizuku, OTA и личных данных)."
                : "Exports only settings compatible with exteraless (excludes Tor, Shizuku, OTA, and personal data).");
        list.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 20, 4, 20, 8));

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, rp);
        builder.setTitle(ru ? "Экспорт для exteraless" : "Export for exteraless");
        builder.setView(list);
        builder.setPositiveButton(ru ? "Экспортировать" : "Export", (dialog, which) -> {
            boolean includePersonal = personalCell.isChecked();
            Utilities.globalQueue.postRunnable(() -> {
                try {
                    File out = MoltenBackup.exportExteraless(includePersonal);
                    AndroidUtilities.runOnUIThread(() -> ShareUtil.shareFile(activity, out));
                } catch (Throwable e) {
                    FileLog.e(e);
                    AndroidUtilities.runOnUIThread(() -> AlertUtil.showSimpleAlert(activity, e));
                }
            });
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        fragment.showDialog(builder.create());
    }

    /**
     * Универсальный импорт файла бэкапа (.molten, .extera, .exteraless.json, .nekox-settings.json, .plugins.zip).
     */
    public static void importFile(Activity activity, BaseFragment fragment, File file, String displayName) {
        if (activity == null || file == null || !file.isFile()) return;
        Theme.ResourcesProvider rp = fragment != null ? fragment.getResourceProvider() : null;
        String lower = (displayName != null ? displayName : file.getName()).toLowerCase(Locale.ROOT);

        // 1. Try .molten ZIP bundle first
        MoltenBackup.ParsedMolten molten = MoltenBackup.readMolten(file);
        if (molten != null) {
            showMoltenImportDialog(activity, fragment, rp, file, molten);
            return;
        }

        // 2. Legacy .plugins.zip archive
        List<PluginsBackup.Entry> legacyPlugins = PluginsBackup.read(file);
        if (legacyPlugins != null && !legacyPlugins.isEmpty()) {
            showLegacyPluginsImportDialog(activity, fragment, rp, file, legacyPlugins);
            return;
        }

        // 3. .extera backup
        if (lower.endsWith(EtgBackup.EXTENSION)) {
            if (fragment != null) {
                EtgBackupUi.confirmImport(fragment, file);
            } else {
                importEtgStandalone(activity, rp, file);
            }
            return;
        }

        // 4. .exteraless.json / .nekox-settings.json / generic JSON
        try {
            String raw = FileUtil.readUtf8String(file);
            JsonObject json = GsonUtil.toJsonObject(raw);
            if (json != null && json.size() > 0) {
                SettingsBackupHelper.showImportSectionsDialog(activity, json, rp);
                return;
            }
        } catch (Throwable ignored) {
        }

        // 5. Fallback: try .extera even if extension was stripped by content provider
        if (fragment != null) {
            EtgBackupUi.confirmImport(fragment, file);
        } else {
            importEtgStandalone(activity, rp, file);
        }
    }

    private static void showMoltenImportDialog(Activity activity, BaseFragment fragment, Theme.ResourcesProvider rp,
                                               File archive, MoltenBackup.ParsedMolten parsed) {
        boolean ru = isRu();

        ScrollView scrollView = new ScrollView(activity);
        LinearLayout list = new LinearLayout(activity);
        list.setOrientation(LinearLayout.VERTICAL);
        list.setPadding(0, dp(4), 0, dp(4));
        scrollView.addView(list);

        if (!TextUtils.isEmpty(parsed.appVersion)) {
            TextView meta = new TextView(activity);
            meta.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            meta.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, rp));
            meta.setText((ru ? "Резервная копия MoltenGram " : "MoltenGram backup ") + parsed.appVersion);
            list.addView(meta, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 20, 2, 20, 6));
        }

        Map<MoltenBackup.Section, CheckBoxCell> cells = new EnumMap<>(MoltenBackup.Section.class);
        for (MoltenBackup.Section section : MoltenBackup.Section.values()) {
            if (!parsed.availableSections.contains(section)) continue;
            String title = section.getTitle(ru);
            if (section == MoltenBackup.Section.PLUGINS && !parsed.plugins.isEmpty()) {
                title += " (" + parsed.plugins.size() + ")";
            }
            CheckBoxCell cell = createCheckCell(activity, rp, title, true);
            list.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
            cells.put(section, cell);
        }

        TextView warn = new TextView(activity);
        warn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        warn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText, rp));
        warn.setText(!parsed.plugins.isEmpty()
                ? (ru
                ? "Внимание: выбранные разделы перезапишут текущие настройки. Разрешения плагинов не переносятся — после импорта проверьте и выдайте их вручную."
                : "Warning: selected sections will overwrite current settings. Plugin permissions are never restored — review and grant them manually after import.")
                : (ru
                ? "Выбранные разделы перезапишут текущие настройки клиента. Пароли, сессии и разрешения плагинов не затрагиваются."
                : "Selected sections will overwrite current client settings. Passcodes, sessions, and plugin permissions are never modified."));
        list.addView(warn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 20, 6, 20, 8));

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, rp);
        builder.setTitle(ru ? "Импорт из .molten" : "Import from .molten");
        builder.setView(scrollView);
        builder.setPositiveButton(getString(R.string.Import), (dialog, which) -> {
            Set<MoltenBackup.Section> selected = EnumSet.noneOf(MoltenBackup.Section.class);
            for (Map.Entry<MoltenBackup.Section, CheckBoxCell> e : cells.entrySet()) {
                if (e.getValue().isChecked()) {
                    selected.add(e.getKey());
                }
            }
            if (selected.isEmpty()) return;

            AlertDialog progress = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
            progress.setCanCancel(false);
            progress.show();

            MoltenBackup.importMolten(archive, parsed, selected, (settingsOk, pluginsImported, pluginsTotal) -> {
                try { progress.dismiss(); } catch (Throwable ignored) {}
                StringBuilder msg = new StringBuilder();
                if (settingsOk) {
                    msg.append(getString(R.string.RestartAppToTakeEffect));
                }
                if (pluginsTotal > 0) {
                    if (msg.length() > 0) msg.append("\n\n");
                    msg.append(LocaleController.formatString(R.string.PluginsImportDone, pluginsImported, pluginsTotal));
                }
                if (msg.length() == 0) {
                    msg.append(getString(R.string.OEGeneralImportEtgEmpty));
                }
                AlertDialog.Builder done = new AlertDialog.Builder(activity, rp);
                done.setTitle(getString(R.string.AppName));
                done.setMessage(msg.toString());
                done.setPositiveButton(getString(R.string.OK), (d, w) -> {
                    if (settingsOk) {
                        AppRestartHelper.triggerRebirth(activity, new Intent(activity, LaunchActivity.class));
                    }
                });
                show(activity, fragment, done.create());
            });
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        show(activity, fragment, builder.create());
    }

    private static void showLegacyPluginsImportDialog(Activity activity, BaseFragment fragment, Theme.ResourcesProvider rp,
                                                      File archive, List<PluginsBackup.Entry> entries) {
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, rp);
        builder.setTitle(getString(R.string.PluginsImportAll));
        builder.setMessage(LocaleController.formatString(R.string.PluginsImportConfirm, entries.size()));
        builder.setPositiveButton(getString(R.string.Import), (d, w) -> {
            AlertDialog progress = new AlertDialog(activity, AlertDialog.ALERT_TYPE_SPINNER);
            progress.setCanCancel(false);
            progress.show();
            PluginsBackup.importAll(archive, entries, (imported, total) -> {
                try { progress.dismiss(); } catch (Throwable ignored) {}
                AlertDialog.Builder done = new AlertDialog.Builder(activity, rp);
                done.setTitle(getString(R.string.PluginsImportAll));
                done.setMessage(LocaleController.formatString(R.string.PluginsImportDone, imported, total));
                done.setPositiveButton(getString(R.string.OK), null);
                show(activity, fragment, done.create());
            });
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        show(activity, fragment, builder.create());
    }

    private static void importEtgStandalone(Activity activity, Theme.ResourcesProvider rp, File file) {
        JsonObject parsed = EtgBackup.readBackup(file);
        if (parsed == null) {
            AlertUtil.showSimpleAlert(activity, getString(R.string.OEGeneralImportEtgEmpty));
            return;
        }
        Set<EtgBackup.Category> categories = EtgBackup.summarizeBackup(parsed).keySet();
        if (categories.isEmpty()) {
            AlertUtil.showSimpleAlert(activity, getString(R.string.OEGeneralImportEtgEmpty));
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity, rp);
        builder.setTitle(getString(R.string.OEGeneralImportEtgSettings));
        builder.setMessage(isRu()
                ? "Импортировать настройки из файла exteraGram (.extera)? Текущие настройки будут перезаписаны."
                : "Import settings from exteraGram (.extera) file? Current settings will be overwritten.");
        builder.setPositiveButton(getString(R.string.Import), (d, w) -> {
            try {
                EtgBackup.applyBackup(parsed, categories);
                AlertDialog.Builder done = new AlertDialog.Builder(activity, rp);
                done.setTitle(getString(R.string.AppName));
                done.setMessage(getString(R.string.RestartAppToTakeEffect));
                done.setPositiveButton(getString(R.string.OK), (dd, ww) ->
                        AppRestartHelper.triggerRebirth(activity, new Intent(activity, LaunchActivity.class)));
                done.create().show();
            } catch (Throwable e) {
                AlertUtil.showSimpleAlert(activity, e);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        builder.create().show();
    }

    /**
     * Обработка открытия .molten / .extera / .exteraless.json из файлового менеджера (ACTION_VIEW).
     */
    public static boolean handleViewIntent(Activity activity, Uri uri) {
        if (activity == null || uri == null) {
            return false;
        }
        String name = resolveDisplayName(activity, uri);
        if (TextUtils.isEmpty(name)) {
            return false;
        }
        String lower = name.toLowerCase(Locale.ROOT);
        boolean isBackup = lower.endsWith(MoltenBackup.EXTENSION)
                || lower.endsWith(EtgBackup.EXTENSION)
                || lower.endsWith(MoltenBackup.EXTERALESS_EXTENSION)
                || lower.endsWith(".nekox-settings.json");
        if (!isBackup) {
            return false;
        }

        final String finalName = name;
        Utilities.globalQueue.postRunnable(() -> {
            File cached = copyIncomingToCache(activity, uri, finalName);
            AndroidUtilities.runOnUIThread(() -> {
                if (cached == null) {
                    AlertUtil.showSimpleAlert(activity, getString(R.string.OEGeneralImportEtgEmpty));
                    return;
                }
                importFile(activity, null, cached, finalName);
            });
        });
        return true;
    }

    private static String resolveDisplayName(Context context, Uri uri) {
        String name = null;
        try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
            if (cursor != null && cursor.moveToFirst()) {
                int idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                if (idx >= 0) {
                    name = cursor.getString(idx);
                }
            }
        } catch (Throwable ignored) {
        }
        if (TextUtils.isEmpty(name)) {
            name = uri.getLastPathSegment();
        }
        return name;
    }

    private static File copyIncomingToCache(Context context, Uri uri, String displayName) {
        String ext = ".molten";
        String lower = displayName.toLowerCase(Locale.ROOT);
        if (lower.endsWith(EtgBackup.EXTENSION)) ext = EtgBackup.EXTENSION;
        else if (lower.endsWith(MoltenBackup.EXTERALESS_EXTENSION)) ext = MoltenBackup.EXTERALESS_EXTENSION;
        else if (lower.endsWith(".json")) ext = ".json";

        File target = new File(context.getCacheDir(), "incoming_backup_" + System.currentTimeMillis() + ext);
        InputStream in = null;
        try {
            if ("file".equals(uri.getScheme()) && uri.getPath() != null) {
                File direct = new File(uri.getPath());
                if (direct.canRead()) {
                    in = new FileInputStream(direct);
                }
            }
            if (in == null) {
                in = context.getContentResolver().openInputStream(uri);
            }
            if (in == null) return null;
            try (OutputStream out = new FileOutputStream(target)) {
                byte[] buf = new byte[8192];
                long total = 0L;
                int read;
                while ((read = in.read(buf)) > 0) {
                    total += read;
                    if (total > MAX_INCOMING_BACKUP_BYTES) {
                        target.delete();
                        return null;
                    }
                    out.write(buf, 0, read);
                }
            }
            return target;
        } catch (Throwable e) {
            FileLog.e("MoltenBackupUi: failed copying incoming backup", e);
            target.delete();
            return null;
        } finally {
            try { if (in != null) in.close(); } catch (Throwable ignored) {}
        }
    }

    private static CheckBoxCell createCheckCell(Context context, Theme.ResourcesProvider rp, String text, boolean checked) {
        CheckBoxCell cell = new CheckBoxCell(context, CheckBoxCell.TYPE_CHECK_BOX_DEFAULT, rp);
        cell.setBackground(Theme.getSelectorDrawable(false));
        cell.setText(text, "", checked, false);
        cell.setPadding(LocaleController.isRTL ? dp(16) : dp(8), 0, LocaleController.isRTL ? dp(8) : dp(16), 0);
        cell.setOnClickListener(v -> {
            CheckBoxCell c = (CheckBoxCell) v;
            c.setChecked(!c.isChecked(), true);
        });
        return cell;
    }

    private static void show(Activity activity, BaseFragment fragment, AlertDialog dialog) {
        if (fragment != null) {
            fragment.showDialog(dialog);
        } else if (activity != null && !activity.isFinishing()) {
            dialog.show();
        }
    }
}
