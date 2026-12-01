package app.exteraless.ai.ui;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.content.Context;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.os.SystemClock;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.MotionEvent;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.util.Consumer;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.R;
import org.telegram.messenger.browser.Browser;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.SeekBarView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import app.exteraless.ai.AiConfig;
import app.exteraless.ai.AiController;
import app.exteraless.ai.data.Message;
import app.exteraless.ai.data.ModelInfo;
import app.exteraless.ai.data.Provider;
import app.exteraless.ai.data.Role;
import app.exteraless.ai.data.Service;
import app.exteraless.ai.network.Client;
import app.exteraless.ai.network.GenerationCallback;
import app.exteraless.ai.network.ModelsCatalog;
import app.exteraless.ai.network.OnDeviceNanoClient;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;

public class AiSettingsActivity extends BaseNekoSettingsActivity {

    private static final int TYPE_TEMPERATURE = 100;
    private static final int MAX_TEMPERATURE = 20;

    private boolean sliderTouched;

    private int serviceHeaderRow;
    private int providerRow;
    private int urlRow;
    private int modelRow;
    private int cancelDownloadRow;
    private int keyRow;
    private int getKeyRow;
    private int reasoningRow;
    private int fallbackRow;
    private int presetsRow;
    private int testRow;
    private int serviceDividerRow;

    private int generationHeaderRow;
    private int roleRow;
    private int temperatureRow;
    private int streamingRow;
    private int saveHistoryRow;
    private int disableToolsRow;
    private int clearHistoryRow;
    private int generationDividerRow;

    private int telegramHeaderRow;
    private int replaceEditorRow;
    private int replaceSummariesRow;
    private int telegramDividerRow;

    private TemperatureCell temperatureCell;
    private Client testClient;
    private String testRequestId;
    private CharSequence testStatus;
    private boolean testFailed;
    private boolean lastKnownDownloading;

