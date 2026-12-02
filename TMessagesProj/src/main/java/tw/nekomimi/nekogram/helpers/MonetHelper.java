package tw.nekomimi.nekogram.helpers;

import static org.telegram.ui.Components.Switch.SWITCH_STYLE_EXPRESSIVE;
import static org.telegram.ui.Components.Switch.SWITCH_STYLE_MD3;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.res.Configuration;
import android.graphics.Color;
import android.os.Build;
import android.util.SparseIntArray;

import androidx.annotation.RequiresApi;
import androidx.core.graphics.ColorUtils;

import com.exteragram.messenger.utils.ui.MonetUtils;
import com.google.android.material.color.utilities.Blend;
import com.google.android.material.color.utilities.DynamicScheme;
import com.google.android.material.color.utilities.Hct;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import app.exteraless.appearance.AppearanceConfig;
import xyz.nextalone.nagram.NaConfig;

@RequiresApi(api = Build.VERSION_CODES.S)
public class MonetHelper {
    private static final float DARK_NAME_SOFTEN_RATIO = 0.22f;
    private static final HashMap<String, Integer> ids = new HashMap<>() {{
        put("a1_0", android.R.color.system_accent1_0);
        put("a1_10", android.R.color.system_accent1_10);
        put("a1_50", android.R.color.system_accent1_50);
        put("a1_100", android.R.color.system_accent1_100);
        put("a1_200", android.R.color.system_accent1_200);
        put("a1_300", android.R.color.system_accent1_300);
        put("a1_400", android.R.color.system_accent1_400);
        put("a1_500", android.R.color.system_accent1_500);
        put("a1_600", android.R.color.system_accent1_600);
        put("a1_700", android.R.color.system_accent1_700);
        put("a1_800", android.R.color.system_accent1_800);
        put("a1_900", android.R.color.system_accent1_900);
        put("a1_1000", android.R.color.system_accent1_1000);
        put("a2_0", android.R.color.system_accent2_0);
        put("a2_10", android.R.color.system_accent2_10);
        put("a2_50", android.R.color.system_accent2_50);
        put("a2_100", android.R.color.system_accent2_100);
        put("a2_200", android.R.color.system_accent2_200);
        put("a2_300", android.R.color.system_accent2_300);
        put("a2_400", android.R.color.system_accent2_400);
        put("a2_500", android.R.color.system_accent2_500);
        put("a2_600", android.R.color.system_accent2_600);
        put("a2_700", android.R.color.system_accent2_700);
        put("a2_800", android.R.color.system_accent2_800);
        put("a2_900", android.R.color.system_accent2_900);
        put("a2_1000", android.R.color.system_accent2_1000);
        put("a3_0", android.R.color.system_accent3_0);
        put("a3_10", android.R.color.system_accent3_10);
        put("a3_50", android.R.color.system_accent3_50);
        put("a3_100", android.R.color.system_accent3_100);
        put("a3_200", android.R.color.system_accent3_200);
        put("a3_300", android.R.color.system_accent3_300);
        put("a3_400", android.R.color.system_accent3_400);
        put("a3_500", android.R.color.system_accent3_500);
        put("a3_600", android.R.color.system_accent3_600);
        put("a3_700", android.R.color.system_accent3_700);
        put("a3_800", android.R.color.system_accent3_800);
        put("a3_900", android.R.color.system_accent3_900);
        put("a3_1000", android.R.color.system_accent3_1000);
        put("n1_0", android.R.color.system_neutral1_0);
        put("n1_10", android.R.color.system_neutral1_10);
        put("n1_50", android.R.color.system_neutral1_50);
        put("n1_100", android.R.color.system_neutral1_100);
        put("n1_200", android.R.color.system_neutral1_200);
        put("n1_300", android.R.color.system_neutral1_300);
        put("n1_400", android.R.color.system_neutral1_400);
        put("n1_500", android.R.color.system_neutral1_500);
        put("n1_600", android.R.color.system_neutral1_600);
        put("n1_700", android.R.color.system_neutral1_700);
        put("n1_800", android.R.color.system_neutral1_800);
        put("n1_900", android.R.color.system_neutral1_900);
        put("n1_1000", android.R.color.system_neutral1_1000);
        put("n2_0", android.R.color.system_neutral2_0);
        put("n2_10", android.R.color.system_neutral2_10);
        put("n2_50", android.R.color.system_neutral2_50);
        put("n2_100", android.R.color.system_neutral2_100);
        put("n2_200", android.R.color.system_neutral2_200);
        put("n2_300", android.R.color.system_neutral2_300);
        put("n2_400", android.R.color.system_neutral2_400);
        put("n2_500", android.R.color.system_neutral2_500);
        put("n2_600", android.R.color.system_neutral2_600);
        put("n2_700", android.R.color.system_neutral2_700);
        put("n2_800", android.R.color.system_neutral2_800);
        put("n2_900", android.R.color.system_neutral2_900);
        put("n2_1000", android.R.color.system_neutral2_1000);
        put("monetRedLight", R.color.monetRedLight);
        put("monetRedDark", R.color.monetRedDark);
        put("monetRedCall", R.color.monetRedCall);
        put("monetGreenCall", R.color.monetGreenCall);
    }};

