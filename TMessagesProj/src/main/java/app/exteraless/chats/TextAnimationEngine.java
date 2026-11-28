package app.exteraless.chats;

import android.graphics.BlurMaskFilter;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.MaskFilter;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Build;
import android.os.SystemClock;
import android.text.Editable;
import android.text.InputType;
import android.text.Layout;
import android.text.Spannable;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.style.CharacterStyle;
import android.text.style.ReplacementSpan;
import android.text.style.UpdateAppearance;
import android.util.SparseArray;
import android.view.MotionEvent;
import android.view.View;

import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.TextStyleSpan;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

/**
 * Pure-Java 1-to-1 restoration of the original text typing, 5-style deletion particle,
 * and fluid/liquid cursor animation engine attached directly to {@link EditTextBoldCursor}.
 * Runs completely in-process without Xposed/LSPlant/DEX loading so it works cleanly across
 * Android 8-17, Safe Mode, and Release R8 builds.
 */
public final class TextAnimationEngine {

    private static final int MAX_TRACKED_CHARS = 2500;
    private static final int MAX_PARTICLES = 120;

    private static final WeakHashMap<EditTextBoldCursor, ViewState> VIEW_STATES = new WeakHashMap<>();
    private static final Random RANDOM = new Random();

    private static volatile boolean suppressAll;
    private static volatile long suppressUntilMs;
    private static volatile boolean globalSelectionActive;
    private static volatile long configVersion = 1L;

    private static volatile Config cachedConfig = Config.load();

    /**
     * Non-parcelable transparent span applied solely while a newly typed glyph is animating.
     * Preserves native layout shaping, kerning, BiDi/RTL, and composing underlines without
     * clipping adjacent glyphs or leaking transparent spans into clipboard copy/paste.
     */
    private static final class HiddenCharSpan extends CharacterStyle implements UpdateAppearance {
        @Override
        public void updateDrawState(TextPaint tp) {
            tp.setColor(Color.TRANSPARENT);
            tp.bgColor = Color.TRANSPARENT;
        }
    }

    private static final class Config {
        boolean enabled;
        int duration;
        boolean blurEnabled;
        int blurDuration;
        int blurRadius;
        int blurTextDelay;
        boolean slideEnabled;
        int slideDist;
        boolean scaleEnabled;
        float scaleStart;
        boolean rotateEnabled;
        int rotateAngle;
        boolean deleteEnabled;
        int particleStyle;
        int particleCount;
        float particleSpeed;
        float particleSpread;
        float particleSize;
        boolean cursorEnabled;
        int cursorSpeed;
        int cursorWidth;
        boolean liquidCursorEnabled;
        int liquidScaleFactor;
        boolean ignoreSpaces;
        boolean animateAllLines;

        static Config load() {
            Config c = new Config();
            c.enabled = ChatsConfig.textAnimationEnabled.Bool();
            c.duration = Math.max(1, ChatsConfig.textAnimationDuration.Int());
            c.blurEnabled = ChatsConfig.textAnimationBlurEnabled.Bool();
            c.blurDuration = Math.max(1, ChatsConfig.textAnimationBlurDuration.Int());
            c.blurRadius = Math.max(0, ChatsConfig.textAnimationBlurRadius.Int());
            c.blurTextDelay = Math.max(0, Math.min(99, ChatsConfig.textAnimationBlurTextDelay.Int()));
            c.slideEnabled = ChatsConfig.textAnimationSlideEnabled.Bool();
            c.slideDist = ChatsConfig.textAnimationSlideDist.Int();
            c.scaleEnabled = ChatsConfig.textAnimationScaleEnabled.Bool();
            c.scaleStart = Math.max(0f, Math.min(2f, ChatsConfig.textAnimationScaleStart.Int() / 100f));
            c.rotateEnabled = ChatsConfig.textAnimationRotateEnabled.Bool();
            c.rotateAngle = ChatsConfig.textAnimationRotateAngle.Int();
            c.deleteEnabled = ChatsConfig.textAnimationDeleteEnabled.Bool();
            c.particleStyle = Math.max(0, Math.min(4, ChatsConfig.textAnimationParticleStyle.Int()));
            c.particleCount = Math.max(0, Math.min(80, ChatsConfig.textAnimationParticleCount.Int()));
            c.particleSpeed = Math.max(0.1f, ChatsConfig.textAnimationParticleSpeed.Int() / 50f);
            c.particleSpread = Math.max(0f, Math.min(2f, ChatsConfig.textAnimationParticleSpread.Int() / 50f));
            c.particleSize = Math.max(0.1f, ChatsConfig.textAnimationParticleSize.Int() / 50f);
            c.cursorEnabled = ChatsConfig.textAnimationCursorEnabled.Bool();
            c.cursorSpeed = Math.max(1, Math.min(100, ChatsConfig.textAnimationCursorSpeed.Int()));
            c.cursorWidth = Math.max(1, Math.min(12, ChatsConfig.textAnimationCursorWidth.Int()));
            c.liquidCursorEnabled = ChatsConfig.textAnimationLiquidCursorEnabled.Bool();
            c.liquidScaleFactor = Math.max(4, Math.round(Math.max(0, ChatsConfig.textAnimationLiquidStretch.Int()) * 0.25f));
            c.ignoreSpaces = ChatsConfig.textAnimationIgnoreSpaces.Bool();
            c.animateAllLines = ChatsConfig.textAnimationAnimateAllLines.Bool();
            return c;
        }
    }

    private static final class CharAnimData {
        final long startTime;
        final String text;
        final int length;

        CharAnimData(long startTime, String text, int length) {
            this.startTime = startTime;
            this.text = text;
            this.length = length;
        }
    }

    private static final class Particle {
        float x;
        float y;
        float vx;
        float vy;
        float size;
        float life = 1f;
        float decay;
        float gravity;
        float drag;
        float wind;
        float wobble;
        float wobblePhase;
        float rotation;
        float angularVelocity;
        float stretch;
        final int color;
        final int style;
        final String text;

        Particle(float x, float y, int color, float textSize, float speed, float sizeScale, int style, String text, float spread) {
            this.x = x;
            this.y = y;
            this.color = color;
            this.style = style;
            this.text = text;
            this.rotation = RANDOM.nextFloat() * 360f;
            this.wobblePhase = RANDOM.nextFloat() * 6.2831855f;
            configure(textSize, speed, sizeScale, spread);
        }

