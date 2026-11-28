package app.exteraless.player;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.LocaleController.getString;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.transition.AutoTransition;
import android.transition.ChangeBounds;
import android.transition.TransitionManager;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;

import androidx.annotation.NonNull;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

import app.exteraless.appearance.AppearanceConfig;
import app.exteraless.appearance.Md3AvatarShapes;
import tw.nekomimi.nekogram.config.ConfigItem;

@SuppressLint("ViewConstructor")
public class PlayerStyleEditor extends LinearLayout {

    public static final int TARGET_NONE = -1;
    public static final int TARGET_COVER = 0;
    public static final int TARGET_TITLE = 1;
    public static final int TARGET_PROGRESS = 2;
    public static final int TARGET_CONTROLS = 3;
    public static final int TARGET_ACTIONS = 4;

    private static final String[] ACTION_KEYS = {
            "speed", "lyrics", "playlist", "sleep", "queue", "share", "like"
    };
    private static final int[] ACTION_LABELS = {
            R.string.OEPlayerSpeed,
            R.string.OEPlayerLyrics,
            R.string.AudioAddToPlaylist,
            R.string.OEAppearancePlayerSleepTimer,
            R.string.OEPlayerQueue,
            R.string.Forward,
            R.string.AudioSaveToMyProfile
    };

    public interface Listener {
        void onStyleChanged();

        default void onOpenCoverShapePicker(boolean mini) {
        }

        default void onOpenFullSettings() {
        }
    }

    private interface Part {
        void bind(PlayerColors colors);

        void refresh();
    }

    private final Listener listener;
    private final ArrayList<Part> parts = new ArrayList<>();
    private PlayerColors colors;
    private View waveChip;
    private View waveAmpSlider;
    private View waveSpeedSlider;
    private ElementCard titleCard;
    private final ElementCard[] blockCard = new ElementCard[3];
    private LinearLayout blockCards;
    private PlayerMiniView miniPreview;
    private final LinearLayout[] sections = new LinearLayout[3];
    private LinearLayout section;
    private static int selectedSection;

    public PlayerStyleEditor(Context context, PlayerColors colors, Listener listener) {
        super(context);
        this.colors = colors;
        this.listener = listener;
        setOrientation(VERTICAL);
        setPadding(0, 0, 0, dp(16));

        Segmented tabs = new Segmented(context, new String[]{
                getString(R.string.OEPlayerStyleCover), getString(R.string.OEPlayerStyleElements), getString(R.string.OEPlayerStyleMini)
        }, () -> selectedSection, this::selectSection);
        addView(tabs, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 44, 16, 8, 16, 4));
        parts.add(tabs);
        for (int i = 0; i < sections.length; i++) {
            sections[i] = new LinearLayout(context);
            sections[i].setOrientation(VERTICAL);
            addView(sections[i], LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }

        section = sections[0];
        addHeader(R.string.OEAppearancePlayerBackgroundStyle);
        addSegmented(new String[]{
                getString(R.string.OEPlayerBackgroundSolid),
                getString(R.string.OEPlayerBackgroundBlur),
                getString(R.string.OEPlayerBackgroundGradient)
        }, AppearanceConfig::playerBackgroundStyle, value -> AppearanceConfig.playerBackgroundStyle.setConfigInt(value));

        addHeader(R.string.OEPlayerStyleColors);
        addSegmented(new String[]{
                getString(R.string.OEPlayerColorsCover),
                getString(R.string.OEPlayerColorsTheme)
        }, () -> AppearanceConfig.playerColorStyle() == 1 ? 1 : 0, value -> AppearanceConfig.playerColorStyle.setConfigInt(value));

        addHeader(R.string.MonetPaletteHeader);
        ChipGroup paletteChips = addChips();
        final int[] paletteValues = {
                AppearanceConfig.MONET_PALETTE_FOLLOW_THEME,
                AppearanceConfig.MONET_PALETTE_VIBRANT,
                AppearanceConfig.MONET_PALETTE_EXPRESSIVE,
                AppearanceConfig.MONET_PALETTE_TONAL_SPOT,
                AppearanceConfig.MONET_PALETTE_NEUTRAL,
                AppearanceConfig.MONET_PALETTE_RAINBOW,
                AppearanceConfig.MONET_PALETTE_FRUIT_SALAD,
                AppearanceConfig.MONET_PALETTE_MONOCHROME,
                AppearanceConfig.MONET_PALETTE_FIDELITY,
                AppearanceConfig.MONET_PALETTE_CONTENT
        };
        final int[] paletteLabels = {
                R.string.MonetPaletteFollowTheme,
                R.string.MonetPaletteVibrant,
                R.string.MonetPaletteExpressive,
                R.string.MonetPaletteTonalSpot,
                R.string.MonetPaletteNeutral,
                R.string.MonetPaletteRainbow,
                R.string.MonetPaletteFruitSalad,
                R.string.MonetPaletteMonochrome,
                R.string.MonetPaletteFidelity,
                R.string.MonetPaletteContent
        };
        final Chip[] paletteChipViews = new Chip[paletteValues.length];
        for (int i = 0; i < paletteValues.length; i++) {
            final int paletteVal = paletteValues[i];
            Chip chip = new Chip(context, getString(paletteLabels[i]),
                    () -> AppearanceConfig.monetPaletteStyle() == paletteVal,
                    ignored -> {
                        if (AppearanceConfig.monetPaletteStyle() != paletteVal) {
                            AppearanceConfig.monetPaletteStyle.setConfigInt(paletteVal);
                            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                                tw.nekomimi.nekogram.helpers.MonetHelper.invalidateCache();
                            }
                            for (Chip c : paletteChipViews) {
                                if (c != null) {
                                    c.refresh();
                                }
                            }
                            changed();
                        }
                    });
            paletteChipViews[i] = chip;
            paletteChips.addView(chip);
            parts.add(chip);
        }

