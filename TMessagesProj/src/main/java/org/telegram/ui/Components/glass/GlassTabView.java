package org.telegram.ui.Components.glass;

import static org.telegram.messenger.AndroidUtilities.dp;
import static org.telegram.messenger.AndroidUtilities.dpf2;
import static org.telegram.messenger.AndroidUtilities.lerp;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.text.TextPaint;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.RawRes;
import androidx.annotation.StringRes;
import androidx.core.graphics.ColorUtils;
import androidx.core.math.MathUtils;
import androidx.dynamicanimation.animation.FloatPropertyCompat;
import androidx.dynamicanimation.animation.SpringAnimation;
import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DocumentObject;
import org.telegram.messenger.ImageLocation;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MediaDataController;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.AnimatedTextView;
import org.telegram.ui.Components.AvatarDrawable;
import org.telegram.ui.Components.BackupImageView;
import org.telegram.ui.Components.CubicBezierInterpolator;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.Premium.PremiumGradient;
import org.telegram.ui.Components.RLottieDrawable;
import org.telegram.ui.Components.RLottieImageView;
import org.telegram.ui.Components.ScaleStateListAnimator;
import org.telegram.ui.MainTabsLayout;

import app.exteraless.appearance.MainTabsUiHelper;
import app.exteraless.components.ChatActivityEnterViewStaticIconView;

import me.vkryl.android.AnimatorUtils;
import me.vkryl.android.animator.BoolAnimator;
import me.vkryl.android.animator.FactorAnimator;

public class GlassTabView extends FrameLayout implements MainTabsLayout.Tab, FactorAnimator.Target, Theme.Colorable {
    private final TextView textView;
    private final RLottieImageView imageView;
    private BackupImageView backupImageView;
    private Theme.ResourcesProvider resourcesProvider;
    private final Paint paintCounterBackground = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final AnimatedTextView.AnimatedTextDrawable counter;

    private static final int ANIMATOR_ID_IS_SELECTED = 0;
    private static final int ANIMATOR_ID_COUNTER_VISIBLE = 1;
    private static final int ANIMATOR_ID_COUNTER_ERROR = 2;
    private static final int ANIMATOR_ID_SELECTED_INDICATOR_ALPHA = 3;

    private final BoolAnimator isSelectedAnimator = new BoolAnimator(ANIMATOR_ID_IS_SELECTED, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 320);
    private final BoolAnimator isHasCounterAnimator = new BoolAnimator(ANIMATOR_ID_COUNTER_VISIBLE, this, CubicBezierInterpolator.EASE_OUT_QUINT, 380);
    private final BoolAnimator isHasCounterErrorAnimator = new BoolAnimator(ANIMATOR_ID_COUNTER_ERROR, this, CubicBezierInterpolator.EASE_OUT_QUINT, 380);
    private final BoolAnimator selectedIndicatorAlphaAnimator = new BoolAnimator(ANIMATOR_ID_SELECTED_INDICATOR_ALPHA, this, AnimatorUtils.DECELERATE_INTERPOLATOR, 0L);
    private int colorSelected;
    private int colorSelectedText;
    private int colorDefault;
    private boolean usePremiumCounter;

    private TabAnimation tabAnimation;
    private TLRPC.TL_attachMenuBot tabAnimationBot;

    private final TextPaint defaultTextPaint;

    public GlassTabView(@NonNull Context context) {
        super(context);
        imageView = new RLottieImageView(context);
        addView(imageView, LayoutHelper.createFrame(44, 44, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, -6, 0, 0));

        imageView.setColorFilter(new PorterDuffColorFilter(Color.BLACK, PorterDuff.Mode.SRC_IN));

        textView = new TextView(context);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        textView.setSingleLine();
        textView.setLines(1);
        textView.setEllipsize(TextUtils.TruncateAt.END);
        textView.setTypeface(AndroidUtilities.bold());
        textView.setGravity(Gravity.CENTER);

        defaultTextPaint = new TextPaint(textView.getPaint());
        addView(textView, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 28.33f, 0, 0));

