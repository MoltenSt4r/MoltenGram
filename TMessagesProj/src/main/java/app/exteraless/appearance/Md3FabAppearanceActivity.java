package app.exteraless.appearance;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.TimeInterpolator;
import android.animation.ValueAnimator;
import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.InputType;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Paint.ColorPickerBottomSheet;
import org.telegram.ui.Components.RecyclerListView;
import org.telegram.ui.Components.Switch;
import org.telegram.ui.MainTabsLayout;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import app.exteraless.components.Md3SpeedDialView;
import app.exteraless.glass.LiquidGlassConfig;
import app.exteraless.utils.UIUtil;
import tw.nekomimi.nekogram.NekoConfig;
import tw.nekomimi.nekogram.settings.BaseNekoSettingsActivity;
import xyz.nextalone.nagram.NaConfig;

/**
 * Interactive Visual FAB Studio with a sticky live preview stage:
 * - Tapping the preview FAB animates real Speed-Dial expansion/collapse with the selected
 *   shape, icon, colors, alignment, capsule style, animation curve, speed, and action list.
 * - Three clean segmented tabs: Appearance | Motion & Layout | Speed-Dial.
 * - Inline drag-to-reorder Speed-Dial menu with instant auto-save and localized custom action editor.
 */
public class Md3FabAppearanceActivity extends BaseNekoSettingsActivity {

    public static final int ANIM_STYLE_SPRING = 0;
    public static final int ANIM_STYLE_SMOOTH = 1;
    public static final int ANIM_STYLE_CASCADE = 2;
    public static final int ANIM_STYLE_SNAP = 3;

    private static final String PREF_FAB_ANIM_STYLE = "OEAppearanceFabAnimStyle";
    private static final String PREF_FAB_ANIM_SPEED = "OEAppearanceFabAnimSpeed";
    private static final String DEFAULT_FAB_ITEMS = "chat,channel,group,secret,story,qr,saved";

    private static final int TAB_APPEARANCE = 0;
    private static final int TAB_MOTION = 1;
    private static final int TAB_MENU = 2;

    private static final int MODE_RESTING = 0;
    private static final int MODE_ACTIVE = 1;
    private static final int MODE_CAMERA = 2;

    public static int getFabAnimStyle() {
        int val = NekoConfig.getPreferences().getInt(PREF_FAB_ANIM_STYLE, ANIM_STYLE_SPRING);
        return (val < ANIM_STYLE_SPRING || val > ANIM_STYLE_SNAP) ? ANIM_STYLE_SPRING : val;
    }

    public static void setFabAnimStyle(int style) {
        int clamped = Math.max(ANIM_STYLE_SPRING, Math.min(ANIM_STYLE_SNAP, style));
        NekoConfig.getPreferences().edit().putInt(PREF_FAB_ANIM_STYLE, clamped).apply();
    }

    public static int getFabAnimSpeedPercent() {
        int val = NekoConfig.getPreferences().getInt(PREF_FAB_ANIM_SPEED, 100);
        return Math.max(50, Math.min(200, val));
    }

    public static void setFabAnimSpeedPercent(int percent) {
        int clamped = Math.max(50, Math.min(200, percent));
        NekoConfig.getPreferences().edit().putInt(PREF_FAB_ANIM_SPEED, clamped).apply();
    }

    public static float getFabAnimDurationMultiplier() {
        return 100f / getFabAnimSpeedPercent();
    }

    private ScrollView bodyScrollView;
    private LiveFabStageView liveStage;
    private StudioTabsController studioController;

    @Override
    protected void updateRows() {
        super.updateRows();
        // Search metadata rows for SettingsHelper compatibility
        addRow("fabStudio");
    }

    @Override
    protected String getActionBarTitle() {
        return getString(R.string.OEFabStudioTitle);
    }

    @Override
    public int getSearchGuid() {
        return 35000;
    }

    @Override
    public int getSearchIcon() {
        return R.drawable.msg_customize;
    }

    @Override
    public String getSearchPrefix() {
        return "OEFab";
    }

    @Override
    protected String getKey() {
        return "md3_fab";
    }

    @Override
    protected boolean needActionBarBlur() {
        return false;
    }

