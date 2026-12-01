package app.exteraless.appearance;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.SystemClock;

import org.telegram.messenger.AndroidUtilities;

/**
 * Эмуляция Material 3 CircularProgressIndicator: дуга-индикатор, дорожка (track) под ней
 * и зазор между ними; опционально — волнистая дуга (M3 Expressive).
 *
 * Обычно это делает com.google.android.material.progressindicator.CircularProgressIndicator;
 * здесь оно посчитано вручную теми же метриками: indicatorTrackGapSize = 2dp,
 * скруглённые торцы, волна 15/1.6/5 dp.
 */
public class M3CircularProgress {

    /** Стоковая отрисовка Telegram. */
    public static final int STYLE_LEGACY = 0;
    /** LoadingIndicator из M3 Expressive; рисует его сам com.google.android.material. */
    public static final int STYLE_LOADING_INDICATOR = 1;
    /** CircularProgressIndicator. */
    public static final int STYLE_CIRCULAR = 2;
    /** CircularProgressIndicator + волна. */
    public static final int STYLE_WAVY = 3;

    /**
     * Понижение стиля при выключённой настройке «MD3 Loaders»:
     * при выключённой настройке любой стиль (включая STYLE_LOADING_INDICATOR)
     * откатывается к стоковому STYLE_LEGACY.
     */
    public static int degradeStyle(int style) {
        if (!AppearanceConfig.newLoadingStyle()) {
            return STYLE_LEGACY;
        }
        return style;
    }

    /** Стиль, который считается здесь; стиль 1 рисует LoadingIndicator. */
    public static boolean isCircular(int style) {
        return style == STYLE_CIRCULAR || style == STYLE_WAVY;
    }

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();

    private int trackColor;
    private float gap = AndroidUtilities.dp(2);
    private float waveAmplitude;
    private float waveLength;
    private float waveSpeed;
    private float amplitudeRampProgressMin = 0.08f;
    private long lastWaveTimeMs;
    private float wavePhase;

