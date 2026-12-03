package app.exteraless.icons;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.util.LruCache;

import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.util.Locale;

import tw.nekomimi.nekogram.ui.icons.IconsResources;

/**
 * Local offline renderer for Google Material Symbols variable icon fonts (Apache-2.0).
 * Supports Outlined / Rounded / Sharp styles and variable axes: FILL, wght, GRAD, opsz.
 * Zero network requests — all glyphs are rendered directly from bundled asset TTFs.
 */
public final class MaterialSymbolsRenderer {

    public static final int STYLE_OUTLINED = 0;
    public static final int STYLE_ROUNDED = 1;
    public static final int STYLE_SHARP = 2;

    private static final String ASSET_OUTLINED = "fonts/material_symbols_outlined.ttf";
    private static final String ASSET_ROUNDED = "fonts/material_symbols_rounded.ttf";
    private static final String ASSET_SHARP = "fonts/material_symbols_sharp.ttf";

    private static final MaterialSymbolsRenderer INSTANCE = new MaterialSymbolsRenderer();

    public static MaterialSymbolsRenderer getInstance() {
        return INSTANCE;
    }

    private final LruCache<Long, Bitmap> cache;
    private volatile Typeface cachedTypeface;
    private volatile String cachedTypefaceKey;

    private MaterialSymbolsRenderer() {
        int maxMemory = (int) (Runtime.getRuntime().maxMemory() / 1024);
        cache = new LruCache<Long, Bitmap>(Math.max(1024, maxMemory / 32)) {
            @Override
            protected int sizeOf(Long key, Bitmap value) {
                return value == null ? 0 : Math.max(1, value.getByteCount() / 1024);
            }
        };
    }

    public void clearCache() {
        synchronized (this) {
            cachedTypeface = null;
            cachedTypefaceKey = null;
            cache.evictAll();
        }
    }

    public static String getStyleAsset(int style) {
        if (style == STYLE_OUTLINED) {
            return ASSET_OUTLINED;
        }
        if (style == STYLE_SHARP) {
            return ASSET_SHARP;
        }
        return ASSET_ROUNDED;
    }

    public static String getStyleName(int style) {
        if (style == STYLE_OUTLINED) {
            return "Outlined";
        }
        if (style == STYLE_SHARP) {
            return "Sharp";
        }
        return "Rounded";
    }

    private Typeface getTypeface() {
        int style = IconPacksConfig.materialSymbolsStyle();
        boolean fill = IconPacksConfig.materialSymbolsFill();
        int weight = clamp(IconPacksConfig.materialSymbolsWeight(), 100, 700);
        int grade = clamp(IconPacksConfig.materialSymbolsGrade(), -50, 200);
        int opsz = clamp(IconPacksConfig.materialSymbolsOpticalSize(), 20, 48);

        String key = style + "|" + (fill ? 1 : 0) + "|" + weight + "|" + grade + "|" + opsz;
        Typeface tf = cachedTypeface;
        if (tf != null && key.equals(cachedTypefaceKey)) {
            return tf;
        }

        synchronized (this) {
            if (cachedTypeface != null && key.equals(cachedTypefaceKey)) {
                return cachedTypeface;
            }
            String asset = getStyleAsset(style);
            Typeface built = buildVariableTypeface(asset, fill, weight, grade, opsz);
            cachedTypeface = built;
            cachedTypefaceKey = key;
            return built;
        }
    }

    @Nullable
    private static Typeface buildVariableTypeface(String assetPath, boolean fill, int weight, int grade, int opsz) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                String variation = String.format(
                        Locale.US,
                        "'FILL' %d, 'wght' %d, 'GRAD' %d, 'opsz' %d",
                        fill ? 1 : 0, weight, grade, opsz
                );
                return new Typeface.Builder(ApplicationLoader.applicationContext.getAssets(), assetPath)
                        .setFontVariationSettings(variation)
                        .build();
            }
            return Typeface.createFromAsset(ApplicationLoader.applicationContext.getAssets(), assetPath);
        } catch (Throwable t) {
            FileLog.e("MaterialSymbolsRenderer: failed to load " + assetPath, t);
            return null;
        }
    }

    @Nullable
    public Drawable getDrawable(@Nullable IconsResources resources, int resId, int density, @Nullable Resources.Theme theme) {
        if (resId == 0) {
            return null;
        }
        int codepoint = MaterialSymbolsMap.getCodepoint(resId);
        if (codepoint == 0) {
            return null;
        }
        if (density == 0) {
            density = AndroidUtilities.displayMetrics.densityDpi;
        }
        long key = (((long) resId) << 16) | (density & 0xFFFFL);
        Bitmap cached;
        synchronized (this) {
            cached = cache.get(key);
        }
        if (cached != null && !cached.isRecycled()) {
            return new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), cached);
        }

        int width = AndroidUtilities.dp(24);
        int height = AndroidUtilities.dp(24);
        if (resources != null) {
            try {
                Drawable orig = resources.getOriginalDrawableForDensity(resId, density, theme);
                if (orig != null) {
                    int iw = orig.getIntrinsicWidth();
                    int ih = orig.getIntrinsicHeight();
                    if (iw > 0 && ih > 0 && iw <= AndroidUtilities.dp(64) && ih <= AndroidUtilities.dp(64)) {
                        width = iw;
                        height = ih;
                    }
                }
            } catch (Throwable ignore) {
            }
        }

        Bitmap bmp = renderGlyph(codepoint, width, height, 0xFFFFFFFF);
        if (bmp == null) {
            return null;
        }
        synchronized (this) {
            cache.put(key, bmp);
        }
        return new BitmapDrawable(ApplicationLoader.applicationContext.getResources(), bmp);
    }

    @Nullable
    public Bitmap renderPreviewBitmap(int codepoint, int sizePx, int color) {
        return renderGlyph(codepoint, sizePx, sizePx, color);
    }

    @Nullable
    private Bitmap renderGlyph(int codepoint, int width, int height, int color) {
        Typeface tf = getTypeface();
        if (tf == null || width <= 0 || height <= 0) {
            return null;
        }
        try {
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
            paint.setTypeface(tf);
            paint.setColor(color);
            paint.setTextAlign(Paint.Align.CENTER);
            float glyphSize = Math.min(width, height) * 0.90f;
            paint.setTextSize(glyphSize);
            Paint.FontMetrics fm = paint.getFontMetrics();
            float x = width / 2f;
            float y = (height - (fm.ascent + fm.descent)) / 2f;
            canvas.drawText(new String(Character.toChars(codepoint)), x, y, paint);
            return bitmap;
        } catch (Throwable t) {
            FileLog.e("MaterialSymbolsRenderer: renderGlyph failed", t);
            return null;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