    private static final HashMap<String, Integer> avatarBaseColors = new HashMap<>() {{
        put("monetAvatarRed", 0xffFF845E);
        put("monetAvatarOrange", 0xffFEBB5B);
        put("monetAvatarViolet", 0xffB694F9);
        put("monetAvatarGreen", 0xff9AD164);
        put("monetAvatarCyan", 0xff5BCBE3);
        put("monetAvatarBlue", 0xff5CAFFA);
        put("monetAvatarPink", 0xffFF8AAC);
        put("monetAvatarNameRed", 0xffCC5049);
        put("monetAvatarNameOrange", 0xffD67722);
        put("monetAvatarNameViolet", 0xff955CDB);
        put("monetAvatarNameGreen", 0xff40A920);
        put("monetAvatarNameCyan", 0xff309EBA);
        put("monetAvatarNameBlue", 0xff368AD1);
        put("monetAvatarNamePink", 0xffC7508B);
        put("monetAvatarNameDarkRed", 0xffCC5049);
        put("monetAvatarNameDarkOrange", 0xffD67722);
        put("monetAvatarNameDarkViolet", 0xff955CDB);
        put("monetAvatarNameDarkGreen", 0xff40A920);
        put("monetAvatarNameDarkCyan", 0xff309EBA);
        put("monetAvatarNameDarkBlue", 0xff368AD1);
        put("monetAvatarNameDarkPink", 0xffC7508B);
    }};

    private static final Set<String> LINK_TEXT_KEYS = new HashSet<>(Arrays.asList(
            "chat_messageLinkIn",
            "chat_messageLinkOut",
            "chat_inViaBotNameText",
            "chat_outViaBotNameText",
            "windowBackgroundWhiteLinkText",
            "dialogTextLink"
    ));
    private static final double NEUTRAL_ACCENT_CHROMA_THRESHOLD = 8.0;
    private static final double FALLBACK_LINK_HUE = 250.0;
    private static final double FALLBACK_LINK_CHROMA = 70.0;
    private static final double MIN_LINK_CONTRAST = 4.5;

    private static final HashMap<String, Integer> materialColors = new HashMap<>() {{
        put("mBlack", 0xff000000);
        put("mWhite", 0xffffffff);
        put("mRed200", 0xffef9a9a);
        put("mRed500", 0xfff44336);
        put("mRed800", 0xffc62828);
        put("mGreen200", 0xffa5d6a7);
        put("mGreen500", 0xff4caf50);
        put("mGreen800", 0xff2e7d32);
    }};

    private static final HashMap<String, Integer> constantColors = new HashMap<>() {{
        put("white", 0xffffffff);
        put("black", 0xff000000);
        put("transparent", 0x00000000);
        put("error_light", 0xffb3261e);
        put("on_error_light", 0xffffffff);
        put("error_container_light", 0xfff9dedc);
        put("on_error_container_light", 0xff410e0b);
        put("error_dark", 0xfff2b8b5);
        put("on_error_dark", 0xff601410);
        put("error_container_dark", 0xff8c1d18);
        put("on_error_container_dark", 0xfff9dedc);
    }};

    private static final HashMap<String, Integer> paletteSeeds = new HashMap<>() {{
        put("blue", 0xff0000ff);
        put("red", 0xffff0000);
        put("green", 0xff00ff00);
        put("orange", 0xffffaa00);
        put("violet", 0xffeb00ff);
        put("pink", 0xffff32ac);
        put("cyan", 0xff14aaac);
    }};

    private static final HashMap<String, String> tonalPalettes = new HashMap<>() {{
        put("primary", "a1");
        put("secondary", "a2");
        put("tertiary", "a3");
        put("neutral", "n1");
        put("neutral_variant", "n2");
    }};

    private static final HashMap<Integer, Integer> toneToShade = new HashMap<>() {{
        put(100, 0);
        put(99, 10);
        put(95, 50);
        put(90, 100);
        put(80, 200);
        put(70, 300);
        put(60, 400);
        put(50, 500);
        put(40, 600);
        put(30, 700);
        put(20, 800);
        put(10, 900);
        put(0, 1000);
    }};

    private static final HashMap<String, String> lightRoles = new HashMap<>() {{
        put("primary", "a1:40");
        put("on_primary", "a1:100");
        put("primary_container", "a1:90");
        put("on_primary_container", "a1:10");
        put("inverse_primary", "a1:80");
        put("surface_tint", "a1:40");
        put("secondary", "a2:40");
        put("on_secondary", "a2:100");
        put("secondary_container", "a2:90");
        put("on_secondary_container", "a2:10");
        put("tertiary", "a3:40");
        put("on_tertiary", "a3:100");
        put("tertiary_container", "a3:90");
        put("on_tertiary_container", "a3:10");
        put("background", "n1:98");
        put("on_background", "n1:10");
        put("surface", "n1:98");
        put("on_surface", "n1:10");
        put("surface_variant", "n2:90");
        put("on_surface_variant", "n2:30");
        put("inverse_surface", "n1:20");
        put("inverse_on_surface", "n1:95");
        put("outline", "n2:50");
        put("outline_variant", "n2:80");
        put("scrim", "n1:0");
        put("shadow", "n1:0");
        put("surface_bright", "n1:98");
        put("surface_dim", "n1:87");
        put("surface_container", "n1:94");
        put("surface_container_high", "n1:92");
        put("surface_container_highest", "n1:90");
        put("surface_container_low", "n1:96");
        put("surface_container_lowest", "n1:100");
    }};