        private void configure(float textSize, float speed, float sizeScale, float spread) {
            float ts = Math.max(1f, textSize);
            float spreadX = 0.95f * spread + 0.35f;
            float spreadY = 0.7f * spread + 0.55f;

            if (style == 1) { // Sparks
                float angle = RANDOM.nextFloat() * 6.28319f;
                float spd = (RANDOM.nextFloat() * 3.7f + 2.2f) * speed;
                vx = (float) Math.cos(angle) * spd * spreadX;
                vy = (float) Math.sin(angle) * spd * spreadY - speed * 1.4f;
                size = Math.max(1f, (ts / 10f + RANDOM.nextFloat() * ts / 9f) * sizeScale);
                decay = RANDOM.nextFloat() * 0.032f + 0.024f;
                gravity = 0.045f;
                drag = 0.018f;
                wind = (RANDOM.nextFloat() - 0.5f) * 0.018f * speed;
                angularVelocity = (RANDOM.nextFloat() - 0.5f) * 24f;
                stretch = RANDOM.nextFloat() * 1.6f + 1.8f;
            } else if (style == 2) { // Snow
                vx = (RANDOM.nextFloat() - 0.5f) * 1.2f * speed * spreadX;
                vy = (RANDOM.nextFloat() * 1.4f - 0.7f) * speed * spreadY;
                size = Math.max(2f, (ts / 9f + RANDOM.nextFloat() * ts / 8f) * sizeScale);
                decay = RANDOM.nextFloat() * 0.016f + 0.01f;
                gravity = 0.018f;
                drag = 0.01f;
                wind = (RANDOM.nextFloat() * 0.018f + 0.008f) * speed;
                wobble = RANDOM.nextFloat() * 0.9f + 0.35f;
                angularVelocity = (RANDOM.nextFloat() - 0.5f) * 7f;
                stretch = 1f;
            } else if (style == 3) { // Sakura petals
                float angle = (RANDOM.nextFloat() - 0.38f) * 1.85f * spread - 1.5708f;
                float spd = (RANDOM.nextFloat() * 2.6f + 1.4f) * speed;
                vx = (float) Math.cos(angle) * spd * spreadX + speed * 0.45f;
                vy = (float) Math.sin(angle) * spd * spreadY + 0.25f * speed;
                size = Math.max(2.4f, (ts / 6.8f + RANDOM.nextFloat() * ts / 6.5f) * sizeScale);
                decay = RANDOM.nextFloat() * 0.012f + 0.007f;
                gravity = 0.025f;
                drag = 0.01f;
                wind = (RANDOM.nextFloat() * 0.03f + 0.018f) * speed * (spread * 0.45f + 0.55f);
                wobble = (RANDOM.nextFloat() * 1.35f + 0.75f) * (0.35f * spread + 0.65f);
                angularVelocity = (RANDOM.nextFloat() - 0.5f) * 18f;
                stretch = RANDOM.nextFloat() * 0.62f + 1.6f;
            } else if (style == 4) { // Text letters
                float angle = (RANDOM.nextFloat() - 0.5f) * 2.2f - 1.5708f;
                float spd = (RANDOM.nextFloat() * 2.4f + 1.7f) * speed;
                vx = (float) Math.cos(angle) * spd * spreadX;
                vy = (float) Math.sin(angle) * spd * spreadY;
                size = Math.max(4f, ts * (RANDOM.nextFloat() * 0.2f + 0.45f) * sizeScale);
                decay = RANDOM.nextFloat() * 0.02f + 0.018f;
                gravity = 0.055f;
                drag = 0.016f;
                wind = (RANDOM.nextFloat() - 0.5f) * 0.014f * speed;
                angularVelocity = (RANDOM.nextFloat() - 0.5f) * 16f;
                stretch = 1f;
            } else { // Dust (style 0)
                vx = (RANDOM.nextFloat() - 0.5f) * 5f * speed * spreadX;
                vy = (-RANDOM.nextFloat() * 3.4f - 0.8f) * speed * spreadY;
                size = Math.max(1f, (RANDOM.nextFloat() * ts / 6f + ts / 12f) * sizeScale);
                decay = RANDOM.nextFloat() * 0.035f + 0.018f;
                gravity = 0.08f;
                drag = 0.008f;
                wind = 0f;
                angularVelocity = (RANDOM.nextFloat() - 0.5f) * 10f;
                stretch = 1f;
            }
        }

        boolean update(long dtMs) {
            float dt = Math.max(0.25f, Math.min(3f, dtMs / 16f));
            wobblePhase += 0.08f * dt;
            vx += wind * dt;
            float wobbleOffset = wobble == 0f ? 0f : (float) Math.sin(wobblePhase) * wobble;
            x += (vx + wobbleOffset) * dt;
            y += vy * dt;
            vy += gravity * dt;
            vx *= Math.max(0f, 1f - drag * dt);
            vy *= Math.max(0f, 1f - drag * 0.45f * dt);
            rotation += angularVelocity * dt;
            life -= decay * dt;
            return life > 0f;
        }
    }

    private static final class ViewState {
        WeakReference<EditTextBoldCursor> viewRef;
        boolean initialized;
        String prevText = "";
        int prevLen;
        int prevLastLineStart;

        final Map<Integer, CharAnimData> charStartTimes = new HashMap<>();
        final Map<Integer, HiddenCharSpan> hiddenSpans = new HashMap<>();
        final List<Particle> particles = new ArrayList<>();
        long lastParticleUpdateTime;

        boolean cursorInitialized;
        float cursorX = -1f;
        float cursorY = -1f;
        float cursorMotion;
        long lastCursorDrawTime;

        int lastSelectionOffset = -1;
        long spaceJumpStartTime;
        float spaceJumpX = -1f;
        float spaceJumpY = -1f;
        long enterDiveStartTime;
        long backspacePulseStartTime;
        long selectionStretchStartTime;
        float selectionStretchBoost;

        final Paint sharedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint cursorPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final RectF cursorRect = new RectF();
        final Paint particlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint particleGlowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint particleStrokePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Paint particleTextPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        final Path sakuraPath = new Path();

        final SparseArray<MaskFilter> blurFilterCache = new SparseArray<>();

        ViewState() {
            particleStrokePaint.setStyle(Paint.Style.STROKE);
            particleStrokePaint.setStrokeCap(Paint.Cap.ROUND);
            particleTextPaint.setTextAlign(Paint.Align.CENTER);
        }
    }

    private TextAnimationEngine() {
    }

    public static void refreshConfig() {
        cachedConfig = Config.load();
        configVersion++;
    }

    public static void clearAll() {
        ArrayList<EditTextBoldCursor> views = new ArrayList<>();
        ArrayList<ViewState> states = new ArrayList<>();
        synchronized (VIEW_STATES) {
            for (ViewState st : VIEW_STATES.values()) {
                EditTextBoldCursor v = st != null && st.viewRef != null ? st.viewRef.get() : null;
                if (v != null) {
                    views.add(v);
                    states.add(st);
                }
            }
            VIEW_STATES.clear();
        }
        for (int i = 0; i < views.size(); i++) {
            clearHiddenSpans(views.get(i), states.get(i));
        }
    }

    public static void setSuppressed(boolean suppressed) {
        suppressAll = suppressed;
    }

    public static void suppressBriefly(long durationMs) {
        suppressUntilMs = SystemClock.uptimeMillis() + durationMs;
    }

    public static void setGlobalSelectionActive(boolean active) {
        globalSelectionActive = active;
    }

    private static float dp(View view, float value) {
        if (view == null || view.getResources() == null || view.getResources().getDisplayMetrics() == null) {
            return value;
        }
        return value * view.getResources().getDisplayMetrics().density;
    }

    private static float easeOutQuint(float t) {
        float c = Math.max(0f, Math.min(1f, t));
        float inv = 1f - c;
        return 1f - inv * inv * inv * inv * inv;
    }

    private static MaskFilter getCachedBlurFilter(ViewState state, float radius) {
        float clamped = Math.max(0.1f, radius);
        int bucket = Math.max(1, Math.round(clamped * 4f));
        MaskFilter cached = state.blurFilterCache.get(bucket);
        if (cached == null) {
            if (state.blurFilterCache.size() > 64) {
                state.blurFilterCache.clear();
            }
            float q = Math.max(0.1f, bucket / 4f);
            cached = new BlurMaskFilter(q, BlurMaskFilter.Blur.NORMAL);
            state.blurFilterCache.put(bucket, cached);
        }
        return cached;
    }

