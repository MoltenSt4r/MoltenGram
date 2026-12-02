package app.exteraless.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.text.TextUtils;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.CheckBoxCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextCheckCell2;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.Stories.recorder.DualCameraView;
import org.telegram.ui.Components.RecyclerListView;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import app.exteraless.chats.ChatsConfig;
import kotlin.Unit;
import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.config.ConfigItem;
import tw.nekomimi.nekogram.helpers.PopupHelper;
import tw.nekomimi.nekogram.helpers.TranscribeHelper;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.ui.PopupBuilder;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;
import xyz.nextalone.nagram.NaConfig;

/**
 * Dedicated "Media and Camera" sub-screen for Chats settings:
 * Camera, Photos, Playback/Videos, and Voice Messages & Speech-to-Text (including Android System STT).
 */
public class OpenExteraMediaCameraActivity extends BaseNekoSettingsActivity {

    private static final int TYPE_EXPANDABLE_SWITCH = 200;
    private static final int TYPE_ROUND_CHECK = 201;

    private static final int CAMERA_TYPE_SYSTEM = 0;
    private static final int CAMERA_TYPE_CAMERA_X = 2;
    private static final int VIDEO_CAMERA_ASK = 2;

    // Camera
    private int cameraHeaderRow;
    private int cameraTypeRow;
    private int extendedSettingsGroupRow;
    private int seamlessSwitchingRow;
    private int extendedFpsRow;
    private int cameraStabilizationRow;
    private int startWithWideAngleRow;
    private int cameraMirrorModeRow;
    private boolean extendedSettingsExpanded;
    private int videoMessagesCameraRow;
    private int rememberLastUsedCameraRow;
    private int zoomSliderRow;
    private int staticZoomRow;
    private int cameraDividerRow;

    // Photos
    private int photoHeaderRow;
    private int alwaysSendHdRow;
    private int hdrPhotosRow;
    private int disableInstantCameraRow;
    private int photoDividerRow;

    // Playback / Videos
    private int videosHeaderRow;
    private int doubleTapSeekDurationRow;
    private int preferOriginalQualityRow;
    private int enhancedVideoBitrateRow;
    private int videoPlayerDecoderRow;
    private int swipeToPipRow;
    private int unmuteWithVolumeButtonsRow;
    private int showSmallGifRow;
    private int pauseGroupRow;
    private int pauseVideoRow;
    private int pauseVoiceRow;
    private int pauseRoundRow;
    private boolean pauseExpanded;
    private int videosDividerRow;

    // Voice & STT
    private int transcribeHeaderRow;
    private int voiceChangerRow;
    private int voiceEnhancementsRow;
    private int dontAutoPlayNextVoiceRow;
    private int disableProximityEventsRow;
    private int transcribeProviderRow;
    private int cloudflareCredentialsRow;
    private int geminiApiKeyRow;
    private int openAiCredentialsRow;
    private int voskModelsRow;
    private int groqApiKeyRow;
    private int systemSttServiceRow;
    private int transcribeDividerRow;

    private List<ResolveInfo> cachedSttServices;

    @Override
    public boolean onFragmentCreate() {
        ChatsConfig.init();
        return super.onFragmentCreate();
    }

