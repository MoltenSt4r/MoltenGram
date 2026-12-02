package app.exteraless.settings;

import static org.telegram.messenger.LocaleController.getString;

import android.app.Activity;
import android.content.Context;
import java.util.ArrayList;
import android.content.Intent;
import android.os.Build;
import android.text.InputType;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.SharedConfig;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Cells.TextCell;
import org.telegram.ui.Cells.TextCheckCell;
import org.telegram.ui.Cells.TextDetailSettingsCell;
import org.telegram.ui.Cells.TextInfoPrivacyCell;
import org.telegram.ui.Cells.TextSettingsCell;
import org.telegram.ui.LauncherIconController;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.Switch;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.MainTabsLayout;

import app.exteraless.appearance.AppearanceConfig;
import app.exteraless.appearance.Md3AvatarShapes;
import app.exteraless.appearance.Md3AvatarShapesActivity;
import app.exteraless.appearance.AvatarCornersPreviewCell;
import app.exteraless.appearance.AvatarCornersSeekBar;
import app.exteraless.appearance.ChatListPreviewCell;
import app.exteraless.appearance.ControlsPreviewCell;
import app.exteraless.appearance.FoldersPreviewCell;
import app.exteraless.icons.IconPacksActivity;
import app.exteraless.pillstack.PillStackSettingsActivity;
import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.config.ConfigItem;
import tw.nekomimi.nekogram.helpers.AppRestartHelper;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import tw.nekomimi.nekogram.settings.NekoEmojiSettingsActivity;
import tw.nekomimi.nekogram.ui.cells.HeaderCell;
import xyz.nextalone.nagram.NaConfig;

import java.util.Arrays;
import java.util.List;

/**
 * Экран «Оформление» раздела openExtera — визуальный порт AppearancePreferencesActivity
 * из exteraGram. Живые превью (аватарки, список чатов, папки) портированы 1:1 из
 * exteraGram 10.10.1 в пакет {@link app.exteraless.appearance}.
 *
 * Настройки, у которых в NagramX уже есть аналог, привязаны к существующим ConfigItem
 * (NaConfig / NekoConfig). Чисто визуальные настройки, которых в NagramX нет,
 * хранятся в {@link AppearanceConfig} и помечены в отчёте как «только UI».
 */
public class OpenExteraAppearanceActivity extends BaseNekoSettingsActivity {

    private static final int TYPE_AVATAR_CORNERS = 100;
    private static final int TYPE_CHAT_LIST = 101;
    private static final int TYPE_FOLDERS = 102;
    private static final int TYPE_SECTION_SLIDER = 103;
    /** Сворачиваемая группа со счётчиком и шевроном. */
    private static final int TYPE_EXPANDABLE_SWITCH = 104;
    /** Круглая галочка внутри группы. */
    private static final int TYPE_ROUND_CHECK = 105;
    /** Слайдер угла 3D-скролла */
    private static final int TYPE_3D_SCROLL_SLIDER = 106;
    /** Слайдер прозрачности/матовости стеклянных сообщений */
    private static final int TYPE_GLASS_OPACITY_SLIDER = 107;
    /** Слайдер рассеивания и преломления стеклянных сообщений */
    private static final int TYPE_GLASS_REFRACTION_SLIDER = 108;
    /** Слайдер толщины обводки и бликов стеклянных сообщений */
    private static final int TYPE_GLASS_STROKE_SLIDER = 109;
    private static final int TYPE_SLIDER_THICKNESS = 110;
    private static final int TYPE_SWITCH_SIZE = 111;
    /** Слайдер размера/глубины 3D-скролла */
    private static final int TYPE_3D_SCROLL_SIZE_SLIDER = 112;
    /** Живое превью переключателей, слайдера и MD3-индикатора загрузки. */
    private static final int TYPE_CONTROLS_PREVIEW = 113;
    private static final int PICK_CUSTOM_BUBBLE_BG_REQUEST_CODE = 21091;

    // Appearance
    private int appearanceHeaderRow;
    private int controlsPreviewRow;
    private int useSystemFontsRow;
    private int ndotFontHeadersRow;
    private int gooeyAvatarRow;
    private int customThemesRow;
    private int monetContrastRow;
    private int appearanceDividerRow;

    // Sections (UI only)
    private int sectionsHeaderRow;
    private int sectionRadiusRow;
    private int separateHeadersRow;
    private int dividerStyleRow;
    private int sectionsDividerRow;

    // Blur
    private int blurHeaderRow;
    private int liquidGlassRow;
    private int headerBlurStyleRow;
    private int glassOutlineRow;
    private int glassMessageMenuRow;
    private int glassMessagesRow;
    private int glassMessagesOpacityRow;
    private int glassMessagesRefractionRow;
    private int glassMessagesStrokeRow;
    private int glassMessagesTuningGroupRow;
    private boolean glassMessagesTuningExpanded;
    private int customBubbleBgRow;
    private int chat3dScrollRow;
    private int chat3dScrollIntensityRow;
    private int chat3dScrollSizeRow;
    private int forceBlurRow;
    private int disableAvatarBlurRow;
    private int blurDividerRow;

    // Avatar corners
    private int avatarCornersPreviewRow;
    private int singleCornerRadiusRow;
    private int md3AvatarShapesRow;
    private int avatarsDividerRow;

    // Chat list
    private int chatListHeaderRow;
    private int chatListPreviewRow;
    private int forceSnowRow;
    private int hideActionBarStatusRow;
    private int centerTitleRow;
    // Material Design 3: сворачиваемая группа и пять вложенных стилей.
    private int md3GroupRow;
    private int md3LoadingRow;
    private int md3SliderRow;
    private int md3SliderThicknessRow;
    private int md3SwitchRow;
    private int md3SwitchExpressiveColorsRow;
    private int navBarStyleRow;
    private int md3SwitchSizeRow;
    private int md3ChatHeaderRow;
    private int md3NavBarRow;
    private int md3ListItemsRow;
    private int md3ProfileActionsRow;
    private int md3PlayerRow;
    private int md3MiniPlayerRow;
    private int mediaGroupCarouselRow;
    private int qrHeaderRow;
    private int md3QrShareRow;
    private int freeQrPremiumRow;
    private int md3QrCodeRow;
    private int md3QrTopRightShapeRow;
    private int md3QrBottomLeftShapeRow;
    private int qrDividerRow;
    private boolean md3Expanded;
    private boolean restoreExpressiveNavBar;
    private int iosGroupRow;
    private int iosNavBarRow;
    private int iosChatHeaderRow;

    private boolean iosExpanded;
    private int hidingHeaderRow;
    private int hidingDividerRow;
    // Скрытие апстримных AI-функций: своя сворачиваемая группа.
    private int hideAiGroupRow;
    private int hideAiEditorRow;
    private int hideAiSummaryRow;
    private int hideAiIvRow;
    private boolean hideAiExpanded;
    private int hideSettingsGroupRow;
    private int hideAccountsSectionRow;
    private int hidePremiumSectionRow;
    private int hideHelpSectionRow;
    private boolean hideSettingsExpanded;
    private int hideStoriesRow;
    private int hideFloatingButtonRow;
    private int hideSearchBarRow;
    private int senderMiniAvatarsRow;
    private int titleTextRow;
    private int chatListDividerRow;

    // Folders
    private int foldersHeaderRow;
    private int foldersPreviewRow;
    private int chipFoldersRow;
    private int tabTitleStyleRow;
    private int tabCounterRow;
    private int hideAllChatsRow;
    private int foldersDividerRow;

    // Links
    private int linksHeaderRow;
    private int appNavigationRow;
    private int fabStudioRow;
    private int appIconRow;
    private int iconPacksRow;
    private int emojiSetsRow;
    private int pillStackRow;
    private int playerSettingsRow;
    private int linksDividerRow;

    private AvatarCornersPreviewCell avatarCornersPreviewCell;
    private ChatListPreviewCell chatListPreviewCell;
    private FoldersPreviewCell foldersPreviewCell;
    private ControlsPreviewCell controlsPreviewCell;

    /**
     * Отложенный rebuild после слайдера радиуса секций. exteraGram
     * (handleSectionRadiusChange :335-343) зовёт rebuildFragments на каждое изменение,
     * но у него слайдер — Material-виджет с редкими колбэками; наш SeekBarView отдаёт
     * значение на каждый dp, и пересборка всех фрагментов на каждом шаге даёт рывки.
     */
    private final Runnable sectionRadiusRebuild = this::rebuildAll;

    public OpenExteraAppearanceActivity() {
        super();
        AppearanceConfig.init();
    }

    @Override
    protected List<CollapsibleGroup> collapsibleGroups() {
        return Arrays.asList(
                new CollapsibleGroup(() -> md3Expanded, expanded -> md3Expanded = expanded),
                new CollapsibleGroup(() -> iosExpanded, expanded -> iosExpanded = expanded),
                new CollapsibleGroup(() -> glassMessagesTuningExpanded, expanded -> glassMessagesTuningExpanded = expanded),
                new CollapsibleGroup(() -> hideAiExpanded, expanded -> hideAiExpanded = expanded),
                new CollapsibleGroup(() -> hideSettingsExpanded, expanded -> hideSettingsExpanded = expanded));
    }

    @Override
    protected void updateRows() {
        super.updateRows();

        avatarCornersPreviewRow = addRow("avatarCorners");
        singleCornerRadiusRow = addRow("singleCornerRadius");
        md3AvatarShapesRow = addRow("md3AvatarShapes");
        avatarsDividerRow = addRow();

        chatListHeaderRow = addRow("chatListHeader");
        chatListPreviewRow = addRow("chatListPreview");
        forceSnowRow = addRow("forceSnow");
        // Строка есть только у премиума — так же гейтит её exteraGram
        // (AppearancePreferencesActivity.fillItems :440-442).
        hideActionBarStatusRow = getUserConfig().isPremium() ? addRow("hideActionBarStatus") : -1;
        centerTitleRow = addRow("centerTitle");
        hideStoriesRow = addRow("hideStories", "HideStoriesFromHeader", "DisableStories");
        hideFloatingButtonRow = addRow("hideFloatingButton");
        hideSearchBarRow = addRow("hideSearchBar");
        senderMiniAvatarsRow = addRow("senderMiniAvatars");
        titleTextRow = addRow("titleText");
        chatListDividerRow = addRow();

        foldersHeaderRow = addRow("foldersHeader");
        foldersPreviewRow = addRow("foldersPreview");
        chipFoldersRow = addRow("chipFolders");
        tabTitleStyleRow = addRow("tabTitleStyle");
        tabCounterRow = addRow("tabCounter");
        hideAllChatsRow = addRow("hideAllChats");
        foldersDividerRow = addRow();

        // Карточка под «Chat Folders» точно как на скриншоте (Screenshot_20261007-134256.png)
        linksHeaderRow = -1;
        appNavigationRow = addRow("appNavigation");
        fabStudioRow = addRow("fabStudio");
        appIconRow = addRow("appIcon");
        iconPacksRow = addRow("iconPacks");
        emojiSetsRow = addRow("emojiSets", "EmojiSets");
        pillStackRow = addRow("pillStack");
        playerSettingsRow = addRow("playerSettings");
        linksDividerRow = addRow();

        appearanceHeaderRow = addRow("appearanceHeader");
        controlsPreviewRow = addRow("controlsPreview");
        useSystemFontsRow = addRow("useSystemFonts");
        ndotFontHeadersRow = addRow("ndotFontHeaders");
        // Переключатели и ползунки
        md3SwitchRow = addRow("md3Switch");
        md3SwitchExpressiveColorsRow = isMd3Switch(NaConfig.INSTANCE.getSwitchStyle().Int()) ? addRow("md3SwitchExpressiveColors") : -1;
        md3SwitchSizeRow = addRow("md3SwitchSize");
        md3SliderThicknessRow = isMd3(NaConfig.INSTANCE.getSliderStyle().Int()) ? addRow("md3SliderThickness") : -1;
        navBarStyleRow = addRow("navBarStyle");

        // Material Design 3 — сворачиваемая группа, как у exteraGram
        md3GroupRow = addRow("md3Styles");
        if (md3Expanded) {
            md3LoadingRow = addRow("md3Loading");
            md3SliderRow = addRow("md3Slider");
            md3ChatHeaderRow = addRow("md3ChatHeader");
            md3NavBarRow = addRow("md3NavBar");
            md3ListItemsRow = addRow("md3ListItems");
            md3ProfileActionsRow = addRow("md3ProfileActions");
            md3PlayerRow = addRow("md3Player", "playerSettings");
            md3MiniPlayerRow = addRow("md3MiniPlayer");
            mediaGroupCarouselRow = addRow("mediaGroupCarousel");
        } else {
            md3LoadingRow = md3SliderRow = md3ChatHeaderRow = md3NavBarRow = md3ListItemsRow = md3ProfileActionsRow = -1;
            md3PlayerRow = md3MiniPlayerRow = mediaGroupCarouselRow = -1;
        }
        iosGroupRow = addRow("iosStyles");
        if (iosExpanded) {
            iosNavBarRow = addRow("iosNavBar");
            iosChatHeaderRow = addRow("iosChatHeader");
        } else {
            iosNavBarRow = iosChatHeaderRow = -1;
        }
        gooeyAvatarRow = addRow("gooeyAvatar");
        customThemesRow = addRow("customThemes");
        monetContrastRow = addRow("monetContrast");
        appearanceDividerRow = addRow();

        // QR-код (отдельная секция)
        qrHeaderRow = addRow("qrHeader");
        md3QrShareRow = addRow("md3QrShare");
        freeQrPremiumRow = addRow("freeQrPremium");
        md3QrCodeRow = addRow("md3QrCode");
        md3QrTopRightShapeRow = AppearanceConfig.md3QrCode() ? addRow("md3QrTopRightShape") : -1;
        md3QrBottomLeftShapeRow = AppearanceConfig.md3QrCode() ? addRow("md3QrBottomLeftShape") : -1;
        qrDividerRow = addRow();

        sectionsHeaderRow = addRow("sectionsHeader");
        sectionRadiusRow = addRow("sectionRadius");
        separateHeadersRow = addRow("separateHeaders");
        dividerStyleRow = addRow("dividerStyle");
        sectionsDividerRow = addRow();

        blurHeaderRow = addRow("blurHeader");
        liquidGlassRow = addRow("liquidGlass");
        headerBlurStyleRow = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ? addRow("headerBlurStyle") : -1;
        glassOutlineRow = addRow("glassOutline");
        glassMessageMenuRow = addRow("glassMessageMenu");
        glassMessagesRow = addRow("glassMessages");
        boolean glassMessagesOn = AppearanceConfig.glassMessages.Bool() || app.exteraless.glass.LiquidGlassConfig.glassMessages;
        if (glassMessagesOn && SharedConfig.chatBlurEnabled()
                && !app.exteraless.glass.LiquidGlassConfig.isLiquidGlassEnabled()) {
            glassMessagesTuningGroupRow = addRow("glassMessagesTuning");
            if (glassMessagesTuningExpanded) {
                glassMessagesOpacityRow = addRow("glassMessagesOpacity");
                glassMessagesRefractionRow = addRow("glassMessagesRefraction");
                glassMessagesStrokeRow = addRow("glassMessagesStroke");
            } else {
                glassMessagesOpacityRow = -1;
                glassMessagesRefractionRow = -1;
                glassMessagesStrokeRow = -1;
            }
        } else {
            glassMessagesTuningGroupRow = -1;
            glassMessagesOpacityRow = -1;
            glassMessagesRefractionRow = -1;
            glassMessagesStrokeRow = -1;
        }
        customBubbleBgRow = addRow("customBubbleBg");
        chat3dScrollRow = addRow("chat3dScroll");
        if (AppearanceConfig.chat3dScroll.Bool()) {
            chat3dScrollIntensityRow = addRow("chat3dScrollIntensity");
            chat3dScrollSizeRow = addRow("chat3dScrollSize");
        } else {
            chat3dScrollIntensityRow = -1;
            chat3dScrollSizeRow = -1;
        }
        forceBlurRow = addRow("forceBlur");
        disableAvatarBlurRow = addRow("disableAvatarBlur");
        blurDividerRow = addRow();

        hidingHeaderRow = addRow("hidingHeader");
        hideAiGroupRow = addRow("hideAi");
        if (hideAiExpanded) {
            hideAiEditorRow = addRow("hideAiEditor");
            hideAiSummaryRow = addRow("hideAiSummary");
            hideAiIvRow = addRow("hideAiIv");
        } else {
            hideAiEditorRow = hideAiSummaryRow = hideAiIvRow = -1;
        }
        hideSettingsGroupRow = addRow("hideSettingsSections", "HidePremiumSection", "HideHelpSection", "hideAccountsSection");
        if (hideSettingsExpanded) {
            hideAccountsSectionRow = addRow("hideAccountsSection", "OEAppearanceHideSettingsAccounts");
            hidePremiumSectionRow = addRow("hidePremiumSection", "HidePremiumSection");
            hideHelpSectionRow = addRow("hideHelpSection", "HideHelpSection");
        } else {
            hideAccountsSectionRow = hidePremiumSectionRow = hideHelpSectionRow = -1;
        }
        hidingDividerRow = addRow();

    }