    private static boolean isEligible(EditTextBoldCursor view) {
        if (view == null || view.isInEditMode() || view.getVisibility() != View.VISIBLE) {
            return false;
        }
        Config cfg = cachedConfig;
        if (!cfg.enabled || suppressAll || SystemClock.uptimeMillis() < suppressUntilMs) {
            return false;
        }
        int inputType = view.getInputType();
        int cls = inputType & InputType.TYPE_MASK_CLASS;
        int var = inputType & InputType.TYPE_MASK_VARIATION;
        if (cls == InputType.TYPE_CLASS_TEXT && (
                var == InputType.TYPE_TEXT_VARIATION_PASSWORD
                        || var == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD
                        || var == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD)) {
            return false;
        }
        return !(cls == InputType.TYPE_CLASS_NUMBER && var == InputType.TYPE_NUMBER_VARIATION_PASSWORD);
    }

    private static ViewState getState(EditTextBoldCursor view) {
        synchronized (VIEW_STATES) {
            ViewState state = VIEW_STATES.get(view);
            if (state == null) {
                state = new ViewState();
                state.viewRef = new WeakReference<>(view);
                VIEW_STATES.put(view, state);
            }
            return state;
        }
    }

    public static void onFocusChanged(EditTextBoldCursor view, boolean focused) {
        if (view == null) return;
        ViewState state;
        synchronized (VIEW_STATES) {
            state = VIEW_STATES.get(view);
        }
        if (state != null) {
            state.cursorInitialized = false;
            state.cursorX = -1f;
            state.cursorY = -1f;
            state.cursorMotion = 0f;
            state.lastCursorDrawTime = 0L;
            state.lastSelectionOffset = -1;
            state.spaceJumpStartTime = 0L;
            state.enterDiveStartTime = 0L;
            state.backspacePulseStartTime = 0L;
            state.selectionStretchStartTime = 0L;
            state.selectionStretchBoost = 0f;
            if (!focused) {
                state.charStartTimes.clear();
                clearHiddenSpans(view, state);
            }
        }
    }

    public static void onDetachedFromWindow(EditTextBoldCursor view) {
        if (view == null) return;
        ViewState state;
        synchronized (VIEW_STATES) {
            state = VIEW_STATES.remove(view);
        }
        if (state != null) {
            state.charStartTimes.clear();
            state.particles.clear();
            clearHiddenSpans(view, state);
        }
    }

    public static void onTouch(EditTextBoldCursor view, MotionEvent event) {
        if (view != null && event != null && event.getAction() == MotionEvent.ACTION_UP) {
            view.postInvalidateOnAnimation();
        }
    }

    public static boolean isCustomCursorActive(EditTextBoldCursor view) {
        if (!isEligible(view)) {
            return false;
        }
        Config cfg = cachedConfig;
        if (!cfg.cursorEnabled || !view.isFocused() || !view.isCursorVisible()
                || view.hasSelection() || globalSelectionActive) {
            return false;
        }
        return view.getLayout() != null;
    }

    private static int getLastLineStart(EditTextBoldCursor view) {
        try {
            Layout layout = view.getLayout();
            if (layout != null && layout.getLineCount() > 0) {
                return layout.getLineStart(layout.getLineCount() - 1);
            }
        } catch (Throwable ignore) {
        }
        return 0;
    }

    private static void resetAnimationState(EditTextBoldCursor view, ViewState state, String text, int len, int lastLineStart) {
        state.charStartTimes.clear();
        state.particles.clear();
        state.lastParticleUpdateTime = 0L;
        state.cursorMotion = 0f;
        state.spaceJumpStartTime = 0L;
        state.spaceJumpX = -1f;
        state.spaceJumpY = -1f;
        state.enterDiveStartTime = 0L;
        state.backspacePulseStartTime = 0L;
        state.selectionStretchStartTime = 0L;
        state.selectionStretchBoost = 0f;
        state.lastSelectionOffset = -1;
        clearHiddenSpans(view, state);
        state.prevText = text != null ? text : "";
        state.prevLen = len;
        state.prevLastLineStart = lastLineStart;
    }

    /**
     * Runs at the very start of {@link EditTextBoldCursor#onDraw(Canvas)}, BEFORE
     * {@code getExtendedPaddingTop()}, {@code mScrollYField}, and {@code ignoreTopCount} mutations.
     * Diffs text, updates active character animations, triggers liquid cursor / delete particles,
     * and lazily syncs non-parcelable {@link HiddenCharSpan}s.
     */
    public static void onBeforeDraw(
            EditTextBoldCursor view,
            float cursorShiftX,
            float cursorShiftY,
            float lineSpacingExtra
    ) {
        if (view == null) {
            return;
        }
        Editable editable = view.getText();
        if (!isEligible(view)) {
            ViewState state;
            synchronized (VIEW_STATES) {
                state = VIEW_STATES.get(view);
            }
            if (state != null) {
                String cur = editable != null ? editable.toString() : "";
                resetAnimationState(view, state, cur, cur.length(), getLastLineStart(view));
            }
            return;
        }
        if (editable == null) {
            return;
        }

        ViewState state = getState(view);
        Config cfg = cachedConfig;
        String currentText = editable.toString();
        int newLen = currentText.length();
        int lastLineStart = getLastLineStart(view);
        long now = SystemClock.uptimeMillis();

        if (newLen > MAX_TRACKED_CHARS) {
            state.initialized = true;
            resetAnimationState(view, state, "", 0, 0);
            return;
        }

        if (!state.initialized) {
            state.initialized = true;
            resetAnimationState(view, state, currentText, newLen, lastLineStart);
            return;
        }

        if (!cfg.animateAllLines && lastLineStart != state.prevLastLineStart) {
            // Still trigger Enter cursor dive if a newline caused the line wrap
            if (newLen > state.prevLen) {
                int minL = Math.min(newLen, state.prevLen);
                int pfx = 0;
                while (pfx < minL && currentText.charAt(pfx) == state.prevText.charAt(pfx)) {
                    pfx++;
                }
                int sfx = 0;
                while (sfx < (newLen - pfx) && sfx < (state.prevLen - pfx)
                        && currentText.charAt(newLen - 1 - sfx) == state.prevText.charAt(state.prevLen - 1 - sfx)) {
                    sfx++;
                }
                resetAnimationState(view, state, currentText, newLen, lastLineStart);
                triggerEnterCursorDive(view, state, currentText, pfx, newLen - sfx, cfg, now);
            } else {
                resetAnimationState(view, state, currentText, newLen, lastLineStart);
            }
            return;
        }

        if (!currentText.equals(state.prevText)) {
            int minLen = Math.min(newLen, state.prevLen);
            int prefix = 0;
            while (prefix < minLen && currentText.charAt(prefix) == state.prevText.charAt(prefix)) {
                prefix++;
            }
            int suffix = 0;
            while (suffix < (newLen - prefix) && suffix < (state.prevLen - prefix)
                    && currentText.charAt(newLen - 1 - suffix) == state.prevText.charAt(state.prevLen - 1 - suffix)) {
                suffix++;
            }

            int oldEnd = state.prevLen - suffix;
            int newEnd = newLen - suffix;
            int deleted = oldEnd - prefix;
            int added = newEnd - prefix;
            boolean changed = deleted > 0 || added > 0;

            if (deleted > 0
                    && added == 0
                    && cfg.deleteEnabled
                    && deleted <= TextAnimationController.BULK_CHANGE_THRESHOLD
                    && !(newLen == 0 && state.prevLen > 1)) {
                spawnDeleteParticles(view, state, prefix, state.prevText.substring(prefix, oldEnd),
                        cursorShiftX, cursorShiftY, cfg);
            }

            if (changed && !state.charStartTimes.isEmpty()) {
                shiftExistingAnimations(state, newLen, state.prevLen, prefix, suffix, added - deleted);
            }

            if (!cfg.animateAllLines && !state.charStartTimes.isEmpty()) {
                Iterator<Integer> keyIt = state.charStartTimes.keySet().iterator();
                while (keyIt.hasNext()) {
                    if (keyIt.next() < lastLineStart) {
                        keyIt.remove();
                    }
                }
            }

            if (added > 0) {
                if (added <= TextAnimationController.BULK_CHANGE_THRESHOLD) {
                    addInsertedAnimations(editable, state, currentText, prefix, newEnd, lastLineStart, now, cfg);
                }
                triggerSpaceCursorJump(view, state, currentText, prefix, newEnd,
                        cursorShiftX, cursorShiftY, lineSpacingExtra, cfg, now);
                triggerEnterCursorDive(view, state, currentText, prefix, newEnd, cfg, now);
            } else if (deleted > 0) {
                triggerBackspaceCursorPulse(view, state, cfg, now);
            }

            state.prevText = currentText;
            state.prevLen = newLen;
            state.prevLastLineStart = lastLineStart;
        }

        pruneExpiredCharAnims(state, newLen, now, cfg);
        syncHiddenSpans(editable, state);
    }

