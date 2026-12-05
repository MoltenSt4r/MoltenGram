package app.exteraless.settings;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.formatString;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.View;

import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildConfig;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BulletinFactory;

import java.util.Date;

import app.exteraless.ota.MoltenGramOtaManager;
import app.exteraless.shizuku.ShizukuConfig;
import app.exteraless.shizuku.ShizukuController;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

public class OpenExteraUpdatesActivity extends BaseNekoSettingsActivity implements NotificationCenter.NotificationCenterDelegate {

    private final MoltenGramOtaManager otaManager = MoltenGramOtaManager.getInstance();

    private int statusHeaderRow = -1;
    private int statusRow = -1;
    private int actionRow = -1;
    private int statusDividerRow = -1;

    private int aboutHeaderRow = -1;
    private int versionRow = -1;
    private int buildNumberRow = -1;
    private int changelogRow = -1;
    private int channelRow = -1;
    private int aboutDividerRow = -1;

    private int settingsHeaderRow = -1;
    private int includeBetaRow = -1;
    private int includeCanaryRow = -1;
    private int autoCheckRow = -1;
    private int shizukuSilentRow = -1;
    private int autoDownloadRow = -1;
    private int settingsDividerRow = -1;

    @Override
    public boolean onFragmentCreate() {
        otaManager.dismissUpdateNotification();
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.appUpdateAvailable);
        NotificationCenter.getGlobalInstance().addObserver(this, NotificationCenter.didSetNewTheme);

