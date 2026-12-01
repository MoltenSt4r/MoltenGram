package app.exteraless.appearance;

import static org.telegram.messenger.AndroidUtilities.dp;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.RippleDrawable;
import android.os.SystemClock;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.core.graphics.ColorUtils;

import org.telegram.ui.ActionBar.Theme;

/**
 * Shared styling, color resolution, corner radius morphing, and rendering helper
 * for Material Design 3 chip tab strips (Profile tabs & Search tabs).
 */
public final class Md3ChipTabHelper {

    private Md3ChipTabHelper() {
    }

    public static boolean isEnabled() {
        return AppearanceConfig.chipFoldersEnabled.Bool();
    }

    public static int getSpacingHalfPx() {
        int spacing = AppearanceConfig.chipFoldersSpacing.Int();
        switch (spacing) {
            case 0:
                return Math.max(1, dp(1.5f));
            case 2:
                return dp(5);
            case 3:
                return Math.max(dp(1), dp(AppearanceConfig.chipFoldersCustomSpacing.Int()) / 2);
            case 1:
            default:
                return dp(3);
        }
    }

    @NonNull
    public static float[] getCornerRadii(boolean active, int index, int count) {
        return getCornerRadii(active, index, count, new float[8]);
    }

    @NonNull
    public static float[] getCornerRadii(boolean active, int index, int count, @NonNull float[] out) {
        if (!isEnabled()) {
            fillUniform(out, dp(10));
            return out;
        }
        int shape = AppearanceConfig.chipFoldersShape.Int();
        switch (shape) {
            case 0:
                fillUniform(out, dp(20));
                break;
            case 1:
                fillUniform(out, dp(12));
                break;
            case 2:
                fillUniform(out, dp(8));
                break;
            case 3:
                fillUniform(out, dp(4));
                break;
            case 4:
                fillUniform(out, dp(active ? 20 : 10));
                break;
            case 5:
                if (active) {
                    fillUniform(out, dp(AppearanceConfig.chipFoldersRadiusActive.Int()));
                } else {
                    fillSegmented(out, index, count,
                            dp(AppearanceConfig.chipFoldersRadiusOuter.Int()),
                            dp(AppearanceConfig.chipFoldersRadiusInner.Int()));
                }
                break;
            case 6:
                if (active) {
                    fillUniform(out, dp(AppearanceConfig.chipFoldersRadiusAltActive.Int()));
                } else {
                    fillSegmented(out, index, count,
                            dp(AppearanceConfig.chipFoldersRadiusAltOuter.Int()),
                            dp(AppearanceConfig.chipFoldersRadiusInner.Int()));
                }
                break;
            case 7:
            default:
                fillUniform(out, dp(active
                        ? AppearanceConfig.chipFoldersRadiusCustomActive.Int()
                        : AppearanceConfig.chipFoldersRadiusInactive.Int()));
                break;
        }
        return out;
    }

    public static void lerpCornerRadii(@NonNull float[] from, @NonNull float[] to, float t, @NonNull float[] out) {
        float clamped = Math.max(0f, Math.min(1f, t));
        for (int i = 0; i < 8; i++) {
            out[i] = from[i] + (to[i] - from[i]) * clamped;
        }
    }

    private static void fillUniform(@NonNull float[] out, float r) {
        for (int i = 0; i < 8; i++) {
            out[i] = r;
        }
    }

    private static void fillSegmented(@NonNull float[] out, int index, int count, float outer, float inner) {
        if (count <= 1) {
            fillUniform(out, outer);
        } else if (index <= 0) {
            out[0] = outer; out[1] = outer;
            out[2] = inner; out[3] = inner;
            out[4] = inner; out[5] = inner;
            out[6] = outer; out[7] = outer;
        } else if (index >= count - 1) {
            out[0] = inner; out[1] = inner;
            out[2] = outer; out[3] = outer;
            out[4] = outer; out[5] = outer;
            out[6] = inner; out[7] = inner;
        } else {
            fillUniform(out, inner);
        }
    }