        counter = new AnimatedTextView.AnimatedTextDrawable();
        counter.setTypeface(AndroidUtilities.bold());
        counter.setCallback(this);
        counter.setGravity(Gravity.CENTER);
        counter.setTextColor(Color.WHITE);
        counter.setTextSize(dp(10));
    }

    private boolean hasVisualWidth;
    private float visualWidth;
    public void setVisualWidth(float width) {
        hasVisualWidth = true;
        if (visualWidth != width) {
            visualWidth = width;
            checkVisualWidth();
            invalidate();
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        checkVisualWidth();
    }

    private void checkVisualWidth() {
        if (mainTabExpressive) {
            return;
        }
        if (hasVisualWidth) {
            final float offset = (visualWidth - getMeasuredWidth()) / 2f;
            imageView.setTranslationX(offset);
            textView.setTranslationX(offset);
        }
    }

    private static final RectF tmpRectF = new RectF();

    private boolean hasGestureSelectedOverride;
    private float gestureSelectedOverride;
    private boolean skipDrawSelector;
    private boolean mainTabMaterial3;
    // Skipii NavBar.kt exact motion vocabulary: Motion.Emphasized = CubicBezier(0.2, 0.9, 0.2, 1.0)
    private static final CubicBezierInterpolator SKIPII_EMPHASIZED = new CubicBezierInterpolator(0.2f, 0.9f, 0.2f, 1.0f);

    private boolean mainTabExpressive;
    private float expressiveSlotWidth;
    private float expressiveExpandFactor;     // weight progress (260ms Emphasized)
    private float expressivePillAlpha;        // pill + content color progress (220ms Emphasized)
    private float expressiveLabelExpand;      // label horizontal reveal (200ms in / 160ms out Emphasized)
    private float expressiveLabelAlpha;       // label fade (160ms Emphasized in / 90ms Linear out)
    private float expressiveIconX;
    private int expressiveContainerBg;
    private int expressiveActivePillBg;
    private float expressiveLabelWidth;
    private final Paint expressivePillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path expressiveClipPath = new Path();

    private long expressiveAnimStartMs = -1L;
    private boolean expressiveAnimActive;
    private float expressiveFromWeight, expressiveFromPill, expressiveFromLabelExpand, expressiveFromLabelAlpha;
    private float expressiveTarget;

    private final Runnable expressiveTickRunnable = this::tickExpressiveAnimation;

    private void startExpressiveTransition(boolean selected, boolean animated) {
        final float target = selected ? 1f : 0f;
        removeCallbacks(expressiveTickRunnable);
        if (!animated) {
            expressiveAnimActive = false;
            expressiveTarget = target;
            expressiveExpandFactor = target;
            expressivePillAlpha = target;
            expressiveLabelExpand = target;
            expressiveLabelAlpha = target;
            applyColors();
            if (getParent() instanceof android.view.View) {
                ((android.view.View) getParent()).invalidate();
            }
            invalidate();
            return;
        }
        expressiveFromWeight = expressiveExpandFactor;
        expressiveFromPill = expressivePillAlpha;
        expressiveFromLabelExpand = expressiveLabelExpand;
        expressiveFromLabelAlpha = expressiveLabelAlpha;
        expressiveTarget = target;
        expressiveAnimStartMs = android.os.SystemClock.uptimeMillis();
        expressiveAnimActive = true;
        tickExpressiveAnimation();
    }

    private void tickExpressiveAnimation() {
        if (!expressiveAnimActive) {
            return;
        }
        final long elapsed = Math.max(0L, android.os.SystemClock.uptimeMillis() - expressiveAnimStartMs);
        final boolean entering = expressiveTarget > 0.5f;

        // 1. Tab weight: 260ms Emphasized
        final float wT = SKIPII_EMPHASIZED.getInterpolation(MathUtils.clamp(elapsed / 260f, 0f, 1f));
        expressiveExpandFactor = lerp(expressiveFromWeight, expressiveTarget, wT);

        // 2. Pill & icon/label color: 220ms Emphasized
        final float pT = SKIPII_EMPHASIZED.getInterpolation(MathUtils.clamp(elapsed / 220f, 0f, 1f));
        expressivePillAlpha = lerp(expressiveFromPill, expressiveTarget, pT);

        // 3. Label horizontal expand/shrink: 200ms Emphasized enter / 160ms Emphasized exit
        final float leDur = entering ? 200f : 160f;
        final float leT = SKIPII_EMPHASIZED.getInterpolation(MathUtils.clamp(elapsed / leDur, 0f, 1f));
        expressiveLabelExpand = lerp(expressiveFromLabelExpand, expressiveTarget, leT);

        // 4. Label alpha: 160ms Emphasized enter / 90ms Linear exit
        final float laRaw = MathUtils.clamp(elapsed / (entering ? 160f : 90f), 0f, 1f);
        final float laT = entering ? SKIPII_EMPHASIZED.getInterpolation(laRaw) : laRaw;
        expressiveLabelAlpha = lerp(expressiveFromLabelAlpha, expressiveTarget, laT);

        applyColors();
        if (getParent() instanceof android.view.View) {
            ((android.view.View) getParent()).invalidate();
        }
        invalidate();

        if (elapsed < 260L) {
            postOnAnimation(expressiveTickRunnable);
        } else {
            expressiveAnimActive = false;
            expressiveExpandFactor = expressiveTarget;
            expressivePillAlpha = expressiveTarget;
            expressiveLabelExpand = expressiveTarget;
            expressiveLabelAlpha = expressiveTarget;
            applyColors();
            if (getParent() instanceof android.view.View) {
                ((android.view.View) getParent()).invalidate();
            }
            invalidate();
        }
    }

    private void applyMainTabsExpressiveToolbar() {
        mainTabExpressive = true;
        textView.setVisibility(VISIBLE);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        textView.setTypeface(AndroidUtilities.bold());
        textView.setIncludeFontPadding(false);
        textView.setSingleLine(true);
        textView.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
        textView.setLayoutParams(LayoutHelper.createFrame(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        final float init = isTabSelected() ? 1f : 0f;
        expressiveTarget = init;
        expressiveExpandFactor = init;
        expressivePillAlpha = init;
        expressiveLabelExpand = init;
        expressiveLabelAlpha = init;
        isSelectedAnimator.setDuration(260L);
        isSelectedAnimator.setInterpolator(SKIPII_EMPHASIZED);
        if (backupImageView != null) {
            backupImageView.setLayoutParams(LayoutHelper.createFrame(22, 22, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        } else {
            imageView.setLayoutParams(LayoutHelper.createFrame(22, 22, Gravity.LEFT | Gravity.CENTER_VERTICAL));
        }
        setExpressiveLayoutState(dp(50), init);
    }

    public boolean isMainTabExpressive() {
        return mainTabExpressive;
    }

    public float getExpressiveExpandFactor() {
        return mainTabExpressive ? expressiveExpandFactor : isSelectedAnimator.getFloatValue();
    }

    public float getExpressiveSlotWidth() {
        return expressiveSlotWidth;
    }

    public void setExpressiveLayoutState(float slotWidth, float expandFactor) {
        this.expressiveSlotWidth = slotWidth;
        final float iconSize = dp(22);
        final float iconTextGap = dp(8);
        final float labelW = expressiveLabelWidth > 0f ? expressiveLabelWidth : measureTextWidth(14f);
        final float revealedLabelSlot = labelW > 0f ? (iconTextGap + labelW) * MathUtils.clamp(expressiveLabelExpand, 0f, 1f) : 0f;
        // Skipii Row(horizontalArrangement = Arrangement.Center): icon + revealed label stays dead-center!
        final float groupW = iconSize + revealedLabelSlot;
        final float iconX = Math.max(dp(8), (slotWidth - groupW) / 2f);
        this.expressiveIconX = iconX;
        if (backupImageView != null) {
            backupImageView.setTranslationX(iconX);
        } else {
            imageView.setTranslationX(iconX);
        }
        textView.setTranslationX(iconX + iconSize + iconTextGap);
        textView.setAlpha(MathUtils.clamp(expressiveLabelAlpha, 0f, 1f));
        invalidate();
    }

    public void setExpressiveTextMaxWidth(int maxWidthPx) {
        if (mainTabExpressive) {
            textView.setMaxWidth(maxWidthPx <= 0 ? Integer.MAX_VALUE : maxWidthPx);
            expressiveLabelWidth = measureTextWidth(14f);
            if (maxWidthPx > 0) {
                expressiveLabelWidth = Math.min(expressiveLabelWidth, maxWidthPx);
            }
        }
    }

    private void applyMainTabsMaterial3() {
        mainTabMaterial3 = true;
        MainTabsUiHelper.applyMaterial3MainTabStyle(textView, isSelectedAnimator);
        if (backupImageView != null) {
            backupImageView.setLayoutParams(LayoutHelper.createFrame(22, 22,
                    Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, MainTabsUiHelper.getMaterial3MainTabAvatarTopDp(), 0, 0));
        } else {
            imageView.setLayoutParams(LayoutHelper.createFrame(24, 24,
                    Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, MainTabsUiHelper.getMaterial3MainTabIconTopDp(), 0, 0));
        }
    }

    public void setGestureSelectedOverride(float gestureSelectedOverride, boolean allow) {
        this.gestureSelectedOverride = gestureSelectedOverride;
        this.hasGestureSelectedOverride = allow && !mainTabMaterial3;
        invalidate();
    }

    public void setSkipDrawSelector(boolean skipDrawSelector) {
        if (this.skipDrawSelector != skipDrawSelector) {
            this.skipDrawSelector = skipDrawSelector;
            invalidate();
        }
    }

    @Override
    protected void dispatchDraw(@NonNull Canvas canvas) {
        final float viewWidth = mainTabExpressive && expressiveSlotWidth > 0 ? expressiveSlotWidth : (hasVisualWidth ? visualWidth : getWidth());
        final float selectedFactor = hasGestureSelectedOverride ? gestureSelectedOverride : isSelectedAnimator.getFloatValue();
        if (selectedFactor > 0 && !skipDrawSelector && !mainTabExpressive) {
            final float alpha = mainTabMaterial3
                    ? selectedIndicatorAlphaAnimator.getFloatValue()
                    : AnimatorUtils.DECELERATE_INTERPOLATOR.getInterpolation(selectedFactor);

            final float r;
            if (mainTabMaterial3) {
                MainTabsUiHelper.setMainTabSelectedIndicatorBounds(tmpRectF, viewWidth, getHeight());
                paintCounterBackground.setColor(MainTabsUiHelper.getMainTabSelectedIndicatorColor(colorSelected, alpha));
                r = tmpRectF.height() / 2f;
            } else {
                paintCounterBackground.setColor(Theme.multAlpha(colorSelected, 0.09f * alpha));
                tmpRectF.set(0, 0, viewWidth, getHeight());
                r = Math.min(tmpRectF.width(), tmpRectF.height()) / 2f;
            }
            final float scale = MathUtils.clamp(attachScale, 0, 1);
            canvas.save();
            canvas.scale(
                    MainTabsUiHelper.getSelectedBackgroundScaleX(mainTabMaterial3, selectedFactor) * scale,
                    MainTabsUiHelper.getSelectedBackgroundScaleY(mainTabMaterial3, selectedFactor) * scale,
                    tmpRectF.centerX(), tmpRectF.centerY());
            canvas.drawRoundRect(tmpRectF, r, r, paintCounterBackground);
            canvas.restore();
        }

        final float hasCounter = (usePremiumCounter ? 1f : isHasCounterAnimator.getFloatValue()) * attachScale;
        final boolean saveLayer = hasCounter > 0 && !mainTabExpressive;
        if (saveLayer) {
            canvas.saveLayer(0, 0, viewWidth, getHeight(), null);
        }

        if (mainTabExpressive && expressiveSlotWidth > 0) {
            final float pillAlpha = MathUtils.clamp(expressivePillAlpha, 0f, 1f);
            final float pillH = getHeight();
            final float pillR = pillH / 2f;
            tmpRectF.set(0f, 0f, Math.max(0f, expressiveSlotWidth), pillH);
            if (pillAlpha > 0.004f) {
                expressivePillPaint.setColor(Theme.multAlpha(expressiveActivePillBg, pillAlpha));
                canvas.drawRoundRect(tmpRectF, pillR, pillR, expressivePillPaint);
            }
            canvas.save();
            expressiveClipPath.rewind();
            expressiveClipPath.addRoundRect(tmpRectF, pillR, pillR, Path.Direction.CW);
            canvas.clipPath(expressiveClipPath);
            super.dispatchDraw(canvas);
            canvas.restore();
        } else {
            super.dispatchDraw(canvas);
        }

        if (hasCounter > 0) {
            canvas.save();

            final float gap = dpf2(1.33f);
            final float cx = mainTabExpressive ? (expressiveIconX + dp(17)) : (viewWidth / 2f + dpf2(11));
            final float cy = mainTabExpressive ? (getHeight() / 2f - dpf2(9)) : MainTabsUiHelper.getMainTabCounterCenterY(mainTabMaterial3, getHeight());
            final float height = dpf2(16);
            final float width = Math.max(height, counter.getCurrentWidth() + dp(8));
            final float rOuter = dpf2(9.333f);
            final float rInner = dpf2(8f);
            tmpRectF.set(
                    cx - width / 2f - gap,
                    cy - height / 2f - gap,
                    cx + width / 2f + gap,
                    cy + height / 2f + gap
            );

            canvas.scale(hasCounter, hasCounter, cx, cy);
            if (mainTabExpressive) {
                final float sel = MathUtils.clamp(expressivePillAlpha, 0f, 1f);
                paintCounterBackground.setColor(ColorUtils.blendARGB(expressiveContainerBg, expressiveActivePillBg, sel));
                canvas.drawRoundRect(tmpRectF, rOuter, rOuter, paintCounterBackground);
            } else {
                canvas.drawRoundRect(tmpRectF, rOuter, rOuter, Theme.PAINT_CLEAR);
            }
            tmpRectF.inset(gap, gap);

            if (usePremiumCounter) {
                if (premiumStarDrawable == null) {
                    premiumStarDrawable = getContext().getResources().getDrawable(R.drawable.star).mutate();
                }

                PremiumGradient.getInstance().updateMainGradientMatrix(0, 0, dp(96), dp(16), 0, 0);
                canvas.drawRoundRect(tmpRectF, rInner, rInner, PremiumGradient.getInstance().getMainGradientPaint());
                int x = (int)(cx - dpf2(7f));
                int y = (int)(cy - dpf2(7f));
                premiumStarDrawable.setBounds(x, y, x + dp(14), y + dp(14));
                premiumStarDrawable.draw(canvas);
            } else {
                final int counterBgColor = mainTabExpressive
                        ? Theme.getColor(Theme.key_fill_RedNormal, resourcesProvider)
                        : ColorUtils.blendARGB(Theme.getColor(Theme.key_telegram_color), Theme.getColor(Theme.key_fill_RedNormal), isHasCounterErrorAnimator.getFloatValue());
                paintCounterBackground.setColor(counterBgColor);
                canvas.drawRoundRect(tmpRectF, rInner, rInner, paintCounterBackground);
                counter.setBounds(tmpRectF);
                counter.draw(canvas);
            }
            canvas.restore();
        }

        if (saveLayer) {
            canvas.restore();
        }
    }

    private Drawable premiumStarDrawable;

    public void setCounter(String text, boolean isError, boolean animated) {
        counter.setText(text, animated);
        isHasCounterAnimator.setValue(!TextUtils.isEmpty(text), animated);
        isHasCounterErrorAnimator.setValue(isError, animated);
    }

    public void setPremiumBadge(boolean usePremiumBadge) {
        usePremiumCounter = usePremiumBadge;
    }

    public void setSelected(boolean selected, boolean animated) {
        if (mainTabMaterial3) {
            MainTabsUiHelper.setMaterial3MainTabSelected(isSelectedAnimator, selectedIndicatorAlphaAnimator, selected, animated);
        } else if (mainTabExpressive) {
            isSelectedAnimator.setValue(selected, animated);
            startExpressiveTransition(selected, animated);
        } else {
            isSelectedAnimator.setValue(selected, animated);
        }
        checkPlayAnimation(animated);

        if (!mainTabExpressive) {
            textView.setTypeface(!selected || mainTabMaterial3
                    ? AndroidUtilities.bold()
                    : AndroidUtilities.getTypeface(AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD));
        }
    }

    public boolean isTabSelected() {
        return isSelectedAnimator.getValue();
    }

    @Override
    public void onFactorChanged(int id, float factor, float fraction, FactorAnimator callee) {
        if (id == ANIMATOR_ID_IS_SELECTED) {
            applyColors();
            if (mainTabExpressive && getParent() instanceof android.view.View) {
                ((android.view.View) getParent()).invalidate();
            }
        }
        invalidate();
    }

    private boolean needUpdateBackupViewColor;

    private void applyColors() {
        final float selectionFactor = mainTabExpressive
                ? MathUtils.clamp(expressivePillAlpha, 0f, 1f)
                : isSelectedAnimator.getFloatValue();
        final int color = ColorUtils.blendARGB(colorDefault, colorSelected, selectionFactor);
        final int colorText = ColorUtils.blendARGB(colorDefault, colorSelectedText, selectionFactor);

        final PorterDuffColorFilter filter = new PorterDuffColorFilter(color, PorterDuff.Mode.SRC_IN);
        if (backupImageView != null && needUpdateBackupViewColor) {
            backupImageView.setColorFilter(filter);
            backupImageView.invalidate();
        }
        imageView.setColorFilter(filter);
        textView.setTextColor(colorText);
    }

    private void refreshThemeColors() {
        if (mainTabExpressive) {
            int[] ex = new int[4];
            MainTabsUiHelper.resolveExpressiveColors(resourcesProvider, ex);
            expressiveContainerBg = ex[0];
            expressiveActivePillBg = ex[1];
            colorDefault = ex[3];
            colorSelected = ex[2];
            colorSelectedText = ex[2];
        } else {
            colorDefault = Theme.getColor(Theme.key_glass_tabUnselected, resourcesProvider);
            colorSelected = Theme.getColor(Theme.key_glass_tabSelected, resourcesProvider);
            colorSelectedText = Theme.getColor(Theme.key_glass_tabSelectedText, resourcesProvider);
        }
    }

    @Override
    public void updateColors() {
        if (mainTabExpressive) {
            int[] ex = new int[4];
            MainTabsUiHelper.resolveExpressiveColors(resourcesProvider, ex);
            expressiveContainerBg = ex[0];
            expressiveActivePillBg = ex[1];
            if (colorDefault != ex[3] || colorSelected != ex[2] || colorSelectedText != ex[2]) {
                updateColorsLottie();
            }
            return;
        }
        // every theme frame: applyColors allocates a color filter, so only when a color changed
        if (colorDefault != Theme.getColor(Theme.key_glass_tabUnselected, resourcesProvider) ||
            colorSelected != Theme.getColor(Theme.key_glass_tabSelected, resourcesProvider) ||
            colorSelectedText != Theme.getColor(Theme.key_glass_tabSelectedText, resourcesProvider)) {
            updateColorsLottie();
        }
    }

    @Override
    public void addColorKeys(java.util.HashSet<Integer> colors) {
        colors.add(Theme.key_glass_tabUnselected);
        colors.add(Theme.key_glass_tabSelected);
        colors.add(Theme.key_glass_tabSelectedText);
        colors.add(Theme.key_windowBackgroundWhite);
        colors.add(Theme.key_featuredStickers_addButton);
        colors.add(Theme.key_chats_actionBackground);
        colors.add(Theme.key_windowBackgroundWhiteBlueText4);
        colors.add(Theme.key_actionBarDefault);
    }

    public void updateColorsLottie() {
        refreshThemeColors();
        applyColors();
        invalidate();
    }


    private boolean lastIsSelected;
    private int lastIconAnimationRaw;
    private long lastBotIconId;
    /**
     * The attach strip's tabs (views that are rebound and re-attached): a state set without an animation shows its
     * final frame at once and never plays, also when the view is attached again.
     */
    private boolean iconJumpsWithoutAnimation;
    /** The icon rests at the final frame of the selected state {@code restingSelected} (see showIconStateNow). */
    private boolean iconAtRest;
    private boolean restingSelected;

    private void checkPlayAnimation(boolean animated) {
        final boolean isSelected = isSelectedAnimator.getValue();

        if (tabAnimationBot !=  null) {
            boolean animatedIcon = true;
            TLRPC.TL_attachMenuBotIcon icon = MediaDataController.getAnimatedAttachMenuBotIcon(tabAnimationBot, isSelected);
            if (icon == null) {
                icon = MediaDataController.getStaticAttachMenuBotIcon(tabAnimationBot);
                animatedIcon = false;
            }
            if (icon != null && icon.icon != null) {
                TLRPC.Document iconDoc = icon.icon;
                if (lastBotIconId != icon.icon.id) {
                    String filter = "24_24" + (animatedIcon && !animated || true ? "_lastframe" : "");
                    backupImageView.setImage(
                        ImageLocation.getForDocument(iconDoc), filter,
                        ImageLocation.getForDocument(iconDoc), filter,
                        animatedIcon ? null : DocumentObject.getSvgThumb(iconDoc, Theme.key_windowBackgroundGray, 1f),
                        tabAnimationBot
                    );
                    lastBotIconId = iconDoc.id;
                }
            } else {
                backupImageView.clearImage();
            }
            applyColors();
            return;
        }

        if (tabAnimation == null) {
            return;
        }

        if ((tabAnimation.iconToFilled == 0 || ChatActivityEnterViewStaticIconView.isStaticIconsEnabled())
                && (tabAnimation.iconDrawableOutline != 0 || tabAnimation.iconDrawableFilled != 0)) {
            final int icon = isSelected ? tabAnimation.iconDrawableFilled : tabAnimation.iconDrawableOutline;
            if (lastIconAnimationRaw != icon) {
                lastIconAnimationRaw = icon;
                imageView.clearAnimationDrawable();
                imageView.setImageResource(icon);
            }
            updateColors();
            return;
        }

        if (tabAnimation.iconStatic != -1) {
            imageView.setImageResource(tabAnimation.iconStatic);
            applyColors();
            return;
        }

        if (!animated && iconJumpsWithoutAnimation) {
            showIconStateNow(isSelected);
            return;
        }
        iconAtRest = false;

        final int animationToSet = isSelected ?
            tabAnimation.iconToFilled : tabAnimation.iconToOutline;

        if (tabAnimation.endFrameMid != -1) {
            boolean update = lastIsSelected != isSelected;
            if (lastIconAnimationRaw != animationToSet) {
                lastIconAnimationRaw = animationToSet;
                imageView.setAnimation(animationToSet, 24, 24);
                update = true;
            }

            if (update) {
                final RLottieDrawable drawable = imageView.getAnimatedDrawable();
                if (drawable == null) {
                    return;
                }

                if (isSelected) {
                    drawable.setCustomEndFrame(tabAnimation.endFrameMid);
                    if (drawable.getCurrentFrame() >= tabAnimation.endFrameEnd - 2) {
                        drawable.setCurrentFrame(0, false);
                    }
                    if (drawable.getCurrentFrame() <= tabAnimation.endFrameMid) {
                        drawable.start();
                    } else {
                        drawable.setCurrentFrame(tabAnimation.endFrameMid);
                    }
                } else {
                    if (drawable.getCurrentFrame() >= tabAnimation.endFrameMid - 1) {
                        drawable.setCustomEndFrame(tabAnimation.endFrameEnd - 1);
                        drawable.start();
                    } else {
                        drawable.setCustomEndFrame(0);
                        drawable.setCurrentFrame(0);
                    }
                }
            }
            lastIsSelected = isSelected;
            return;
        }

        if (tabAnimation.iconToFilled != tabAnimation.iconToOutline) {
            if (lastIconAnimationRaw != animationToSet) {
                lastIconAnimationRaw = animationToSet;

                imageView.setAnimation(animationToSet, 24, 24);
                imageView.getAnimatedDrawable().setPlayInDirectionOfCustomEndFrame(false);
                if (animated) {
                    imageView.getAnimatedDrawable().setCurrentFrame(0);
                    imageView.playAnimation();
                } else {
                    imageView.getAnimatedDrawable().setProgress(0.99f);
                }
            }
            return;
        }

        if (imageView.getAnimatedDrawable() == null) {
            imageView.setAnimation(tabAnimation.iconToFilled, 24, 24);
        }

        final RLottieDrawable drawable = imageView.getAnimatedDrawable();
        if (drawable == null) {
            return;
        }

        if (lastIsSelected != isSelected) {
            lastIsSelected = isSelected;
            if (isSelected) {
                drawable.setPlayInDirectionOfCustomEndFrame(false);
                drawable.setCurrentFrame(0);
                drawable.setCustomEndFrame(drawable.getFramesCount());
            } else {
                drawable.setPlayInDirectionOfCustomEndFrame(true);
                drawable.setCurrentFrame(drawable.getFramesCount());
                drawable.setCustomEndFrame(0);
            }
            imageView.playAnimation();
        }
    }

    /**
     * The icon at the final frame of {@code selected}'s state, at once: a running animation stops, nothing plays (also
     * not when the view is attached again). Only the state shown decides the frame, never what the view showed before.
     */
    private void showIconStateNow(boolean selected) {
        final RLottieDrawable shown = imageView.getAnimatedDrawable();
        if (iconAtRest && restingSelected == selected && shown != null && !shown.isRunning()) {
            imageView.stopAnimation();
            return;
        }
        final int res = selected ? tabAnimation.iconToFilled : tabAnimation.iconToOutline;
        // a new drawable: no frame of an animation that ran on the old one can land after this
        imageView.clearAnimationDrawable();
        imageView.setAnimation(res, 24, 24);
        imageView.stopAnimation();
        final RLottieDrawable drawable = imageView.getAnimatedDrawable();
        if (drawable != null) {
            final int end = (int) (drawable.getFramesCount() * 0.99f);
            final int frame;
            if (tabAnimation.endFrameMid != -1) {
                frame = selected ? tabAnimation.endFrameMid : 0;
            } else if (tabAnimation.iconToFilled != tabAnimation.iconToOutline) {
                // each file ends at its state
                frame = end;
            } else {
                frame = selected ? end : 0;
            }
            drawable.setPlayInDirectionOfCustomEndFrame(false);
            drawable.setCustomEndFrame(frame);
            if (frame > 0) {
                drawable.setCurrentFrame(frame, false);
            }
        }
        lastIconAnimationRaw = res;
        lastIsSelected = selected;
        iconAtRest = true;
        restingSelected = selected;
        applyColors();
    }

    public static GlassTabView createMainTab(Context context, Theme.ResourcesProvider resourcesProvider, TabAnimation tabAnimation, @StringRes int stringRes) {
        GlassTabView tab = new GlassTabView(context);
        tab.resourcesProvider = resourcesProvider;
        tab.tabAnimation = tabAnimation;
        tab.textView.setText(LocaleController.getString(stringRes));
        tab.checkPlayAnimation(false);
        tab.imageView.setLayoutParams(LayoutHelper.createFrame(24, 24, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 4, 0, 0));
        if (MainTabsUiHelper.isExpressiveToolbar()) {
            tab.applyMainTabsExpressiveToolbar();
        } else if (MainTabsUiHelper.isMaterial3NavigationBar()) {
            tab.applyMainTabsMaterial3();
        }
        tab.refreshThemeColors();
        tab.applyColors();
        return tab;
    }

    public static GlassTabView createAvatar(Context context, Theme.ResourcesProvider resourcesProvider, int currentAccount, @StringRes int stringRes) {
        GlassTabView tab = new GlassTabView(context);
        tab.resourcesProvider = resourcesProvider;
        tab.textView.setText(LocaleController.getString(stringRes));
        tab.imageView.setVisibility(GONE);

        TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(UserConfig.getInstance(currentAccount).getClientUserId());
        AvatarDrawable avatarDrawable = new AvatarDrawable(user);

        BackupImageView backupImageView = new BackupImageView(context);
        backupImageView.setForUserOrChat(user, avatarDrawable);
        backupImageView.setRoundRadius(dp(11));
        tab.backupImageView = backupImageView;

        tab.addView(backupImageView, LayoutHelper.createFrame(22, 22, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 5, 0, 0));
        if (MainTabsUiHelper.isExpressiveToolbar()) {
            tab.applyMainTabsExpressiveToolbar();
        } else if (MainTabsUiHelper.isMaterial3NavigationBar()) {
            tab.applyMainTabsMaterial3();
        }
        tab.refreshThemeColors();
        tab.applyColors();
        return tab;
    }

    public void updateUserAvatar(int currentAccount) {
        TLRPC.User user = MessagesController.getInstance(currentAccount).getUser(UserConfig.getInstance(currentAccount).getClientUserId());
        AvatarDrawable avatarDrawable = new AvatarDrawable(user);
        backupImageView.setForUserOrChat(user, avatarDrawable);
    }

    public static GlassTabView createAttachTab(Context context, Theme.ResourcesProvider resourcesProvider) {
        GlassTabView tab = new GlassTabView(context);
        tab.resourcesProvider = resourcesProvider;
        tab.iconJumpsWithoutAnimation = true;
        tab.selfMeasure = true;
        tab.textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        tab.textView.setPadding(dp(8), 0, dp(8), 0);
        tab.checkPlayAnimation(false);
        tab.imageView.setLayoutParams(LayoutHelper.createFrame(24, 24, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 4, 0, 0));
        tab.colorDefault = Theme.getColor(Theme.key_glass_tabUnselected, resourcesProvider);
        tab.colorSelected = Theme.getColor(Theme.key_glass_tabSelected, resourcesProvider);
        tab.colorSelectedText = Theme.getColor(Theme.key_glass_tabSelectedText, resourcesProvider);
        tab.applyColors();
        return tab;
    }

    public static GlassTabView createAttachBotTab(Context context, Theme.ResourcesProvider resourcesProvider) {
        GlassTabView tab = new GlassTabView(context);
        tab.resourcesProvider = resourcesProvider;
        tab.selfMeasure = true;
        tab.textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 11);
        tab.textView.setPadding(dp(8), 0, dp(8), 0);
        tab.imageView.setVisibility(GONE);
        tab.checkPlayAnimation(false);
        tab.backupImageView = new BackupImageView(context);
        tab.addView(tab.backupImageView, LayoutHelper.createFrame(24, 24, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 4, 0, 0));
        tab.colorDefault = Theme.getColor(Theme.key_glass_tabUnselected, resourcesProvider);
        tab.colorSelected = Theme.getColor(Theme.key_glass_tabSelected, resourcesProvider);
        tab.colorSelectedText = Theme.getColor(Theme.key_glass_tabSelectedText, resourcesProvider);
        tab.applyColors();
        return tab;
    }

    public BackupImageView getBackupImageView() {
        return backupImageView;
    }

    private boolean selfMeasure;
    private int additionalWidth;

    public void setAdditionalWidth(int additionalWidth) {
        this.additionalWidth = additionalWidth;
        this.selfMeasure = true;
    }

    public float measureAttachTabWidth() {
        final float textWidth = measureTextWidth();
        final float padding = lerp(dpf2(16), dp(8), MathUtils.clamp((textWidth - dp(40)) / dp(16), 0, 1));
        return Math.min(dp(84), (int) (textWidth + padding * 2));
    }

    public float attachScale = 1;
    public void setAttachScale(float scale) {
        textView.setScaleX(scale);
        textView.setScaleY(scale);
        imageView.setScaleX(scale);
        imageView.setScaleY(scale);
        if (backupImageView != null) {
            backupImageView.setScaleX(scale);
            backupImageView.setScaleY(scale);
        }
        attachScale = scale;
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (selfMeasure) {
            final int width = (int) (measureAttachTabWidth()) + additionalWidth;
            super.onMeasure(MeasureSpec.makeMeasureSpec(width, MeasureSpec.EXACTLY), heightMeasureSpec);
        } else {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec);
        }
    }

    @Override
    public float measureTextWidth() {
        if (textView.getVisibility() != VISIBLE) {
            return 0;
        }
        return defaultTextPaint.measureText(textView.getText().toString());
    }

    private TextPaint scaledTextPaint;

    @Override
    public float measureTextWidth(float textSizeDp) {
        if (mainTabExpressive) {
            return textView.getPaint().measureText(textView.getText().toString());
        }
        if (scaledTextPaint == null) {
            scaledTextPaint = new TextPaint(defaultTextPaint);
        }
        scaledTextPaint.setTextSize(dp(textSizeDp));
        return scaledTextPaint.measureText(textView.getText().toString());
    }

    @Override
    public void setTextSizeDp(float textSizeDp) {
        final float px = dp(textSizeDp);
        if (textView.getTextSize() != px) {
            textView.setTextSize(TypedValue.COMPLEX_UNIT_DIP, textSizeDp);
            defaultTextPaint.setTextSize(px);
        }
    }

    private enum TabAnimationType {
        LOTTIE,
        STATIC
    }

    public enum TabAnimation {
        CONTACTS(R.raw.tab_contacts, R.drawable.tabs_contact_active_24, R.drawable.tabs_contacts_24, -1, -1),
        NEWS(R.raw.tab_news),
        CALLS(R.raw.tab_calls, R.drawable.tabs_calls_active_24, R.drawable.tabs_calls_24, -1, -1),
        CHATS(R.raw.tab_chats, R.drawable.tabs_chats_active_24, R.drawable.tabs_chats_24, -1, -1),
        SETTINGS(R.raw.tab_settings, R.drawable.filled_profile_settings, R.drawable.outline_profile_settings, -1, -1),
        FEED(TabAnimationType.STATIC, R.drawable.ic_feed),

        CHECKLIST(R.raw.tab_checklist, R.raw.tab_checklist_reverse),
        COLORS(R.raw.tab_colors, R.raw.tab_colors_reverse),
        FILES(R.raw.tab_files, R.raw.tab_files_reverse),
        GALLERY(R.raw.tab_gallery, R.raw.tab_gallery_reverse),
        GIFT(R.raw.tab_gift, R.raw.tab_gift_reverse),
        LOCATION(R.raw.tab_location, R.raw.tab_location_reverse),
        STICKER(R.raw.tab_sticker, R.raw.tab_sticker_reverse),
        EMOJI(R.raw.tab_emoji, R.raw.tab_emoji_reverse),
        MODELS(R.raw.tab_models, R.raw.tab_models_reverse),
        MUSIC(R.raw.tab_music, R.raw.tab_music_reverse),
        POLL(R.raw.tab_poll, R.raw.tab_poll_reverse),
        SYMBOLS(R.raw.tab_symbols, R.raw.tab_symbols_reverse),
        REPLIES(R.raw.tab_reply, R.raw.tab_reply_reverse),
        WALLET(R.raw.tab_wallet, R.raw.tab_wallet_reverse),
        LINK(TabAnimationType.STATIC, R.drawable.tabs_link_24),
        ARTICLE(R.raw.tab_article, R.raw.tab_article_reverse),
        GRAM(R.raw.gram, R.raw.gram_reverse),

        BOOSTS(R.raw.boosts, 25, 49),
        MONETIZATION(R.raw.monetize, 19, 45),
        STORIES_SAVED(R.raw.msg_stories_saved, 20, 40),
        STORIES_ARCHIVE(R.raw.msg_stories_archive);

        public final @RawRes int iconToFilled;
        public final @RawRes int iconToOutline;
        public final @DrawableRes int iconStatic;
        public final @DrawableRes int iconDrawableFilled;
        public final @DrawableRes int iconDrawableOutline;
        public final int endFrameMid, endFrameEnd;

        TabAnimation(int iconRes, int endFrameMid, int endFrameEnd) {
            this.iconToFilled = iconRes;
            this.iconToOutline = iconRes;
            this.endFrameMid = endFrameMid;
            this.endFrameEnd = endFrameEnd;
            this.iconStatic = -1;
            this.iconDrawableFilled = 0;
            this.iconDrawableOutline = 0;
        }

        TabAnimation(int iconRes, int iconDrawableFilled, int iconDrawableOutline, int endFrameMid, int endFrameEnd) {
            this.iconToFilled = iconRes;
            this.iconToOutline = iconRes;
            this.endFrameMid = endFrameMid;
            this.endFrameEnd = endFrameEnd;
            this.iconStatic = -1;
            this.iconDrawableFilled = iconDrawableFilled;
            this.iconDrawableOutline = iconDrawableOutline;
        }

        TabAnimation(TabAnimationType type, int icon) {
            if (type == TabAnimationType.LOTTIE) {
                this.iconToFilled = icon;
                this.iconToOutline = icon;
                this.iconStatic = -1;
            } else {
                this.iconStatic = icon;
                this.iconToFilled = -1;
                this.iconToOutline = -1;
            }
            this.endFrameMid = -1;
            this.endFrameEnd = -1;
            this.iconDrawableFilled = 0;
            this.iconDrawableOutline = 0;
        }

        TabAnimation(int iconRes) {
            this.iconToFilled = iconRes;
            this.iconToOutline = iconRes;
            this.endFrameMid = -1;
            this.endFrameEnd = -1;
            this.iconStatic = -1;
            this.iconDrawableFilled = 0;
            this.iconDrawableOutline = 0;
        }

        TabAnimation(int iconToFilled, int iconToOutline) {
            this.iconToFilled = iconToFilled;
            this.iconToOutline = iconToOutline;
            this.endFrameMid = -1;
            this.endFrameEnd = -1;
            this.iconStatic = -1;
            this.iconDrawableFilled = 0;
            this.iconDrawableOutline = 0;
        }
    }

    public void setTabAnimation(TabAnimation animation) {
        tabAnimation = animation;
        tabAnimationBot = null;
        lastIconAnimationRaw = 0;
        lastBotIconId = 0;
        iconAtRest = false;
        imageView.clearAnimationDrawable();
        checkPlayAnimation(false);
    }

    public void setText(CharSequence text) {
        textView.setText(text);
    }


    private AvatarDrawable avatarDrawable;

    public void setAttachBot(TLRPC.User user, TLRPC.TL_attachMenuBot bot, int currentAccount) {
        if (user == null || bot == null) {
            return;
        }
        tabAnimation = null;
        tabAnimationBot = bot;
        lastIconAnimationRaw = 0;
        lastBotIconId = 0;
        textView.setText(bot.short_name);

        backupImageView.setRoundRadius(0);
        backupImageView.setSize(dp(24), dp(24));
        backupImageView.setLayoutParams(LayoutHelper.createFrame(24, 24, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 4, 0, 0));
        needUpdateBackupViewColor = true;
        checkPlayAnimation(false);
        applyColors();
        invalidate();
    }

    public void setAttachBotUser(TLRPC.User user, int currentAccount) {
        if (user == null) {
            return;
        }
        tabAnimation = null;
        tabAnimationBot = null;
        lastIconAnimationRaw = 0;
        lastBotIconId = 0;

        textView.setText(ContactsController.formatName(user.first_name, user.last_name));
        if (avatarDrawable == null) {
            avatarDrawable = new AvatarDrawable();
        }
        avatarDrawable.setInfo(currentAccount, user);
        backupImageView.setForUserOrChat(user, avatarDrawable);
        backupImageView.setSize(-1, -1);
        backupImageView.setRoundRadius(dp(11.33f));
        backupImageView.setLayoutParams(LayoutHelper.createFrame(22, 22, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0, 5, 0, 0));
        backupImageView.setColorFilter(null);
        needUpdateBackupViewColor = false;
        invalidate();
    }

    public void onPreBind() {

    }

    public void setMainTabsCompact(boolean compact) {
        if (mainTabExpressive) {
            return;
        }
        if (textView.getVisibility() == (compact ? GONE : VISIBLE)) {
            return;
        }

        textView.setVisibility(compact ? GONE : VISIBLE);

        if (compact) {
            setContentDescription(textView.getText());
        } else {
            setContentDescription(null);
        }

        if (backupImageView != null) {
            backupImageView.setLayoutParams(compact ?
                    LayoutHelper.createFrame(22, 22, Gravity.CENTER) :
                    LayoutHelper.createFrame(22, 22, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0,
                            mainTabMaterial3 ? MainTabsUiHelper.getMaterial3MainTabAvatarTopDp() : 5f, 0, 0));
        } else {
            imageView.setLayoutParams(compact ?
                    LayoutHelper.createFrame(24, 24, Gravity.CENTER) :
                    LayoutHelper.createFrame(24, 24, Gravity.CENTER_HORIZONTAL | Gravity.TOP, 0,
                            mainTabMaterial3 ? MainTabsUiHelper.getMaterial3MainTabIconTopDp() : 4f, 0, 0));
        }

        requestLayout();
        invalidate();
    }
}