    @Override
    protected java.util.List<CollapsibleGroup> collapsibleGroups() {
        return java.util.Arrays.asList(
                new CollapsibleGroup(() -> extendedSettingsExpanded, expanded -> extendedSettingsExpanded = expanded),
                new CollapsibleGroup(() -> pauseExpanded, expanded -> pauseExpanded = expanded));
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        // 1. Camera
        cameraHeaderRow = addRow("cameraHeader");
        cameraTypeRow = addRow("cameraType");
        seamlessSwitchingRow = extendedFpsRow = cameraStabilizationRow
                = startWithWideAngleRow = cameraMirrorModeRow = -1;
        if (cameraTypeIndex() != CAMERA_TYPE_SYSTEM) {
            extendedSettingsGroupRow = addRow("extendedSettings");
            if (extendedSettingsExpanded) {
                if (isSeamlessSwitchingAvailable()) {
                    seamlessSwitchingRow = addRow();
                }
                extendedFpsRow = addRow();
                cameraStabilizationRow = addRow();
                startWithWideAngleRow = addRow();
                if (cameraTypeIndex() == CAMERA_TYPE_CAMERA_X) {
                    cameraMirrorModeRow = addRow();
                }
            }
            if (!isSeamlessSwitchingAvailable() && isSeamlessSwitchingEnabled()) {
                setSeamlessSwitching(false);
            }
        } else {
            extendedSettingsGroupRow = -1;
        }
        videoMessagesCameraRow = addRow("videoMessagesCamera");
        rememberLastUsedCameraRow = NaConfig.INSTANCE.getCameraInVideoMessages().Int() != VIDEO_CAMERA_ASK
                ? addRow("rememberLastUsedCamera") : -1;
        zoomSliderRow = addRow("zoomSlider");
        staticZoomRow = addRow("staticZoom");
        cameraDividerRow = addRow();

        // 2. Photos
        photoHeaderRow = addRow("photoHeader");
        alwaysSendHdRow = addRow("alwaysSendInHD");
        hdrPhotosRow = addRow("hdrPhotos");
        disableInstantCameraRow = addRow("disableInstantCamera", "DisableInstantCamera");
        photoDividerRow = addRow();

        // 3. Playback / Videos
        videosHeaderRow = addRow("videosHeader");
        doubleTapSeekDurationRow = addRow("doubleTapSeekDuration");
        preferOriginalQualityRow = addRow("preferOriginalQuality");
        enhancedVideoBitrateRow = addRow("enhancedVideoBitrate", "EnhancedVideoBitrate");
        videoPlayerDecoderRow = addRow("videoPlayerDecoder", "VideoPlayerDecoder");
        swipeToPipRow = addRow("swipeToPip");
        unmuteWithVolumeButtonsRow = addRow("unmuteWithVolumeButtons");
        showSmallGifRow = addRow("showSmallGIF", "ShowSmallGIF");
        pauseGroupRow = addRow("pauseOnMinimize");
        if (pauseExpanded) {
            pauseVideoRow = addRow();
            pauseVoiceRow = addRow();
            pauseRoundRow = addRow();
        } else {
            pauseVideoRow = pauseVoiceRow = pauseRoundRow = -1;
        }
        videosDividerRow = addRow();

        // 4. Voice Messages & Speech-to-Text
        transcribeHeaderRow = addRow("transcribeHeader");
        voiceChangerRow = addRow("voiceChanger");
        voiceEnhancementsRow = addRow("noiseSuppressAndVoiceEnhance", "NoiseSuppressAndVoiceEnhance");
        dontAutoPlayNextVoiceRow = addRow("dontAutoPlayNextVoice", "DontAutoPlayNextVoice");
        disableProximityEventsRow = addRow("disableProximityEvents", "DisableProximityEvents");
        transcribeProviderRow = addRow("transcribeProvider", "TranscribeProviderShort");
        cloudflareCredentialsRow = addRow("cloudflareCredentials", "CloudflareCredentials");
        geminiApiKeyRow = addRow("llmProviderGeminiKey", "LlmProviderGeminiKey");
        openAiCredentialsRow = NaConfig.INSTANCE.getTranscribeProvider().Int() == TranscribeHelper.TRANSCRIBE_OPENAI
                ? addRow("transcribeProviderOpenAI", "TranscribeProviderOpenAI") : -1;
        voskModelsRow = NaConfig.INSTANCE.getTranscribeProvider().Int() == TranscribeHelper.TRANSCRIBE_VOSK
                ? addRow("voskModels", "VoskModelsShort") : -1;
        groqApiKeyRow = NaConfig.INSTANCE.getTranscribeProvider().Int() == TranscribeHelper.TRANSCRIBE_GROQ
                ? addRow("groqApiKey", "LlmProviderGroqKey") : -1;
        systemSttServiceRow = NaConfig.INSTANCE.getTranscribeProvider().Int() == TranscribeHelper.TRANSCRIBE_SYSTEM
                ? addRow("systemSttService", "SystemSttService") : -1;
        transcribeDividerRow = addRow();
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OEChatsMedia);
    }

    @Override
    public int getSearchGuid() {
        return 24200;
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.msg_photos;
    }

    @Override
    public String getSearchPrefix() {
        return "OEMedia";
    }

    @Override
    protected String getKey() {
        return "exteraless_media";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == cameraTypeRow) {
            showOptions(view, cameraTypeOptions(), index -> {
                setCameraTypeIndex(index);
                reloadList();
            });
            return;
        } else if (position == extendedSettingsGroupRow) {
            extendedSettingsExpanded = !extendedSettingsExpanded;
            reloadList();
            return;
        } else if (position == videoMessagesCameraRow) {
            showOptions(view, videoMessagesCameraOptions(), index -> {
                NaConfig.INSTANCE.getCameraInVideoMessages().setConfigInt(index);
                reloadList();
            });
            return;
        } else if (position == doubleTapSeekDurationRow) {
            showOptions(view, seekDurationOptions(), index -> {
                ChatsConfig.doubleTapSeekDuration.setConfigInt(index);
                if (listAdapter != null) listAdapter.notifyItemChanged(position);
            });
            return;
        } else if (position == videoPlayerDecoderRow) {
            showOptions(view, videoPlayerDecoderOptions(), index -> {
                NaConfig.INSTANCE.getPlayerDecoder().setConfigInt(index);
                if (listAdapter != null) listAdapter.notifyItemChanged(position);
            });
            return;
        } else if (position == pauseGroupRow) {
            pauseExpanded = !pauseExpanded;
            reloadList();
            return;
        } else if (position == voiceChangerRow) {
            presentFragment(new OpenExteraVoiceChangerActivity());
            return;
        } else if (position == transcribeProviderRow) {
            showOptions(view, transcribeProviderOptions(), index -> {
                NaConfig.INSTANCE.getTranscribeProvider().setConfigInt(index);
                reloadList();
            });
            return;
        } else if (position == cloudflareCredentialsRow) {
            TranscribeHelper.showCfCredentialsDialog(this);
            return;
        } else if (position == geminiApiKeyRow) {
            TranscribeHelper.showGeminiApiKeyDialog(this);
            return;
        } else if (position == openAiCredentialsRow) {
            TranscribeHelper.showOpenAiCredentialsDialog(this);
            return;
        } else if (position == voskModelsRow) {
            presentFragment(new app.exteraless.speech.VoskSettingsActivity());
            return;
        } else if (position == groqApiKeyRow) {
            TranscribeHelper.showGroqApiKeyDialog(this);
            return;
        } else if (position == systemSttServiceRow) {
            showSystemSttServiceDialog();
            return;
        } else if (position == seamlessSwitchingRow) {
            boolean next = !isSeamlessSwitchingEnabled();
            setSeamlessSwitching(next);
            if (view instanceof CheckBoxCell) {
                ((CheckBoxCell) view).setChecked(next, true);
            }
            if (listAdapter != null && extendedSettingsGroupRow >= 0) {
                listAdapter.notifyItemChanged(extendedSettingsGroupRow);
            }
            return;
        }

        ConfigItem item = configForRow(position);
        if (item == null) {
            return;
        }
        boolean next = item.toggleConfigBool();
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(next);
        } else if (view instanceof CheckBoxCell) {
            ((CheckBoxCell) view).setChecked(next, true);
        }
        int groupHeader = groupHeaderFor(position);
        if (groupHeader >= 0 && listAdapter != null) {
            listAdapter.notifyItemChanged(groupHeader);
        }
    }

    private int groupHeaderFor(int position) {
        if (position == seamlessSwitchingRow || position == extendedFpsRow
                || position == cameraStabilizationRow || position == startWithWideAngleRow
                || position == cameraMirrorModeRow) {
            return extendedSettingsGroupRow;
        }
        if (position == pauseVideoRow || position == pauseVoiceRow || position == pauseRoundRow) {
            return pauseGroupRow;
        }
        return -1;
    }

    private ConfigItem configForRow(int position) {
        if (position == extendedFpsRow) return ChatsConfig.extendedFramesPerSecond;
        if (position == cameraStabilizationRow) return ChatsConfig.cameraStabilization;
        if (position == startWithWideAngleRow) return ChatsConfig.startWithWideAngleCamera;
        if (position == cameraMirrorModeRow) return ChatsConfig.cameraMirrorMode;
        if (position == rememberLastUsedCameraRow) return ChatsConfig.rememberLastUsedCamera;
        if (position == zoomSliderRow) return ChatsConfig.zoomSlider;
        if (position == staticZoomRow) return ChatsConfig.staticZoom;
        if (position == alwaysSendHdRow) return ChatsConfig.alwaysSendInHD;
        if (position == hdrPhotosRow) return ChatsConfig.hdrPhotos;
        if (position == disableInstantCameraRow) return NekoConfig.disableInstantCamera;
        if (position == preferOriginalQualityRow) return ChatsConfig.preferOriginalQuality;
        if (position == enhancedVideoBitrateRow) return NaConfig.INSTANCE.getEnhancedVideoBitrate();
        if (position == swipeToPipRow) return ChatsConfig.swipeToPip;
        if (position == unmuteWithVolumeButtonsRow) return ChatsConfig.unmuteWithVolumeButtons;
        if (position == showSmallGifRow) return NaConfig.INSTANCE.getShowSmallGIF();
        if (position == pauseVideoRow) return NekoConfig.autoPauseVideo;
        if (position == pauseVoiceRow) return ChatsConfig.pauseOnMinimizeVoice;
        if (position == pauseRoundRow) return ChatsConfig.pauseOnMinimizeRound;
        if (position == voiceEnhancementsRow) return NaConfig.INSTANCE.getNoiseSuppressAndVoiceEnhance();
        if (position == dontAutoPlayNextVoiceRow) return NaConfig.INSTANCE.getDontAutoPlayNextVoice();
        if (position == disableProximityEventsRow) return NekoConfig.disableProximityEvents;
        return null;
    }

    private static boolean isSeamlessSwitchingAvailable() {
        Context context = ApplicationLoader.applicationContext;
        return context != null && DualCameraView.dualAvailableStatic(context);
    }

    private static boolean isSeamlessSwitchingEnabled() {
        Context context = ApplicationLoader.applicationContext;
        return context != null && DualCameraView.roundDualAvailableStatic(context);
    }

    private static void setSeamlessSwitching(boolean value) {
        MessagesController.getGlobalMainSettings().edit().putBoolean("rounddual_available", value).apply();
    }

    private int cameraTypeIndex() {
        return ChatsConfig.cameraType();
    }

    private void setCameraTypeIndex(int index) {
        if (cameraTypeIndex() != index) {
            ChatsConfig.cameraType.setConfigInt(index);
        }
    }

    private int extendedSettingsTotal() {
        int total = 3;
        if (isSeamlessSwitchingAvailable()) total++;
        if (cameraTypeIndex() == CAMERA_TYPE_CAMERA_X) total++;
        return total;
    }

    private int extendedSettingsSelected() {
        int n = 0;
        if (isSeamlessSwitchingAvailable() && isSeamlessSwitchingEnabled()) n++;
        if (ChatsConfig.extendedFramesPerSecond.Bool()) n++;
        if (ChatsConfig.cameraStabilization.Bool()) n++;
        if (ChatsConfig.startWithWideAngleCamera.Bool()) n++;
        if (cameraTypeIndex() == CAMERA_TYPE_CAMERA_X && ChatsConfig.cameraMirrorMode.Bool()) n++;
        return n;
    }

    private void toggleAllExtendedSettings() {
        boolean enable = extendedSettingsSelected() == 0;
        if (isSeamlessSwitchingAvailable()) setSeamlessSwitching(enable);
        ChatsConfig.extendedFramesPerSecond.setConfigBool(enable);
        ChatsConfig.cameraStabilization.setConfigBool(enable);
        ChatsConfig.startWithWideAngleCamera.setConfigBool(enable);
        if (cameraTypeIndex() == CAMERA_TYPE_CAMERA_X) {
            ChatsConfig.cameraMirrorMode.setConfigBool(enable);
        }
        reloadList();
    }

    private int pauseSelected() {
        int n = 0;
        if (NekoConfig.autoPauseVideo.Bool()) n++;
        if (ChatsConfig.pauseOnMinimizeVoice.Bool()) n++;
        if (ChatsConfig.pauseOnMinimizeRound.Bool()) n++;
        return n;
    }

    private void toggleAllPause() {
        boolean enable = pauseSelected() == 0;
        NekoConfig.autoPauseVideo.setConfigBool(enable);
        ChatsConfig.pauseOnMinimizeVoice.setConfigBool(enable);
        ChatsConfig.pauseOnMinimizeRound.setConfigBool(enable);
        reloadList();
    }

    private CharSequence[] cameraTypeOptions() {
        return new CharSequence[]{
                getString(R.string.Default),
                getString(R.string.OEChatsCameraTypeCamera2),
                getString(R.string.OEChatsCameraTypeCameraX)
        };
    }

    private CharSequence[] videoMessagesCameraOptions() {
        return new CharSequence[]{
                getString(R.string.CameraInVideoMessagesFront),
                getString(R.string.CameraInVideoMessagesRear),
                getString(R.string.CameraInVideoMessagesAsk)
        };
    }

    private CharSequence[] seekDurationOptions() {
        int[] durations = ChatsConfig.SEEK_DURATIONS;
        CharSequence[] result = new CharSequence[durations.length];
        for (int a = 0; a < durations.length; a++) {
            result[a] = LocaleController.formatPluralString("Seconds", durations[a]);
        }
        return result;
    }

    private CharSequence[] videoPlayerDecoderOptions() {
        return new CharSequence[]{
                getString(R.string.VideoPlayerDecoderHardware),
                getString(R.string.VideoPlayerDecoderPreferHW),
                getString(R.string.VideoPlayerDecoderPreferSW),
        };
    }

    private CharSequence[] transcribeProviderOptions() {
        return new CharSequence[]{
                getString(R.string.TranscribeProviderAuto),
                getString(R.string.TelegramPremium),
                getString(R.string.TranscribeProviderWorkersAI),
                getString(R.string.TranscribeProviderGemini),
                getString(R.string.TranscribeProviderOpenAI),
                getString(R.string.TranscribeProviderVosk),
                getString(R.string.TranscribeProviderGroq),
                getString(R.string.TranscribeProviderSystem)
        };
    }

    private List<ResolveInfo> getInstalledSttServices(Context context) {
        if (cachedSttServices == null) {
            cachedSttServices = app.exteraless.speech.SystemSttTranscriber.getInstalledServices(context);
        }
        return cachedSttServices;
    }

    private void showSystemSttServiceDialog() {
        Context context = getParentActivity();
        if (context == null) return;
        PackageManager pm = context.getPackageManager();
        cachedSttServices = null;
        List<ResolveInfo> services = getInstalledSttServices(context);
        ArrayList<CharSequence> names = new ArrayList<>();
        List<String> values = new ArrayList<>();

        names.add(getString(R.string.SystemSttServiceDefault));
        values.add("");

        String currentService = NaConfig.INSTANCE.getTranscribeProviderSystemService().String();
        int selectedIndex = 0;

        for (int i = 0; i < services.size(); i++) {
            ResolveInfo info = services.get(i);
            String label = info.loadLabel(pm).toString();
            String comp = new ComponentName(info.serviceInfo.packageName, info.serviceInfo.name).flattenToString();
            names.add(label);
            values.add(comp);
            if (comp.equals(currentService)) {
                selectedIndex = i + 1;
            }
        }

        PopupHelper.show(names, getString(R.string.SystemSttService), selectedIndex, context, which -> {
            NaConfig.INSTANCE.getTranscribeProviderSystemService().setConfigString(values.get(which));
            reloadList();
        }, getResourceProvider());
    }

    private String getSystemSttServiceLabel() {
        String current = NaConfig.INSTANCE.getTranscribeProviderSystemService().String();
        if (TextUtils.isEmpty(current)) {
            return getString(R.string.SystemSttServiceDefault);
        }
        Context context = getParentActivity();
        if (context != null) {
            PackageManager pm = context.getPackageManager();
            List<ResolveInfo> services = getInstalledSttServices(context);
            for (ResolveInfo info : services) {
                String comp = new ComponentName(info.serviceInfo.packageName, info.serviceInfo.name).flattenToString();
                if (comp.equals(current)) {
                    return info.loadLabel(pm).toString();
                }
            }
        }
        return current;
    }

    private interface OnIndexSelected {
        void run(int index);
    }

    private void showOptions(View view, CharSequence[] options, OnIndexSelected onSelected) {
        PopupBuilder builder = new PopupBuilder(view);
        builder.setItems(new ArrayList<>(Arrays.asList(options)), (index, text) -> {
            onSelected.run(index);
            return Unit.INSTANCE;
        });
        builder.show();
    }

    private static int clampIndex(int value, int size) {
        return value >= 0 && value < size ? value : 0;
    }

    private void reloadList() {
        updateRows();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    private class ListAdapter extends BaseListAdapter {

        ListAdapter(Context context) {
            super(context);
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_EXPANDABLE_SWITCH) {
                TextCheckCell2 cell = new TextCheckCell2(mContext);
                cell.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                return new RecyclerListView.Holder(cell);
            }
            if (viewType == TYPE_ROUND_CHECK) {
                CheckBoxCell cell = new CheckBoxCell(mContext, 4, 21, getResourceProvider());
                cell.getCheckBoxRound().setDrawBackgroundAsArc(14);
                cell.getCheckBoxRound().setColor(Theme.key_switch2TrackChecked, Theme.key_radioBackground, Theme.key_checkboxCheck);
                cell.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                return new RecyclerListView.Holder(cell);
            }
            return super.onCreateViewHolder(parent, viewType);
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            int type = holder.getItemViewType();
            if (type == TYPE_HEADER) {
                HeaderCell cell = (HeaderCell) holder.itemView;
                if (position == cameraHeaderRow) {
                    cell.setText(getString(R.string.VoipCamera));
                } else if (position == photoHeaderRow) {
                    cell.setText(getString(R.string.OEChatsPhoto));
                } else if (position == videosHeaderRow) {
                    cell.setText(getString(R.string.OEChatsPlaybackHeader));
                } else if (position == transcribeHeaderRow) {
                    cell.setText(getString(R.string.OEChatsVoiceHeader));
                }
            } else if (type == TYPE_SETTINGS) {
                TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                if (position == cameraTypeRow) {
                    CharSequence[] options = cameraTypeOptions();
                    cell.setTextAndValue(getString(R.string.OEChatsCameraType),
                            options[clampIndex(cameraTypeIndex(), options.length)], true);
                } else if (position == videoMessagesCameraRow) {
                    CharSequence[] options = videoMessagesCameraOptions();
                    cell.setTextAndValue(getString(R.string.CameraInVideoMessages),
                            options[clampIndex(NaConfig.INSTANCE.getCameraInVideoMessages().Int(), options.length)], true);
                } else if (position == doubleTapSeekDurationRow) {
                    CharSequence[] options = seekDurationOptions();
                    cell.setTextAndValue(getString(R.string.OEChatsDoubleTapSeekDuration),
                            options[clampIndex(ChatsConfig.doubleTapSeekDuration.Int(), options.length)], true);
                } else if (position == videoPlayerDecoderRow) {
                    CharSequence[] options = videoPlayerDecoderOptions();
                    cell.setTextAndValue(getString(R.string.VideoPlayerDecoder),
                            options[clampIndex(NaConfig.INSTANCE.getPlayerDecoder().Int(), options.length)], true);
                } else if (position == voiceChangerRow) {
                    String status = ChatsConfig.voiceChangerEnabled.Bool()
                            ? getString(R.string.NotificationsOn) : getString(R.string.NotificationsOff);
                    cell.setTextAndValue(getString(R.string.OEVoiceChanger), status, true);
                } else if (position == transcribeProviderRow) {
                    CharSequence[] options = transcribeProviderOptions();
                    cell.setTextAndValue(getString(R.string.TranscribeProviderShort),
                            options[clampIndex(NaConfig.INSTANCE.getTranscribeProvider().Int(), options.length)], true);
                } else if (position == cloudflareCredentialsRow) {
                    boolean set = !TextUtils.isEmpty(NaConfig.INSTANCE.getTranscribeProviderCfAccountID().String())
                            && !TextUtils.isEmpty(NaConfig.INSTANCE.getTranscribeProviderCfApiToken().String());
                    cell.setTextAndValue(getString(R.string.CloudflareCredentials),
                            getString(set ? R.string.OEAppearanceCustomBubbleBgSet : R.string.CustomPillSecretNotSet), true);
                } else if (position == geminiApiKeyRow) {
                    boolean set = !TextUtils.isEmpty(NaConfig.INSTANCE.getTranscribeProviderGeminiApiKey().String())
                            || !TextUtils.isEmpty(NaConfig.INSTANCE.getLlmProviderGeminiKey().String());
                    cell.setTextAndValue(getString(R.string.LlmProviderGeminiKey),
                            getString(set ? R.string.OEAppearanceCustomBubbleBgSet : R.string.CustomPillSecretNotSet),
                            openAiCredentialsRow != -1 || voskModelsRow != -1 || groqApiKeyRow != -1 || systemSttServiceRow != -1);
                } else if (position == openAiCredentialsRow) {
                    boolean set = !TextUtils.isEmpty(NaConfig.INSTANCE.getTranscribeProviderOpenAiApiBase().String())
                            && !TextUtils.isEmpty(NaConfig.INSTANCE.getTranscribeProviderOpenAiModel().String())
                            && !TextUtils.isEmpty(NaConfig.INSTANCE.getTranscribeProviderOpenAiApiKey().String());
                    cell.setTextAndValue(getString(R.string.TranscribeProviderOpenAI),
                            getString(set ? R.string.OEAppearanceCustomBubbleBgSet : R.string.CustomPillSecretNotSet), false);
                } else if (position == voskModelsRow) {
                    String val = app.exteraless.speech.VoskManager.hasAnyModel()
                            ? app.exteraless.speech.VoskManager.getLanguage().toUpperCase(Locale.US)
                            : getString(R.string.CustomPillSecretNotSet);
                    cell.setTextAndValue(getString(R.string.VoskModelsShort), val, false);
                } else if (position == groqApiKeyRow) {
                    boolean set = !TextUtils.isEmpty(NaConfig.INSTANCE.getTranscribeProviderGroqApiKey().String())
                            || !TextUtils.isEmpty(NaConfig.INSTANCE.getLlmProviderGroqKey().String());
                    cell.setTextAndValue(getString(R.string.LlmProviderGroqKey),
                            getString(set ? R.string.OEAppearanceCustomBubbleBgSet : R.string.CustomPillSecretNotSet), false);
                } else if (position == systemSttServiceRow) {
                    cell.setTextAndValue(getString(R.string.SystemSttService), getSystemSttServiceLabel(), false);
                }
            } else if (type == TYPE_EXPANDABLE_SWITCH) {
                TextCheckCell2 cell = (TextCheckCell2) holder.itemView;
                cell.useStandardSwitchColors();
                if (position == extendedSettingsGroupRow) {
                    int selected = extendedSettingsSelected();
                    int total = extendedSettingsTotal();
                    cell.setTextAndCheck(getString(R.string.OEChatsExtendedSettings), selected > 0, true);
                    cell.setCollapseArrow(selected + "/" + total, !extendedSettingsExpanded,
                            OpenExteraMediaCameraActivity.this::toggleAllExtendedSettings);
                } else if (position == pauseGroupRow) {
                    int selected = pauseSelected();
                    cell.setTextAndCheck(getString(R.string.OEChatsPauseOnMinimize), selected > 0, pauseExpanded);
                    cell.setCollapseArrow(selected + "/3", !pauseExpanded,
                            OpenExteraMediaCameraActivity.this::toggleAllPause);
                }
            } else if (type == TYPE_ROUND_CHECK) {
                CheckBoxCell cell = (CheckBoxCell) holder.itemView;
                if (position == seamlessSwitchingRow) {
                    cell.setText(getString(R.string.OEChatsSeamlessSwitching), "", isSeamlessSwitchingEnabled(), true, true);
                } else if (position == extendedFpsRow) {
                    cell.setText(getString(R.string.OEChatsExtendedFps), "", ChatsConfig.extendedFramesPerSecond.Bool(), true, true);
                } else if (position == cameraStabilizationRow) {
                    cell.setText(getString(R.string.OEChatsCameraStabilization), "", ChatsConfig.cameraStabilization.Bool(), true, true);
                } else if (position == startWithWideAngleRow) {
                    cell.setText(getString(R.string.OEChatsStartWithWideAngle), "", ChatsConfig.startWithWideAngleCamera.Bool(), cameraMirrorModeRow != -1, true);
                } else if (position == cameraMirrorModeRow) {
                    cell.setText(getString(R.string.OEChatsCameraMirrorMode), "", ChatsConfig.cameraMirrorMode.Bool(), false, true);
                } else if (position == pauseVideoRow) {
                    cell.setText(getString(R.string.OEChatsPauseVideo), "", NekoConfig.autoPauseVideo.Bool(), true, true);
                } else if (position == pauseVoiceRow) {
                    cell.setText(getString(R.string.OEChatsPauseVoice), "", ChatsConfig.pauseOnMinimizeVoice.Bool(), true, true);
                } else if (position == pauseRoundRow) {
                    cell.setText(getString(R.string.OEChatsPauseRound), "", ChatsConfig.pauseOnMinimizeRound.Bool(), false, true);
                }
                cell.setPad(1);
                cell.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            } else if (type == TYPE_CHECK) {
                TextCheckCell cell = (TextCheckCell) holder.itemView;
                if (position == rememberLastUsedCameraRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsRememberLastUsedCamera), ChatsConfig.rememberLastUsedCamera.Bool(), true);
                } else if (position == zoomSliderRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsZoomSlider), ChatsConfig.zoomSlider.Bool(), true);
                } else if (position == staticZoomRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsStaticZoom), ChatsConfig.staticZoom.Bool(), false);
                } else if (position == alwaysSendHdRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsAlwaysSendInHD), ChatsConfig.alwaysSendInHD.Bool(), true);
                } else if (position == hdrPhotosRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsHdrPhotos), ChatsConfig.hdrPhotos.Bool(), true);
                } else if (position == disableInstantCameraRow) {
                    cell.setTextAndCheck(getString(R.string.DisableInstantCamera), NekoConfig.disableInstantCamera.Bool(), false);
                } else if (position == preferOriginalQualityRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsPreferOriginalQuality), ChatsConfig.preferOriginalQuality.Bool(), true);
                } else if (position == enhancedVideoBitrateRow) {
                    cell.setTextAndCheck(getString(R.string.EnhancedVideoBitrate), NaConfig.INSTANCE.getEnhancedVideoBitrate().Bool(), true);
                } else if (position == swipeToPipRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsSwipeToPip), ChatsConfig.swipeToPip.Bool(), true);
                } else if (position == unmuteWithVolumeButtonsRow) {
                    cell.setTextAndCheck(getString(R.string.OEChatsUnmuteWithVolumeButtons), ChatsConfig.unmuteWithVolumeButtons.Bool(), true);
                } else if (position == showSmallGifRow) {
                    cell.setTextAndCheck(getString(R.string.ShowSmallGIF), NaConfig.INSTANCE.getShowSmallGIF().Bool(), true);
                } else if (position == voiceEnhancementsRow) {
                    cell.setTextAndCheck(getString(R.string.NoiseSuppressAndVoiceEnhance), NaConfig.INSTANCE.getNoiseSuppressAndVoiceEnhance().Bool(), true);
                } else if (position == dontAutoPlayNextVoiceRow) {
                    cell.setTextAndCheck(getString(R.string.DontAutoPlayNextVoice), NaConfig.INSTANCE.getDontAutoPlayNextVoice().Bool(), true);
                } else if (position == disableProximityEventsRow) {
                    cell.setTextAndCheck(getString(R.string.DisableProximityEvents), NekoConfig.disableProximityEvents.Bool(), true);
                }
            } else if (type == TYPE_INFO_PRIVACY) {
                TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                cell.setText(null);
                boolean bottom = position == transcribeDividerRow;
                cell.setBackground(Theme.getThemedDrawable(mContext,
                        bottom ? R.drawable.greydivider_bottom : R.drawable.greydivider,
                        Theme.key_windowBackgroundGrayShadow));
            }
        }

        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            int type = holder.getItemViewType();
            return type != TYPE_HEADER && type != TYPE_INFO_PRIVACY;
        }

        @Override
        public int getItemViewType(int position) {
            if (position == cameraHeaderRow || position == photoHeaderRow
                    || position == videosHeaderRow || position == transcribeHeaderRow) {
                return TYPE_HEADER;
            }
            if (position == cameraDividerRow || position == photoDividerRow
                    || position == videosDividerRow || position == transcribeDividerRow) {
                return TYPE_INFO_PRIVACY;
            }
            if (position == cameraTypeRow || position == videoMessagesCameraRow
                    || position == doubleTapSeekDurationRow || position == videoPlayerDecoderRow
                    || position == voiceChangerRow || position == transcribeProviderRow
                    || position == cloudflareCredentialsRow || position == geminiApiKeyRow
                    || position == openAiCredentialsRow || position == voskModelsRow
                    || position == groqApiKeyRow || position == systemSttServiceRow) {
                return TYPE_SETTINGS;
            }
            if (position == extendedSettingsGroupRow || position == pauseGroupRow) {
                return TYPE_EXPANDABLE_SWITCH;
            }
            if (groupHeaderFor(position) != -1) {
                return TYPE_ROUND_CHECK;
            }
            return TYPE_CHECK;
        }
    }
}