    private static final HashMap<String, String> darkRoles = new HashMap<>() {{
        put("primary", "a1:80");
        put("on_primary", "a1:20");
        put("primary_container", "a1:30");
        put("on_primary_container", "a1:90");
        put("inverse_primary", "a1:40");
        put("surface_tint", "a1:80");
        put("secondary", "a2:80");
        put("on_secondary", "a2:20");
        put("secondary_container", "a2:30");
        put("on_secondary_container", "a2:90");
        put("tertiary", "a3:80");
        put("on_tertiary", "a3:20");
        put("tertiary_container", "a3:30");
        put("on_tertiary_container", "a3:90");
        put("background", "n1:6");
        put("on_background", "n1:90");
        put("surface", "n1:6");
        put("on_surface", "n1:90");
        put("surface_variant", "n2:30");
        put("on_surface_variant", "n2:80");
        put("inverse_surface", "n1:90");
        put("inverse_on_surface", "n1:20");
        put("outline", "n2:60");
        put("outline_variant", "n2:30");
        put("scrim", "n2:0");
        put("shadow", "n2:0");
        put("surface_bright", "n1:24");
        put("surface_dim", "n1:6");
        put("surface_container", "n1:12");
        put("surface_container_high", "n1:17");
        put("surface_container_highest", "n1:22");
        put("surface_container_low", "n1:10");
        put("surface_container_lowest", "n1:4");
    }};

    private static final HashMap<String, String> fixedRoles = new HashMap<>() {{
        put("primary_fixed", "a1:90");
        put("primary_fixed_dim", "a1:80");
        put("on_primary_fixed_dim", "a1:30");
        put("on_primary_fixed", "a1:10");
        put("on_primary_fixed_variant", "a1:30");
        put("secondary_fixed", "a2:90");
        put("secondary_fixed_dim", "a2:80");
        put("on_secondary_fixed_dim", "a2:30");
        put("on_secondary_fixed", "a2:10");
        put("on_secondary_fixed_variant", "a2:30");
        put("tertiary_fixed", "a3:90");
        put("tertiary_fixed_dim", "a3:80");
        put("on_tertiary_fixed_dim", "a3:30");
        put("on_tertiary_fixed", "a3:10");
        put("on_tertiary_fixed_variant", "a3:30");
    }};

    private static final Pattern MODIFIER_PATTERN = Pattern.compile("^([^(]+)\\(([^)]+)\\)?$");
    private static final HashMap<String, Integer> tokenCache = new HashMap<>();
    private static final Object schemeLock = new Object();
    private static int cachedSchemeStyle = Integer.MIN_VALUE;
    private static int cachedSchemeSeed = 0;
    private static DynamicScheme cachedLightScheme;
    private static DynamicScheme cachedDarkScheme;
    private static int lastMonetColor = 0;

    public static int getColor(String color) {
        Integer resolved = getColorOrNull(color);
        if (resolved == null) {
            if (color != null && !color.isEmpty() && !isSignedNumber(color.trim()) && color.trim().charAt(0) != '#') {
                FileLog.e("Error loading color " + color);
            }
            return 0;
        }
        return resolved;
    }

    public static Integer getColorOrNull(String color) {
        return getColorOrNull(color, null);
    }

    public static Integer getColorOrNull(String color, String key) {
        try {
            String rawColor = color == null ? "" : color.trim();
            if (rawColor.isEmpty()) {
                return null;
            }
            char first = rawColor.charAt(0);
            if (first == '#' || isSignedNumber(rawColor)) {
                return null;
            }

            if (isDirectMonetUtilsToken(rawColor)
                    && AppearanceConfig.monetPaletteStyle() == AppearanceConfig.MONET_PALETTE_FOLLOW_THEME
                    && AppearanceConfig.monetContrastLevel() == AppearanceConfig.MONET_CONTRAST_STANDARD) {
                Integer direct = MonetUtils.getColorOrNull(rawColor);
                return direct != null ? applyLinkChromaticFallback(key, rawColor, direct) : null;
            }

            int saturation = 100;
            int lightness = 100;
            int alpha = 100;

            Matcher matcher = MODIFIER_PATTERN.matcher(rawColor);
            if (matcher.find()) {
                String base = matcher.group(1);
                String params = matcher.group(2);
                if (base == null || params == null) {
                    return null;
                }
                rawColor = base.trim();
                for (String param : params.split(",")) {
                    String[] parts = param.split("=");
                    if (parts.length != 2) {
                        continue;
                    }
                    int parsed;
                    try {
                        parsed = Integer.parseInt(parts[1].trim());
                    } catch (NumberFormatException ignore) {
                        continue;
                    }
                    switch (parts[0].trim()) {
                        case "s":
                            saturation = parsed;
                            break;
                        case "l":
                            lightness = parsed;
                            break;
                        case "a":
                            alpha = parsed;
                            break;
                    }
                }
            }

            Integer resolved = resolveToken(rawColor);
            if (resolved == null) {
                return null;
            }

            int value = resolved;
            if (saturation != 100) {
                float sRatio = Math.max(0f, Math.min(1f, saturation / 100f));
                value = ColorUtils.blendARGB(0xffffffff, value, sRatio);
            }
            if (lightness != 100) {
                float lRatio = Math.max(0f, Math.min(1f, lightness / 100f));
                value = ColorUtils.blendARGB(0xff000000, value, lRatio);
            }
            if (alpha != 100) {
                int clampedAlpha = Math.max(0, Math.min(100, alpha));
                value = ColorUtils.setAlphaComponent(value, Math.round(clampedAlpha * 2.55f));
            }
            return applyLinkChromaticFallback(key, rawColor, value);
        } catch (Exception e) {
            FileLog.e("Error loading color " + color, e);
            return null;
        }
    }

    public static void invalidateCache() {
        clearCachesOnly();
        MonetUtils.invalidateCache();
    }