    /**
     * Runs at the end of {@link EditTextBoldCursor#onDraw(Canvas)}, after {@code canvas.restore()}
     * and native cursor handling, when {@code mScrollY} is restored and {@code canvas} is in
     * standard {@link View#onDraw(Canvas)} scroll coordinates (with {@code (-scrollX, -scrollY)}
     * already applied by {@code View.draw}).
     */
    public static void onAfterDraw(
            EditTextBoldCursor view,
            Canvas canvas,
            int cursorColor,
            float cursorShiftX,
            float cursorShiftY,
            float lineSpacingExtra,
            boolean allowCustomCursor
    ) {
        if (view == null || canvas == null || !isEligible(view)) {
            return;
        }
        Layout layout = view.getLayout();
        if (layout == null) {
            return;
        }
        ViewState state = getState(view);
        Config cfg = cachedConfig;
        long now = SystemClock.uptimeMillis();

        int voffset = view.getVerticalCursorOffset();
        float contentLeft = view.getCompoundPaddingLeft() + cursorShiftX;
        float contentTop = view.getExtendedPaddingTop() + voffset + cursorShiftY;

        boolean needsMoreFrames = false;

        if (!state.charStartTimes.isEmpty()) {
            needsMoreFrames |= drawAnimatedChars(view, canvas, state, layout, contentLeft, contentTop, now, cfg);
        }

        if (!state.particles.isEmpty()) {
            needsMoreFrames |= drawParticles(canvas, state, now);
        }

        if (allowCustomCursor && isCustomCursorActive(view)) {
            needsMoreFrames |= drawCursor(view, canvas, state, layout, cursorColor,
                    contentLeft, contentTop, lineSpacingExtra, now, cfg);
        }

        if (needsMoreFrames) {
            view.postInvalidateOnAnimation();
        }
    }