    public static int getActiveFillColor(int activeThemeColor) {
        boolean md3Colors = AppearanceConfig.chipFoldersMd3Colors.Bool();
        int style = AppearanceConfig.chipFoldersStyle.Int();
        if (!md3Colors && AppearanceConfig.chipFoldersColorActive.Int() != 0) {
            return AppearanceConfig.chipFoldersColorActive.Int();
        }
        if (style == 1) {
            return 0;
        }
        if (md3Colors) {
            // M3 Filter Chip active container uses secondaryContainer in both filled and tonal styles.
            return AppearanceConfig.resolveThemeToken("secondary_container", activeThemeColor);
        }
        if (style == 2) {
            return Theme.multAlpha(activeThemeColor, 0.18f);
        }
        return activeThemeColor;
    }

    public static int getInactiveFillColor(int unactiveThemeColor) {
        boolean md3Colors = AppearanceConfig.chipFoldersMd3Colors.Bool();
        int style = AppearanceConfig.chipFoldersStyle.Int();
        if (!md3Colors && AppearanceConfig.chipFoldersColorInactive.Int() != 0) {
            return AppearanceConfig.chipFoldersColorInactive.Int();
        }
        if (style == 1 || style == 2) {
            return 0;
        }
        return md3Colors
                ? AppearanceConfig.resolveThemeToken("surface_container_high", Theme.multAlpha(unactiveThemeColor, 0.14f))
                : Theme.multAlpha(unactiveThemeColor, 0.14f);
    }

    public static int getTextColor(boolean active, int activeThemeColor, int unactiveThemeColor) {
        boolean md3Colors = AppearanceConfig.chipFoldersMd3Colors.Bool();
        int style = AppearanceConfig.chipFoldersStyle.Int();
        if (active) {
            if (!md3Colors && AppearanceConfig.chipFoldersColorTextActive.Int() != 0) {
                return AppearanceConfig.chipFoldersColorTextActive.Int();
            }
            if (md3Colors) {
                if (style == 1) {
                    return AppearanceConfig.resolveThemeToken("primary", activeThemeColor);
                }
                int fill = getActiveFillColor(activeThemeColor);
                int onSecondary = AppearanceConfig.resolveThemeToken("on_secondary_container", activeThemeColor);
                if (ColorUtils.calculateContrast(onSecondary | 0xFF000000, fill | 0xFF000000) >= 4.5) {
                    return onSecondary;
                }
                return AppearanceConfig.contrastOnAccent(fill);
            }
            if (style == 0) {
                return AppearanceConfig.contrastOnAccent(getActiveFillColor(activeThemeColor));
            }
            return activeThemeColor;
        } else {
            if (!md3Colors && AppearanceConfig.chipFoldersColorTextInactive.Int() != 0) {
                return AppearanceConfig.chipFoldersColorTextInactive.Int();
            }
            if (md3Colors) {
                return AppearanceConfig.resolveThemeToken("on_surface_variant", unactiveThemeColor);
            }
            return unactiveThemeColor;
        }
    }

    public static void configureSelectorDrawable(
            @NonNull GradientDrawable selectorDrawable,
            int activeThemeColor,
            @NonNull float[] cornerRadii
    ) {
        boolean md3Colors = AppearanceConfig.chipFoldersMd3Colors.Bool();
        int style = AppearanceConfig.chipFoldersStyle.Int();
        selectorDrawable.setCornerRadii(cornerRadii);
        selectorDrawable.setColor(getActiveFillColor(activeThemeColor));
        int strokeColor = md3Colors
                ? AppearanceConfig.resolveThemeToken("primary", activeThemeColor)
                : activeThemeColor;
        selectorDrawable.setStroke(style == 1 ? dp(1.5f) : 0, style == 1 ? strokeColor : 0);
    }

    @NonNull
    public static InsetDrawable createTransparentChipRipple(
            int activeThemeColor,
            @NonNull float[] radii,
            int gapH,
            int vInset
    ) {
        GradientDrawable mask = new GradientDrawable();
        mask.setCornerRadii(radii);
        mask.setColor(Color.WHITE);
        RippleDrawable ripple = new RippleDrawable(
                ColorStateList.valueOf(Theme.multAlpha(activeThemeColor, 0.16f)),
                null,
                mask
        );
        return new InsetDrawable(ripple, gapH, vInset, gapH, vInset);
    }