    @Override
    public ArrayList<org.telegram.ui.ActionBar.ThemeDescription> getThemeDescriptions() {
        ArrayList<org.telegram.ui.ActionBar.ThemeDescription> descriptions = super.getThemeDescriptions();
        org.telegram.ui.ActionBar.ThemeDescription.ThemeDescriptionDelegate delegate = () -> {
            if (avatarCornersPreviewCell != null) {
                avatarCornersPreviewCell.updateColors();
            }
            if (chatListPreviewCell != null) {
                chatListPreviewCell.invalidate();
            }
            if (foldersPreviewCell != null) {
                foldersPreviewCell.invalidate();
            }
            if (controlsPreviewCell != null) {
                controlsPreviewCell.updateColors();
            }
            if (listView != null) {
                for (int i = 0; i < listView.getChildCount(); i++) {
                    View child = listView.getChildAt(i);
                    if (child instanceof AvatarCornersPreviewCell) {
                        ((AvatarCornersPreviewCell) child).updateColors();
                    } else if (child instanceof AvatarCornersSeekBar) {
                        ((AvatarCornersSeekBar) child).updateColors();
                    } else if (child instanceof ControlsPreviewCell) {
                        ((ControlsPreviewCell) child).updateColors();
                    }
                }
            }
        };
        descriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{org.telegram.ui.Cells.TextCheckCell2.class}, new String[]{"textView"}, null, null, delegate, Theme.key_windowBackgroundWhiteBlackText));
        descriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{org.telegram.ui.Cells.CheckBoxCell.class}, new String[]{"textView"}, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        descriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{AvatarCornersPreviewCell.class}, null, null, delegate, Theme.key_windowBackgroundWhite));
        descriptions.add(new org.telegram.ui.ActionBar.ThemeDescription(listView, 0, new Class[]{AvatarCornersSeekBar.class}, null, null, delegate, Theme.key_windowBackgroundWhiteBlueHeader));
        return descriptions;
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OEAppearanceTitle);
    }

    @Override
    public int getSearchGuid() {
        return 21000;
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.msg_theme;
    }

    @Override
    public String getSearchPrefix() {
        return "OEAppearance";
    }

    @Override
    protected String getKey() {
        return "exteraless_appearance";
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new ListAdapter(context);
    }

    /**
     * Пересобрать список строк. Нужен там, где меняется их состав: базовый класс
     * зовёт updateRows() только в onFragmentCreate, поэтому одного
     * notifyDataSetChanged недостаточно.
     */
    private void rebuildRowsAndNotify() {
        updateRows();
        if (listAdapter != null) {
            listAdapter.notifyDataSetChanged();
        }
    }

    private void rebuildAll() {
        if (parentLayout != null) {
            parentLayout.rebuildAllFragmentViews(false, false);
        }
    }

    /**
     * Пересобрать чужие экраны и обновить этот.
     *
     * rebuildAllFragmentViews(false, ...) намеренно пропускает последний фрагмент
     * стека — то есть ровно тот, который открыт. Свои строки поэтому обновляем
     * сами: галочки внутри группы и счётчик «N/5» ставятся при привязке, а стиль
     * переключателей и слайдеров читается при отрисовке.
     */
    private void rebuildAllAndSelf(View clicked, boolean checked) {
        if (clicked instanceof org.telegram.ui.Cells.CheckBoxCell) {
            ((org.telegram.ui.Cells.CheckBoxCell) clicked).setChecked(checked, true);
        }
        if (listAdapter != null && md3GroupRow >= 0) {
            listAdapter.notifyItemChanged(md3GroupRow);
        }
        if (listAdapter != null && iosGroupRow >= 0) {
            listAdapter.notifyItemChanged(iosGroupRow);
        }
        if (listView != null) {
            for (int i = 0; i < listView.getChildCount(); i++) {
                listView.getChildAt(i).invalidate();
            }
        }
        rebuildAll();
    }

    private void showRestartHint() {
        if (getParentActivity() == null) {
            return;
        }
        BulletinFactory.of(this)
                .createSimpleBulletin(R.raw.info, getString(R.string.OEAppearanceNeedRestart),
                        getString(R.string.OEAppearanceRestartNow),
                        () -> {
                            Activity activity = getParentActivity();
                            if (activity != null) {
                                AppRestartHelper.triggerRebirth(activity,
                                        new Intent(activity, LaunchActivity.class));
                            }
                        })
                .show();
    }

    private void showSelector(int position, String title, CharSequence[] items, ConfigItem item, Runnable after) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(title);
        builder.setItems(items, (dialog, which) -> {
            item.setConfigInt(which);
            if (listAdapter != null) {
                listAdapter.notifyItemChanged(position);
            }
            if (after != null) {
                after.run();
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private CharSequence[] titleTextOptions() {
        return new CharSequence[]{
                getString(R.string.OEAppearanceTitleTextApp),
                getString(R.string.OEAppearanceTitleTextUsername),
                getString(R.string.OEAppearanceTitleTextName),
                getString(R.string.FilterChats),
                getString(R.string.OEAppearanceTitleTextCustom)
        };
    }

    private void showTitleTextSelector(Runnable onChanged) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.OEAppearanceTitleText));
        builder.setItems(titleTextOptions(), (dialog, which) -> {
            if (which == AppearanceConfig.TITLE_TEXT_CUSTOM) {
                showCustomTitleDialog(onChanged);
            } else {
                setTitleText(which, onChanged);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private void setTitleText(int value, Runnable onChanged) {
        AppearanceConfig.titleText.setConfigInt(value);
        if (listAdapter != null) {
            listAdapter.notifyItemChanged(titleTextRow);
        }
        onChanged.run();
    }

    private void showCustomTitleDialog(Runnable onChanged) {
        Context context = getParentActivity();
        if (context == null) {
            return;
        }
        ConfigItem customTitle = NaConfig.INSTANCE.getCustomTitle();

        EditTextBoldCursor editText = new EditTextBoldCursor(context);
        editText.lineYFix = true;
        editText.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
        if (!customTitle.defaultValue.equals(customTitle.String())) {
            editText.setText(customTitle.String());
        }
        editText.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
        editText.setHintColor(getThemedColor(Theme.key_groupcreate_hintText));
        editText.setHintText(getString(R.string.OEAppearanceTitleTextApp));
        editText.setFocusable(true);
        editText.setSingleLine(true);
        editText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        editText.setBackground(null);
        editText.setLineColors(getThemedColor(Theme.key_windowBackgroundWhiteInputField),
                getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated),
                getThemedColor(Theme.key_text_RedRegular));
        editText.setCursorColor(getThemedColor(Theme.key_windowBackgroundWhiteInputFieldActivated));
        editText.setPadding(0, AndroidUtilities.dp(6), 0, AndroidUtilities.dp(6));

        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);
        container.addView(editText, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT,
                LayoutHelper.WRAP_CONTENT, 24f, 0f, 24f, 10f));

        AlertDialog.Builder builder = new AlertDialog.Builder(context);
        builder.setTitle(getString(R.string.OEAppearanceTitleText));
        builder.makeCustomMaxHeight();
        builder.setView(container);
        builder.setWidth(AndroidUtilities.dp(292));
        builder.setPositiveButton(getString(R.string.Done), (dialog, which) -> {
            String value = editText.getText() == null ? "" : editText.getText().toString().trim();
            if (TextUtils.isEmpty(value)) {
                customTitle.setConfigString((String) customTitle.defaultValue);
                setTitleText(0, onChanged);
            } else {
                customTitle.setConfigString(value);
                setTitleText(AppearanceConfig.TITLE_TEXT_CUSTOM, onChanged);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);

        AlertDialog dialog = builder.create();
        dialog.setOnShowListener(d -> {
            editText.requestFocus();
            editText.setSelection(editText.length());
            AndroidUtilities.showKeyboard(editText);
        });
        showDialog(dialog, d -> AndroidUtilities.hideKeyboard(editText));
    }

    /**
     * Порядок пунктов «Folder Title» — «Names with Icons», «Names only», «Icons only»;
     * у NekoConfig.tabsTitleType значения 0 TEXT, 1 ICON, 2 MIX.
     * Массив переводит индекс диалога в значение конфига.
     */
    private static final int[] TAB_TITLE_ORDER = {2, 0, 1};

    private CharSequence[] tabTitleOptions() {
        return new CharSequence[]{
                getString(R.string.OEAppearanceTabTitleStyleTextWithIcons),
                getString(R.string.OEAppearanceTabTitleStyleTextOnly),
                getString(R.string.OEAppearanceTabTitleStyleIconsOnly)
        };
    }

    /** Значение конфига -> индекс в {@link #tabTitleOptions()}. */
    private static int tabTitleIndex(int configValue) {
        for (int i = 0; i < TAB_TITLE_ORDER.length; i++) {
            if (TAB_TITLE_ORDER[i] == configValue) {
                return i;
            }
        }
        return 0;
    }

    private void onDividerStyleChanged() {
        // 0 — скрыт, 1 — линия, 2 — сегменты. Скрытый привязываем к реальному NaConfig.hideDividers,
        // чтобы не разъезжался экран NekoGeneralSettingsActivity.
        NaConfig.INSTANCE.getHideDividers().setConfigBool(AppearanceConfig.dividerStyle.Int() == 0);
        // Theme.getColor читает закешированное значение — сбросить кэш обязательно.
        AppearanceConfig.invalidateDividerStyle();
        // «Сегменты» рисуются раздельными карточками, и заголовок обязан быть своей карточкой,
        // иначе секция склеивается — настройка дожимается принудительно.
        if (AppearanceConfig.dividerStyle.Int() == AppearanceConfig.DIVIDER_SEGMENTS
                && !AppearanceConfig.separateHeaders.Bool()) {
            AppearanceConfig.separateHeaders.setConfigBool(true);
        }
        if (listAdapter != null) {
            listAdapter.notifyItemChanged(separateHeadersRow);
        }
        // Цвет разделителя лежит в общей теме,
        // без applyCommonTheme новые значения не подхватят уже созданные ячейки.
        Theme.applyCommonTheme();
        if (listView != null) {
            listView.invalidate();
            listView.invalidateItemDecorations();
        }
        invalidatePreviews();
        rebuildAll();
    }

    /**
     * Новый радиус надо занести в декоратор
     * списка и перерисовать его, иначе на текущем экране ничего не меняется.
     */
    private void onSectionRadiusChanged(int value) {
        AppearanceConfig.sectionRadius.setConfigInt(value);
        if (listView != null) {
            listView.setSections(AndroidUtilities.dp(12), AndroidUtilities.dp(value), true);
            listView.invalidate();
            listView.invalidateItemDecorations();
        }
        AndroidUtilities.cancelRunOnUIThread(sectionRadiusRebuild);
        AndroidUtilities.runOnUIThread(sectionRadiusRebuild, 350);
    }

    private void onChat3dAngleChanged(int value) {
        AppearanceConfig.chat3dScrollAngle.setConfigInt(value);
        if (listView != null) {
            listView.update3dScroll();
        }
    }

    private void onChat3dSizeChanged(int value) {
        AppearanceConfig.chat3dScrollSize.setConfigInt(value);
        if (listView != null) {
            listView.update3dScroll();
        }
    }

    private void onGlassMessagesOpacityChanged(int value) {
        AppearanceConfig.glassMessagesOpacity.setConfigInt(value);
    }

    private void onGlassMessagesRefractionChanged(int value) {
        AppearanceConfig.glassMessagesRefraction.setConfigInt(value);
    }

    private void onGlassMessagesStrokeChanged(int value) {
        AppearanceConfig.glassMessagesStrokeWidth.setConfigInt(value);
    }

    private void openCustomBubbleBgPicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        try {
            startActivityForResult(intent, PICK_CUSTOM_BUBBLE_BG_REQUEST_CODE);
        } catch (Exception ignored) {
        }
    }

    private void resetCustomBubbleBg() {
        try {
            String prev = AppearanceConfig.customMessageBubbleBg();
            if (!TextUtils.isEmpty(prev)) {
                java.io.File f = new java.io.File(prev);
                if (f.exists()) {
                    f.delete();
                }
            }
        } catch (Throwable ignored) {
        }
        AppearanceConfig.customMessageBubbleBg.setConfigString("");
        org.telegram.ui.Cells.ChatMessageCell.invalidateCustomBubbleBgCache();
        if (listAdapter != null && customBubbleBgRow >= 0) {
            listAdapter.notifyItemChanged(customBubbleBgRow);
        }
        rebuildAll();
    }

    @Override
    public void onActivityResultFragment(int requestCode, int resultCode, Intent data) {
        if (requestCode == PICK_CUSTOM_BUBBLE_BG_REQUEST_CODE) {
            if (resultCode != Activity.RESULT_OK || data == null || data.getData() == null) {
                return;
            }
            android.net.Uri uri = data.getData();
            java.io.File outFile = new java.io.File(ApplicationLoader.getFilesDirFixed(), "custom_message_bubble_bg.jpg");
            try (java.io.InputStream in = ApplicationLoader.applicationContext.getContentResolver().openInputStream(uri)) {
                if (in == null) {
                    return;
                }
                android.graphics.Bitmap bmp = android.graphics.BitmapFactory.decodeStream(in);
                if (bmp == null) {
                    return;
                }
                int maxSide = 1600;
                int bw = bmp.getWidth();
                int bh = bmp.getHeight();
                if (bw > maxSide || bh > maxSide) {
                    float scale = Math.min((float) maxSide / bw, (float) maxSide / bh);
                    int nw = Math.max(1, Math.round(bw * scale));
                    int nh = Math.max(1, Math.round(bh * scale));
                    android.graphics.Bitmap scaled = android.graphics.Bitmap.createScaledBitmap(bmp, nw, nh, true);
                    if (scaled != bmp) {
                        bmp.recycle();
                        bmp = scaled;
                    }
                }
                try (java.io.FileOutputStream out = new java.io.FileOutputStream(outFile)) {
                    bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 92, out);
                }
                bmp.recycle();
                AppearanceConfig.customMessageBubbleBg.setConfigString(outFile.getAbsolutePath());
                org.telegram.ui.Cells.ChatMessageCell.invalidateCustomBubbleBgCache();
                if (listAdapter != null && customBubbleBgRow >= 0) {
                    listAdapter.notifyItemChanged(customBubbleBgRow);
                }
                rebuildAll();
            } catch (Throwable ignored) {
            }
            return;
        }
        super.onActivityResultFragment(requestCode, resultCode, data);
    }

    /** Все живые превью экрана — их надо дёргать на смене темы и стиля разделителя. */
    private void invalidatePreviews() {
        if (avatarCornersPreviewCell != null) avatarCornersPreviewCell.invalidate();
        if (chatListPreviewCell != null) chatListPreviewCell.invalidate();
        if (foldersPreviewCell != null) {
            foldersPreviewCell.invalidate();
            if (app.exteraless.appearance.ChipFoldersController.getInstance().isEnabled()) {
                app.exteraless.appearance.ChipFoldersController.getInstance().refreshPreview(foldersPreviewCell);
            }
        }
        if (controlsPreviewCell != null) {
            controlsPreviewCell.refresh();
        }
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
        if (position == md3AvatarShapesRow) {
            presentFragment(new app.exteraless.appearance.Md3AvatarShapesActivity());
            return;
        } else if (position == iconPacksRow) {
            presentFragment(new IconPacksActivity());
            return;
        } else if (position == appIconRow) {
            presentFragment(new app.exteraless.appicons.AppIconsActivity());
            return;
        } else if (position == emojiSetsRow) {
            presentFragment(new NekoEmojiSettingsActivity());
            return;
        } else if (position == chipFoldersRow) {
            presentFragment(new app.exteraless.appearance.ChipFoldersSettingsActivity());
            return;
        } else if (position == pillStackRow) {
            presentFragment(new PillStackSettingsActivity());
            return;
        } else if (position == playerSettingsRow) {
            presentFragment(new app.exteraless.player.PlayerSettingsActivity());
            return;
        } else if (position == liquidGlassRow) {
            presentFragment(new LiquidGlassSettingsActivity());
            return;
        } else if (position == appNavigationRow) {
            presentFragment(new OpenExteraAppNavigationActivity());
            return;
        } else if (position == fabStudioRow) {
            presentFragment(new app.exteraless.appearance.Md3FabAppearanceActivity());
            return;
        } else if (position == md3GroupRow) {
            md3Expanded = !md3Expanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == glassMessagesTuningGroupRow) {
            glassMessagesTuningExpanded = !glassMessagesTuningExpanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == md3LoadingRow) {
            AppearanceConfig.newLoadingStyle.setConfigBool(!AppearanceConfig.newLoadingStyle.Bool());
            if (controlsPreviewCell != null) {
                controlsPreviewCell.refresh();
            }
            rebuildAllAndSelf(view, AppearanceConfig.newLoadingStyle.Bool());
            return;
        } else if (position == md3SliderRow) {
            NaConfig.INSTANCE.getSliderStyle().setConfigInt(
                    isMd3(NaConfig.INSTANCE.getSliderStyle().Int()) ? 0 : STYLE_MD3);
            if (controlsPreviewCell != null) {
                controlsPreviewCell.refresh();
            }
            rebuildRowsAndNotify();
            if (listView != null && listView.getLayoutManager() != null) {
                android.os.Parcelable state = listView.getLayoutManager().onSaveInstanceState();
                if (parentLayout != null) {
                    parentLayout.rebuildFragments(org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST);
                }
                if (listView != null && listView.getLayoutManager() != null && state != null) {
                    listView.getLayoutManager().onRestoreInstanceState(state);
                }
            } else if (parentLayout != null) {
                parentLayout.rebuildFragments(org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST);
            }
            return;
        } else if (position == md3SwitchRow) {
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle(getString(R.string.OEAppearanceSwitchStyle));
            CharSequence[] options = {
                    "Expressive (M3)",
                    "Material 3",
                    getString(R.string.Default)
            };
            builder.setItems(options, (dialog, which) -> {
                int newStyle = which == 0 ? Switch.SWITCH_STYLE_EXPRESSIVE : (which == 1 ? Switch.SWITCH_STYLE_MD3 : Switch.SWITCH_STYLE_DEFAULT);
                NaConfig.INSTANCE.getSwitchStyle().setConfigInt(newStyle);
                if (controlsPreviewCell != null) {
                    controlsPreviewCell.refresh();
                }
                rebuildRowsAndNotify();
                if (listView != null && listView.getLayoutManager() != null) {
                    android.os.Parcelable state = listView.getLayoutManager().onSaveInstanceState();
                    if (parentLayout != null) {
                        parentLayout.rebuildFragments(org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST);
                    }
                    if (listView != null && listView.getLayoutManager() != null && state != null) {
                        listView.getLayoutManager().onRestoreInstanceState(state);
                    }
                } else if (parentLayout != null) {
                    parentLayout.rebuildFragments(org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST);
                }
            });
            showDialog(builder.create());
            return;
        } else if (position == monetContrastRow) {
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle(getString(R.string.OEAppearanceMonetContrast));
            CharSequence[] options = {
                    getString(R.string.OEAppearanceMonetContrastReduced),
                    getString(R.string.OEAppearanceMonetContrastStandard),
                    getString(R.string.OEAppearanceMonetContrastMedium),
                    getString(R.string.OEAppearanceMonetContrastHigh)
            };
            int[] values = {
                    AppearanceConfig.MONET_CONTRAST_REDUCED,
                    AppearanceConfig.MONET_CONTRAST_STANDARD,
                    AppearanceConfig.MONET_CONTRAST_MEDIUM,
                    AppearanceConfig.MONET_CONTRAST_HIGH
            };
            builder.setItems(options, (d, which) -> {
                if (which < 0 || which >= values.length) return;
                AppearanceConfig.monetContrastLevel.setConfigInt(values[which]);
                if (controlsPreviewCell != null) {
                    controlsPreviewCell.refresh();
                }
                if (listAdapter != null && monetContrastRow >= 0) {
                    listAdapter.notifyItemChanged(monetContrastRow);
                }
                if (parentLayout != null) {
                    parentLayout.rebuildFragments(org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST);
                }
            });
            showDialog(builder.create());
            return;
        } else if (position == navBarStyleRow) {
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle(getString(R.string.OEAppearanceNavBarStyle));
            CharSequence[] options = {
                    getString(R.string.Default),
                    "Material 3",
                    "M3 Expressive"
            };
            builder.setItems(options, (dialog, which) -> {
                restoreExpressiveNavBar = false;
                if (which == 2) {
                    MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_EXPRESSIVE);
                    AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
                    AppearanceConfig.iosNavigationBarStyle.setConfigBool(false);
                } else if (which == 1) {
                    AppearanceConfig.newNavigationBarStyle.setConfigBool(true);
                    AppearanceConfig.iosNavigationBarStyle.setConfigBool(false);
                    if (MainTabsLayout.isBottomNavigationHidden()) {
                        MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_SHOW);
                    } else {
                        leaveFloatingBottomNavigation();
                    }
                } else {
                    AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
                    AppearanceConfig.iosNavigationBarStyle.setConfigBool(false);
                    if (MainTabsLayout.isBottomNavigationHidden()) {
                        MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_SHOW);
                    } else {
                        leaveFloatingBottomNavigation();
                    }
                }
                rebuildAll();
                rebuildRowsAndNotify();
                if (parentLayout != null) {
                    parentLayout.rebuildAllFragmentViews(false, false);
                }
            });
            showDialog(builder.create());
            return;
        } else if (position == md3ChatHeaderRow) {
            AppearanceConfig.newChatHeaderStyle.setConfigBool(!AppearanceConfig.newChatHeaderStyle.Bool());
            rebuildAllAndSelf(view, AppearanceConfig.newChatHeaderStyle.Bool());
            return;
        } else if (position == md3NavBarRow) {
            boolean currentlyEnabled = isMd3NavBarEnabled();
            if (currentlyEnabled) {
                if (MainTabsLayout.isBottomNavigationExpressive()) {
                    restoreExpressiveNavBar = true;
                    MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_SHOW);
                }
                AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
            } else {
                AppearanceConfig.iosNavigationBarStyle.setConfigBool(false);
                if (restoreExpressiveNavBar) {
                    MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_EXPRESSIVE);
                    AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
                    restoreExpressiveNavBar = false;
                } else {
                    AppearanceConfig.newNavigationBarStyle.setConfigBool(true);
                    leaveFloatingOnlyBottomNavigation();
                }
            }
            if (listAdapter != null && navBarStyleRow >= 0) {
                listAdapter.notifyItemChanged(navBarStyleRow);
            }
            if (listAdapter != null && md3NavBarRow >= 0) {
                listAdapter.notifyItemChanged(md3NavBarRow);
            }
            rebuildAllAndSelf(view, !currentlyEnabled);
            return;
        } else if (position == md3PlayerRow) {
            AppearanceConfig.md3Player.setConfigBool(!AppearanceConfig.md3Player.Bool());
            rebuildAllAndSelf(view, AppearanceConfig.md3Player.Bool());
            return;
        } else if (position == md3ListItemsRow) {
            AppearanceConfig.m3ListItems.setConfigBool(!AppearanceConfig.m3ListItems.Bool());
            if (view instanceof org.telegram.ui.Cells.CheckBoxCell) {
                ((org.telegram.ui.Cells.CheckBoxCell) view).setChecked(AppearanceConfig.m3ListItems.Bool(), true);
            }
            if (listAdapter != null && md3GroupRow >= 0) {
                listAdapter.notifyItemChanged(md3GroupRow);
            }
            onM3ListItemsChanged();
            rebuildAllAndSelf(view, AppearanceConfig.m3ListItems.Bool());
            return;
        } else if (position == md3ProfileActionsRow) {
            AppearanceConfig.newProfileActionsStyle.setConfigBool(!AppearanceConfig.newProfileActionsStyle.Bool());
            if (listAdapter != null && md3GroupRow >= 0) {
                listAdapter.notifyItemChanged(md3GroupRow);
            }
            rebuildAllAndSelf(view, AppearanceConfig.newProfileActionsStyle.Bool());
            return;
        } else if (position == md3MiniPlayerRow) {
            AppearanceConfig.md3MiniPlayer.setConfigBool(!AppearanceConfig.md3MiniPlayer.Bool());
            rebuildAllAndSelf(view, AppearanceConfig.md3MiniPlayer.Bool());
            return;
        } else if (position == mediaGroupCarouselRow) {
            AppearanceConfig.mediaGroupCarousel.setConfigBool(!AppearanceConfig.mediaGroupCarousel.Bool());
            rebuildAllAndSelf(view, AppearanceConfig.mediaGroupCarousel.Bool());
            return;
        } else if (position == qrHeaderRow) {
            return;
        } else if (position == md3QrShareRow) {
            boolean enabled = AppearanceConfig.md3QrShare.toggleConfigBool();
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(enabled);
            }
            rebuildAll();
            return;
        } else if (position == freeQrPremiumRow) {
            boolean enabled = AppearanceConfig.freeQrPremium.toggleConfigBool();
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(enabled);
            }
            rebuildAll();
            return;
        } else if (position == md3QrCodeRow) {
            boolean enabled = AppearanceConfig.md3QrCode.toggleConfigBool();
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(enabled);
            }
            rebuildRowsAndNotify();
            rebuildAll();
            return;
        } else if (position == md3QrTopRightShapeRow) {
            LocaleController.LocaleInfo locale = LocaleController.getInstance().getCurrentLocaleInfo();
            boolean isRu = locale != null && locale.shortName != null && locale.shortName.toLowerCase().startsWith("ru");
            CharSequence[] shapeNames = isRu ? Md3AvatarShapesActivity.SHAPE_NAMES_RU : Md3AvatarShapes.SHAPE_NAMES;
            showSelector(position, getString(R.string.OEAppearanceMd3QrTopRightShape), shapeNames, AppearanceConfig.md3QrTopRightShape, null);
            return;
        } else if (position == md3QrBottomLeftShapeRow) {
            LocaleController.LocaleInfo locale = LocaleController.getInstance().getCurrentLocaleInfo();
            boolean isRu = locale != null && locale.shortName != null && locale.shortName.toLowerCase().startsWith("ru");
            CharSequence[] shapeNames = isRu ? Md3AvatarShapesActivity.SHAPE_NAMES_RU : Md3AvatarShapes.SHAPE_NAMES;
            showSelector(position, getString(R.string.OEAppearanceMd3QrBottomLeftShape), shapeNames, AppearanceConfig.md3QrBottomLeftShape, null);
            return;
        } else if (position == iosGroupRow) {
            iosExpanded = !iosExpanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == iosNavBarRow) {
            boolean enable = !AppearanceConfig.iosNavigationBarStyle.Bool();
            AppearanceConfig.iosNavigationBarStyle.setConfigBool(enable);
            if (enable) {
                AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
                if (MainTabsLayout.isBottomNavigationExpressive()) {
                    restoreExpressiveNavBar = false;
                    MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_SHOW);
                }
            }
            if (listAdapter != null && navBarStyleRow >= 0) {
                listAdapter.notifyItemChanged(navBarStyleRow);
            }
            if (listAdapter != null && md3NavBarRow >= 0) {
                listAdapter.notifyItemChanged(md3NavBarRow);
            }
            rebuildAllAndSelf(view, enable);
            return;
        } else if (position == iosChatHeaderRow) {
            AppearanceConfig.iosChatHeader.setConfigBool(!AppearanceConfig.iosChatHeader.Bool());
            if (view instanceof org.telegram.ui.Cells.CheckBoxCell) {
                ((org.telegram.ui.Cells.CheckBoxCell) view).setChecked(AppearanceConfig.iosChatHeader.Bool(), true);
            }
            if (listAdapter != null && iosGroupRow >= 0) {
                listAdapter.notifyItemChanged(iosGroupRow);
            }
            rebuildAllAndSelf(view, AppearanceConfig.iosChatHeader.Bool());
            return;

        } else if (position == hideAiGroupRow) {
            hideAiExpanded = !hideAiExpanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == hideAiEditorRow) {
            toggleHideAi(view, AppearanceConfig.hideAiEditor);
            return;
        } else if (position == hideAiSummaryRow) {
            toggleHideAi(view, AppearanceConfig.hideMessageSummary);
            return;
        } else if (position == hideAiIvRow) {
            toggleHideAi(view, AppearanceConfig.hideIvSummary);
            return;
        } else if (position == hideSettingsGroupRow) {
            hideSettingsExpanded = !hideSettingsExpanded;
            rebuildRowsAndNotify();
            return;
        } else if (position == hideAccountsSectionRow) {
            boolean next = !AppearanceConfig.hideSettingsAccounts();
            AppearanceConfig.hideSettingsAccounts.setConfigBool(next);
            if (view instanceof org.telegram.ui.Cells.CheckBoxCell) {
                ((org.telegram.ui.Cells.CheckBoxCell) view).setChecked(next, true);
            }
            if (listAdapter != null && hideSettingsGroupRow >= 0) {
                listAdapter.notifyItemChanged(hideSettingsGroupRow);
            }
            rebuildAll();
            return;
        } else if (position == hidePremiumSectionRow) {
            toggleHideSettingsSection(view, NaConfig.INSTANCE.getHidePremiumSection());
            return;
        } else if (position == hideHelpSectionRow) {
            toggleHideSettingsSection(view, NaConfig.INSTANCE.getHideHelpSection());
            return;
        } else if (position == hideStoriesRow) {
            showStoriesSelector(position);
            return;
        } else if (position == dividerStyleRow) {
            showSelector(position, getString(R.string.OEAppearanceDividerStyle), new CharSequence[]{
                    getString(R.string.OEAppearanceDividerHidden),
                    getString(R.string.OEAppearanceDividerLine),
                    getString(R.string.OEAppearanceDividerSegments)
            }, AppearanceConfig.dividerStyle, this::onDividerStyleChanged);
            return;
        } else if (position == headerBlurStyleRow) {
            showHeaderBlurStyleSelector(position);
            return;
        } else if (position == glassOutlineRow) {
            showSelector(position, getString(R.string.OEAppearanceGlassOutline), new CharSequence[]{
                    getString(R.string.OEAppearanceGlassOutlineGlare),
                    getString(R.string.OEAppearanceGlassOutlineSolid),
                    getString(R.string.OEAppearanceGlassOutlineHidden)
            }, AppearanceConfig.glassOutlineStyle, null);
            return;
        } else if (position == glassMessagesRow) {
            if (!SharedConfig.chatBlurEnabled()) {
                AndroidUtilities.shakeViewSpring(view, -4f);
                if (getParentActivity() != null) {
                    BulletinFactory.of(this)
                            .createSimpleBulletin(R.raw.info,
                                    getString(R.string.OEAppearanceGlassMessageMenuBlurOff),
                                    getString(R.string.Enable),
                                    () -> {
                                        SharedConfig.toggleChatBlur();
                                        rebuildRowsAndNotify();
                                        rebuildAll();
                                    })
                            .show();
                }
                return;
            }
            boolean enabled = !(AppearanceConfig.glassMessages.Bool() || app.exteraless.glass.LiquidGlassConfig.glassMessages);
            AppearanceConfig.glassMessages.setConfigBool(enabled);
            app.exteraless.glass.LiquidGlassConfig.putBoolean("glassMessages", enabled);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(enabled);
            }
            rebuildRowsAndNotify();
            rebuildAll();
            return;
        } else if (position == glassMessagesOpacityRow || position == glassMessagesRefractionRow || position == glassMessagesStrokeRow) {
            return;
        } else if (position == customBubbleBgRow) {
            if (AppearanceConfig.hasCustomMessageBubbleBg()) {
                if (getParentActivity() == null) {
                    return;
                }
                AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
                builder.setTitle(getString(R.string.OEAppearanceCustomBubbleBg));
                builder.setItems(new CharSequence[]{
                        getString(R.string.OEAppearanceCustomBubbleBgChoose),
                        getString(R.string.OEAppearanceCustomBubbleBgReset)
                }, (dialog, which) -> {
                    if (which == 0) {
                        openCustomBubbleBgPicker();
                    } else if (which == 1) {
                        resetCustomBubbleBg();
                    }
                });
                builder.setNegativeButton(getString(R.string.Cancel), null);
                showDialog(builder.create());
            } else {
                openCustomBubbleBgPicker();
            }
            return;
        } else if (position == chat3dScrollRow) {
            boolean enabled = AppearanceConfig.chat3dScroll.toggleConfigBool();
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(enabled);
            }
            int prevIntensity = chat3dScrollIntensityRow;
            int prevSize = chat3dScrollSizeRow;
            updateRows();
            if (listAdapter != null) {
                if (prevIntensity == -1 && chat3dScrollIntensityRow != -1) {
                    listAdapter.notifyItemRangeInserted(chat3dScrollIntensityRow, chat3dScrollSizeRow != -1 ? 2 : 1);
                } else if (prevIntensity != -1 && chat3dScrollIntensityRow == -1) {
                    listAdapter.notifyItemRangeRemoved(prevIntensity, prevSize != -1 ? 2 : 1);
                }
            }
            if (listView != null) {
                listView.update3dScroll();
            }
            return;
        } else if (position == chat3dScrollIntensityRow || position == chat3dScrollSizeRow) {
            return;
        } else if (position == tabTitleStyleRow) {
            if (getParentActivity() == null) {
                return;
            }
            // Порядок пунктов диалога свой, значения NekoConfig.tabsTitleType тоже
            // (0 TEXT, 1 ICON, 2 MIX),
            // поэтому индекс диалога отображается через TAB_TITLE_ORDER.
            AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
            builder.setTitle(getString(R.string.OEAppearanceTabTitleStyle));
            builder.setItems(tabTitleOptions(), (dialog, which) -> {
                NekoConfig.tabsTitleType.setConfigInt(TAB_TITLE_ORDER[clamp(which, TAB_TITLE_ORDER.length)]);
                if (listAdapter != null) {
                    listAdapter.notifyItemChanged(position);
                }
                if (foldersPreviewCell != null) {
                    foldersPreviewCell.updateTabTitle(true);
                    foldersPreviewCell.updateTabIcons(true);
                }
                getNotificationCenter().postNotificationName(NotificationCenter.dialogFiltersUpdated);
            });
            builder.setNegativeButton(getString(R.string.Cancel), null);
            showDialog(builder.create());
            return;
        } else if (position == tabCounterRow) {
            showSelector(position, getString(R.string.OEAppearanceTabCounter), new CharSequence[]{
                    getString(R.string.OEAppearanceTabCounterAll),
                    getString(R.string.OEAppearanceTabCounterUnmuted),
                    getString(R.string.OEAppearanceTabCounterOff)
            }, NaConfig.INSTANCE.getIgnoreUnreadCount(), () -> {
                if (foldersPreviewCell != null) {
                    foldersPreviewCell.updateTabCounter(true);
                }
                showRestartHint();
            });
            return;
        } else if (position == centerTitleRow) {
            // Обычный переключатель, а не селектор из четырёх пунктов:
            // центровка либо есть, либо нет.
            AppearanceConfig.setCenterTitle(!AppearanceConfig.centerTitle());
            if (view instanceof org.telegram.ui.Cells.TextCheckCell) {
                ((org.telegram.ui.Cells.TextCheckCell) view)
                        .setChecked(AppearanceConfig.INSTANCE.centerTitle());
            }
            if (chatListPreviewCell != null) {
                chatListPreviewCell.updateCentered(true);
            }
            rebuildAll();
            return;
        } else if (position == titleTextRow) {
            Runnable onTitleTextChanged = () -> {
                if (chatListPreviewCell != null) {
                    chatListPreviewCell.updateTitle(true);
                    // Эмодзи-статус стоит вплотную к заголовку, и его позиция зависит от длины
                    // текста.
                    chatListPreviewCell.updateStatus(true);
                }
                getNotificationCenter().postNotificationName(
                        NotificationCenter.currentUserPremiumStatusChanged);
                // Сам заголовок списка чатов ставится один раз в DialogsActivity.createView
                // (:3645), по уведомлению он не переустанавливается — нужна пересборка вьюх.
                rebuildAll();
            };
            showTitleTextSelector(onTitleTextChanged);
            return;
        } else if (position == hideActionBarStatusRow) {
            boolean hidden = AppearanceConfig.hideActionBarStatus.toggleConfigBool();
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(hidden);
            }
            if (chatListPreviewCell != null) {
                chatListPreviewCell.updateStatus(true);
            }
            rebuildAll();
            return;
        } else if (position == forceSnowRow) {
            boolean enabled = NekoConfig.actionBarDecoration.Int() != 1;
            NekoConfig.actionBarDecoration.setConfigInt(enabled ? 1 : 0);
            NaConfig.INSTANCE.getChatDecoration().setConfigInt(enabled ? 1 : 0);
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(enabled);
            }
            rebuildAll();
            return;
        } else if (position == forceBlurRow) {
            SharedConfig.toggleChatBlur();
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(SharedConfig.chatBlurEnabled());
            }
            if (actionBar != null) {
                getBaseSimpleGlass().updateActionBarFadeDrawable(actionBar);
            }
            if (listView != null) {
                listView.requestLayout();
            }
            rebuildRowsAndNotify();
            rebuildAll();
            return;
        } else if (position == glassMessageMenuRow) {
            if (!SharedConfig.chatBlurEnabled()) {
                AndroidUtilities.shakeViewSpring(view, -4f);
                if (getParentActivity() != null) {
                    BulletinFactory.of(this)
                            .createSimpleBulletin(R.raw.info,
                                    getString(R.string.OEAppearanceGlassMessageMenuBlurOff),
                                    getString(R.string.Enable),
                                    () -> {
                                        SharedConfig.toggleChatBlur();
                                        rebuildRowsAndNotify();
                                        rebuildAll();
                                    })
                            .show();
                }
                return;
            }
            boolean enabled = AppearanceConfig.glassMessageMenu.toggleConfigBool();
            if (view instanceof TextCheckCell) {
                ((TextCheckCell) view).setChecked(enabled);
            }
            return;
        } else if (position == separateHeadersRow
                && AppearanceConfig.dividerStyle.Int() == AppearanceConfig.DIVIDER_SEGMENTS) {
            // При «Сегментах» строка нарисована выключенной,
            // клик по ней ничего не меняет.
            return;
        }

        ConfigItem item = null;
        boolean rebuild = false;
        boolean restart = false;
        boolean clearTypefaces = false;

        if (position == useSystemFontsRow) {
            item = NekoConfig.typeface;
            restart = true;
            clearTypefaces = true;
        } else if (position == ndotFontHeadersRow) {
            item = AppearanceConfig.ndotFontHeaders;
            restart = true;
            clearTypefaces = true;
        } else if (position == gooeyAvatarRow) {
            item = AppearanceConfig.gooeyAvatarAnimation;
        } else if (position == customThemesRow) {
            item = AppearanceConfig.customThemes;
        } else if (position == md3SwitchExpressiveColorsRow) {
            item = AppearanceConfig.switchExpressiveColors;
            rebuild = true;
        } else if (position == separateHeadersRow) {
            item = AppearanceConfig.separateHeaders;
        } else if (position == disableAvatarBlurRow) {
            item = NaConfig.INSTANCE.getDisableAvatarBlur();
            rebuild = true;
        } else if (position == singleCornerRadiusRow) {
            item = AppearanceConfig.singleCornerRadius;
            rebuild = true;
        } else if (position == hideFloatingButtonRow) {
            item = NaConfig.INSTANCE.getDisableDialogsFloatingButton();
            rebuild = true;
        } else if (position == hideSearchBarRow) {
            item = NaConfig.INSTANCE.getHideDialogsSearchField();
            rebuild = true;
        } else if (position == senderMiniAvatarsRow) {
            item = AppearanceConfig.senderMiniAvatars;
        } else if (position == hideAllChatsRow) {
            item = NekoConfig.hideAllTab;
            rebuild = true;
        }

        if (item == null) {
            return;
        }

        boolean value = item.toggleConfigBool();
        if (clearTypefaces) {
            AndroidUtilities.clearTypefaceCache();
        }
        if (view instanceof TextCheckCell) {
            ((TextCheckCell) view).setChecked(value);
        }
        if (position == hideAllChatsRow) {
            if (foldersPreviewCell != null) {
                foldersPreviewCell.updateAllChatsTabName(true);
            }
            // Вкладки пересобираются по уведомлению,
            // перезапуск не нужен (плюс rebuild ниже пересоздаёт сам список чатов).
            getNotificationCenter().postNotificationName(NotificationCenter.dialogFiltersUpdated);
            getNotificationCenter().postNotificationName(NotificationCenter.mainUserInfoChanged);
        }
        if (rebuild) {
            rebuildAll();
            rebuildRowsAndNotify();
            if (position == md3SwitchExpressiveColorsRow) {
                if (controlsPreviewCell != null) {
                    controlsPreviewCell.refresh();
                }
                if (listView != null) {
                    for (int i = 0; i < listView.getChildCount(); i++) {
                        listView.getChildAt(i).invalidate();
                    }
                }
                if (parentLayout != null) {
                    parentLayout.rebuildFragments(org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST);
                }
            }
        }
        if (restart) {
            showRestartHint();
        }
    }

    private class ListAdapter extends BaseListAdapter {

        public ListAdapter(Context context) {
            super(context);
        }

        @Override
        protected boolean isSectionContent(int viewType) {
            switch (viewType) {
                case TYPE_EXPANDABLE_SWITCH:
                case TYPE_ROUND_CHECK:
                case TYPE_AVATAR_CORNERS:
                case TYPE_CHAT_LIST:
                case TYPE_FOLDERS:
                case TYPE_DETAIL_SETTINGS:
                case TYPE_SECTION_SLIDER:
                case TYPE_3D_SCROLL_SLIDER:
                case TYPE_3D_SCROLL_SIZE_SLIDER:
                case TYPE_GLASS_OPACITY_SLIDER:
                case TYPE_GLASS_REFRACTION_SLIDER:
                case TYPE_GLASS_STROKE_SLIDER:
                case TYPE_SLIDER_THICKNESS:
                case TYPE_SWITCH_SIZE:
                case TYPE_CONTROLS_PREVIEW:
                    return true;
                default:
                    return super.isSectionContent(viewType);
            }
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view;
            switch (viewType) {
                case TYPE_EXPANDABLE_SWITCH:
                    view = new org.telegram.ui.Cells.TextCheckCell2(mContext);
                    break;
                case TYPE_ROUND_CHECK: {
                    // Тип 4 — круглая галочка с отступом под вложенный пункт,
                    // ровно как у exteraGram в UniversalAdapter (view type 35).
                    org.telegram.ui.Cells.CheckBoxCell checkBoxCell =
                            new org.telegram.ui.Cells.CheckBoxCell(mContext, 4, 21, resourcesProvider);
                    checkBoxCell.getCheckBoxRound().setColor(Theme.key_switch2TrackChecked,
                            Theme.key_radioBackground, Theme.key_checkboxCheck);
                    view = checkBoxCell;
                    break;
                }
                case TYPE_AVATAR_CORNERS:
                    avatarCornersPreviewCell = new AvatarCornersPreviewCell(mContext,
                            OpenExteraAppearanceActivity.this::rebuildAll);
                    avatarCornersPreviewCell.setNeedDivider(true);
                    view = avatarCornersPreviewCell;
                    break;
                case TYPE_CHAT_LIST:
                    chatListPreviewCell = new ChatListPreviewCell(mContext);
                    view = chatListPreviewCell;
                    break;
                case TYPE_FOLDERS:
                    foldersPreviewCell = new FoldersPreviewCell(mContext, resourcesProvider);
                    view = foldersPreviewCell;
                    break;
                case TYPE_CONTROLS_PREVIEW:
                    controlsPreviewCell = new ControlsPreviewCell(mContext, resourcesProvider);
                    controlsPreviewCell.setNeedDivider(true);
                    view = controlsPreviewCell;
                    break;
                case TYPE_DETAIL_SETTINGS: {
                    // Базовый класс делает такую же ячейку, но многострочной; exteraGram
                    // (asButtonWithSubtext(..., 64, 60) :456-458) держит ровно 64 dp.
                    TextDetailSettingsCell detailCell = new TextDetailSettingsCell(mContext);
                    detailCell.setMultilineDetail(false);
                    view = detailCell;
                    break;
                }
                case TYPE_SECTION_SLIDER:
                    AvatarCornersSeekBar slider = new AvatarCornersSeekBar(mContext,
                            OpenExteraAppearanceActivity.this::onSectionRadiusChanged,
                            0, AppearanceConfig.AVATAR_CORNERS_MAX,
                            getString(R.string.OEAppearanceSectionRadius),
                            getString(R.string.OEAppearanceSectionRadiusOff),
                            getString(R.string.OEAppearanceSectionRadiusMax));
                    slider.setValueSuffix("dp");
                    slider.setValue(AppearanceConfig.sectionRadius.Int());
                    view = slider;
                    break;
                case TYPE_3D_SCROLL_SLIDER:
                    AvatarCornersSeekBar slider3d = new AvatarCornersSeekBar(mContext,
                            OpenExteraAppearanceActivity.this::onChat3dAngleChanged,
                            AppearanceConfig.CHAT_3D_SCROLL_ANGLE_MIN,
                            AppearanceConfig.CHAT_3D_SCROLL_ANGLE_MAX,
                            getString(R.string.OEAppearanceChat3dScrollAngle),
                            AppearanceConfig.CHAT_3D_SCROLL_ANGLE_MIN + "°",
                            AppearanceConfig.CHAT_3D_SCROLL_ANGLE_MAX + "°");
                    slider3d.setValueSuffix("°");
                    slider3d.setValue(AppearanceConfig.chat3dScrollAngle.Int());
                    view = slider3d;
                    break;
                case TYPE_3D_SCROLL_SIZE_SLIDER:
                    AvatarCornersSeekBar slider3dSize = new AvatarCornersSeekBar(mContext,
                            OpenExteraAppearanceActivity.this::onChat3dSizeChanged,
                            AppearanceConfig.CHAT_3D_SCROLL_SIZE_MIN,
                            AppearanceConfig.CHAT_3D_SCROLL_SIZE_MAX,
                            getString(R.string.OEAppearanceChat3dScrollSize),
                            AppearanceConfig.CHAT_3D_SCROLL_SIZE_MIN + "%",
                            AppearanceConfig.CHAT_3D_SCROLL_SIZE_MAX + "%");
                    slider3dSize.setValueSuffix("%");
                    slider3dSize.setValue(AppearanceConfig.chat3dScrollSize());
                    view = slider3dSize;
                    break;
                case TYPE_GLASS_OPACITY_SLIDER:
                    AvatarCornersSeekBar sliderOpacity = new AvatarCornersSeekBar(mContext,
                            OpenExteraAppearanceActivity.this::onGlassMessagesOpacityChanged,
                            AppearanceConfig.GLASS_MESSAGES_OPACITY_MIN,
                            AppearanceConfig.GLASS_MESSAGES_OPACITY_MAX,
                            getString(R.string.OEAppearanceGlassMessagesOpacity),
                            AppearanceConfig.GLASS_MESSAGES_OPACITY_MIN + "%",
                            AppearanceConfig.GLASS_MESSAGES_OPACITY_MAX + "%");
                    sliderOpacity.setValueSuffix("%");
                    sliderOpacity.setValue(AppearanceConfig.glassMessagesOpacity.Int());
                    view = sliderOpacity;
                    break;
                case TYPE_GLASS_REFRACTION_SLIDER:
                    AvatarCornersSeekBar sliderRefraction = new AvatarCornersSeekBar(mContext,
                            OpenExteraAppearanceActivity.this::onGlassMessagesRefractionChanged,
                            AppearanceConfig.GLASS_MESSAGES_REFRACTION_MIN,
                            AppearanceConfig.GLASS_MESSAGES_REFRACTION_MAX,
                            getString(R.string.OEAppearanceGlassMessagesRefraction),
                            AppearanceConfig.GLASS_MESSAGES_REFRACTION_MIN + "%",
                            AppearanceConfig.GLASS_MESSAGES_REFRACTION_MAX + "%");
                    sliderRefraction.setValueSuffix("%");
                    sliderRefraction.setValue(AppearanceConfig.glassMessagesRefraction.Int());
                    view = sliderRefraction;
                    break;
                case TYPE_GLASS_STROKE_SLIDER:
                    AvatarCornersSeekBar sliderStroke = new AvatarCornersSeekBar(mContext,
                            OpenExteraAppearanceActivity.this::onGlassMessagesStrokeChanged,
                            AppearanceConfig.GLASS_MESSAGES_STROKE_MIN,
                            AppearanceConfig.GLASS_MESSAGES_STROKE_MAX,
                            getString(R.string.OEAppearanceGlassMessagesStroke),
                            getString(R.string.OEAppearanceSectionRadiusOff),
                            "3.0 dp");
                    sliderStroke.setValueScale(0.1f);
                    sliderStroke.setValueSuffix("dp");
                    sliderStroke.setValue(AppearanceConfig.glassMessagesStrokeWidth.Int());
                    view = sliderStroke;
                    break;
                case TYPE_SLIDER_THICKNESS:
                    AvatarCornersSeekBar sliderThickness = new AvatarCornersSeekBar(mContext,
                            val -> {
                                AppearanceConfig.sliderThickness.setConfigInt(val);
                                if (listView != null) {
                                    for (int i = 0; i < listView.getChildCount(); i++) {
                                        View child = listView.getChildAt(i);
                                        if (child instanceof AvatarCornersSeekBar) {
                                            ((AvatarCornersSeekBar) child).seekBarView.invalidate();
                                        }
                                        child.invalidate();
                                    }
                                }
                                if (avatarCornersPreviewCell != null) {
                                    avatarCornersPreviewCell.invalidate();
                                }
                                if (controlsPreviewCell != null) {
                                    controlsPreviewCell.refresh();
                                }
                                if (parentLayout != null) {
                                    parentLayout.rebuildAllFragmentViews(false, false);
                                }
                            },
                            2, 24,
                            getString(R.string.OEAppearanceSliderThickness),
                            "2 dp",
                            "24 dp");
                    sliderThickness.setValueSuffix("dp");
                    sliderThickness.setValue(AppearanceConfig.sliderThickness());
                    view = sliderThickness;
                    break;
                case TYPE_SWITCH_SIZE:
                    AvatarCornersSeekBar sliderSwitchSize = new AvatarCornersSeekBar(mContext,
                            val -> {
                                AppearanceConfig.switchSize.setConfigInt(val);
                                if (controlsPreviewCell != null) {
                                    controlsPreviewCell.refresh();
                                }
                                if (listView != null) {
                                    for (int i = 0; i < listView.getChildCount(); i++) {
                                        invalidateSwitchesRecursive(listView.getChildAt(i));
                                    }
                                }
                                if (parentLayout != null) {
                                    parentLayout.rebuildAllFragmentViews(false, false);
                                }
                            },
                            70, 130,
                            getString(R.string.OEAppearanceSwitchSize),
                            "70%",
                            "130%");
                    sliderSwitchSize.setValueSuffix("%");
                    sliderSwitchSize.setValue(AppearanceConfig.switchSize());
                    view = sliderSwitchSize;
                    break;
                default:
                    return super.onCreateViewHolder(parent, viewType);
            }
            view.setLayoutParams(new RecyclerView.LayoutParams(
                    RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            return new RecyclerListView.Holder(view);
        }

        @Override
        public void onBindViewHolder(RecyclerView.ViewHolder holder, int position, boolean partial) {
            if (holder.itemView instanceof AvatarCornersPreviewCell) {
                ((AvatarCornersPreviewCell) holder.itemView).updateColors();
            } else if (holder.itemView instanceof AvatarCornersSeekBar) {
                ((AvatarCornersSeekBar) holder.itemView).updateColors();
            } else if (holder.itemView instanceof ControlsPreviewCell) {
                ((ControlsPreviewCell) holder.itemView).updateColors();
                ((ControlsPreviewCell) holder.itemView).refresh();
            }
            switch (holder.getItemViewType()) {
                case TYPE_HEADER: {
                    HeaderCell cell = (HeaderCell) holder.itemView;
                    if (position == appearanceHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceGeneral));
                    } else if (position == sectionsHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceSections));
                    } else if (position == blurHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceBlur));
                    } else if (position == chatListHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceChatList));
                    } else if (position == foldersHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceFolders));
                    } else if (position == linksHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceInterface));
                    } else if (position == hidingHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceHiding));
                    } else if (position == qrHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceQrHeader));
                    }
                    break;
                }
                case TYPE_CHECK: {
                    TextCheckCell cell = (TextCheckCell) holder.itemView;
                    // Ячейки переиспользуются, поэтому «включённость» надо возвращать явно:
                    // иначе строка, побывавшая заблокированной, останется полупрозрачной.
                    cell.setEnabled(position != separateHeadersRow
                            || AppearanceConfig.dividerStyle.Int() != AppearanceConfig.DIVIDER_SEGMENTS, null);
                    cell.setCheckBoxIcon((position == glassMessagesRow || position == glassMessageMenuRow) && !SharedConfig.chatBlurEnabled()
                            ? R.drawable.permission_locked : 0);
                    if (position == centerTitleRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceCenterTitle),
                                AppearanceConfig.INSTANCE.centerTitle(), true);
                    } else if (position == useSystemFontsRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceUseSystemFonts), NekoConfig.typeface.Bool(), true);
                    } else if (position == ndotFontHeadersRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceNdotFontHeaders), AppearanceConfig.ndotFontHeaders(), true);
                    } else if (position == gooeyAvatarRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceGooeyAvatar), AppearanceConfig.gooeyAvatarAnimation.Bool(), true);
                    } else if (position == customThemesRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceCustomThemes), AppearanceConfig.customThemes.Bool(), true);
                    } else if (position == md3QrShareRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceMd3QrShare), AppearanceConfig.md3QrShare.Bool(), true);
                    } else if (position == freeQrPremiumRow) {
                        cell.setTextAndValueAndCheck(getString(R.string.OEAppearanceFreeQrPremium), getString(R.string.OEAppearanceFreeQrPremiumDesc), AppearanceConfig.freeQrPremium.Bool(), true, true);
                    } else if (position == md3QrCodeRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceMd3QrCode), AppearanceConfig.md3QrCode.Bool(), md3QrTopRightShapeRow != -1);
                    } else if (position == md3SwitchExpressiveColorsRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceSwitchExpressiveColors), AppearanceConfig.switchExpressiveColors(), true);
                    } else if (position == separateHeadersRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceSeparateHeaders), AppearanceConfig.separateHeaders.Bool(), true);
                    } else if (position == glassMessageMenuRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceGlassMessageMenu), SharedConfig.chatBlurEnabled() && AppearanceConfig.glassMessageMenu.Bool(), true);
                    } else if (position == glassMessagesRow) {
                        boolean gm = AppearanceConfig.glassMessages.Bool() || app.exteraless.glass.LiquidGlassConfig.glassMessages;
                        cell.setTextAndCheck(getString(R.string.OEAppearanceGlassMessages), SharedConfig.chatBlurEnabled() && gm, true);
                    } else if (position == chat3dScrollRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceChat3dScroll), AppearanceConfig.chat3dScroll.Bool(), true);
                    } else if (position == forceBlurRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceForceBlur), SharedConfig.chatBlurEnabled(), true);
                    } else if (position == disableAvatarBlurRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceDisableAvatarBlur), NaConfig.INSTANCE.getDisableAvatarBlur().Bool(), false);
                    } else if (position == singleCornerRadiusRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceSingleCornerRadius), AppearanceConfig.singleCornerRadius.Bool(), false);
                    } else if (position == forceSnowRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceForceSnow), NekoConfig.actionBarDecoration.Int() == 1, true);
                    } else if (position == hideActionBarStatusRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceHideActionBarStatus), AppearanceConfig.hideActionBarStatus.Bool(), true);
                    } else if (position == hideFloatingButtonRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceHideFloatingButton), NaConfig.INSTANCE.getDisableDialogsFloatingButton().Bool(), true);
                    } else if (position == hideSearchBarRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceHideSearchBar), NaConfig.INSTANCE.getHideDialogsSearchField().Bool(), true);
                    } else if (position == senderMiniAvatarsRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceSenderMiniAvatars), AppearanceConfig.senderMiniAvatars.Bool(), false);
                    } else if (position == hideAllChatsRow) {
                        cell.setTextAndCheck(LocaleController.formatString(R.string.OEAppearanceHideAllChats, getString(R.string.FilterAllChats)), NekoConfig.hideAllTab.Bool(), false);
                    }
                    break;
                }
                case TYPE_EXPANDABLE_SWITCH: {
                    org.telegram.ui.Cells.TextCheckCell2 cell =
                            (org.telegram.ui.Cells.TextCheckCell2) holder.itemView;
                    // Иначе выключенная группа горит красным: Switch по умолчанию
                    // идёт в «разрешительных» цветах экрана прав участника.
                    cell.useStandardSwitchColors();
                    if (position == hideAiGroupRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceHideAi),
                                hideAiSelectedCount() > 0, true);
                        cell.setCollapseArrow(hideAiSelectedCount() + "/" + HIDE_AI_COUNT, !hideAiExpanded,
                                OpenExteraAppearanceActivity.this::toggleAllHideAiFromCell);
                        break;
                    }
                    if (position == hideSettingsGroupRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceHideSettingsSections),
                                hideSettingsSelectedCount() > 0, true);
                        cell.setCollapseArrow(hideSettingsSelectedCount() + "/" + HIDE_SETTINGS_COUNT, !hideSettingsExpanded,
                                OpenExteraAppearanceActivity.this::toggleAllHideSettingsSections);
                        break;
                    }
                    if (position == iosGroupRow) {
                        cell.setTextAndCheck(getString(R.string.OEAppearanceIosDesign),
                                iosSelectedCount() > 0, true);
                        cell.setCollapseArrow(iosSelectedCount() + "/" + IOS_STYLE_COUNT, !iosExpanded,
                                OpenExteraAppearanceActivity.this::toggleAllIosStyles);
                        break;
                    }
                    cell.setTextAndCheck(getString(R.string.OEAppearanceMaterialDesign3),
                            md3SelectedCount() > 0, true);
                    // Правая зона (76 dp за разделителем) — сам переключатель, как у exteraGram:
                    // туда уходит клик по мастер-тумблеру. Тело строки сворачивает группу.
                    cell.setCollapseArrow(md3SelectedCount() + "/" + MD3_STYLE_COUNT, !md3Expanded,
                            OpenExteraAppearanceActivity.this::toggleAllMd3StylesFromCell);
                    break;
                }
                case TYPE_ROUND_CHECK: {
                    org.telegram.ui.Cells.CheckBoxCell cell =
                            (org.telegram.ui.Cells.CheckBoxCell) holder.itemView;
                    if (position == md3LoadingRow) {
                        cell.setText(getString(R.string.OEAppearanceNewLoadingStyle), "",
                                AppearanceConfig.newLoadingStyle.Bool(), true, true);
                    } else if (position == md3SliderRow) {
                        cell.setText(getString(R.string.OEAppearanceSliderStyle), "",
                                isMd3(NaConfig.INSTANCE.getSliderStyle().Int()), true, true);
                    } else if (position == md3ChatHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceNewChatHeaderStyle), "",
                                AppearanceConfig.newChatHeaderStyle.Bool(), true, true);
                    } else if (position == md3NavBarRow) {
                        String navValue = MainTabsLayout.isBottomNavigationExpressive() ? "M3 Expressive" : "";
                        cell.setText(getString(R.string.OEAppearanceMd3NavBar), navValue,
                                isMd3NavBarEnabled(), true, true);
                    } else if (position == md3ListItemsRow) {
                        cell.setText(getString(R.string.OEAppearanceM3ListItems), "",
                                AppearanceConfig.m3ListItems.Bool(), true, true);
                    } else if (position == md3ProfileActionsRow) {
                        cell.setText(getString(R.string.OEAppearanceNewProfileActionsStyle), "",
                                AppearanceConfig.newProfileActionsStyle.Bool(), true, true);
                    } else if (position == md3PlayerRow) {
                        cell.setText(getString(R.string.OEAppearanceMd3Player), "",
                                AppearanceConfig.md3Player.Bool(), true, true);
                    } else if (position == md3MiniPlayerRow) {
                        cell.setText(getString(R.string.OEAppearanceMd3MiniPlayer), "",
                                AppearanceConfig.md3MiniPlayer.Bool(), true, true);
                    } else if (position == mediaGroupCarouselRow) {
                        cell.setText(getString(R.string.media_group_carousel), "",
                                AppearanceConfig.mediaGroupCarousel.Bool(), true, true);
                    } else if (position == iosNavBarRow) {
                        cell.setText(getString(R.string.OEAppearanceIosNavigationBarStyle), "",
                                AppearanceConfig.iosNavigationBarStyle.Bool(), true, true);
                    } else if (position == iosChatHeaderRow) {
                        cell.setText(getString(R.string.OEAppearanceIosChatHeader), "",
                                AppearanceConfig.iosChatHeader.Bool(), false, true);

                    } else if (position == hideAiEditorRow) {
                        cell.setText(getString(R.string.OEAppearanceHideAiEditor), "",
                                AppearanceConfig.hideAiEditor.Bool(), true, true);
                    } else if (position == hideAiSummaryRow) {
                        cell.setText(getString(R.string.OEAppearanceHideAiSummary), "",
                                AppearanceConfig.hideMessageSummary.Bool(), true, true);
                    } else if (position == hideAiIvRow) {
                        cell.setText(getString(R.string.OEAppearanceHideAiIv), "",
                                AppearanceConfig.hideIvSummary.Bool(), false, true);
                    } else if (position == hideAccountsSectionRow) {
                        cell.setText(getString(R.string.OEAppearanceHideSettingsAccounts), "",
                                AppearanceConfig.hideSettingsAccounts(), true, true);
                    } else if (position == hidePremiumSectionRow) {
                        cell.setText(getString(R.string.TelegramPremium), "",
                                NaConfig.INSTANCE.getHidePremiumSection().Bool(), true, true);
                    } else if (position == hideHelpSectionRow) {
                        cell.setText(getString(R.string.SettingsHelp), "",
                                NaConfig.INSTANCE.getHideHelpSection().Bool(), false, true);
                    }
                    cell.setPad(1);
                    // По умолчанию ячейка этого типа красит текст серым; у exteraGram
                    // вложенные пункты того же цвета, что и обычные строки.
                    cell.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
                    break;
                }
                case TYPE_SETTINGS: {
                    TextSettingsCell cell = (TextSettingsCell) holder.itemView;
                    if (position == md3AvatarShapesRow) {
                        String v = AppearanceConfig.hasAnyCustomAvatarShape()
                                ? getString(R.string.md3_avatar_shape_custom)
                                : getString(R.string.md3_avatar_shape_circle);
                        cell.setTextAndValue(getString(R.string.md3_avatar_shapes), v, true);
                    } else if (position == dividerStyleRow) {
                        String[] v = {getString(R.string.OEAppearanceDividerHidden), getString(R.string.OEAppearanceDividerLine), getString(R.string.OEAppearanceDividerSegments)};
                        cell.setTextAndValue(getString(R.string.OEAppearanceDividerStyle), v[clamp(AppearanceConfig.dividerStyle.Int(), v.length)], false);
                    } else if (position == headerBlurStyleRow) {
                        cell.setTextAndValue(org.telegram.ui.Cells.TextCell.applyNewSpan(getString(R.string.OEAppearanceHeaderBlurStyle)), getHeaderBlurStyleValue(), true);
                    } else if (position == glassOutlineRow) {
                        String[] v = {getString(R.string.OEAppearanceGlassOutlineGlare), getString(R.string.OEAppearanceGlassOutlineSolid), getString(R.string.OEAppearanceGlassOutlineHidden)};
                        cell.setTextAndValue(getString(R.string.OEAppearanceGlassOutline), v[clamp(AppearanceConfig.glassOutlineStyle.Int(), v.length)], true);
                    } else if (position == customBubbleBgRow) {
                        String val = AppearanceConfig.hasCustomMessageBubbleBg()
                                ? getString(R.string.OEAppearanceCustomBubbleBgSet)
                                : getString(R.string.OEAppearanceSectionRadiusOff);
                        cell.setTextAndValue(getString(R.string.OEAppearanceCustomBubbleBg), val, true);
                    } else if (position == tabTitleStyleRow) {
                        CharSequence[] v = tabTitleOptions();
                        cell.setTextAndValue(getString(R.string.OEAppearanceTabTitleStyle), v[tabTitleIndex(NekoConfig.tabsTitleType.Int())], true);
                    } else if (position == tabCounterRow) {
                        String[] v = {getString(R.string.OEAppearanceTabCounterAll),
                                getString(R.string.OEAppearanceTabCounterUnmuted),
                                getString(R.string.OEAppearanceTabCounterOff)};
                        cell.setTextAndValue(getString(R.string.OEAppearanceTabCounter), v[clamp(NaConfig.INSTANCE.getIgnoreUnreadCount().Int(), v.length)], true);
                    } else if (position == hideStoriesRow) {
                        cell.setTextAndValue(getString(R.string.OEAppearanceStories), storiesOptions()[storiesIndex()], true);
                    } else if (position == chipFoldersRow) {
                        cell.setTextAndValue(getString(R.string.OEAppearanceChipFolders),
                                AppearanceConfig.chipFoldersEnabled.Bool() ? getString(R.string.NotificationsOn) : getString(R.string.NotificationsOff), true);
                    } else if (position == md3SwitchRow) {
                        int cur = NaConfig.INSTANCE.getSwitchStyle().Int();
                        String name = cur == Switch.SWITCH_STYLE_EXPRESSIVE ? "Expressive (M3)" : (cur == Switch.SWITCH_STYLE_MD3 ? "Material 3" : getString(R.string.Default));
                        cell.setTextAndValue(getString(R.string.OEAppearanceSwitchStyle), name, true);
                    } else if (position == monetContrastRow) {
                        int c = AppearanceConfig.monetContrastLevel();
                        int resId = R.string.OEAppearanceMonetContrastStandard;
                        if (c == AppearanceConfig.MONET_CONTRAST_REDUCED) resId = R.string.OEAppearanceMonetContrastReduced;
                        else if (c == AppearanceConfig.MONET_CONTRAST_MEDIUM) resId = R.string.OEAppearanceMonetContrastMedium;
                        else if (c == AppearanceConfig.MONET_CONTRAST_HIGH) resId = R.string.OEAppearanceMonetContrastHigh;
                        cell.setTextAndValue(getString(R.string.OEAppearanceMonetContrast), getString(resId), false);
                    } else if (position == navBarStyleRow) {
                        String name = MainTabsLayout.isBottomNavigationExpressive()
                                ? "M3 Expressive"
                                : (AppearanceConfig.newNavigationBarStyle.Bool()
                                ? "Material 3"
                                : (AppearanceConfig.iosNavigationBarStyle.Bool() ? "iOS" : getString(R.string.Default)));
                        cell.setTextAndValue(getString(R.string.OEAppearanceNavBarStyle), name, true);
                    } else if (position == md3QrTopRightShapeRow) {
                        LocaleController.LocaleInfo locale = LocaleController.getInstance().getCurrentLocaleInfo();
                        boolean isRu = locale != null && locale.shortName != null && locale.shortName.toLowerCase().startsWith("ru");
                        CharSequence[] shapeNames = isRu ? Md3AvatarShapesActivity.SHAPE_NAMES_RU : Md3AvatarShapes.SHAPE_NAMES;
                        int shapeIndex = clamp(AppearanceConfig.md3QrTopRightShape(), shapeNames.length);
                        cell.setTextAndValue(getString(R.string.OEAppearanceMd3QrTopRightShape), shapeNames[shapeIndex], true);
                    } else if (position == md3QrBottomLeftShapeRow) {
                        LocaleController.LocaleInfo locale = LocaleController.getInstance().getCurrentLocaleInfo();
                        boolean isRu = locale != null && locale.shortName != null && locale.shortName.toLowerCase().startsWith("ru");
                        CharSequence[] shapeNames = isRu ? Md3AvatarShapesActivity.SHAPE_NAMES_RU : Md3AvatarShapes.SHAPE_NAMES;
                        int shapeIndex = clamp(AppearanceConfig.md3QrBottomLeftShape(), shapeNames.length);
                        cell.setTextAndValue(getString(R.string.OEAppearanceMd3QrBottomLeftShape), shapeNames[shapeIndex], false);
                    } else if (position == titleTextRow) {
                        CharSequence[] v = titleTextOptions();
                        int titleText = clamp(AppearanceConfig.titleText.Int(), v.length);
                        cell.setTextAndValue(getString(R.string.OEAppearanceTitleText),
                                titleText == AppearanceConfig.TITLE_TEXT_CUSTOM ? NaConfig.INSTANCE.getCustomTitle().String() : v[titleText], false);
                    }
                    break;
                }
                case TYPE_SECTION_SLIDER: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(AppearanceConfig.sectionRadius.Int());
                    break;
                }
                case TYPE_3D_SCROLL_SLIDER: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(AppearanceConfig.chat3dScrollAngle.Int());
                    break;
                }
                case TYPE_3D_SCROLL_SIZE_SLIDER: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(AppearanceConfig.chat3dScrollSize());
                    break;
                }
                case TYPE_GLASS_OPACITY_SLIDER: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(AppearanceConfig.glassMessagesOpacity.Int());
                    break;
                }
                case TYPE_GLASS_REFRACTION_SLIDER: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(AppearanceConfig.glassMessagesRefraction.Int());
                    break;
                }
                case TYPE_GLASS_STROKE_SLIDER: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(AppearanceConfig.glassMessagesStrokeWidth.Int());
                    break;
                }
                case TYPE_SLIDER_THICKNESS: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(AppearanceConfig.sliderThickness());
                    break;
                }
                case TYPE_SWITCH_SIZE: {
                    AvatarCornersSeekBar slider = (AvatarCornersSeekBar) holder.itemView;
                    slider.setValue(AppearanceConfig.switchSize());
                    break;
                }
                case TYPE_DETAIL_SETTINGS: {
                    // Иконка слева, подпись под заголовком.
                    TextDetailSettingsCell cell = (TextDetailSettingsCell) holder.itemView;
                    if (position == appNavigationRow) {
                        cell.setTextAndValueAndIcon(getString(R.string.OEAppearanceNavigation), getString(R.string.OEAppearanceNavigationSub), R.drawable.msg_newphone, true);
                    } else if (position == fabStudioRow) {
                        cell.setTextAndValueAndIcon(getString(R.string.OEFabStudioTitle), getString(R.string.OEFabStudioSubtitle), R.drawable.msg_customize, true);
                    } else if (position == appIconRow) {
                        LauncherIconController.LauncherIcon currentIcon = LauncherIconController.getCurrentIcon();
                        cell.setTextAndValueAndIcon(getString(R.string.OEAppearanceAppIcon), getString(currentIcon.title), R.drawable.msg_theme, true);
                        cell.setRightLauncherIcon(currentIcon);
                    } else if (position == iconPacksRow) {
                        cell.setTextAndValueAndIcon(getString(R.string.OEAppearanceIconPacks), getString(R.string.OEAppearanceIconPacksInfo), R.drawable.msg_sticker, true);
                    } else if (position == emojiSetsRow) {
                        cell.setTextAndValueAndIcon(getString(R.string.EmojiSets), getString(NekoConfig.useSystemEmoji.Bool()
                                ? R.string.OEAppearanceUseSystemEmoji : R.string.OEAppearanceEmojiSetsInfo), R.drawable.msg_emoji_smiles, true);
                    } else if (position == pillStackRow) {
                        cell.setTextAndValueAndIcon(org.telegram.ui.Cells.TextCell.applyNewSpan(getString(R.string.OEAppearancePillStack)), getString(R.string.OEAppearancePillStackInfo), R.drawable.outline_header_search, true);
                    } else if (position == playerSettingsRow) {
                        cell.setTextAndValueAndIcon(getString(R.string.OEAppearancePlayerSettings), getString(R.string.OEAppearancePlayerAppearanceHeader), R.drawable.baseline_music_note_outline_24, false);
                    } else if (position == liquidGlassRow) {
                        cell.setTextAndValueAndIcon(getString(R.string.SG_GlassSettings), getString(R.string.SG_GlassSub), R.drawable.msg_customize, true);
                    }
                    break;
                }
                case TYPE_COLLAPSIBLE_HEADER: {
                    tw.nekomimi.nekogram.ui.cells.CollapsibleHeaderCell cell =
                            (tw.nekomimi.nekogram.ui.cells.CollapsibleHeaderCell) holder.itemView;
                    if (position == glassMessagesTuningGroupRow) {
                        cell.set(getString(R.string.OEAppearanceGlassMessagesTuning), glassMessagesTuningExpanded);
                    }
                    break;
                }
                case TYPE_INFO_PRIVACY: {
                    TextInfoPrivacyCell cell = (TextInfoPrivacyCell) holder.itemView;
                    // Скруглённый «хвост» списка положен последней тени.
                    boolean bottom = position == hidingDividerRow;
                    if (position == appearanceDividerRow) {
                        cell.setText(getString(R.string.OEAppearanceCustomThemesInfo));
                    } else if (position == blurDividerRow) {
                        cell.setText(getString(R.string.OEAppearanceBlurInfo));
                    } else if (position == avatarsDividerRow) {
                        cell.setText(getString(R.string.OEAppearanceSingleCornerRadiusInfo));
                    } else if (position == chatListDividerRow) {
                        cell.setText(getString(R.string.OEAppearanceChatListInfo));
                    } else if (position == foldersDividerRow) {
                        cell.setText(getString(R.string.OEAppearanceFoldersInfo));
                    } else {
                        cell.setText(null);
                    }
                    cell.setBackground(Theme.getThemedDrawable(mContext,
                            bottom ? R.drawable.greydivider_bottom : R.drawable.greydivider,
                            Theme.key_windowBackgroundGrayShadow));
                    break;
                }
            }
        }

        /**
         * Свои типы ячеек базовый адаптер считает некликабельными.
         *
         * Для превью это верно, а группа Material Design 3 и галочки внутри неё
         * обработчики имеют: RecyclerListView не только не доводил до них клик,
         * но и звал setEnabled(false) на строке (onChildAttachedToWindow) — из-за
         * чего вся группа выглядела погашенной.
         */
        @Override
        public boolean isEnabled(RecyclerView.ViewHolder holder) {
            final int type = holder.getItemViewType();
            if (type == TYPE_EXPANDABLE_SWITCH || type == TYPE_ROUND_CHECK) {
                return true;
            }
            return super.isEnabled(holder);
        }

        @Override
        public int getItemViewType(int position) {
            if (position == avatarCornersPreviewRow) {
                return TYPE_AVATAR_CORNERS;
            } else if (position == chatListPreviewRow) {
                return TYPE_CHAT_LIST;
            } else if (position == foldersPreviewRow) {
                return TYPE_FOLDERS;
            } else if (position == controlsPreviewRow) {
                return TYPE_CONTROLS_PREVIEW;
            } else if (position == sectionRadiusRow) {
                return TYPE_SECTION_SLIDER;
            } else if (position == chat3dScrollIntensityRow) {
                return TYPE_3D_SCROLL_SLIDER;
            } else if (position == chat3dScrollSizeRow) {
                return TYPE_3D_SCROLL_SIZE_SLIDER;
            } else if (position == glassMessagesOpacityRow) {
                return TYPE_GLASS_OPACITY_SLIDER;
            } else if (position == glassMessagesRefractionRow) {
                return TYPE_GLASS_REFRACTION_SLIDER;
            } else if (position == glassMessagesStrokeRow) {
                return TYPE_GLASS_STROKE_SLIDER;
            } else if (position == md3SliderThicknessRow) {
                return TYPE_SLIDER_THICKNESS;
            } else if (position == md3SwitchSizeRow) {
                return TYPE_SWITCH_SIZE;
            } else if (position == appearanceHeaderRow || position == sectionsHeaderRow
                    || position == blurHeaderRow || position == chatListHeaderRow
                    || position == foldersHeaderRow || position == linksHeaderRow
                    || position == hidingHeaderRow || position == qrHeaderRow) {
                return TYPE_HEADER;
            } else if (position == appearanceDividerRow || position == sectionsDividerRow
                    || position == blurDividerRow || position == avatarsDividerRow
                    || position == chatListDividerRow || position == foldersDividerRow
                    || position == linksDividerRow || position == hidingDividerRow
                    || position == qrDividerRow) {
                return TYPE_INFO_PRIVACY;
            } else if (position == appNavigationRow || position == fabStudioRow || position == appIconRow
                    || position == iconPacksRow || position == emojiSetsRow || position == pillStackRow
                    || position == playerSettingsRow || position == liquidGlassRow) {
                return TYPE_DETAIL_SETTINGS;
            } else if (position == md3GroupRow || position == hideAiGroupRow
                    || position == iosGroupRow || hideSettingsGroupRow == position) {
                return TYPE_EXPANDABLE_SWITCH;
            } else if (position == glassMessagesTuningGroupRow) {
                return TYPE_COLLAPSIBLE_HEADER;
            } else if (position == md3LoadingRow || position == md3SliderRow
                    || position == md3ChatHeaderRow
                    || position == md3NavBarRow || position == md3ListItemsRow
                    || position == md3ProfileActionsRow
                    || position == md3PlayerRow || position == md3MiniPlayerRow
                    || position == mediaGroupCarouselRow
                    || position == hideAiEditorRow
                    || position == hideAiSummaryRow || position == hideAiIvRow
                    || position == iosNavBarRow || position == iosChatHeaderRow
                    || position == hideAccountsSectionRow
                    || position == hidePremiumSectionRow || position == hideHelpSectionRow) {
                return TYPE_ROUND_CHECK;
            } else if (position == dividerStyleRow || position == headerBlurStyleRow || position == glassOutlineRow
                    || position == customBubbleBgRow
                    || position == tabTitleStyleRow || position == hideStoriesRow
                    || position == tabCounterRow || position == titleTextRow
                    || position == chipFoldersRow || position == md3AvatarShapesRow
                    || position == md3SwitchRow || position == navBarStyleRow || position == monetContrastRow
                    || position == md3QrTopRightShapeRow
                    || position == md3QrBottomLeftShapeRow) {
                return TYPE_SETTINGS;
            }
            return TYPE_CHECK;
        }
    }

    /** Сколько AI-функций спрятано. Счётчик «N/3» рядом с шевроном. */
    private static final int HIDE_AI_COUNT = 3;

    private int hideAiSelectedCount() {
        int n = 0;
        if (AppearanceConfig.hideAiEditor.Bool()) n++;
        if (AppearanceConfig.hideMessageSummary.Bool()) n++;
        if (AppearanceConfig.hideIvSummary.Bool()) n++;
        return n;
    }

    private void toggleHideAi(View clicked, tw.nekomimi.nekogram.config.ConfigItem item) {
        item.setConfigBool(!item.Bool());
        if (clicked instanceof org.telegram.ui.Cells.CheckBoxCell) {
            ((org.telegram.ui.Cells.CheckBoxCell) clicked).setChecked(item.Bool(), true);
        }
        if (listAdapter != null && hideAiGroupRow >= 0) {
            listAdapter.notifyItemChanged(hideAiGroupRow);
        }
    }

    private void toggleAllHideAiFromCell() {
        final boolean enable = hideAiSelectedCount() == 0;
        AppearanceConfig.hideAiEditor.setConfigBool(enable);
        AppearanceConfig.hideMessageSummary.setConfigBool(enable);
        AppearanceConfig.hideIvSummary.setConfigBool(enable);
        rebuildRowsAndNotify();
    }

    private static final int HIDE_SETTINGS_COUNT = 3;

    private int hideSettingsSelectedCount() {
        int n = 0;
        if (AppearanceConfig.hideSettingsAccounts()) n++;
        if (NaConfig.INSTANCE.getHidePremiumSection().Bool()) n++;
        if (NaConfig.INSTANCE.getHideHelpSection().Bool()) n++;
        return n;
    }

    private void toggleHideSettingsSection(View clicked, ConfigItem item) {
        item.setConfigBool(!item.Bool());
        if (clicked instanceof org.telegram.ui.Cells.CheckBoxCell) {
            ((org.telegram.ui.Cells.CheckBoxCell) clicked).setChecked(item.Bool(), true);
        }
        if (listAdapter != null && hideSettingsGroupRow >= 0) {
            listAdapter.notifyItemChanged(hideSettingsGroupRow);
        }
        rebuildAll();
        showRestartHint();
    }

    private void toggleAllHideSettingsSections() {
        boolean enable = hideSettingsSelectedCount() == 0;
        AppearanceConfig.hideSettingsAccounts.setConfigBool(enable);
        NaConfig.INSTANCE.getHidePremiumSection().setConfigBool(enable);
        NaConfig.INSTANCE.getHideHelpSection().setConfigBool(enable);
        rebuildAll();
        rebuildRowsAndNotify();
        showRestartHint();
    }

    private CharSequence[] storiesOptions() {
        return new CharSequence[]{
                getString(R.string.OEAppearanceStoriesShow),
                getString(R.string.OEAppearanceStoriesHideHeader),
                getString(R.string.OEAppearanceStoriesDisable)
        };
    }

    private int storiesIndex() {
        if (NaConfig.INSTANCE.getDisableStories().Bool()) {
            return 2;
        }
        return NaConfig.INSTANCE.getHideStoriesFromHeader().Bool() ? 1 : 0;
    }

    private void showStoriesSelector(int position) {
        if (getParentActivity() == null) {
            return;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.OEAppearanceStories));
        builder.setItems(storiesOptions(), (dialog, which) -> {
            boolean wasDisabled = NaConfig.INSTANCE.getDisableStories().Bool();
            NaConfig.INSTANCE.getHideStoriesFromHeader().setConfigBool(which != 0);
            NaConfig.INSTANCE.getDisableStories().setConfigBool(which == 2);
            if (listAdapter != null) {
                listAdapter.notifyItemChanged(position);
            }
            rebuildAll();
            if (wasDisabled != (which == 2)) {
                showRestartHint();
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    private String getHeaderBlurStyleValue() {
        int val = AppearanceConfig.headerBlurStyle.Int();
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU && val == 1) {
            val = 0;
        }
        if (val == 1) {
            return getString(R.string.OEAppearanceHeaderBlurProgressive);
        } else if (val == 2) {
            return getString(R.string.OEAppearanceHeaderBlurFade);
        }
        return getString(R.string.OEAppearanceHeaderBlurDefault);
    }

    private void showHeaderBlurStyleSelector(int position) {
        if (getParentActivity() == null) {
            return;
        }
        final boolean hasProgressive = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU;
        final CharSequence[] labels = hasProgressive
                ? new CharSequence[]{
                        getString(R.string.OEAppearanceHeaderBlurDefault),
                        getString(R.string.OEAppearanceHeaderBlurProgressive),
                        getString(R.string.OEAppearanceHeaderBlurFade)
                }
                : new CharSequence[]{
                        getString(R.string.OEAppearanceHeaderBlurDefault),
                        getString(R.string.OEAppearanceHeaderBlurFade)
                };
        final int[] values = hasProgressive ? new int[]{0, 1, 2} : new int[]{0, 2};
        AlertDialog.Builder builder = new AlertDialog.Builder(getParentActivity());
        builder.setTitle(getString(R.string.OEAppearanceHeaderBlurStyle));
        builder.setItems(labels, (dialog, which) -> {
            AppearanceConfig.headerBlurStyle.setConfigInt(values[which]);
            if (listAdapter != null) {
                listAdapter.notifyItemChanged(position);
            }
            if (actionBar != null) {
                getBaseSimpleGlass().updateActionBarFadeDrawable(actionBar);
            }
            rebuildAll();
            if (parentLayout != null) {
                parentLayout.rebuildFragments(org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST);
            }
        });
        builder.setNegativeButton(getString(R.string.Cancel), null);
        showDialog(builder.create());
    }

    /** Сколько стилей MD3 включено. Счётчик «N/9» рядом с шевроном. */
    private static final int MD3_STYLE_COUNT = 9;
    /** Значение селектора NagramX, соответствующее Material Design 3. */
    private static final int STYLE_MD3 = 2;

    private static boolean isMd3(int styleValue) {
        return styleValue == STYLE_MD3;
    }

    private static boolean isMd3Switch(int styleValue) {
        return styleValue == STYLE_MD3 || styleValue == Switch.SWITCH_STYLE_EXPRESSIVE;
    }

    private static boolean isMd3NavBarEnabled() {
        return AppearanceConfig.newNavigationBarStyle.Bool() || MainTabsLayout.isBottomNavigationExpressive();
    }

    private int md3SelectedCount() {
        int n = 0;
        if (AppearanceConfig.newLoadingStyle.Bool()) n++;
        if (isMd3(NaConfig.INSTANCE.getSliderStyle().Int())) n++;
        if (AppearanceConfig.newChatHeaderStyle.Bool()) n++;
        if (isMd3NavBarEnabled()) n++;
        if (AppearanceConfig.m3ListItems.Bool()) n++;
        if (AppearanceConfig.newProfileActionsStyle.Bool()) n++;
        if (AppearanceConfig.md3Player.Bool()) n++;
        if (AppearanceConfig.md3MiniPlayer.Bool()) n++;
        if (AppearanceConfig.mediaGroupCarousel.Bool()) n++;
        return n;
    }

    private void onM3ListItemsChanged() {
        AppearanceConfig.invalidateDividerStyle();
        Theme.applyCommonTheme();
        if (listAdapter != null && separateHeadersRow >= 0) {
            listAdapter.notifyItemChanged(separateHeadersRow);
        }
        if (listView != null) {
            listView.invalidateItemDecorations();
        }
    }

    /**
     * Клик по мастер-переключателю группы: если включено хоть что-то — гасим всё,
     * иначе включаем всё. Так же ведёт себя handleMD3StylesSwitchClick exteraGram.
     */
    private void toggleAllMd3StylesFromCell() {
        toggleAllMd3Styles();
    }

    private static void leaveFloatingBottomNavigation() {
        if (MainTabsLayout.isBottomNavigationFloating() || MainTabsLayout.isBottomNavigationExpressive()) {
            MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_SHOW);
        }
    }

    private static void leaveFloatingOnlyBottomNavigation() {
        if (MainTabsLayout.isBottomNavigationFloating()) {
            MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_SHOW);
        }
    }

    private static final int IOS_STYLE_COUNT = 2;

    private int iosSelectedCount() {
        int n = 0;
        if (AppearanceConfig.iosNavigationBarStyle.Bool()) n++;
        if (AppearanceConfig.iosChatHeader.Bool()) n++;
        return n;
    }

    private void toggleAllIosStyles() {
        boolean enable = iosSelectedCount() == 0;
        AppearanceConfig.iosNavigationBarStyle.setConfigBool(enable);
        AppearanceConfig.iosChatHeader.setConfigBool(enable);
        if (enable) {
            AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
            if (MainTabsLayout.isBottomNavigationExpressive()) {
                restoreExpressiveNavBar = false;
                MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_SHOW);
            }
        }
        rebuildAll();
        rebuildRowsAndNotify();
    }

    private void toggleAllMd3Styles() {
        boolean enable = md3SelectedCount() == 0;
        NaConfig.INSTANCE.getSliderStyle().setConfigInt(enable ? STYLE_MD3 : 0);
        AppearanceConfig.newLoadingStyle.setConfigBool(enable);
        AppearanceConfig.newChatHeaderStyle.setConfigBool(enable);
        AppearanceConfig.m3ListItems.setConfigBool(enable);
        AppearanceConfig.newProfileActionsStyle.setConfigBool(enable);
        AppearanceConfig.md3Player.setConfigBool(enable);
        AppearanceConfig.md3MiniPlayer.setConfigBool(enable);
        AppearanceConfig.mediaGroupCarousel.setConfigBool(enable);
        if (enable) {
            AppearanceConfig.iosNavigationBarStyle.setConfigBool(false);
            if (MainTabsLayout.isBottomNavigationExpressive()) {
                // Keep M3 Expressive mode intact instead of silently clobbering it.
                AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
            } else if (restoreExpressiveNavBar) {
                MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_EXPRESSIVE);
                AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
                restoreExpressiveNavBar = false;
            } else {
                AppearanceConfig.newNavigationBarStyle.setConfigBool(true);
                leaveFloatingOnlyBottomNavigation();
            }
        } else {
            if (MainTabsLayout.isBottomNavigationExpressive()) {
                restoreExpressiveNavBar = true;
                MainTabsLayout.setBottomNavigationMode(MainTabsLayout.BOTTOM_NAVIGATION_MODE_SHOW);
            }
            AppearanceConfig.newNavigationBarStyle.setConfigBool(false);
        }
        onM3ListItemsChanged();
        if (chatListPreviewCell != null) {
            chatListPreviewCell.invalidate();
        }
        if (avatarCornersPreviewCell != null) {
            avatarCornersPreviewCell.invalidate();
        }
        if (controlsPreviewCell != null) {
            controlsPreviewCell.refresh();
        }
        // Перезапуск не нужен: все стили читаются при отрисовке или при создании вьюх.
        rebuildAll();
        rebuildRowsAndNotify();
        if (parentLayout != null) {
            parentLayout.rebuildFragments(org.telegram.ui.ActionBar.INavigationLayout.REBUILD_FLAG_REBUILD_LAST);
        }
    }

    private static void invalidateSwitchesRecursive(View view) {
        if (view instanceof org.telegram.ui.Components.Switch) {
            view.requestLayout();
            view.invalidate();
            return;
        }
        view.invalidate();
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                invalidateSwitchesRecursive(group.getChildAt(i));
            }
        }
    }

    private static int clamp(int value, int size) {
        if (value < 0) return 0;
        if (value >= size) return size - 1;
        return value;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (listAdapter != null) {
            updateRows();
            listAdapter.notifyDataSetChanged();
        }
        AndroidUtilities.runOnUIThread(this::invalidatePreviews);
    }

    @Override
    public void onFragmentDestroy() {
        // Отложенная пересборка после слайдера радиуса переживёт закрытие экрана, если её не снять.
        AndroidUtilities.cancelRunOnUIThread(sectionRadiusRebuild);
        super.onFragmentDestroy();
    }
}
