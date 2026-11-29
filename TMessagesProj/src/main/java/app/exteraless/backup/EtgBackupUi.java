package app.exteraless.backup;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Intent;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import com.google.gson.JsonObject;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.LaunchActivity;

import java.io.File;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import tw.nekomimi.nekogram.helpers.AppRestartHelper;
import tw.nekomimi.nekogram.utils.AlertUtil;
import tw.nekomimi.nekogram.utils.FileUtil;
import tw.nekomimi.nekogram.utils.ShareUtil;

/** Диалоги импорта и экспорта настроек exteraGram: экран настроек и тап по файлу в чате. */
public final class EtgBackupUi {

    private EtgBackupUi() {
    }

    public static void export(BaseFragment fragment) {
        Activity activity = fragment == null ? null : fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        Theme.ResourcesProvider resourcesProvider = fragment.getResourceProvider();

        ScrollView scrollView = new ScrollView(activity);
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        linearLayout.setPadding(0, dp(8), 0, dp(8));
        scrollView.addView(linearLayout);

        Map<EtgBackup.Category, CheckBoxCell> cells = new EnumMap<>(EtgBackup.Category.class);
        for (EtgBackup.Category category : EtgBackup.Category.values()) {
            CheckBoxCell cell = createCategoryCell(activity, resourcesProvider, category.getTitle(), true);
            linearLayout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
            cells.put(category, cell);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, resourcesProvider);
        builder.setTitle(getString(R.string.OEBackupSectionsTitle));
        builder.setView(scrollView);
        builder.setPositiveButton(getString(R.string.OEGeneralExportEtgSettings), (dialog, which) -> {
            Set<EtgBackup.Category> selected = EnumSet.noneOf(EtgBackup.Category.class);
            for (Map.Entry<EtgBackup.Category, CheckBoxCell> entry : cells.entrySet()) {
                if (entry.getValue().isChecked()) {
                    selected.add(entry.getKey());
                }
            }
            if (selected.isEmpty()) {
                return;
            }
            try {
                File file = new File(AndroidUtilities.getCacheDir(), EtgBackup.generateBackupName());
                FileUtil.writeUtf8String(EtgBackup.buildBackup(true, selected), file);
                ShareUtil.shareFile(activity, file);
            } catch (Exception e) {
                AlertUtil.showSimpleAlert(activity, e);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        fragment.showDialog(builder.create());
    }

    /** Спрашивает подтверждение с предпросмотром категорий и импортирует. Возвращает false, если файл не наш. */
    public static boolean confirmImport(BaseFragment fragment, File file) {
        Activity activity = fragment == null ? null : fragment.getParentActivity();
        if (activity == null || file == null) {
            return false;
        }
        JsonObject backup = EtgBackup.readBackup(file);
        Map<EtgBackup.Category, Integer> summary = backup == null ? null : EtgBackup.summarizeBackup(backup);
        if (summary == null || summary.isEmpty()) {
            BulletinFactory.of(fragment)
                    .createErrorBulletin(getString(R.string.OEGeneralImportEtgEmpty))
                    .show();
            return false;
        }

        int total = 0;
        for (Integer count : summary.values()) {
            total += count;
        }

        Theme.ResourcesProvider resourcesProvider = fragment.getResourceProvider();
        ScrollView scrollView = new ScrollView(activity);
        LinearLayout linearLayout = new LinearLayout(activity);
        linearLayout.setOrientation(LinearLayout.VERTICAL);
        linearLayout.setPadding(0, dp(4), 0, dp(8));
        scrollView.addView(linearLayout);

        TextView previewText = new TextView(activity);
        previewText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        previewText.setTextColor(Theme.getColor(Theme.key_dialogTextBlack, resourcesProvider));
        previewText.setGravity((LocaleController.isRTL ? Gravity.RIGHT : Gravity.LEFT) | Gravity.CENTER_VERTICAL);
        previewText.setPadding(dp(24), dp(8), dp(24), dp(8));
        previewText.setText(LocaleController.formatString(R.string.OEGeneralImportEtgConfirm, total));
        linearLayout.addView(previewText, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        Map<EtgBackup.Category, CheckBoxCell> cells = new EnumMap<>(EtgBackup.Category.class);
        for (Map.Entry<EtgBackup.Category, Integer> entry : summary.entrySet()) {
            String label = entry.getKey().getTitle() + " (" + entry.getValue() + ")";
            CheckBoxCell cell = createCategoryCell(activity, resourcesProvider, label, true);
            linearLayout.addView(cell, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 48));
            cells.put(entry.getKey(), cell);
        }

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, resourcesProvider);
        builder.setTitle(getString(R.string.OEBackupImportSectionsTitle));
        builder.setView(scrollView);
        builder.setPositiveButton(getString(R.string.Import), (dialog, which) -> {
            Set<EtgBackup.Category> selected = EnumSet.noneOf(EtgBackup.Category.class);
            for (Map.Entry<EtgBackup.Category, CheckBoxCell> entry : cells.entrySet()) {
                if (entry.getValue().isChecked()) {
                    selected.add(entry.getKey());
                }
            }
            if (!selected.isEmpty()) {
                apply(fragment, backup, selected);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        fragment.showDialog(builder.create());
        return true;
    }

    private static CheckBoxCell createCategoryCell(Activity activity,
                                                 Theme.ResourcesProvider resourcesProvider,
                                                 String text,
                                                 boolean checked) {
        CheckBoxCell cell = new CheckBoxCell(activity, CheckBoxCell.TYPE_CHECK_BOX_DEFAULT, resourcesProvider);
        cell.setBackground(Theme.getSelectorDrawable(false));
        cell.setText(text, "", checked, false);
        cell.setPadding(LocaleController.isRTL ? dp(16) : dp(8), 0, LocaleController.isRTL ? dp(8) : dp(16), 0);
        cell.setOnClickListener(v -> {
            CheckBoxCell clicked = (CheckBoxCell) v;
            clicked.setChecked(!clicked.isChecked(), true);
        });
        return cell;
    }

    private static void apply(BaseFragment fragment, JsonObject backup, Set<EtgBackup.Category> categories) {
        Activity activity = fragment.getParentActivity();
        if (activity == null) {
            return;
        }
        int applied = EtgBackup.applyBackup(backup, categories);

        LocaleController.getInstance().recreateFormatters();
        Theme.reloadAllResources(activity);
        if (fragment.getParentLayout() != null) {
            fragment.getParentLayout().rebuildAllFragmentViews(false, false);
        }
        NotificationCenter center = NotificationCenter.getInstance(UserConfig.selectedAccount);
        center.postNotificationName(NotificationCenter.reloadInterface);
        center.postNotificationName(NotificationCenter.updateInterfaces, MessagesController.UPDATE_MASK_CHAT);
        center.postNotificationName(NotificationCenter.mainUserInfoChanged);
        center.postNotificationName(NotificationCenter.dialogFiltersUpdated);
        center.postNotificationName(NotificationCenter.dialogsNeedReload, true);

        BulletinFactory.of(fragment)
                .createSimpleBulletin(R.raw.contact_check,
                        LocaleController.formatString(R.string.OEGeneralImportEtgDone, applied))
                .show();

        AlertDialog.Builder builder = new AlertDialog.Builder(activity, fragment.getResourceProvider());
        builder.setTitle(getString(R.string.OEGeneralImportEtgSettings));
        builder.setMessage(getString(R.string.RestartAppToTakeEffect));
        builder.setPositiveButton(getString(R.string.RestartApp), (dialog, which) ->
                AppRestartHelper.triggerRebirth(activity, new Intent(activity, LaunchActivity.class)));
        builder.setNegativeButton(getString(R.string.Cancel), null);
        fragment.showDialog(builder.create());
    }

    /** Тап по документу в чате: если это .extera, предлагаем импорт и забираем обработку себе. */
    public static boolean handleFileTap(BaseFragment fragment, File file, String documentName) {
        if (file == null && documentName == null) {
            return false;
        }
        boolean matches = (file != null && file.getName().toLowerCase(Locale.ROOT).endsWith(EtgBackup.EXTENSION))
                || (documentName != null && documentName.toLowerCase(Locale.ROOT).endsWith(EtgBackup.EXTENSION));
        return matches && confirmImport(fragment, file);
    }
}
