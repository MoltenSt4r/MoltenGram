package org.telegram.ui;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;

public class LauncherIconController {
    private static final String[] LEGACY_ALIASES = {
        "org.telegram.messenger.ExteraMSMD3Icon",
        "org.telegram.messenger.ExteraMSGoogleIcon",
        "org.telegram.messenger.ExteraMSDottedIcon",
        "org.telegram.messenger.MoltenStarIcon",
        "org.telegram.messenger.MoltenStarGoogleIcon",
        "org.telegram.messenger.MoltenStarDottedIcon",
        "org.telegram.messenger.MoltenGramMonochromeIcon",
        "org.telegram.messenger.DefaultIcon",
        "org.telegram.messenger.MoltenGramEndeavourOSIcon",
        "org.telegram.messenger.MoltenGramHalloweenIcon",
        "org.telegram.messenger.MoltenGramKraftIcon",
        "org.telegram.messenger.MoltenGramHoloIcon",
        "org.telegram.messenger.MoltenGramNeonIcon",
        "org.telegram.messenger.MoltenGramDottedIcon",
        "org.telegram.messenger.MoltenGramBurningIcon",
        "org.telegram.messenger.MoltenGramAnotherChanceIcon",
        "org.telegram.messenger.MoltenGramGlacierIcon",
        "org.telegram.messenger.MoltenGramStillLifeIcon",
        "org.telegram.messenger.MoltenGramToxicIcon",
        "org.telegram.messenger.MoltenGramCoralIcon",
        "org.telegram.messenger.MoltenGramAeroSolidIcon",
        "org.telegram.messenger.MoltenGramSunshineIcon"
    };