    public static void clearCachesOnly() {
        synchronized (tokenCache) {
            tokenCache.clear();
        }
        synchronized (schemeLock) {
            cachedSchemeStyle = Integer.MIN_VALUE;
            cachedSchemeSeed = 0;
            cachedLightScheme = null;
            cachedDarkScheme = null;
        }
        invalidateRoleTrust();
        lastMonetColor = 0;
    }

    private static boolean isCurrentThemeDarkSafe() {
        Theme.ThemeInfo active = Theme.getActiveTheme();
        if (active != null) {
            return active.isDark();
        }
        Context context = ApplicationLoader.applicationContext;
        return context != null && (context.getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES;
    }

    private static boolean isSignedNumber(String s) {
        int start = (s.charAt(0) == '-') ? 1 : 0;
        if (start >= s.length()) {
            return false;
        }
        int end = s.length();
        char last = s.charAt(end - 1);
        if ((last == 'h' || last == '!') && end - start > 1) {
            end--;
        }
        for (int i = start; i < end; i++) {
            if (!Character.isDigit(s.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    private static boolean isDirectMonetUtilsToken(String raw) {
        if (!MonetUtils.isSupported()) {
            return false;
        }
        int paren = raw.indexOf('(');
        String head = (paren > 0 ? raw.substring(0, paren) : raw).trim();
        return head.startsWith("a1_") || head.startsWith("a2_") || head.startsWith("a3_")
                || head.startsWith("n1_") || head.startsWith("n2_")
                || "mBlack".equals(head) || "mWhite".equals(head)
                || "black".equals(head) || "white".equals(head)
                || head.startsWith("mRed") || head.startsWith("mGreen");
    }

    public static int getSystemMonetSeed() {
        Context context = ApplicationLoader.applicationContext;
        if (context != null) {
            try {
                int sys500 = context.getColor(android.R.color.system_accent1_500);
                if ((sys500 & 0xffffff) != 0 && !isStaticBaselineFrameworkRole(sys500)) {
                    return sys500 | 0xff000000;
                }
            } catch (Throwable ignore) {
            }
            Integer wpSeed = getWallpaperPrimarySeed(context);
            if (wpSeed != null && (wpSeed & 0xffffff) != 0) {
                return wpSeed | 0xff000000;
            }
            try {
                int sys600 = context.getColor(android.R.color.system_accent1_600);
                if ((sys600 & 0xffffff) != 0) {
                    return sys600 | 0xff000000;
                }
            } catch (Throwable ignore) {
            }
        }
        return 0xff4285f4;
    }

    private static double cachedSchemeContrast = Double.NaN;

    private static DynamicScheme getOrCreateDynamicScheme(int paletteStyle, boolean dark) {
        int seed = getSystemMonetSeed();
        double contrast = AppearanceConfig.monetContrastLevelDouble();
        synchronized (schemeLock) {
            if (cachedSchemeStyle != paletteStyle || cachedSchemeSeed != seed || cachedSchemeContrast != contrast) {
                cachedSchemeStyle = paletteStyle;
                cachedSchemeSeed = seed;
                cachedSchemeContrast = contrast;
                cachedLightScheme = null;
                cachedDarkScheme = null;
            }
            if (dark) {
                if (cachedDarkScheme == null) {
                    cachedDarkScheme = AppearanceConfig.createDynamicScheme(paletteStyle, Hct.fromInt(seed), true, contrast);
                }
                return cachedDarkScheme;
            } else {
                if (cachedLightScheme == null) {
                    cachedLightScheme = AppearanceConfig.createDynamicScheme(paletteStyle, Hct.fromInt(seed), false, contrast);
                }
                return cachedLightScheme;
            }
        }
    }

    public static Integer resolvePaletteColor(String token, int paletteStyle) {
        if (token == null || token.isEmpty()) {
            return null;
        }
        int effectiveStyle = paletteStyle;
        if (effectiveStyle == AppearanceConfig.MONET_PALETTE_FOLLOW_THEME) {
            if (AppearanceConfig.monetContrastLevel() == AppearanceConfig.MONET_CONTRAST_STANDARD) {
                return null;
            }
            effectiveStyle = AppearanceConfig.MONET_PALETTE_TONAL_SPOT;
        }
        boolean dark;
        if (token.endsWith("_light")) {
            dark = false;
        } else if (token.endsWith("_dark")) {
            dark = true;
        } else {
            dark = isCurrentThemeDarkSafe();
        }
        DynamicScheme scheme = getOrCreateDynamicScheme(effectiveStyle, dark);
        if (scheme == null) {
            return null;
        }
        boolean isAmoled = dark && AppearanceConfig.isCurrentThemeAmoled();
        return AppearanceConfig.resolveSchemeToken(scheme, token, isAmoled);
    }

    public static Integer resolveFallbackShade(String shadeKey) {
        if (shadeKey == null || shadeKey.isEmpty()) {
            return null;
        }
        int idx = shadeKey.indexOf('_');
        if (idx <= 0 || idx >= shadeKey.length() - 1) {
            return null;
        }
        String palette = shadeKey.substring(0, idx);
        int shade;
        try {
            shade = Integer.parseInt(shadeKey.substring(idx + 1));
        } catch (NumberFormatException ignore) {
            return null;
        }
        for (HashMap.Entry<Integer, Integer> entry : toneToShade.entrySet()) {
            if (entry.getValue() == shade) {
                return resolveRoleTone(palette + ":" + entry.getKey());
            }
        }
        return null;
    }

    private static Integer resolveToken(String token) {
        int paletteStyle = AppearanceConfig.monetPaletteStyle();
        int contrastLevel = AppearanceConfig.monetContrastLevel();
        boolean dark = isCurrentThemeDarkSafe();
        boolean amoled = dark && AppearanceConfig.isCurrentThemeAmoled();
        String cacheKey = paletteStyle + ":" + contrastLevel + (dark ? ":d" : ":l") + (amoled ? "a:" : ":") + token;
        synchronized (tokenCache) {
            Integer cached = tokenCache.get(cacheKey);
            if (cached != null) {
                return cached;
            }
        }
        Integer resolved = computeToken(token, paletteStyle);
        if (resolved != null) {
            synchronized (tokenCache) {
                tokenCache.put(cacheKey, resolved);
            }
        }
        return resolved;
    }

    private static Integer computeToken(String token, int paletteStyle) {
        Integer constant = constantColors.get(token);
        if (constant != null) {
            return constant;
        }

        if (paletteStyle != AppearanceConfig.MONET_PALETTE_FOLLOW_THEME
                || AppearanceConfig.monetContrastLevel() != AppearanceConfig.MONET_CONTRAST_STANDARD) {
            Integer schemeColor = resolvePaletteColor(token, paletteStyle);
            if (schemeColor != null) {
                return schemeColor;
            }
        }

        Integer id = ids.get(token);
        if (id != null) {
            int c = ApplicationLoader.applicationContext.getColor(id);
            if (isStaticBaselineFrameworkRole(c) && (token.startsWith("a1_") || token.startsWith("a2_")
                    || token.startsWith("a3_") || token.startsWith("n1_") || token.startsWith("n2_"))) {
                Integer wpFallback = resolveFallbackShade(token);
                if (wpFallback != null) {
                    return wpFallback;
                }
            }
            return c;
        }

        Integer avatarBaseColor = avatarBaseColors.get(token);
        if (avatarBaseColor != null) {
            int harmonizedColor = getHarmonizedAvatarColor(avatarBaseColor);
            if (token.startsWith("monetAvatarNameDark")) {
                return softenColorForDarkText(harmonizedColor);
            }
            return harmonizedColor;
        }

        Integer materialColor = materialColors.get(token);
        if (materialColor != null) {
            if (token.startsWith("mRed") || token.startsWith("mGreen")) {
                return harmonizeColor(materialColor);
            }
            return materialColor;
        }

        Integer role = resolveRole(token);
        if (role != null) {
            return role;
        }

        int lastUnderscore = token.lastIndexOf('_');
        if (lastUnderscore <= 0 || lastUnderscore >= token.length() - 1) {
            return null;
        }
        String prefix = token.substring(0, lastUnderscore);
        String suffix = token.substring(lastUnderscore + 1);
        if (!isDigitsOnly(suffix)) {
            return null;
        }
        int number = Integer.parseInt(suffix);

        String tonalPalette = tonalPalettes.get(prefix);
        if (tonalPalette != null) {
            Integer shade = toneToShade.get(number);
            if (shade == null) {
                return null;
            }
            Integer shadeId = ids.get(tonalPalette + "_" + shade);
            if (shadeId == null) {
                return null;
            }
            return ApplicationLoader.applicationContext.getColor(shadeId);
        }

        Integer seed = paletteSeeds.get(prefix);
        if (seed != null && number >= 0 && number <= 100) {
            return getCustomPaletteColor(seed, number);
        }

        Integer base = resolveToken(prefix);
        if (base != null) {
            return darkenByPercent(base, number);
        }
        return null;
    }

    private static Integer resolveRole(String token) {
        String mode;
        if (token.endsWith("_light")) {
            mode = "light";
        } else if (token.endsWith("_dark")) {
            mode = "dark";
        } else {
            String fixed = fixedRoles.get(token);
            if (fixed != null) {
                return resolveRoleTone(fixed);
            }
            mode = isCurrentThemeDarkSafe() ? "dark" : "light";
        }

        String role = token.endsWith("_" + mode)
                ? token.substring(0, token.length() - mode.length() - 1)
                : token;
        String tone = "light".equals(mode) ? lightRoles.get(role) : darkRoles.get(role);
        if (tone == null) {
            return null;
        }

        Integer framework = resolveFrameworkRole(role, mode);
        if (framework != null) {
            return framework;
        }
        return resolveRoleTone(tone);
    }

    private static final int BASELINE_PURPLE_80 = 0xffd0bcff;
    private static final int BASELINE_PURPLE_40 = 0xff6750a4;
    private static final int BASELINE_DARK_SURFACE = 0xff141218;
    private static final int BASELINE_LIGHT_SURFACE = 0xfffef7ff;
    private static final int BASELINE_DARK_CONTAINER = 0xff4a4458;

    private static Boolean wallpaperPurpleCached;

    private static boolean isWallpaperGenuinelyPurple(Context context) {
        Boolean cached = wallpaperPurpleCached;
        if (cached != null) {
            return cached;
        }
        boolean purple = false;
        Integer wpSeed = getWallpaperPrimarySeed(context);
        if (wpSeed != null) {
            try {
                Hct wpHct = Hct.fromInt(wpSeed);
                purple = wpHct.getHue() >= 255d && wpHct.getHue() <= 330d && wpHct.getChroma() >= 8d;
            } catch (Throwable ignore) {
            }
        }
        wallpaperPurpleCached = purple;
        return purple;
    }

    public static boolean isStaticBaselineFrameworkRole(int color) {
        Context context = ApplicationLoader.applicationContext;
        if (context != null && isWallpaperGenuinelyPurple(context)) {
            return false;
        }
        int rgb = color & 0xffffff;
        if (rgb == (BASELINE_PURPLE_80 & 0xffffff)
                || rgb == (BASELINE_PURPLE_40 & 0xffffff)
                || rgb == (BASELINE_DARK_SURFACE & 0xffffff)
                || rgb == (BASELINE_LIGHT_SURFACE & 0xffffff)
                || rgb == (BASELINE_DARK_CONTAINER & 0xffffff)) {
            return true;
        }
        try {
            Hct hct = Hct.fromInt(color);
            double hue = hct.getHue();
            double chroma = hct.getChroma();
            if (hue >= 265d && hue <= 318d && chroma >= 3d) {
                if (context != null) {
                    int sys200 = context.getColor(android.R.color.system_accent1_200) & 0xffffff;
                    int sys600 = context.getColor(android.R.color.system_accent1_600) & 0xffffff;
                    if (sys200 == (BASELINE_PURPLE_80 & 0xffffff) || sys600 == (BASELINE_PURPLE_40 & 0xffffff)) {
                        return true;
                    }
                }
            }
        } catch (Throwable ignore) {
        }
        return false;
    }

    public static Integer getWallpaperPrimarySeed(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            return null;
        }
        try {
            WallpaperManager wm = WallpaperManager.getInstance(context);
            if (wm == null) {
                return null;
            }
            WallpaperColors wc = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if (wc == null) {
                wc = wm.getWallpaperColors(WallpaperManager.FLAG_LOCK);
            }
            if (wc != null && wc.getPrimaryColor() != null) {
                int argb = wc.getPrimaryColor().toArgb();
                if ((argb & 0xffffff) != 0) {
                    return argb | 0xff000000;
                }
            }
        } catch (Throwable ignore) {
        }
        return null;
    }

    private static Boolean frameworkRolesTrusted;

    private static final String[][] ROLE_PROBES = {
            {"primary", "dark"},
            {"surface", "dark"},
            {"primary", "light"},
            {"surface", "light"},
    };

    private static final int ROLE_PROBE_TOLERANCE = 24;

    private static boolean frameworkRolesMatchPalettes() {
        Boolean cached = frameworkRolesTrusted;
        if (cached != null) {
            return cached;
        }

        // OEM / Nothing OS static framework roles check:
        // When dynamic colors are active, framework roles must not be overridden by
        // OEM hardcoded static baseline Purple80 (0xFFD0BCFF), Purple40 (0xFF6750A4), or surface (#141218).
        Integer probePrimaryDark = readFrameworkRole("primary", "dark");
        Integer probeSurfaceDark = readFrameworkRole("surface", "dark");
        Integer probePrimaryLight = readFrameworkRole("primary", "light");
        Integer probeSurfaceLight = readFrameworkRole("surface", "light");
        if ((probePrimaryDark != null && isStaticBaselineFrameworkRole(probePrimaryDark))
                || (probeSurfaceDark != null && isStaticBaselineFrameworkRole(probeSurfaceDark))
                || (probePrimaryLight != null && isStaticBaselineFrameworkRole(probePrimaryLight))
                || (probeSurfaceLight != null && isStaticBaselineFrameworkRole(probeSurfaceLight))) {
            frameworkRolesTrusted = false;
            return false;
        }

        boolean trusted = true;
        int checked = 0;
        for (String[] probe : ROLE_PROBES) {
            String descriptor = "light".equals(probe[1])
                    ? lightRoles.get(probe[0]) : darkRoles.get(probe[0]);
            if (descriptor == null) {
                continue;
            }
            Integer framework = readFrameworkRole(probe[0], probe[1]);
            Integer computed = resolveRoleTone(descriptor);
            if (framework == null || computed == null) {
                continue;
            }
            checked++;
            if (channelDistance(framework, computed) > ROLE_PROBE_TOLERANCE) {
                trusted = false;
                break;
            }
        }
        if (checked == 0) {
            trusted = false;
        }
        frameworkRolesTrusted = trusted;
        return trusted;
    }

    private static int channelDistance(int a, int b) {
        return Math.max(Math.max(
                Math.abs(android.graphics.Color.red(a) - android.graphics.Color.red(b)),
                Math.abs(android.graphics.Color.green(a) - android.graphics.Color.green(b))),
                Math.abs(android.graphics.Color.blue(a) - android.graphics.Color.blue(b)));
    }

    private static void invalidateRoleTrust() {
        frameworkRolesTrusted = null;
        wallpaperPurpleCached = null;
    }

    private static Integer resolveFrameworkRole(String role, String mode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return null;
        }
        if (!frameworkRolesMatchPalettes()) {
            return null;
        }
        Integer color = readFrameworkRole(role, mode);
        if (color != null && isStaticBaselineFrameworkRole(color)) {
            return null;
        }
        return color;
    }

    private static Integer readFrameworkRole(String role, String mode) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            return null;
        }
        try {
            Context context = ApplicationLoader.applicationContext;
            if (context == null) {
                return null;
            }
            int id = context.getResources().getIdentifier(
                    "system_" + role + "_" + mode, "color", "android");
            if (id == 0) {
                return null;
            }
            return context.getColor(id);
        } catch (Exception ignore) {
            return null;
        }
    }

    private static Integer resolveRoleTone(String descriptor) {
        int separator = descriptor.indexOf(':');
        String palette = descriptor.substring(0, separator);
        int tone = Integer.parseInt(descriptor.substring(separator + 1));

        Context context = ApplicationLoader.applicationContext;
        if (context == null) {
            return null;
        }

        Integer shade = toneToShade.get(tone);
        if (shade != null) {
            Integer shadeId = ids.get(palette + "_" + shade);
            if (shadeId != null) {
                try {
                    int c = context.getColor(shadeId);
                    if (!isStaticBaselineFrameworkRole(c)) {
                        return c;
                    }
                } catch (Exception ignore) {}
            }
        }

        Integer keyId = ids.get(palette + "_600");
        if (keyId != null) {
            try {
                int base = context.getColor(keyId);
                if (!isStaticBaselineFrameworkRole(base)) {
                    return setLuminance(base, tone);
                }
            } catch (Exception ignore) {}
        }

        // If the system framework palette is stuck on Android's baseline purple, derive from WallpaperColors
        Integer wpSeed = getWallpaperPrimarySeed(context);
        if (wpSeed != null) {
            Hct wpHct = Hct.fromInt(wpSeed);
            double chroma = palette.startsWith("n1") ? Math.min(4d, wpHct.getChroma() * 0.12d)
                    : palette.startsWith("n2") ? Math.min(8d, wpHct.getChroma() * 0.25d)
                    : palette.startsWith("a2") ? Math.max(16d, wpHct.getChroma() * 0.35d)
                    : Math.max(36d, wpHct.getChroma());
            double hue = palette.startsWith("a3") ? (wpHct.getHue() + 60d) % 360d : wpHct.getHue();
            return Hct.from(hue, chroma, tone).toInt();
        }

        // Direct fallback to closest real system palette color
        int closestTone = 1000;
        int closestDiff = Integer.MAX_VALUE;
        for (Integer availableTone : toneToShade.keySet()) {
            int diff = Math.abs(availableTone - tone);
            if (diff < closestDiff) {
                closestDiff = diff;
                closestTone = availableTone;
            }
        }
        Integer fallbackShade = toneToShade.get(closestTone);
        if (fallbackShade != null) {
            Integer fallbackId = ids.get(palette + "_" + fallbackShade);
            if (fallbackId != null) {
                try {
                    return context.getColor(fallbackId);
                } catch (Exception ignore) {}
            }
        }
        return null;
    }

    private static int setLuminance(int color, double luminance) {
        if (luminance < 0.0001d || luminance > 99.9999d) {
            return com.google.android.material.color.utilities.ColorUtils.argbFromLstar(luminance);
        }
        Hct source = Hct.fromInt(color);
        return Hct.from(source.getHue(), source.getChroma(), luminance).toInt();
    }

    private static int getCustomPaletteColor(int seed, int tone) {
        int accentColor = getSystemMonetSeed();
        Hct source = Hct.fromInt(Blend.harmonize(seed, accentColor));
        Hct target = Hct.fromInt(accentColor);
        Hct matched = Hct.fromInt(
                Hct.from(source.getHue(), target.getChroma() * 0.9d, source.getTone()).toInt());
        return Hct.from(matched.getHue(), matched.getChroma(), tone).toInt();
    }

    private static int getHarmonizedAvatarColor(int baseColor) {
        return harmonizeColor(baseColor);
    }

    public static int harmonizeColor(int baseColor) {
        return MonetUtils.harmonize(baseColor);
    }

    public static int applyLinkChromaticFallback(String key, String rawToken, int color) {
        if (key != null && rawToken != null && LINK_TEXT_KEYS.contains(key)
                && isAccentToken(rawToken) && isAccentPaletteNeutral()) {
            return makeChromaticLink(color);
        }
        return color;
    }

    private static boolean isAccentToken(String token) {
        if (token.startsWith("monet_")) {
            token = token.substring(6);
        }
        if (token.startsWith("on_")) {
            token = token.substring(3);
        }
        return token.startsWith("a1_") || token.startsWith("a2_") || token.startsWith("a3_")
                || token.startsWith("primary") || token.startsWith("secondary")
                || token.startsWith("tertiary") || token.startsWith("inverse_primary")
                || token.startsWith("surface_tint");
    }

    private static boolean isAccentPaletteNeutral() {
        if (AppearanceConfig.monetPaletteStyle() == AppearanceConfig.MONET_PALETTE_MONOCHROME) {
            return false;
        }
        try {
            return Hct.fromInt(getSystemMonetSeed()).getChroma() < NEUTRAL_ACCENT_CHROMA_THRESHOLD;
        } catch (Exception e) {
            return false;
        }
    }

    private static int makeChromaticLink(int original) {
        double tone = Hct.fromInt(original).getTone();
        int argb = Hct.from(FALLBACK_LINK_HUE, FALLBACK_LINK_CHROMA, tone).toInt();
        return ColorUtils.setAlphaComponent(argb, Color.alpha(original));
    }

    public static void enforceLinkContrast(SparseIntArray colors) {
        if (colors == null) {
            return;
        }
        int[][] pairs = {
                {Theme.key_chat_messageLinkOut, Theme.key_chat_outBubble},
                {Theme.key_chat_outViaBotNameText, Theme.key_chat_outBubble},
                {Theme.key_chat_messageLinkIn, Theme.key_chat_inBubble},
                {Theme.key_chat_inViaBotNameText, Theme.key_chat_inBubble},
                {Theme.key_windowBackgroundWhiteLinkText, Theme.key_windowBackgroundWhite},
                {Theme.key_dialogTextLink, Theme.key_dialogBackground},
        };
        for (int[] pair : pairs) {
            int fgIndex = colors.indexOfKey(pair[0]);
            int bgIndex = colors.indexOfKey(pair[1]);
            if (fgIndex < 0 || bgIndex < 0) {
                continue;
            }
            int fg = colors.valueAt(fgIndex);
            int bg = colors.valueAt(bgIndex);
            if (Color.alpha(fg) == 0 || Color.alpha(bg) < 255) {
                continue;
            }
            int adjusted = ensureLinkContrast(fg, bg);
            if (adjusted != fg) {
                colors.put(pair[0], adjusted);
            }
        }
    }

    static int ensureLinkContrast(int linkColor, int backgroundColor) {
        int opaqueLink = ColorUtils.setAlphaComponent(linkColor, 255);
        int opaqueBg = ColorUtils.setAlphaComponent(backgroundColor, 255);
        if (ColorUtils.calculateContrast(opaqueLink, opaqueBg) >= MIN_LINK_CONTRAST) {
            return linkColor;
        }
        Hct linkHct = Hct.fromInt(opaqueLink);
        double hue = linkHct.getHue();
        double chroma = linkHct.getChroma();
        double bgTone = Hct.fromInt(opaqueBg).getTone();
        boolean darken = ColorUtils.calculateContrast(Color.BLACK, opaqueBg)
                >= ColorUtils.calculateContrast(Color.WHITE, opaqueBg);
        double bestTone;
        if (darken) {
            double lo = 0.0;
            double hi = Math.min(bgTone, linkHct.getTone());
            if (ColorUtils.calculateContrast(Hct.from(hue, chroma, lo).toInt(), opaqueBg) < MIN_LINK_CONTRAST) {
                bestTone = lo;
            } else {
                for (int i = 0; i < 16; i++) {
                    double mid = (lo + hi) * 0.5;
                    if (ColorUtils.calculateContrast(Hct.from(hue, chroma, mid).toInt(), opaqueBg) >= MIN_LINK_CONTRAST) {
                        lo = mid;
                    } else {
                        hi = mid;
                    }
                }
                bestTone = lo;
            }
        } else {
            double lo = Math.max(bgTone, linkHct.getTone());
            double hi = 100.0;
            if (ColorUtils.calculateContrast(Hct.from(hue, chroma, hi).toInt(), opaqueBg) < MIN_LINK_CONTRAST) {
                bestTone = hi;
            } else {
                for (int i = 0; i < 16; i++) {
                    double mid = (lo + hi) * 0.5;
                    if (ColorUtils.calculateContrast(Hct.from(hue, chroma, mid).toInt(), opaqueBg) >= MIN_LINK_CONTRAST) {
                        hi = mid;
                    } else {
                        lo = mid;
                    }
                }
                bestTone = hi;
            }
        }
        int adjusted = Hct.from(hue, chroma, bestTone).toInt();
        return ColorUtils.setAlphaComponent(adjusted, Color.alpha(linkColor));
    }

    private static int softenColorForDarkText(int color) {
        int neutralTextColor = ApplicationLoader.applicationContext.getColor(
                android.R.color.system_neutral1_50);
        return ColorUtils.blendARGB(color, neutralTextColor, DARK_NAME_SOFTEN_RATIO);
    }

    private static int darkenByPercent(int color, int percent) {
        int normalizedPercent = Math.clamp(percent, 1, 100);
        if (normalizedPercent == 100) {
            return color;
        }

        float[] hsl = new float[3];
        ColorUtils.colorToHSL(color, hsl);
        hsl[2] = Math.clamp(hsl[2] * normalizedPercent / 100f, 0f, 1f);

        return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(hsl), Color.alpha(color));
    }