    public M3CircularProgress() {
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);
        trackPaint.setStrokeJoin(Paint.Join.ROUND);
    }

    public void setTrackColor(int color) {
        trackColor = color;
    }

    public int getTrackColor() {
        return trackColor;
    }

    /** indicatorTrackGapSize — dp(2). */
    public void setGap(float px) {
        gap = px;
    }

    /**
     * Волна. exteraGram для RadialProgressView: setWavyValues(dp(15), dp(1.6f), dp(5), 0.05f)
     * (RadialProgressView.java:288-296), для CircularProgressDrawable — wavelength dp(7),
     * amplitude dp(0.75f), speed dp(6) (CircularProgressDrawable.java:355-360).
     */
    public void setWavyValues(float wavelengthPx, float amplitudePx, float speedPx) {
        waveLength = wavelengthPx;
        waveAmplitude = amplitudePx;
        waveSpeed = speedPx;
    }

    public void setWavy(boolean wavy) {
        if (!wavy) {
            waveAmplitude = 0;
            waveLength = 0;
            waveSpeed = 0;
        }
    }

    public boolean isWavy() {
        return waveAmplitude > 0 && waveLength > 0;
    }

    public float getWaveAmplitude() {
        return waveAmplitude;
    }

    /**
     * @param oval        описанный прямоугольник дуги
     * @param startAngle  начало дуги в градусах
     * @param sweepAngle  длина дуги в градусах
     * @param paint       кисть индикатора (цвет/альфа/толщина берутся из неё)
     */
    public void setAmplitudeRampProgressMin(float min) {
        amplitudeRampProgressMin = Math.max(0.01f, Math.min(0.45f, min));
    }

    public void draw(Canvas canvas, RectF oval, float startAngle, float sweepAngle, Paint paint) {
        final float radius = Math.min(oval.width(), oval.height()) / 2f;
        if (radius <= 0) {
            return;
        }
        float sweep = sweepAngle;
        if (sweep > 360) sweep = 360;
        if (sweep < -360) sweep = -360;

        if (trackColor != 0 && Math.abs(sweep) < 360) {
            final float gapDeg = (float) Math.toDegrees(gap / radius);
            final float rest = 360 - Math.abs(sweep) - gapDeg * 2;
            if (rest > 0) {
                trackPaint.setColor(trackColor);
                trackPaint.setAlpha((int) ((trackColor >>> 24) * (paint.getAlpha() / 255f)));
                trackPaint.setStrokeWidth(paint.getStrokeWidth());
                final float from = sweep >= 0 ? startAngle + sweep + gapDeg : startAngle + gapDeg;
                canvas.drawArc(oval, from, rest, false, trackPaint);
            }
        }

        if (isWavy() && Math.abs(sweep) < 359.5f) {
            final float progressFraction = Math.min(1f, Math.abs(sweep) / 360f);
            final float ramp = Math.max(0.08f, amplitudeRampProgressMin);
            float ampScale = 1f;
            if (progressFraction < ramp) {
                ampScale = progressFraction / ramp;
            } else if (progressFraction > 1f - ramp) {
                ampScale = (1f - progressFraction) / ramp;
            }
            ampScale = Math.max(0f, Math.min(1f, ampScale));
            ampScale = ampScale * ampScale * (3f - 2f * ampScale);
            final float effectiveAmplitude = waveAmplitude * ampScale;
            if (effectiveAmplitude > 0.05f) {
                buildWavePath(oval, radius, startAngle, sweep, effectiveAmplitude);
                canvas.drawPath(path, paint);
                return;
            }
        }
        canvas.drawArc(oval, startAngle, sweep, false, paint);
    }

    private void buildWavePath(RectF oval, float radius, float startAngle, float sweepAngle, float amplitude) {
        path.reset();
        final float cx = oval.centerX();
        final float cy = oval.centerY();
        final float arcLength = (float) (Math.abs(sweepAngle) / 180.0 * Math.PI * radius);
        if (arcLength <= 0 || waveLength <= 0) {
            return;
        }

        // Quantize wave length to an integer number of waves (>= 4) across the full circumference,
        // ensuring uniform periodic geometry without pinched seams.
        final float fullCircumference = (float) (2 * Math.PI * radius);
        final int waveCount = Math.max(4, Math.round(fullCircumference / waveLength));
        final float effectiveWaveLength = fullCircumference / waveCount;

        final int steps = Math.max(64, Math.min(720, (int) Math.max(Math.abs(sweepAngle) * 2f, (arcLength / effectiveWaveLength) * 32f)));
        final float phase;
        if (waveSpeed <= 0f) {
            phase = 0f;
            lastWaveTimeMs = 0L;
        } else {
            final long now = SystemClock.elapsedRealtime();
            if (lastWaveTimeMs != 0L) {
                final long dt = Math.max(0L, Math.min(100L, now - lastWaveTimeMs));
                wavePhase = (wavePhase + (dt / 1000f) * waveSpeed) % effectiveWaveLength;
            }
            lastWaveTimeMs = now;
            phase = wavePhase;
        }

        // Taper wave amplitude at the ends of open arcs so round stroke caps meet the circle track smoothly.
        final float rampDist = Math.abs(sweepAngle) >= 350f ? 0f : Math.min(effectiveWaveLength, arcLength * 0.45f);

        for (int i = 0; i <= steps; i++) {
            final float t = i / (float) steps;
            final float angle = startAngle + sweepAngle * t;
            final float along = arcLength * t + phase;

            float envelope = 1f;
            if (rampDist > 0) {
                final float distFromStart = arcLength * t;
                final float distFromEnd = arcLength * (1f - t);
                if (distFromStart < rampDist) {
                    envelope = 0.5f * (1f - (float) Math.cos(Math.PI * distFromStart / rampDist));
                } else if (distFromEnd < rampDist) {
                    envelope = 0.5f * (1f - (float) Math.cos(Math.PI * distFromEnd / rampDist));
                }
            }

            final float offset = (float) (amplitude * envelope * Math.sin(2 * Math.PI * along / effectiveWaveLength));
            final double rad = Math.toRadians(angle);
            final float r = radius + offset;
            final float x = cx + (float) (r * Math.cos(rad));
            final float y = cy + (float) (r * Math.sin(rad));
            if (i == 0) {
                path.moveTo(x, y);
            } else {
                path.lineTo(x, y);
            }
        }
    }
}
