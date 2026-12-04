package tw.nekomimi.nekogram.helpers;

import static org.telegram.messenger.LocaleController.getString;
import static org.telegram.ui.ProfileActivity.sendLogs;

import android.app.Activity;
import android.net.Uri;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.ForegroundColorSpan;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.LiteModeSettingsActivity;
import org.telegram.ui.PrivacySettingsActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import app.exteraless.ai.ui.AiSettingsActivity;
import app.exteraless.appearance.ChipFoldersSettingsActivity;
import app.exteraless.chats.TextAnimationSettingsActivity;
import app.exteraless.icons.IconPacksActivity;
import app.exteraless.pillstack.pills.weather.WeatherSettingsActivity;
import app.exteraless.pillstack.PillStackSettingsActivity;
import app.exteraless.player.PlayerSettingsActivity;
import app.exteraless.plugins.ui.PluginStoreSettingsActivity;
import app.exteraless.plugins.ui.PluginsActivity;
import app.exteraless.settings.OpenExteraAppNavigationActivity;
import app.exteraless.settings.OpenExteraAppearanceActivity;
import app.exteraless.settings.OpenExteraAyuMomentsActivity;
import app.exteraless.settings.OpenExteraChatFeedSettingsActivity;
import app.exteraless.settings.OpenExteraChatsActivity;
import app.exteraless.settings.OpenExteraCloudActivity;
import app.exteraless.settings.OpenExteraGeneralActivity;
import app.exteraless.settings.OpenExteraGlyphActivity;
import app.exteraless.settings.OpenExteraHideElementsActivity;
import app.exteraless.settings.OpenExteraMediaCameraActivity;
import app.exteraless.settings.OpenExteraMenusButtonsActivity;
import app.exteraless.settings.OpenExteraOtherActivity;
import app.exteraless.settings.OpenExteraSettingsActivity;
import app.exteraless.settings.OpenExteraToolsActivity;
import app.exteraless.settings.OpenExteraUpdatesActivity;
import app.exteraless.shizuku.ShizukuSettingsActivity;
import app.exteraless.tor.TorSettingsActivity;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.settings.BaseNekoXSettingsActivity;
import tw.nekomimi.nekogram.settings.GhostModeActivity;
import tw.nekomimi.nekogram.settings.NekoAboutActivity;
import tw.nekomimi.nekogram.settings.NekoEmojiSettingsActivity;
import tw.nekomimi.nekogram.settings.NekoPasscodeSettingsActivity;
import tw.nekomimi.nekogram.settings.NekoTranslatorSettingsActivity;

public class SettingsHelper {

    private static final String HOST_NAGRAM = "nasettings";
    private static final String HOST_EXTERALESS = "exteraless";
    private static final String HOST_EXTERAMS = "exterams";
    private static final String HOST_MOLTENGRAM = "moltengram";
    private static final String HOST_MGSETTINGS = "mgsettings";
    private static final String HOST_EXTERASETTINGS = "exterasettings";

    private static final Map<String, String> SEARCH_TITLE_ALIASES = new HashMap<>();
    private static final Map<String, String> TRANSLATOR_ROWS = new HashMap<>();
    private static final Map<String, String> NAGRAM_ROWS = new HashMap<>();
    private static final Map<String, String> MOVED_ROWS = new HashMap<>();