        addHeader(R.string.OEAppearancePlayerCoverShape);
        addSegmented(new String[]{
                getString(R.string.OEAppearancePlayerCoverShapeDisabled),
                getString(R.string.OEAppearancePlayerCoverShapeCycle),
                getString(R.string.OEAppearancePlayerCoverShapeRandom)
        }, () -> {
            int shape = AppearanceConfig.playerCoverShape();
            if (shape == AppearanceConfig.COVER_SHAPE_DISABLED) return 0;
            if (shape == AppearanceConfig.COVER_SHAPE_CYCLE) return 1;
            if (shape == AppearanceConfig.COVER_SHAPE_RANDOM) return 2;
            return -1;
        }, value -> {
            int mapped = value == 0 ? AppearanceConfig.COVER_SHAPE_DISABLED
                    : value == 1 ? AppearanceConfig.COVER_SHAPE_CYCLE : AppearanceConfig.COVER_SHAPE_RANDOM;
            AppearanceConfig.playerCoverShape.setConfigInt(mapped);
            PlayerArt.clearTrackShapesCache();
        });
        addActionRow(
                () -> {
                    int shape = AppearanceConfig.playerCoverShape();
                    if (shape >= 0 && shape < Md3AvatarShapes.SHAPE_NAMES.length) {
                        return getString(R.string.OEAppearancePlayerCoverShapeCustom) + ": " + Md3AvatarShapes.SHAPE_NAMES[shape];
                    }
                    return getString(R.string.OEAppearancePlayerCoverShapeCustom);
                },
                () -> {
                    if (listener != null) {
                        listener.onOpenCoverShapePicker(false);
                    }
                }
        );

        ChipGroup coverChips = addChips();
        addChip(coverChips, R.string.OEPlayerCoverSwipe, AppearanceConfig.playerSwipeTrack);
        addChip(coverChips, R.string.OEAppearancePlayerCropCover, AppearanceConfig.playerCropCover);
        addChip(coverChips, R.string.OEAppearancePlayerKeepScreenOn, AppearanceConfig.playerKeepScreenOn);