    public static float computeOverlapAlpha(float chipLeft, float chipRight, float pillLeft, float pillRight) {
        if (pillRight <= pillLeft || chipRight <= chipLeft) {
            return 1f;
        }
        float overlap = Math.max(0f, Math.min(chipRight, pillRight) - Math.max(chipLeft, pillLeft));
        float width = chipRight - chipLeft;
        float coverage = Math.min(1f, overlap / width);
        return Math.max(0f, Math.min(1f, 1f - coverage));
    }

    public static void drawInactiveChip(
            @NonNull Canvas canvas,
            @NonNull GradientDrawable drawable,
            float left,
            float top,
            float right,
            float bottom,
            int index,
            int count,
            int unactiveThemeColor,
            float alpha,
            @NonNull float[] radiiScratch
    ) {
        if (alpha <= 0.01f || right <= left || bottom <= top) {
            return;
        }
        int style = AppearanceConfig.chipFoldersStyle.Int();
        int fill = getInactiveFillColor(unactiveThemeColor);
        boolean hasFill = Color.alpha(fill) > 0;
        boolean hasStroke = style == 1;
        if (!hasFill && !hasStroke) {
            return;
        }
        getCornerRadii(false, index, count, radiiScratch);
        drawable.setCornerRadii(radiiScratch);
        drawable.setColor(hasFill ? ColorUtils.setAlphaComponent(fill, Math.round(Color.alpha(fill) * alpha)) : 0);
        if (hasStroke) {
            int stroke = Theme.multAlpha(unactiveThemeColor, 0.35f * alpha);
            drawable.setStroke(dp(1.2f), stroke);
        } else {
            drawable.setStroke(0, 0);
        }
        drawable.setBounds(Math.round(left), Math.round(top), Math.round(right), Math.round(bottom));
        drawable.draw(canvas);
    }

    public static final int ANIM_NONE = 0;
    public static final int ANIM_JELLY = 1;
    public static final int ANIM_SQUEEZE = 2;
    public static final int ANIM_PRESS = 3;
    public static final int ANIM_SPRING = 4;

    public interface ChipPressHost {
        float getMd3PressProgress();
    }

    public static final class PressState {
        private float progress;
        private long lastTimeMs;

        public void onPressedChanged(@NonNull View view, View... parentViews) {
            if (!isEnabled() || getAnimMode() == ANIM_NONE) {
                if (progress != 0f) {
                    progress = 0f;
                    lastTimeMs = 0L;
                    view.invalidate();
                    invalidateParents(parentViews);
                }
                return;
            }
            view.invalidate();
            invalidateParents(parentViews);
        }

        public float step(@NonNull View view, View... parentViews) {
            if (!isEnabled() || getAnimMode() == ANIM_NONE) {
                progress = 0f;
                lastTimeMs = 0L;
                return 0f;
            }
            float target = view.isPressed() ? 1f : 0f;
            if (progress == target) {
                lastTimeMs = 0L;
                return progress;
            }
            long now = SystemClock.elapsedRealtime();
            long dt = lastTimeMs == 0L ? 16L : Math.min(32L, Math.max(1L, now - lastTimeMs));
            lastTimeMs = now;
            float dur = getScaledDurationMs(target > progress ? 75L : 140L);
            float delta = dt / dur;
            progress = target > progress ? Math.min(target, progress + delta) : Math.max(target, progress - delta);
            view.invalidate();
            invalidateParents(parentViews);
            return progress;
        }

        public float getProgress() {
            return isEnabled() && getAnimMode() != ANIM_NONE ? progress : 0f;
        }

        private static void invalidateParents(View... parentViews) {
            if (parentViews == null) {
                return;
            }
            for (View parent : parentViews) {
                if (parent != null) {
                    parent.invalidate();
                }
            }
        }
    }