    @Override
    protected BaseListAdapter createAdapter(Context context) {
        return new BaseListAdapter(context) {
            @Override
            public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, boolean partial) {
            }

            @Override
            public int getItemViewType(int position) {
                return TYPE_SHADOW;
            }
        };
    }

    @Override
    protected void onItemClick(View view, int position, float x, float y) {
    }

    @Override
    public View createView(Context context) {
        AppearanceConfig.init();

        LinearLayout root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));

        // 1. Sticky interactive live preview stage pinned at top
        liveStage = new LiveFabStageView(context);
        root.addView(liveStage, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 240));

        // 2. Pinned 3-tab segmented bar + scrollable tab content
        studioController = new StudioTabsController(context);
        root.addView(studioController.tabBarContainer, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

        View topDivider = new View(context);
        topDivider.setBackgroundColor(getThemedColor(Theme.key_divider));
        root.addView(topDivider, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 1));

        bodyScrollView = new ScrollView(context);
        bodyScrollView.setVerticalScrollBarEnabled(false);
        bodyScrollView.setClipToPadding(false);
        bodyScrollView.addView(studioController.contentHost,
                new ScrollView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(bodyScrollView, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        studioController.bindAll();
        liveStage.syncFromConfig(false);

        fragmentView = root;
        return fragmentView;
    }

    @Override
    public void onInsets(int left, int top, int right, int bottom) {
        if (bodyScrollView != null) {
            bodyScrollView.setPadding(0, 0, 0, bottom + dp(16));
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (studioController != null) {
            studioController.bindAll();
        }
        if (liveStage != null) {
            liveStage.syncFromConfig(false);
        }
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions() {
        ArrayList<ThemeDescription> descriptions = new ArrayList<>();
        ThemeDescription.ThemeDescriptionDelegate delegate = () -> {
            if (fragmentView != null) {
                fragmentView.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundGray));
            }
            if (actionBar != null) {
                actionBar.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
                actionBar.setItemsColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText), false);
                actionBar.setTitleColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            }
            if (liveStage != null) {
                liveStage.updateTheme();
            }
            if (studioController != null) {
                studioController.bindAll();
            }
        };
        descriptions.add(new ThemeDescription(fragmentView, ThemeDescription.FLAG_BACKGROUND, null, null, null, delegate, Theme.key_windowBackgroundGray));
        descriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_BACKGROUND, null, null, null, null, Theme.key_windowBackgroundWhite));
        descriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_ITEMSCOLOR, null, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        descriptions.add(new ThemeDescription(actionBar, ThemeDescription.FLAG_AB_TITLECOLOR, null, null, null, null, Theme.key_windowBackgroundWhiteBlackText));
        return descriptions;
    }

    private void notifyFabChanged() {
        NotificationCenter.getGlobalInstance().postNotificationName(
                NotificationCenter.updateInterfaces,
                MessagesController.UPDATE_MASK_NAME
        );
        NotificationCenter.getInstance(currentAccount).postNotificationName(NotificationCenter.dialogsNeedReload);
        if (getParentLayout() != null) {
            getParentLayout().rebuildFragments(0);
        }
    }

    private static List<String> getSavedActiveKeys() {
        String saved = AppearanceConfig.md3FabItems();
        if (TextUtils.isEmpty(saved)) {
            saved = DEFAULT_FAB_ITEMS;
        }
        List<String> keys = new ArrayList<>();
        for (String raw : saved.split(",")) {
            String trimmed = raw.trim();
            if (!trimmed.isEmpty() && !keys.contains(trimmed)) {
                keys.add(trimmed);
            }
        }
        if (keys.isEmpty()) {
            keys.add("chat");
        }
        return keys;
    }

    private static List<Md3SpeedDialView.SpeedDialAction> getOrderedActiveActions() {
        List<String> keys = getSavedActiveKeys();
        List<Md3SpeedDialView.SpeedDialAction> all = Md3SpeedDialView.getAllActions();
        List<Md3SpeedDialView.SpeedDialAction> active = new ArrayList<>();
        for (String key : keys) {
            for (Md3SpeedDialView.SpeedDialAction action : all) {
                if (action.key.equals(key)) {
                    active.add(action);
                    break;
                }
            }
        }
        if (active.isEmpty()) {
            active.add(Md3SpeedDialView.ACTION_CHAT);
        }
        return active;
    }

    private static int accentColor() {
        int c = Theme.getColor(Theme.key_featuredStickers_addButton);
        return c != 0 ? c : Theme.getColor(Theme.key_windowBackgroundWhiteBlueText);
    }

    private static TimeInterpolator buildCurveInterpolator(int style) {
        switch (style) {
            case ANIM_STYLE_SMOOTH:
                return CubicBezierInterpolator.EASE_OUT_QUINT;
            case ANIM_STYLE_CASCADE:
                return CubicBezierInterpolator.EASE_OUT_BACK;
            case ANIM_STYLE_SNAP:
                return new DecelerateInterpolator(2.2f);
            case ANIM_STYLE_SPRING:
            default:
                return new OvershootInterpolator(1.35f);
        }
    }

    private static long baseDurationMs(int style) {
        switch (style) {
            case ANIM_STYLE_SMOOTH:
                return 230L;
            case ANIM_STYLE_CASCADE:
                return 290L;
            case ANIM_STYLE_SNAP:
                return 125L;
            case ANIM_STYLE_SPRING:
            default:
                return 280L;
        }
    }

    private static long baseStaggerMs(int style) {
        switch (style) {
            case ANIM_STYLE_SMOOTH:
                return 28L;
            case ANIM_STYLE_CASCADE:
                return 52L;
            case ANIM_STYLE_SNAP:
                return 0L;
            case ANIM_STYLE_SPRING:
            default:
                return 34L;
        }
    }

    // =========================================================================================
    // 1. STICKY INTERACTIVE LIVE PREVIEW STAGE
    // =========================================================================================

    private class LiveFabStageView extends FrameLayout {

        private final FrameLayout stageCard;
        private final MockChatBackgroundView mockBackground;
        private final View scrimView;
        private final LinearLayout speedDialContainer;
        private final List<StageCapsuleView> capsuleViews = new ArrayList<>();
        private final MorphingFabView mainFabView;
        private final MorphingFabView cameraFabView;
        private final LinearLayout controlsBar;
        private final TextView previewToggleChip;
        private final TextView slowMoChip;
        private final TextView statusBadge;

        private boolean isStageOpen = false;
        private boolean slowMoEnabled = false;
        private boolean highlightCameraNotice = false;
        private Runnable pendingReplay;

        public LiveFabStageView(Context context) {
            super(context);
            setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
            setPadding(dp(14), dp(8), dp(14), dp(8));

            stageCard = new FrameLayout(context);
            stageCard.setClipChildren(true);
            stageCard.setClipToOutline(true);
            stageCard.setOutlineProvider(new android.view.ViewOutlineProvider() {
                @Override
                public void getOutline(View view, android.graphics.Outline outline) {
                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight(), dp(18));
                }
            });
            addView(stageCard, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            mockBackground = new MockChatBackgroundView(context);
            stageCard.addView(mockBackground, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            scrimView = new View(context);
            scrimView.setBackgroundColor(ColorUtils.setAlphaComponent(Color.BLACK, 130));
            scrimView.setAlpha(0f);
            scrimView.setVisibility(GONE);
            scrimView.setOnClickListener(v -> setStageOpen(false, true));
            stageCard.addView(scrimView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

            speedDialContainer = new LinearLayout(context);
            speedDialContainer.setOrientation(LinearLayout.VERTICAL);
            speedDialContainer.setClipChildren(false);
            speedDialContainer.setClipToPadding(false);
            speedDialContainer.setVisibility(GONE);
            stageCard.addView(speedDialContainer, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));

            cameraFabView = new MorphingFabView(context, true);
            cameraFabView.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                v.animate().cancel();
                v.animate().scaleX(1.14f).scaleY(1.14f).setDuration(110).withEndAction(() ->
                        v.animate().scaleX(1f).scaleY(1f).setDuration(130).start()
                ).start();
            });
            stageCard.addView(cameraFabView, LayoutHelper.createFrame(60, 60));

            mainFabView = new MorphingFabView(context, false);
            mainFabView.setOnClickListener(v -> onMainFabTapped());
            stageCard.addView(mainFabView, LayoutHelper.createFrame(76, 76));

            // Top action pills (Test / Close + 0.5x Slow-Mo)
            controlsBar = new LinearLayout(context);
            controlsBar.setOrientation(LinearLayout.HORIZONTAL);
            controlsBar.setGravity(Gravity.CENTER_VERTICAL);

            previewToggleChip = createOverlayPill(context);
            previewToggleChip.setOnClickListener(v -> onMainFabTapped());
            controlsBar.addView(previewToggleChip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 28, 0, 0, 6, 0));

            slowMoChip = createOverlayPill(context);
            slowMoChip.setText(getString(R.string.OEFabPreviewSlowMo));
            slowMoChip.setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                slowMoEnabled = !slowMoEnabled;
                updateOverlayControls();
                if (AppearanceConfig.md3FabSpeedDial()) {
                    replayOpenAnimation();
                }
            });
            controlsBar.addView(slowMoChip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 28));

            stageCard.addView(controlsBar, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                    Gravity.TOP | Gravity.LEFT, 10, 10, 10, 0));

            // Status / warning badge at bottom opposite side of FAB
            statusBadge = new TextView(context);
            statusBadge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
            statusBadge.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            statusBadge.setPadding(dp(10), dp(4), dp(10), dp(4));
            statusBadge.setSingleLine(true);
            statusBadge.setEllipsize(TextUtils.TruncateAt.END);
            statusBadge.setVisibility(GONE);
            stageCard.addView(statusBadge, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                    Gravity.BOTTOM | Gravity.LEFT, 10, 0, 10, 42));

            updateTheme();
        }

        private TextView createOverlayPill(Context context) {
            TextView tv = new TextView(context);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
            tv.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            tv.setGravity(Gravity.CENTER);
            tv.setPadding(dp(10), 0, dp(10), 0);
            tv.setClickable(true);
            tv.setFocusable(true);
            return tv;
        }

        private void onMainFabTapped() {
            performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
            if (!AppearanceConfig.md3FabSpeedDial()) {
                mainFabView.animate().cancel();
                mainFabView.animate().scaleX(0.90f).scaleY(0.90f).setDuration(90).withEndAction(() ->
                        mainFabView.animate().scaleX(1f).scaleY(1f).setDuration(140)
                                .setInterpolator(new OvershootInterpolator(1.6f)).start()
                ).start();
                return;
            }
            setStageOpen(!isStageOpen, true);
        }

        public void setCameraFocusMode(boolean cameraMode) {
            this.highlightCameraNotice = cameraMode;
            updateOverlayControls();
            if (cameraMode && !MainTabsUiHelper.isExpressiveToolbar()) {
                cameraFabView.animate().cancel();
                cameraFabView.animate().scaleX(1.12f).scaleY(1.12f).setDuration(120).withEndAction(() ->
                        cameraFabView.animate().scaleX(1f).scaleY(1f).setDuration(140).start()
                ).start();
            }
        }

        public void replayOpenAnimation() {
            if (pendingReplay != null) {
                removeCallbacks(pendingReplay);
                pendingReplay = null;
            }
            if (!AppearanceConfig.md3FabSpeedDial()) {
                setStageOpen(false, false);
                return;
            }
            if (isStageOpen) {
                setStageOpen(false, false);
                pendingReplay = () -> {
                    pendingReplay = null;
                    setStageOpen(true, true);
                };
                postDelayed(pendingReplay, 60);
            } else {
                setStageOpen(true, true);
            }
        }

        public void setStageOpen(boolean open, boolean animated) {
            if (!AppearanceConfig.md3FabSpeedDial()) {
                open = false;
            }
            isStageOpen = open;
            updateOverlayControls();
            applyFabVisuals(animated);

            final int style = getFabAnimStyle();
            final float mult = getFabAnimDurationMultiplier() * (slowMoEnabled ? 2.0f : 1.0f);
            final long dur = Math.max(80L, Math.round(baseDurationMs(style) * mult));
            final long stagger = Math.round(baseStaggerMs(style) * mult);
            final TimeInterpolator interp = buildCurveInterpolator(style);
            final boolean isLeft = AppearanceConfig.fabAlignment() == AppearanceConfig.FAB_ALIGN_LEFT;

            if (open) {
                rebuildCapsules();
                positionElements();
                scrimView.animate().cancel();
                scrimView.setVisibility(VISIBLE);
                if (animated) {
                    scrimView.setAlpha(0f);
                    scrimView.animate().alpha(1f).setDuration(Math.min(340L, dur)).start();
                } else {
                    scrimView.setAlpha(1f);
                }

                cameraFabView.animate().cancel();
                if (animated) {
                    cameraFabView.animate().alpha(0f).scaleX(0.4f).scaleY(0.4f)
                            .setDuration(Math.max(100L, dur / 2)).start();
                } else {
                    cameraFabView.setAlpha(0f);
                    cameraFabView.setScaleX(0.4f);
                    cameraFabView.setScaleY(0.4f);
                }

                speedDialContainer.setVisibility(VISIBLE);
                final int count = capsuleViews.size();
                for (int i = 0; i < count; i++) {
                    final StageCapsuleView capsule = capsuleViews.get(i);
                    capsule.animate().cancel();
                    if (animated) {
                        capsule.setAlpha(0f);
                        capsule.setScaleX(style == ANIM_STYLE_SNAP ? 0.85f : 0.48f);
                        capsule.setScaleY(style == ANIM_STYLE_SNAP ? 0.85f : 0.48f);
                        capsule.setTranslationY(dp(style == ANIM_STYLE_CASCADE ? 22 : 14));
                        capsule.setTranslationX(style == ANIM_STYLE_CASCADE ? dp(isLeft ? -14 : 14) : 0f);
                        final long delay = (count - 1 - i) * stagger;
                        capsule.post(() -> {
                            capsule.setPivotX(isLeft ? 0f : capsule.getWidth());
                            capsule.setPivotY(capsule.getHeight());
                            capsule.animate()
                                    .alpha(1f)
                                    .scaleX(1f)
                                    .scaleY(1f)
                                    .translationY(0f)
                                    .translationX(0f)
                                    .setDuration(dur)
                                    .setStartDelay(delay)
                                    .setInterpolator(interp)
                                    .start();
                        });
                    } else {
                        capsule.setAlpha(1f);
                        capsule.setScaleX(1f);
                        capsule.setScaleY(1f);
                        capsule.setTranslationY(0f);
                        capsule.setTranslationX(0f);
                    }
                }
            } else {
                scrimView.animate().cancel();
                if (animated) {
                    scrimView.animate().alpha(0f).setDuration(Math.max(110L, dur * 2 / 3))
                            .withEndAction(() -> {
                                if (!isStageOpen) {
                                    scrimView.setVisibility(GONE);
                                }
                            }).start();
                } else {
                    scrimView.setAlpha(0f);
                    scrimView.setVisibility(GONE);
                }

                updateCameraVisibility(animated, dur);

                for (StageCapsuleView capsule : capsuleViews) {
                    capsule.animate().cancel();
                    if (animated) {
                        capsule.animate()
                                .alpha(0f)
                                .scaleX(0.55f)
                                .scaleY(0.55f)
                                .translationY(dp(10))
                                .setDuration(Math.max(90L, dur / 2))
                                .start();
                    } else {
                        capsule.setAlpha(0f);
                    }
                }
                if (animated) {
                    postDelayed(() -> {
                        if (!isStageOpen) {
                            speedDialContainer.setVisibility(GONE);
                        }
                    }, Math.max(110L, dur / 2 + 20));
                } else {
                    speedDialContainer.setVisibility(GONE);
                }
            }
        }

        public void syncFromConfig(boolean animateMorph) {
            if (!AppearanceConfig.md3FabSpeedDial() && isStageOpen) {
                isStageOpen = false;
                scrimView.setVisibility(GONE);
                scrimView.setAlpha(0f);
                speedDialContainer.setVisibility(GONE);
            }
            mockBackground.invalidate();
            rebuildCapsules();
            positionElements();
            applyFabVisuals(animateMorph);
            updateCameraVisibility(false, 0);
            updateOverlayControls();
        }

        public void previewLiveColor(int mode, boolean forIcon, int liveColorCode) {
            if (mode == MODE_CAMERA) {
                if (forIcon) {
                    cameraFabView.updateAppearance(AppearanceConfig.subFabShape(), AppearanceConfig.subFabSize(),
                            AppearanceConfig.subFabColor.Int(), liveColorCode, 0f, false, false);
                } else {
                    cameraFabView.updateAppearance(AppearanceConfig.subFabShape(), AppearanceConfig.subFabSize(),
                            liveColorCode, AppearanceConfig.subFabIconColor.Int(), 0f, false, false);
                }
            } else {
                boolean active = isStageOpen || mode == MODE_ACTIVE;
                int shape = active ? AppearanceConfig.fabActiveShape() : AppearanceConfig.fabShape();
                int size = active ? AppearanceConfig.fabActiveSize() : AppearanceConfig.fabSize();
                int bg = forIcon ? (active ? AppearanceConfig.fabActiveColor() : AppearanceConfig.fabColor()) : liveColorCode;
                int ic = forIcon ? liveColorCode : (active ? AppearanceConfig.fabActiveIconColor() : AppearanceConfig.fabIconColor());
                float rot = (active && AppearanceConfig.md3FabSpeedDial()) ? 45f : 0f;
                mainFabView.updateAppearance(shape, size, bg, ic, rot, AppearanceConfig.md3FabSpeedDial(), false);
            }
        }

        public void updateTheme() {
            setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
            GradientDrawable border = new GradientDrawable();
            border.setCornerRadius(dp(18));
            border.setColor(getThemedColor(Theme.key_windowBackgroundWhite));
            border.setStroke(dp(1), Theme.multAlpha(getThemedColor(Theme.key_windowBackgroundWhiteBlackText), 0.08f));
            stageCard.setBackground(border);
            mockBackground.invalidate();
            rebuildCapsules();
            applyFabVisuals(false);
            updateOverlayControls();
        }

        private void applyFabVisuals(boolean animated) {
            boolean speedDial = AppearanceConfig.md3FabSpeedDial();
            boolean fabHidden = NaConfig.INSTANCE.getDisableDialogsFloatingButton().Bool();
            mainFabView.setAlpha(fabHidden ? 0.30f : 1.0f);

            int shape = isStageOpen ? AppearanceConfig.fabActiveShape() : AppearanceConfig.fabShape();
            int size = isStageOpen ? AppearanceConfig.fabActiveSize() : AppearanceConfig.fabSize();
            int bgCode = isStageOpen ? AppearanceConfig.fabActiveColor() : AppearanceConfig.fabColor();
            int iconCode = isStageOpen ? AppearanceConfig.fabActiveIconColor() : AppearanceConfig.fabIconColor();
            float rot = (isStageOpen && speedDial) ? 45f : 0f;

            long dur = Math.max(80L, Math.round(baseDurationMs(getFabAnimStyle()) * getFabAnimDurationMultiplier() * (slowMoEnabled ? 2.0f : 1.0f)));
            mainFabView.setAnimParams(dur, buildCurveInterpolator(getFabAnimStyle()));
            mainFabView.setGlassLook(LiquidGlassConfig.glassFab);
            mainFabView.updateAppearance(shape, size, bgCode, iconCode, rot, speedDial, animated);

            cameraFabView.setGlassLook(LiquidGlassConfig.glassFab);
            cameraFabView.updateAppearance(
                    AppearanceConfig.subFabShape(),
                    AppearanceConfig.subFabSize(),
                    AppearanceConfig.subFabColor.Int(),
                    AppearanceConfig.subFabIconColor.Int(),
                    0f, false, animated);
        }

        private void updateCameraVisibility(boolean animated, long dur) {
            boolean expressiveBar = MainTabsUiHelper.isExpressiveToolbar();
            boolean fabHidden = NaConfig.INSTANCE.getDisableDialogsFloatingButton().Bool();
            if (isStageOpen || expressiveBar) {
                cameraFabView.setVisibility(expressiveBar ? GONE : VISIBLE);
                if (!expressiveBar) {
                    cameraFabView.setAlpha(0f);
                }
                return;
            }
            cameraFabView.setVisibility(VISIBLE);
            float targetAlpha = fabHidden ? 0.30f : 1f;
            if (animated) {
                cameraFabView.animate().alpha(targetAlpha).scaleX(1f).scaleY(1f)
                        .setDuration(Math.max(120L, dur * 2 / 3)).start();
            } else {
                cameraFabView.setAlpha(targetAlpha);
                cameraFabView.setScaleX(1f);
                cameraFabView.setScaleY(1f);
            }
        }

        private void positionElements() {
            boolean isLeft = AppearanceConfig.fabAlignment() == AppearanceConfig.FAB_ALIGN_LEFT;
            boolean isEdge = AppearanceConfig.subFabAlignment() == AppearanceConfig.SUB_FAB_ALIGN_EDGE;
            boolean hasNavBar = MainTabsLayout.isBottomNavigationVisible();
            boolean isExpressive = MainTabsUiHelper.isExpressiveToolbar();

            int navBottomOffsetDp = !hasNavBar ? 10 : (isExpressive ? 12 : 44);
            int mainDisplayDp = scaledFabDp(Math.max(AppearanceConfig.fabSize(), AppearanceConfig.fabActiveSize()));
            int mainBoxDp = Math.max(54, mainDisplayDp + 8);
            int subDisplayDp = scaledSubFabDp(AppearanceConfig.subFabSize());
            int subBoxDp = Math.max(40, subDisplayDp + 8);

            // Main FAB
            FrameLayout.LayoutParams mainLp = (FrameLayout.LayoutParams) mainFabView.getLayoutParams();
            mainLp.width = dp(mainBoxDp);
            mainLp.height = dp(mainBoxDp);
            mainLp.gravity = Gravity.BOTTOM | (isLeft ? Gravity.LEFT : Gravity.RIGHT);
            mainLp.leftMargin = isLeft ? dp(12) : 0;
            mainLp.rightMargin = isLeft ? 0 : dp(12);
            mainLp.bottomMargin = dp(navBottomOffsetDp);
            mainFabView.setLayoutParams(mainLp);

            // Camera sub-FAB positioned above Main FAB (centered vs aligned to outer edge)
            int subHorizMarginDp = isEdge ? 10 : (12 + (mainBoxDp - subBoxDp) / 2);
            FrameLayout.LayoutParams camLp = (FrameLayout.LayoutParams) cameraFabView.getLayoutParams();
            camLp.width = dp(subBoxDp);
            camLp.height = dp(subBoxDp);
            camLp.gravity = Gravity.BOTTOM | (isLeft ? Gravity.LEFT : Gravity.RIGHT);
            camLp.leftMargin = isLeft ? dp(Math.max(6, subHorizMarginDp)) : 0;
            camLp.rightMargin = isLeft ? 0 : dp(Math.max(6, subHorizMarginDp));
            camLp.bottomMargin = dp(navBottomOffsetDp + mainBoxDp + 4);
            cameraFabView.setLayoutParams(camLp);

            // Speed-Dial stack right above Main FAB
            speedDialContainer.setGravity(isLeft ? Gravity.LEFT : Gravity.RIGHT);
            FrameLayout.LayoutParams sdLp = (FrameLayout.LayoutParams) speedDialContainer.getLayoutParams();
            sdLp.gravity = Gravity.BOTTOM | (isLeft ? Gravity.LEFT : Gravity.RIGHT);
            sdLp.leftMargin = isLeft ? dp(14) : 0;
            sdLp.rightMargin = isLeft ? 0 : dp(14);
            sdLp.bottomMargin = dp(navBottomOffsetDp + mainBoxDp + 6);
            speedDialContainer.setLayoutParams(sdLp);

            // Keep top preview controls on opposite side of the FAB so they never overlap capsules
            FrameLayout.LayoutParams ctrlLp = (FrameLayout.LayoutParams) controlsBar.getLayoutParams();
            ctrlLp.gravity = Gravity.TOP | (isLeft ? Gravity.RIGHT : Gravity.LEFT);
            controlsBar.setLayoutParams(ctrlLp);

            FrameLayout.LayoutParams badgeLp = (FrameLayout.LayoutParams) statusBadge.getLayoutParams();
            badgeLp.gravity = Gravity.BOTTOM | (isLeft ? Gravity.RIGHT : Gravity.LEFT);
            badgeLp.bottomMargin = dp(hasNavBar && !isExpressive ? 46 : 16);
            statusBadge.setLayoutParams(badgeLp);
        }

        private void rebuildCapsules() {
            speedDialContainer.removeAllViews();
            capsuleViews.clear();

            List<Md3SpeedDialView.SpeedDialAction> active = getOrderedActiveActions();
            boolean isLeft = AppearanceConfig.fabAlignment() == AppearanceConfig.FAB_ALIGN_LEFT;
            int maxShown = 3;
            int total = active.size();
            int startIndex = Math.max(0, total - maxShown);
            int hiddenCount = startIndex;

            if (hiddenCount > 0) {
                StageCapsuleView morePill = new StageCapsuleView(getContext(),
                        R.drawable.msg_list, "+" + hiddenCount, true);
                capsuleViews.add(morePill);
                speedDialContainer.addView(morePill, LayoutHelper.createLinear(
                        LayoutHelper.WRAP_CONTENT, 28, isLeft ? Gravity.LEFT : Gravity.RIGHT, 0, 0, 0, 5));
            }

            for (int i = startIndex; i < total; i++) {
                Md3SpeedDialView.SpeedDialAction action = active.get(i);
                StageCapsuleView pill = new StageCapsuleView(getContext(), action.iconRes, action.getTitle(), false);
                pill.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    setStageOpen(false, true);
                });
                capsuleViews.add(pill);
                boolean isLast = (i == total - 1);
                speedDialContainer.addView(pill, LayoutHelper.createLinear(
                        LayoutHelper.WRAP_CONTENT, 32, isLeft ? Gravity.LEFT : Gravity.RIGHT, 0, 0, 0, isLast ? 0 : 6));
            }
        }

        private void updateOverlayControls() {
            int accent = accentColor();
            int onAccent = UIUtil.getOnAccentColor(accent);
            int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
            boolean dark = Theme.isCurrentThemeDark();
            int surfacePill = ColorUtils.setAlphaComponent(dark ? 0xFF1F2229 : 0xFFFFFFFF, 224);

            boolean speedDialOn = AppearanceConfig.md3FabSpeedDial();
            previewToggleChip.setVisibility(speedDialOn ? VISIBLE : GONE);
            previewToggleChip.setText(isStageOpen
                    ? ("✕ " + getString(R.string.OEFabPreviewClose))
                    : ("▶ " + getString(R.string.OEFabPreviewOpen)));
            GradientDrawable toggleBg = new GradientDrawable();
            toggleBg.setCornerRadius(dp(14));
            toggleBg.setColor(isStageOpen ? accent : surfacePill);
            toggleBg.setStroke(dp(1), Theme.multAlpha(isStageOpen ? accent : textColor, isStageOpen ? 0f : 0.12f));
            previewToggleChip.setBackground(toggleBg);
            previewToggleChip.setTextColor(isStageOpen ? onAccent : textColor);

            slowMoChip.setVisibility(speedDialOn ? VISIBLE : GONE);
            GradientDrawable slowBg = new GradientDrawable();
            slowBg.setCornerRadius(dp(14));
            slowBg.setColor(slowMoEnabled ? accent : surfacePill);
            slowBg.setStroke(dp(1), Theme.multAlpha(slowMoEnabled ? accent : textColor, slowMoEnabled ? 0f : 0.12f));
            slowMoChip.setBackground(slowBg);
            slowMoChip.setTextColor(slowMoEnabled ? onAccent : textColor);

            boolean fabHidden = NaConfig.INSTANCE.getDisableDialogsFloatingButton().Bool();
            boolean expressiveCameraHidden = highlightCameraNotice && MainTabsUiHelper.isExpressiveToolbar();
            if (fabHidden) {
                statusBadge.setText(getString(R.string.OEFabPreviewHiddenBadge));
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(12));
                bg.setColor(ColorUtils.setAlphaComponent(getThemedColor(Theme.key_text_RedRegular), 220));
                statusBadge.setBackground(bg);
                statusBadge.setTextColor(Color.WHITE);
                statusBadge.setVisibility(VISIBLE);
            } else if (expressiveCameraHidden) {
                statusBadge.setText(getString(R.string.OEFabPreviewCameraHiddenExpressive));
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(12));
                bg.setColor(surfacePill);
                bg.setStroke(dp(1), Theme.multAlpha(textColor, 0.14f));
                statusBadge.setBackground(bg);
                statusBadge.setTextColor(textColor);
                statusBadge.setVisibility(VISIBLE);
            } else if (!isStageOpen && speedDialOn) {
                statusBadge.setText(getString(R.string.OEFabPreviewTapHint));
                GradientDrawable bg = new GradientDrawable();
                bg.setCornerRadius(dp(12));
                bg.setColor(surfacePill);
                bg.setStroke(dp(1), Theme.multAlpha(textColor, 0.10f));
                statusBadge.setBackground(bg);
                statusBadge.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText));
                statusBadge.setVisibility(VISIBLE);
            } else {
                statusBadge.setVisibility(GONE);
            }
        }
    }

    private static int scaledFabDp(int rawDp) {
        return Math.round(Math.max(32f, Math.min(68f, rawDp * 0.78f)));
    }

    private static int scaledSubFabDp(int rawDp) {
        return Math.round(Math.max(26f, Math.min(54f, rawDp * 0.76f)));
    }

    private class MockChatBackgroundView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint subPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();

        public MockChatBackgroundView(Context context) {
            super(context);
            textPaint.setTextSize(dp(12.5f));
            textPaint.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            subPaint.setTextSize(dp(11f));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            int bg = getThemedColor(Theme.key_windowBackgroundWhite);
            int primaryText = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
            int grayText = getThemedColor(Theme.key_windowBackgroundWhiteGrayText2);
            int accent = accentColor();
            boolean dark = Theme.isCurrentThemeDark();

            // Chat list canvas background
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(ColorUtils.blendARGB(bg, dark ? Color.BLACK : accent, dark ? 0.18f : 0.03f));
            canvas.drawRect(0, 0, w, h, paint);

            // 3 compact mock chat rows
            String[] names = {
                    getString(R.string.OEFabPreviewChat1),
                    getString(R.string.OEFabPreviewChat2),
                    getString(R.string.OEFabPreviewChat3)
            };
            String[] msgs = {
                    getString(R.string.OEFabPreviewMsg1),
                    getString(R.string.OEFabPreviewMsg2),
                    getString(R.string.OEFabPreviewMsg3)
            };
            int[] avatarColors = {
                    ColorUtils.blendARGB(accent, 0xFF42A5F5, 0.35f),
                    ColorUtils.blendARGB(accent, 0xFFAB47BC, 0.45f),
                    ColorUtils.blendARGB(accent, 0xFF26A69A, 0.45f)
            };

            textPaint.setColor(Theme.multAlpha(primaryText, 0.82f));
            subPaint.setColor(Theme.multAlpha(grayText, 0.85f));
            float rowStartY = dp(44);
            float rowStep = dp(46);
            for (int i = 0; i < 3; i++) {
                float cy = rowStartY + i * rowStep + dp(16);
                paint.setColor(avatarColors[i]);
                canvas.drawCircle(dp(28), cy, dp(16), paint);
                canvas.drawText(names[i], dp(54), cy - dp(2), textPaint);
                canvas.drawText(msgs[i], dp(54), cy + dp(13), subPaint);
                if (i < 2) {
                    paint.setColor(Theme.multAlpha(primaryText, 0.06f));
                    canvas.drawRect(dp(54), cy + dp(23), w - dp(14), cy + dp(23.7f), paint);
                }
            }

            // Bottom NavBar silhouette reflecting real MainTabsLayout mode
            if (MainTabsLayout.isBottomNavigationVisible()) {
                boolean expressive = MainTabsUiHelper.isExpressiveToolbar();
                boolean floating = MainTabsLayout.isBottomNavigationFloating() || AppearanceConfig.iosNavigationBarStyle.Bool();
                boolean m3 = AppearanceConfig.newNavigationBarStyle.Bool() && !floating && !expressive;
                boolean fabLeft = AppearanceConfig.fabAlignment() == AppearanceConfig.FAB_ALIGN_LEFT;

                int barBg = ColorUtils.blendARGB(bg, primaryText, dark ? 0.08f : 0.04f);
                int activePill = Theme.multAlpha(accent, dark ? 0.28f : 0.16f);

                if (expressive) {
                    float fabReserve = dp(76);
                    float left = fabLeft ? fabReserve : dp(12);
                    float right = fabLeft ? (w - dp(12)) : (w - fabReserve);
                    float bottom = h - dp(10);
                    float top = bottom - dp(38);
                    rect.set(left, top, right, bottom);
                    paint.setColor(barBg);
                    canvas.drawRoundRect(rect, dp(19), dp(19), paint);
                    drawNavDots(canvas, left, right, (top + bottom) / 2f, activePill, accent, grayText, 3);
                } else if (floating) {
                    float left = dp(24);
                    float right = w - dp(24);
                    float bottom = h - dp(8);
                    float top = bottom - dp(32);
                    rect.set(left, top, right, bottom);
                    paint.setColor(barBg);
                    canvas.drawRoundRect(rect, dp(16), dp(16), paint);
                    drawNavDots(canvas, left, right, (top + bottom) / 2f, activePill, accent, grayText, 4);
                } else {
                    float top = h - dp(36);
                    paint.setColor(barBg);
                    canvas.drawRect(0, top, w, h, paint);
                    paint.setColor(Theme.multAlpha(primaryText, 0.07f));
                    canvas.drawRect(0, top, w, top + dp(0.7f), paint);
                    drawNavDots(canvas, dp(16), w - dp(16), top + dp(18), m3 ? activePill : 0, accent, grayText, 4);
                }
            }
        }

        private void drawNavDots(Canvas canvas, float left, float right, float cy, int pillColor, int accent, int inactive, int count) {
            float span = (right - left) / count;
            for (int i = 0; i < count; i++) {
                float cx = left + span * (i + 0.5f);
                if (i == 0 && pillColor != 0) {
                    paint.setColor(pillColor);
                    rect.set(cx - dp(16), cy - dp(9), cx + dp(16), cy + dp(9));
                    canvas.drawRoundRect(rect, dp(9), dp(9), paint);
                }
                paint.setColor(i == 0 ? accent : Theme.multAlpha(inactive, 0.65f));
                canvas.drawCircle(cx, cy, dp(4), paint);
            }
        }
    }

    private class StageCapsuleView extends LinearLayout {
        private final ImageView iconView;
        private final TextView labelView;

        public StageCapsuleView(Context context, int iconRes, String title, boolean compactBadge) {
            super(context);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(compactBadge ? 10 : 12), 0, dp(compactBadge ? 10 : 14), 0);

            int style = AppearanceConfig.md3FabItemStyle();
            int accent = accentColor();
            boolean dark = Theme.isCurrentThemeDark();
            int bgColor;
            int fgColor;
            int strokeColor = 0;
            float radiusDp = (style == AppearanceConfig.FAB_ITEM_STYLE_CARD) ? 10f : 17f;

            if (style == AppearanceConfig.FAB_ITEM_STYLE_FILLED_TONAL) {
                bgColor = accent;
                fgColor = UIUtil.getOnAccentColor(accent);
            } else if (style == AppearanceConfig.FAB_ITEM_STYLE_CARD) {
                bgColor = getThemedColor(Theme.key_dialogBackground);
                fgColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
                strokeColor = Theme.multAlpha(fgColor, 0.08f);
            } else if (style == AppearanceConfig.FAB_ITEM_STYLE_OUTLINE) {
                bgColor = ColorUtils.setAlphaComponent(getThemedColor(Theme.key_dialogBackground), dark ? 195 : 225);
                fgColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
                strokeColor = ColorUtils.setAlphaComponent(accent, 190);
            } else {
                // Default Capsule (MD3 primary container tone)
                bgColor = AppearanceConfig.resolveThemeToken("primary_container",
                        ColorUtils.blendARGB(getThemedColor(Theme.key_windowBackgroundWhite), accent, dark ? 0.34f : 0.16f));
                fgColor = AppearanceConfig.resolveThemeToken("on_primary_container",
                        UIUtil.getOnAccentColor(bgColor));
            }

            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(radiusDp));
            bg.setColor(bgColor);
            if (strokeColor != 0) {
                bg.setStroke(dp(1.25f), strokeColor);
            }
            setBackground(bg);
            setElevation(dp(2));

            iconView = new ImageView(context);
            iconView.setImageResource(iconRes);
            iconView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            int iconTint = (style == AppearanceConfig.FAB_ITEM_STYLE_CARD || style == AppearanceConfig.FAB_ITEM_STYLE_OUTLINE)
                    ? accent : fgColor;
            iconView.setColorFilter(new PorterDuffColorFilter(iconTint, PorterDuff.Mode.SRC_IN));
            addView(iconView, LayoutHelper.createLinear(15, 15, Gravity.CENTER_VERTICAL, 0, 0, 7, 0));

            labelView = new TextView(context);
            labelView.setText(title);
            labelView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, compactBadge ? 11.5f : 12.5f);
            labelView.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            labelView.setTextColor(fgColor);
            labelView.setSingleLine(true);
            labelView.setEllipsize(TextUtils.TruncateAt.END);
            labelView.setMaxWidth(dp(150));
            addView(labelView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        }
    }

    /**
     * Morphing FAB widget used on the live stage for both Main FAB and Camera sub-FAB.
     * Fixes the legacy icon color bug by preserving raw bgColorCode separately from resolved ARGB.
     */
    private static class MorphingFabView extends View {

        private final boolean isCamera;
        private int fromShapeId = 1;
        private int targetShapeId = 1;
        private float morphProgress = 1f;

        private int fromSizeDp = 56;
        private int targetSizeDp = 56;

        private int fromBgColor;
        private int targetBgColor;
        private int fromIconColor;
        private int targetIconColor;

        private float currentRotation = 0f;
        private float targetRotation = 0f;
        private boolean usePlusIcon = true;
        private boolean glassLook = false;

        private long animDuration = 260L;
        private TimeInterpolator animInterpolator = CubicBezierInterpolator.EASE_OUT_QUINT;
        private ValueAnimator animator;

        private final Paint shapePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint glassStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private Drawable iconDrawable;
        private int loadedIconRes = 0;

        public MorphingFabView(Context context, boolean isCamera) {
            super(context);
            this.isCamera = isCamera;
            shapePaint.setStyle(Paint.Style.FILL);
            glassStrokePaint.setStyle(Paint.Style.STROKE);
            glassStrokePaint.setStrokeWidth(dp(1.25f));
            setClickable(true);
            setFocusable(true);
            setElevation(dp(4));
        }

        public void setAnimParams(long durationMs, TimeInterpolator interpolator) {
            this.animDuration = durationMs;
            this.animInterpolator = interpolator;
        }

        public void setGlassLook(boolean glass) {
            if (this.glassLook != glass) {
                this.glassLook = glass;
                invalidate();
            }
        }

        public void updateAppearance(int shapeId, int sizeDp, int bgColorCode, int iconColorCode,
                                     float rotation, boolean speedDialEnabled, boolean animated) {
            if (shapeId < 0 || shapeId >= Md3AvatarShapes.SHAPES_COUNT) shapeId = 0;
            int desiredIconRes = isCamera ? R.drawable.camera
                    : (speedDialEnabled ? R.drawable.baseline_add_24 : R.drawable.msg_edit);
            if (desiredIconRes != loadedIconRes || iconDrawable == null) {
                loadedIconRes = desiredIconRes;
                usePlusIcon = speedDialEnabled;
                try {
                    Drawable d = ContextCompat.getDrawable(getContext(), desiredIconRes);
                    iconDrawable = d != null ? d.mutate() : null;
                } catch (Throwable ignored) {
                    iconDrawable = null;
                }
            }

            int defBg = accentColor();
            int resolvedBg = UIUtil.resolveFabColor(bgColorCode, defBg);
            int resolvedIcon = UIUtil.resolveFabIconColor(bgColorCode, iconColorCode, UIUtil.getOnAccentColor(resolvedBg));

            if (!animated) {
                if (animator != null) {
                    animator.cancel();
                }
                fromShapeId = targetShapeId = shapeId;
                fromSizeDp = targetSizeDp = sizeDp;
                fromBgColor = targetBgColor = resolvedBg;
                fromIconColor = targetIconColor = resolvedIcon;
                currentRotation = targetRotation = rotation;
                morphProgress = 1f;
                invalidate();
                return;
            }

            fromShapeId = targetShapeId;
            targetShapeId = shapeId;
            fromSizeDp = targetSizeDp;
            targetSizeDp = sizeDp;
            fromBgColor = targetBgColor != 0 ? targetBgColor : resolvedBg;
            targetBgColor = resolvedBg;
            fromIconColor = targetIconColor != 0 ? targetIconColor : resolvedIcon;
            targetIconColor = resolvedIcon;
            final float startRot = currentRotation;
            targetRotation = rotation;

            if (animator != null) {
                animator.cancel();
            }
            morphProgress = 0f;
            animator = ValueAnimator.ofFloat(0f, 1f);
            animator.setDuration(animDuration);
            animator.setInterpolator(animInterpolator);
            animator.addUpdateListener(a -> {
                float raw = (Float) a.getAnimatedValue();
                morphProgress = Math.max(0f, Math.min(1f, raw));
                currentRotation = startRot + (targetRotation - startRot) * raw;
                invalidate();
            });
            animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    fromShapeId = targetShapeId;
                    fromSizeDp = targetSizeDp;
                    fromBgColor = targetBgColor;
                    fromIconColor = targetIconColor;
                    currentRotation = targetRotation;
                    morphProgress = 1f;
                    invalidate();
                }
            });
            animator.start();
        }

        @Override
        protected void onDetachedFromWindow() {
            super.onDetachedFromWindow();
            if (animator != null) {
                animator.cancel();
                animator = null;
            }
        }

        @Override
        protected void onDraw(Canvas canvas) {
            int w = getWidth();
            int h = getHeight();
            if (w <= 0 || h <= 0) return;

            float curRawDp = fromSizeDp + (targetSizeDp - fromSizeDp) * morphProgress;
            float drawPx = dp(isCamera ? scaledSubFabDp(Math.round(curRawDp)) : scaledFabDp(Math.round(curRawDp)));
            drawPx = Math.min(drawPx, Math.min(w, h) - dp(4));
            float left = (w - drawPx) / 2f;
            float top = (h - drawPx) / 2f;

            Path path = (morphProgress >= 1f || fromShapeId == targetShapeId)
                    ? Md3AvatarShapes.getShapePath(targetShapeId, left, top, drawPx, drawPx)
                    : Md3AvatarShapes.getMorphPath(fromShapeId, targetShapeId, morphProgress, left, top, drawPx, drawPx);

            int bg = (morphProgress >= 1f || fromBgColor == targetBgColor)
                    ? (targetBgColor != 0 ? targetBgColor : accentColor())
                    : ColorUtils.blendARGB(fromBgColor, targetBgColor, morphProgress);

            if (glassLook) {
                shapePaint.setColor(ColorUtils.setAlphaComponent(bg, 196));
                canvas.drawPath(path, shapePaint);
                glassStrokePaint.setColor(ColorUtils.setAlphaComponent(Color.WHITE, Theme.isCurrentThemeDark() ? 110 : 165));
                canvas.drawPath(path, glassStrokePaint);
            } else {
                shapePaint.setColor(bg);
                canvas.drawPath(path, shapePaint);
            }

            if (iconDrawable != null) {
                int iconPx = Math.round(drawPx * (usePlusIcon && !isCamera ? 0.48f : 0.44f));
                float cx = left + drawPx / 2f;
                float cy = top + drawPx / 2f;
                iconDrawable.setBounds(
                        Math.round(cx - iconPx / 2f),
                        Math.round(cy - iconPx / 2f),
                        Math.round(cx + iconPx / 2f),
                        Math.round(cy + iconPx / 2f));
                int ic = (morphProgress >= 1f || fromIconColor == targetIconColor)
                        ? (targetIconColor != 0 ? targetIconColor : UIUtil.getOnAccentColor(bg))
                        : ColorUtils.blendARGB(fromIconColor, targetIconColor, morphProgress);
                iconDrawable.setColorFilter(new PorterDuffColorFilter(ic, PorterDuff.Mode.SRC_IN));

                if (Math.abs(currentRotation) > 0.01f) {
                    canvas.save();
                    canvas.rotate(currentRotation, cx, cy);
                    iconDrawable.draw(canvas);
                    canvas.restore();
                } else {
                    iconDrawable.draw(canvas);
                }
            }
        }
    }

    // =========================================================================================
    // 2. THREE-TAB STUDIO CONTROLLER (Appearance | Motion & Layout | Speed-Dial)
    // =========================================================================================

    private class StudioTabsController {

        final FrameLayout tabBarContainer;
        final LinearLayout contentHost;

        private final TextView[] tabButtons = new TextView[3];
        private final LinearLayout[] tabPanels = new LinearLayout[3];
        private int selectedTab = TAB_APPEARANCE;

        // Tab 1: Appearance
        private int selectedMode = MODE_RESTING;
        private final LinearLayout[] modeChips = new LinearLayout[3];
        private TextView shapeTitleView;
        private TextView shapeSubtitleView;
        private RecyclerListView carouselView;
        private LinearLayoutManager carouselLayoutManager;
        private ShapeCarouselAdapter carouselAdapter;
        private AvatarCornersSeekBar mainSizeSeekBar;
        private AvatarCornersSeekBar cameraSizeSeekBar;
        private LinearLayout bgColorSwatches;
        private LinearLayout iconColorSwatches;

        // Tab 2: Motion & Layout
        private Switch showFabSwitch;
        private Switch speedDialSwitch;
        private Switch glassFabSwitch;
        private TextView alignRightChip;
        private TextView alignLeftChip;
        private TextView cameraCenterChip;
        private TextView cameraEdgeChip;
        private final TextView[] curveChips = new TextView[4];
        private AvatarCornersSeekBar animSpeedSeekBar;

        // Tab 3: Speed-Dial Menu
        private final TextView[] styleChips = new TextView[4];
        private RecyclerView menuItemsRecycler;
        private MenuItemsAdapter menuItemsAdapter;
        private ItemTouchHelper itemTouchHelper;

        StudioTabsController(Context context) {
            tabBarContainer = new FrameLayout(context);
            tabBarContainer.setPadding(dp(14), dp(4), dp(14), dp(10));

            LinearLayout segGroup = new LinearLayout(context);
            segGroup.setOrientation(LinearLayout.HORIZONTAL);
            segGroup.setPadding(dp(4), dp(4), dp(4), dp(4));
            tabBarContainer.addView(segGroup, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, 42));

            int[] tabTitles = {R.string.OEFabTabAppearance, R.string.OEFabTabMotion, R.string.OEFabTabMenu};
            for (int i = 0; i < 3; i++) {
                final int tabIdx = i;
                TextView btn = new TextView(context);
                btn.setText(getString(tabTitles[i]));
                btn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
                btn.setGravity(Gravity.CENTER);
                btn.setSingleLine(true);
                btn.setEllipsize(TextUtils.TruncateAt.END);
                btn.setOnClickListener(v -> selectTab(tabIdx));
                tabButtons[i] = btn;
                segGroup.addView(btn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.MATCH_PARENT, 1f));
            }

            contentHost = new LinearLayout(context);
            contentHost.setOrientation(LinearLayout.VERTICAL);
            contentHost.setPadding(0, dp(10), 0, dp(24));

            tabPanels[TAB_APPEARANCE] = buildAppearanceTab(context);
            tabPanels[TAB_MOTION] = buildMotionTab(context);
            tabPanels[TAB_MENU] = buildMenuTab(context);

            for (LinearLayout panel : tabPanels) {
                contentHost.addView(panel, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            }
        }

        private LinearLayout createCard(Context context) {
            LinearLayout card = new LinearLayout(context);
            card.setOrientation(LinearLayout.VERTICAL);
            card.setPadding(0, dp(12), 0, dp(12));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(Math.max(12, AppearanceConfig.sectionRadius())));
            bg.setColor(getThemedColor(Theme.key_windowBackgroundWhite));
            card.setBackground(bg);
            return card;
        }

        private TextView createSectionLabel(Context context, int resId) {
            TextView tv = new TextView(context);
            tv.setText(getString(resId));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            tv.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            tv.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlueHeader));
            return tv;
        }

        private TextView createChip(Context context, int textRes) {
            TextView chip = new TextView(context);
            chip.setText(getString(textRes));
            chip.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
            chip.setGravity(Gravity.CENTER);
            chip.setSingleLine(true);
            chip.setPadding(dp(12), dp(6), dp(12), dp(6));
            chip.setClickable(true);
            chip.setFocusable(true);
            return chip;
        }

        private LinearLayout createToggleRow(Context context, int titleRes, boolean initial, Utilities.Callback<Boolean> onToggle, Switch[] outSwitch) {
            LinearLayout row = new LinearLayout(context);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(16), dp(10), dp(16), dp(10));
            row.setBackground(Theme.getSelectorDrawable(false));

            TextView tv = new TextView(context);
            tv.setText(getString(titleRes));
            tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            tv.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            row.addView(tv, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));

            Switch sw = new Switch(context, getResourceProvider());
            sw.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked,
                    Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
            sw.setChecked(initial, false);
            row.addView(sw, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

            row.setOnClickListener(v -> {
                boolean next = !sw.isChecked();
                sw.setChecked(next, true);
                onToggle.run(next);
            });
            if (outSwitch != null && outSwitch.length > 0) {
                outSwitch[0] = sw;
            }
            return row;
        }

        // ---- Tab 1: Appearance ----
        private LinearLayout buildAppearanceTab(Context context) {
            LinearLayout panel = new LinearLayout(context);
            panel.setOrientation(LinearLayout.VERTICAL);

            LinearLayout card = createCard(context);
            panel.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 0));

            // State pills (Resting / Expanded / Camera)
            HorizontalScrollView modeScroll = new HorizontalScrollView(context);
            modeScroll.setHorizontalScrollBarEnabled(false);
            modeScroll.setClipToPadding(false);
            modeScroll.setPadding(dp(16), 0, dp(16), 0);

            LinearLayout modeRow = new LinearLayout(context);
            modeRow.setOrientation(LinearLayout.HORIZONTAL);
            int[] modeTitles = {R.string.OEFabStateResting, R.string.OEFabStateExpanded, R.string.OEFabStateCamera};
            int[] modeIcons = {R.drawable.msg_edit, R.drawable.msg_close, R.drawable.camera};
            for (int i = 0; i < 3; i++) {
                final int idx = i;
                LinearLayout chip = new LinearLayout(context);
                chip.setOrientation(LinearLayout.HORIZONTAL);
                chip.setGravity(Gravity.CENTER_VERTICAL);
                chip.setPadding(dp(12), dp(7), dp(14), dp(7));

                ImageView iv = new ImageView(context);
                iv.setImageResource(modeIcons[i]);
                iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                chip.addView(iv, LayoutHelper.createLinear(17, 17, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));

                TextView tv = new TextView(context);
                tv.setText(getString(modeTitles[i]));
                tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
                tv.setSingleLine(true);
                chip.addView(tv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

                chip.setOnClickListener(v -> selectMode(idx, true));
                modeChips[i] = chip;
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(34));
                if (i < 2) lp.rightMargin = dp(8);
                modeRow.addView(chip, lp);
            }
            modeScroll.addView(modeRow);
            card.addView(modeScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

            // Shape title & subtitle
            shapeTitleView = new TextView(context);
            shapeTitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 18);
            shapeTitleView.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            shapeTitleView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            shapeTitleView.setGravity(Gravity.CENTER);
            card.addView(shapeTitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 0, 16, 0));

            shapeSubtitleView = new TextView(context);
            shapeSubtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            shapeSubtitleView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
            shapeSubtitleView.setGravity(Gravity.CENTER);
            card.addView(shapeSubtitleView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 2, 16, 10));

            // 44-shape carousel
            carouselView = new RecyclerListView(context) {
                private float sx, sy;

                @Override
                public boolean onInterceptTouchEvent(MotionEvent e) {
                    if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        sx = e.getX();
                        sy = e.getY();
                        if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                    } else if (e.getActionMasked() == MotionEvent.ACTION_MOVE) {
                        if (getParent() != null) {
                            getParent().requestDisallowInterceptTouchEvent(Math.abs(e.getX() - sx) >= Math.abs(e.getY() - sy) * 0.7f);
                        }
                    }
                    return super.onInterceptTouchEvent(e);
                }
            };
            carouselView.setClipToPadding(false);
            carouselView.setPadding(dp(12), 0, dp(12), 0);
            carouselView.setHorizontalScrollBarEnabled(false);
            carouselView.setItemAnimator(null);
            carouselLayoutManager = new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false);
            carouselView.setLayoutManager(carouselLayoutManager);
            carouselAdapter = new ShapeCarouselAdapter();
            carouselView.setAdapter(carouselAdapter);
            carouselView.setOnItemClickListener((view, position) -> {
                if (position >= 0 && position < Md3AvatarShapes.SHAPES_COUNT) {
                    applyShapeForCurrentMode(position);
                    updateShapeLabels();
                    carouselAdapter.notifyDataSetChanged();
                    liveStage.syncFromConfig(true);
                    notifyFabChanged();
                }
            });
            card.addView(carouselView, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 84));

            // Dynamic-range size sliders (36..96 dp for Main, 28..72 dp for Camera)
            card.addView(createSectionLabel(context, R.string.OEFabSectionSize),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 12, 18, 0));

            mainSizeSeekBar = new AvatarCornersSeekBar(context, value -> {
                applySizeForCurrentMode(value);
                updateShapeLabels();
                liveStage.syncFromConfig(true);
                notifyFabChanged();
            }, 36, 96, getString(R.string.OEFabSizeLabel), "36 dp", "96 dp");
            mainSizeSeekBar.setValueSuffix("dp");
            card.addView(mainSizeSeekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            cameraSizeSeekBar = new AvatarCornersSeekBar(context, value -> {
                AppearanceConfig.subFabSize.setConfigInt(value);
                updateShapeLabels();
                liveStage.syncFromConfig(true);
                notifyFabChanged();
            }, 28, 72, getString(R.string.OEFabSizeLabel), "28 dp", "72 dp");
            cameraSizeSeekBar.setValueSuffix("dp");
            cameraSizeSeekBar.setVisibility(View.GONE);
            card.addView(cameraSizeSeekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            // Background color swatches
            card.addView(createSectionLabel(context, R.string.OEFabSectionBgColor),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 8, 18, 8));

            HorizontalScrollView bgScroll = new HorizontalScrollView(context);
            bgScroll.setHorizontalScrollBarEnabled(false);
            bgScroll.setClipToPadding(false);
            bgScroll.setPadding(dp(16), 0, dp(16), 0);
            bgColorSwatches = new LinearLayout(context);
            bgColorSwatches.setOrientation(LinearLayout.HORIZONTAL);
            bgColorSwatches.setGravity(Gravity.CENTER_VERTICAL);
            bgScroll.addView(bgColorSwatches);
            card.addView(bgScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));

            // Icon color swatches
            card.addView(createSectionLabel(context, R.string.OEFabSectionIconColor),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 2, 18, 8));

            HorizontalScrollView icScroll = new HorizontalScrollView(context);
            icScroll.setHorizontalScrollBarEnabled(false);
            icScroll.setClipToPadding(false);
            icScroll.setPadding(dp(16), 0, dp(16), 0);
            iconColorSwatches = new LinearLayout(context);
            iconColorSwatches.setOrientation(LinearLayout.HORIZONTAL);
            iconColorSwatches.setGravity(Gravity.CENTER_VERTICAL);
            icScroll.addView(iconColorSwatches);
            card.addView(icScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

            return panel;
        }

        // ---- Tab 2: Motion & Layout ----
        private LinearLayout buildMotionTab(Context context) {
            LinearLayout panel = new LinearLayout(context);
            panel.setOrientation(LinearLayout.VERTICAL);

            // Card A: Visibility & Material
            LinearLayout visCard = createCard(context);
            visCard.addView(createSectionLabel(context, R.string.OEFabSectionVisibility),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 0, 18, 4));

            Switch[] swRef = new Switch[1];
            visCard.addView(createToggleRow(context, R.string.OEFabShowMain,
                    !NaConfig.INSTANCE.getDisableDialogsFloatingButton().Bool(),
                    show -> {
                        NaConfig.INSTANCE.getDisableDialogsFloatingButton().setConfigBool(!show);
                        liveStage.syncFromConfig(true);
                        notifyFabChanged();
                    }, swRef));
            showFabSwitch = swRef[0];

            visCard.addView(createToggleRow(context, R.string.OEAppearanceMd3SpeedDial,
                    AppearanceConfig.md3FabSpeedDial(),
                    enabled -> {
                        AppearanceConfig.md3FabSpeedDial.setConfigBool(enabled);
                        liveStage.syncFromConfig(true);
                        if (enabled) {
                            liveStage.replayOpenAnimation();
                        }
                        notifyFabChanged();
                    }, swRef));
            speedDialSwitch = swRef[0];

            visCard.addView(createToggleRow(context, R.string.OEFabGlassEffect,
                    LiquidGlassConfig.glassFab,
                    enabled -> {
                        LiquidGlassConfig.putBoolean("glassFab", enabled);
                        liveStage.syncFromConfig(true);
                        notifyFabChanged();
                    }, swRef));
            glassFabSwitch = swRef[0];
            panel.addView(visCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 12));

            // Card B: Placement & Alignment
            LinearLayout placeCard = createCard(context);
            placeCard.addView(createSectionLabel(context, R.string.OEFabSectionPlacement),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 0, 18, 10));

            LinearLayout sideRow = new LinearLayout(context);
            sideRow.setOrientation(LinearLayout.HORIZONTAL);
            sideRow.setGravity(Gravity.CENTER_VERTICAL);
            sideRow.setPadding(dp(16), 0, dp(16), 0);

            TextView sideLabel = new TextView(context);
            sideLabel.setText(getString(R.string.OEFabScreenSide));
            sideLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
            sideLabel.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            sideRow.addView(sideLabel, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

            alignRightChip = createChip(context, R.string.OEFabAlignRight);
            alignLeftChip = createChip(context, R.string.OEFabAlignLeft);
            alignRightChip.setOnClickListener(v -> {
                AppearanceConfig.fabAlignment.setConfigInt(AppearanceConfig.FAB_ALIGN_RIGHT);
                updateAlignmentChips();
                liveStage.syncFromConfig(true);
                notifyFabChanged();
            });
            alignLeftChip.setOnClickListener(v -> {
                AppearanceConfig.fabAlignment.setConfigInt(AppearanceConfig.FAB_ALIGN_LEFT);
                updateAlignmentChips();
                liveStage.syncFromConfig(true);
                notifyFabChanged();
            });
            sideRow.addView(alignRightChip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 32, 0, 0, 6, 0));
            sideRow.addView(alignLeftChip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 32));
            placeCard.addView(sideRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

            LinearLayout camRow = new LinearLayout(context);
            camRow.setOrientation(LinearLayout.HORIZONTAL);
            camRow.setGravity(Gravity.CENTER_VERTICAL);
            camRow.setPadding(dp(16), 0, dp(16), 0);

            TextView camLabel = new TextView(context);
            camLabel.setText(getString(R.string.OEFabCameraAlign));
            camLabel.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
            camLabel.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteBlackText));
            camRow.addView(camLabel, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

            cameraCenterChip = createChip(context, R.string.OEFabCameraCenter);
            cameraEdgeChip = createChip(context, R.string.OEFabCameraEdge);
            cameraCenterChip.setOnClickListener(v -> {
                AppearanceConfig.subFabAlignment.setConfigInt(AppearanceConfig.SUB_FAB_ALIGN_CENTER);
                updateAlignmentChips();
                liveStage.syncFromConfig(true);
                notifyFabChanged();
            });
            cameraEdgeChip.setOnClickListener(v -> {
                AppearanceConfig.subFabAlignment.setConfigInt(AppearanceConfig.SUB_FAB_ALIGN_EDGE);
                updateAlignmentChips();
                liveStage.syncFromConfig(true);
                notifyFabChanged();
            });
            camRow.addView(cameraCenterChip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 32, 0, 0, 6, 0));
            camRow.addView(cameraEdgeChip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 32));
            placeCard.addView(camRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            panel.addView(placeCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 12));

            // Card C: Speed-Dial Animation Curve & Speed
            LinearLayout animCard = createCard(context);
            animCard.addView(createSectionLabel(context, R.string.OEFabSectionAnimation),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 0, 18, 10));

            HorizontalScrollView curveScroll = new HorizontalScrollView(context);
            curveScroll.setHorizontalScrollBarEnabled(false);
            curveScroll.setClipToPadding(false);
            curveScroll.setPadding(dp(16), 0, dp(16), 0);

            LinearLayout curveRow = new LinearLayout(context);
            curveRow.setOrientation(LinearLayout.HORIZONTAL);
            int[] curveTitles = {
                    R.string.OEFabAnimCurveSpring,
                    R.string.OEFabAnimCurveSmooth,
                    R.string.OEFabAnimCurveCascade,
                    R.string.OEFabAnimCurveSnap
            };
            for (int i = 0; i < 4; i++) {
                final int curveId = i;
                TextView chip = createChip(context, curveTitles[i]);
                chip.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    setFabAnimStyle(curveId);
                    updateCurveChips();
                    liveStage.replayOpenAnimation();
                });
                curveChips[i] = chip;
                curveRow.addView(chip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 34, 0, 0, i < 3 ? 8 : 0, 0));
            }
            curveScroll.addView(curveRow);
            animCard.addView(curveScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 6));

            animSpeedSeekBar = new AvatarCornersSeekBar(context, val -> {
                setFabAnimSpeedPercent(val);
                liveStage.replayOpenAnimation();
            }, 50, 200, getString(R.string.OEFabAnimSpeed), "0.5x", "2.0x");
            animSpeedSeekBar.setValueSuffix("%");
            animSpeedSeekBar.setValue(getFabAnimSpeedPercent());
            animCard.addView(animSpeedSeekBar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            panel.addView(animCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 12));

            // Card D: Reset button
            LinearLayout resetCard = createCard(context);
            resetCard.setPadding(0, dp(4), 0, dp(4));
            TextView resetBtn = new TextView(context);
            resetBtn.setText(getString(R.string.OEFabReset));
            resetBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            resetBtn.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            resetBtn.setTextColor(getThemedColor(Theme.key_text_RedBold));
            resetBtn.setGravity(Gravity.CENTER);
            resetBtn.setPadding(dp(16), dp(12), dp(16), dp(12));
            resetBtn.setBackground(Theme.getSelectorDrawable(false));
            resetBtn.setOnClickListener(v -> resetAllFabSettings());
            resetCard.addView(resetBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            panel.addView(resetCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 0));

            return panel;
        }

        // ---- Tab 3: Speed-Dial Menu ----
        private LinearLayout buildMenuTab(Context context) {
            LinearLayout panel = new LinearLayout(context);
            panel.setOrientation(LinearLayout.VERTICAL);

            // Card A: Capsule Style
            LinearLayout styleCard = createCard(context);
            styleCard.addView(createSectionLabel(context, R.string.OEFabSectionMenuStyle),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 0, 18, 10));

            HorizontalScrollView styleScroll = new HorizontalScrollView(context);
            styleScroll.setHorizontalScrollBarEnabled(false);
            styleScroll.setClipToPadding(false);
            styleScroll.setPadding(dp(16), 0, dp(16), 0);

            LinearLayout styleRow = new LinearLayout(context);
            styleRow.setOrientation(LinearLayout.HORIZONTAL);
            int[] styleTitles = {
                    R.string.OEFabStyleCapsule,
                    R.string.OEFabStyleCard,
                    R.string.OEFabStyleTonal,
                    R.string.OEFabStyleOutline
            };
            int[] styleValues = {
                    AppearanceConfig.FAB_ITEM_STYLE_CAPSULE,
                    AppearanceConfig.FAB_ITEM_STYLE_CARD,
                    AppearanceConfig.FAB_ITEM_STYLE_FILLED_TONAL,
                    AppearanceConfig.FAB_ITEM_STYLE_OUTLINE
            };
            for (int i = 0; i < 4; i++) {
                final int styleVal = styleValues[i];
                TextView chip = createChip(context, styleTitles[i]);
                chip.setOnClickListener(v -> {
                    v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    AppearanceConfig.md3FabItemStyle.setConfigInt(styleVal);
                    updateStyleChips();
                    liveStage.syncFromConfig(false);
                    if (AppearanceConfig.md3FabSpeedDial()) {
                        liveStage.setStageOpen(true, false);
                    }
                    notifyFabChanged();
                });
                styleChips[i] = chip;
                styleRow.addView(chip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 34, 0, 0, i < 3 ? 8 : 0, 0));
            }
            styleScroll.addView(styleRow);
            styleCard.addView(styleScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            panel.addView(styleCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 12));

            // Card B: Inline Drag-to-Reorder Actions List
            LinearLayout itemsCard = createCard(context);
            itemsCard.addView(createSectionLabel(context, R.string.OEFabSectionMenuItems),
                    LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 0, 18, 2));

            TextView dragHint = new TextView(context);
            dragHint.setText(getString(R.string.OEFabDragHint));
            dragHint.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            dragHint.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
            itemsCard.addView(dragHint, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 18, 0, 18, 8));

            menuItemsRecycler = new RecyclerView(context);
            menuItemsRecycler.setLayoutManager(new LinearLayoutManager(context));
            menuItemsRecycler.setNestedScrollingEnabled(false);
            menuItemsAdapter = new MenuItemsAdapter();
            menuItemsRecycler.setAdapter(menuItemsAdapter);

            itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                    ItemTouchHelper.UP | ItemTouchHelper.DOWN, 0) {
                @Override
                public boolean onMove(@NonNull RecyclerView recyclerView,
                                      @NonNull RecyclerView.ViewHolder viewHolder,
                                      @NonNull RecyclerView.ViewHolder target) {
                    int from = viewHolder.getAdapterPosition();
                    int to = target.getAdapterPosition();
                    return menuItemsAdapter.onItemMove(from, to);
                }

                @Override
                public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                }

                @Override
                public boolean isLongPressDragEnabled() {
                    return false;
                }
            });
            itemTouchHelper.attachToRecyclerView(menuItemsRecycler);
            itemsCard.addView(menuItemsRecycler, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            // + Add Custom Action button
            LinearLayout addRow = new LinearLayout(context);
            addRow.setOrientation(LinearLayout.HORIZONTAL);
            addRow.setGravity(Gravity.CENTER);
            addRow.setPadding(dp(16), dp(12), dp(16), dp(6));
            addRow.setBackground(Theme.getSelectorDrawable(false));

            ImageView addIv = new ImageView(context);
            addIv.setImageResource(R.drawable.msg_add);
            addIv.setColorFilter(new PorterDuffColorFilter(accentColor(), PorterDuff.Mode.SRC_IN));
            addRow.addView(addIv, LayoutHelper.createLinear(20, 20, Gravity.CENTER_VERTICAL, 0, 0, 8, 0));

            TextView addTv = new TextView(context);
            addTv.setText(getString(R.string.OEFabAddCustom));
            addTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
            addTv.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            addTv.setTextColor(accentColor());
            addRow.addView(addTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

            addRow.setOnClickListener(v -> showEditActionSheet(null));
            itemsCard.addView(addRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 4, 0, 0));

            panel.addView(itemsCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 12, 0, 12, 0));
            return panel;
        }

        void bindAll() {
            tabBarContainer.setBackgroundColor(getThemedColor(Theme.key_windowBackgroundWhite));
            LinearLayout segGroup = (LinearLayout) tabBarContainer.getChildAt(0);
            GradientDrawable segBg = new GradientDrawable();
            segBg.setCornerRadius(dp(21));
            segBg.setColor(Theme.multAlpha(getThemedColor(Theme.key_windowBackgroundWhiteBlackText), 0.06f));
            segGroup.setBackground(segBg);

            selectTab(selectedTab);
            selectMode(selectedMode, false);
            updateAlignmentChips();
            updateCurveChips();
            updateStyleChips();
            if (showFabSwitch != null) {
                showFabSwitch.setChecked(!NaConfig.INSTANCE.getDisableDialogsFloatingButton().Bool(), false);
            }
            if (speedDialSwitch != null) {
                speedDialSwitch.setChecked(AppearanceConfig.md3FabSpeedDial(), false);
            }
            if (glassFabSwitch != null) {
                glassFabSwitch.setChecked(LiquidGlassConfig.glassFab, false);
            }
            if (animSpeedSeekBar != null) {
                animSpeedSeekBar.setValue(getFabAnimSpeedPercent());
            }
            if (menuItemsAdapter != null) {
                menuItemsAdapter.reloadFromConfig();
            }
        }

        private void selectTab(int tabIdx) {
            selectedTab = tabIdx;
            int accent = accentColor();
            int onAccent = UIUtil.getOnAccentColor(accent);
            int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);

            for (int i = 0; i < 3; i++) {
                boolean active = (i == tabIdx);
                tabPanels[i].setVisibility(active ? View.VISIBLE : View.GONE);
                if (active) {
                    GradientDrawable gd = new GradientDrawable();
                    gd.setCornerRadius(dp(17));
                    gd.setColor(accent);
                    tabButtons[i].setBackground(gd);
                    tabButtons[i].setTextColor(onAccent);
                    tabButtons[i].setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
                } else {
                    tabButtons[i].setBackground(null);
                    tabButtons[i].setTextColor(textColor);
                    tabButtons[i].setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_REGULAR));
                }
            }

            if (liveStage != null) {
                liveStage.setCameraFocusMode(tabIdx == TAB_APPEARANCE && selectedMode == MODE_CAMERA);
                if (tabIdx == TAB_MENU && AppearanceConfig.md3FabSpeedDial()) {
                    liveStage.setStageOpen(true, true);
                } else if (tabIdx == TAB_APPEARANCE) {
                    liveStage.setStageOpen(selectedMode == MODE_ACTIVE, true);
                }
            }
        }

        private void selectMode(int mode, boolean userTriggered) {
            selectedMode = mode;
            int accent = accentColor();
            int onAccent = UIUtil.getOnAccentColor(accent);
            int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);

            for (int i = 0; i < 3; i++) {
                LinearLayout chip = modeChips[i];
                ImageView iv = (ImageView) chip.getChildAt(0);
                TextView tv = (TextView) chip.getChildAt(1);
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(dp(17));
                if (i == mode) {
                    gd.setColor(accent);
                    iv.setColorFilter(new PorterDuffColorFilter(onAccent, PorterDuff.Mode.SRC_IN));
                    tv.setTextColor(onAccent);
                    tv.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
                } else {
                    gd.setColor(Theme.multAlpha(textColor, 0.06f));
                    iv.setColorFilter(new PorterDuffColorFilter(textColor, PorterDuff.Mode.SRC_IN));
                    tv.setTextColor(textColor);
                    tv.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_REGULAR));
                }
                chip.setBackground(gd);
            }

            if (mode == MODE_CAMERA) {
                mainSizeSeekBar.setVisibility(View.GONE);
                cameraSizeSeekBar.setVisibility(View.VISIBLE);
                cameraSizeSeekBar.setValue(AppearanceConfig.subFabSize());
            } else {
                cameraSizeSeekBar.setVisibility(View.GONE);
                mainSizeSeekBar.setVisibility(View.VISIBLE);
                mainSizeSeekBar.setValue(getSizeForCurrentMode());
            }

            updateShapeLabels();
            rebuildColorSwatches();
            rebuildIconColorSwatches();

            int curShape = getShapeForCurrentMode();
            carouselLayoutManager.scrollToPositionWithOffset(curShape, dp(16));
            carouselAdapter.notifyDataSetChanged();

            if (userTriggered && liveStage != null) {
                liveStage.setCameraFocusMode(mode == MODE_CAMERA);
                if (mode == MODE_ACTIVE) {
                    liveStage.setStageOpen(true, true);
                } else {
                    liveStage.setStageOpen(false, true);
                }
            }
        }

        private void updateShapeLabels() {
            int shape = getShapeForCurrentMode();
            int size = getSizeForCurrentMode();
            int descRes = selectedMode == MODE_ACTIVE ? R.string.OEFabStateExpandedDesc
                    : (selectedMode == MODE_CAMERA ? R.string.OEFabStateCameraDesc : R.string.OEFabStateRestingDesc);
            shapeTitleView.setText(Md3AvatarShapesActivity.getShapeName(shape));
            shapeSubtitleView.setText(LocaleController.formatString(
                    R.string.OEFabShapeSubtitle,
                    shape + 1,
                    Md3AvatarShapes.SHAPES_COUNT,
                    getString(descRes),
                    size));
        }

        private void styleChip(TextView chip, boolean active) {
            int accent = accentColor();
            int onAccent = UIUtil.getOnAccentColor(accent);
            int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(dp(16));
            if (active) {
                gd.setColor(accent);
                chip.setTextColor(onAccent);
                chip.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            } else {
                gd.setColor(Theme.multAlpha(textColor, 0.07f));
                chip.setTextColor(textColor);
                chip.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_REGULAR));
            }
            chip.setBackground(gd);
        }

        private void updateAlignmentChips() {
            boolean isLeft = AppearanceConfig.fabAlignment() == AppearanceConfig.FAB_ALIGN_LEFT;
            styleChip(alignLeftChip, isLeft);
            styleChip(alignRightChip, !isLeft);

            boolean isEdge = AppearanceConfig.subFabAlignment() == AppearanceConfig.SUB_FAB_ALIGN_EDGE;
            styleChip(cameraEdgeChip, isEdge);
            styleChip(cameraCenterChip, !isEdge);
        }

        private void updateCurveChips() {
            int cur = getFabAnimStyle();
            for (int i = 0; i < curveChips.length; i++) {
                styleChip(curveChips[i], i == cur);
            }
        }

        private void updateStyleChips() {
            int cur = AppearanceConfig.md3FabItemStyle();
            int[] values = {
                    AppearanceConfig.FAB_ITEM_STYLE_CAPSULE,
                    AppearanceConfig.FAB_ITEM_STYLE_CARD,
                    AppearanceConfig.FAB_ITEM_STYLE_FILLED_TONAL,
                    AppearanceConfig.FAB_ITEM_STYLE_OUTLINE
            };
            for (int i = 0; i < styleChips.length; i++) {
                styleChip(styleChips[i], values[i] == cur);
            }
        }

        private void rebuildColorSwatches() {
            bgColorSwatches.removeAllViews();
            Context context = bgColorSwatches.getContext();
            int[] presets = new int[]{
                    UIUtil.FAB_COLOR_DEFAULT,
                    UIUtil.FAB_COLOR_MONET_PRIMARY,
                    UIUtil.FAB_COLOR_MONET_PRIMARY_CONTAINER,
                    UIUtil.FAB_COLOR_MONET_SECONDARY,
                    UIUtil.FAB_COLOR_MONET_SECONDARY_CONTAINER,
                    UIUtil.FAB_COLOR_MONET_TERTIARY,
                    UIUtil.FAB_COLOR_MONET_TERTIARY_CONTAINER,
                    UIUtil.FAB_COLOR_MONET_SURFACE,
                    0xFF5DA8FF, 0xFFE28EFF, 0xFFCE93D8, 0xFFFF85B3, 0xFFFF9E80,
                    0xFFFFD54F, 0xFF81C784, 0xFF4DD0E1, 0xFF9FA8DA,
                    0xFF00305C, 0xFF4A005C, 0xFFC62828, 0xFFD81B60, 0xFFFB8C00,
                    0xFF2E7D32, 0xFF00897B, 0xFF1E88E5, 0xFF263238
            };
            int curCode = getColorForCurrentMode();
            int defBg = accentColor();

            for (int code : presets) {
                final int c = code;
                int resolved = UIUtil.resolveFabColor(c, defBg);
                FrameLayout sw = new FrameLayout(context);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(resolved);
                sw.setBackground(gd);

                if (curCode == c) {
                    ImageView ck = new ImageView(context);
                    ck.setImageResource(R.drawable.msg_check);
                    ck.setColorFilter(UIUtil.getOnAccentColor(resolved), PorterDuff.Mode.SRC_IN);
                    sw.addView(ck, LayoutHelper.createFrame(18, 18, Gravity.CENTER));
                }
                sw.setOnClickListener(v -> {
                    applyColorForCurrentMode(c);
                    rebuildColorSwatches();
                    rebuildIconColorSwatches();
                    liveStage.syncFromConfig(true);
                    notifyFabChanged();
                });
                bgColorSwatches.addView(sw, LayoutHelper.createLinear(36, 36, Gravity.CENTER_VERTICAL, 0, 0, 10, 0));
            }

            addColorToolButtons(context, bgColorSwatches, false);
        }

        private void rebuildIconColorSwatches() {
            iconColorSwatches.removeAllViews();
            Context context = iconColorSwatches.getContext();
            int curIcon = getIconColorForCurrentMode();
            int curBg = getColorForCurrentMode();
            int defBg = accentColor();
            int resolvedBg = UIUtil.resolveFabColor(curBg, defBg);
            int autoIcon = UIUtil.resolveFabIconColor(curBg, 0, UIUtil.getOnAccentColor(resolvedBg));

            // Auto chip
            LinearLayout autoChip = new LinearLayout(context);
            autoChip.setOrientation(LinearLayout.HORIZONTAL);
            autoChip.setGravity(Gravity.CENTER_VERTICAL);
            autoChip.setPadding(dp(10), dp(5), dp(12), dp(5));

            View dot = new View(context);
            GradientDrawable dotBg = new GradientDrawable();
            dotBg.setShape(GradientDrawable.OVAL);
            dotBg.setColor(autoIcon);
            dot.setBackground(dotBg);
            autoChip.addView(dot, LayoutHelper.createLinear(16, 16, Gravity.CENTER_VERTICAL, 0, 0, 6, 0));

            TextView autoTv = new TextView(context);
            autoTv.setText(getString(R.string.OEFabColorAuto));
            autoTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            autoChip.addView(autoTv, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));

            int accent = accentColor();
            int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
            GradientDrawable chipBg = new GradientDrawable();
            chipBg.setCornerRadius(dp(16));
            if (curIcon == 0) {
                chipBg.setColor(accent);
                autoTv.setTextColor(UIUtil.getOnAccentColor(accent));
                autoTv.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM));
            } else {
                chipBg.setColor(Theme.multAlpha(textColor, 0.08f));
                autoTv.setTextColor(textColor);
                autoTv.setTypeface(AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_REGULAR));
            }
            autoChip.setBackground(chipBg);
            autoChip.setOnClickListener(v -> {
                applyIconColorForCurrentMode(0);
                rebuildIconColorSwatches();
                liveStage.syncFromConfig(true);
                notifyFabChanged();
            });
            iconColorSwatches.addView(autoChip, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 36, Gravity.CENTER_VERTICAL, 0, 0, 10, 0));

            int[] iconPresets = {0xFF00305C, 0xFF4A005C, 0xFF1C1B1F, 0xFFFFFFFF, 0xFFD0E4FF, 0xFFEEDBFF, 0xFFFFD54F};
            for (int col : iconPresets) {
                final int c = col;
                FrameLayout sw = new FrameLayout(context);
                GradientDrawable gd = new GradientDrawable();
                gd.setShape(GradientDrawable.OVAL);
                gd.setColor(c);
                sw.setBackground(gd);

                if (curIcon == c) {
                    ImageView ck = new ImageView(context);
                    ck.setImageResource(R.drawable.msg_check);
                    ck.setColorFilter(UIUtil.getOnAccentColor(c), PorterDuff.Mode.SRC_IN);
                    sw.addView(ck, LayoutHelper.createFrame(18, 18, Gravity.CENTER));
                }
                sw.setOnClickListener(v -> {
                    applyIconColorForCurrentMode(c);
                    rebuildIconColorSwatches();
                    liveStage.syncFromConfig(true);
                    notifyFabChanged();
                });
                iconColorSwatches.addView(sw, LayoutHelper.createLinear(36, 36, Gravity.CENTER_VERTICAL, 0, 0, 10, 0));
            }

            addColorToolButtons(context, iconColorSwatches, true);
        }

        private void addColorToolButtons(Context context, LinearLayout target, boolean forIcon) {
            int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
            int accent = accentColor();

            FrameLayout pickerBtn = new FrameLayout(context);
            GradientDrawable pBg = new GradientDrawable();
            pBg.setShape(GradientDrawable.OVAL);
            pBg.setColor(Theme.multAlpha(textColor, 0.08f));
            pickerBtn.setBackground(pBg);
            ImageView pIv = new ImageView(context);
            pIv.setImageResource(R.drawable.msg_palette);
            pIv.setColorFilter(textColor, PorterDuff.Mode.SRC_IN);
            pickerBtn.addView(pIv, LayoutHelper.createFrame(18, 18, Gravity.CENTER));
            pickerBtn.setOnClickListener(v -> showColorPickerSheet(forIcon));
            target.addView(pickerBtn, LayoutHelper.createLinear(36, 36, Gravity.CENTER_VERTICAL, 0, 0, 10, 0));

            FrameLayout tunerBtn = new FrameLayout(context);
            GradientDrawable tBg = new GradientDrawable();
            tBg.setShape(GradientDrawable.OVAL);
            tBg.setColor(Theme.multAlpha(accent, 0.15f));
            tunerBtn.setBackground(tBg);
            ImageView tIv = new ImageView(context);
            tIv.setImageResource(R.drawable.msg_theme);
            tIv.setColorFilter(accent, PorterDuff.Mode.SRC_IN);
            tunerBtn.addView(tIv, LayoutHelper.createFrame(18, 18, Gravity.CENTER));
            tunerBtn.setOnClickListener(v -> showAccentTunerSheet(forIcon));
            target.addView(tunerBtn, LayoutHelper.createLinear(36, 36, Gravity.CENTER_VERTICAL, 0, 0, 10, 0));
        }

        private void showAccentTunerSheet(boolean forIcon) {
            Context context = getParentActivity();
            if (context == null) return;
            int curColor = forIcon ? getIconColorForCurrentMode() : getColorForCurrentMode();
            AccentColorTunerBottomSheet sheet = new AccentColorTunerBottomSheet(
                    context,
                    getResourceProvider(),
                    curColor,
                    forIcon,
                    newColor -> {
                        if (forIcon) {
                            applyIconColorForCurrentMode(newColor);
                            rebuildIconColorSwatches();
                        } else {
                            applyColorForCurrentMode(newColor);
                            rebuildColorSwatches();
                            rebuildIconColorSwatches();
                        }
                        liveStage.syncFromConfig(true);
                        notifyFabChanged();
                    },
                    liveColor -> liveStage.previewLiveColor(selectedMode, forIcon, liveColor)
            );
            sheet.show();
        }

        private void showColorPickerSheet(boolean forIcon) {
            Context context = getParentActivity();
            if (context == null) return;
            try {
                ColorPickerBottomSheet sheet = new ColorPickerBottomSheet(context, getResourceProvider());
                int curColor = forIcon ? getIconColorForCurrentMode() : getColorForCurrentMode();
                if (curColor == 0) {
                    if (forIcon) {
                        int bg = getColorForCurrentMode();
                        int resolvedBg = UIUtil.resolveFabColor(bg, accentColor());
                        curColor = UIUtil.resolveFabIconColor(bg, 0, UIUtil.getOnAccentColor(resolvedBg));
                    } else {
                        curColor = accentColor();
                    }
                }
                sheet.setColor(curColor);
                sheet.setColorListener(newColor -> {
                    if (forIcon) {
                        applyIconColorForCurrentMode(newColor);
                        rebuildIconColorSwatches();
                    } else {
                        applyColorForCurrentMode(newColor);
                        rebuildColorSwatches();
                        rebuildIconColorSwatches();
                    }
                    liveStage.syncFromConfig(true);
                    notifyFabChanged();
                });
                sheet.show();
            } catch (Throwable t) {
                showHexColorDialog(forIcon);
            }
        }

        private void showHexColorDialog(boolean forIcon) {
            Context context = getParentActivity();
            if (context == null) return;
            AlertDialog.Builder builder = new AlertDialog.Builder(context, getResourceProvider());
            builder.setTitle(getString(forIcon ? R.string.OEFabColorHexIconTitle : R.string.OEFabColorHexBgTitle));

            EditText input = new EditText(context);
            input.setInputType(InputType.TYPE_CLASS_TEXT);
            input.setHint("#RRGGBB");
            input.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
            input.setHintTextColor(getThemedColor(Theme.key_dialogTextGray2));
            int cur = forIcon ? getIconColorForCurrentMode() : getColorForCurrentMode();
            if (cur < 0) {
                input.setText(String.format(Locale.US, "#%06X", (0xFFFFFF & cur)));
            }

            FrameLayout frame = new FrameLayout(context);
            frame.setPadding(dp(20), dp(10), dp(20), dp(6));
            frame.addView(input, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            builder.setView(frame);

            builder.setPositiveButton(getString(R.string.OK), (dialog, which) -> {
                String hex = input.getText().toString().trim();
                if (!hex.startsWith("#")) hex = "#" + hex;
                try {
                    int parsed = Color.parseColor(hex);
                    if (forIcon) {
                        applyIconColorForCurrentMode(parsed);
                        rebuildIconColorSwatches();
                    } else {
                        applyColorForCurrentMode(parsed);
                        rebuildColorSwatches();
                        rebuildIconColorSwatches();
                    }
                    liveStage.syncFromConfig(true);
                    notifyFabChanged();
                } catch (Throwable t) {
                    BulletinFactory.of(Md3FabAppearanceActivity.this)
                            .createErrorBulletin(getString(R.string.OEFabColorHexInvalid)).show();
                }
            });
            builder.setNegativeButton(getString(R.string.Cancel), null);
            showDialog(builder.create());
        }

        private void resetAllFabSettings() {
            AppearanceConfig.fabShape.setConfigInt(1);
            AppearanceConfig.fabActiveShape.setConfigInt(1);
            AppearanceConfig.fabSize.setConfigInt(56);
            AppearanceConfig.fabActiveSize.setConfigInt(56);
            AppearanceConfig.fabColor.setConfigInt(0);
            AppearanceConfig.fabActiveColor.setConfigInt(0);
            AppearanceConfig.fabIconColor.setConfigInt(0);
            AppearanceConfig.fabActiveIconColor.setConfigInt(0);
            AppearanceConfig.subFabSize.setConfigInt(48);
            AppearanceConfig.subFabShape.setConfigInt(0);
            AppearanceConfig.subFabColor.setConfigInt(0);
            AppearanceConfig.subFabIconColor.setConfigInt(0);
            AppearanceConfig.fabAlignment.setConfigInt(AppearanceConfig.FAB_ALIGN_RIGHT);
            AppearanceConfig.subFabAlignment.setConfigInt(AppearanceConfig.SUB_FAB_ALIGN_CENTER);
            AppearanceConfig.md3FabItemStyle.setConfigInt(AppearanceConfig.FAB_ITEM_STYLE_CAPSULE);
            AppearanceConfig.md3FabSpeedDial.setConfigBool(true);
            NaConfig.INSTANCE.getDisableDialogsFloatingButton().setConfigBool(false);
            LiquidGlassConfig.putBoolean("glassFab", false);
            setFabAnimStyle(ANIM_STYLE_SPRING);
            setFabAnimSpeedPercent(100);

            bindAll();
            liveStage.syncFromConfig(true);
            notifyFabChanged();
            BulletinFactory.of(Md3FabAppearanceActivity.this)
                    .createSimpleBulletin(R.raw.done, getString(R.string.OEFabResetDone))
                    .show();
        }

        // ---- Localized Custom Action Editor Sheet (Zero Data Loss) ----
        private void showEditActionSheet(@Nullable Md3SpeedDialView.SpeedDialAction existing) {
            Context context = getParentActivity();
            if (context == null) return;

            final boolean isCustom = (existing == null || existing.isCustom());
            BottomSheet.Builder builder = new BottomSheet.Builder(context, true, getResourceProvider());
            builder.setApplyBottomPadding(false);
            builder.setApplyTopPadding(false);

            ScrollView scroll = new ScrollView(context);
            scroll.setVerticalScrollBarEnabled(false);

            LinearLayout layout = new LinearLayout(context);
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setPadding(dp(20), dp(14), dp(20), dp(22));

            int textColor = getThemedColor(Theme.key_dialogTextBlack);
            int hintColor = getThemedColor(Theme.key_dialogTextGray2);
            int accent = accentColor();
            int onAccent = UIUtil.getOnAccentColor(accent);

            View handle = new View(context);
            GradientDrawable hBg = new GradientDrawable();
            hBg.setCornerRadius(dp(3));
            hBg.setColor(getThemedColor(Theme.key_sheet_scrollUp));
            handle.setBackground(hBg);
            layout.addView(handle, LayoutHelper.createLinear(36, 4, Gravity.CENTER_HORIZONTAL, 0, 0, 0, 14));

            TextView titleTv = new TextView(context);
            titleTv.setText(getString(existing != null ? R.string.OEFabCustomEditTitle : R.string.OEFabCustomAddTitle));
            titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 19);
            titleTv.setTypeface(AndroidUtilities.bold());
            titleTv.setTextColor(textColor);
            layout.addView(titleTv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));

            final String[] types = {"chat", "setting", "deeplink", "plugin"};
            final int[] typeLabels = {
                    R.string.OEFabCustomTypeChat,
                    R.string.OEFabCustomTypeSetting,
                    R.string.OEFabCustomTypeUrl,
                    R.string.OEFabCustomTypePlugin
            };
            final int[] selectedType = {0};
            if (existing != null && existing.actionType != null) {
                for (int i = 0; i < types.length; i++) {
                    if (types[i].equals(existing.actionType)) {
                        selectedType[0] = i;
                        break;
                    }
                }
            }

            final String[] settingKeys = {"main", "appearance", "chats", "navigation", "plugins", "updates"};
            final int[] settingLabels = {
                    R.string.OEFabSettingMain,
                    R.string.OEFabSettingAppearance,
                    R.string.OEFabSettingChats,
                    R.string.OEFabSettingNavigation,
                    R.string.OEFabSettingPlugins,
                    R.string.OEFabSettingUpdates
            };
            final int[] selectedSettingIdx = {0};
            if (existing != null && "setting".equals(existing.actionType) && existing.target != null) {
                for (int i = 0; i < settingKeys.length; i++) {
                    if (settingKeys[i].equalsIgnoreCase(existing.target)) {
                        selectedSettingIdx[0] = i;
                        break;
                    }
                }
            }

            final EditText nameEdit = createStyledEditText(context, getString(R.string.OEFabCustomNameHint));
            if (existing != null) {
                nameEdit.setText(existing.getTitle());
            }

            final EditText targetEdit = createStyledEditText(context, getString(R.string.OEFabCustomTargetChatHint));
            if (existing != null && existing.target != null) {
                targetEdit.setText(existing.target);
            }

            final LinearLayout settingsPickerWrap = new LinearLayout(context);
            settingsPickerWrap.setOrientation(LinearLayout.VERTICAL);
            HorizontalScrollView settingsScroll = new HorizontalScrollView(context);
            settingsScroll.setHorizontalScrollBarEnabled(false);
            LinearLayout settingsChipRow = new LinearLayout(context);
            settingsChipRow.setOrientation(LinearLayout.HORIZONTAL);
            final TextView[] settingChipViews = new TextView[settingKeys.length];

            Runnable refreshSettingChips = () -> {
                for (int i = 0; i < settingChipViews.length; i++) {
                    styleChip(settingChipViews[i], i == selectedSettingIdx[0]);
                }
            };
            for (int i = 0; i < settingKeys.length; i++) {
                final int idx = i;
                TextView sc = createChip(context, settingLabels[i]);
                sc.setOnClickListener(v -> {
                    selectedSettingIdx[0] = idx;
                    refreshSettingChips.run();
                });
                settingChipViews[i] = sc;
                settingsChipRow.addView(sc, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 32, 0, 0, i < settingKeys.length - 1 ? 6 : 0, 0));
            }
            refreshSettingChips.run();
            settingsScroll.addView(settingsChipRow);
            settingsPickerWrap.addView(settingsScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));

            Runnable syncTargetVisibility = () -> {
                if (!isCustom) {
                    targetEdit.setVisibility(View.GONE);
                    settingsPickerWrap.setVisibility(View.GONE);
                    return;
                }
                int t = selectedType[0];
                if (t == 1) {
                    targetEdit.setVisibility(View.GONE);
                    settingsPickerWrap.setVisibility(View.VISIBLE);
                } else {
                    settingsPickerWrap.setVisibility(View.GONE);
                    targetEdit.setVisibility(View.VISIBLE);
                    int hintRes = t == 0 ? R.string.OEFabCustomTargetChatHint
                            : (t == 2 ? R.string.OEFabCustomTargetUrlHint : R.string.OEFabCustomTargetPluginHint);
                    targetEdit.setHint(getString(hintRes));
                }
            };

            if (isCustom) {
                layout.addView(createSectionLabel(context, R.string.OEFabCustomType),
                        LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));
                HorizontalScrollView typeScroll = new HorizontalScrollView(context);
                typeScroll.setHorizontalScrollBarEnabled(false);
                LinearLayout typeRow = new LinearLayout(context);
                typeRow.setOrientation(LinearLayout.HORIZONTAL);
                TextView[] typeChipViews = new TextView[types.length];
                Runnable refreshTypeChips = () -> {
                    for (int i = 0; i < typeChipViews.length; i++) {
                        styleChip(typeChipViews[i], i == selectedType[0]);
                    }
                    syncTargetVisibility.run();
                };
                for (int i = 0; i < types.length; i++) {
                    final int idx = i;
                    TextView tc = createChip(context, typeLabels[i]);
                    tc.setOnClickListener(v -> {
                        selectedType[0] = idx;
                        refreshTypeChips.run();
                    });
                    typeChipViews[i] = tc;
                    typeRow.addView(tc, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, 32, 0, 0, i < types.length - 1 ? 6 : 0, 0));
                }
                refreshTypeChips.run();
                typeScroll.addView(typeRow);
                layout.addView(typeScroll, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));
            }

            layout.addView(nameEdit, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 12));
            layout.addView(targetEdit, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));
            layout.addView(settingsPickerWrap, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 14));
            syncTargetVisibility.run();

            // Icon selector row
            String initialIcon = (existing != null && !TextUtils.isEmpty(existing.iconName)) ? existing.iconName : "message";
            final String[] chosenIcon = {initialIcon};

            LinearLayout iconRow = new LinearLayout(context);
            iconRow.setOrientation(LinearLayout.HORIZONTAL);
            iconRow.setGravity(Gravity.CENTER_VERTICAL);
            GradientDrawable irBg = new GradientDrawable();
            irBg.setCornerRadius(dp(12));
            irBg.setColor(Theme.multAlpha(textColor, 0.05f));
            iconRow.setBackground(irBg);
            iconRow.setPadding(dp(14), dp(10), dp(14), dp(10));

            ImageView iconPreview = new ImageView(context);
            iconPreview.setImageResource(existing != null && TextUtils.isEmpty(existing.iconName)
                    ? existing.iconRes : Md3SpeedDialView.getIconResByName(chosenIcon[0]));
            iconPreview.setColorFilter(accent, PorterDuff.Mode.SRC_IN);
            iconRow.addView(iconPreview, LayoutHelper.createLinear(28, 28, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));

            LinearLayout iconTexts = new LinearLayout(context);
            iconTexts.setOrientation(LinearLayout.VERTICAL);
            TextView it1 = new TextView(context);
            it1.setText(getString(R.string.OEFabCustomIconTitle));
            it1.setTypeface(AndroidUtilities.bold());
            it1.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            it1.setTextColor(textColor);
            iconTexts.addView(it1);

            TextView it2 = new TextView(context);
            it2.setText(getString(R.string.OEFabCustomIconPick));
            it2.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
            it2.setTextColor(hintColor);
            iconTexts.addView(it2);
            iconRow.addView(iconTexts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));

            iconRow.setOnClickListener(v -> showIconPickerDialog(context, chosenIcon[0], key -> {
                chosenIcon[0] = key;
                iconPreview.setImageResource(Md3SpeedDialView.getIconResByName(key));
            }));
            layout.addView(iconRow, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 18));

            // Save button
            TextView saveBtn = new TextView(context);
            saveBtn.setText(getString(R.string.Save));
            saveBtn.setGravity(Gravity.CENTER);
            saveBtn.setTypeface(AndroidUtilities.bold());
            saveBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            saveBtn.setTextColor(onAccent);
            saveBtn.setBackground(Theme.createRoundRectDrawable(dp(12), accent));
            saveBtn.setPadding(0, dp(13), 0, dp(13));
            layout.addView(saveBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 8));

            TextView deleteBtn = null;
            if (existing != null && existing.isCustom()) {
                deleteBtn = new TextView(context);
                deleteBtn.setText(getString(R.string.OEFabCustomDelete));
                deleteBtn.setGravity(Gravity.CENTER);
                deleteBtn.setTypeface(AndroidUtilities.bold());
                deleteBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
                deleteBtn.setTextColor(getThemedColor(Theme.key_text_RedBold));
                deleteBtn.setPadding(0, dp(10), 0, dp(10));
                layout.addView(deleteBtn, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 4));
            }

            scroll.addView(layout);
            builder.setCustomView(scroll);
            BottomSheet sheet = builder.create();

            saveBtn.setOnClickListener(v -> {
                String label = nameEdit.getText().toString().trim();
                if (label.isEmpty()) {
                    AndroidUtilities.shakeView(nameEdit);
                    return;
                }
                String target = "";
                if (isCustom) {
                    if (selectedType[0] == 1) {
                        target = settingKeys[selectedSettingIdx[0]];
                    } else {
                        target = targetEdit.getText().toString().trim();
                        if (target.isEmpty()) {
                            AndroidUtilities.shakeView(targetEdit);
                            return;
                        }
                    }
                }

                String id = existing != null ? existing.key : ("custom_" + System.currentTimeMillis());
                String type = isCustom ? types[selectedType[0]] : null;
                List<Md3SpeedDialView.SpeedDialAction> customList = Md3SpeedDialView.getCustomActions();
                for (int i = 0; i < customList.size(); i++) {
                    if (customList.get(i).key.equals(id)) {
                        customList.remove(i);
                        break;
                    }
                }
                customList.add(new Md3SpeedDialView.SpeedDialAction(
                        id, Md3SpeedDialView.getIconResByName(chosenIcon[0]), 0, label, type, target, chosenIcon[0]));
                Md3SpeedDialView.saveCustomActions(customList);

                if (existing == null) {
                    List<String> keys = getSavedActiveKeys();
                    if (!keys.contains(id)) {
                        keys.add(id);
                        AppearanceConfig.md3FabItems.setConfigString(TextUtils.join(",", keys));
                    }
                }

                sheet.dismiss();
                menuItemsAdapter.reloadFromConfig();
                liveStage.syncFromConfig(false);
                if (AppearanceConfig.md3FabSpeedDial()) {
                    liveStage.setStageOpen(true, false);
                }
                notifyFabChanged();
            });

            if (deleteBtn != null) {
                deleteBtn.setOnClickListener(v -> {
                    List<Md3SpeedDialView.SpeedDialAction> customList = Md3SpeedDialView.getCustomActions();
                    for (int i = 0; i < customList.size(); i++) {
                        if (customList.get(i).key.equals(existing.key)) {
                            customList.remove(i);
                            break;
                        }
                    }
                    Md3SpeedDialView.saveCustomActions(customList);
                    List<String> keys = getSavedActiveKeys();
                    keys.remove(existing.key);
                    if (keys.isEmpty()) keys.add("chat");
                    AppearanceConfig.md3FabItems.setConfigString(TextUtils.join(",", keys));

                    sheet.dismiss();
                    menuItemsAdapter.reloadFromConfig();
                    liveStage.syncFromConfig(false);
                    notifyFabChanged();
                });
            }

            sheet.show();
        }

        private EditText createStyledEditText(Context context, String hint) {
            EditText edit = new EditText(context);
            edit.setHint(hint);
            edit.setSingleLine(true);
            edit.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            edit.setTextColor(getThemedColor(Theme.key_dialogTextBlack));
            edit.setHintTextColor(getThemedColor(Theme.key_dialogTextGray2));
            edit.setPadding(dp(14), dp(11), dp(14), dp(11));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(dp(12));
            bg.setColor(Theme.multAlpha(getThemedColor(Theme.key_dialogTextBlack), 0.06f));
            edit.setBackground(bg);
            return edit;
        }

        private void showIconPickerDialog(Context context, String currentKey, Utilities.Callback<String> onSelected) {
            AlertDialog.Builder builder = new AlertDialog.Builder(context, getResourceProvider());
            builder.setTitle(getString(R.string.OEFabCustomIconTitle));

            LinearLayout wrap = new LinearLayout(context);
            wrap.setOrientation(LinearLayout.VERTICAL);
            wrap.setPadding(dp(16), dp(8), dp(16), dp(8));

            EditText search = createStyledEditText(context, getString(R.string.OEFabCustomIconSearch));
            wrap.addView(search, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 0, 0, 10));

            RecyclerView grid = new RecyclerView(context);
            grid.setLayoutManager(new GridLayoutManager(context, 5));
            List<Md3SpeedDialView.IconChoice> filtered = new ArrayList<>(Arrays.asList(Md3SpeedDialView.ALL_ICON_CHOICES));
            final AlertDialog[] dialogRef = new AlertDialog[1];

            RecyclerView.Adapter<RecyclerListView.Holder> adapter = new RecyclerView.Adapter<RecyclerListView.Holder>() {
                @NonNull
                @Override
                public RecyclerListView.Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                    FrameLayout cell = new FrameLayout(parent.getContext());
                    cell.setLayoutParams(new RecyclerView.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(48)));
                    ImageView iv = new ImageView(parent.getContext());
                    iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                    cell.addView(iv, LayoutHelper.createFrame(24, 24, Gravity.CENTER));
                    return new RecyclerListView.Holder(cell);
                }

                @Override
                public void onBindViewHolder(@NonNull RecyclerListView.Holder holder, int position) {
                    Md3SpeedDialView.IconChoice choice = filtered.get(position);
                    FrameLayout cell = (FrameLayout) holder.itemView;
                    ImageView iv = (ImageView) cell.getChildAt(0);
                    iv.setImageResource(choice.resId);
                    boolean sel = choice.key.equalsIgnoreCase(currentKey);
                    int accent = accentColor();
                    int textColor = getThemedColor(Theme.key_dialogTextBlack);
                    iv.setColorFilter(sel ? accent : textColor, PorterDuff.Mode.SRC_IN);
                    GradientDrawable bg = new GradientDrawable();
                    bg.setCornerRadius(dp(12));
                    bg.setColor(sel ? Theme.multAlpha(accent, 0.16f) : Color.TRANSPARENT);
                    cell.setBackground(bg);
                    cell.setOnClickListener(v -> {
                        onSelected.run(choice.key);
                        if (dialogRef[0] != null) dialogRef[0].dismiss();
                    });
                }

                @Override
                public int getItemCount() {
                    return filtered.size();
                }
            };
            grid.setAdapter(adapter);
            wrap.addView(grid, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 260));

            search.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {
                }

                @Override
                public void afterTextChanged(Editable s) {
                    String q = s.toString().trim().toLowerCase(Locale.ROOT);
                    filtered.clear();
                    for (Md3SpeedDialView.IconChoice c : Md3SpeedDialView.ALL_ICON_CHOICES) {
                        if (q.isEmpty()
                                || c.key.toLowerCase(Locale.ROOT).contains(q)
                                || c.titleRu.toLowerCase(Locale.ROOT).contains(q)
                                || c.keywords.toLowerCase(Locale.ROOT).contains(q)) {
                            filtered.add(c);
                        }
                    }
                    adapter.notifyDataSetChanged();
                }
            });

            builder.setView(wrap);
            builder.setNegativeButton(getString(R.string.Cancel), null);
            dialogRef[0] = builder.create();
            showDialog(dialogRef[0]);
        }

        // ---- Mode config getters/setters ----
        private int getShapeForCurrentMode() {
            if (selectedMode == MODE_ACTIVE) return AppearanceConfig.fabActiveShape();
            if (selectedMode == MODE_CAMERA) return AppearanceConfig.subFabShape();
            return AppearanceConfig.fabShape();
        }

        private void applyShapeForCurrentMode(int shapeId) {
            if (selectedMode == MODE_ACTIVE) AppearanceConfig.fabActiveShape.setConfigInt(shapeId);
            else if (selectedMode == MODE_CAMERA) AppearanceConfig.subFabShape.setConfigInt(shapeId);
            else AppearanceConfig.fabShape.setConfigInt(shapeId);
        }

        private int getSizeForCurrentMode() {
            if (selectedMode == MODE_ACTIVE) return AppearanceConfig.fabActiveSize();
            if (selectedMode == MODE_CAMERA) return AppearanceConfig.subFabSize();
            return AppearanceConfig.fabSize();
        }

        private void applySizeForCurrentMode(int sizeDp) {
            if (selectedMode == MODE_ACTIVE) AppearanceConfig.fabActiveSize.setConfigInt(sizeDp);
            else if (selectedMode == MODE_CAMERA) AppearanceConfig.subFabSize.setConfigInt(sizeDp);
            else AppearanceConfig.fabSize.setConfigInt(sizeDp);
        }

        private int getColorForCurrentMode() {
            if (selectedMode == MODE_ACTIVE) return AppearanceConfig.fabActiveColor.Int();
            if (selectedMode == MODE_CAMERA) return AppearanceConfig.subFabColor.Int();
            return AppearanceConfig.fabColor.Int();
        }

        private void applyColorForCurrentMode(int colorCode) {
            if (selectedMode == MODE_ACTIVE) AppearanceConfig.fabActiveColor.setConfigInt(colorCode);
            else if (selectedMode == MODE_CAMERA) AppearanceConfig.subFabColor.setConfigInt(colorCode);
            else AppearanceConfig.fabColor.setConfigInt(colorCode);
        }

        private int getIconColorForCurrentMode() {
            if (selectedMode == MODE_ACTIVE) return AppearanceConfig.fabActiveIconColor.Int();
            if (selectedMode == MODE_CAMERA) return AppearanceConfig.subFabIconColor.Int();
            return AppearanceConfig.fabIconColor.Int();
        }

        private void applyIconColorForCurrentMode(int colorCode) {
            if (selectedMode == MODE_ACTIVE) AppearanceConfig.fabActiveIconColor.setConfigInt(colorCode);
            else if (selectedMode == MODE_CAMERA) AppearanceConfig.subFabIconColor.setConfigInt(colorCode);
            else AppearanceConfig.fabIconColor.setConfigInt(colorCode);
        }

        private class ShapeCarouselAdapter extends RecyclerView.Adapter<RecyclerListView.Holder> {
            @NonNull
            @Override
            public RecyclerListView.Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                return new RecyclerListView.Holder(new Md3AvatarShapesActivity.ShapeItemCell(parent.getContext(), true));
            }

            @Override
            public void onBindViewHolder(@NonNull RecyclerListView.Holder holder, int position) {
                Md3AvatarShapesActivity.ShapeItemCell cell = (Md3AvatarShapesActivity.ShapeItemCell) holder.itemView;
                cell.setShape(position, position == getShapeForCurrentMode());
            }

            @Override
            public int getItemCount() {
                return Md3AvatarShapes.SHAPES_COUNT;
            }
        }

        // ---- Inline Drag-to-Reorder Speed-Dial Menu Adapter (Auto-saving) ----
        private class MenuItemsAdapter extends RecyclerView.Adapter<MenuItemHolder> {

            private final List<Md3SpeedDialView.SpeedDialAction> orderedItems = new ArrayList<>();
            private final Set<String> activeKeys = new HashSet<>();

            void reloadFromConfig() {
                orderedItems.clear();
                activeKeys.clear();
                List<String> saved = getSavedActiveKeys();
                activeKeys.addAll(saved);
                List<Md3SpeedDialView.SpeedDialAction> all = Md3SpeedDialView.getAllActions();

                for (String key : saved) {
                    for (Md3SpeedDialView.SpeedDialAction a : all) {
                        if (a.key.equals(key)) {
                            orderedItems.add(a);
                            break;
                        }
                    }
                }
                for (Md3SpeedDialView.SpeedDialAction a : all) {
                    if (!activeKeys.contains(a.key)) {
                        orderedItems.add(a);
                    }
                }
                notifyDataSetChanged();
            }

            boolean onItemMove(int from, int to) {
                if (from < 0 || to < 0 || from >= orderedItems.size() || to >= orderedItems.size() || from == to) {
                    return false;
                }
                Collections.swap(orderedItems, from, to);
                notifyItemMoved(from, to);
                persistOrder();
                return true;
            }

            private void persistOrder() {
                List<String> enabled = new ArrayList<>();
                for (Md3SpeedDialView.SpeedDialAction a : orderedItems) {
                    if (activeKeys.contains(a.key)) {
                        enabled.add(a.key);
                    }
                }
                if (enabled.isEmpty() && !orderedItems.isEmpty()) {
                    enabled.add(orderedItems.get(0).key);
                    activeKeys.add(orderedItems.get(0).key);
                }
                AppearanceConfig.md3FabItems.setConfigString(TextUtils.join(",", enabled));
                liveStage.syncFromConfig(false);
                if (AppearanceConfig.md3FabSpeedDial()) {
                    liveStage.setStageOpen(true, false);
                }
                notifyFabChanged();
            }

            @NonNull
            @Override
            public MenuItemHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
                return new MenuItemHolder(parent.getContext());
            }

            @SuppressLint("ClickableViewAccessibility")
            @Override
            public void onBindViewHolder(@NonNull MenuItemHolder holder, int position) {
                Md3SpeedDialView.SpeedDialAction action = orderedItems.get(position);
                boolean enabled = activeKeys.contains(action.key);
                int textColor = getThemedColor(Theme.key_windowBackgroundWhiteBlackText);
                int grayColor = getThemedColor(Theme.key_windowBackgroundWhiteGrayText2);
                int accent = accentColor();

                holder.iconView.setImageResource(action.iconRes);
                holder.iconView.setColorFilter(enabled ? accent : grayColor, PorterDuff.Mode.SRC_IN);
                holder.titleView.setText(action.getTitle());
                holder.titleView.setTextColor(enabled ? textColor : grayColor);

                if (action.isCustom() && !TextUtils.isEmpty(action.target)) {
                    holder.subtitleView.setText(action.target);
                    holder.subtitleView.setVisibility(View.VISIBLE);
                } else {
                    holder.subtitleView.setVisibility(View.GONE);
                }

                holder.toggleSwitch.setChecked(enabled, false);
                holder.dragHandle.setColorFilter(grayColor, PorterDuff.Mode.SRC_IN);
                holder.editBtn.setColorFilter(grayColor, PorterDuff.Mode.SRC_IN);

                holder.dragHandle.setOnTouchListener((v, event) -> {
                    if (event.getActionMasked() == MotionEvent.ACTION_DOWN) {
                        itemTouchHelper.startDrag(holder);
                    }
                    return false;
                });

                holder.editBtn.setOnClickListener(v -> showEditActionSheet(action));

                View.OnClickListener toggleAction = v -> {
                    boolean nowEnabled = !activeKeys.contains(action.key);
                    if (!nowEnabled && activeKeys.size() <= 1) {
                        AndroidUtilities.shakeView(holder.itemView);
                        return;
                    }
                    if (nowEnabled) {
                        activeKeys.add(action.key);
                    } else {
                        activeKeys.remove(action.key);
                    }
                    holder.toggleSwitch.setChecked(nowEnabled, true);
                    holder.iconView.setColorFilter(nowEnabled ? accent : grayColor, PorterDuff.Mode.SRC_IN);
                    holder.titleView.setTextColor(nowEnabled ? textColor : grayColor);
                    persistOrder();
                };
                holder.toggleSwitch.setOnClickListener(toggleAction);
                holder.textCol.setOnClickListener(toggleAction);
            }

            @Override
            public int getItemCount() {
                return orderedItems.size();
            }
        }

        private class MenuItemHolder extends RecyclerView.ViewHolder {
            final ImageView dragHandle;
            final ImageView iconView;
            final LinearLayout textCol;
            final TextView titleView;
            final TextView subtitleView;
            final ImageView editBtn;
            final Switch toggleSwitch;

            MenuItemHolder(Context context) {
                super(new LinearLayout(context));
                LinearLayout row = (LinearLayout) itemView;
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(12), dp(8), dp(14), dp(8));
                row.setLayoutParams(new RecyclerView.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

                dragHandle = new ImageView(context);
                dragHandle.setImageResource(R.drawable.list_reorder);
                dragHandle.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                dragHandle.setPadding(dp(4), dp(4), dp(4), dp(4));
                row.addView(dragHandle, LayoutHelper.createLinear(28, 28, Gravity.CENTER_VERTICAL, 0, 0, 8, 0));

                iconView = new ImageView(context);
                iconView.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                row.addView(iconView, LayoutHelper.createLinear(22, 22, Gravity.CENTER_VERTICAL, 0, 0, 12, 0));

                textCol = new LinearLayout(context);
                textCol.setOrientation(LinearLayout.VERTICAL);

                titleView = new TextView(context);
                titleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14.5f);
                titleView.setSingleLine(true);
                titleView.setEllipsize(TextUtils.TruncateAt.END);
                textCol.addView(titleView);

                subtitleView = new TextView(context);
                subtitleView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11.5f);
                subtitleView.setTextColor(getThemedColor(Theme.key_windowBackgroundWhiteGrayText2));
                subtitleView.setSingleLine(true);
                subtitleView.setEllipsize(TextUtils.TruncateAt.END);
                textCol.addView(subtitleView);

                row.addView(textCol, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL, 0, 0, 8, 0));

                editBtn = new ImageView(context);
                editBtn.setImageResource(R.drawable.msg_edit);
                editBtn.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
                editBtn.setPadding(dp(6), dp(6), dp(6), dp(6));
                editBtn.setBackground(Theme.createSelectorDrawable(
                        Theme.multAlpha(getThemedColor(Theme.key_windowBackgroundWhiteBlackText), 0.10f), 1));
                row.addView(editBtn, LayoutHelper.createLinear(32, 32, Gravity.CENTER_VERTICAL, 0, 0, 8, 0));

                toggleSwitch = new Switch(context, getResourceProvider());
                toggleSwitch.setColors(Theme.key_switchTrack, Theme.key_switchTrackChecked,
                        Theme.key_windowBackgroundWhite, Theme.key_windowBackgroundWhite);
                row.addView(toggleSwitch, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
            }
        }
    }
}
