package app.exteraless.appearance;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.os.Build;
import android.text.TextUtils;

import androidx.annotation.Nullable;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;

import tw.nekomimi.nekogram.NekoConfig;

/**
 * Manages custom local TTF/OTF fonts and the bundled Google Sans Flex variable font (OFL-1.1),
 * with independent configuration for Body text, Headers/Titles, and Monospace/Code.
 */
public final class CustomFontManager {

    public static final int SLOT_BODY = 0;
    public static final int SLOT_HEADER = 1;
    public static final int SLOT_MONO = 2;

    private static final String ASSET_GSF = "fonts/google_sans_flex.ttf";

    // Pref keys
    private static final String KEY_BODY_PATH = "OECustomFontBodyPath";
    private static final String KEY_BODY_NAME = "OECustomFontBodyName";
    private static final String KEY_HEADER_PATH = "OECustomFontHeaderPath";
    private static final String KEY_HEADER_NAME = "OECustomFontHeaderName";
    private static final String KEY_MONO_PATH = "OECustomFontMonoPath";
    private static final String KEY_MONO_NAME = "OECustomFontMonoName";

    private static final String KEY_GSF_BODY = "OEGoogleSansFlexBody";
    private static final String KEY_GSF_BODY_WGHT = "OEGoogleSansFlexBodyWght";
    private static final String KEY_GSF_BODY_ROND = "OEGoogleSansFlexBodyRond";
    private static final String KEY_GSF_BODY_WDTH = "OEGoogleSansFlexBodyWdth";
    private static final String KEY_GSF_BODY_OPSZ = "OEGoogleSansFlexBodyOpsz";
    private static final String KEY_GSF_BODY_SLNT = "OEGoogleSansFlexBodySlnt";
    private static final String KEY_GSF_BODY_GRAD = "OEGoogleSansFlexBodyGrad";

    private static final String KEY_GSF_HEADER = "OEGoogleSansFlexHeader";
    private static final String KEY_GSF_HEADER_WGHT = "OEGoogleSansFlexHeaderWght";
    private static final String KEY_GSF_HEADER_ROND = "OEGoogleSansFlexHeaderRond";
    private static final String KEY_GSF_HEADER_WDTH = "OEGoogleSansFlexHeaderWdth";
    private static final String KEY_GSF_HEADER_OPSZ = "OEGoogleSansFlexHeaderOpsz";
    private static final String KEY_GSF_HEADER_SLNT = "OEGoogleSansFlexHeaderSlnt";
    private static final String KEY_GSF_HEADER_GRAD = "OEGoogleSansFlexHeaderGrad";

    private static final ConcurrentHashMap<String, Typeface> CACHE = new ConcurrentHashMap<>();

    private CustomFontManager() {}

    private static SharedPreferences prefs() {
        return NekoConfig.getPreferences();
    }

    public static void clearCache() {
        CACHE.clear();
    }

    // ---- Custom font file getters/setters ----

    public static String getCustomFontPath(int slot) {
        String key = slot == SLOT_HEADER ? KEY_HEADER_PATH : slot == SLOT_MONO ? KEY_MONO_PATH : KEY_BODY_PATH;
        return prefs().getString(key, "");
    }

    public static String getCustomFontName(int slot) {
        String key = slot == SLOT_HEADER ? KEY_HEADER_NAME : slot == SLOT_MONO ? KEY_MONO_NAME : KEY_BODY_NAME;
        return prefs().getString(key, "");
    }

    public static boolean hasCustomFont(int slot) {
        String path = getCustomFontPath(slot);
        return !TextUtils.isEmpty(path) && new File(path).isFile();
    }

    public static boolean hasCustomBodyOrGsf() {
        return hasCustomFont(SLOT_BODY) || isGsfBodyEnabled();
    }

    public static boolean hasCustomHeaderOrGsf() {
        return hasCustomFont(SLOT_HEADER) || isGsfHeaderEnabled();
    }

    // ---- Google Sans Flex Body getters/setters ----

    public static boolean isGsfBodyEnabled() {
        return prefs().getBoolean(KEY_GSF_BODY, false);
    }