    static {
        SEARCH_TITLE_ALIASES.put("OEGeneral:botPrivacyAlwaysAsk", "OEBotPrivacyAlwaysAsk");
        SEARCH_TITLE_ALIASES.put("OEGeneral:botPrivacyEnabled", "OEBotPrivacyEnabled");
        SEARCH_TITLE_ALIASES.put("OEGeneral:botPrivacyAccount", "OEBotPrivacyAccount");
        SEARCH_TITLE_ALIASES.put("OEAyu:ayuGhost", "GhostMode");
        SEARCH_TITLE_ALIASES.put("OEAyu:ayuDisableAll", "OEGeneralAyuMomentsDisableAll");
        SEARCH_TITLE_ALIASES.put("OEAyu:ayuClearDatabase", "ClearMessageDatabase");
        SEARCH_TITLE_ALIASES.put("OEAppearance:appNavigation", "OEAppearanceNavigation");
        SEARCH_TITLE_ALIASES.put("OEAppearance:hideElements", "OEAppearanceHiding");
        SEARCH_TITLE_ALIASES.put("OEAppearance:hideStories", "OEAppearanceStories");
        SEARCH_TITLE_ALIASES.put("OEChats:menusButtons", "OEChatsMenus");
        SEARCH_TITLE_ALIASES.put("OEChats:mediaCamera", "OEChatsMedia");
        SEARCH_TITLE_ALIASES.put("OEChats:chatFeedSettings", "OEChatsChatFeedTitle");
        SEARCH_TITLE_ALIASES.put("OEChats:unreadCapsule", "OEChatsUnreadCapsule");
        SEARCH_TITLE_ALIASES.put("OEChats:disableGreeting", "OEChatsDisableGreetingSticker");
        SEARCH_TITLE_ALIASES.put("OEChats:hideKeyboardOnScroll", "HideKeyboardOnChatScroll");
        SEARCH_TITLE_ALIASES.put("OEChats:transcribeProvider", "PremiumPreviewVoiceToText");
        SEARCH_TITLE_ALIASES.put("OEGeneral:translator", "TranslatorSettings");
        SEARCH_TITLE_ALIASES.put("OEGeneral:translateInSheet", "OEChatsTranslateInSheet");
        SEARCH_TITLE_ALIASES.put("OEGeneral:glyph", "OEGlyphTitle");
        SEARCH_TITLE_ALIASES.put("OpenExtera:channel", "ProfileChannel");
        SEARCH_TITLE_ALIASES.put("OEGeneral:downloadSpeed", "OEGeneralSpeedHeader");
        SEARCH_TITLE_ALIASES.put("OEGeneral:maxAccountCount", "OEGeneralMaxAccountCount");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3Styles", "OEAppearanceMaterialDesign3");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3Loading", "OEAppearanceNewLoadingStyle");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3Slider", "OEAppearanceSliderStyle");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3Switch", "OEAppearanceSwitchStyle");
        SEARCH_TITLE_ALIASES.put("OEAppearance:navBarStyle", "OEAppearanceNavBarStyle");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3NavBar", "OEAppearanceMd3NavBar");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3ListItems", "OEAppearanceM3ListItems");
        SEARCH_TITLE_ALIASES.put("OEAppearance:fabStudio", "OEFabStudioTitle");
        SEARCH_TITLE_ALIASES.put("OEAppearance:liquidGlass", "SG_GlassSettings");
        SEARCH_TITLE_ALIASES.put("OEAppearance:iosStyles", "OEAppearanceIosDesign");
        SEARCH_TITLE_ALIASES.put("OEAppearance:iosNavBar", "OEAppearanceIosNavigationBarStyle");
        SEARCH_TITLE_ALIASES.put("OEChats:doubleTapReaction", "DoubleTapSetting");
        SEARCH_TITLE_ALIASES.put("OEChats:quickTransition", "OEChatsQuickTransitions");
        SEARCH_TITLE_ALIASES.put("OEChats:inlineMathResult", "OEChatsInlineMath");
        SEARCH_TITLE_ALIASES.put("OEChats:inlineMathSettings", "OEInlineTitle");
        SEARCH_TITLE_ALIASES.put("OEChats:systemSttService", "SystemSttService");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3QrScanner", "OEAppearanceMd3QrScanner");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3Dictation", "OEAppearanceMd3Dictation");
        SEARCH_TITLE_ALIASES.put("OEAppearance:localPremiumFolderIcons", "OEAppearanceLocalPremiumFolderIcons");
        SEARCH_TITLE_ALIASES.put("OEAppearance:startupFolder", "OEStartupFolder");
        SEARCH_TITLE_ALIASES.put("OEChats:searchHashtagChat", "SearchHashtagDefaultPageChat");
        SEARCH_TITLE_ALIASES.put("OEChats:searchHashtagChannel", "SearchHashtagDefaultPageChannel");
        SEARCH_TITLE_ALIASES.put("OEChats:replaceEdited", "OEChatsReplaceEditedWithIcon");
        SEARCH_TITLE_ALIASES.put("OEOther:noBlurMedia", "OEGeneralNoBlurMedia");
        SEARCH_TITLE_ALIASES.put("OEGeneral:keepDownloadsOnChatLeave", "OEGeneralKeepDownloadsOnChatLeave");
        SEARCH_TITLE_ALIASES.put("OEHiding:hideMuteIcon", "OEAppearanceHideMuteIcon");
        SEARCH_TITLE_ALIASES.put("OEHiding:hideFloatingDate", "OEAppearanceHideFloatingDate");
        SEARCH_TITLE_ALIASES.put("OEHiding:hidePinnedByDefault", "OEAppearanceHidePinnedByDefault");
        SEARCH_TITLE_ALIASES.put("OEChats:videoMessagesCamera", "CameraInVideoMessages");
        SEARCH_TITLE_ALIASES.put("OEChats:voskModels", "VoskModelsShort");
        SEARCH_TITLE_ALIASES.put("OEChats:voiceChanger", "OEVoiceChanger");
        SEARCH_TITLE_ALIASES.put("OpenExtera:voiceChanger", "OEVoiceChanger");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:masterEnable", "OEVoiceChangerEnable");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:presets", "OEVoiceChangerPresets");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:pitchSlider", "OEVoiceChangerPitch");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:freqCrushSlider", "OEVoiceChangerFreqCrush");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:bitCrushSlider", "OEVoiceChangerBitCrush");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:echoDelaySlider", "OEVoiceChangerEchoDelay");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:echoFeedbackSlider", "OEVoiceChangerEchoFeedback");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:glitchRateSlider", "OEVoiceChangerGlitchRate");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:glitchRepeatsSlider", "OEVoiceChangerGlitchRepeats");
        SEARCH_TITLE_ALIASES.put("OEVoiceChanger:testMic", "OEVoiceChangerTestAudio");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3SwitchExpressiveColors", "OEAppearanceSwitchExpressiveColors");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3SliderThickness", "OEAppearanceSliderThickness");
        SEARCH_TITLE_ALIASES.put("OEAppearance:customThemes", "OEAppearanceCustomThemes");
        SEARCH_TITLE_ALIASES.put("OEPlayer:bgStyle", "OEAppearancePlayerBackgroundStyle");
        SEARCH_TITLE_ALIASES.put("OEPlayer:colorStyle", "OEAppearancePlayerColorStyle");
        SEARCH_TITLE_ALIASES.put("OEPlayer:coverShape", "OEAppearancePlayerCoverShape");
        SEARCH_TITLE_ALIASES.put("OEPlayer:miniCoverShape", "OEAppearancePlayerMiniCoverShape");
        SEARCH_TITLE_ALIASES.put("OEPlayer:swipeTrack", "OEAppearancePlayerSwipeTrack");
        SEARCH_TITLE_ALIASES.put("OEPlayer:cropCover", "OEAppearancePlayerCropCover");
        SEARCH_TITLE_ALIASES.put("OEPlayer:keepScreenOn", "OEAppearancePlayerKeepScreenOn");
        SEARCH_TITLE_ALIASES.put("OEPlayer:actionButtons", "OEPlayerActionButtons");
        SEARCH_TITLE_ALIASES.put("OEPlayer:seekbarWavy", "OEAppearancePlayerSeekbarWavy");
        SEARCH_TITLE_ALIASES.put("OEPlayer:miniPlayerWavy", "OEAppearancePlayerSeekbarWavy");
        SEARCH_TITLE_ALIASES.put("OEPlayer:seekbarThickness", "OEPlayerSeekbarThickness");
        SEARCH_TITLE_ALIASES.put("OEPlayer:seekbarIndicator", "OEPlayerSeekbarIndicator");
        SEARCH_TITLE_ALIASES.put("OEPlayer:lyricsAudioRecognition", "OEAppearancePlayerLyricsAudioRecognition");
        SEARCH_TITLE_ALIASES.put("OEPlayer:lyricsExperimental", "OEAppearancePlayerLyricsExperimental");
        SEARCH_TITLE_ALIASES.put("OEPlayer:lyricsSources", "OEAppearancePlayerLyricsSources");
        SEARCH_TITLE_ALIASES.put("OEPlayer:lyricsPriority", "OEAppearancePlayerLyricsPriority");
        SEARCH_TITLE_ALIASES.put("OEPlayer:lyricsTranslate", "OEAppearancePlayerLyricsTranslate");
        SEARCH_TITLE_ALIASES.put("OEPlayer:lyricsAlignment", "OEAppearancePlayerLyricsAlignment");
        SEARCH_TITLE_ALIASES.put("OEPlayer:lyricsAutoscroll", "OEAppearancePlayerLyricsAutoScroll");
        SEARCH_TITLE_ALIASES.put("OEPlayer:lyricsTextSize", "OEAppearancePlayerLyricsTextSize");
        SEARCH_TITLE_ALIASES.put("OEPlayer:pauseOnMute", "OEAppearancePlayerPauseOnMute");
        SEARCH_TITLE_ALIASES.put("OEPlayer:resumeOnBluetooth", "OEAppearancePlayerResumeOnBluetooth");
        SEARCH_TITLE_ALIASES.put("OEPlayer:crossfade", "OEAppearancePlayerCrossfade");
        SEARCH_TITLE_ALIASES.put("OEPlayer:crossfadeDuration", "OEAppearancePlayerCrossfadeDuration");
        SEARCH_TITLE_ALIASES.put("OEPlayer:playlists", "OEPlayerLocalPlaylists");
        SEARCH_TITLE_ALIASES.put("OEPlayer:sleepTimer", "OEAppearancePlayerSleepTimer");
        SEARCH_TITLE_ALIASES.put("OEPlayer:chatMediaSeekbar", "OEAppearancePlayerChatSeekbar");
        SEARCH_TITLE_ALIASES.put("OEPlayer:classicPlayerSeekbar", "OEAppearancePlayerClassicSeekbar");
        SEARCH_TITLE_ALIASES.put("OEPlayer:mediaSeekbarStyle", "OEAppearancePlayerMediaSeekbarStyle");
        SEARCH_TITLE_ALIASES.put("OEPlayer:mediaSeekbarIndicator", "OEAppearancePlayerMediaSeekbarIndicator");
        SEARCH_TITLE_ALIASES.put("OEPlayer:songrecFetchCover", "OEAppearanceSongrecFetchCover");
        SEARCH_TITLE_ALIASES.put("OEPlayer:songrecBackgroundRecognition", "OEAppearanceSongrecBackgroundRecognition");
        SEARCH_TITLE_ALIASES.put("OEAppearance:md3SwitchSize", "OEAppearanceSwitchSize");
        SEARCH_TITLE_ALIASES.put("OEGeneral:torSettings", "TorSettingsTitle");
        SEARCH_TITLE_ALIASES.put("OEGeneral:lastfm", "OEGeneralLastFm");
        SEARCH_TITLE_ALIASES.put("OEGeneral:shizukuBoost", "OEGeneralShizukuNotificationBoost");
        SEARCH_TITLE_ALIASES.put("OEGeneral:updates", "OpenExteraUpdates");
        SEARCH_TITLE_ALIASES.put("OEOther:updates", "OpenExteraUpdates");
        SEARCH_TITLE_ALIASES.put("OEOther:exportEtgSettings", "OEGeneralExportEtgSettings");
        SEARCH_TITLE_ALIASES.put("OEOther:importEtgSettings", "OEGeneralImportEtgSettings");
        SEARCH_TITLE_ALIASES.put("OEOther:glyph", "OEGlyphTitle");
        SEARCH_TITLE_ALIASES.put("OEOther:resetSettings", "OEGeneralResetSettings");
        SEARCH_TITLE_ALIASES.put("OEOther:deleteAccount", "OEGeneralDeleteAccount");
        SEARCH_TITLE_ALIASES.put("OEChats:pluginCommandSuggestions", "OEPluginCommandSuggestions");
        SEARCH_TITLE_ALIASES.put("OEChats:pluginCommandPrefixes", "OEPluginCommandPrefixes");
        SEARCH_TITLE_ALIASES.put("OEChats:customCommands", "CustomCommandsTitle");
        SEARCH_TITLE_ALIASES.put("OEChats:customEmojiStatus", "OECustomEmojiStatus");
        SEARCH_TITLE_ALIASES.put("OEChats:freeProfileAppearance", "OEFreeProfileAppearance");
        SEARCH_TITLE_ALIASES.put("OEChats:botProfileSync", "OEBotProfileSync");
        SEARCH_TITLE_ALIASES.put("OEChats:coloredText", "OEColoredText");
        SEARCH_TITLE_ALIASES.put("OEChats:groqApiKey", "LlmProviderGroqKey");
        SEARCH_TITLE_ALIASES.put("OETools:voiceChanger", "OEVoiceChanger");
        SEARCH_TITLE_ALIASES.put("OETools:ayuMoments", "OEGeneralAyuMoments");
        SEARCH_TITLE_ALIASES.put("OETools:tor", "TorSettingsTitle");
        SEARCH_TITLE_ALIASES.put("OETools:deviceSpoof", "DeviceSpoofing");
        SEARCH_TITLE_ALIASES.put("OETools:shizuku", "ShizukuSettings");
        SEARCH_TITLE_ALIASES.put("OECloud:cloudUpload", "OECloudUpload");
        SEARCH_TITLE_ALIASES.put("OECloud:cloudRestore", "OECloudRestore");
        SEARCH_TITLE_ALIASES.put("OECloud:cloudClear", "OECloudClear");
        SEARCH_TITLE_ALIASES.put("OECloud:cloudAutoSync", "OECloudAutoSync");
        SEARCH_TITLE_ALIASES.put("OECloud:cloudApiKeys", "CloudConfigIncludeApiKeys");
        SEARCH_TITLE_ALIASES.put("PluginsStoreSettings:hideOldVersions", "PluginsStoreSettingsHideOld");
        MOVED_ROWS.put("chats:translateInSheet", "general");
        MOVED_ROWS.put("other:unlimitedPinnedDialogs", "general");
        MOVED_ROWS.put("other:glyph", "general");
        moveRows("chats", "menus", "bottomButton", "adminShortcuts", "chatMenu", "messageMenu",
                "groupedMessageMenu", "textStyle", "TextStyle", "mediaViewerMenu", "actionBarButtons",
                "defaultDeleteMenu", "DefaultDeleteMenu");
        moveRows("chats", "media", "cameraType", "extendedSettings", "videoMessagesCamera",
                "rememberLastUsedCamera", "zoomSlider", "staticZoom", "alwaysSendInHD", "hdrPhotos",
                "disableInstantCamera", "DisableInstantCamera", "doubleTapSeekDuration", "preferOriginalQuality",
                "videoPlayerDecoder", "VideoPlayerDecoder", "swipeToPip", "unmuteWithVolumeButtons",
                "showSmallGIF", "ShowSmallGIF", "dontAutoPlayNextVoice", "DontAutoPlayNextVoice",
                "disableProximityEvents", "DisableProximityEvents", "pauseOnMinimize", "transcribeProvider",
                "TranscribeProviderShort", "cloudflareCredentials", "CloudflareCredentials", "llmProviderGeminiKey",
                "LlmProviderGeminiKey", "transcribeProviderOpenAI", "TranscribeProviderOpenAI", "voskModels",
                "VoskModelsShort");
        moveRows("chats", "hiding", "disableTrending", "DisableTrending", "hideGroupSticker", "hideReactions",
                "disableGreeting", "hideSendAsPeer", "hideShareButton", "hideGiftButton", "hideSearchButton",
                "hideCallButton", "hideMoneyButton", "hideCameraTile", "premiumElements", "PremiumElements");
        moveRows("chats", "media", "voiceChanger", "groqApiKey", "LlmProviderGroqKey", "systemSttService", "SystemSttService");
        moveRows("chats", "chat_feed", "wideChannelPosts", "wideFeedPosts", "feedInChatMenu", "feedSettings",
                "pluginCommandSuggestions", "pluginCommandPrefixes", "customCommands", "autoRunWidgets",
                "textAnimation", "coloredText", "incomingMessageAnimation", "outgoingMessageAnimation",
                "customEmojiStatus", "freeProfileAppearance", "botProfileSync", "chatSettings");
        moveRows("other", "media", "noiseSuppressAndVoiceEnhance", "NoiseSuppressAndVoiceEnhance",
                "enhancedVideoBitrate", "EnhancedVideoBitrate");
        moveRows("appearance", "hiding", "hideActionBarStatus", "hideStories", "HideStoriesFromHeader",
                "DisableStories", "hideFloatingButton", "hideSearchBar", "hideAllChats", "hideAi", "hideAiEditor",
                "hideAiSummary", "hideAiIv", "hideSettingsSections", "hideAccountsSection", "hidePremiumSection",
                "HidePremiumSection", "hideHelpSection", "HideHelpSection");
        TRANSLATOR_ROWS.put("translateButton", "showTranslate");
        TRANSLATOR_ROWS.put("translateChatButton", "TelegramUIAutoTranslate");
        TRANSLATOR_ROWS.put("translationProvider", "translationProvider");
        TRANSLATOR_ROWS.put("translateToLang", "TranslateTo");
        TRANSLATOR_ROWS.put("doNotTranslate", "DoNotTranslate");
        NAGRAM_ROWS.put("HidePremiumSection", "appearance");
        NAGRAM_ROWS.put("HideHelpSection", "appearance");
        NAGRAM_ROWS.put("HideStoriesFromHeader", "appearance");
        NAGRAM_ROWS.put("DisableStories", "appearance");
        NAGRAM_ROWS.put("MainTabsHideTitles", "navigation");
        NAGRAM_ROWS.put("MainTabsHideContacts", "navigation");
        NAGRAM_ROWS.put("MainTabsHideCallsSettings", "navigation");
        NAGRAM_ROWS.put("MainTabsHideProfile", "navigation");
        NAGRAM_ROWS.put("AlwaysShowDownloadIcon", "navigation");
        NAGRAM_ROWS.put("DisableSystemAccount", "privacy");
        NAGRAM_ROWS.put("PerformanceClass", "powersaving");
        NAGRAM_ROWS.put("VideoPlayerDecoder", "chats");
        NAGRAM_ROWS.put("playerSettings", "appearance");
        NAGRAM_ROWS.put("md3Player", "appearance");
        NAGRAM_ROWS.put("mediaGroupCarousel", "appearance");
        NAGRAM_ROWS.put("md3AvatarShapes", "appearance");
        NAGRAM_ROWS.put("appIcon", "appearance");
        NAGRAM_ROWS.put("shizuku", "shizuku_settings");
        NAGRAM_ROWS.put("chip_folders", "chip_folders_settings");
        NAGRAM_ROWS.put("text_animation", "text_animation_settings");
        NAGRAM_ROWS.put("updates", "ota_updates");
        NAGRAM_ROWS.put("ota_updates", "ota_updates");
        NAGRAM_ROWS.put("feedInChatMenu", "chats");
        NAGRAM_ROWS.put("feedSettings", "chats");
        NAGRAM_ROWS.put("feed", "chats");
        NAGRAM_ROWS.put("wideFeedPosts", "chats");
        NAGRAM_ROWS.put("OEGlyphEnabled", "glyph");
        NAGRAM_ROWS.put("OEGlyphNewMessage", "glyph");
        NAGRAM_ROWS.put("OEGlyphMessageAnim", "glyph");
        NAGRAM_ROWS.put("OEGlyphCalls", "glyph");
        NAGRAM_ROWS.put("OEGlyphCallAnim", "glyph");
        NAGRAM_ROWS.put("OEGlyphRecording", "glyph");
        NAGRAM_ROWS.put("OEGlyphVideoRecording", "glyph");
        NAGRAM_ROWS.put("OEGlyphRedIndicator", "glyph");
        NAGRAM_ROWS.put("OEGlyphRecordAnim", "glyph");
        NAGRAM_ROWS.put("OEGlyphScreenOff", "glyph");
        NAGRAM_ROWS.put("OEGlyphMatrixShowIcon", "glyph");
        NAGRAM_ROWS.put("glyphPreview", "glyph");
        NAGRAM_ROWS.put("glyphDevicePreview", "glyph");
        NAGRAM_ROWS.put("NothingPhoneEasterEgg", "glyph");
        NAGRAM_ROWS.put("Md3AvatarShapeUsers", "avatar_shapes");
        NAGRAM_ROWS.put("Md3AvatarShapeBots", "avatar_shapes");
        NAGRAM_ROWS.put("Md3AvatarShapeGroups", "avatar_shapes");
        NAGRAM_ROWS.put("Md3AvatarShapeChannels", "avatar_shapes");
        NAGRAM_ROWS.put("Md3AvatarShapeSelf", "avatar_shapes");
        NAGRAM_ROWS.put("Md3AvatarShapesReset", "avatar_shapes");
        NAGRAM_ROWS.put("avatar_shapes", "avatar_shapes");
        NAGRAM_ROWS.put("md3_avatar_shapes", "avatar_shapes");
        NAGRAM_ROWS.put("monetPalette", "player_settings");
        NAGRAM_ROWS.put("OEChatsMd3ChatInput", "chats");
        NAGRAM_ROWS.put("OEChatsIncomingMessageAnimation", "chats");
        NAGRAM_ROWS.put("OEShizukuInstall", "other");
        NAGRAM_ROWS.put("OEBioCustomEmojiStatus", "other");
        NAGRAM_ROWS.put("torSettings", "tor_settings");
        NAGRAM_ROWS.put("tor", "tor_settings");
        NAGRAM_ROWS.put("heroCard", "tor_settings");
        NAGRAM_ROWS.put("torHeroButton", "tor_settings");
        NAGRAM_ROWS.put("exitCountry", "tor_settings");
        NAGRAM_ROWS.put("bridgeType", "tor_settings");
        NAGRAM_ROWS.put("autoGetBridges", "tor_settings");
        NAGRAM_ROWS.put("customBridges", "tor_settings");
        NAGRAM_ROWS.put("diagnostics", "tor_settings");
        NAGRAM_ROWS.put("newIdentity", "tor_settings");
        NAGRAM_ROWS.put("device_spoof", "device_spoof");
        NAGRAM_ROWS.put("device_spoofing", "device_spoof");
        NAGRAM_ROWS.put("devicespoof", "device_spoof");
        NAGRAM_ROWS.put("spoof", "device_spoof");
        NAGRAM_ROWS.put("enable_spoof", "device_spoof");
        NAGRAM_ROWS.put("current_status", "device_spoof");
        NAGRAM_ROWS.put("nothing_header", "device_spoof");
        NAGRAM_ROWS.put("pixel_header", "device_spoof");
        NAGRAM_ROWS.put("custom_header", "device_spoof");
        NAGRAM_ROWS.put("add_custom", "device_spoof");
    }

    private static void moveRows(String from, String to, String... rows) {
        for (String row : rows) {
            MOVED_ROWS.put(from + ":" + row, to);
        }
    }

    private static final Set<String> EXTERALESS_SCREENS = new HashSet<>(Arrays.asList(
            "settings", "s", "general", "g", "appearance", "a", "chats", "chat", "c",
            "experimental", "e", "plugins", "pillstack", "other",
            "ayumoments", "ayu", "navigation", "privacy", "powersaving",
            "ota_updates", "updates", "update",
            "plugin_store_settings", "plugin_store", "plugins_store",
            "shizuku_settings", "shizuku",
            "tor_settings", "tor", "tor_proxy",
            "player_settings", "player",
            "chip_folders_settings", "chip_folders", "chips",
            "text_animation_settings", "text_animation",
            "ai_settings", "ai", "exteraless_ai",
            "exteraless_cloud", "cloud",
            "exteraless_glyph", "glyph",
            "md3_avatar_shapes", "avatar_shapes",
            "ghost_mode", "ghost",
            "device_spoof", "devicespoof", "spoof",
            "voice_changer", "voicechanger",
            "tools", "exteraless_tools", "moltengram_tools", "exterams_tools",
            "liquid_glass", "liquidglass", "glass",
            "openclip", "open_clip", "clip",
            "vosk", "vosk_settings",
            "fab", "fab_appearance", "md3_fab",
            "translator", "translate", "t", "emoji", "about", "passcode", "send_logs",
            "iconpacks", "pillstackweather",
            "inline_results", "inline_math", "swipe_actions", "swipe",
            "hiding", "exteraless_hiding", "menus", "exteraless_menus",
            "media", "exteraless_media", "chat_feed", "exteraless_chat_feed",
            "app_icons", "custom_commands", "regex_filters"));

    public static boolean isDeepLink(String path) {
        if (path == null) {
            return false;
        }
        if (path.startsWith(HOST_NAGRAM + "/") || path.equals(HOST_NAGRAM)
                || path.startsWith(HOST_MGSETTINGS + "/") || path.equals(HOST_MGSETTINGS)) {
            return true;
        }
        if (path.startsWith(HOST_MOLTENGRAM + "/")) {
            String sub = path.substring(HOST_MOLTENGRAM.length() + 1);
            int qIdx = sub.indexOf('?');
            if (qIdx >= 0) sub = sub.substring(0, qIdx);
            return !sub.isEmpty() && (EXTERALESS_SCREENS.contains(sub)
                    || EXTERALESS_SCREENS.contains(sub.toLowerCase())
                    || sub.equals(PasscodeHelper.getSettingsKey()));
        }
        if (path.startsWith(HOST_EXTERAMS + "/")) {
            String sub = path.substring(HOST_EXTERAMS.length() + 1);
            int qIdx = sub.indexOf('?');
            if (qIdx >= 0) sub = sub.substring(0, qIdx);
            return EXTERALESS_SCREENS.contains(sub);
        }
        if (path.startsWith(HOST_EXTERALESS + "/")) {
            String sub = path.substring(HOST_EXTERALESS.length() + 1);
            int qIdx = sub.indexOf('?');
            if (qIdx >= 0) sub = sub.substring(0, qIdx);
            return EXTERALESS_SCREENS.contains(sub);
        }
        if (path.startsWith(HOST_EXTERASETTINGS + "/")) {
            String sub = path.substring(HOST_EXTERASETTINGS.length() + 1);
            int qIdx = sub.indexOf('?');
            if (qIdx >= 0) sub = sub.substring(0, qIdx);
            return EXTERALESS_SCREENS.contains(sub) || EXTERALESS_SCREENS.contains(sub.toLowerCase());
        }
        return false;
    }

    public static String linkPathFor(String key) {
        if (key == null) {
            return null;
        }
        switch (key) {
            case "moltengram":
            case "exteraless":
            case "exterams":
                return HOST_MOLTENGRAM + "/settings";
            case "moltengram_general":
            case "exteraless_general":
            case "exterams_general":
                return HOST_MOLTENGRAM + "/general";
            case "moltengram_appearance":
            case "exteraless_appearance":
            case "exterams_appearance":
                return HOST_MOLTENGRAM + "/appearance";
            case "moltengram_chats":
            case "exteraless_chats":
            case "exterams_chats":
                return HOST_MOLTENGRAM + "/chats";
            case "moltengram_other":
            case "exteraless_other":
            case "exterams_other":
                return HOST_MOLTENGRAM + "/other";
            case "moltengram_ayumoments":
            case "exteraless_ayumoments":
            case "exterams_ayumoments":
                return HOST_MOLTENGRAM + "/ayumoments";
            case "pillstack":
                return HOST_MOLTENGRAM + "/pillstack";
            case "moltengram_navigation":
            case "exteraless_navigation":
            case "exterams_navigation":
                return HOST_MOLTENGRAM + "/navigation";
            case "ota_updates":
            case "updates":
            case "update":
                return HOST_MOLTENGRAM + "/updates";
            case "glyph":
            case "exteraless_glyph":
                return HOST_MOLTENGRAM + "/glyph";
            case "avatar_shapes":
            case "md3_avatar_shapes":
                return HOST_MOLTENGRAM + "/avatar_shapes";
            case "device_spoof":
            case "devicespoof":
            case "spoof":
                return HOST_MOLTENGRAM + "/device_spoof";
            case "tools":
            case "exteraless_tools":
            case "moltengram_tools":
            case "exterams_tools":
                return HOST_MOLTENGRAM + "/tools";
            case "cloud":
            case "exteraless_cloud":
                return HOST_MOLTENGRAM + "/cloud";
            case "liquid_glass":
            case "liquidglass":
            case "glass":
                return HOST_MOLTENGRAM + "/liquid_glass";
            case "voice_changer":
            case "voicechanger":
                return HOST_MOLTENGRAM + "/voice_changer";
            default:
                return HOST_MOLTENGRAM + "/" + key;
        }
    }

    public static void processDeepLink(Activity activity, Uri uri, Callback callback, Runnable unknown) {
        if (uri == null) {
            unknown.run();
            return;
        }
        var segments = new ArrayList<>(uri.getPathSegments());
        if (segments.isEmpty()) {
            unknown.run();
            return;
        }
        if ("settings".equalsIgnoreCase(segments.get(0)) && segments.size() > 1) {
            segments.remove(0);
        }
        String prefix0 = segments.get(0).toLowerCase();
        boolean hasHostPrefix = HOST_MOLTENGRAM.equals(prefix0) || HOST_MGSETTINGS.equals(prefix0)
                || HOST_EXTERAMS.equals(prefix0) || HOST_EXTERALESS.equals(prefix0)
                || HOST_EXTERASETTINGS.equals(prefix0)
                || HOST_NAGRAM.equals(prefix0) || "neko".equals(prefix0) || "ms".equals(prefix0);

        String targetScreen = uri.getQueryParameter("target");
        if (TextUtils.isEmpty(targetScreen)) {
            targetScreen = uri.getQueryParameter("screen");
        }

        String rawScreen = null;
        if (!TextUtils.isEmpty(targetScreen)) {
            rawScreen = targetScreen;
        } else if (hasHostPrefix) {
            if (segments.size() >= 2) {
                rawScreen = segments.get(1);
            }
        } else {
            rawScreen = segments.get(0);
        }

        var row = uri.getQueryParameter("r");
        if (TextUtils.isEmpty(row)) {
            row = uri.getQueryParameter("row");
        }
        if (rawScreen == null && TextUtils.isEmpty(row)) {
            unknown.run();
            return;
        }
        if ("playerSettings".equals(row)) {
            row = "md3Player";
        }
        if ("newIdentity".equals(row) || "torHeroButton".equals(row)) {
            row = "heroCard";
        }
        BaseFragment fragment;
        BaseNekoSettingsActivity neko_fragment = null;
        BaseNekoXSettingsActivity nekox_fragment = null;
        OpenExteraAppNavigationActivity navigation_fragment = null;
        final String screen = nagramScreen(rawScreen, row);
        if (screen != null) {
            switch (screen) {
                case "settings":
                    fragment = neko_fragment = new OpenExteraSettingsActivity();
                    break;
                case "general":
                    if (TRANSLATOR_ROWS.containsKey(row)) {
                        fragment = nekox_fragment = new NekoTranslatorSettingsActivity();
                        row = TRANSLATOR_ROWS.get(row);
                    } else {
                        fragment = neko_fragment = new OpenExteraGeneralActivity();
                    }
                    break;
                case "appearance":
                    fragment = neko_fragment = new OpenExteraAppearanceActivity();
                    break;
                case "chats":
                    fragment = neko_fragment = new OpenExteraChatsActivity();
                    break;
                case "hiding":
                    fragment = neko_fragment = new OpenExteraHideElementsActivity();
                    break;
                case "menus":
                    fragment = neko_fragment = new OpenExteraMenusButtonsActivity();
                    break;
                case "media":
                    fragment = neko_fragment = new OpenExteraMediaCameraActivity();
                    break;
                case "chat_feed":
                    fragment = neko_fragment = new OpenExteraChatFeedSettingsActivity();
                    break;
                case "other":
                    fragment = neko_fragment = new OpenExteraOtherActivity();
                    break;
                case "tools":
                case "exteraless_tools":
                case "moltengram_tools":
                case "exterams_tools":
                    fragment = neko_fragment = new OpenExteraToolsActivity();
                    break;
                case "ayumoments":
                    fragment = neko_fragment = new OpenExteraAyuMomentsActivity();
                    break;
                case "pillstack":
                    fragment = neko_fragment = new PillStackSettingsActivity();
                    break;
                case "plugins":
                    fragment = new PluginsActivity();
                    break;
                case "navigation":
                    fragment = navigation_fragment = new OpenExteraAppNavigationActivity();
                    break;
                case "privacy":
                    fragment = new PrivacySettingsActivity();
                    break;
                case "powersaving":
                    fragment = new LiteModeSettingsActivity();
                    break;
                case "ota_updates":
                case "updates":
                case "update":
                    fragment = neko_fragment = new OpenExteraUpdatesActivity();
                    break;
                case "plugin_store_settings":
                case "plugin_store":
                    fragment = neko_fragment = new PluginStoreSettingsActivity();
                    break;
                case "shizuku_settings":
                case "shizuku":
                    fragment = neko_fragment = new ShizukuSettingsActivity();
                    break;
                case "tor_settings":
                case "tor":
                    fragment = neko_fragment = new TorSettingsActivity();
                    break;
                case "player_settings":
                case "player":
                    fragment = neko_fragment = new PlayerSettingsActivity();
                    break;
                case "chip_folders_settings":
                    fragment = neko_fragment = new ChipFoldersSettingsActivity();
                    break;
                case "text_animation_settings":
                    fragment = neko_fragment = new TextAnimationSettingsActivity();
                    break;
                case "ai_settings":
                case "ai":
                    fragment = neko_fragment = new AiSettingsActivity();
                    break;
                case "fonts":
                case "custom_fonts":
                    fragment = neko_fragment = new app.exteraless.settings.FontSettingsActivity();
                    break;
                case "cloud":
                    fragment = neko_fragment = new OpenExteraCloudActivity();
                    break;
                case "glyph":
                    fragment = neko_fragment = new OpenExteraGlyphActivity();
                    break;
                case "md3_avatar_shapes":
                case "avatar_shapes":
                    fragment = neko_fragment = new app.exteraless.appearance.Md3AvatarShapesActivity();
                    break;
                case "ghost_mode":
                    fragment = neko_fragment = new GhostModeActivity();
                    break;
                case "device_spoof":
                case "devicespoof":
                case "device_spoofing":
                case "devicespoofing":
                case "spoof":
                    fragment = neko_fragment = new app.exteraless.spoof.DeviceSpoofActivity();
                    break;
                case "voice_changer":
                case "voicechanger":
                    fragment = neko_fragment = new app.exteraless.settings.OpenExteraVoiceChangerActivity();
                    break;
                case "liquid_glass":
                case "liquidglass":
                case "glass":
                    fragment = new app.exteraless.settings.LiquidGlassSettingsActivity();
                    break;
                case "vosk":
                case "vosk_settings":
                    fragment = neko_fragment = new app.exteraless.speech.VoskSettingsActivity();
                    break;
                case "fab":
                case "fab_appearance":
                case "md3_fab":
                    fragment = neko_fragment = new app.exteraless.appearance.Md3FabAppearanceActivity();
                    break;
                case "pillstackweather":
                case "weather":
                    fragment = neko_fragment = new WeatherSettingsActivity();
                    break;
                case "iconpacks":
                case "icon_packs":
                case "icons":
                    fragment = neko_fragment = new IconPacksActivity();
                    break;
                case "inline_results":
                case "inline_math":
                    fragment = new app.exteraless.settings.InlineResultsActivity();
                    break;
                case "swipe_actions":
                case "swipe":
                    fragment = new app.exteraless.settings.SwipeActionsPreferencesActivity();
                    break;
                case "app_icons":
                case "app_icon":
                    fragment = new app.exteraless.appicons.AppIconsActivity();
                    break;
                case "custom_commands":
                    fragment = new app.exteraless.plugins.ui.CustomCommandsActivity();
                    break;
                case "regex_filters":
                    fragment = new tw.nekomimi.nekogram.filters.RegexFiltersSettingActivity();
                    break;
                default:
                    unknown.run();
                    return;
            }
        } else if (PasscodeHelper.getSettingsKey().equals(segments.get(1))) {
            fragment = neko_fragment = new NekoPasscodeSettingsActivity();
        } else {
            switch (segments.get(1)) {
                case "about":
                    fragment = new NekoAboutActivity();
                    break;
                case "emoji":
                    fragment = neko_fragment = new NekoEmojiSettingsActivity();
                    break;
                case "translator":
                case "translate":
                case "t":
                    fragment = nekox_fragment = new NekoTranslatorSettingsActivity();
                    break;
                case "exteraless":
                    fragment = neko_fragment = new OpenExteraSettingsActivity();
                    break;
                case "exteraless_general":
                    if (TRANSLATOR_ROWS.containsKey(row)) {
                        fragment = nekox_fragment = new NekoTranslatorSettingsActivity();
                        row = TRANSLATOR_ROWS.get(row);
                    } else {
                        fragment = neko_fragment = new OpenExteraGeneralActivity();
                    }
                    break;
                case "exteraless_appearance":
                    fragment = neko_fragment = new OpenExteraAppearanceActivity();
                    break;
                case "exteraless_chats":
                    fragment = neko_fragment = new OpenExteraChatsActivity();
                    break;
                case "exteraless_hiding":
                    fragment = neko_fragment = new OpenExteraHideElementsActivity();
                    break;
                case "exteraless_menus":
                    fragment = neko_fragment = new OpenExteraMenusButtonsActivity();
                    break;
                case "exteraless_media":
                    fragment = neko_fragment = new OpenExteraMediaCameraActivity();
                    break;
                case "exteraless_chat_feed":
                    fragment = neko_fragment = new OpenExteraChatFeedSettingsActivity();
                    break;
                case "exteraless_other":
                    fragment = neko_fragment = new OpenExteraOtherActivity();
                    break;
                case "tools":
                case "exteraless_tools":
                case "moltengram_tools":
                case "exterams_tools":
                    fragment = neko_fragment = new OpenExteraToolsActivity();
                    break;
                case "exteraless_ayumoments":
                    fragment = neko_fragment = new OpenExteraAyuMomentsActivity();
                    break;
                case "pillstack":
                    fragment = neko_fragment = new PillStackSettingsActivity();
                    break;
                case "pillstackweather":
                    fragment = neko_fragment = new WeatherSettingsActivity();
                    break;
                case "iconpacks":
                    fragment = neko_fragment = new IconPacksActivity();
                    break;
                case "exteraless_ai":
                    fragment = neko_fragment = new AiSettingsActivity();
                    break;
                case "ota_updates":
                case "updates":
                    fragment = neko_fragment = new OpenExteraUpdatesActivity();
                    break;
                case "plugin_store_settings":
                case "plugin_store":
                case "plugins_store":
                    fragment = neko_fragment = new PluginStoreSettingsActivity();
                    break;
                case "shizuku_settings":
                case "shizuku":
                    fragment = neko_fragment = new ShizukuSettingsActivity();
                    break;
                case "tor_settings":
                case "tor":
                    fragment = neko_fragment = new TorSettingsActivity();
                    break;
                case "player_settings":
                case "player":
                    fragment = neko_fragment = new PlayerSettingsActivity();
                    break;
                case "chip_folders_settings":
                case "chip_folders":
                case "chips":
                    fragment = neko_fragment = new ChipFoldersSettingsActivity();
                    break;
                case "text_animation_settings":
                case "text_animation":
                    fragment = neko_fragment = new TextAnimationSettingsActivity();
                    break;
                case "ai_settings":
                case "ai":
                    fragment = neko_fragment = new AiSettingsActivity();
                    break;
                case "exteraless_cloud":
                case "cloud":
                    fragment = neko_fragment = new OpenExteraCloudActivity();
                    break;
                case "exteraless_glyph":
                case "glyph":
                    fragment = neko_fragment = new OpenExteraGlyphActivity();
                    break;
                case "md3_avatar_shapes":
                case "avatar_shapes":
                    fragment = neko_fragment = new app.exteraless.appearance.Md3AvatarShapesActivity();
                    break;
                case "ghost_mode":
                case "ghost":
                    fragment = neko_fragment = new GhostModeActivity();
                    break;
                case "device_spoof":
                case "devicespoof":
                case "device_spoofing":
                case "devicespoofing":
                case "spoof":
                    fragment = neko_fragment = new app.exteraless.spoof.DeviceSpoofActivity();
                    break;
                case "voice_changer":
                case "voicechanger":
                    fragment = neko_fragment = new app.exteraless.settings.OpenExteraVoiceChangerActivity();
                    break;
                case "send_logs":
                    sendLogs(activity, false);
                    return;
                default:
                    unknown.run();
                    return;
            }
        }
        callback.presentFragment(fragment);
        var value = uri.getQueryParameter("v");
        if (TextUtils.isEmpty(value)) {
            value = uri.getQueryParameter("value");
        }
        if (!TextUtils.isEmpty(row)) {
            var rowFinal = row;
            if (neko_fragment != null) {
                BaseNekoSettingsActivity finalNeko_fragment = neko_fragment;
                AndroidUtilities.runOnUIThread(() -> finalNeko_fragment.scrollToRow(rowFinal, unknown));
            } else if (navigation_fragment != null) {
                OpenExteraAppNavigationActivity finalNavigation_fragment = navigation_fragment;
                AndroidUtilities.runOnUIThread(() -> finalNavigation_fragment.scrollToRow(rowFinal, unknown));
            } else if (nekox_fragment != null) {
                BaseNekoXSettingsActivity finalNekoX_fragment = nekox_fragment;
                if (!TextUtils.isEmpty(value)) {
                    String finalValue = value;
                    AndroidUtilities.runOnUIThread(() -> finalNekoX_fragment.importToRow(rowFinal, finalValue, unknown));
                } else {
                    AndroidUtilities.runOnUIThread(() -> finalNekoX_fragment.scrollToRow(rowFinal, unknown));
                }
            }
        }
    }

    private static String nagramScreen(String segment, String row) {
        if (segment == null) {
            String moved = row == null ? null : NAGRAM_ROWS.get(row);
            return moved != null ? moved : "settings";
        }
        String fallback;
        switch (segment) {
            case "settings":
            case "s":
                fallback = "settings";
                break;
            case "general":
            case "g":
            case "exteraless_general":
            case "moltengram_general":
            case "exterams_general":
                fallback = "general";
                break;
            case "chat":
            case "chats":
            case "c":
            case "exteraless_chats":
            case "moltengram_chats":
            case "exterams_chats":
                fallback = "chats";
                break;
            case "experimental":
            case "e":
            case "other":
            case "exteraless_other":
            case "moltengram_other":
            case "exterams_other":
                fallback = "other";
                break;
            case "appearance":
            case "a":
            case "exteraless_appearance":
            case "moltengram_appearance":
            case "exterams_appearance":
                fallback = "appearance";
                break;
            case "hiding":
            case "exteraless_hiding":
            case "moltengram_hiding":
                fallback = "hiding";
                break;
            case "menus":
            case "exteraless_menus":
            case "moltengram_menus":
                fallback = "menus";
                break;
            case "media":
            case "exteraless_media":
            case "moltengram_media":
                fallback = "media";
                break;
            case "chat_feed":
            case "exteraless_chat_feed":
            case "moltengram_chat_feed":
                fallback = "chat_feed";
                break;
            case "ayumoments":
            case "ayu":
            case "exteraless_ayumoments":
            case "moltengram_ayumoments":
            case "exterams_ayumoments":
                fallback = "ayumoments";
                break;
            case "pillstack":
                fallback = "pillstack";
                break;
            case "plugins":
                fallback = "plugins";
                break;
            case "navigation":
            case "exteraless_navigation":
            case "moltengram_navigation":
            case "exterams_navigation":
                fallback = "navigation";
                break;
            case "privacy":
                fallback = "privacy";
                break;
            case "powersaving":
                fallback = "powersaving";
                break;
            case "ota_updates":
            case "updates":
            case "update":
                fallback = "ota_updates";
                break;
            case "plugin_store_settings":
            case "plugin_store":
            case "plugins_store":
                fallback = "plugin_store_settings";
                break;
            case "shizuku_settings":
            case "shizuku":
                fallback = "shizuku_settings";
                break;
            case "tor_settings":
            case "tor":
            case "tor_proxy":
                fallback = "tor_settings";
                break;
            case "player_settings":
            case "player":
                fallback = "player_settings";
                break;
            case "chip_folders_settings":
            case "chip_folders":
            case "chips":
                fallback = "chip_folders_settings";
                break;
            case "text_animation_settings":
            case "text_animation":
                fallback = "text_animation_settings";
                break;
            case "ai_settings":
            case "ai":
            case "exteraless_ai":
                fallback = "ai_settings";
                break;
            case "exteraless_cloud":
            case "cloud":
                fallback = "cloud";
                break;
            case "exteraless_glyph":
            case "glyph":
                fallback = "glyph";
                break;
            case "md3_avatar_shapes":
            case "avatar_shapes":
                fallback = "avatar_shapes";
                break;
            case "ghost_mode":
            case "ghost":
                fallback = "ghost_mode";
                break;
            case "device_spoof":
            case "devicespoof":
            case "device_spoofing":
            case "devicespoofing":
            case "spoof":
                fallback = "device_spoof";
                break;
            case "voice_changer":
            case "voicechanger":
                fallback = "voice_changer";
                break;
            case "tools":
            case "exteraless_tools":
            case "moltengram_tools":
            case "exterams_tools":
                fallback = "tools";
                break;
            case "liquid_glass":
            case "liquidglass":
            case "glass":
                fallback = "liquid_glass";
                break;
            case "openclip":
            case "open_clip":
            case "clip":
                fallback = "openclip";
                break;
            case "vosk":
            case "vosk_settings":
                fallback = "vosk";
                break;
            case "fab":
            case "fab_appearance":
            case "md3_fab":
                fallback = "fab";
                break;
            case "pillstackweather":
                fallback = "pillstackweather";
                break;
            case "iconpacks":
                fallback = "iconpacks";
                break;
            default:
                return null;
        }
        String moved = row == null ? null : NAGRAM_ROWS.get(row);
        return moved != null ? moved : fallback;
    }

    private static String rowTitle(BaseNekoSettingsActivity fragment, String key) {
        String title = getString(key);
        if (title != null && !title.isEmpty() && !title.equals(key)) {
            return title;
        }
        if (key.isEmpty()) {
            return null;
        }
        String capitalized = Character.toUpperCase(key.charAt(0)) + key.substring(1);
        String prefix = fragment.getSearchPrefix();
        if (prefix != null) {
            String fullKey = prefix + ":" + key;
            if ("OEAppearance:hideAllChats".equals(fullKey) || "OEHiding:hideAllChats".equals(fullKey)) {
                return LocaleController.formatString(R.string.OEAppearanceHideAllChats, getString(R.string.FilterAllChats));
            } else if ("OEChats:replaceEdited".equals(fullKey)) {
                return LocaleController.formatString(R.string.OEChatsReplaceEditedWithIcon, getString(R.string.EditedMessage));
            } else if ("OEChats:hideShareButton".equals(fullKey) || "OEHiding:hideShareButton".equals(fullKey)) {
                return LocaleController.formatString(R.string.OEChatsHideShareButton, getString(R.string.ShareFile));
            } else if ("OEHiding:hideMoneyButton".equals(fullKey)) {
                return LocaleController.formatString(R.string.OEChatsHideMoneyButton, getString(R.string.WalletAttachMoney));
            }
            String alias = SEARCH_TITLE_ALIASES.get(fullKey);
            if (alias != null) {
                title = resolved(alias);
                if (title != null) {
                    return title;
                }
            }
            title = resolved(prefix + capitalized);
            if (title != null) {
                return title;
            }
            if ("OEHiding".equals(prefix) || "OEMenus".equals(prefix)
                    || "OEMedia".equals(prefix) || "OEChatFeed".equals(prefix)) {
                for (String fallbackPrefix : new String[]{"OEChats", "OEAppearance"}) {
                    String fbAlias = SEARCH_TITLE_ALIASES.get(fallbackPrefix + ":" + key);
                    if (fbAlias != null) {
                        title = resolved(fbAlias);
                        if (title != null) {
                            return title;
                        }
                    }
                    title = resolved(fallbackPrefix + capitalized);
                    if (title != null) {
                        return title;
                    }
                }
            }
        }
        return resolved(capitalized);
    }

    private static String resolved(String name) {
        if (LocaleController.getStringResId(name) == 0) {
            return null;
        }
        String value = getString(name);
        return value == null || value.isEmpty() ? null : value;
    }

    public interface Callback {
        void presentFragment(BaseFragment fragment);
    }

    public static ArrayList<SettingsSearchResult> onCreateSearchArray(Callback callback) {
        ArrayList<SettingsSearchResult> items = new ArrayList<>();
        ArrayList<BaseNekoXSettingsActivity> fragments = new ArrayList<>();
        fragments.add(new NekoTranslatorSettingsActivity());

        ArrayList<BaseNekoSettingsActivity> exteralessFragments = new ArrayList<>();
        exteralessFragments.add(new OpenExteraSettingsActivity());
        exteralessFragments.add(new OpenExteraGeneralActivity());
        exteralessFragments.add(new OpenExteraAppearanceActivity());
        exteralessFragments.add(new OpenExteraHideElementsActivity());
        exteralessFragments.add(new OpenExteraChatsActivity());
        exteralessFragments.add(new OpenExteraMenusButtonsActivity());
        exteralessFragments.add(new OpenExteraMediaCameraActivity());
        exteralessFragments.add(new OpenExteraChatFeedSettingsActivity());
        exteralessFragments.add(new OpenExteraToolsActivity());
        exteralessFragments.add(new app.exteraless.settings.OpenExteraVoiceChangerActivity());
        exteralessFragments.add(new OpenExteraOtherActivity());
        exteralessFragments.add(new OpenExteraAyuMomentsActivity());
        exteralessFragments.add(new PillStackSettingsActivity());
        exteralessFragments.add(new AiSettingsActivity());
        exteralessFragments.add(new OpenExteraUpdatesActivity());
        exteralessFragments.add(new PluginStoreSettingsActivity());
        exteralessFragments.add(new ShizukuSettingsActivity());
        exteralessFragments.add(new TorSettingsActivity());
        exteralessFragments.add(new PlayerSettingsActivity());
        exteralessFragments.add(new ChipFoldersSettingsActivity());
        exteralessFragments.add(new TextAnimationSettingsActivity());
        exteralessFragments.add(new OpenExteraGlyphActivity());
        exteralessFragments.add(new OpenExteraCloudActivity());
        exteralessFragments.add(new app.exteraless.appearance.Md3AvatarShapesActivity());
        exteralessFragments.add(new app.exteraless.appearance.Md3FabAppearanceActivity());
        exteralessFragments.add(new app.exteraless.spoof.DeviceSpoofActivity());
        exteralessFragments.add(new app.exteraless.speech.VoskSettingsActivity());
        exteralessFragments.add(new WeatherSettingsActivity());
        exteralessFragments.add(new IconPacksActivity());
        exteralessFragments.add(new GhostModeActivity());

        String e_title = getString(R.string.OpenExtera);
        for (int fragIdx = 0; fragIdx < exteralessFragments.size(); fragIdx++) {
            BaseNekoSettingsActivity fragment = exteralessFragments.get(fragIdx);
            try {
                fragment.buildRowsForSearch();
            } catch (Exception e) {
                continue;
            }
            int uid = fragment.getSearchGuid();
            if (uid == 0) {
                uid = 900000 + fragIdx * 1000;
            }
            int drawable = fragment.getSearchIcon();
            if (drawable == R.drawable.deproko_baseline_lamp_filled_24 || drawable == R.drawable.deproko_baseline_lamp_24) {
                // deproko_baseline_lamp_* vectors have #ff000000 fillColor, which turns solid black under MULTIPLY tinting
                drawable = R.drawable.menu_lightbulb;
            }
            String f_title = fragment.getSearchTitle();
            for (Map.Entry<Integer, String> entry : fragment.getSearchRows().entrySet()) {
                String key = entry.getValue();
                if (key == null || key.endsWith("Header") || key.equals(String.valueOf(entry.getKey()))) {
                    continue;
                }
                String title = rowTitle(fragment, key);
                if (title == null || title.isEmpty()) {
                    continue;
                }
                Runnable open = () -> {
                    callback.presentFragment(fragment);
                    AndroidUtilities.runOnUIThread(() -> fragment.scrollToRow(key, null));
                };
                items.add(new SettingsSearchResult(
                        uid + entry.getKey(), title, e_title, f_title, drawable, open));
            }
        }

        String navTitle = getString(R.string.OEAppNavigation);
        int navUid = 993000;
        int navIcon = R.drawable.msg_actions;
        items.add(new SettingsSearchResult(
                navUid + 1, navTitle, e_title, getString(R.string.OpenExteraAppearance), navIcon,
                () -> callback.presentFragment(new OpenExteraAppNavigationActivity())
        ));
        int[] navResIds = {
                R.string.OETabletMode,
                R.string.AlwaysShowDownloadIcon,
                R.string.OEBackAnimation,
                R.string.OEPredictiveBackIntensity,
                R.string.OEBottomNavigationBarMode,
                R.string.MainTabsHideTitles,
                R.string.MainTabsHideContacts,
                R.string.MainTabsHideCallsSettings,
                R.string.MainTabsHideProfile,
                R.string.OEAppearanceMd3SpeedDial,
                R.string.OEAppearanceMd3FabItems,
                R.string.OENavigationDrawer,
                R.string.OENavigationDrawerImmersive
        };
        String[] navRowKeys = {
                "tabletMode",
                "AlwaysShowDownloadIcon",
                "backAnimation",
                "predictiveBackIntensity",
                "bottomNavigationBar",
                "MainTabsHideTitles",
                "MainTabsHideContacts",
                "MainTabsHideCallsSettings",
                "MainTabsHideProfile",
                "md3FabSpeedDial",
                "md3FabItems",
                "navigationDrawer",
                "immersiveDrawerAnimation"
        };
        for (int i = 0; i < navResIds.length; i++) {
            String title = getString(navResIds[i]);
            final String rowKey = navRowKeys[i];
            if (title != null && !title.isEmpty()) {
                items.add(new SettingsSearchResult(
                        navUid + 10 + i, title, e_title, navTitle, navIcon,
                        () -> {
                            OpenExteraAppNavigationActivity navFrag = new OpenExteraAppNavigationActivity();
                            callback.presentFragment(navFrag);
                            AndroidUtilities.runOnUIThread(() -> navFrag.scrollToRow(rowKey, null));
                        }
                ));
            }
        }

        String fabTitle = getString(R.string.OEFabStudioTitle);
        int fabUid = 993500;
        int fabIcon = R.drawable.msg_customize;
        int[] fabResIds = {
                R.string.OEFabStudioTitle,
                R.string.OEFabHeader,
                R.string.OEFabTabAppearance,
                R.string.OEFabTabMotion,
                R.string.OEFabTabMenu,
                R.string.OEFabStateResting,
                R.string.OEFabStateExpanded,
                R.string.OEFabStateCamera,
                R.string.OEFabShowMain,
                R.string.OEFabGlassEffect,
                R.string.OEFabAnimSpeed,
                R.string.OEFabReset
        };
        for (int i = 0; i < fabResIds.length; i++) {
            String title = getString(fabResIds[i]);
            if (title != null && !title.isEmpty()) {
                items.add(new SettingsSearchResult(
                        fabUid + i + 1, title, e_title, fabTitle, fabIcon,
                        () -> callback.presentFragment(new app.exteraless.appearance.Md3FabAppearanceActivity())
                ));
            }
        }

        String glassTitle = getString(R.string.SG_GlassSettings);
        int glassUid = 994000;
        int glassIcon = R.drawable.msg_theme;
        int[] glassResIds = {
                R.string.SG_GlassSettings,
                R.string.SG_GlassEnable,
                R.string.SG_GlassThickness,
                R.string.SG_GlassRefraction,
                R.string.SG_GlassIndex,
                R.string.SG_GlassDispersion,
                R.string.SG_GlassRim,
                R.string.SG_GlassOpacity,
                R.string.SG_GlassBlur,
                R.string.SG_GlassHighlight,
                R.string.SG_GlassPreviewLook,
                R.string.SG_GlassShadow,
                R.string.SG_GlassVibrancy,
                R.string.SG_LiquidControls,
                R.string.SG_HeaderButtons,
                R.string.SG_FrostedHeaders,
                R.string.SG_GlassMainHeader,
                R.string.SG_GlassFolders,
                R.string.SG_GlassFab,
                R.string.SG_GlassMiniPlayer,
                R.string.SG_GlassMessages,
                R.string.SG_GlassMenus,
                R.string.SG_GlassDialogs,
                R.string.SG_GlassSheets,
                R.string.SG_GlassTintColor,
                R.string.SG_GlassTintAmount,
                R.string.SG_GlassResetDefaults
        };
        for (int i = 0; i < glassResIds.length; i++) {
            String title = getString(glassResIds[i]);
            if (title != null && !title.isEmpty()) {
                items.add(new SettingsSearchResult(
                        glassUid + i + 1, title, e_title, glassTitle, glassIcon,
                        () -> callback.presentFragment(new app.exteraless.settings.LiquidGlassSettingsActivity())
                ));
            }
        }

        String swipeTitle = getString(R.string.SwipeActions);
        int swipeUid = 995000;
        int swipeIcon = R.drawable.msg_discussion;
        int[] swipeResIds = {
                R.string.SwipeActions,
                R.string.SwipeActionsLoop,
                R.string.SwipeActionsReversed
        };
        for (int i = 0; i < swipeResIds.length; i++) {
            String title = getString(swipeResIds[i]);
            if (title != null && !title.isEmpty()) {
                items.add(new SettingsSearchResult(
                        swipeUid + i + 1, title, e_title, swipeTitle, swipeIcon,
                        () -> callback.presentFragment(new app.exteraless.settings.SwipeActionsPreferencesActivity())
                ));
            }
        }

        String inlineTitle = getString(R.string.OEInlineTitle);
        int inlineUid = 995500;
        int inlineIcon = R.drawable.msg_settings;
        int[] inlineResIds = {
                R.string.OEInlineTitle,
                R.string.OEInlineCalculator,
                R.string.OEInlineCurrencies,
                R.string.OEInlineUnits,
                R.string.OEInlineTimeZones,
                R.string.OEInlineGrouping,
                R.string.OEInlineAngle,
                R.string.OEInlineMeasure,
                R.string.OEInlineTargetCurrency
        };
        for (int i = 0; i < inlineResIds.length; i++) {
            String title = getString(inlineResIds[i]);
            if (title != null && !title.isEmpty()) {
                items.add(new SettingsSearchResult(
                        inlineUid + i + 1, title, e_title, inlineTitle, inlineIcon,
                        () -> callback.presentFragment(new app.exteraless.settings.InlineResultsActivity())
                ));
            }
        }

        String appIconsTitle = getString(R.string.OEAppearanceAppIcon);
        if (appIconsTitle != null && !appIconsTitle.isEmpty()) {
            items.add(new SettingsSearchResult(
                    996001, appIconsTitle, e_title, getString(R.string.OpenExteraAppearance), R.drawable.msg_theme,
                    () -> callback.presentFragment(new app.exteraless.appicons.AppIconsActivity())
            ));
        }

        String customCommandsTitle = getString(R.string.CustomCommandsTitle);
        if (customCommandsTitle != null && !customCommandsTitle.isEmpty()) {
            items.add(new SettingsSearchResult(
                    996002, customCommandsTitle, e_title, getString(R.string.OpenExteraChats), R.drawable.msg_bot,
                    () -> callback.presentFragment(new app.exteraless.plugins.ui.CustomCommandsActivity())
            ));
        }

        String pluginsTitle = getString(R.string.OpenExteraPlugins);
        if (pluginsTitle != null && !pluginsTitle.isEmpty()) {
            items.add(new SettingsSearchResult(
                    996003, pluginsTitle, e_title, e_title, R.drawable.msg_plugins,
                    () -> callback.presentFragment(new PluginsActivity())
            ));
        }

        String emojiSetsTitle = getString(R.string.EmojiSets);
        if (emojiSetsTitle != null && !emojiSetsTitle.isEmpty()) {
            items.add(new SettingsSearchResult(
                    996004, emojiSetsTitle, e_title, getString(R.string.OpenExteraAppearance), R.drawable.msg_emoji_smiles,
                    () -> callback.presentFragment(new NekoEmojiSettingsActivity())
            ));
        }

        String regexFiltersTitle = getString(R.string.RegexFilters);
        if (regexFiltersTitle != null && !regexFiltersTitle.isEmpty()) {
            items.add(new SettingsSearchResult(
                    996005, regexFiltersTitle, e_title, getString(R.string.OpenExteraChats), R.drawable.msg_clear,
                    () -> callback.presentFragment(new tw.nekomimi.nekogram.filters.RegexFiltersSettingActivity())
            ));
        }

        String n_title = getString(R.string.Language);
        for (BaseNekoXSettingsActivity fragment: fragments) {
            int uid = fragment.getBaseGuid();
            int drawable = fragment.getDrawable();
            String f_title = fragment.getTitle();
            for (Map.Entry<Integer, String> entry : fragment.getRowMapReverse().entrySet()) {
                Integer i = entry.getKey();
                String key = entry.getValue();
                if (key.equals(String.valueOf(i))) {
                    continue;
                }
                int guid = uid + i;
                String title = getString(key);
                if (title == null || title.isEmpty()) {
                    continue;
                }
                Runnable open = () -> {
                    callback.presentFragment(fragment);
                    AndroidUtilities.runOnUIThread(() -> fragment.scrollToRow(key, null));
                };
                SettingsSearchResult result = new SettingsSearchResult(
                        guid, title, n_title, f_title, drawable, open
                );
                items.add(result);
            }
        }
        return items;
    }

    public static final int SEARCH_ALGO_HYBRID = 0;
    public static final int SEARCH_ALGO_EXACT = 1;
    public static final int SEARCH_ALGO_FUZZY = 2;
    private static final String PREF_SEARCH_ALGORITHM = "settings_search_algorithm";

    public static int getSearchAlgorithm() {
        int algo = MessagesController.getGlobalMainSettings().getInt(PREF_SEARCH_ALGORITHM, SEARCH_ALGO_HYBRID);
        if (algo < SEARCH_ALGO_HYBRID || algo > SEARCH_ALGO_FUZZY) {
            return SEARCH_ALGO_HYBRID;
        }
        return algo;
    }

    public static void setSearchAlgorithm(int algo) {
        int clamped = (algo < SEARCH_ALGO_HYBRID || algo > SEARCH_ALGO_FUZZY) ? SEARCH_ALGO_HYBRID : algo;
        MessagesController.getGlobalMainSettings().edit().putInt(PREF_SEARCH_ALGORITHM, clamped).apply();
    }

    public static final class SearchMatchResult {
        public final double score;
        public final CharSequence highlightedTitle;

        public SearchMatchResult(double score, CharSequence highlightedTitle) {
            this.score = score;
            this.highlightedTitle = highlightedTitle;
        }
    }

    private static final String EN_LAYOUT = "qwertyuiop[]asdfghjkl;'zxcvbnm,.`";
    private static final String RU_LAYOUT = "йцукенгшщзхъфывапролджэячсмитьбюё";
    private static final Map<Character, Character> EN_TO_RU_MAP = new HashMap<>();
    private static final Map<Character, Character> RU_TO_EN_MAP = new HashMap<>();
    private static final String[][] SYNONYM_GROUPS = new String[][]{
            {"glyph", "matrix", "nothing", "led", "light", "lamp", "bulb", "глиф", "матрица", "подсветка", "лампа", "иконка"},
            {"ghost", "ayu", "invisible", "offline", "stealth", "призрак", "невидимка", "оффлайн"},
            {"cache", "storage", "memory", "clear", "кэш", "память", "хранилище", "очистка"},
            {"theme", "dark", "night", "color", "accent", "appearance", "тема", "темная", "ночная", "цвет", "акцент", "оформление"},
            {"font", "text", "size", "typeface", "шрифт", "текст", "размер"},
            {"proxy", "tor", "vpn", "socks", "прокси", "тор", "впн"},
            {"notif", "notification", "sound", "alert", "ringtone", "уведомление", "уведомления", "звук", "оповещение"},
            {"fab", "floating", "button", "speed", "кнопка", "плавающая"},
            {"ai", "llm", "gpt", "openai", "gemini", "ии", "нейросеть"},
            {"voice", "mic", "audio", "changer", "голос", "микрофон", "аудио"},
            {"privacy", "security", "passcode", "lock", "приватность", "безопасность", "пароль", "код"},
            {"folder", "tab", "chip", "папка", "папки", "вкладка", "вкладки"},
            {"glass", "blur", "liquid", "translucent", "стекло", "размытие", "жидкое"},
            {"icon", "pack", "launcher", "иконка", "иконки", "пакет"},
            {"download", "upload", "speed", "загрузка", "скачивание", "скорость"}
    };

    static {
        for (int i = 0; i < EN_LAYOUT.length(); i++) {
            char en = EN_LAYOUT.charAt(i);
            char ru = RU_LAYOUT.charAt(i);
            EN_TO_RU_MAP.put(en, ru);
            RU_TO_EN_MAP.put(ru, en);
        }
    }

    public static SearchMatchResult matchSearchItem(String rawTitle, String[] pathParts, String rawQuery, int algorithm, int highlightColor) {
        if (TextUtils.isEmpty(rawTitle) || TextUtils.isEmpty(rawQuery)) {
            return null;
        }
        String queryTrimmed = rawQuery.trim().toLowerCase(Locale.ROOT);
        if (queryTrimmed.isEmpty()) {
            return null;
        }
        String[] rawTokens = queryTrimmed.split("\\s+");
        ArrayList<String> tokens = new ArrayList<>(rawTokens.length);
        for (String t : rawTokens) {
            if (!t.isEmpty()) {
                tokens.add(t);
            }
        }
        if (tokens.isEmpty()) {
            return null;
        }

        String titleLower = rawTitle.toLowerCase(Locale.ROOT);
        String[] titleWords = splitWords(titleLower);

        String pathJoined = "";
        if (pathParts != null && pathParts.length > 0) {
            StringBuilder pb = new StringBuilder();
            for (String p : pathParts) {
                if (!TextUtils.isEmpty(p)) {
                    if (pb.length() > 0) pb.append(' ');
                    pb.append(p.toLowerCase(Locale.ROOT));
                }
            }
            pathJoined = pb.toString();
        }
        String[] pathWords = pathJoined.isEmpty() ? new String[0] : splitWords(pathJoined);

        double totalScore = 0;
        int matchedTokens = 0;
        ArrayList<int[]> highlightRanges = new ArrayList<>();

        // Full-query exact / prefix bonus
        if (titleLower.equals(queryTrimmed)) {
            totalScore += 1000.0;
        } else if (titleLower.startsWith(queryTrimmed)) {
            totalScore += 600.0;
        } else if (titleLower.contains(queryTrimmed)) {
            totalScore += 240.0;
        }

        for (String token : tokens) {
            double tokenBest = 0;
            int hlStart = -1;
            int hlEnd = -1;

            // 1. Direct substring / word-prefix match in title
            int idx = titleLower.indexOf(token);
            if (idx >= 0) {
                boolean isWordStart = (idx == 0 || !Character.isLetterOrDigit(titleLower.charAt(idx - 1)));
                tokenBest = isWordStart ? 250.0 : 140.0;
                hlStart = idx;
                hlEnd = idx + token.length();
            }

            // 2. Exact mode stops at direct title/path substring & word-prefix
            if (algorithm == SEARCH_ALGO_EXACT) {
                if (tokenBest == 0 && !pathJoined.isEmpty()) {
                    int pIdx = pathJoined.indexOf(token);
                    if (pIdx >= 0) {
                        boolean isWordStart = (pIdx == 0 || !Character.isLetterOrDigit(pathJoined.charAt(pIdx - 1)));
                        tokenBest = isWordStart ? 55.0 : 35.0;
                    }
                }
                if (tokenBest == 0) {
                    return null;
                }
                totalScore += tokenBest;
                matchedTokens++;
                if (hlStart >= 0) {
                    highlightRanges.add(new int[]{hlStart, hlEnd});
                }
                continue;
            }

            // 3. Keyboard layout conversion (RU <-> EN)
            if (tokenBest < 120.0) {
                String layoutAlt = convertKeyboardLayout(token);
                if (!layoutAlt.isEmpty() && !layoutAlt.equals(token)) {
                    int lIdx = titleLower.indexOf(layoutAlt);
                    if (lIdx >= 0) {
                        boolean isWordStart = (lIdx == 0 || !Character.isLetterOrDigit(titleLower.charAt(lIdx - 1)));
                        double s = isWordStart ? 120.0 : 85.0;
                        if (s > tokenBest) {
                            tokenBest = s;
                            hlStart = lIdx;
                            hlEnd = lIdx + layoutAlt.length();
                        }
                    } else if (!pathJoined.isEmpty() && pathJoined.contains(layoutAlt) && tokenBest < 35.0) {
                        tokenBest = 35.0;
                    }
                }
            }

            // 4. Transliteration (LocaleController + bidirectional RU <-> LAT)
            if (tokenBest < 105.0) {
                String[] translits = getTranslitCandidates(token);
                for (String tr : translits) {
                    int tIdx = titleLower.indexOf(tr);
                    if (tIdx >= 0) {
                        boolean isWordStart = (tIdx == 0 || !Character.isLetterOrDigit(titleLower.charAt(tIdx - 1)));
                        double s = isWordStart ? 105.0 : 75.0;
                        if (s > tokenBest) {
                            tokenBest = s;
                            hlStart = tIdx;
                            hlEnd = tIdx + tr.length();
                        }
                    } else if (!pathJoined.isEmpty() && pathJoined.contains(tr) && tokenBest < 30.0) {
                        tokenBest = 30.0;
                    }
                }
            }

            // 5. Fuzzy typo tolerance (Damerau-Levenshtein + Jaro-Winkler)
            if (tokenBest < 70.0 && token.length() >= 3) {
                int maxDist = (algorithm == SEARCH_ALGO_FUZZY)
                        ? (token.length() >= 4 ? 2 : 1)
                        : (token.length() >= 6 ? 2 : 1);
                double jwThreshold = (algorithm == SEARCH_ALGO_FUZZY) ? 0.75 : 0.84;

                String[] candidates = buildTokenVariants(token, algorithm == SEARCH_ALGO_FUZZY);
                for (String cand : candidates) {
                    for (String word : titleWords) {
                        if (word.isEmpty()) continue;
                        int dl = damerauLevenshtein(cand, word);
                        if (dl <= maxDist) {
                            int maxLen = Math.max(cand.length(), word.length());
                            double sim = 1.0 - (double) dl / Math.max(1, maxLen);
                            double s = 65.0 * sim;
                            if (s > tokenBest) {
                                tokenBest = s;
                            }
                        }
                        double jw = jaroWinkler(cand, word);
                        if (jw >= jwThreshold) {
                            double s = 60.0 * jw;
                            if (s > tokenBest) {
                                tokenBest = s;
                            }
                        }
                    }
                }
            }

            // 6. Path fallback for Hybrid/Fuzzy
            if (tokenBest == 0 && !pathJoined.isEmpty()) {
                int pIdx = pathJoined.indexOf(token);
                if (pIdx >= 0) {
                    tokenBest = 35.0;
                } else if (algorithm == SEARCH_ALGO_FUZZY && token.length() >= 3) {
                    for (String pw : pathWords) {
                        if (pw.length() >= 3 && damerauLevenshtein(token, pw) <= 1) {
                            tokenBest = 24.0;
                            break;
                        }
                    }
                }
            }

            // 7. Synonyms & subsequence matching (mainly Fuzzy/Broad; light synonym boost in Hybrid)
            if (tokenBest < 60.0) {
                double synScore = matchSynonym(token, titleLower, pathJoined);
                if (synScore > 0) {
                    double weighted = (algorithm == SEARCH_ALGO_FUZZY) ? synScore : synScore * 0.65;
                    if (weighted > tokenBest) {
                        tokenBest = weighted;
                    }
                }
            }
            if (algorithm == SEARCH_ALGO_FUZZY && tokenBest == 0 && token.length() >= 3) {
                for (String word : titleWords) {
                    if (isSubsequence(token, word)) {
                        tokenBest = 28.0;
                        break;
                    }
                }
            }

            if (tokenBest > 0) {
                matchedTokens++;
                totalScore += tokenBest;
                if (hlStart >= 0) {
                    highlightRanges.add(new int[]{hlStart, hlEnd});
                }
            } else if (algorithm == SEARCH_ALGO_HYBRID) {
                return null;
            }
        }

        if (matchedTokens == 0) {
            return null;
        }
        if (algorithm == SEARCH_ALGO_FUZZY && tokens.size() > 1) {
            double coverage = (double) matchedTokens / tokens.size();
            if (coverage < 0.5) {
                return null;
            }
            totalScore *= (0.5 + 0.5 * coverage);
        }

        CharSequence highlighted = applyHighlights(rawTitle, highlightRanges, highlightColor);
        return new SearchMatchResult(totalScore, highlighted);
    }

    private static CharSequence applyHighlights(String rawTitle, ArrayList<int[]> ranges, int color) {
        if (ranges.isEmpty()) {
            return rawTitle;
        }
        SpannableStringBuilder sb = new SpannableStringBuilder(rawTitle);
        int len = rawTitle.length();
        for (int[] range : ranges) {
            int start = Math.max(0, range[0]);
            int end = Math.min(len, range[1]);
            if (start < end) {
                sb.setSpan(new ForegroundColorSpan(color), start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            }
        }
        return sb;
    }

    private static String[] splitWords(String text) {
        return text.split("[\\s\\-_/.,:;()]+");
    }

    private static String convertKeyboardLayout(String input) {
        StringBuilder sb = new StringBuilder(input.length());
        boolean changed = false;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            Character mapped = EN_TO_RU_MAP.get(c);
            if (mapped == null) {
                mapped = RU_TO_EN_MAP.get(c);
            }
            if (mapped != null) {
                sb.append(mapped);
                changed = true;
            } else {
                sb.append(c);
            }
        }
        return changed ? sb.toString() : input;
    }

    private static String[] getTranslitCandidates(String token) {
        ArrayList<String> out = new ArrayList<>(3);
        String lc = LocaleController.getInstance().getTranslitString(token);
        if (!TextUtils.isEmpty(lc) && !lc.equals(token)) {
            out.add(lc);
        }
        String ruToLat = transliterateRuToLat(token);
        if (!ruToLat.equals(token) && !out.contains(ruToLat)) {
            out.add(ruToLat);
        }
        String latToRu = transliterateLatToRu(token);
        if (!latToRu.equals(token) && !out.contains(latToRu)) {
            out.add(latToRu);
        }
        return out.toArray(new String[0]);
    }

    private static String[] buildTokenVariants(String token, boolean includeTranslit) {
        ArrayList<String> list = new ArrayList<>(4);
        list.add(token);
        String layout = convertKeyboardLayout(token);
        if (!layout.equals(token)) {
            list.add(layout);
        }
        if (includeTranslit) {
            for (String tr : getTranslitCandidates(token)) {
                if (!list.contains(tr)) {
                    list.add(tr);
                }
            }
        }
        return list.toArray(new String[0]);
    }

    private static String transliterateRuToLat(String s) {
        StringBuilder sb = new StringBuilder(s.length() * 2);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case 'а': sb.append('a'); break;
                case 'б': sb.append('b'); break;
                case 'в': sb.append('v'); break;
                case 'г': sb.append('g'); break;
                case 'д': sb.append('d'); break;
                case 'е': case 'ё': sb.append('e'); break;
                case 'ж': sb.append("zh"); break;
                case 'з': sb.append('z'); break;
                case 'и': case 'й': sb.append('i'); break;
                case 'к': sb.append('k'); break;
                case 'л': sb.append('l'); break;
                case 'м': sb.append('m'); break;
                case 'н': sb.append('n'); break;
                case 'о': sb.append('o'); break;
                case 'п': sb.append('p'); break;
                case 'р': sb.append('r'); break;
                case 'с': sb.append('s'); break;
                case 'т': sb.append('t'); break;
                case 'у': sb.append('u'); break;
                case 'ф': sb.append('f'); break;
                case 'х': sb.append("kh"); break;
                case 'ц': sb.append("ts"); break;
                case 'ч': sb.append("ch"); break;
                case 'ш': sb.append("sh"); break;
                case 'щ': sb.append("shch"); break;
                case 'ы': sb.append('y'); break;
                case 'э': sb.append('e'); break;
                case 'ю': sb.append("yu"); break;
                case 'я': sb.append("ya"); break;
                case 'ъ': case 'ь': break;
                default: sb.append(c); break;
            }
        }
        return sb.toString();
    }

    private static String transliterateLatToRu(String s) {
        StringBuilder sb = new StringBuilder(s.length());
        int n = s.length();
        for (int i = 0; i < n; i++) {
            if (i + 1 < n) {
                String pair = s.substring(i, i + 2);
                switch (pair) {
                    case "sh": sb.append('ш'); i++; continue;
                    case "ch": sb.append('ч'); i++; continue;
                    case "zh": sb.append('ж'); i++; continue;
                    case "kh": sb.append('х'); i++; continue;
                    case "ts": sb.append('ц'); i++; continue;
                    case "yu": sb.append('ю'); i++; continue;
                    case "ya": sb.append('я'); i++; continue;
                    case "ph": sb.append('ф'); i++; continue;
                }
            }
            char c = s.charAt(i);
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
                case 'j': sb.append('й'); break;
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
                case 'v': case 'w': sb.append('в'); break;
                case 'x': sb.append("кс"); break;
                case 'y': sb.append('и'); break;
                case 'z': sb.append('з'); break;
                default: sb.append(c); break;
            }
        }
        return sb.toString();
    }

    private static double matchSynonym(String token, String titleLower, String pathJoined) {
        for (String[] group : SYNONYM_GROUPS) {
            boolean tokenInGroup = false;
            for (String w : group) {
                if (w.equals(token) || (token.length() >= 3 && w.startsWith(token))) {
                    tokenInGroup = true;
                    break;
                }
            }
            if (!tokenInGroup) continue;
            for (String syn : group) {
                if (titleLower.contains(syn)) {
                    return 65.0;
                }
                if (!pathJoined.isEmpty() && pathJoined.contains(syn)) {
                    return 40.0;
                }
            }
        }
        return 0;
    }

    private static boolean isSubsequence(String needle, String haystack) {
        if (needle.length() > haystack.length()) return false;
        int ni = 0;
        for (int hi = 0; hi < haystack.length() && ni < needle.length(); hi++) {
            if (needle.charAt(ni) == haystack.charAt(hi)) {
                ni++;
            }
        }
        return ni == needle.length();
    }

    private static int damerauLevenshtein(String a, String b) {
        int n = a.length();
        int m = b.length();
        if (Math.abs(n - m) > 3) {
            return Math.max(n, m);
        }
        int[][] dp = new int[n + 1][m + 1];
        for (int i = 0; i <= n; i++) dp[i][0] = i;
        for (int j = 0; j <= m; j++) dp[0][j] = j;
        for (int i = 1; i <= n; i++) {
            char ca = a.charAt(i - 1);
            for (int j = 1; j <= m; j++) {
                char cb = b.charAt(j - 1);
                int cost = (ca == cb) ? 0 : 1;
                int val = Math.min(Math.min(dp[i - 1][j] + 1, dp[i][j - 1] + 1), dp[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && ca == b.charAt(j - 2) && a.charAt(i - 2) == cb) {
                    val = Math.min(val, dp[i - 2][j - 2] + 1);
                }
                dp[i][j] = val;
            }
        }
        return dp[n][m];
    }

    private static double jaroWinkler(String s1, String s2) {
        int len1 = s1.length();
        int len2 = s2.length();
        if (len1 == 0 && len2 == 0) return 1.0;
        if (len1 == 0 || len2 == 0) return 0.0;
        int matchDistance = Math.max(len1, len2) / 2 - 1;
        if (matchDistance < 0) matchDistance = 0;

        boolean[] s1Matches = new boolean[len1];
        boolean[] s2Matches = new boolean[len2];
        int matches = 0;
        for (int i = 0; i < len1; i++) {
            int start = Math.max(0, i - matchDistance);
            int end = Math.min(i + matchDistance + 1, len2);
            for (int j = start; j < end; j++) {
                if (s2Matches[j] || s1.charAt(i) != s2.charAt(j)) continue;
                s1Matches[i] = true;
                s2Matches[j] = true;
                matches++;
                break;
            }
        }
        if (matches == 0) return 0.0;

        double transpositions = 0;
        int k = 0;
        for (int i = 0; i < len1; i++) {
            if (!s1Matches[i]) continue;
            while (!s2Matches[k]) k++;
            if (s1.charAt(i) != s2.charAt(k)) transpositions++;
            k++;
        }
        double jaro = ((double) matches / len1 + (double) matches / len2 + (matches - transpositions / 2.0) / matches) / 3.0;
        int prefix = 0;
        int maxPrefix = Math.min(4, Math.min(len1, len2));
        for (int i = 0; i < maxPrefix; i++) {
            if (s1.charAt(i) == s2.charAt(i)) prefix++;
            else break;
        }
        return jaro + prefix * 0.1 * (1.0 - jaro);
    }
}