        section = sections[1];
        addInfo(R.string.OEPlayerEditorTapHint);
        titleCard = new ElementCard(context, TARGET_TITLE, getString(R.string.OEPlayerStyleTitleSection), null, false);
        section.addView(titleCard, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 8, 16, 0));
        section = titleCard.body;
        addSegmented(new String[]{getString(R.string.OEPlayerAlignStart), getString(R.string.OEPlayerAlignCenter)},
                () -> PlayerStyle.titleCentered() ? 1 : 0, value -> AppearanceConfig.playerTitleAlign.setConfigInt(value));
        addSegmented(new String[]{
                getString(R.string.OEPlayerSizeSmall), getString(R.string.OEPlayerSizeMedium), getString(R.string.OEPlayerSizeLarge)
        }, PlayerStyle::titleSize, value -> AppearanceConfig.playerTitleSize.setConfigInt(value));
        addSegmented(new String[]{getString(R.string.OEPlayerTitleBelow), getString(R.string.OEPlayerTitleAboveCover)},
                () -> AppearanceConfig.playerTitleAbove.Bool() ? 1 : 0, value -> AppearanceConfig.playerTitleAbove.setConfigBool(value == 1));
        ChipGroup titleChips = addChips();
        addChip(titleChips, R.string.OEPlayerShowLike, AppearanceConfig.playerShowLike);
        addChip(titleChips, R.string.OEPlayerShowSource, AppearanceConfig.playerShowSource);

        blockCards = new LinearLayout(context);
        blockCards.setOrientation(VERTICAL);
        sections[1].addView(blockCards, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 12, 16, 0));

        blockCard[PlayerStyle.BLOCK_PROGRESS] = new ElementCard(context, TARGET_PROGRESS, getString(R.string.OEPlayerBlockProgress), null, true);
        section = blockCard[PlayerStyle.BLOCK_PROGRESS].body;
        addCardLabel(R.string.OEAppearancePlayerSeekbarStyle);
        addSegmented(new String[]{
                getString(R.string.OEAppearancePlayerSeekbarWavy),
                getString(R.string.OEAppearancePlayerSeekbarStraight)
        }, () -> AppearanceConfig.playerSeekbarStyle() == 1 ? 1 : 0, value -> {
            AppearanceConfig.playerSeekbarStyle.setConfigInt(value);
            if (value == 0) {
                AppearanceConfig.playerWavy.setConfigBool(true);
            }
        });
        ChipGroup progressChips = addChips();
        waveChip = addChip(progressChips, R.string.OEPlayerShowWave, AppearanceConfig.playerWavy);
        addSlider(R.string.OEPlayerSeekbarThickness, 2, 16, 1, " dp",
                AppearanceConfig::playerSeekbarThickness, value -> AppearanceConfig.playerSeekbarThickness.setConfigInt(value));
        waveAmpSlider = addSlider(R.string.OEPlayerWaveAmplitude, 1, 16, 1, " dp",
                AppearanceConfig::playerWaveAmplitude, value -> AppearanceConfig.playerWaveAmplitude.setConfigInt(value));
        waveSpeedSlider = addSlider(R.string.OEPlayerWaveSpeed, 1, 20, 1, "",
                AppearanceConfig::playerWaveSpeed, value -> AppearanceConfig.playerWaveSpeed.setConfigInt(value));
        addCardLabel(R.string.OEPlayerSeekbarIndicator);
        addSegmented(new String[]{
                getString(R.string.OEPlayerSeekbarIndicatorDot),
                getString(R.string.OEPlayerSeekbarIndicatorBar),
                getString(R.string.Hide)
        }, () -> {
            int ind = AppearanceConfig.playerSeekbarIndicator();
            return ind < 0 || ind > 2 ? 0 : ind;
        }, value -> AppearanceConfig.playerSeekbarIndicator.setConfigInt(value));

        blockCard[PlayerStyle.BLOCK_CONTROLS] = new ElementCard(context, TARGET_CONTROLS, getString(R.string.OEPlayerBlockControls), null, true);
        section = blockCard[PlayerStyle.BLOCK_CONTROLS].body;
        addSegmented(new String[]{
                getString(R.string.OEPlayerControlsCompact), getString(R.string.OEPlayerControlsNormal), getString(R.string.OEPlayerControlsLarge)
        }, () -> {
            int value = AppearanceConfig.playerControlsSize.Int();
            return value < 0 || value > 2 ? 1 : value;
        }, value -> AppearanceConfig.playerControlsSize.setConfigInt(value));
        ChipGroup controlChips = addChips();
        addChip(controlChips, R.string.OEPlayerShowModes, AppearanceConfig.playerShowModes);

        blockCard[PlayerStyle.BLOCK_ACTIONS] = new ElementCard(context, TARGET_ACTIONS, getString(R.string.OEPlayerBlockActions),
                AppearanceConfig.playerShowActions, true);
        section = blockCard[PlayerStyle.BLOCK_ACTIONS].body;
        addSegmented(new String[]{getString(R.string.OEPlayerActionsButtons), getString(R.string.OEPlayerActionsIsland)},
                () -> PlayerStyle.actionsIsland() ? 1 : 0, value -> AppearanceConfig.playerActionsStyle.setConfigInt(value));
        addCardLabel(R.string.OEPlayerActionButtons);
        ChipGroup actionChips = addChips();
        for (int i = 0; i < ACTION_KEYS.length; i++) {
            final String actionKey = ACTION_KEYS[i];
            Chip chip = new Chip(context, getString(ACTION_LABELS[i]), () -> isActionEnabled(actionKey), enabled -> toggleAction(actionKey, enabled));
            actionChips.addView(chip);
            parts.add(chip);
        }
        layoutBlockCards();

        section = sections[1];
        addInfo(R.string.OEPlayerLayoutInfo);

        addHeader(R.string.OEAppearancePlayerMediaSeekbarStyle);
        ChipGroup mediaSeekbarChips = addChips();
        addChip(mediaSeekbarChips, R.string.OEAppearancePlayerChatSeekbar, AppearanceConfig.chatMediaSeekbarEnabled);
        addChip(mediaSeekbarChips, R.string.OEAppearancePlayerClassicSeekbar, AppearanceConfig.classicPlayerSeekbarEnabled);
        addSegmented(new String[]{
                getString(R.string.OEAppearancePlayerSeekbarWavy),
                getString(R.string.OEAppearancePlayerSeekbarStraight)
        }, () -> AppearanceConfig.mediaSeekbarStyle() == 1 ? 1 : 0, value -> AppearanceConfig.mediaSeekbarStyle.setConfigInt(value));
        addHeader(R.string.OEAppearancePlayerMediaSeekbarIndicator);
        addSegmented(new String[]{
                getString(R.string.OEPlayerSeekbarIndicatorBar),
                getString(R.string.OEPlayerSeekbarIndicatorDot),
                getString(R.string.OEPlayerSeekbarIndicatorNone)
        }, () -> {
            int ind = AppearanceConfig.mediaSeekbarIndicator();
            return ind < 0 || ind > 2 ? 0 : ind;
        }, value -> AppearanceConfig.mediaSeekbarIndicator.setConfigInt(value));

        section = sections[2];
        miniPreview = PlayerMiniView.preview(context);
        section.addView(miniPreview, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, PlayerMiniView.HEIGHT_DP + 16));
        addHeader(R.string.OEAppearancePlayerMiniCoverShape);
        addSegmented(new String[]{
                getString(R.string.OEAppearancePlayerCoverShapeFollow),
                getString(R.string.OEAppearancePlayerCoverShapeDisabled),
                getString(R.string.OEAppearancePlayerCoverShapeCycle),
                getString(R.string.OEAppearancePlayerCoverShapeRandom)
        }, () -> {
            int shape = AppearanceConfig.playerMiniCoverShape();
            if (shape == AppearanceConfig.COVER_SHAPE_FOLLOW) return 0;
            if (shape == AppearanceConfig.COVER_SHAPE_DISABLED) return 1;
            if (shape == AppearanceConfig.COVER_SHAPE_CYCLE) return 2;
            if (shape == AppearanceConfig.COVER_SHAPE_RANDOM) return 3;
            return -1;
        }, value -> {
            int mapped = value == 0 ? AppearanceConfig.COVER_SHAPE_FOLLOW
                    : value == 1 ? AppearanceConfig.COVER_SHAPE_DISABLED
                    : value == 2 ? AppearanceConfig.COVER_SHAPE_CYCLE : AppearanceConfig.COVER_SHAPE_RANDOM;
            AppearanceConfig.playerMiniCoverShape.setConfigInt(mapped);
            PlayerArt.clearTrackShapesCache();
        });
        addActionRow(
                () -> {
                    int shape = AppearanceConfig.playerMiniCoverShape();
                    if (shape >= 0 && shape < Md3AvatarShapes.SHAPE_NAMES.length) {
                        return getString(R.string.OEAppearancePlayerCoverShapeCustom) + ": " + Md3AvatarShapes.SHAPE_NAMES[shape];
                    }
                    return getString(R.string.OEAppearancePlayerCoverShapeCustom);
                },
                () -> {
                    if (listener != null) {
                        listener.onOpenCoverShapePicker(true);
                    }
                }
        );
        ChipGroup miniChips = addChips();
        addChip(miniChips, R.string.OEPlayerMiniWavy, AppearanceConfig.playerMiniWavy);
        addActionRow(() -> getString(R.string.OEAppearancePlayerSettings), () -> {
            if (listener != null) {
                listener.onOpenFullSettings();
            }
        });

        selectSection(selectedSection);
        refreshVisibility();
        setColors(colors);
    }

    private static boolean isActionEnabled(String key) {
        for (String part : AppearanceConfig.playerActionButtons().split(",")) {
            if (key.equals(part.trim())) {
                return true;
            }
        }
        return false;
    }

    private void toggleAction(String key, boolean enabled) {
        ArrayList<String> next = new ArrayList<>();
        for (String k : ACTION_KEYS) {
            boolean was = isActionEnabled(k);
            boolean keep = k.equals(key) ? enabled : was;
            if (keep) {
                next.add(k);
            }
        }
        if (next.isEmpty()) {
            return;
        }
        AppearanceConfig.playerActionButtons.setConfigString(TextUtils.join(",", next));
        changed();
    }

    public void focus(int target) {
        if (target == TARGET_COVER) {
            selectSection(0);
            return;
        }
        ElementCard card = target == TARGET_TITLE ? titleCard : target == TARGET_PROGRESS ? blockCard[PlayerStyle.BLOCK_PROGRESS]
                : target == TARGET_CONTROLS ? blockCard[PlayerStyle.BLOCK_CONTROLS]
                : target == TARGET_ACTIONS ? blockCard[PlayerStyle.BLOCK_ACTIONS] : null;
        if (card == null) {
            return;
        }
        if (selectedSection != 1) {
            selectSection(1);
        }
        expand(card, true);
        postDelayed(() -> scrollToCard(card), 260);
    }

    private void scrollToCard(View card) {
        if (!(getParent() instanceof ScrollView)) {
            return;
        }
        int y = 0;
        for (View view = card; view != null && view != this; view = view.getParent() instanceof View ? (View) view.getParent() : null) {
            y += view.getTop();
        }
        ((ScrollView) getParent()).smoothScrollTo(0, Math.max(0, y - dp(8)));
    }

    private void expand(ElementCard card, boolean animated) {
        if (animated && isLaidOut()) {
            TransitionManager.beginDelayedTransition(this, new AutoTransition().setDuration(220));
        }
        for (ElementCard item : new ElementCard[]{titleCard, blockCard[0], blockCard[1], blockCard[2]}) {
            if (item != null) {
                item.setExpanded(item == card);
                item.bindShape();
            }
        }
    }

    private static int blockOf(int target) {
        return target == TARGET_PROGRESS ? PlayerStyle.BLOCK_PROGRESS
                : target == TARGET_CONTROLS ? PlayerStyle.BLOCK_CONTROLS : PlayerStyle.BLOCK_ACTIONS;
    }

    private void moveBlock(int block, int delta) {
        int[] order = PlayerStyle.order();
        int index = -1;
        for (int i = 0; i < order.length; i++) {
            if (order[i] == block) {
                index = i;
            }
        }
        int target = index + delta;
        if (index < 0 || target < 0 || target >= order.length) {
            return;
        }
        int tmp = order[index];
        order[index] = order[target];
        order[target] = tmp;
        PlayerStyle.setOrder(order);
        if (isLaidOut()) {
            TransitionManager.beginDelayedTransition(blockCards, new ChangeBounds().setDuration(220));
        }
        layoutBlockCards();
        changed();
    }

    private void layoutBlockCards() {
        if (blockCards == null) {
            return;
        }
        int[] order = PlayerStyle.order();
        blockCards.removeAllViews();
        for (int i = 0; i < order.length; i++) {
            ElementCard card = blockCard[order[i]];
            blockCards.addView(card, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, i == 0 ? 0 : 2, 0, 0));
            card.setPosition(i, order.length);
        }
    }

    private void selectSection(int index) {
        selectedSection = Math.max(0, Math.min(sections.length - 1, index));
        for (int i = 0; i < sections.length; i++) {
            sections[i].setVisibility(i == selectedSection ? VISIBLE : GONE);
        }
        if (getParent() instanceof ScrollView) {
            ((ScrollView) getParent()).scrollTo(0, 0);
        }
    }

    public void setColors(PlayerColors colors) {
        this.colors = colors;
        for (Part part : parts) {
            part.bind(colors);
        }
    }

    public void refresh() {
        for (Part part : parts) {
            part.refresh();
        }
        layoutBlockCards();
        refreshVisibility();
        refreshMini();
    }

    private void refreshMini() {
        if (miniPreview != null) {
            miniPreview.applyStyle(true);
        }
        PlayerMiniView.styleChanged();
    }

    private void changed() {
        refreshVisibility();
        refreshMini();
        if (listener != null) {
            listener.onStyleChanged();
        }
    }

    private void refreshVisibility() {
        boolean wavy = AppearanceConfig.playerSeekbarStyle() != 1 && AppearanceConfig.playerWavy.Bool();
        setVisible(waveChip, AppearanceConfig.playerSeekbarStyle() != 1);
        setVisible(waveAmpSlider, wavy);
        setVisible(waveSpeedSlider, wavy);
    }

    private static void setVisible(View view, boolean visible) {
        if (view != null) {
            view.setVisibility(visible ? VISIBLE : GONE);
        }
    }

    private void addHeader(int textRes) {
        TextView header = new TextView(getContext());
        header.setText(getString(textRes));
        header.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        header.setTypeface(AndroidUtilities.bold());
        section.addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24, 20, 24, 8));
        parts.add(new Part() {
            @Override
            public void bind(PlayerColors c) {
                header.setTextColor(c.primary);
            }

            @Override
            public void refresh() {
            }
        });
    }

    private void addCardLabel(int textRes) {
        TextView label = new TextView(getContext());
        label.setText(getString(textRes));
        label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        label.setTypeface(AndroidUtilities.bold());
        section.addView(label, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 20, 10, 20, 4));
        parts.add(new Part() {
            @Override
            public void bind(PlayerColors c) {
                label.setTextColor(c.onSurfaceVariant);
            }

            @Override
            public void refresh() {
            }
        });
    }

    private void addActionRow(LabelSupplier labelSupplier, Runnable onClick) {
        ActionButtonRow row = new ActionButtonRow(getContext(), labelSupplier, onClick);
        section.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 44, 16, 6, 16, 4));
        parts.add(row);
    }

    private interface LabelSupplier {
        String get();
    }

    private static class ActionButtonRow extends TextView implements Part {

        private final LabelSupplier labelSupplier;
        private final GradientDrawable background = new GradientDrawable();

        ActionButtonRow(Context context, LabelSupplier labelSupplier, Runnable onClick) {
            super(context);
            this.labelSupplier = labelSupplier;
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            setTypeface(AndroidUtilities.bold());
            setGravity(Gravity.CENTER);
            setSingleLine(true);
            setEllipsize(TextUtils.TruncateAt.END);
            setPadding(dp(16), 0, dp(16), 0);
            background.setCornerRadius(dp(18));
            setOnClickListener(v -> {
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                onClick.run();
            });
            refresh();
        }

        @Override
        public void bind(PlayerColors c) {
            background.setColor(c.surfaceHigh);
            setTextColor(c.primary);
            GradientDrawable mask = new GradientDrawable();
            mask.setCornerRadius(dp(18));
            mask.setColor(0xffffffff);
            setBackground(new RippleDrawable(ColorStateList.valueOf(c.ripple()), background, mask));
            refresh();
        }

        @Override
        public void refresh() {
            setText(labelSupplier.get());
        }
    }

    private void addInfo(int textRes) {
        TextView info = new TextView(getContext());
        info.setText(getString(textRes));
        info.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        section.addView(info, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24, 6, 24, 4));
        parts.add(new Part() {
            @Override
            public void bind(PlayerColors c) {
                info.setTextColor(c.onSurfaceVariant);
            }

            @Override
            public void refresh() {
            }
        });
    }

    private View addSegmented(String[] options, IntSupplier getter, IntConsumer setter) {
        Segmented segmented = new Segmented(getContext(), options, getter, value -> {
            setter.accept(value);
            changed();
        });
        segmented.inset = section.getParent() instanceof ElementCard;
        section.addView(segmented, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 44, 16, 4, 16, 4));
        parts.add(segmented);
        return segmented;
    }

    private View addSlider(int labelRes, int min, int max, int step, String suffix, IntSupplier getter, IntConsumer setter) {
        SliderRow row = new SliderRow(getContext(), getString(labelRes), min, max, step, suffix, getter, value -> {
            setter.accept(value);
            changed();
        });
        section.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 24, 4, 24, 0));
        parts.add(row);
        return row;
    }

    private ChipGroup addChips() {
        ChipGroup group = new ChipGroup(getContext());
        section.addView(group, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 16, 10, 16, 6));
        return group;
    }

    private View addChip(ChipGroup group, int labelRes, ConfigItem item) {
        Chip chip = new Chip(getContext(), getString(labelRes), item::Bool, value -> {
            item.setConfigBool(value);
            changed();
        });
        group.addView(chip);
        parts.add(chip);
        return chip;
    }

    private interface BoolSupplier {
        boolean get();
    }

    private interface BoolConsumer {
        void accept(boolean value);
    }

    private static class Segmented extends LinearLayout implements Part {

        private final TextView[] items;
        private final GradientDrawable[] backgrounds;
        private final IntSupplier getter;
        private PlayerColors colors;
        boolean inset;

        Segmented(Context context, String[] options, IntSupplier getter, IntConsumer onSelect) {
            super(context);
            this.getter = getter;
            setOrientation(HORIZONTAL);
            items = new TextView[options.length];
            backgrounds = new GradientDrawable[options.length];
            for (int i = 0; i < options.length; i++) {
                final int index = i;
                TextView item = new TextView(context);
                item.setText(options[i]);
                item.setGravity(Gravity.CENTER);
                item.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
                item.setTypeface(AndroidUtilities.bold());
                item.setSingleLine(true);
                item.setEllipsize(TextUtils.TruncateAt.END);
                item.setPadding(dp(6), 0, dp(6), 0);
                GradientDrawable bg = new GradientDrawable();
                float outer = dp(22);
                float inner = dp(6);
                float l = i == 0 ? outer : inner;
                float r = i == options.length - 1 ? outer : inner;
                bg.setCornerRadii(new float[]{l, l, r, r, r, r, l, l});
                backgrounds[i] = bg;
                item.setBackground(bg);
                item.setOnClickListener(v -> {
                    if (getter.getAsInt() != index) {
                        v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                        onSelect.accept(index);
                        refresh();
                    }
                });
                items[i] = item;
                addView(item, LayoutHelper.createLinear(0, LayoutHelper.MATCH_PARENT, 1f, i == 0 ? 0 : 2, 0, 0, 0));
            }
        }

        @Override
        public void bind(PlayerColors c) {
            colors = c;
            refresh();
        }

        @Override
        public void refresh() {
            if (colors == null) {
                return;
            }
            int selected = getter.getAsInt();
            for (int i = 0; i < items.length; i++) {
                boolean on = i == selected;
                backgrounds[i].setColor(on ? colors.secondaryContainer : inset ? colors.surfaceContainer : colors.surfaceHigh);
                items[i].setTextColor(on ? colors.onSecondaryContainer : colors.onSurfaceVariant);
                items[i].setSelected(on);
            }
        }
    }

    private static class SliderRow extends LinearLayout implements Part {

        private final TextView label;
        private final TextView valueView;
        private final Md3SliderView bar;
        private final int min;
        private final int max;
        private final int step;
        private final String suffix;
        private final IntSupplier getter;

        SliderRow(Context context, String text, int min, int max, int step, String suffix, IntSupplier getter, IntConsumer onChange) {
            super(context);
            this.min = min;
            this.max = max;
            this.step = step;
            this.suffix = suffix;
            this.getter = getter;
            setOrientation(VERTICAL);
            LinearLayout top = new LinearLayout(context);
            top.setOrientation(HORIZONTAL);
            label = new TextView(context);
            label.setText(text);
            label.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            top.addView(label, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f));
            valueView = new TextView(context);
            valueView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            valueView.setTypeface(AndroidUtilities.bold());
            valueView.setFontFeatureSettings("tnum");
            top.addView(valueView, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT));
            addView(top, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, 0, 8, 0, 0));
            bar = new Md3SliderView(context);
            bar.setContentDescription(text);
            bar.setDelegate(new Md3SliderView.Delegate() {
                private int last = Integer.MIN_VALUE;

                @Override
                public void onSeekStart() {
                    last = getter.getAsInt();
                }

                @Override
                public void onSeekMove(float progress) {
                    apply(progress, false);
                }

                @Override
                public void onSeekEnd(float progress, boolean commit) {
                    apply(progress, true);
                }

                private void apply(float progress, boolean end) {
                    int value = snap(progress);
                    valueView.setText(format(value));
                    if (value != last) {
                        last = value;
                        bar.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK);
                        onChange.accept(value);
                    }
                    if (end) {
                        bar.setProgress(fraction(value));
                    }
                }
            });
            addView(bar, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 40));
            refresh();
        }

        private int snap(float progress) {
            float raw = min + (max - min) * progress;
            int value = Math.round(raw / step) * step;
            return Math.max(min, Math.min(max, value));
        }

        private float fraction(int value) {
            return (value - min) / (float) Math.max(1, max - min);
        }

        private String format(int value) {
            return suffix.isEmpty() ? String.valueOf(value) : value + suffix;
        }

        @Override
        public void bind(PlayerColors c) {
            label.setTextColor(c.onSurface);
            valueView.setTextColor(c.primary);
            bar.setColors(c.primary, c.secondaryContainer);
        }

        @Override
        public void refresh() {
            int value = getter.getAsInt();
            valueView.setText(format(value));
            bar.setProgress(fraction(value));
        }
    }

    /**
     * Fixed-style Material 3 Expressive slider for PlayerStyleEditor settings so it is
     * never distorted by the player's own seekbar thickness/style preferences.
     */
    private static class Md3SliderView extends View {

        interface Delegate {
            void onSeekStart();

            void onSeekMove(float progress);

            void onSeekEnd(float progress, boolean commit);
        }

        private final Paint activePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private Delegate delegate;
        private float progress;
        private float dragProgress;
        private boolean dragging;

        Md3SliderView(Context context) {
            super(context);
            setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_YES);
        }

        void setDelegate(Delegate delegate) {
            this.delegate = delegate;
        }

        void setColors(int active, int inactive) {
            activePaint.setColor(active);
            trackPaint.setColor(inactive);
            invalidate();
        }

        void setProgress(float value) {
            progress = Math.max(0f, Math.min(1f, value));
            if (!dragging) {
                invalidate();
            }
        }

        private float leftEdge() {
            return dp(4);
        }

        private float rightEdge() {
            return getWidth() - dp(4);
        }

        private float progressAt(float x) {
            float w = rightEdge() - leftEdge();
            if (w <= 0f) {
                return 0f;
            }
            return Math.max(0f, Math.min(1f, (x - leftEdge()) / w));
        }

        @Override
        public boolean onTouchEvent(MotionEvent event) {
            if (!isEnabled()) {
                return false;
            }
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN:
                    dragging = true;
                    if (getParent() != null) {
                        getParent().requestDisallowInterceptTouchEvent(true);
                    }
                    dragProgress = progressAt(event.getX());
                    performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    if (delegate != null) {
                        delegate.onSeekStart();
                        delegate.onSeekMove(dragProgress);
                    }
                    invalidate();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    if (dragging) {
                        dragProgress = progressAt(event.getX());
                        if (delegate != null) {
                            delegate.onSeekMove(dragProgress);
                        }
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_UP:
                    if (dragging) {
                        dragging = false;
                        progress = dragProgress;
                        if (delegate != null) {
                            delegate.onSeekEnd(progress, true);
                        }
                        invalidate();
                    }
                    return true;
                case MotionEvent.ACTION_CANCEL:
                    if (dragging) {
                        dragging = false;
                        if (delegate != null) {
                            delegate.onSeekEnd(progress, false);
                        }
                        invalidate();
                    }
                    return true;
            }
            return super.onTouchEvent(event);
        }

        @Override
        protected void onDraw(@NonNull Canvas canvas) {
            final float left = leftEdge();
            final float right = rightEdge();
            if (right <= left) {
                return;
            }
            final float cy = getHeight() / 2f;
            final float trackHeight = dp(16);
            final float trackRadius = trackHeight / 2f;
            final float thumbWidth = dp(4);
            final float thumbHeight = dp(dragging ? 32 : 28);
            final float thumbRadius = thumbWidth / 2f;
            final float gap = dp(6);
            final float dotRadius = AndroidUtilities.dpf2(2f);

            final float p = dragging ? dragProgress : progress;
            final float thumbCx = left + p * (right - left);
            final float activeRight = thumbCx - thumbWidth / 2f - gap;
            final float inactiveLeft = thumbCx + thumbWidth / 2f + gap;

            if (activeRight > left) {
                rect.set(left, cy - trackRadius, activeRight, cy + trackRadius);
                canvas.drawRoundRect(rect, trackRadius, trackRadius, activePaint);
            }
            if (inactiveLeft < right) {
                rect.set(inactiveLeft, cy - trackRadius, right, cy + trackRadius);
                canvas.drawRoundRect(rect, trackRadius, trackRadius, trackPaint);
            }

            final float endDotX = right - trackRadius;
            if (endDotX > inactiveLeft + dp(2)) {
                canvas.drawCircle(endDotX, cy, dotRadius, activePaint);
            }

            rect.set(thumbCx - thumbRadius, cy - thumbHeight / 2f, thumbCx + thumbRadius, cy + thumbHeight / 2f);
            canvas.drawRoundRect(rect, thumbRadius, thumbRadius, activePaint);
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.SeekBar");
            info.setRangeInfo(AccessibilityNodeInfo.RangeInfo.obtain(
                    AccessibilityNodeInfo.RangeInfo.RANGE_TYPE_PERCENT, 0, 100, progress * 100f));
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_FORWARD);
            info.addAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_SCROLL_BACKWARD);
        }

        @Override
        public boolean performAccessibilityAction(int action, Bundle arguments) {
            if (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                    || action == AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD) {
                float value = Math.max(0f, Math.min(1f,
                        progress + (action == AccessibilityNodeInfo.ACTION_SCROLL_FORWARD ? 0.05f : -0.05f)));
                progress = value;
                if (delegate != null) {
                    delegate.onSeekStart();
                    delegate.onSeekMove(value);
                    delegate.onSeekEnd(value, true);
                }
                invalidate();
                return true;
            }
            return super.performAccessibilityAction(action, arguments);
        }
    }

    private static class ChipGroup extends ViewGroup {

        ChipGroup(Context context) {
            super(context);
        }

        @Override
        protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
            int width = MeasureSpec.getSize(widthMeasureSpec);
            int gap = dp(8);
            int x = 0;
            int y = 0;
            int rowHeight = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == GONE) {
                    continue;
                }
                child.measure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.AT_MOST),
                        MeasureSpec.makeMeasureSpec(dp(32), MeasureSpec.EXACTLY));
                int childWidth = child.getMeasuredWidth();
                if (x > 0 && x + childWidth > width) {
                    x = 0;
                    y += rowHeight + gap;
                    rowHeight = 0;
                }
                x += childWidth + gap;
                rowHeight = Math.max(rowHeight, child.getMeasuredHeight());
            }
            setMeasuredDimension(width, y + rowHeight);
        }

        @Override
        protected void onLayout(boolean changed, int l, int t, int r, int b) {
            int width = r - l;
            int gap = dp(8);
            int x = 0;
            int y = 0;
            int rowHeight = 0;
            for (int i = 0; i < getChildCount(); i++) {
                View child = getChildAt(i);
                if (child.getVisibility() == GONE) {
                    continue;
                }
                int childWidth = child.getMeasuredWidth();
                int childHeight = child.getMeasuredHeight();
                if (x > 0 && x + childWidth > width) {
                    x = 0;
                    y += rowHeight + gap;
                    rowHeight = 0;
                }
                int left = LocaleController.isRTL ? width - x - childWidth : x;
                child.layout(left, y, left + childWidth, y + childHeight);
                x += childWidth + gap;
                rowHeight = Math.max(rowHeight, childHeight);
            }
        }
    }

    private static class Chip extends TextView implements Part {

        private final BoolSupplier getter;
        private final GradientDrawable background = new GradientDrawable();
        private final PlayerIcon check = PlayerIcon.stroke(PlayerIcon.CHECK, 18);
        private PlayerColors colors;

        Chip(Context context, String text, BoolSupplier getter, BoolConsumer onChange) {
            super(context);
            this.getter = getter;
            setText(text);
            setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
            setTypeface(AndroidUtilities.bold());
            setGravity(Gravity.CENTER_VERTICAL);
            setSingleLine(true);
            setEllipsize(TextUtils.TruncateAt.END);
            setCompoundDrawablePadding(dp(8));
            background.setCornerRadius(dp(8));
            setOnClickListener(v -> {
                boolean value = !getter.get();
                v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                onChange.accept(value);
                refresh();
            });
        }

        @Override
        public void bind(PlayerColors c) {
            colors = c;
            GradientDrawable mask = new GradientDrawable();
            mask.setCornerRadius(dp(8));
            mask.setColor(0xffffffff);
            setBackground(new RippleDrawable(ColorStateList.valueOf(c.ripple()), background, mask));
            refresh();
        }

        @Override
        public void refresh() {
            if (colors == null) {
                return;
            }
            boolean on = getter.get();
            setSelected(on);
            background.setColor(on ? colors.secondaryContainer : 0);
            background.setStroke(on ? 0 : dp(1), colors.outlineVariant);
            int textColor = on ? colors.onSecondaryContainer : colors.onSurfaceVariant;
            setTextColor(textColor);
            if (on) {
                check.setColor(textColor);
                setCompoundDrawablesRelativeWithIntrinsicBounds(check, null, null, null);
                setPaddingRelative(dp(8), 0, dp(16), 0);
            } else {
                setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, null, null);
                setPaddingRelative(dp(16), 0, dp(16), 0);
            }
        }

        @Override
        public void onInitializeAccessibilityNodeInfo(AccessibilityNodeInfo info) {
            super.onInitializeAccessibilityNodeInfo(info);
            info.setClassName("android.widget.CheckBox");
            info.setCheckable(true);
            info.setChecked(getter.get());
        }
    }

    private class ElementCard extends LinearLayout implements Part {

        private final int target;
        private final ConfigItem visibility;
        private final FrameLayout header;
        private final TextView title;
        private final MorphButton eye;
        private final MorphButton up;
        private final MorphButton down;
        private final PlayerIcon chevronDown = PlayerIcon.stroke(PlayerIcon.CHEVRON_DOWN, 18);
        private final PlayerIcon chevronUp = PlayerIcon.stroke(PlayerIcon.CHEVRON_UP, 18);
        private final GradientDrawable background = new GradientDrawable();
        final LinearLayout body;
        private PlayerColors colors;
        private boolean expanded;
        private int position;
        private int count = 1;

        ElementCard(Context context, int target, String text, ConfigItem visibility, boolean movable) {
            super(context);
            this.target = target;
            this.visibility = visibility;
            setOrientation(VERTICAL);
            setBackground(background);
            header = new FrameLayout(context);
            header.setOnClickListener(v -> expand(expanded ? null : this, true));
            title = new TextView(context);
            title.setText(text);
            title.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
            title.setTypeface(AndroidUtilities.bold());
            title.setSingleLine(true);
            title.setEllipsize(TextUtils.TruncateAt.END);
            title.setCompoundDrawablePadding(dp(6));
            int buttons = (movable ? 2 : 0) + (visibility != null ? 1 : 0);
            header.addView(title, LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT,
                    Gravity.CENTER_VERTICAL | Gravity.LEFT, 16, 0, 12 + 44 * buttons, 0));
            int right = 8;
            if (movable) {
                down = new MorphButton(context, PlayerIcon.stroke(PlayerIcon.ARROW_DOWN, 20));
                down.setRadius(dp(20), false);
                down.setContentDescription(getString(R.string.OEPlayerMoveDown));
                down.setOnClickListener(v -> moveBlock(blockOf(target), 1));
                header.addView(down, LayoutHelper.createFrame(40, 40, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, right, 0));
                right += 44;
                up = new MorphButton(context, PlayerIcon.stroke(PlayerIcon.ARROW_UP, 20));
                up.setRadius(dp(20), false);
                up.setContentDescription(getString(R.string.OEPlayerMoveUp));
                up.setOnClickListener(v -> moveBlock(blockOf(target), -1));
                header.addView(up, LayoutHelper.createFrame(40, 40, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, right, 0));
                right += 44;
            } else {
                up = null;
                down = null;
            }
            if (visibility != null) {
                eye = new MorphButton(context, PlayerIcon.stroke(PlayerIcon.EYE, 20));
                eye.setAltIcon(PlayerIcon.stroke(PlayerIcon.EYE_OFF, 20));
                eye.setRadius(dp(20), false);
                eye.setOnClickListener(v -> {
                    visibility.setConfigBool(!visibility.Bool());
                    refresh();
                    changed();
                });
                header.addView(eye, LayoutHelper.createFrame(40, 40, Gravity.CENTER_VERTICAL | Gravity.RIGHT, 0, 0, right, 0));
            } else {
                eye = null;
            }
            addView(header, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, 56));
            body = new LinearLayout(context);
            body.setOrientation(VERTICAL);
            body.setPadding(0, 0, 0, dp(12));
            body.setVisibility(GONE);
            addView(body, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
            parts.add(this);
            refresh();
        }

        void setExpanded(boolean value) {
            expanded = value;
            body.setVisibility(value ? VISIBLE : GONE);
            title.setCompoundDrawablesRelativeWithIntrinsicBounds(null, null, value ? chevronUp : chevronDown, null);
        }

        void setPosition(int position, int count) {
            this.position = position;
            this.count = count;
            if (up != null) {
                up.setEnabled(position > 0);
                up.setAlpha(position > 0 ? 1f : 0.38f);
                down.setEnabled(position < count - 1);
                down.setAlpha(position < count - 1 ? 1f : 0.38f);
            }
            bindShape();
        }

        void bindShape() {
            int topDp = position == 0 ? 20 : 6;
            int bottomDp = position == count - 1 ? 20 : 6;
            float top = dp(topDp);
            float bottom = dp(bottomDp);
            background.setCornerRadii(new float[]{top, top, top, top, bottom, bottom, bottom, bottom});
            if (colors != null) {
                header.setBackground(Theme.createRadSelectorDrawable(colors.ripple(), topDp, expanded ? 0 : bottomDp));
            }
        }

        @Override
        public void bind(PlayerColors c) {
            colors = c;
            background.setColor(c.surfaceHigh);
            title.setTextColor(c.onSurface);
            chevronDown.setColor(c.onSurfaceVariant);
            chevronUp.setColor(c.onSurfaceVariant);
            for (MorphButton button : new MorphButton[]{eye, up, down}) {
                if (button != null) {
                    button.setColors(c.surfaceContainer, c.onSurfaceVariant, c.surfaceContainer, c.onSurfaceVariant);
                }
            }
            bindShape();
            refresh();
        }

        @Override
        public void refresh() {
            boolean shown = visibility == null || visibility.Bool();
            title.setAlpha(shown ? 1f : 0.5f);
            if (eye != null) {
                eye.setAlt(!shown, isLaidOut());
                eye.setContentDescription(getString(shown ? R.string.Hide : R.string.Show));
            }
            setExpanded(expanded);
            bindShape();
        }
    }
}