        if (!otaManager.isUpdateAvailable() && !otaManager.isChecking() && !otaManager.isDownloading()) {
            otaManager.checkUpdates(false, getParentActivity(), (u, err) -> {
                updateRows();
                if (listAdapter != null) {
                    listAdapter.notifyDataSetChanged();
                }
            });
        }
        return super.onFragmentCreate();
    }

    @Override
    public void onFragmentDestroy() {
        super.onFragmentDestroy();
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.appUpdateAvailable);
        NotificationCenter.getGlobalInstance().removeObserver(this, NotificationCenter.didSetNewTheme);
    }

    @Override
    public void didReceivedNotification(int id, int account, Object... args) {
        if (id == NotificationCenter.appUpdateAvailable || id == NotificationCenter.didSetNewTheme) {
            AndroidUtilities.runOnUIThread(() -> {
                updateRows();
                if (listAdapter != null) {
                    listAdapter.notifyDataSetChanged();
                }
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        updateRows();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    @Override
    protected String getKey() {
        return "ota_updates";
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OpenExteraUpdates);
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        statusHeaderRow = addRow("statusHeader");
        statusRow = addRow("status");
        actionRow = addRow("action");
        statusDividerRow = addRow();

        aboutHeaderRow = addRow("aboutHeader");
        versionRow = addRow("version");
        buildNumberRow = addRow("buildNumber");
        changelogRow = addRow("changelog");
        channelRow = addRow("channel");
        aboutDividerRow = addRow();

        settingsHeaderRow = addRow("settingsHeader");
        includeBetaRow = addRow("includeBeta");
        includeCanaryRow = addRow("includeCanary");
        autoCheckRow = addRow("autoCheck");
        shizukuSilentRow = addRow("shizukuSilent");
        autoDownloadRow = addRow("autoDownload");
        settingsDividerRow = addRow();
    }

    private String getCurrentVersionString() {
        String curCommitShort = !TextUtils.isEmpty(BuildConfig.BUILD_COMMIT_ID) ?
                (BuildConfig.BUILD_COMMIT_ID.length() > 7 ? BuildConfig.BUILD_COMMIT_ID.substring(0, 7) : BuildConfig.BUILD_COMMIT_ID) : "";
        return "v" + BuildVars.BUILD_VERSION_STRING + (!TextUtils.isEmpty(curCommitShort) ? "-" + curCommitShort : "") + (!TextUtils.isEmpty(BuildVars.BUILD_CHANNEL) ? " (" + BuildVars.BUILD_CHANNEL + ")" : "");
    }

    private String getLastCheckString() {
        long time = otaManager.getLastCheckTime();
        if (time <= 0) {
            return getString(R.string.OpenExteraUpdatesLastCheckNever);
        }
        return DateFormat.format("dd.MM.yyyy HH:mm", new Date(time)).toString();
    }

    private String getAutoDownloadModeString() {
        int mode = otaManager.getAutoDownloadMode();
        switch (mode) {
            case MoltenGramOtaManager.AUTO_DOWNLOAD_WIFI:
                return getString(R.string.OpenExteraUpdatesAutoDownloadWifi);
            case MoltenGramOtaManager.AUTO_DOWNLOAD_ALWAYS:
                return getString(R.string.OpenExteraUpdatesAutoDownloadAlways);
            case MoltenGramOtaManager.AUTO_DOWNLOAD_NEVER:
            default:
                return getString(R.string.OpenExteraUpdatesAutoDownloadAsk);
        }
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == statusRow) {
            if (otaManager.isUpdateAvailable() && getParentActivity() != null) {
                otaManager.showUpdateAvailableDialog(getParentActivity(), otaManager.getPendingUpdate());
            }
        } else if (position == actionRow) {
            handleActionClick();
        } else if (position == changelogRow) {
            showDialog(new app.exteraless.updater.WhatsNewSheet(OpenExteraUpdatesActivity.this));
        } else if (position == channelRow) {
            getMessagesController().openByUserName("MoltenGram", this, 1);
        } else if (position == includeBetaRow) {
            boolean next = !otaManager.isIncludeBeta();
            otaManager.setIncludeBeta(next);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(next);
            }
            recheckUpdates();
        } else if (position == includeCanaryRow) {
            boolean next = !otaManager.isIncludeCanary();
            otaManager.setIncludeCanary(next);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(next);
            }
            recheckUpdates();
        } else if (position == autoCheckRow) {
            boolean next = !otaManager.isOtaEnabled();
            otaManager.setOtaEnabled(next);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(next);
            }
        } else if (position == shizukuSilentRow) {
            boolean next = !ShizukuConfig.getInstance().isSilentUpdatesEnabled();
            ShizukuConfig.getInstance().setSilentUpdatesEnabled(next);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(next);
            }
            if (next && !ShizukuController.getInstance().hasPermission()) {
                if (!ShizukuController.getInstance().isAvailable()) {
                    ShizukuController.getInstance().openShizukuApp(getParentActivity());
                } else {
                    ShizukuController.getInstance().requestPermission(ShizukuController.REQUEST_CODE_SHIZUKU);
                }
            }
        } else if (position == autoDownloadRow) {
            showAutoDownloadDialog();
        }
    }

    private void handleActionClick() {
        if (otaManager.isInstalling()) {
            return;
        }
        if (otaManager.isUpdateAvailable()) {
            if (otaManager.isDownloaded()) {
                otaManager.installUpdate(getParentActivity());
            } else if (otaManager.isDownloading()) {
                otaManager.pauseDownload();
                updateRows();
                if (listAdapter != null) listAdapter.notifyDataSetChanged();
            } else if (otaManager.isDownloadPaused()) {
                otaManager.resumeDownload();
                updateRows();
                if (listAdapter != null) listAdapter.notifyDataSetChanged();
            } else {
                otaManager.startDownload(new MoltenGramOtaManager.DownloadCallback() {
                    @Override
                    public void onProgress(float progress) {
                        if (listAdapter != null) listAdapter.notifyDataSetChanged();
                    }

                    @Override
                    public void onComplete(java.io.File file) {
                        updateRows();
                        if (listAdapter != null) listAdapter.notifyDataSetChanged();
                        BulletinFactory.of(OpenExteraUpdatesActivity.this).createSimpleBulletin(R.raw.done,
                                getString(R.string.OpenExteraUpdatesInstallNow)).show();
                    }

                    @Override
                    public void onError(String error) {
                        updateRows();
                        if (listAdapter != null) listAdapter.notifyDataSetChanged();
                        if (!TextUtils.isEmpty(error)) {
                            BulletinFactory.of(OpenExteraUpdatesActivity.this).createErrorBulletin(error).show();
                        }
                    }
                });
                updateRows();
                if (listAdapter != null) listAdapter.notifyDataSetChanged();
            }
        } else {
            performCheckNow();
        }
    }

    private void performCheckNow() {
        BulletinFactory.of(this).createSimpleBulletin(R.raw.dots_loading,
                getString(R.string.OpenExteraUpdatesChecking)).show();
        otaManager.checkUpdates(true, getParentActivity(), (update, error) -> {
            updateRows();
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
            if (!TextUtils.isEmpty(error)) {
                BulletinFactory.of(OpenExteraUpdatesActivity.this).createErrorBulletin(error).show();
            } else if (update != null) {
                BulletinFactory.of(OpenExteraUpdatesActivity.this).createSimpleBulletin(R.raw.ic_download,
                        formatString("OpenExteraUpdatesAvailable", R.string.OpenExteraUpdatesAvailable) + ": " + update.version).show();
            } else {
                BulletinFactory.of(OpenExteraUpdatesActivity.this).createSimpleBulletin(R.raw.done,
                        getString(R.string.OpenExteraUpdatesLatest)).show();
            }
        });
        updateRows();
        if (listAdapter != null) listAdapter.notifyDataSetChanged();
    }

    private void recheckUpdates() {
        otaManager.checkUpdates(true, getParentActivity(), (update, error) -> {
            updateRows();
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
        });
        updateRows();
        if (listAdapter != null) listAdapter.notifyDataSetChanged();
    }

    private void showAutoDownloadDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.OpenExteraUpdatesAutoDownload));
        CharSequence[] items = new CharSequence[]{
                getString(R.string.OpenExteraUpdatesAutoDownloadAsk),
                getString(R.string.OpenExteraUpdatesAutoDownloadWifi),
                getString(R.string.OpenExteraUpdatesAutoDownloadAlways)
        };
        builder.setItems(items, (dialog, which) -> {
            otaManager.setAutoDownloadMode(which);
            updateRows();
            if (listAdapter != null) {
                listAdapter.notifyDataSetChanged();
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private class ListAdapter extends BaseListAdapter {

        public ListAdapter(Context context) {
            super(context);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position, boolean partial) {
            boolean isRu = LocaleController.getInstance().getCurrentLocale() != null
                    && "ru".equalsIgnoreCase(LocaleController.getInstance().getCurrentLocale().getLanguage());
            switch (holder.getItemViewType()) {
                case TYPE_HEADER: {
                    HeaderCell cell = (HeaderCell) holder.itemView;
                    if (position == statusHeaderRow) {
                        cell.setText(getString(R.string.OpenExteraUpdates));
                    } else if (position == aboutHeaderRow) {
                        cell.setText(isRu ? "О клиенте" : "About Client");
                    } else if (position == settingsHeaderRow) {
                        cell.setText(isRu ? "Параметры обновления" : "Update Settings");
                    }
                    break;
                }
                case TYPE_DETAIL_SETTINGS: {
                    TextDetailSettingsCell cell = (TextDetailSettingsCell) holder.itemView;
                    if (position == statusRow) {
                        if (otaManager.isInstalling()) {
                            cell.setTextAndValue(
                                    isRu ? "Установка обновления..." : "Installing update...",
                                    isRu ? "Выполняется установка новой версии..." : "Installing the new version...",
                                    false);
                        } else if (otaManager.isChecking()) {
                            cell.setTextAndValue(
                                    isRu ? "Проверка обновлений..." : "Checking for updates...",
                                    isRu ? "Связь с сервером обновлений..." : "Contacting update server...",
                                    false);
                        } else if (otaManager.isUpdateAvailable()) {
                            MoltenGramOtaManager.OtaUpdate u = otaManager.getPendingUpdate();
                            String sizeStr = u != null && u.fileSize > 0 ? AndroidUtilities.formatFileSize(u.fileSize) : "";
                            android.text.SpannableStringBuilder sub = new android.text.SpannableStringBuilder();
                            if (!TextUtils.isEmpty(sizeStr)) {
                                sub.append(isRu ? "Размер: " : "Size: ").append(sizeStr);
                            }
                            if (u != null && !TextUtils.isEmpty(u.changelog)) {
                                if (sub.length() > 0) {
                                    sub.append("\n\n");
                                }
                                sub.append(app.exteraless.ota.ChangelogFormatter.format(u.changelog));
                            }
                            cell.setTextAndValue((isRu ? "Доступно обновление: MoltenGram " : "Update available: MoltenGram ") + (u != null ? u.version : ""), sub, false);
                        } else {
                            cell.setTextAndValue(getString(R.string.OpenExteraUpdatesLatest), (isRu ? "Сейчас установлена " : "Installed: ") + getCurrentVersionString(), false);
                        }
                    }
                    break;
                }
                case TYPE_SETTINGS: {
                    TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                    cell.setIcon(0);
                    if (position == versionRow) {
                        cell.setTextAndValue(isRu ? "Версия MoltenGram" : "MoltenGram Version", getCurrentVersionString(), true);
                        cell.setIcon(R.drawable.msg_info);
                    } else if (position == buildNumberRow) {
                        cell.setTextAndValue(isRu ? "Номер сборки" : "Build Number", BuildConfig.VERSION_CODE + " (Telegram " + BuildVars.BUILD_VERSION_STRING + ")", true);
                        cell.setIcon(R.drawable.msg_log);
                    } else if (position == autoDownloadRow) {
                        cell.setTextAndValue(getString(R.string.OpenExteraUpdatesAutoDownload), getAutoDownloadModeString(), false);
                    }
                    break;
                }
                case TYPE_TEXT: {
                    TextCell cell = (TextCell) holder.itemView;
                    if (position == actionRow) {
                        cell.setColors(Theme.key_featuredStickers_addButton, Theme.key_featuredStickers_addButton);
                        if (otaManager.isInstalling()) {
                            cell.setTextAndIcon(isRu ? "Установка обновления..." : "Installing update...", R.drawable.msg_retry, false);
                        } else if (otaManager.isUpdateAvailable()) {
                            if (otaManager.isDownloaded()) {
                                cell.setTextAndIcon(getString(R.string.OpenExteraUpdatesInstallNow), R.drawable.baseline_check_circle_24, false);
                            } else if (otaManager.isDownloading()) {
                                int pct = (int) (otaManager.getDownloadProgress() * 100);
                                cell.setTextAndIcon(formatString("OpenExteraUpdatesDownloading", R.string.OpenExteraUpdatesDownloading, pct) + (isRu ? " (пауза)" : " (pause)"), R.drawable.baseline_pause_24, false);
                            } else if (otaManager.isDownloadPaused()) {
                                int pct = (int) (otaManager.getDownloadProgress() * 100);
                                cell.setTextAndIcon((isRu ? "Продолжить загрузку (" : "Resume download (") + pct + "%)", R.drawable.msg_download, false);
                            } else {
                                MoltenGramOtaManager.OtaUpdate u = otaManager.getPendingUpdate();
                                String sizeStr = u != null && u.fileSize > 0 ? " (" + AndroidUtilities.formatFileSize(u.fileSize) + ")" : "";
                                cell.setTextAndIcon(getString(R.string.OpenExteraUpdatesDownloadNow) + sizeStr, R.drawable.msg_download, false);
                            }
                        } else {
                            cell.setTextAndValueAndIcon(getString(R.string.OpenExteraUpdatesCheckNow), getLastCheckString(), R.drawable.sync_outline_28, false);
                        }
                    } else if (position == changelogRow) {
                        cell.setColors(Theme.key_windowBackgroundWhiteGrayIcon, Theme.key_windowBackgroundWhiteBlackText);
                        cell.setTextAndValueAndIcon(getString(R.string.OpenExteraWhatsNew), getCurrentVersionString(), R.drawable.msg_list, true);
                    } else if (position == channelRow) {
                        cell.setColors(Theme.key_windowBackgroundWhiteGrayIcon, Theme.key_windowBackgroundWhiteBlackText);
                        cell.setTextAndValueAndIcon(getString(R.string.OpenExteraUpdatesChannel), "@MoltenGram", R.drawable.msg_channel, false);
                    }
                    break;
                }
                case TYPE_CHECK: {
                    TextCheckCell cell = (TextCheckCell) holder.itemView;
                    if (position == includeBetaRow) {
                        cell.setTextAndCheck(getString(R.string.OpenExteraUpdatesBeta), otaManager.isIncludeBeta(), true);
                    } else if (position == includeCanaryRow) {
                        cell.setTextAndCheck(getString(R.string.OpenExteraUpdatesCanary), otaManager.isIncludeCanary(), true);
                    } else if (position == autoCheckRow) {
                        cell.setTextAndCheck(getString(R.string.OpenExteraUpdatesAutoCheck), otaManager.isOtaEnabled(), true);
                    } else if (position == shizukuSilentRow) {
                        cell.setTextAndCheck(isRu ? "Тихая установка с Shizuku" : "Silent install via Shizuku",
                                ShizukuConfig.getInstance().isSilentUpdatesEnabled(), false);
                    }
                    break;
                }
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == statusHeaderRow || position == aboutHeaderRow || position == settingsHeaderRow) {
                return TYPE_HEADER;
            } else if (position == statusRow) {
                return TYPE_DETAIL_SETTINGS;
            } else if (position == versionRow || position == buildNumberRow || position == autoDownloadRow) {
                return TYPE_SETTINGS;
            } else if (position == actionRow || position == changelogRow || position == channelRow) {
                return TYPE_TEXT;
            } else if (position == includeBetaRow || position == includeCanaryRow || position == autoCheckRow || position == shizukuSilentRow) {
                return TYPE_CHECK;
            } else if (position == statusDividerRow || position == aboutDividerRow || position == settingsDividerRow) {
                return TYPE_SHADOW;
            }
            return TYPE_TEXT;
        }
    }
}