    public static void tryFixLauncherIconIfNeeded() {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return;
        PackageManager pm = ctx.getPackageManager();
        boolean hasEnabled = false;
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (pm.getComponentEnabledSetting(icon.getComponentName(ctx)) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                hasEnabled = true;
                break;
            }
        }
        for (String legacy : LEGACY_ALIASES) {
            ComponentName cn = new ComponentName(ctx.getPackageName(), legacy);
            try {
                if (pm.getComponentEnabledSetting(cn) == PackageManager.COMPONENT_ENABLED_STATE_ENABLED) {
                    pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
                }
            } catch (Exception ignored) {}
        }
        if (!hasEnabled) {
            setIcon(LauncherIcon.MOLTENGRAM_CLASSIC);
        }
    }

    public static boolean isEnabled(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return false;
        int i = ctx.getPackageManager().getComponentEnabledSetting(icon.getComponentName(ctx));
        return i == PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                || i == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon == LauncherIcon.MOLTENGRAM_CLASSIC;
    }

    public static void setIcon(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        if (ctx == null) return;
        PackageManager pm = ctx.getPackageManager();
        for (LauncherIcon i : LauncherIcon.values()) {
            pm.setComponentEnabledSetting(i.getComponentName(ctx), i == icon ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED :
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        }
        for (String legacy : LEGACY_ALIASES) {
            ComponentName cn = new ComponentName(ctx.getPackageName(), legacy);
            try {
                pm.setComponentEnabledSetting(cn, PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
            } catch (Exception ignored) {}
        }
    }

    public static LauncherIcon getCurrentIcon() {
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (isEnabled(icon)) {
                return icon;
            }
        }
        return LauncherIcon.MOLTENGRAM_CLASSIC;
    }

    public static android.graphics.drawable.Drawable createIconPreviewDrawable(Context context, LauncherIcon icon, int sizeDp) {
        if (icon == null || context == null) return null;
        int size = org.telegram.messenger.AndroidUtilities.dp(sizeDp);
        android.graphics.Bitmap bitmap = android.graphics.Bitmap.createBitmap(size, size, android.graphics.Bitmap.Config.ARGB_8888);
        android.graphics.Canvas canvas = new android.graphics.Canvas(bitmap);
        android.graphics.Path path = new android.graphics.Path();
        path.addCircle(size / 2f, size / 2f, size / 2f, android.graphics.Path.Direction.CW);
        canvas.clipPath(path);
        android.graphics.drawable.Drawable bg = icon.background != 0 ? androidx.core.content.ContextCompat.getDrawable(context, icon.background) : null;
        android.graphics.drawable.Drawable fg = icon.foreground != 0 ? androidx.core.content.ContextCompat.getDrawable(context, icon.foreground) : null;
        app.exteraless.appicons.AppIcons.draw(canvas, bg, fg, size, icon.hasBleed);
        return new android.graphics.drawable.BitmapDrawable(context.getResources(), bitmap);
    }

    public enum IconGroup {
        MOLTENGRAM,
        TELEGRAM
    }

    public enum LauncherIcon {
        // MoltenGram (Dark Classic first and default; all use hasBleed=false for 1:1 proportions)
        MOLTENGRAM_CLASSIC("MoltenGramClassicIcon", R.drawable.moltengram_icon_background,
                0, R.string.AppIconMoltenGramClassic, IconGroup.MOLTENGRAM, "@moltenst4r", "Signature dark molten terracotta", 0xFF5D1810, false),
        MOLTENGRAM_LIGHT("MoltenGramLightIcon", R.drawable.moltengram_light_icon_background,
                0, R.string.AppIconMoltenGramLight, IconGroup.MOLTENGRAM, "@moltenst4r", "Soft pastel molten terracotta", 0xFFF5B7B1, false),
        MOLTENGRAM("MoltenGramIcon", R.drawable.moltengram_adaptive_icon_background,
                R.drawable.moltengram_icon_foreground, R.string.AppIconMoltenGramDefault, IconGroup.MOLTENGRAM, "@moltenst4r", "Monet Material You adaptive", 0xFF7E1D0A, false),
        MOLTENGRAM_ALTSQUAD_DARK("MoltenGramAltSquadDarkIcon", R.drawable.moltengram_altsquad_dark_icon_background,
                0, R.string.AppIconMoltenGramAltSquadDark, IconGroup.MOLTENGRAM, "@moltenst4r", "Clean AltSquad dark edition", 0xFF1F2630, false),
        MOLTENGRAM_ALTSQUAD("MoltenGramAltSquadIcon", R.drawable.moltengram_altsquad_icon_background,
                0, R.string.AppIconMoltenGramAltSquad, IconGroup.MOLTENGRAM, "@moltenst4r", "Clean AltSquad light edition", 0xFFB8C4D4, false),
        MOLTENGRAM_BLUEPRINT_DARK("MoltenGramBlueprintDarkIcon", R.drawable.moltengram_blueprint_dark_icon_background,
                0, R.string.AppIconMoltenGramBlueprintDark, IconGroup.MOLTENGRAM, "@moltenst4r", "Deep architectural blueprint", 0xFF1A237E, false),
        MOLTENGRAM_BLUEPRINT_LIGHT("MoltenGramBlueprintLightIcon", R.drawable.moltengram_blueprint_light_icon_background,
                0, R.string.AppIconMoltenGramBlueprintLight, IconGroup.MOLTENGRAM, "@moltenst4r", "Light periwinkle blueprint", 0xFF5C6BC0, false),
        MOLTENGRAM_MAGMA("MoltenGramMagmaIcon", R.drawable.moltengram_magma_icon_background,
                0, R.string.AppIconMoltenGramMagma, IconGroup.MOLTENGRAM, "@moltenst4r", "Molten glowing magma", 0xFFE64A19, false),
        MOLTENGRAM_MONO_DARK("MoltenGramMonoDarkIcon", R.drawable.moltengram_mono_dark_icon_background,
                0, R.string.AppIconMoltenGramMonoDark, IconGroup.MOLTENGRAM, "@moltenst4r", "Minimal pitch black monochrome", 0xFF212121, false),
        MOLTENGRAM_MONO_LIGHT("MoltenGramMonoLightIcon", R.drawable.moltengram_mono_light_icon_background,
                0, R.string.AppIconMoltenGramMonoLight, IconGroup.MOLTENGRAM, "@moltenst4r", "Minimal pure white monochrome", 0xFFE0E0E0, false),
        MOLTENGRAM_NOTHING("MoltenGramNothingIcon", R.drawable.moltengram_nothing_icon_background,
                0, R.string.AppIconMoltenGramNothing, IconGroup.MOLTENGRAM, "@moltenst4r", "Nothing OS dark dot matrix", 0xFFD50000, false),
        MOLTENGRAM_NOTHING_LIGHT("MoltenGramNothingLightIcon", R.drawable.moltengram_nothing_light_icon_background,
                0, R.string.AppIconMoltenGramNothingLight, IconGroup.MOLTENGRAM, "@moltenst4r", "Nothing OS light dot matrix", 0xFFFF1744, false),
        MOLTENGRAM_GOOGLE("MoltenGramGoogleIcon", R.drawable.moltengram_google_icon_background,
                0, R.string.AppIconMoltenGramGoogle, IconGroup.MOLTENGRAM, "@moltenst4r", "Material 3 Expressive blue", 0xFF4285F4, false),
        MOLTENGRAM_PROTON("MoltenGramProtonIcon", R.drawable.moltengram_proton_icon_background,
                0, R.string.AppIconMoltenGramProton, IconGroup.MOLTENGRAM, "@moltenst4r", "Proton violet gradient", 0xFF6D4AFF, false),
        MOLTENGRAM_EXTERAGRAM_DARK("MoltenGramExteraGramDarkIcon", R.drawable.moltengram_exteragram_dark_icon_background,
                0, R.string.AppIconMoltenGramExteraGramDark, IconGroup.MOLTENGRAM, "@moltenst4r", "exteraGram classic red edition", 0xFFE53935, false),
        MOLTENGRAM_EXTERAGRAM("MoltenGramExteraGramIcon", R.drawable.moltengram_exteragram_icon_background,
                0, R.string.AppIconMoltenGramExteraGram, IconGroup.MOLTENGRAM, "@moltenst4r", "exteraGram light rose edition", 0xFFFFCDD2, false),
        MOLTENGRAM_COFFEE("MoltenGramCoffeeIcon", R.drawable.moltengram_coffee_icon_background,
                0, R.string.AppIconMoltenGramCoffee, IconGroup.MOLTENGRAM, "@moltenst4r", "Roasted espresso beans", 0xFF5D3A1A, false),
        MOLTENGRAM_COFFEE_LIGHT("MoltenGramCoffeeLightIcon", R.drawable.moltengram_coffee_light_icon_background,
                0, R.string.AppIconMoltenGramCoffeeLight, IconGroup.MOLTENGRAM, "@moltenst4r", "Creamy latte coffee beans", 0xFFD7B899, false),
        MOLTENGRAM_DAMAGED_FILE("MoltenGramDamagedFileIcon", R.drawable.moltengram_damagedfile_icon_background,
                0, R.string.AppIconMoltenGramDamagedFile, IconGroup.MOLTENGRAM, "@moltenst4r", "Corrupted pixel artifact dark", 0xFF37474F, false),
        MOLTENGRAM_DAMAGED_FILE_LIGHT("MoltenGramDamagedFileLightIcon", R.drawable.moltengram_damagedfile_light_icon_background,
                0, R.string.AppIconMoltenGramDamagedFileLight, IconGroup.MOLTENGRAM, "@moltenst4r", "Corrupted pixel artifact light", 0xFFB0BEC5, false),
        MOLTENGRAM_AERO("MoltenGramAeroIcon", R.drawable.moltengram_aero_icon_background,
                0, R.string.AppIconMoltenGramAero, IconGroup.MOLTENGRAM, "@moltenst4r", "Frutiger Aero glossy glass", 0xFF26C6DA, false),
        MOLTENGRAM_AQUA("MoltenGramAquaIcon", R.drawable.moltengram_aqua_icon_background,
                0, R.string.AppIconMoltenGramAqua, IconGroup.MOLTENGRAM, "@moltenst4r", "Frutiger Aqua underwater", 0xFF00ACC1, false),
        MOLTENGRAM_DREAMS("MoltenGramDreamsIcon", R.drawable.moltengram_dreams_icon_background,
                0, R.string.AppIconMoltenGramDreams, IconGroup.MOLTENGRAM, "@moltenst4r", "Dreamy twilight clouds", 0xFF5C8D9E, false),
        MOLTENGRAM_CHILDHOOD("MoltenGramChildhoodIcon", R.drawable.moltengram_childhood_icon_background,
                0, R.string.AppIconMoltenGramChildhood, IconGroup.MOLTENGRAM, "@moltenst4r", "Holographic prism memories", 0xFF80CBC4, false),
        MOLTENGRAM_SCHIZOPHRENIA("MoltenGramSchizophreniaIcon", R.drawable.moltengram_schizophrenia_icon_background,
                0, R.string.AppIconMoltenGramSchizophrenia, IconGroup.MOLTENGRAM, "@moltenst4r", "Psychedelic optical swirl", 0xFFD32F2F, false),
        MOLTENGRAM_WINTER("MoltenGramWinterIcon", R.drawable.moltengram_winter_icon_background,
                0, R.string.AppIconMoltenGramWinter, IconGroup.MOLTENGRAM, "@moltenst4r", "Snowy winter night", 0xFF88394C, false),

        // Telegram
        TELEGRAM("TelegramIcon", R.drawable.icon_background_sa, R.mipmap.icon_foreground_sa, R.string.AppIconTelegramOriginal, IconGroup.TELEGRAM, "@telegram", "The classic paper plane", 0xFF143854),
        VINTAGE("VintageIcon", R.drawable.icon_6_background_sa, R.mipmap.icon_6_foreground_sa, R.string.AppIconVintage, IconGroup.TELEGRAM, "@telegram", "Retro nostalgic style", 0xFF442A16),
        AQUA("AquaIcon", R.drawable.icon_4_background_sa, R.mipmap.icon_foreground_sa, R.string.AppIconAqua, IconGroup.TELEGRAM, "@telegram", "Deep ocean water drop", 0xFF123C4A),
        PREMIUM("PremiumIcon", R.drawable.icon_3_background_sa, R.mipmap.icon_3_foreground_sa, R.string.AppIconPremium, IconGroup.TELEGRAM, "@telegram", "Telegram Star gradient", 0xFF36184E),
        TURBO("TurboIcon", R.drawable.icon_5_background_sa, R.mipmap.icon_5_foreground_sa, R.string.AppIconTurbo, IconGroup.TELEGRAM, "@telegram", "Speed and propulsion", 0xFF14345C),
        NOX("NoxIcon", R.mipmap.icon_2_background_sa, R.mipmap.icon_foreground_sa, R.string.AppIconNox, IconGroup.TELEGRAM, "@telegram", "Starry night sky", 0xFF161628);

        public final String key;
        public final int background;
        public final int foreground;
        public final int title;
        public final boolean premium;
        public final IconGroup group;
        public final String author;
        public final String description;
        public final int glowColor;
        public final boolean hasBleed;

        private ComponentName componentName;

        public ComponentName getComponentName(Context ctx) {
            if (componentName == null) {
                componentName = new ComponentName(ctx.getPackageName(), "org.telegram.messenger." + key);
            }
            return componentName;
        }

        LauncherIcon(String key, int background, int foreground, int title, IconGroup group, String author, String description, int glowColor) {
            this(key, background, foreground, title, false, group, author, description, glowColor, true);
        }

        LauncherIcon(String key, int background, int foreground, int title, IconGroup group, String author, String description, int glowColor, boolean hasBleed) {
            this(key, background, foreground, title, false, group, author, description, glowColor, hasBleed);
        }

        LauncherIcon(String key, int background, int foreground, int title, boolean premium, IconGroup group, String author, String description, int glowColor) {
            this(key, background, foreground, title, premium, group, author, description, glowColor, true);
        }

        LauncherIcon(String key, int background, int foreground, int title, boolean premium, IconGroup group, String author, String description, int glowColor, boolean hasBleed) {
            this.key = key;
            this.background = background;
            this.foreground = foreground;
            this.title = title;
            this.premium = premium;
            this.group = group;
            this.author = author;
            this.description = description;
            this.glowColor = glowColor;
            this.hasBleed = hasBleed;
        }

        LauncherIcon(String key, int background, int foreground, int title, IconGroup group, String author) {
            this(key, background, foreground, title, false, group, author, null, 0xFF202020, true);
        }

        LauncherIcon(String key, int background, int foreground, int title, boolean premium, IconGroup group, String author) {
            this(key, background, foreground, title, premium, group, author, null, 0xFF202020, true);
        }

    }
}