    public static void setGsfBodyEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_GSF_BODY, enabled).apply();
        clearCache();
    }

    public static int getGsfBodyWeight() {
        return prefs().getInt(KEY_GSF_BODY_WGHT, 400);
    }

    public static void setGsfBodyWeight(int val) {
        prefs().edit().putInt(KEY_GSF_BODY_WGHT, clamp(val, 100, 900)).apply();
        clearCache();
    }

    public static int getGsfBodyRoundness() {
        return prefs().getInt(KEY_GSF_BODY_ROND, 0);
    }

    public static void setGsfBodyRoundness(int val) {
        prefs().edit().putInt(KEY_GSF_BODY_ROND, clamp(val, 0, 100)).apply();
        clearCache();
    }

    public static int getGsfBodyWidth() {
        return prefs().getInt(KEY_GSF_BODY_WDTH, 100);
    }

    public static void setGsfBodyWidth(int val) {
        prefs().edit().putInt(KEY_GSF_BODY_WDTH, clamp(val, 50, 150)).apply();
        clearCache();
    }

    public static int getGsfBodyOpticalSize() {
        return prefs().getInt(KEY_GSF_BODY_OPSZ, 18);
    }

    public static void setGsfBodyOpticalSize(int val) {
        prefs().edit().putInt(KEY_GSF_BODY_OPSZ, clamp(val, 8, 72)).apply();
        clearCache();
    }

    public static int getGsfBodySlant() {
        return prefs().getInt(KEY_GSF_BODY_SLNT, 0);
    }

    public static void setGsfBodySlant(int val) {
        prefs().edit().putInt(KEY_GSF_BODY_SLNT, clamp(val, -10, 0)).apply();
        clearCache();
    }

    public static int getGsfBodyGrade() {
        return prefs().getInt(KEY_GSF_BODY_GRAD, 0);
    }

    public static void setGsfBodyGrade(int val) {
        prefs().edit().putInt(KEY_GSF_BODY_GRAD, clamp(val, 0, 100)).apply();
        clearCache();
    }

    // ---- Google Sans Flex Header getters/setters ----

    public static boolean isGsfHeaderEnabled() {
        return prefs().getBoolean(KEY_GSF_HEADER, false);
    }

    public static void setGsfHeaderEnabled(boolean enabled) {
        prefs().edit().putBoolean(KEY_GSF_HEADER, enabled).apply();
        clearCache();
    }

    public static int getGsfHeaderWeight() {
        return prefs().getInt(KEY_GSF_HEADER_WGHT, 600);
    }

    public static void setGsfHeaderWeight(int val) {
        prefs().edit().putInt(KEY_GSF_HEADER_WGHT, clamp(val, 100, 900)).apply();
        clearCache();
    }

    public static int getGsfHeaderRoundness() {
        return prefs().getInt(KEY_GSF_HEADER_ROND, 50);
    }

    public static void setGsfHeaderRoundness(int val) {
        prefs().edit().putInt(KEY_GSF_HEADER_ROND, clamp(val, 0, 100)).apply();
        clearCache();
    }

    public static int getGsfHeaderWidth() {
        return prefs().getInt(KEY_GSF_HEADER_WDTH, 100);
    }

    public static void setGsfHeaderWidth(int val) {
        prefs().edit().putInt(KEY_GSF_HEADER_WDTH, clamp(val, 50, 150)).apply();
        clearCache();
    }

    public static int getGsfHeaderOpticalSize() {
        return prefs().getInt(KEY_GSF_HEADER_OPSZ, 24);
    }

    public static void setGsfHeaderOpticalSize(int val) {
        prefs().edit().putInt(KEY_GSF_HEADER_OPSZ, clamp(val, 8, 72)).apply();
        clearCache();
    }

    public static int getGsfHeaderSlant() {
        return prefs().getInt(KEY_GSF_HEADER_SLNT, 0);
    }

    public static void setGsfHeaderSlant(int val) {
        prefs().edit().putInt(KEY_GSF_HEADER_SLNT, clamp(val, -10, 0)).apply();
        clearCache();
    }

    public static int getGsfHeaderGrade() {
        return prefs().getInt(KEY_GSF_HEADER_GRAD, 0);
    }

    public static void setGsfHeaderGrade(int val) {
        prefs().edit().putInt(KEY_GSF_HEADER_GRAD, clamp(val, 0, 100)).apply();
        clearCache();
    }

    // ---- Import & Reset ----

    @Nullable
    public static String importFontFile(Context context, File source, int slot) {
        if (source == null || !source.isFile()) {
            return "File not found";
        }
        String lower = source.getName().toLowerCase(Locale.US);
        if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
            return "Only .ttf and .otf font files are supported";
        }
        try {
            File dir = new File(context.getFilesDir(), "custom_fonts");
            if (!dir.exists() && !dir.mkdirs()) {
                return "Failed to create fonts directory";
            }
            String ext = lower.endsWith(".otf") ? ".otf" : ".ttf";
            String slotName = slot == SLOT_HEADER ? "header" : slot == SLOT_MONO ? "mono" : "body";
            File dest = new File(dir, slotName + ext);
            try (InputStream in = new FileInputStream(source); OutputStream out = new FileOutputStream(dest)) {
                byte[] buf = new byte[16384];
                int len;
                while ((len = in.read(buf)) > 0) {
                    out.write(buf, 0, len);
                }
            }
            // Validate font can actually be loaded by Android
            Typeface test = Typeface.createFromFile(dest);
            if (test == null) {
                dest.delete();
                return "Invalid font file";
            }
            String pathKey = slot == SLOT_HEADER ? KEY_HEADER_PATH : slot == SLOT_MONO ? KEY_MONO_PATH : KEY_BODY_PATH;
            String nameKey = slot == SLOT_HEADER ? KEY_HEADER_NAME : slot == SLOT_MONO ? KEY_MONO_NAME : KEY_BODY_NAME;
            prefs().edit()
                    .putString(pathKey, dest.getAbsolutePath())
                    .putString(nameKey, source.getName())
                    .apply();
            clearCache();
            return null;
        } catch (Throwable t) {
            FileLog.e("CustomFontManager: importFontFile failed", t);
            return t.getLocalizedMessage() != null ? t.getLocalizedMessage() : "Failed to load font";
        }
    }

    public static void clearCustomFont(int slot) {
        String path = getCustomFontPath(slot);
        if (!TextUtils.isEmpty(path)) {
            try {
                new File(path).delete();
            } catch (Throwable ignore) {}
        }
        String pathKey = slot == SLOT_HEADER ? KEY_HEADER_PATH : slot == SLOT_MONO ? KEY_MONO_PATH : KEY_BODY_PATH;
        String nameKey = slot == SLOT_HEADER ? KEY_HEADER_NAME : slot == SLOT_MONO ? KEY_MONO_NAME : KEY_BODY_NAME;
        prefs().edit().remove(pathKey).remove(nameKey).apply();
        clearCache();
    }

    public static void resetAll() {
        clearCustomFont(SLOT_BODY);
        clearCustomFont(SLOT_HEADER);
        clearCustomFont(SLOT_MONO);
        prefs().edit()
                .remove(KEY_GSF_BODY).remove(KEY_GSF_BODY_WGHT).remove(KEY_GSF_BODY_ROND)
                .remove(KEY_GSF_BODY_WDTH).remove(KEY_GSF_BODY_OPSZ).remove(KEY_GSF_BODY_SLNT).remove(KEY_GSF_BODY_GRAD)
                .remove(KEY_GSF_HEADER).remove(KEY_GSF_HEADER_WGHT).remove(KEY_GSF_HEADER_ROND)
                .remove(KEY_GSF_HEADER_WDTH).remove(KEY_GSF_HEADER_OPSZ).remove(KEY_GSF_HEADER_SLNT).remove(KEY_GSF_HEADER_GRAD)
                .apply();
        clearCache();
    }

    // ---- Typeface Resolution ----

    @Nullable
    public static Typeface resolveBodyTypeface(String assetPath) {
        if (assetPath == null) {
            return null;
        }
        if (AndroidUtilities.TYPEFACE_ROBOTO_MONO.equals(assetPath)) {
            if (hasCustomFont(SLOT_MONO)) {
                return loadCustomFile(getCustomFontPath(SLOT_MONO), 400, false);
            }
            return null;
        }

        boolean isBodyFont = AndroidUtilities.TYPEFACE_ROBOTO_REGULAR.equals(assetPath)
                || AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM.equals(assetPath)
                || AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM_ITALIC.equals(assetPath)
                || AndroidUtilities.TYPEFACE_RITALIC.equals(assetPath)
                || AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD.equals(assetPath)
                || AndroidUtilities.TYPEFACE_RCONDENSED_BOLD.equals(assetPath);
        if (!isBodyFont) {
            return null;
        }

        int weightDelta = 0;
        boolean italic = false;
        int widthOverride = -1;

        if (AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM.equals(assetPath)) {
            weightDelta = 150;
        } else if (AndroidUtilities.TYPEFACE_ROBOTO_MEDIUM_ITALIC.equals(assetPath)) {
            weightDelta = 150;
            italic = true;
        } else if (AndroidUtilities.TYPEFACE_RITALIC.equals(assetPath)) {
            italic = true;
        } else if (AndroidUtilities.TYPEFACE_ROBOTO_EXTRA_BOLD.equals(assetPath)) {
            weightDelta = 300;
        } else if (AndroidUtilities.TYPEFACE_RCONDENSED_BOLD.equals(assetPath)) {
            weightDelta = 200;
            widthOverride = 85;
        }

        if (hasCustomFont(SLOT_BODY)) {
            return loadCustomFile(getCustomFontPath(SLOT_BODY), clamp(400 + weightDelta, 100, 900), italic);
        }

        if (isGsfBodyEnabled()) {
            int wght = clamp(getGsfBodyWeight() + weightDelta, 100, 1000);
            int rond = getGsfBodyRoundness();
            int wdth = widthOverride > 0 ? widthOverride : getGsfBodyWidth();
            int opsz = getGsfBodyOpticalSize();
            int slnt = italic ? -10 : getGsfBodySlant();
            return buildGoogleSansFlex(wght, rond, getGsfBodyGrade(), wdth, opsz, slnt);
        }

        return null;
    }

    @Nullable
    public static Typeface resolveHeaderTypeface() {
        if (hasCustomFont(SLOT_HEADER)) {
            return loadCustomFile(getCustomFontPath(SLOT_HEADER), 600, false);
        }
        if (isGsfHeaderEnabled()) {
            return buildGoogleSansFlex(
                    getGsfHeaderWeight(),
                    getGsfHeaderRoundness(),
                    getGsfHeaderGrade(),
                    getGsfHeaderWidth(),
                    getGsfHeaderOpticalSize(),
                    getGsfHeaderSlant()
            );
        }
        return null;
    }

    @Nullable
    private static Typeface loadCustomFile(String path, int weight, boolean italic) {
        String key = "file|" + path + "|" + weight + "|" + (italic ? 1 : 0);
        Typeface cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            File f = new File(path);
            if (!f.isFile()) {
                return null;
            }
            Typeface base;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                base = new Typeface.Builder(f)
                        .setWeight(weight)
                        .setItalic(italic)
                        .build();
            } else {
                base = Typeface.createFromFile(f);
            }
            if (base != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && (weight >= 550 || italic)) {
                base = Typeface.create(base, weight, italic);
            } else if (base != null && (weight >= 550 || italic)) {
                int style = (weight >= 550 ? Typeface.BOLD : 0) | (italic ? Typeface.ITALIC : 0);
                base = Typeface.create(base, style);
            }
            if (base != null) {
                CACHE.put(key, base);
            }
            return base;
        } catch (Throwable t) {
            FileLog.e("CustomFontManager: loadCustomFile failed for " + path, t);
            return null;
        }
    }

    @Nullable
    public static Typeface buildGoogleSansFlex(int wght, int rond, int grad, int wdth, int opsz, int slnt) {
        String key = "gsf|" + wght + "|" + rond + "|" + grad + "|" + wdth + "|" + opsz + "|" + slnt;
        Typeface cached = CACHE.get(key);
        if (cached != null) {
            return cached;
        }
        try {
            Typeface tf;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                String variation = String.format(
                        Locale.US,
                        "'wght' %d, 'ROND' %d, 'GRAD' %d, 'wdth' %d, 'opsz' %d, 'slnt' %d",
                        clamp(wght, 1, 1000),
                        clamp(rond, 0, 100),
                        clamp(grad, 0, 100),
                        clamp(wdth, 25, 151),
                        clamp(opsz, 6, 144),
                        clamp(slnt, -10, 0)
                );
                tf = new Typeface.Builder(ApplicationLoader.applicationContext.getAssets(), ASSET_GSF)
                        .setFontVariationSettings(variation)
                        .build();
            } else {
                tf = Typeface.createFromAsset(ApplicationLoader.applicationContext.getAssets(), ASSET_GSF);
            }
            if (tf != null) {
                CACHE.put(key, tf);
            }
            return tf;
        } catch (Throwable t) {
            FileLog.e("CustomFontManager: buildGoogleSansFlex failed", t);
            return null;
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