    public static int getAnimMode() {
        return AppearanceConfig.chipFoldersAnim.Int();
    }

    public static long getIndicatorDurationMs(long baseDurationMs) {
        if (!isEnabled()) {
            return Math.max(1L, baseDurationMs);
        }
        final int mode = getAnimMode();
        if (mode == ANIM_NONE) {
            return 0L;
        }
        float modeMul = 1f;
        switch (mode) {
            case ANIM_JELLY:
                modeMul = 1.35f;
                break;
            case ANIM_SQUEEZE:
                modeMul = 1.15f;
                break;
            case ANIM_PRESS:
                modeMul = 1.10f;
                break;
            case ANIM_SPRING:
                modeMul = 1.45f;
                break;
            default:
                break;
        }
        return Math.max(40L, Math.round(getScaledDurationMs(Math.round(baseDurationMs * modeMul))));
    }

    public static float getScaledDurationMs(long baseDurationMs) {
        int speed = Math.max(25, AppearanceConfig.chipFoldersAnimSpeed.Int());
        return Math.max(35f, baseDurationMs * 100f / speed);
    }

    public static float getStandardProgress(float rawT) {
        return getStandardProgress(rawT, false);
    }

    public static float getStandardProgress(float rawT, boolean manualDrag) {
        float t = Math.max(0f, Math.min(1f, rawT));
        if (!isEnabled()) {
            return t;
        }
        if (getAnimMode() == ANIM_NONE) {
            return manualDrag ? (t >= 0.5f ? 1f : 0f) : 1f;
        }
        if (manualDrag) {
            return t;
        }
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    public static float getPillTravelProgress(float rawT) {
        return getPillTravelProgress(rawT, false);
    }

    public static float getPillTravelProgress(float rawT, boolean manualDrag) {
        float t = Math.max(0f, Math.min(1f, rawT));
        if (!isEnabled()) {
            return t;
        }
        switch (getAnimMode()) {
            case ANIM_NONE:
                return manualDrag ? (t >= 0.5f ? 1f : 0f) : 1f;
            case ANIM_PRESS: {
                // Non-gliding tactile cross-press: depresses outgoing pill first, then snaps to target and rebounds
                float threshold = manualDrag ? 0.5f : 0.28f;
                return t >= threshold ? 1f : 0f;
            }
            case ANIM_JELLY: {
                if (manualDrag) {
                    float smooth = t * t * (3f - 2f * t);
                    float elastic = (float) Math.sin(t * Math.PI * 2.0) * 0.08f * (1f - t);
                    return smooth + elastic;
                }
                float p = t - 1f;
                float s = 2.05f;
                float back = 1f + p * p * ((s + 1f) * p + s);
                float wobble = (float) (Math.sin(t * Math.PI * 3.5) * p * p * 0.075);
                return back + wobble;
            }
            case ANIM_SPRING: {
                if (manualDrag) {
                    float smooth = (float) (1.0 - Math.cos(t * Math.PI)) * 0.5f;
                    return smooth + (float) (Math.sin(t * Math.PI) * 0.09);
                }
                double decay = Math.exp(-4.3 * t);
                double osc = Math.cos(11.5 * t) + (4.3 / 11.5) * Math.sin(11.5 * t);
                float spring = (float) (1.0 - decay * osc);
                float endBlend = t > 0.85f ? (t - 0.85f) / 0.15f : 0f;
                return spring * (1f - endBlend) + endBlend;
            }
            case ANIM_SQUEEZE: {
                return t < 0.5f
                        ? 4f * t * t * t
                        : 1f - (float) Math.pow(-2f * t + 2f, 3) * 0.5f;
            }
            default: {
                float inv = 1f - t;
                return 1f - inv * inv * inv;
            }
        }
    }

    public static float getPillWidthProgress(float rawT, boolean manualDrag) {
        float t = Math.max(0f, Math.min(1f, rawT));
        if (!isEnabled()) {
            return t;
        }
        int mode = getAnimMode();
        if (mode == ANIM_NONE) {
            return manualDrag ? (t >= 0.5f ? 1f : 0f) : 1f;
        }
        if (mode == ANIM_PRESS) {
            float threshold = manualDrag ? 0.5f : 0.28f;
            return t >= threshold ? 1f : 0f;
        }
        return getStandardProgress(t, manualDrag);
    }

    public static float getPillTransitionAlpha(float rawT, boolean manualDrag) {
        if (!isEnabled() || rawT <= 0f || rawT >= 1f) {
            return 1f;
        }
        if (getAnimMode() != ANIM_PRESS) {
            return 1f;
        }
        float t = Math.max(0f, Math.min(1f, rawT));
        float threshold = manualDrag ? 0.5f : 0.28f;
        if (t < threshold) {
            float k = t / threshold;
            return 1f - 0.72f * k * k;
        }
        float k = (t - threshold) / (1f - threshold);
        return Math.min(1f, 0.32f + 0.68f * (float) Math.pow(k, 0.45));
    }

    public static float getTextTransitionProgress(float rawT, boolean manualDrag) {
        float t = Math.max(0f, Math.min(1f, rawT));
        if (!isEnabled()) {
            return t;
        }
        int mode = getAnimMode();
        if (mode == ANIM_NONE) {
            return manualDrag ? (t >= 0.5f ? 1f : 0f) : 1f;
        }
        if (mode == ANIM_PRESS) {
            float threshold = manualDrag ? 0.5f : 0.28f;
            return t >= threshold ? 1f : 0f;
        }
        return t;
    }

    public static float getPillTransitionScaleX(float rawT) {
        return getPillTransitionScaleX(rawT, false);
    }

    public static float getPillTransitionScaleX(float rawT, boolean manualDrag) {
        if (!isEnabled() || rawT <= 0f || rawT >= 1f) {
            return 1f;
        }
        float t = Math.max(0f, Math.min(1f, rawT));
        switch (getAnimMode()) {
            case ANIM_JELLY: {
                float stretch = (float) (Math.sin(t * Math.PI) * (1f - t) * (manualDrag ? 0.26 : 0.36));
                float wobble = (float) (Math.cos(t * Math.PI * 3.5) * Math.pow(1f - t, 1.4) * (manualDrag ? 0.08 : 0.16));
                return Math.max(0.68f, 1f + stretch + wobble);
            }
            case ANIM_SQUEEZE:
                return 1f - (float) Math.sin(t * Math.PI) * (manualDrag ? 0.30f : 0.40f);
            case ANIM_PRESS: {
                float threshold = manualDrag ? 0.5f : 0.28f;
                if (t < threshold) {
                    float k = t / threshold;
                    return 1f - 0.24f * (k * k);
                }
                float k = (t - threshold) / (1f - threshold);
                float settle = 0.76f + 0.24f * (1f - (float) Math.pow(1f - k, 2.5));
                float rebound = (float) Math.sin(k * Math.PI) * 0.07f * (1f - k * 0.4f);
                return settle + rebound;
            }
            case ANIM_SPRING:
                return 1f - (float) (Math.sin(t * Math.PI * 2.5) * Math.exp(-3.4 * t) * (manualDrag ? 0.08 : 0.14));
            case ANIM_NONE:
            default:
                return 1f;
        }
    }

    public static float getPillTransitionScaleY(float rawT) {
        return getPillTransitionScaleY(rawT, false);
    }

    public static float getPillTransitionScaleY(float rawT, boolean manualDrag) {
        if (!isEnabled() || rawT <= 0f || rawT >= 1f) {
            return 1f;
        }
        float t = Math.max(0f, Math.min(1f, rawT));
        switch (getAnimMode()) {
            case ANIM_JELLY: {
                float stretch = (float) (Math.sin(t * Math.PI) * (1f - t) * (manualDrag ? 0.20 : 0.28));
                float wobble = (float) (Math.cos(t * Math.PI * 3.5) * Math.pow(1f - t, 1.4) * (manualDrag ? 0.07 : 0.14));
                return Math.max(0.66f, 1f - stretch * 0.80f - wobble * 0.90f);
            }
            case ANIM_SQUEEZE:
                return 1f - (float) Math.sin(t * Math.PI) * (manualDrag ? 0.22f : 0.28f);
            case ANIM_PRESS: {
                float threshold = manualDrag ? 0.5f : 0.28f;
                if (t < threshold) {
                    float k = t / threshold;
                    return 1f - 0.24f * (k * k);
                }
                float k = (t - threshold) / (1f - threshold);
                float settle = 0.76f + 0.24f * (1f - (float) Math.pow(1f - k, 2.5));
                float rebound = (float) Math.sin(k * Math.PI) * 0.07f * (1f - k * 0.4f);
                return settle + rebound;
            }
            case ANIM_SPRING:
                return 1f + (float) (Math.sin(t * Math.PI * 2.5) * Math.exp(-3.4 * t) * (manualDrag ? 0.06 : 0.11));
            case ANIM_NONE:
            default:
                return 1f;
        }
    }

    public static float getPressScaleX(float pressProgress) {
        if (!isEnabled() || pressProgress <= 0f) {
            return 1f;
        }
        float p = Math.max(0f, Math.min(1f, pressProgress));
        switch (getAnimMode()) {
            case ANIM_JELLY:
                return 1f + 0.065f * p;
            case ANIM_SQUEEZE:
                return 1f - 0.135f * p;
            case ANIM_PRESS:
                return 1f - 0.135f * p;
            case ANIM_SPRING:
                return 1f - 0.09f * p;
            case ANIM_NONE:
            default:
                return 1f;
        }
    }

    public static float getPressScaleY(float pressProgress) {
        if (!isEnabled() || pressProgress <= 0f) {
            return 1f;
        }
        float p = Math.max(0f, Math.min(1f, pressProgress));
        switch (getAnimMode()) {
            case ANIM_JELLY:
                return 1f - 0.105f * p;
            case ANIM_SQUEEZE:
                return 1f - 0.105f * p;
            case ANIM_PRESS:
                return 1f - 0.135f * p;
            case ANIM_SPRING:
                return 1f - 0.09f * p;
            case ANIM_NONE:
            default:
                return 1f;
        }
    }

    public static float getViewPressScaleX(View child) {
        return child instanceof ChipPressHost ? getPressScaleX(((ChipPressHost) child).getMd3PressProgress()) : 1f;
    }

    public static float getViewPressScaleY(View child) {
        return child instanceof ChipPressHost ? getPressScaleY(((ChipPressHost) child).getMd3PressProgress()) : 1f;
    }

    public static float lerpUnclamped(float from, float to, float t) {
        return from + (to - from) * t;
    }

    public static void drawActivePill(
            @NonNull Canvas canvas,
            @NonNull GradientDrawable selectorDrawable,
            float left, float top, float right, float bottom,
            float scaleX, float scaleY,
            float pivotX, float pivotY,
            int activeThemeColor,
            float alpha,
            int fromPos, int toPos, int count, float cornerT,
            @NonNull float[] radiiFrom, @NonNull float[] radiiTo, @NonNull float[] radiiOut
    ) {
        if (right <= left || bottom <= top || alpha <= 0.01f) {
            return;
        }
        getCornerRadii(true, fromPos, count, radiiFrom);
        getCornerRadii(true, toPos, count, radiiTo);
        lerpCornerRadii(radiiFrom, radiiTo, cornerT, radiiOut);
        configureSelectorDrawable(selectorDrawable, activeThemeColor, radiiOut);
        selectorDrawable.setAlpha(Math.max(0, Math.min(255, Math.round(255f * alpha))));
        boolean scaled = Math.abs(scaleX - 1f) > 0.001f || Math.abs(scaleY - 1f) > 0.001f;
        if (scaled) {
            canvas.save();
            canvas.scale(scaleX, scaleY, pivotX, pivotY);
        }
        selectorDrawable.setBounds(Math.round(left), Math.round(top), Math.round(right), Math.round(bottom));
        selectorDrawable.draw(canvas);
        if (scaled) {
            canvas.restore();
        }
    }
}