    private static void pruneExpiredCharAnims(ViewState state, int textLen, long now, Config cfg) {
        if (state.charStartTimes.isEmpty()) {
            return;
        }
        int maxDur = Math.max(cfg.duration, cfg.blurEnabled ? cfg.blurDuration : 0);
        Iterator<Map.Entry<Integer, CharAnimData>> it = state.charStartTimes.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, CharAnimData> entry = it.next();
            int idx = entry.getKey();
            CharAnimData data = entry.getValue();
            if (idx < 0 || data == null || idx + data.length > textLen || (now - data.startTime) >= maxDur) {
                it.remove();
            }
        }
    }

    private static void shiftExistingAnimations(
            ViewState state,
            int newLen,
            int oldLen,
            int prefix,
            int suffix,
            int delta
    ) {
        Iterator<Map.Entry<Integer, CharAnimData>> it = state.charStartTimes.entrySet().iterator();
        Map<Integer, CharAnimData> shifted = null;
        int suffixStartOld = oldLen - suffix;
        while (it.hasNext()) {
            Map.Entry<Integer, CharAnimData> entry = it.next();
            int key = entry.getKey();
            if (key < prefix) {
                continue;
            }
            if (key >= suffixStartOld && delta != 0) {
                int newKey = key + delta;
                it.remove();
                if (newKey >= 0 && newKey < newLen) {
                    if (shifted == null) {
                        shifted = new HashMap<>();
                    }
                    shifted.put(newKey, entry.getValue());
                }
            } else {
                it.remove();
            }
        }
        if (shifted != null) {
            state.charStartTimes.putAll(shifted);
        }
    }

    private static void addInsertedAnimations(
            Editable editable,
            ViewState state,
            String text,
            int start,
            int end,
            int lastLineStart,
            long now,
            Config cfg
    ) {
        int idx = start;
        while (idx < end) {
            int cp = text.codePointAt(idx);
            int charLen = Math.min(Character.charCount(cp), end - idx);
            while (idx + charLen < end) {
                int nextCp = text.codePointAt(idx + charLen);
                int type = Character.getType(nextCp);
                if (type == Character.NON_SPACING_MARK
                        || type == Character.ENCLOSING_MARK
                        || type == Character.COMBINING_SPACING_MARK) {
                    charLen += Math.min(Character.charCount(nextCp), end - (idx + charLen));
                } else {
                    break;
                }
            }
            int nextIdx = idx + charLen;
            String sub = text.substring(idx, nextIdx);
            if (cfg.animateAllLines || idx >= lastLineStart) {
                if (!cfg.ignoreSpaces || !sub.trim().isEmpty()) {
                    if (!isEmojiLike(editable, text, idx, nextIdx, cp)) {
                        state.charStartTimes.put(idx, new CharAnimData(now, sub, charLen));
                    }
                }
            }
            idx = nextIdx;
        }
    }

    private static boolean isEmojiLike(Spannable spannable, String text, int start, int end, int cp) {
        if (Character.charCount(cp) > 1) {
            return true;
        }
        if (cp == 0x200D || cp == 0xFE0F || cp == 0x20E3) {
            return true;
        }
        if ((cp >= 0x2600 && cp <= 0x27BF) || (cp >= 0x1F000 && cp <= 0x1FAFF)) {
            return true;
        }
        if (end < text.length()) {
            char next = text.charAt(end);
            if (next == 0x200D || next == 0xFE0F || next == 0x20E3) {
                return true;
            }
        }
        if (spannable != null && start >= 0 && end > start && end <= spannable.length()) {
            try {
                ReplacementSpan[] repl = spannable.getSpans(start, end, ReplacementSpan.class);
                if (repl != null && repl.length > 0) {
                    return true;
                }
                TextStyleSpan[] styles = spannable.getSpans(start, end, TextStyleSpan.class);
                if (styles != null) {
                    for (int i = 0; i < styles.length; i++) {
                        if (styles[i] != null && styles[i].isSpoiler()) {
                            return true;
                        }
                    }
                }
            } catch (Throwable ignore) {
            }
        }
        return false;
    }

    private static void syncHiddenSpans(Editable editable, ViewState state) {
        int animCount = state.charStartTimes.size();
        int textLen = editable.length();
        if (animCount == 0) {
            if (!state.hiddenSpans.isEmpty()) {
                removeAllHiddenSpans(editable, state);
            }
            return;
        }

        if (state.hiddenSpans.size() == animCount) {
            boolean matches = true;
            for (Map.Entry<Integer, CharAnimData> entry : state.charStartTimes.entrySet()) {
                int idx = entry.getKey();
                CharAnimData data = entry.getValue();
                HiddenCharSpan span = state.hiddenSpans.get(idx);
                if (span == null) {
                    matches = false;
                    break;
                }
                int expectedEnd = Math.min(textLen, idx + data.length);
                if (editable.getSpanStart(span) != idx || editable.getSpanEnd(span) != expectedEnd) {
                    matches = false;
                    break;
                }
            }
            if (matches) {
                return;
            }
        }

        removeAllHiddenSpans(editable, state);
        for (Map.Entry<Integer, CharAnimData> entry : state.charStartTimes.entrySet()) {
            int start = entry.getKey();
            CharAnimData data = entry.getValue();
            if (start >= 0 && start < textLen && data != null) {
                int end = Math.min(textLen, start + data.length);
                if (end > start) {
                    HiddenCharSpan span = new HiddenCharSpan();
                    editable.setSpan(span, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    state.hiddenSpans.put(start, span);
                }
            }
        }
    }

    private static void clearHiddenSpans(EditTextBoldCursor view, ViewState state) {
        if (view != null) {
            Editable editable = view.getText();
            if (editable != null) {
                removeAllHiddenSpans(editable, state);
                return;
            }
        }
        if (state != null) {
            state.hiddenSpans.clear();
        }
    }

    private static void removeAllHiddenSpans(Editable editable, ViewState state) {
        try {
            HiddenCharSpan[] spans = editable.getSpans(0, editable.length(), HiddenCharSpan.class);
            if (spans != null) {
                for (int i = 0; i < spans.length; i++) {
                    editable.removeSpan(spans[i]);
                }
            }
        } catch (Throwable ignore) {
        }
        if (state != null) {
            state.hiddenSpans.clear();
        }
    }

    private static boolean drawAnimatedChars(
            EditTextBoldCursor view,
            Canvas canvas,
            ViewState state,
            Layout layout,
            float contentLeft,
            float contentTop,
            long now,
            Config cfg
    ) {
        TextPaint paint = view.getPaint();
        Editable editable = view.getText();
        if (paint == null || editable == null) {
            return false;
        }
        String textStr = editable.toString();
        int textLen = textStr.length();
        int lineCount = layout.getLineCount();
        int lastLineStart = getLastLineStart(view);
        int origAlpha = paint.getAlpha();
        float textSize = paint.getTextSize();
        boolean anyDrawn = false;

        int scrollX = view.getScrollX();
        int scrollY = view.getScrollY();
        float clipLeft = scrollX + contentLeft - dp(view, 2f);
        float clipRight = scrollX + Math.max(contentLeft, view.getWidth() - view.getCompoundPaddingRight()) + dp(view, 2f);
        float clipTop = scrollY - dp(view, 48f);
        float clipBottom = scrollY + Math.max(view.getHeight(), layout.getHeight()) + dp(view, 48f);

        canvas.save();
        if (clipRight > clipLeft) {
            canvas.clipRect(clipLeft, clipTop, clipRight, clipBottom);
        }

        for (Map.Entry<Integer, CharAnimData> entry : state.charStartTimes.entrySet()) {
            int idx = entry.getKey();
            CharAnimData data = entry.getValue();
            if (idx < 0 || data == null || idx + data.length > textLen) {
                continue;
            }
            if (!cfg.animateAllLines && idx < lastLineStart) {
                continue;
            }
            int line = layout.getLineForOffset(idx);
            if (line < 0 || line >= lineCount) {
                continue;
            }
            boolean isRtl = layout.isRtlCharAt(idx);
            float h1 = layout.getPrimaryHorizontal(idx);
            float drawX;
            if (isRtl) {
                int nextIdx = idx + data.length;
                int lineEnd = layout.getLineEnd(line);
                float h2;
                if (nextIdx <= textLen && nextIdx < lineEnd && layout.getLineForOffset(nextIdx) == line) {
                    h2 = layout.getPrimaryHorizontal(nextIdx);
                } else {
                    h2 = h1 - paint.measureText(textStr, idx, nextIdx);
                }
                drawX = contentLeft + Math.min(h1, h2);
            } else {
                drawX = contentLeft + h1;
            }
            float baseline = contentTop + layout.getLineBaseline(line);

            float elapsed = (float) Math.max(0L, now - data.startTime);
            float motionProgress = easeOutQuint(Math.min(1f, elapsed / Math.max(1, cfg.duration)));
            float blurProgress = easeOutQuint(Math.min(1f, elapsed / Math.max(1, cfg.blurDuration)));

            float offsetY = cfg.slideEnabled ? (-dp(view, cfg.slideDist) * (1f - motionProgress)) : 0f;
            float drawY = baseline + offsetY;

            canvas.save();
            if (cfg.scaleEnabled || cfg.rotateEnabled) {
                float charW = paint.measureText(textStr, idx, idx + data.length);
                float pivotX = drawX + charW / 2f;
                float pivotY = drawY - textSize / 3f;
                canvas.translate(pivotX, pivotY);
                if (cfg.scaleEnabled) {
                    float s = cfg.scaleStart + (1f - cfg.scaleStart) * motionProgress;
                    float safeS = Math.max(0.05f, s);
                    canvas.scale(safeS, safeS);
                }
                if (cfg.rotateEnabled) {
                    canvas.rotate(cfg.rotateAngle * (1f - motionProgress));
                }
                canvas.translate(-pivotX, -pivotY);
            }

            int lineStart = Math.max(0, Math.min(layout.getLineStart(line), idx));
            int lineEnd = Math.max(idx + data.length, Math.min(layout.getLineEnd(line), textLen));
            drawAnimatedText(canvas, textStr, idx, idx + data.length, lineStart, lineEnd,
                    drawX, drawY, isRtl, paint, state, blurProgress, origAlpha, cfg);
            canvas.restore();
            anyDrawn = true;
        }

        canvas.restore();
        paint.setAlpha(origAlpha);
        return anyDrawn;
    }

    private static void drawAnimatedText(
            Canvas canvas,
            String textStr,
            int start,
            int end,
            int lineStart,
            int lineEnd,
            float x,
            float y,
            boolean isRtl,
            Paint basePaint,
            ViewState state,
            float blurProgress,
            int origAlpha,
            Config cfg
    ) {
        Paint p = state.sharedPaint;
        p.set(basePaint);

        float delay = Math.max(0f, Math.min(0.99f, cfg.blurTextDelay / 100f));
        float sharpFrac = blurProgress <= delay ? 0f : (blurProgress - delay) / (1f - delay);

        // Pass 1: fading blur cloud
        if (cfg.blurEnabled && cfg.blurRadius > 0 && blurProgress < 1f) {
            float rem = 1f - blurProgress;
            int blurAlpha = (int) (origAlpha * rem);
            if (blurAlpha > 4) {
                p.setAlpha(blurAlpha);
                float radius = Math.max(0.1f, cfg.blurRadius * rem);
                p.setMaskFilter(getCachedBlurFilter(state, radius));
                drawTextSegment(canvas, textStr, start, end, lineStart, lineEnd, x, y, isRtl, p);
                p.setMaskFilter(null);
            }
        }

        // Pass 2: sharp glyph materializing after blurTextDelay
        int sharpAlpha = (int) (origAlpha * sharpFrac);
        if (sharpAlpha > 0) {
            p.setAlpha(sharpAlpha);
            p.setMaskFilter(null);
            drawTextSegment(canvas, textStr, start, end, lineStart, lineEnd, x, y, isRtl, p);
        }
    }

    private static void drawTextSegment(
            Canvas canvas,
            String textStr,
            int start,
            int end,
            int lineStart,
            int lineEnd,
            float x,
            float y,
            boolean isRtl,
            Paint paint
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            canvas.drawTextRun(textStr, start, end, lineStart, lineEnd, x, y, isRtl, paint);
        } else {
            canvas.drawText(textStr, start, end, x, y, paint);
        }
    }

    private static boolean drawCursor(
            EditTextBoldCursor view,
            Canvas canvas,
            ViewState state,
            Layout layout,
            int cursorColor,
            float contentLeft,
            float contentTop,
            float lineSpacingExtra,
            long now,
            Config cfg
    ) {
        Editable editable = view.getText();
        int textLen = editable != null ? editable.length() : 0;
        int sel = Math.max(0, Math.min(view.getSelectionStart(), textLen));
        int line = layout.getLineForOffset(sel);
        int lineCount = Math.max(1, layout.getLineCount());

        float targetX = contentLeft + layout.getPrimaryHorizontal(sel);
        float lineTop = contentTop + layout.getLineTop(line);
        float lineBottom = contentTop + layout.getLineBottom(line)
                - (lineSpacingExtra != 0f && line < lineCount - 1 ? lineSpacingExtra : 0f);
        float targetY = (lineTop + lineBottom) / 2f;
        float lineHeight = Math.max(1f, lineBottom - lineTop);

        float dtMs = state.lastCursorDrawTime == 0L
                ? 16f
                : Math.min(50f, Math.max(1f, now - state.lastCursorDrawTime));
        state.lastCursorDrawTime = now;

        if (cfg.liquidCursorEnabled) {
            if (state.lastSelectionOffset >= 0 && state.lastSelectionOffset != sel) {
                int diff = Math.abs(sel - state.lastSelectionOffset);
                if (diff > 2) {
                    state.selectionStretchBoost = Math.min(1f, diff / 18f);
                    state.selectionStretchStartTime = now;
                }
            }
            state.lastSelectionOffset = sel;
        }

        float dtScale = dtMs / 16f;
        float follow = Math.min(1f, Math.max(0.05f, cfg.cursorSpeed / 100f) * dtScale);
        float snapDist = dp(view, 240f);
        if (!state.cursorInitialized
                || state.cursorX < 0f
                || state.cursorY < 0f
                || Math.abs(targetX - state.cursorX) > snapDist
                || Math.abs(targetY - state.cursorY) > snapDist) {
            state.cursorInitialized = true;
            state.cursorX = targetX;
            state.cursorY = targetY;
        } else {
            state.cursorX += (targetX - state.cursorX) * follow;
            state.cursorY += (targetY - state.cursorY) * follow;
        }

        float dx = targetX - state.cursorX;
        float dy = targetY - state.cursorY;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        state.cursorMotion += (dist - state.cursorMotion) * Math.min(1f, 0.32f * dtScale);

        int finalColor = cursorColor != 0 ? cursorColor : view.getPaint().getColor();
        state.cursorPaint.setColor(finalColor);
        state.cursorPaint.setAlpha(255);

        float baseW = Math.max(1f, dp(view, cfg.cursorWidth));
        float drawX = state.cursorX;
        float drawY = state.cursorY;

        float spaceWave = 0f;
        if (cfg.liquidCursorEnabled && state.spaceJumpStartTime > 0L) {
            float t = Math.min(1f, (now - state.spaceJumpStartTime) / 260f);
            float wave = (float) Math.sin(t * Math.PI);
            drawX = drawX + (state.spaceJumpX - drawX) * wave;
            drawY = drawY + (state.spaceJumpY - drawY) * wave;
            if (t >= 1f) {
                state.spaceJumpStartTime = 0L;
                state.spaceJumpX = -1f;
                state.spaceJumpY = -1f;
                spaceWave = 0f;
            } else {
                spaceWave = wave;
            }
        }

        float enterWave = 0f;
        if (cfg.liquidCursorEnabled && state.enterDiveStartTime > 0L) {
            float t = Math.min(1f, (now - state.enterDiveStartTime) / 340f);
            float wave = (float) Math.sin(t * Math.PI);
            drawY += lineHeight * 0.28f * wave;
            if (t >= 1f) {
                state.enterDiveStartTime = 0L;
                enterWave = 0f;
            } else {
                enterWave = wave;
            }
        }

        float backspaceWave = 0f;
        if (cfg.liquidCursorEnabled && state.backspacePulseStartTime > 0L) {
            float t = Math.min(1f, (now - state.backspacePulseStartTime) / 190f);
            float wave = (float) Math.sin(t * Math.PI);
            if (t >= 1f) {
                state.backspacePulseStartTime = 0L;
                backspaceWave = 0f;
            } else {
                backspaceWave = wave;
            }
        }

        float selWave = 0f;
        if (cfg.liquidCursorEnabled && state.selectionStretchStartTime > 0L) {
            float t = Math.min(1f, (now - state.selectionStretchStartTime) / 420f);
            float wave = (float) Math.sin(t * Math.PI) * state.selectionStretchBoost;
            if (t >= 1f) {
                state.selectionStretchStartTime = 0L;
                state.selectionStretchBoost = 0f;
                selWave = 0f;
            } else {
                selWave = wave;
            }
        }

        float normDenom = Math.max(baseW, dp(view, Math.max(1, cfg.liquidScaleFactor)));
        float motionNorm = cfg.liquidCursorEnabled ? Math.min(1f, state.cursorMotion / normDenom) : 0f;
        float maxTail = dp(view, cfg.liquidScaleFactor) * (1f + 0.7f * selWave);
        float tail = cfg.liquidCursorEnabled
                ? Math.min(maxTail,
                state.cursorMotion * (0.46f + 0.28f * selWave)
                        + 1.4f * baseW * spaceWave
                        + 1.8f * baseW * selWave)
                : 0f;

        float widthScale = 1f + 0.22f * motionNorm + 0.28f * spaceWave + 0.1f * enterWave
                + 0.14f * selWave - 0.34f * backspaceWave;
        float width = Math.max(0.55f * baseW, baseW * widthScale);

        float dir;
        if (Math.abs(dx) > 0.1f) {
            dir = dx > 0f ? -1f : 1f;
        } else {
            dir = targetX >= drawX ? -1f : 1f;
        }

        float halfW = width / 2f;
        float left = drawX - halfW - (dir < 0f ? tail : 0f);
        float right = drawX + halfW + (dir >= 0f ? tail : 0f);

        float insetY = Math.max(0f,
                (0.08f + 0.18f * motionNorm + 0.1f * spaceWave + 0.08f * enterWave + 0.14f * backspaceWave) * lineHeight);
        float yShift = (drawY - targetY) * 0.12f;
        float top = lineTop + insetY + yShift;
        float bottom = lineBottom - insetY + yShift;
        float radius = width;

        if (spaceWave > 0f) {
            float dropD = Math.max(baseW * 2.7f, lineHeight * 0.36f);
            float dropR = dropD / 2f;
            float dropLeft = drawX - dropR;
            float dropRight = drawX + dropR;
            float dropTop = drawY - dropD;
            float dropBottom = drawY;
            left += (dropLeft - left) * spaceWave;
            right += (dropRight - right) * spaceWave;
            top += (dropTop - top) * spaceWave;
            bottom += (dropBottom - bottom) * spaceWave;
            radius += (dropR - radius) * spaceWave;
        }

        // Clamp left edge at scrollX + contentLeft (index 0 never clips off left edge)
        int scrollX = view.getScrollX();
        float minLeft = scrollX + contentLeft;
        float maxRight = scrollX + Math.max(contentLeft, view.getWidth() - view.getCompoundPaddingRight());
        if (left < minLeft) {
            float curW = Math.max(baseW, right - left);
            left = minLeft;
            right = left + curW;
        }
        if (maxRight > minLeft && right > maxRight + dp(view, 1f)) {
            float curW = Math.max(baseW, right - left);
            right = maxRight + dp(view, 1f);
            left = Math.max(minLeft, right - curW);
        }

        state.cursorRect.set(left, top, right, bottom);
        canvas.drawRoundRect(state.cursorRect, radius, radius, state.cursorPaint);

        return Math.abs(targetX - state.cursorX) > 0.5f
                || Math.abs(targetY - state.cursorY) > 0.5f
                || state.cursorMotion > 0.2f
                || state.spaceJumpStartTime > 0L
                || state.enterDiveStartTime > 0L
                || state.backspacePulseStartTime > 0L
                || state.selectionStretchStartTime > 0L;
    }

    private static void triggerBackspaceCursorPulse(EditTextBoldCursor view, ViewState state, Config cfg, long now) {
        if (!cfg.cursorEnabled || !cfg.liquidCursorEnabled || view == null) {
            return;
        }
        state.backspacePulseStartTime = now;
        view.postInvalidateOnAnimation();
    }

    private static void triggerEnterCursorDive(
            EditTextBoldCursor view,
            ViewState state,
            String text,
            int start,
            int end,
            Config cfg,
            long now
    ) {
        if (!cfg.cursorEnabled || !cfg.liquidCursorEnabled || view == null || text == null) {
            return;
        }
        int s = Math.max(0, start);
        int e = Math.min(text.length(), Math.max(start, end));
        int idx = s;
        while (idx < e) {
            int cp = text.codePointAt(idx);
            if (cp == '\n') {
                state.enterDiveStartTime = now;
                view.postInvalidateOnAnimation();
                return;
            }
            idx += Character.charCount(cp);
        }
    }

    private static void triggerSpaceCursorJump(
            EditTextBoldCursor view,
            ViewState state,
            String text,
            int start,
            int end,
            float cursorShiftX,
            float cursorShiftY,
            float lineSpacingExtra,
            Config cfg,
            long now
    ) {
        if (!cfg.cursorEnabled || !cfg.liquidCursorEnabled || view == null || text == null) {
            return;
        }
        Layout layout = view.getLayout();
        if (layout == null) {
            return;
        }
        int s = Math.max(0, start);
        int e = Math.min(text.length(), Math.max(start, end));
        int spaceIdx = -1;
        int idx = s;
        while (idx < e) {
            int cp = text.codePointAt(idx);
            if (cp == ' ') {
                spaceIdx = idx;
                break;
            }
            idx += Character.charCount(cp);
        }
        if (spaceIdx < 0) {
            return;
        }
        Editable editable = view.getText();
        int textLen = editable != null ? editable.length() : 0;
        int clamped = Math.max(0, Math.min(spaceIdx, textLen));
        int line = layout.getLineForOffset(clamped);
        int lineCount = Math.max(1, layout.getLineCount());

        float contentLeft = view.getCompoundPaddingLeft() + cursorShiftX;
        float contentTop = view.getExtendedPaddingTop() + view.getVerticalCursorOffset() + cursorShiftY;

        float x = contentLeft + layout.getPrimaryHorizontal(clamped);
        float lineTop = contentTop + layout.getLineTop(line);
        float lineBottom = contentTop + layout.getLineBottom(line)
                - (lineSpacingExtra != 0f && line < lineCount - 1 ? lineSpacingExtra : 0f);
        float lineH = Math.max(1f, lineBottom - lineTop);

        state.spaceJumpX = x;
        state.spaceJumpY = lineBottom - lineH * 0.08f;
        state.spaceJumpStartTime = now;
    }

    private static void spawnDeleteParticles(
            EditTextBoldCursor view,
            ViewState state,
            int startIndex,
            String deletedText,
            float cursorShiftX,
            float cursorShiftY,
            Config cfg
    ) {
        if (deletedText == null || deletedText.isEmpty() || cfg.particleCount <= 0) {
            return;
        }
        int idx = 0;
        int len = deletedText.length();
        while (idx < len) {
            int cp = deletedText.codePointAt(idx);
            int nextIdx = idx + Character.charCount(cp);
            String ch = deletedText.substring(idx, nextIdx);
            if (!cfg.ignoreSpaces || !ch.trim().isEmpty()) {
                spawnDeleteParticlesAt(view, state, startIndex + idx, ch, cursorShiftX, cursorShiftY, cfg);
            }
            idx = nextIdx;
        }
    }

    private static void spawnDeleteParticlesAt(
            EditTextBoldCursor view,
            ViewState state,
            int offset,
            String ch,
            float cursorShiftX,
            float cursorShiftY,
            Config cfg
    ) {
        Layout layout = view.getLayout();
        TextPaint paint = view.getPaint();
        if (layout == null || paint == null) {
            return;
        }
        Editable editable = view.getText();
        int textLen = editable != null ? Math.max(0, editable.length()) : 0;
        int clamped = Math.max(0, Math.min(offset, textLen));
        int line = layout.getLineForOffset(clamped);

        float contentLeft = view.getCompoundPaddingLeft() + cursorShiftX;
        float contentTop = view.getExtendedPaddingTop() + view.getVerticalCursorOffset() + cursorShiftY;
        float baseX = contentLeft + layout.getPrimaryHorizontal(clamped);
        float baseline = contentTop + layout.getLineBaseline(line);

        float charW = Math.max(1f, paint.measureText(ch));
        int color = paint.getColor();
        float textSize = paint.getTextSize();
        float jitterMax = textSize * cfg.particleSpread * 0.1f;
        int count = cfg.particleCount;
        int denom = Math.max(1, count);

        for (int i = 0; i < count; i++) {
            if (state.particles.size() >= MAX_PARTICLES) {
                state.particles.remove(0);
            }
            float px = baseX + (i + 0.5f) * charW / denom;
            float sign = (i % 2 == 0) ? -1f : 1f;
            px += sign * jitterMax * i / denom;
            float py = baseline - textSize / 3f;
            state.particles.add(new Particle(px, py, color, textSize,
                    cfg.particleSpeed, cfg.particleSize, cfg.particleStyle, ch, cfg.particleSpread));
        }
    }

    private static boolean drawParticles(Canvas canvas, ViewState state, long now) {
        long dtMs;
        if (state.lastParticleUpdateTime == 0L) {
            dtMs = 16L;
        } else {
            dtMs = Math.max(8L, Math.min(48L, now - state.lastParticleUpdateTime));
        }
        state.lastParticleUpdateTime = now;

        Iterator<Particle> it = state.particles.iterator();
        while (it.hasNext()) {
            Particle p = it.next();
            int alpha = Math.max(0, Math.min(255, (int) (p.life * 255f)));
            int color = p.color;
            state.particlePaint.setARGB(alpha, (color >> 16) & 0xFF, (color >> 8) & 0xFF, color & 0xFF);
            float drawSize = p.size * (p.life * 0.65f + 0.35f);
            drawParticleShape(canvas, state, p, drawSize, alpha, color);
            if (!p.update(dtMs)) {
                it.remove();
            }
        }
        if (state.particles.isEmpty()) {
            state.lastParticleUpdateTime = 0L;
            return false;
        }
        return true;
    }

    private static void drawParticleShape(
            Canvas canvas,
            ViewState state,
            Particle p,
            float drawSize,
            int alpha,
            int color
    ) {
        if (p.style == 1) {
            drawSparkParticle(canvas, state, p, drawSize, alpha, color);
        } else if (p.style == 2) {
            drawSnowParticle(canvas, state, p, drawSize, alpha, color);
        } else if (p.style == 3) {
            drawSakuraParticle(canvas, state, p, drawSize, alpha, color);
        } else if (p.style == 4) {
            drawTextParticle(canvas, state, p, drawSize, alpha, color);
        } else {
            canvas.drawCircle(p.x, p.y, drawSize / 2f, state.particlePaint);
        }
    }

    private static void setPaintColor(Paint paint, int rgb, int alpha) {
        paint.setARGB(Math.max(0, Math.min(255, alpha)), (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
    }

    private static int lightenColor(int rgb, float factor) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        r += (int) ((255 - r) * factor);
        g += (int) ((255 - g) * factor);
        b += (int) ((255 - b) * factor);
        return (r << 16) | (g << 8) | b;
    }

    private static int tintSakura(int rgb) {
        int r = Math.min(255, (int) (((rgb >> 16) & 0xFF) * 0.55f + 145f));
        int g = Math.min(230, (int) (((rgb >> 8) & 0xFF) * 0.45f + 82f));
        int b = Math.min(235, (int) ((rgb & 0xFF) * 0.6f + 108f));
        return (r << 16) | (g << 8) | b;
    }

    private static void drawSparkParticle(
            Canvas canvas,
            ViewState state,
            Particle p,
            float drawSize,
            int alpha,
            int color
    ) {
        Paint stroke = state.particleStrokePaint;
        setPaintColor(stroke, color, alpha);
        stroke.setStrokeWidth(Math.max(1f, 0.28f * drawSize));
        float len = Math.max(3f, drawSize * p.stretch);
        double angle = Math.atan2(p.vy, p.vx);
        float hx = (float) Math.cos(angle) * len * 0.5f;
        float hy = (float) Math.sin(angle) * len * 0.5f;
        canvas.drawLine(p.x - hx, p.y - hy, p.x + hx, p.y + hy, stroke);
    }

    private static void drawSnowParticle(
            Canvas canvas,
            ViewState state,
            Particle p,
            float drawSize,
            int alpha,
            int color
    ) {
        Paint stroke = state.particleStrokePaint;
        setPaintColor(stroke, lightenColor(color, 0.55f), Math.max(32, alpha));
        stroke.setStrokeWidth(Math.max(1f, 0.12f * drawSize));
        canvas.save();
        canvas.rotate(p.rotation, p.x, p.y);
        float r = Math.max(2f, drawSize * 0.5f);
        float barb = 0.35f * r;
        float barbOff = 0.38f * r;
        for (int i = 0; i < 3; i++) {
            canvas.rotate(60f, p.x, p.y);
            canvas.drawLine(p.x - r, p.y, p.x + r, p.y, stroke);
            float bx = p.x + barbOff;
            canvas.drawLine(bx, p.y, bx - barb, p.y - barb, stroke);
            canvas.drawLine(bx, p.y, bx - barb, p.y + barb, stroke);
        }
        canvas.restore();
    }

    private static void drawSakuraParticle(
            Canvas canvas,
            ViewState state,
            Particle p,
            float drawSize,
            int alpha,
            int color
    ) {
        Paint fill = state.particlePaint;
        Paint glow = state.particleGlowPaint;
        int sakura = tintSakura(color);

        float halfW = Math.max(2f, 0.62f * drawSize);
        float len = Math.max(3f, p.stretch * drawSize);
        float negLen = -len;
        float topY = negLen * 0.5f;

        Path path = state.sakuraPath;
        path.reset();
        path.moveTo(0f, topY);
        path.cubicTo(halfW * 0.95f, negLen * 0.58f, halfW * 1.03f, len * 0.02f, halfW * 0.22f, len * 0.42f);
        path.cubicTo(halfW * 0.1f, len * 0.49f, halfW * 0.04f, len * 0.52f, 0f, len * 0.56f);
        path.cubicTo(-halfW * 0.04f, len * 0.52f, -halfW * 0.1f, len * 0.49f, -halfW * 0.22f, len * 0.42f);
        path.cubicTo(-halfW * 1.03f, len * 0.02f, -halfW * 0.95f, negLen * 0.58f, 0f, topY);

        canvas.save();
        canvas.translate(p.x, p.y);
        canvas.rotate(p.rotation);

        setPaintColor(glow, lightenColor(sakura, 0.35f), Math.min(110, Math.max(18, alpha / 2)));
        glow.setMaskFilter(getCachedBlurFilter(state, Math.max(1f, 0.36f * drawSize)));
        canvas.drawPath(path, glow);
        glow.setMaskFilter(null);

        setPaintColor(fill, sakura, Math.max(24, alpha));
        canvas.drawPath(path, fill);

        Paint stroke = state.particleStrokePaint;
        setPaintColor(stroke, lightenColor(sakura, 0.28f), Math.min(150, Math.max(28, alpha * 3 / 5)));
        stroke.setStrokeWidth(Math.max(1f, 0.08f * drawSize));
        canvas.drawLine(0f, negLen * 0.28f, 0f, len * 0.38f, stroke);

        canvas.restore();
    }

    private static void drawTextParticle(
            Canvas canvas,
            ViewState state,
            Particle p,
            float drawSize,
            int alpha,
            int color
    ) {
        Paint tp = state.particleTextPaint;
        setPaintColor(tp, color, alpha);
        tp.setTextSize(Math.max(6f, drawSize));
        canvas.save();
        canvas.rotate(p.rotation, p.x, p.y);
        if (p.text != null) {
            canvas.drawText(p.text, p.x, p.y + drawSize * 0.35f, tp);
        }
        canvas.restore();
    }
}