    private final OnDeviceNanoClient.NanoStateListener nanoListener = new OnDeviceNanoClient.NanoStateListener() {
        @Override
        public void onNanoStateChanged(int status, String modelName, String progress) {
            if (!isFragmentSafe()) {
                return;
            }
            boolean downloadingNow = service().isOnDevice() && OnDeviceNanoClient.isDownloading();
            if (downloadingNow != lastKnownDownloading) {
                lastKnownDownloading = downloadingNow;
                rebuildRowsAndNotify();
                return;
            }
            if (service().isOnDevice()) {
                notifyRow(modelRow);
                notifyRow(presetsRow);
            }
        }

        @Override
        public void onNanoDownloadCompleted(String modelName) {
            if (!isFragmentSafe()) {
                return;
            }
            lastKnownDownloading = false;
            BulletinFactory.of(AiSettingsActivity.this).createSimpleBulletin(
                    R.raw.contact_check, modelName + " \u00b7 " + getString(R.string.OEAiNanoReady)).show();
            rebuildRowsAndNotify();
        }

        @Override
        public void onNanoDownloadFailed(String error) {
            if (!isFragmentSafe()) {
                return;
            }
            lastKnownDownloading = false;
            BulletinFactory.of(AiSettingsActivity.this).createErrorBulletin(error).show();
            rebuildRowsAndNotify();
        }

        @Override
        public void onNanoDownloadCancelled() {
            if (!isFragmentSafe()) {
                return;
            }
            lastKnownDownloading = false;
            BulletinFactory.of(AiSettingsActivity.this).createSimpleBulletin(
                    R.raw.info, getString(R.string.OEAiNanoDownloadCancelled)).show();
            rebuildRowsAndNotify();
        }
    };

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OEAiTitle);
    }

    @Override
    public int getSearchGuid() {
        return 26000;
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.ai_chat;
    }

    @Override
    public String getSearchPrefix() {
        return "OEAi";
    }

    @Override
    protected String getKey() {
        return "exteraless_ai";
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        boolean onDevice = service().isOnDevice();
        boolean downloading = onDevice && OnDeviceNanoClient.isDownloading();
        lastKnownDownloading = downloading;
        boolean hasFallback = AiController.getFallbackCloudService() != null;

        serviceHeaderRow = addRow("serviceHeader");
        providerRow = addRow("provider");
        urlRow = onDevice ? -1 : addRow("url");
        modelRow = addRow("model");
        cancelDownloadRow = downloading ? addRow("cancelDownload") : -1;
        keyRow = onDevice ? -1 : addRow("key");
        getKeyRow = (onDevice || keyUrl() == null) ? -1 : addRow("getKey");
        reasoningRow = onDevice ? -1 : addRow("reasoning");
        fallbackRow = onDevice ? addRow("fallback") : -1;
        presetsRow = addRow("presets");
        testRow = addRow("test");
        serviceDividerRow = addRow();

        generationHeaderRow = addRow("generationHeader");
        roleRow = addRow("role");
        temperatureRow = addRow("temperature");
        streamingRow = addRow("streaming");
        saveHistoryRow = addRow("saveHistory");
        disableToolsRow = (onDevice && !hasFallback) ? -1 : addRow("disableTools");
        clearHistoryRow = addRow("clearHistory");
        generationDividerRow = addRow();

        telegramHeaderRow = addRow("telegramHeader");
        replaceEditorRow = addRow("replaceEditor");
        replaceSummariesRow = addRow("replaceSummaries");
        telegramDividerRow = addRow();
    }

    private boolean isFragmentSafe() {
        return !isFinished && getParentActivity() != null;
    }

    private void ensureCatalogLoaded() {
        ModelsCatalog.load(loaded -> {
            if (loaded && listAdapter != null && isFragmentSafe()) {
                listAdapter.notifyDataSetChanged();
            }
        });
    }

    @Override
    public boolean onFragmentCreate() {
        OnDeviceNanoClient.addListener(nanoListener);
        if (service().isOnDevice()) {
            refreshNanoStatus();
            OnDeviceNanoClient.warmup();
        } else {
            ensureCatalogLoaded();
        }
        return super.onFragmentCreate();
    }

    private void refreshNanoStatus() {
        OnDeviceNanoClient.refreshStatus();
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    private Service service() {
        Service selected = AiController.getSelected();
        return selected == null ? AiConfig.DEFAULT_SERVICE : selected;
    }

    private String keyUrl() {
        Provider provider = Provider.matching(service().getUrl());
        return provider == null ? null : provider.getKeyUrl();
    }

    @Override
    public boolean isSwipeBackEnabled(MotionEvent event) {
        return !sliderTouched;
    }

    private void store(Service service) {
        AiController.saveService(service);
        testStatus = null;
        testFailed = false;
        rebuildRowsAndNotify();
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == providerRow) {
            showProviderSelector();
        } else if (position == urlRow) {
            showInput(getString(R.string.OEAiUrl), service().getUrl(),
                    InputType.TYPE_TEXT_VARIATION_URI, value -> {
                        Service service = service();
                        service.setUrl(value);
                        store(service);
                    });
        } else if (position == modelRow) {
            if (service().isOnDevice()) {
                if (OnDeviceNanoClient.isDownloading()) {
                    confirmCancelNanoDownload();
                } else if (OnDeviceNanoClient.getCachedStatus() == OnDeviceNanoClient.STATUS_DOWNLOADABLE) {
                    OnDeviceNanoClient.startDownload();
                } else {
                    if (OnDeviceNanoClient.getCachedStatus() == OnDeviceNanoClient.STATUS_UNAVAILABLE
                            && isFragmentSafe()) {
                        BulletinFactory.of(this).createErrorBulletin(
                                OnDeviceNanoClient.getUnavailableMessage()).show();
                    }
                    refreshNanoStatus();
                    if (OnDeviceNanoClient.isReadyCached()) {
                        OnDeviceNanoClient.warmup();
                    }
                }
            } else {
                AiModelPicker.show(getParentActivity(), resourcesProvider, service().getModel(),
                        value -> {
                            Service service = service();
                            service.setModel(value);
                            store(service);
                        });
            }
        } else if (position == cancelDownloadRow) {
            confirmCancelNanoDownload();
        } else if (position == keyRow) {
            showInput(getString(R.string.OEAiKey), service().getKey(),
                    InputType.TYPE_CLASS_TEXT, value -> {
                        Service service = service();
                        service.setKey(value);
                        store(service);
                    });
        } else if (position == getKeyRow) {
            String url = keyUrl();
            if (url != null && getParentActivity() != null) {
                Browser.openUrl(getParentActivity(), url);
            }
        } else if (position == reasoningRow) {
            showReasoningSelector();
        } else if (position == fallbackRow) {
            showFallbackSelector();
        } else if (position == presetsRow) {
            showPresets();
        } else if (position == testRow) {
            testConnection();
        } else if (position == roleRow) {
            showRoleSelector();
        } else if (position == streamingRow) {
            AiConfig.setResponseStreaming(!AiConfig.getResponseStreaming());
            ((TextCheckCell) view).setChecked(AiConfig.getResponseStreaming());
        } else if (position == saveHistoryRow) {
            AiConfig.setSaveHistory(!AiConfig.getSaveHistory());
            ((TextCheckCell) view).setChecked(AiConfig.getSaveHistory());
        } else if (position == disableToolsRow) {
            AiConfig.setDisableTools(!AiConfig.getDisableTools());
            ((TextCheckCell) view).setChecked(AiConfig.getDisableTools());
        } else if (position == replaceEditorRow) {
            AiConfig.setReplaceTelegramEditor(!AiConfig.getReplaceTelegramEditor(currentAccount));
            ((TextCheckCell) view).setChecked(AiConfig.getReplaceTelegramEditor(currentAccount));
        } else if (position == replaceSummariesRow) {
            AiConfig.setReplaceTelegramSummaries(!AiConfig.getReplaceTelegramSummaries(currentAccount));
            ((TextCheckCell) view).setChecked(AiConfig.getReplaceTelegramSummaries(currentAccount));
        } else if (position == clearHistoryRow) {
            AiConfig.clearConversationHistory();
            BulletinFactory.of(this).createSimpleBulletin(R.raw.ic_delete,
                    getString(R.string.OEAiHistoryCleared)).show();
        }
    }

    private void testConnection() {
        if (testRequestId != null || !isFragmentSafe()) {
            return;
        }
        if (service().isOnDevice()
                && OnDeviceNanoClient.getCachedStatus() != OnDeviceNanoClient.STATUS_UNKNOWN
                && !OnDeviceNanoClient.isReadyCached()) {
            BulletinFactory.of(this).createErrorBulletin(
                    OnDeviceNanoClient.getUnavailableMessage()).show();
            refreshNanoStatus();
            return;
        }
        if (!service().isOnDevice() && !AiController.canUseAI()) {
            BulletinFactory.of(this).createErrorBulletin(
                    getString(R.string.OEAiNotConfigured)).show();
            return;
        }
        testClient = new Client.Builder()
                .roleOverride(new Role("test", ""))
                .maxOutputTokens(64)
                .allowCloudFallback(false)
                .build();
        testRequestId = UUID.randomUUID().toString();
        testFailed = false;
        testStatus = null;
        notifyRow(testRow);
        final long startMs = SystemClock.elapsedRealtime();
        ArrayList<Message> messages = new ArrayList<>();
        messages.add(new Message("user", "ping"));
        testClient.generate(testRequestId, messages, new GenerationCallback() {
            @Override
            public void onChunk(String chunk) {
            }

            @Override
            public void onResponse(String response) {
                testRequestId = null;
                testFailed = false;
                long elapsed = Math.max(1, SystemClock.elapsedRealtime() - startMs);
                testStatus = getString(R.string.OEAiTestOk) + " \u00b7 " + elapsed + " ms";
                if (isFragmentSafe()) {
                    notifyRow(testRow);
                }
            }

            @Override
            public void onError(int code, String message) {
                testRequestId = null;
                testFailed = true;
                if (code == 0 && !TextUtils.isEmpty(message)) {
                    testStatus = message;
                } else {
                    testStatus = code == 0 ? getString(R.string.OEAiFailed)
                            : getString(R.string.OEAiFailed) + " \u00b7 " + code;
                }
                if (isFragmentSafe()) {
                    notifyRow(testRow);
                }
            }

            @Override
            public void onThinking() {
            }
        });
    }

    private void rebuildRowsAndNotify() {
        updateRows();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    private void notifyRow(int row) {
        if (listAdapter != null && row >= 0) {
            listAdapter.notifyItemChanged(row);
        }
    }

    @Override
    public void onFragmentDestroy() {
        OnDeviceNanoClient.removeListener(nanoListener);
        if (testClient != null && testRequestId != null) {
            testClient.cancel(testRequestId);
            testRequestId = null;
        }
        super.onFragmentDestroy();
    }

    private void confirmCancelNanoDownload() {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(context, resourcesProvider);
        builder.setTitle(getString(R.string.OEAiNanoCancelDownload));
        builder.setMessage(getString(R.string.OEAiNanoCancelDownloadMessage));
        builder.setPositiveButton(getString(R.string.OEAiStop), (dialog, which) -> OnDeviceNanoClient.cancelDownload());
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void showFallbackSelector() {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);

        AlertDialog.Builder builder = new AlertDialog.Builder(context, resourcesProvider);
        builder.setTitle(getString(R.string.OEAiCloudFallback));
        builder.makeCustomMaxHeight();
        builder.setView(scrollable(context, list));
        builder.setNegativeButton(getString(R.string.Cancel), null);
        AlertDialog dialog = builder.create();

        String configuredId = AiConfig.getFallbackServiceId();
        boolean isOff = AiConfig.FALLBACK_NONE.equals(configuredId);
        boolean isAuto = TextUtils.isEmpty(configuredId);

        list.addView(optionRow(context, getString(R.string.OEAiCloudFallbackAuto), null, null, 0,
                isAuto, v -> {
                    dialog.dismiss();
                    AiConfig.setFallbackServiceId(null);
                    rebuildRowsAndNotify();
                }, null), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));

        for (Service candidate : AiController.getConfiguredCloudServices()) {
            Provider provider = Provider.matching(candidate.getUrl());
            boolean selected = !isOff && !isAuto && TextUtils.equals(candidate.getId(), configuredId);
            list.addView(optionRow(context, candidate.getDisplayName(), describe(candidate),
                    provider == null ? null : provider.getIconUrl(),
                    provider == null ? 0 : provider.getIconRes(),
                    selected, v -> {
                        dialog.dismiss();
                        AiConfig.setFallbackServiceId(candidate.getId());
                        rebuildRowsAndNotify();
                    }, null), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));
        }

        list.addView(optionRow(context, getString(R.string.OEAiCloudFallbackOff), null, null, 0,
                isOff, v -> {
                    dialog.dismiss();
                    AiConfig.setFallbackServiceId(AiConfig.FALLBACK_NONE);
                    rebuildRowsAndNotify();
                }, null), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));

        showDialog(dialog);
    }

    private String fallbackTitle() {
        String configuredId = AiConfig.getFallbackServiceId();
        if (AiConfig.FALLBACK_NONE.equals(configuredId)) {
            return getString(R.string.OEAiCloudFallbackOff);
        }
        Service fallback = AiController.getFallbackCloudService();
        if (fallback == null) {
            return getString(R.string.OEAiCloudFallbackNone);
        }
        return fallback.getDisplayName() + " \u00b7 " + fallback.getShortModel();
    }

    private void showProviderSelector() {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);

        AlertDialog.Builder builder = new AlertDialog.Builder(context, resourcesProvider);
        builder.setTitle(getString(R.string.OEAiProvider));
        builder.setView(list);
        builder.setNegativeButton(getString(R.string.Cancel), null);
        AlertDialog dialog = builder.create();

        Provider current = Provider.matching(service().getUrl());
        for (Provider provider : Provider.PRESETS) {
            list.addView(providerRow(context, provider.getTitle(), provider.getIconUrl(),
                    provider.getIconRes(), provider == current, v -> {
                        dialog.dismiss();
                        Service currentSvc = service();
                        boolean targetOnDevice = OnDeviceNanoClient.SCHEME.equals(provider.getUrl());
                        if (targetOnDevice || currentSvc.isOnDevice()) {
                            Service existing = null;
                            for (Service candidate : AiConfig.getServices()) {
                                if (targetOnDevice ? candidate.isOnDevice()
                                        : provider == Provider.matching(candidate.getUrl())) {
                                    existing = candidate;
                                    break;
                                }
                            }
                            if (existing != null) {
                                AiConfig.setSelectedServices(existing);
                                testStatus = null;
                                testFailed = false;
                                rebuildRowsAndNotify();
                            } else {
                                store(new Service(provider.getUrl(), provider.getModel(), null, false));
                            }
                        } else {
                            if (current != provider && !TextUtils.isEmpty(currentSvc.getKey())) {
                                currentSvc.setKey(null);
                            }
                            currentSvc.setUrl(provider.getUrl());
                            currentSvc.setModel(provider.getModel());
                            store(currentSvc);
                        }
                        if (targetOnDevice) {
                            refreshNanoStatus();
                            OnDeviceNanoClient.warmup();
                        } else {
                            ensureCatalogLoaded();
                        }
                    }), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50));
        }
        list.addView(providerRow(context, getString(R.string.OEAiProviderCustom), null, 0,
                current == null, v -> {
                    dialog.dismiss();
                    showInput(getString(R.string.OEAiUrl),
                            service().isOnDevice() ? "" : service().getUrl(),
                            InputType.TYPE_TEXT_VARIATION_URI, value -> {
                                if (service().isOnDevice()) {
                                    store(new Service(Service.normalizeUrl(value), "", null, false));
                                } else {
                                    Service service = service();
                                    service.setUrl(value);
                                    store(service);
                                }
                                ensureCatalogLoaded();
                            });
                }), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 50));

        showDialog(dialog);
    }

    private View providerRow(Context context, String title, String iconUrl, int iconRes,
                             boolean selected, View.OnClickListener listener) {
        return optionRow(context, title, null, iconUrl, iconRes, selected, listener, null);
    }

    private View optionRow(Context context, String title, String subtitle, String iconUrl,
                           int iconRes, boolean selected, View.OnClickListener listener,
                           View.OnClickListener onDelete) {
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(22), 0, dp(onDelete == null ? 22 : 8), 0);
        row.setBackground(Theme.getSelectorDrawable(false));
        row.setOnClickListener(listener);

        if (iconRes != 0) {
            ImageView icon = new ImageView(context);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            icon.setPadding(dp(6), dp(6), dp(6), dp(6));
            icon.setImageResource(iconRes);
            icon.setColorFilter(new PorterDuffColorFilter(
                    getThemedColor(Theme.key_dialogTextBlue), PorterDuff.Mode.SRC_IN));
            icon.setBackground(Theme.createRoundRectDrawable(dp(9), Theme.multAlpha(
                    getThemedColor(Theme.key_dialogTextBlue), 0.12f)));
            row.addView(icon, LayoutHelper.createLinear(32, 32, Gravity.CENTER_VERTICAL,
                    0, 0, 14, 0));
        } else if (TextUtils.isEmpty(iconUrl)) {
            TextView letter = new TextView(context);
            letter.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            letter.setTypeface(AndroidUtilities.bold());
            letter.setGravity(Gravity.CENTER);
            letter.setTextColor(getThemedColor(Theme.key_dialogTextBlue));
            letter.setBackground(Theme.createRoundRectDrawable(dp(9), Theme.multAlpha(
                    getThemedColor(Theme.key_dialogTextBlue), 0.12f)));
            letter.setText(TextUtils.isEmpty(title) ? "?" : title.substring(0, 1).toUpperCase());
            row.addView(letter, LayoutHelper.createLinear(32, 32, Gravity.CENTER_VERTICAL,
                    0, 0, 14, 0));
        } else {
            BackupImageView image = new BackupImageView(context);
            image.setRoundRadius(dp(9));
            image.setImage(ImageLocation.getForPath(iconUrl), "60_60", null, null, null);
            row.addView(image, LayoutHelper.createLinear(32, 32, Gravity.CENTER_VERTICAL,
                    0, 0, 14, 0));
        }

        LinearLayout texts = new LinearLayout(context);
        texts.setOrientation(LinearLayout.VERTICAL);

        TextView name = new TextView(context);
        name.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        name.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setText(title);
        texts.addView(name, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT));

        if (!TextUtils.isEmpty(subtitle)) {
            TextView hint = new TextView(context);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            hint.setTextColor(getThemedColor(Theme.key_dialogTextGray2));
            hint.setSingleLine(true);
            hint.setEllipsize(TextUtils.TruncateAt.END);
            hint.setText(subtitle);
            texts.addView(hint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT, 0, 1, 0, 0));
        }

        row.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f,
                Gravity.CENTER_VERTICAL));

        if (selected) {
            ImageView check = new ImageView(context);
            check.setImageResource(R.drawable.msg_check);
            check.setColorFilter(new PorterDuffColorFilter(
                    getThemedColor(Theme.key_dialogTextBlue), PorterDuff.Mode.SRC_IN));
            row.addView(check, LayoutHelper.createLinear(24, 24, Gravity.CENTER_VERTICAL,
                    12, 0, 0, 0));
        }
        if (onDelete != null) {
            ImageView delete = new ImageView(context);
            delete.setScaleType(ImageView.ScaleType.CENTER);
            delete.setImageResource(R.drawable.msg_delete);
            delete.setColorFilter(new PorterDuffColorFilter(
                    getThemedColor(Theme.key_dialogTextGray2), PorterDuff.Mode.SRC_IN));
            delete.setBackground(Theme.createSelectorDrawable(
                    getThemedColor(Theme.key_dialogButtonSelector), 1));
            delete.setOnClickListener(onDelete);
            row.addView(delete, LayoutHelper.createLinear(40, 40, Gravity.CENTER_VERTICAL,
                    4, 0, 0, 0));
        }
        return row;
    }

    private void showPresets() {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);

        AlertDialog.Builder builder = new AlertDialog.Builder(context, resourcesProvider);
        builder.setTitle(getString(R.string.OEAiPresets));
        builder.makeCustomMaxHeight();
        builder.setView(scrollable(context, list));
        builder.setNegativeButton(getString(R.string.Cancel), null);
        AlertDialog dialog = builder.create();

        String currentId = service().getId();
        for (Service preset : AiConfig.getServices()) {
            Provider provider = Provider.matching(preset.getUrl());
            boolean selected = TextUtils.equals(preset.getId(), currentId);
            list.addView(optionRow(context, preset.getDisplayName(), describe(preset),
                    provider == null ? null : provider.getIconUrl(),
                    provider == null ? 0 : provider.getIconRes(),
                    selected, v -> {
                        dialog.dismiss();
                        AiConfig.setSelectedServices(preset);
                        testStatus = null;
                        testFailed = false;
                        rebuildRowsAndNotify();
                        if (preset.isOnDevice()) {
                            refreshNanoStatus();
                            OnDeviceNanoClient.warmup();
                        } else {
                            ensureCatalogLoaded();
                        }
                    }, selected ? null : v -> {
                        dialog.dismiss();
                        AiController.removeService(preset);
                        rebuildRowsAndNotify();
                    }), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));
        }
        list.addView(optionRow(context, getString(R.string.OEAiPresetSave), null, null, 0, false,
                v -> {
                    dialog.dismiss();
                    savePresetAs();
                }, null), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 52));

        showDialog(dialog);
    }

    private String describe(Service service) {
        if (service.isOnDevice()) {
            return getString(R.string.OEAiNanoOnDevice) + " \u00b7 " + OnDeviceNanoClient.getCachedModelName();
        }
        String host = AndroidUtilities.getHostAuthority(service.getUrl());
        if (TextUtils.isEmpty(host)) {
            host = service.getUrl();
        }
        String model = service.getShortModel();
        if (TextUtils.isEmpty(host)) {
            return model;
        }
        return TextUtils.isEmpty(model) ? host : host + " \u00b7 " + model;
    }

    private void savePresetAs() {
        showInput(getString(R.string.OEAiPresetName), service().getDisplayName(),
                InputType.TYPE_CLASS_TEXT, value -> {
                    if (TextUtils.isEmpty(value)) {
                        return;
                    }
                    Service preset = service().copy();
                    preset.setName(value);
                    AiController.saveService(preset);
                    rebuildRowsAndNotify();
                });
    }

    private ScrollView scrollable(Context context, View content) {
        ScrollView scrollView = new ScrollView(context);
        scrollView.addView(content, new FrameLayout.LayoutParams(
                LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        return scrollView;
    }

    private void showReasoningSelector() {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        CharSequence[] items = new CharSequence[]{
                getString(R.string.OEAiReasoningOff),
                getString(R.string.OEAiReasoningLow),
                getString(R.string.OEAiReasoningMedium),
                getString(R.string.OEAiReasoningHigh)};
        AlertDialog.Builder builder = new AlertDialog.Builder(context, resourcesProvider);
        builder.setTitle(getString(R.string.OEAiReasoning));
        builder.setItems(items, (dialog, which) -> {
            Service service = service();
            service.setReasoningEffort(which);
            store(service);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private String reasoningTitle() {
        switch (service().getReasoningEffort()) {
            case Service.REASONING_LOW:
                return getString(R.string.OEAiReasoningLow);
            case Service.REASONING_MEDIUM:
                return getString(R.string.OEAiReasoningMedium);
            case Service.REASONING_HIGH:
                return getString(R.string.OEAiReasoningHigh);
            default:
                return getString(R.string.OEAiReasoningOff);
        }
    }

    private String modelTitle() {
        ModelInfo info = ModelsCatalog.get(service().getModel());
        return info == null ? service().getModel() : info.getName();
    }

    private String providerTitle() {
        Provider provider = Provider.matching(service().getUrl());
        return provider == null ? getString(R.string.OEAiProviderCustom) : provider.getTitle();
    }

    private void showRoleSelector() {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        LinearLayout list = new LinearLayout(context);
        list.setOrientation(LinearLayout.VERTICAL);

        AlertDialog.Builder builder = new AlertDialog.Builder(context, resourcesProvider);
        builder.setTitle(getString(R.string.OEAiRole));
        builder.makeCustomMaxHeight();
        builder.setView(scrollable(context, list));
        builder.setNegativeButton(getString(R.string.Cancel), null);
        AlertDialog dialog = builder.create();

        String selected = AiController.getSelectedRole().getName();
        for (Role role : AiController.getAllRoles()) {
            boolean current = TextUtils.equals(role.getName(), selected);
            list.addView(optionRow(context, role.getName(), role.getPrompt(), null, 0, current,
                    v -> {
                        dialog.dismiss();
                        AiConfig.setSelectedAiRole(role);
                        notifyRow(roleRow);
                    }, role.isSuggestion() ? null : v -> {
                        dialog.dismiss();
                        AiController.removeRole(role);
                        notifyRow(roleRow);
                    }), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 56));
        }
        list.addView(optionRow(context, getString(R.string.OEAiRoleAdd), null, null, 0, false,
                v -> {
                    dialog.dismiss();
                    showRoleEditor();
                }, null), LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 56));

        showDialog(dialog);
    }

    private void showRoleEditor() {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        EditTextBoldCursor name = editField(context, getString(R.string.OEAiRoleName), null, true);
        EditTextBoldCursor prompt = editField(context, getString(R.string.OEAiRolePrompt), null, false);

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.addView(name, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT, 24f, 0f, 24f, 12f));
        container.addView(prompt, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT, 24f, 0f, 24f, 10f));

        AlertDialog.Builder builder = new AlertDialog.Builder(context, resourcesProvider);
        builder.setTitle(getString(R.string.OEAiRoleAdd));
        builder.makeCustomMaxHeight();
        builder.setView(container);
        builder.setPositiveButton(getString(R.string.Done), (dialog, which) -> {
            String title = name.getText().toString().trim();
            String text = prompt.getText().toString().trim();
            if (TextUtils.isEmpty(title) || TextUtils.isEmpty(text)) {
                return;
            }
            Role role = new Role(title, text);
            if (AiController.addRole(role)) {
                AiConfig.setSelectedAiRole(role);
                notifyRow(roleRow);
            }
            AndroidUtilities.hideKeyboard(name);
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> AndroidUtilities.runOnUIThread(() -> {
            name.requestFocus();
            AndroidUtilities.showKeyboard(name);
        }, 60));
        showDialog(dialog);
    }

    private EditTextBoldCursor editField(Context context, String hint, String value, boolean singleLine) {
        EditTextBoldCursor editText = new EditTextBoldCursor(context);
        editText.lineYFix = true;
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17);
        editText.setText(value == null ? "" : value);
        editText.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        editText.setHintColor(getThemedColor(Theme.key_groupcreate_hintText));
        editText.setHintText(hint);
        editText.setSingleLine(singleLine);
        if (!singleLine) {
            editText.setMaxLines(4);
            editText.setInputType(InputType.TYPE_CLASS_TEXT
                    | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        }
        editText.setBackground(null);
        editText.setLineColors(getThemedColor(Theme.key_windowBackgroundWhiteInputField),
                getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated),
                getThemedColor(Theme.key_text_RedRegular));
        editText.setCursorColor(getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated));
        editText.setPadding(0, dp(6), 0, dp(6));
        return editText;
    }

    private void showInput(String title, String current, int inputType, Consumer<String> onDone) {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        EditTextBoldCursor editText = new EditTextBoldCursor(context);
        editText.lineYFix = true;
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        editText.setText(current == null ? "" : current);
        editText.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        editText.setHintColor(getThemedColor(Theme.key_groupcreate_hintText));
        editText.setHintText(title);
        editText.setFocusable(true);
        editText.setSingleLine(true);
        editText.setInputType(inputType);
        editText.setBackground(null);
        editText.setLineColors(getThemedColor(Theme.key_windowBackgroundWhiteInputField),
                getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated),
                getThemedColor(Theme.key_text_RedRegular));
        editText.setCursorColor(getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated));
        editText.setPadding(0, dp(6), 0, dp(6));

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.addView(editText, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT, 24f, 0f, 24f, 10f));

        AlertDialog.Builder builder = new AlertDialog.Builder(context, resourcesProvider);
        builder.setTitle(title);
        builder.makeCustomMaxHeight();
        builder.setView(container);
        builder.setWidth(dp(292));
        builder.setPositiveButton(getString(R.string.Done), (dialog, which) -> {
            String value = editText.getText() == null ? "" : editText.getText().toString().trim();
            onDone.accept(value);
            dialog.dismiss();
        });
        builder.setNegativeButton(getString(R.string.Cancel), (dialog, which) -> dialog.dismiss());
        showDialog(builder.create());
    }

    private static String masked(String key) {
        if (TextUtils.isEmpty(key)) {
            return getString(R.string.OEAiKeyNotSet);
        }
        int length = key.length();
        return length <= 8 ? "••••" : key.substring(0, 4) + "••••" + key.substring(length - 4);
    }

    private class TemperatureCell extends FrameLayout {

        private final SeekBarView seekBar;
        private final TextView valueView;

        public TemperatureCell(Context context) {
            super(context);
            setWillNotDraw(false);

            LinearLayout header = new LinearLayout(context);
            header.setOrientation(LinearLayout.HORIZONTAL);
            header.setGravity(Gravity.CENTER_VERTICAL);

            TextView title = new TextView(context);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            title.setTypeface(AndroidUtilities.bold());
            title.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueHeader));
            title.setText(getString(R.string.OEAiTemperature));
            header.addView(title, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT,
                    LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

            valueView = new TextView(context);
            valueView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            valueView.setTypeface(AndroidUtilities.bold());
            valueView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueHeader));
            valueView.setPadding(dp(5.33f), dp(2), dp(5.33f), dp(2));
            valueView.setBackground(Theme.createRoundRectDrawable(dp(4),
                    Theme.multAlpha(getThemedColor(Theme.key_windowBackgroundWhiteBlueHeader), 0.15f)));
            header.addView(valueView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT,
                    LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL, 6, 1, 0, 0));

            addView(header, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 21, 15, 21, 0));

            FrameLayout edges = new FrameLayout(context);
            TextView left = new TextView(context);
            left.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            left.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
            left.setText(getString(R.string.OEAiTemperatureExact));
            edges.addView(left, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT,
                    LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.CENTER_VERTICAL));
            TextView right = new TextView(context);
            right.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            right.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
            right.setText(getString(R.string.OEAiTemperatureVaried));
            edges.addView(right, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT,
                    LayoutHelper.WRAP_CONTENT, Gravity.RIGHT | Gravity.CENTER_VERTICAL));
            addView(edges, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT,
                    LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.TOP, 21, 48, 21, 0));

            seekBar = new SeekBarView(context);
            seekBar.setReportChanges(true);
            seekBar.setSeparatorsCount(MAX_TEMPERATURE + 1);
            seekBar.setDelegate((stop, progress) -> {
                AiConfig.setTemperature(Math.round(progress * MAX_TEMPERATURE));
                updateValue();
            });
            addView(seekBar, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 38,
                    Gravity.LEFT | Gravity.TOP, 9, 72, 9, 0));

            updateValue();
        }

        @Override
        public boolean dispatchTouchEvent(MotionEvent event) {
            int action = event.getActionMasked();
            if (action == MotionEvent.ACTION_DOWN) {
                float y = event.getY();
                if (y >= seekBar.getTop() - dp(8) && y <= seekBar.getBottom() + dp(8)) {
                    sliderTouched = true;
                    ViewParent parent = getParent();
                    if (parent != null) {
                        parent.requestDisallowInterceptTouchEvent(true);
                    }
                }
            } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
                sliderTouched = false;
            }
            return super.dispatchTouchEvent(event);
        }

        private void updateValue() {
            valueView.setText(String.format(Locale.US, "%.1f", AiConfig.getTemperature() / 10f));
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            super.onMeasure(MeasureSpec.makeMeasureSpec(
                            MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(dp(118), MeasureSpec.EXACTLY));
            seekBar.setProgress(AiConfig.getTemperature() / (float) MAX_TEMPERATURE);
            updateValue();
        }
    }

    private class ListAdapter extends BaseListAdapter {

        public ListAdapter(Context context) {
            super(context);
        }

        @Override
        protected boolean isSectionContent(int viewType) {
            if (viewType == TYPE_TEMPERATURE) {
                return true;
            }
            return super.isSectionContent(viewType);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_TEMPERATURE) {
                temperatureCell = new TemperatureCell(mContext);
                temperatureCell.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT));
                return new RecyclerListView.Holder(temperatureCell);
            }
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            if (holder.getItemViewType() == TYPE_TEMPERATURE) {
                return false;
            }
            return super.isEnabled(holder);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position,
                                     boolean partial) {
            switch (holder.getItemViewType()) {
                case TYPE_HEADER: {
                    HeaderCell cell = (HeaderCell) holder.itemView;
                    if (position == serviceHeaderRow) {
                        cell.setText(getString(R.string.OEAiServiceHeader));
                    } else if (position == generationHeaderRow) {
                        cell.setText(getString(R.string.OEAiGenerationHeader));
                    } else if (position == telegramHeaderRow) {
                        cell.setText(getString(R.string.OEAiTelegramHeader));
                    }
                    break;
                }
                case TYPE_CHECK: {
                    TextCheckCell cell = (TextCheckCell) holder.itemView;
                    if (position == streamingRow) {
                        cell.setTextAndCheck(getString(R.string.OEAiStreaming),
                                AiConfig.getResponseStreaming(), true);
                    } else if (position == saveHistoryRow) {
                        cell.setTextAndCheck(getString(R.string.OEAiSaveHistory),
                                AiConfig.getSaveHistory(), true);
                    } else if (position == disableToolsRow) {
                        cell.setTextAndValueAndCheck(getString(R.string.OEAiDisableTools),
                                getString(R.string.OEAiDisableToolsInfo), AiConfig.getDisableTools(), true, true);
                    } else if (position == replaceEditorRow) {
                        cell.setTextAndValueAndCheck(getString(R.string.OEAiReplaceEditor),
                                getString(R.string.OEAiReplaceEditorInfo), AiConfig.getReplaceTelegramEditor(currentAccount), true, true);
                    } else if (position == replaceSummariesRow) {
                        cell.setTextAndValueAndCheck(getString(R.string.OEAiReplaceSummaries),
                                getString(R.string.OEAiReplaceSummariesInfo), AiConfig.getReplaceTelegramSummaries(currentAccount), true, false);
                    }
                    break;
                }
                case TYPE_SETTINGS: {
                    TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                    cell.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
                    cell.setTextValueColor(getThemedColor(Theme.key_windowBackgroundWhiteValueText));
                    if (position == providerRow) {
                        cell.setTextAndValue(getString(R.string.OEAiProvider),
                                providerTitle(), true);
                    } else if (position == urlRow) {
                        cell.setTextAndValue(getString(R.string.OEAiUrl), service().getUrl(), true);
                    } else if (position == modelRow) {
                        if (service().isOnDevice()) {
                            String modelName = OnDeviceNanoClient.getCachedModelName();
                            int nanoStatus = OnDeviceNanoClient.getCachedStatus();
                            String progress = OnDeviceNanoClient.getDownloadProgress();
                            String statusLabel;
                            if (OnDeviceNanoClient.isDownloading()) {
                                String downloadingText = getString(R.string.OEAiNanoDownloading);
                                statusLabel = modelName + " \u00b7 " + (TextUtils.isEmpty(progress)
                                        ? downloadingText : downloadingText + " " + progress);
                                cell.setTextValueColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueText));
                            } else if (nanoStatus == OnDeviceNanoClient.STATUS_AVAILABLE) {
                                statusLabel = modelName + " \u00b7 " + getString(R.string.OEAiNanoReady);
                                cell.setTextValueColor(getThemedColor(Theme.key_windowBackgroundWhiteGreenText));
                            } else if (nanoStatus == OnDeviceNanoClient.STATUS_DOWNLOADABLE) {
                                statusLabel = modelName + " \u00b7 " + getString(R.string.OEAiNanoTapToDownload);
                                cell.setTextValueColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueText));
                            } else if (nanoStatus == OnDeviceNanoClient.STATUS_UNKNOWN) {
                                statusLabel = modelName + " \u00b7 " + getString(R.string.OEAiNanoChecking);
                            } else {
                                statusLabel = modelName + " \u00b7 " + getString(R.string.OEAiNanoUnavailable);
                                cell.setTextValueColor(getThemedColor(Theme.key_text_RedRegular));
                            }
                            cell.setTextAndValue(getString(R.string.OEAiModel), statusLabel, true);
                        } else {
                            cell.setTextAndValue(getString(R.string.OEAiModel), modelTitle(), true);
                        }
                    } else if (position == cancelDownloadRow) {
                        cell.setText(getString(R.string.OEAiNanoCancelDownloadBtn), true);
                        cell.setTextColor(getThemedColor(Theme.key_text_RedRegular));
                    } else if (position == reasoningRow) {
                        cell.setTextAndValue(getString(R.string.OEAiReasoning),
                                reasoningTitle(), true);
                    } else if (position == fallbackRow) {
                        cell.setTextAndValue(getString(R.string.OEAiCloudFallback),
                                fallbackTitle(), true);
                    } else if (position == keyRow) {
                        cell.setTextAndValue(getString(R.string.OEAiKey),
                                masked(service().getKey()), true);
                    } else if (position == getKeyRow) {
                        cell.setText(getString(R.string.OEAiGetKey), true);
                        cell.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueText));
                    } else if (position == presetsRow) {
                        cell.setTextAndValue(getString(R.string.OEAiPresets),
                                describe(service()), true);
                    } else if (position == testRow) {
                        cell.setTextAndValue(getString(R.string.OEAiTest),
                                testStatus == null ? "" : testStatus, false);
                        if (testStatus != null) {
                            cell.setTextValueColor(getThemedColor(testFailed
                                    ? Theme.key_text_RedRegular
                                    : Theme.key_windowBackgroundWhiteGreenText));
                        }
                        cell.setDrawLoading(testRequestId != null, 20, true);
                    } else if (position == roleRow) {
                        cell.setTextAndValue(getString(R.string.OEAiRole),
                                AiController.getSelectedRole().getName(), true);
                    } else if (position == clearHistoryRow) {
                        cell.setText(getString(R.string.OEAiClearHistory), false);
                        cell.setTextColor(getThemedColor(Theme.key_text_RedRegular));
                    }
                    break;
                }
                case TYPE_INFO_PRIVACY: {
                    TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                    boolean bottom = position == telegramDividerRow;
                    if (position == serviceDividerRow) {
                        cell.setText(getString(service().isOnDevice()
                                ? R.string.OEAiNanoServiceInfo : R.string.OEAiServiceInfo));
                    } else if (position == generationDividerRow) {
                        cell.setText(getString(R.string.OEAiGenerationInfo));
                    } else if (position == telegramDividerRow) {
                        cell.setText(getString(R.string.OEAiTelegramInfo));
                    }
                    cell.setBackground(Theme.getThemedDrawable(mContext,
                            bottom ? R.drawable.greydivider_bottom : R.drawable.greydivider,
                            Theme.key_windowBackgroundGrayShadow));
                    break;
                }
            }
        }

        @Override
        public int getItemViewType(int position) {
            if (position == serviceHeaderRow || position == generationHeaderRow || position == telegramHeaderRow) {
                return TYPE_HEADER;
            }
            if (position == serviceDividerRow || position == generationDividerRow || position == telegramDividerRow) {
                return TYPE_INFO_PRIVACY;
            }
            if (position == temperatureRow) {
                return TYPE_TEMPERATURE;
            }
            if (position == streamingRow || position == saveHistoryRow || position == disableToolsRow
                    || position == replaceEditorRow || position == replaceSummariesRow) {
                return TYPE_CHECK;
            }
            return TYPE_SETTINGS;
        }
    }
}