    private static boolean isDigitsOnly(String value) {
        for (int i = 0; i < value.length(); i++) {
            if (!Character.isDigit(value.charAt(i))) {
                return false;
            }
        }
        return !value.isEmpty();
    }

    public static boolean useMonetMd3Colors() {
        int style = NaConfig.INSTANCE.getSwitchStyle().Int();
        return (style == SWITCH_STYLE_MD3 || style == SWITCH_STYLE_EXPRESSIVE)
            && Theme.getActiveTheme() != null
            && Theme.getActiveTheme().isMonet();
    }

    public static void registerOverlayReceiver() {
        try {
            Context context = ApplicationLoader.applicationContext;
            if (context != null) {
                MonetUtils.registerReceiver(context);
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
    }

    /**
     * Refresh Monet theme if the system color has changed.
     * Called in LaunchActivity.onResume()
     */
    public static void refreshMonetThemeIfChanged() {
        Theme.ThemeInfo activeTheme = Theme.getActiveTheme();
        if (activeTheme == null || (!activeTheme.isMonet() && !Theme.isCurrentAccentMonet())) {
            lastMonetColor = 0;
            return;
        }

        int currentColor = MonetUtils.getColor("a1_600");
        if (currentColor == 0) {
            currentColor = getColor("a1_600");
        }

        if (lastMonetColor == 0) {
            lastMonetColor = currentColor;
            return;
        }

        if (lastMonetColor == currentColor) {
            return;
        }

        invalidateCache();
        Theme.refreshMonetColors();

        boolean isNight = Theme.isCurrentThemeNight();
        Theme.applyTheme(activeTheme, isNight);
        NotificationCenter.getGlobalInstance().postNotificationName(
                NotificationCenter.needSetDayNightTheme, activeTheme, isNight, null, -1
        );

        lastMonetColor = currentColor;
    }
}
