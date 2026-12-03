package app.exteraless.appearance

import android.content.SharedPreferences
import android.os.Build
import androidx.core.graphics.ColorUtils
import com.google.android.material.color.utilities.Contrast
import com.google.android.material.color.utilities.DynamicScheme
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MathUtils
import com.google.android.material.color.utilities.SchemeContent
import com.google.android.material.color.utilities.SchemeExpressive
import com.google.android.material.color.utilities.SchemeFidelity
import com.google.android.material.color.utilities.SchemeFruitSalad
import com.google.android.material.color.utilities.SchemeMonochrome
import com.google.android.material.color.utilities.SchemeNeutral
import com.google.android.material.color.utilities.SchemeRainbow
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.SchemeVibrant
import com.google.android.material.color.utilities.TonalPalette
import com.google.android.material.color.utilities.Variant
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.FileLog
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.blur3.GlassOutlineStyle
import tw.nekomimi.nekogram.NekoConfig
import tw.nekomimi.nekogram.NekoXConfig
import tw.nekomimi.nekogram.config.ConfigItem
import tw.nekomimi.nekogram.helpers.MonetHelper
import xyz.nextalone.nagram.NaConfig

/**
 * Настройки экрана «Appearance», перенесённые из exteraGram.
 *
 * Здесь живут ТОЛЬКО те настройки, аналогов которых нет в NagramX
 * ([xyz.nextalone.nagram.NaConfig] / [tw.nekomimi.nekogram.NekoConfig]).
 * Всё остальное экран берёт из существующих конфигов, чтобы не плодить дубли.
 *
 * Схема повторяет [app.exteraless.OpenExteraConfig]: те же SharedPreferences, тот же [ConfigItem],
 * собственный список. Ключи с префиксом OEAppearance.
 *
 * Загрузка ленивая: [ensureLoaded] вызывается из геттеров, потому что ApplicationLoader
 * трогать нельзя. После первой загрузки проверка стоит один volatile-read.
 */
object AppearanceConfig {

    private val sync = Any()
    private val configs = ArrayList<ConfigItem>()

    @JvmStatic
    fun getConfigTypes(): Map<String, Int> = configs.associate { it.key to it.type }

    @Volatile
    private var configLoaded = false

    /** Максимум слайдера закругления аватарок: радиус = половина стороны, то есть круг. */
    const val AVATAR_CORNERS_MAX = 28

    /** Темы Monet на ролях Telemone — то, чем набор стал 19.08.2026. */
    const val MONET_STYLE_TELEMONE = 0

    /** Прежний набор Monet, пришедший вместе с базой форка (токены вида `a1_100`). */
    const val MONET_STYLE_CLASSIC = 1

    @JvmStatic
    fun getPreferences(): SharedPreferences = NekoConfig.getPreferences()

    // ---- Аватары ----

    /** Закругление аватарок: 0 — квадрат, [AVATAR_CORNERS_MAX] — круг. */
    @JvmField
    val avatarCorners =
        addConfig("OEAppearanceAvatarCorners", ConfigItem.configTypeInt, AVATAR_CORNERS_MAX)

    /** Единое закругление: форумы получают ту же форму аватарки, что и обычные чаты. */
    @JvmField
    val singleCornerRadius =
        addConfig("OEAppearanceSingleCornerRadius", ConfigItem.configTypeBool, false)

    // ---- MD3 Avatar Shapes per chat type ----

    @JvmField
    val avatarShapeUsers =
        addConfig("OEAppearanceAvatarShapeUsers", ConfigItem.configTypeInt, 0)

    @JvmField
    val avatarShapeBots =
        addConfig("OEAppearanceAvatarShapeBots", ConfigItem.configTypeInt, 0)

    @JvmField
    val avatarShapeGroups =
        addConfig("OEAppearanceAvatarShapeGroups", ConfigItem.configTypeInt, 0)

    @JvmField
    val avatarShapeChannels =
        addConfig("OEAppearanceAvatarShapeChannels", ConfigItem.configTypeInt, 0)

    @JvmField
    val avatarShapeSelf =
        addConfig("OEAppearanceAvatarShapeSelf", ConfigItem.configTypeInt, 0)

    /** Отображать группы фотографий/видео как карусель Material 3. */
    @JvmField
    val mediaGroupCarousel =
        addConfig("OEAppearanceMediaGroupCarousel", ConfigItem.configTypeBool, false)

    @JvmField
    val md3ChatInput = app.exteraless.chats.ChatsConfig.md3ChatInput

    @JvmStatic
    fun md3ChatInput(): Boolean = app.exteraless.chats.ChatsConfig.md3ChatInput()

    @JvmStatic
    fun halloweenTheme(): Boolean = false

    // ---- Список чатов ----

    /** Мини-аватарки отправителей в списке чатов. */
    @JvmField
    val senderMiniAvatars =
        addConfig("OEAppearanceSenderMiniAvatars", ConfigItem.configTypeBool, true)

    /** Прятать эмодзи-статус рядом с заголовком шапки. Дефолт false, как в exteraGram. */
    @JvmField
    val hideActionBarStatus =
        addConfig("OEAppearanceHideActionBarStatus", ConfigItem.configTypeBool, false)

    /**
     * Текст заголовка списка чатов: 0 — имя приложения, 1 — username, 2 — имя,
     * 3 — «Чаты». Только UI.
     */
    @JvmField
    val titleText =
        addConfig("OEAppearanceTitleText", ConfigItem.configTypeInt, 0)

    /**
     * Какой набор темы Monet берут «Monet Light/Dark/AMOLED».
     *
     * Наборы отличаются словарём токенов, а не механикой: [MONET_STYLE_TELEMONE] собран
     * из ролей Material 3, [MONET_STYLE_CLASSIC] — из тональных палитр базы форка. На части
     * прошивок роли M3 система отдаёт со своими поправками, и второй набор выглядит ровнее.
     */
    @JvmField
    val monetStyle =
        addConfig("OEAppearanceMonetStyle", ConfigItem.configTypeInt, MONET_STYLE_CLASSIC)

    /** Суффикс файла темы для выбранного набора: пустой для Telemone. */
    @JvmStatic
    fun monetAssetSuffix(): String =
        if (monetStyle.Int() == MONET_STYLE_CLASSIC) "_gram" else ""

    /** Стили тональной палитры Material Design 3 (Google Monet DynamicScheme). */
    const val MONET_PALETTE_FOLLOW_THEME = -1
    const val MONET_PALETTE_TONAL_SPOT = 0
    const val MONET_PALETTE_NEUTRAL = 1
    const val MONET_PALETTE_VIBRANT = 2
    const val MONET_PALETTE_EXPRESSIVE = 3
    const val MONET_PALETTE_RAINBOW = 4
    const val MONET_PALETTE_FRUIT_SALAD = 5
    const val MONET_PALETTE_MONOCHROME = 6
    const val MONET_PALETTE_FIDELITY = 7
    const val MONET_PALETTE_CONTENT = 8

    /**
     * Алгоритм тональной палитры Monet / MD3 Expressive.
     * По умолчанию MONET_PALETTE_FOLLOW_THEME (-1) — повторяет текущую тему / системный Monet.
     */
    @JvmField
    val monetPaletteStyle =
        addConfig(object : ConfigItem("OEAppearanceMonetPaletteStyle", ConfigItem.configTypeInt, MONET_PALETTE_FOLLOW_THEME) {
            override fun setConfigInt(v: Int) {
                val changed = Int() != v
                super.setConfigInt(v)
                if (changed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    try {
                        MonetHelper.invalidateCache()
                    } catch (_: Throwable) {
                    }
                }
            }
        })

    @JvmStatic
    fun monetPaletteStyle(): Int {
        ensureLoaded()
        val p = monetPaletteStyle.Int()
        return if (p in -1..8) p else MONET_PALETTE_FOLLOW_THEME
    }

    const val MONET_CONTRAST_REDUCED = -1
    const val MONET_CONTRAST_STANDARD = 0
    const val MONET_CONTRAST_MEDIUM = 1
    const val MONET_CONTRAST_HIGH = 2

    @JvmField
    val monetContrastLevel =
        addConfig(object : ConfigItem("OEAppearanceMonetContrastLevel", ConfigItem.configTypeInt, MONET_CONTRAST_STANDARD) {
            override fun setConfigInt(v: Int) {
                val changed = Int() != v
                super.setConfigInt(v)
                if (changed) {
                    try {
                        MonetHelper.invalidateCache()
                    } catch (_: Throwable) {
                    }
                }
            }
        })

    @JvmStatic
    fun monetContrastLevel(): Int {
        ensureLoaded()
        val c = monetContrastLevel.Int()
        return if (c in MONET_CONTRAST_REDUCED..MONET_CONTRAST_HIGH) c else MONET_CONTRAST_STANDARD
    }

    @JvmStatic
    fun monetContrastLevelDouble(): Double {
        return when (monetContrastLevel()) {
            MONET_CONTRAST_REDUCED -> -0.5
            MONET_CONTRAST_MEDIUM -> 0.5
            MONET_CONTRAST_HIGH -> 1.0
            else -> 0.0
        }
    }

    private val EXPRESSIVE_2025_HUES = doubleArrayOf(0.0, 21.0, 51.0, 121.0, 151.0, 191.0, 271.0, 321.0, 360.0)
    private val EXPRESSIVE_2025_SECONDARY_ROT = doubleArrayOf(45.0, 95.0, 45.0, 20.0, 45.0, 90.0, 45.0, 45.0, 45.0)
    private val EXPRESSIVE_2025_TERTIARY_ROT = doubleArrayOf(120.0, 120.0, 20.0, 45.0, 20.0, 15.0, 20.0, 120.0, 120.0)

    /**
     * M3 Expressive (SPEC_2025) DynamicScheme factory built on material:1.14.0 utilities.
     * Note: material:1.14.0 ships the 3-arg Scheme* constructors (without ColorSpec.SpecVersion),
     * so Expressive applies 2025 chromatic neutral/primary refinements via DynamicScheme palettes.
     */
    @JvmStatic
    fun createDynamicScheme(style: Int, hct: Hct, isDark: Boolean, contrastLevel: Double = 0.0): DynamicScheme {
        val effectiveContrast = if (contrastLevel == 0.0 || contrastLevel.isNaN()) monetContrastLevelDouble() else contrastLevel
        return try {
            when (style) {
                MONET_PALETTE_TONAL_SPOT -> SchemeTonalSpot(hct, isDark, effectiveContrast)
                MONET_PALETTE_NEUTRAL -> SchemeNeutral(hct, isDark, effectiveContrast)
                MONET_PALETTE_VIBRANT -> SchemeVibrant(hct, isDark, effectiveContrast)
                MONET_PALETTE_EXPRESSIVE -> createExpressive2025Scheme(hct, isDark, effectiveContrast)
                MONET_PALETTE_RAINBOW -> SchemeRainbow(hct, isDark, effectiveContrast)
                MONET_PALETTE_FRUIT_SALAD -> SchemeFruitSalad(hct, isDark, effectiveContrast)
                MONET_PALETTE_MONOCHROME -> SchemeMonochrome(hct, isDark, effectiveContrast)
                MONET_PALETTE_FIDELITY -> SchemeFidelity(hct, isDark, effectiveContrast)
                MONET_PALETTE_CONTENT -> SchemeContent(hct, isDark, effectiveContrast)
                else -> SchemeTonalSpot(hct, isDark, effectiveContrast)
            }
        } catch (t: Throwable) {
            FileLog.e(t)
            SchemeTonalSpot(hct, isDark, effectiveContrast)
        }
    }

    private fun createExpressive2025Scheme(hct: Hct, isDark: Boolean, contrastLevel: Double): DynamicScheme {
        return try {
            val base = SchemeExpressive(hct, isDark, contrastLevel)
            val neutralHue = MathUtils.sanitizeDegreesDouble(hct.hue + 15.0)
            val primaryHue = MathUtils.sanitizeDegreesDouble(hct.hue + 240.0)
            val secondaryHue = DynamicScheme.getRotatedHue(hct, EXPRESSIVE_2025_HUES, EXPRESSIVE_2025_SECONDARY_ROT)
            val tertiaryHue = DynamicScheme.getRotatedHue(hct, EXPRESSIVE_2025_HUES, EXPRESSIVE_2025_TERTIARY_ROT)
            // SPEC_2025 Expressive boosts primary/secondary/tertiary chroma slightly while keeping neutral surfaces crisp.
            val primaryChroma = if (isDark) 44.0 else 48.0
            val secondaryChroma = 26.0
            val tertiaryChroma = 36.0
            val neutralChroma = 8.0
            val neutralVariantChroma = 12.0
            if (hct.chroma < 8.0) {
                base
            } else {
                DynamicScheme(
                    hct,
                    Variant.EXPRESSIVE,
                    isDark,
                    contrastLevel,
                    TonalPalette.fromHueAndChroma(primaryHue, primaryChroma),
                    TonalPalette.fromHueAndChroma(secondaryHue, secondaryChroma),
                    TonalPalette.fromHueAndChroma(tertiaryHue, tertiaryChroma),
                    TonalPalette.fromHueAndChroma(neutralHue, neutralChroma),
                    TonalPalette.fromHueAndChroma(neutralHue, neutralVariantChroma)
                )
            }
        } catch (_: Throwable) {
            SchemeExpressive(hct, isDark, contrastLevel)
        }
    }

    @JvmStatic
    fun isCurrentThemeAmoled(): Boolean {
        if (!Theme.isCurrentThemeDark()) return false
        val active = Theme.getActiveTheme()
        if (active != null) {
            val name = active.name ?: ""
            val asset = active.assetName ?: ""
            if (name.contains("AMOLED", ignoreCase = true) || asset.contains("amoled", ignoreCase = true)) {
                return true
            }
        }
        val bg = Theme.getColor(Theme.key_windowBackgroundWhite)
        val gray = Theme.getColor(Theme.key_windowBackgroundGray)
        val opaqueBg = bg or 0xFF000000.toInt()
        val opaqueGray = gray or 0xFF000000.toInt()
        return ColorUtils.calculateLuminance(opaqueBg) < 0.005 || ColorUtils.calculateLuminance(opaqueGray) < 0.002
    }

    // ---- Только UI: аналогов в NagramX нет, визуальный эффект пока не подключён ----

    /**
     * Квадратная («squircle») плавающая кнопка вместо круглой. Дефолт true, как в exteraGram —
     * одно из самых заметных отличий экстеры из коробки.
     * Радиус считается как ceil(size * 16 / 56) dp, то есть 16 dp при кнопке 56 dp.
     */
    @JvmField
    val squareFab = addConfig("OEAppearanceSquareFab", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun squareFab(): Boolean {
        ensureLoaded()
        return squareFab.Bool()
    }

    /** Форма основной кнопки FAB (0..43 из Md3AvatarShapes, по умолчанию 1 = квадрат). */
    @JvmField
    val fabShape = addConfig("OEAppearanceFabShape", ConfigItem.configTypeInt, 1)

    @JvmStatic
    fun fabShape(): Int {
        ensureLoaded()
        val s = fabShape.Int()
        return if (s in 0 until Md3AvatarShapes.SHAPES_COUNT) s else 1
    }

    /** Форма основной кнопки FAB в активном режиме (раскрытый Speed-Dial). */
    @JvmField
    val fabActiveShape = addConfig("OEAppearanceFabActiveShape", ConfigItem.configTypeInt, 1)

    @JvmStatic
    fun fabActiveShape(): Int {
        ensureLoaded()
        val s = fabActiveShape.Int()
        return if (s in 0 until Md3AvatarShapes.SHAPES_COUNT) s else fabShape()
    }

    /** Форма дополнительной мини-кнопки FAB (камера / истории). */
    @JvmField
    val subFabShape = addConfig("OEAppearanceSubFabShape", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun subFabShape(): Int {
        ensureLoaded()
        val s = subFabShape.Int()
        return if (s in 0 until Md3AvatarShapes.SHAPES_COUNT) s else 0
    }

    /** Размер основной кнопки FAB в активном режиме в dp (36..96). */
    @JvmField
    val fabActiveSize = addConfig("OEAppearanceFabActiveSize", ConfigItem.configTypeInt, 56)

    @JvmStatic
    fun fabActiveSize(): Int {
        ensureLoaded()
        val s = fabActiveSize.Int()
        return if (s in 36..96) s else fabSize()
    }

    const val FAB_ALIGN_RIGHT = 0
    const val FAB_ALIGN_LEFT = 1

    /** Расположение FAB на экране (0 = справа, 1 = слева). */
    @JvmField
    val fabAlignment = addConfig("OEAppearanceFabAlignment", ConfigItem.configTypeInt, FAB_ALIGN_RIGHT)

    @JvmStatic
    fun fabAlignment(): Int {
        ensureLoaded()
        return if (fabAlignment.Int() == FAB_ALIGN_LEFT) FAB_ALIGN_LEFT else FAB_ALIGN_RIGHT
    }

    const val SUB_FAB_ALIGN_CENTER = 0
    const val SUB_FAB_ALIGN_EDGE = 1

    /** Выравнивание кнопки камеры FAB (0 = по центру, 1 = ближе к краю). */
    @JvmField
    val subFabAlignment = addConfig("OEAppearanceSubFabAlignment", ConfigItem.configTypeInt, SUB_FAB_ALIGN_CENTER)

    @JvmStatic
    fun subFabAlignment(): Int {
        ensureLoaded()
        return if (subFabAlignment.Int() == SUB_FAB_ALIGN_EDGE) SUB_FAB_ALIGN_EDGE else SUB_FAB_ALIGN_CENTER
    }

    /** MD3 Speed-Dial FAB: раскрывающееся меню плавающей кнопки. */
    @JvmField
    val md3FabSpeedDial = addConfig("OEAppearanceMd3FabSpeedDial", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun md3FabSpeedDial(): Boolean {
        ensureLoaded()
        return md3FabSpeedDial.Bool()
    }

    /** Пункты меню MD3 Speed-Dial FAB (через запятую). */
    @JvmField
    val md3FabItems = addConfig("OEAppearanceMd3FabItems", ConfigItem.configTypeString, "chat,channel,group,secret,story,qr,saved")

    @JvmStatic
    fun md3FabItems(): String {
        ensureLoaded()
        return md3FabItems.String()
    }

    const val FAB_ITEM_STYLE_CAPSULE = 0
    const val FAB_ITEM_STYLE_CARD = 1
    const val FAB_ITEM_STYLE_FILLED_TONAL = 2
    const val FAB_ITEM_STYLE_OUTLINE = 3

    /** Стиль пунктов меню MD3 Speed-Dial FAB (0 = Капсула, 1 = Карточка, 2 = Акцентная заливка, 3 = Контур/Стекло). */
    @JvmField
    val md3FabItemStyle = addConfig("OEAppearanceMd3FabItemStyle", ConfigItem.configTypeInt, FAB_ITEM_STYLE_CAPSULE)

    @JvmStatic
    fun md3FabItemStyle(): Int {
        ensureLoaded()
        val s = md3FabItemStyle.Int()
        return if (s in 0..3) s else FAB_ITEM_STYLE_CAPSULE
    }

    /** Размер основной кнопки FAB в dp (48, 56, 64, 72). По умолчанию 56. */
    @JvmField
    val fabSize = addConfig("OEAppearanceFabSize", ConfigItem.configTypeInt, 56)

    @JvmStatic
    fun fabSize(): Int {
        ensureLoaded()
        val s = fabSize.Int()
        return if (s in 36..96) s else 56
    }

    /** Цвет фона основной кнопки FAB (0 = системный акцент). */
    @JvmField
    val fabColor = addConfig("OEAppearanceFabColor", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun fabColor(): Int {
        ensureLoaded()
        return fabColor.Int()
    }

    /** Цвет фона основной кнопки FAB в активном режиме (0 = как в покое). */
    @JvmField
    val fabActiveColor = addConfig("OEAppearanceFabActiveColor", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun fabActiveColor(): Int {
        ensureLoaded()
        val c = fabActiveColor.Int()
        return if (c != 0) c else fabColor()
    }

    /** Цвет иконки основной кнопки FAB (0 = по умолчанию). */
    @JvmField
    val fabIconColor = addConfig("OEAppearanceFabIconColor", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun fabIconColor(): Int {
        ensureLoaded()
        return fabIconColor.Int()
    }

    /** Цвет иконки основной кнопки FAB в активном режиме (0 = как в покое). */
    @JvmField
    val fabActiveIconColor = addConfig("OEAppearanceFabActiveIconColor", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun fabActiveIconColor(): Int {
        ensureLoaded()
        val c = fabActiveIconColor.Int()
        return if (c != 0) c else fabIconColor()
    }

    /** Размер вторичной кнопки (истории / камера) FAB в dp (40, 48, 56). По умолчанию 48. */
    @JvmField
    val subFabSize = addConfig("OEAppearanceSubFabSize", ConfigItem.configTypeInt, 48)

    @JvmStatic
    fun subFabSize(): Int {
        ensureLoaded()
        val s = subFabSize.Int()
        return if (s in 28..72) s else 48
    }

    /** Цвет фона вторичной кнопки (истории / камера) FAB (0 = системный). */
    @JvmField
    val subFabColor = addConfig("OEAppearanceSubFabColor", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun subFabColor(): Int {
        ensureLoaded()
        return subFabColor.Int()
    }

    /** Цвет иконки вторичной кнопки FAB (0 = по умолчанию). */
    @JvmField
    val subFabIconColor = addConfig("OEAppearanceSubFabIconColor", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun subFabIconColor(): Int {
        ensureLoaded()
        return subFabIconColor.Int()
    }

    /** Кастомные пункты меню FAB в формате JSON. */
    @JvmField
    val md3FabCustomItems = addConfig("OEAppearanceMd3FabCustomItems", ConfigItem.configTypeString, "")

    @JvmStatic
    fun md3FabCustomItems(): String {
        ensureLoaded()
        return md3FabCustomItems.String()
    }

    /** Радиус скругления кнопки со стороной [size] dp. */
    @JvmStatic
    fun fabCornerRadius(size: Int): Int =
        if (squareFab()) Math.ceil((size * 16) / 56.0).toInt() else size / 2

    /** Заголовок ActionBar по центру. Дефолт false, как в exteraGram (BooleanPref(0)). */
    private val centerTitle = addConfig("OEAppearanceCenterTitle", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun centerTitle(): Boolean {
        ensureLoaded()
        return NaConfig.centerActionBarTitle.Bool()
    }

    @JvmStatic
    fun setCenterTitle(value: Boolean) {
        NaConfig.centerActionBarTitle.setConfigBool(value)
        NaConfig.centerActionBarTitleType.setConfigInt(if (value) 1 else 0)
    }

    /** «Gooey»-анимация аватарки при оттягивании шапки профиля. Дефолт true, как в exteraGram. */
    @JvmField
    val gooeyAvatarAnimation =
        addConfig("OEAppearanceGooeyAvatarAnimation", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun gooeyAvatarAnimation(): Boolean {
        ensureLoaded()
        return gooeyAvatarAnimation.Bool()
    }

    /**
     * Индивидуальные темы и обои в чатах.
     *
     * Выключено — приложение не применяет тему и обои, выставленные для
     * конкретного диалога, и везде остаётся общая тема. exteraGram гейтит этим
     * ключом две точки: ChatActivity.setupChatTheme (12.9.0:12501) и
     * ChatThemeController.getDialogWallpaper (12.9.0:950).
     *
     * По умолчанию включено — как в exteraGram: иначе обновление приложения
     * молча погасило бы у всех уже настроенные темы чатов.
     */
    @JvmField
    val customThemes =
        addConfig("OEAppearanceCustomThemes", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun customThemes(): Boolean {
        ensureLoaded()
        return customThemes.Bool()
    }

    /** Выразительные цвета Material 3 переключателя (пастельная дорожка, насыщенный ползунок). */
    @JvmField
    val switchExpressiveColors =
        addConfig("OEAppearanceSwitchExpressiveColors", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun switchExpressiveColors(): Boolean {
        ensureLoaded()
        return switchExpressiveColors.Bool()
    }

    /** Шрифт Ndot для названий заголовков, окон, плеера и настроек. */
    @JvmField
    val ndotFontHeaders =
        addConfig("OEAppearanceNdotFontHeaders", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun ndotFontHeaders(): Boolean {
        ensureLoaded()
        return ndotFontHeaders.Bool()
    }

    /** Радиус карточек-секций, dp. Применяется ко всем спискам через RecyclerListView.setSections(). */
    @JvmField
    val sectionRadius =
        addConfig("OEAppearanceSectionRadius", ConfigItem.configTypeInt, 20)

    /** Отдельные заголовки секций. Только UI. */
    @JvmField
    val separateHeaders =
        addConfig("OEAppearanceSeparateHeaders", ConfigItem.configTypeBool, true)

    /** Стиль разделителя: 0 — скрыт, 1 — линия, 2 — сегменты. 0/1 привязаны к NaConfig.hideDividers, 2 — только UI. */
    @JvmField
    val dividerStyle =
        addConfig("OEAppearanceDividerStyle", ConfigItem.configTypeInt, 1)

    /** Стиль стеклянного контура: 0 — блик, 1 — сплошной, 2 — скрыт. Только UI. */
    @JvmField
    val glassOutlineStyle =
        addConfig(object : ConfigItem("OEAppearanceGlassOutlineStyle", ConfigItem.configTypeInt, 2) {
            override fun setConfigInt(v: Int) {
                val changed = Int() != v
                super.setConfigInt(v)
                if (changed) GlassOutlineStyle.dispatchChange()
            }
        })

    /** Стеклянное меню сообщения. Дефолт true, как в exteraGram (BooleanPref(1)). */
    @JvmField
    val glassMessageMenu =
        addConfig("OEAppearanceGlassMessageMenu", ConfigItem.configTypeBool, true)

    @JvmField
    val liquidGlassNavBar =
        addConfig("OEAppearanceLiquidGlassNavBar", ConfigItem.configTypeBool, false)

    @JvmField
    val liquidGlassFab =
        addConfig("OEAppearanceLiquidGlassFab", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun liquidGlassNavBar(): Boolean {
        ensureLoaded()
        return liquidGlassNavBar.Bool()
    }

    @JvmStatic
    fun liquidGlassFab(): Boolean {
        ensureLoaded()
        return liquidGlassFab.Bool()
    }

    @JvmStatic
    fun glassMessageMenu(): Boolean {
        ensureLoaded()
        return glassMessageMenu.Bool()
    }

    @JvmStatic
    fun glassOutlineStyle(): Int {
        ensureLoaded()
        return glassOutlineStyle.Int()
    }

    /** Стиль кнопок действий в профиле (Material Design 3). */
    @JvmField
    val newProfileActionsStyle =
        addConfig("OEAppearanceNewProfileActionsStyle", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun newProfileActionsStyle(): Boolean {
        ensureLoaded()
        return newProfileActionsStyle.Bool()
    }

    /** Стиль размытия шапки: 0 — обычное, 1 — прогрессивное (API 33+), 2 — градиент. */
    @JvmField
    val headerBlurStyle =
        addConfig("OEAppearanceHeaderBlurStyle", ConfigItem.configTypeInt, 1)

    @JvmStatic
    fun headerBlurStyle(): Int {
        ensureLoaded()
        return headerBlurStyle.Int()
    }

    const val GLASS_MESSAGES_OPACITY_MIN = 5
    const val GLASS_MESSAGES_OPACITY_MAX = 85
    const val GLASS_MESSAGES_OPACITY_DEFAULT = 28

    const val GLASS_MESSAGES_REFRACTION_MIN = 0
    const val GLASS_MESSAGES_REFRACTION_MAX = 100
    const val GLASS_MESSAGES_REFRACTION_DEFAULT = 50

    const val GLASS_MESSAGES_STROKE_MIN = 0
    const val GLASS_MESSAGES_STROKE_MAX = 30
    const val GLASS_MESSAGES_STROKE_DEFAULT = 14

    /** Стеклянные полупрозрачные сообщения (матовое стекло по глобальному стилю размытия) */
    @JvmField
    val glassMessages =
        addConfig("OEAppearanceGlassMessages", ConfigItem.configTypeBool, false)

    /** Прозрачность / матовость стеклянных сообщений (5%..85%) */
    @JvmField
    val glassMessagesOpacity =
        addConfig("OEAppearanceGlassMessagesOpacity", ConfigItem.configTypeInt, GLASS_MESSAGES_OPACITY_DEFAULT)

    /** Рассеивание и преломление света на гранях стеклянных сообщений (0%..100%) */
    @JvmField
    val glassMessagesRefraction =
        addConfig("OEAppearanceGlassMessagesRefraction", ConfigItem.configTypeInt, GLASS_MESSAGES_REFRACTION_DEFAULT)

    /** Толщина обводки стеклянных сообщений в десятых долях dp (0..30 -> 0.0dp..3.0dp) */
    @JvmField
    val glassMessagesStrokeWidth =
        addConfig("OEAppearanceGlassMessagesStrokeWidth", ConfigItem.configTypeInt, GLASS_MESSAGES_STROKE_DEFAULT)

    /** Своё изображение для фона пузырьков сообщений (путь к файлу) */
    @JvmField
    val customMessageBubbleBg =
        addConfig("OEAppearanceCustomMessageBubbleBg", ConfigItem.configTypeString, "")

    @JvmStatic
    fun customMessageBubbleBg(): String {
        ensureLoaded()
        return customMessageBubbleBg.String() ?: ""
    }

    @JvmStatic
    fun hasCustomMessageBubbleBg(): Boolean {
        val p = customMessageBubbleBg()
        return p.isNotEmpty() && java.io.File(p).exists()
    }

    @JvmStatic
    fun glassMessages(): Boolean {
        ensureLoaded()
        return glassMessages.Bool()
    }

    @JvmStatic
    fun glassMessagesOpacity(): Int {
        ensureLoaded()
        val v = glassMessagesOpacity.Int()
        if (v in GLASS_MESSAGES_OPACITY_MIN..GLASS_MESSAGES_OPACITY_MAX) {
            return v
        }
        return GLASS_MESSAGES_OPACITY_DEFAULT
    }

    @JvmStatic
    fun glassMessagesRefraction(): Int {
        ensureLoaded()
        val v = glassMessagesRefraction.Int()
        if (v in GLASS_MESSAGES_REFRACTION_MIN..GLASS_MESSAGES_REFRACTION_MAX) {
            return v
        }
        return GLASS_MESSAGES_REFRACTION_DEFAULT
    }

    @JvmStatic
    fun glassMessagesStrokeWidth(): Int {
        ensureLoaded()
        val v = glassMessagesStrokeWidth.Int()
        if (v in GLASS_MESSAGES_STROKE_MIN..GLASS_MESSAGES_STROKE_MAX) {
            return v
        }
        return GLASS_MESSAGES_STROKE_DEFAULT
    }

    // ---- 3D-эффект скролла списков и чатов (Cylinder 3D Scroll) ----

    const val CHAT_3D_SCROLL_ANGLE_MIN = 5
    const val CHAT_3D_SCROLL_ANGLE_MAX = 60
    const val CHAT_3D_SCROLL_ANGLE_DEFAULT = 25

    const val CHAT_3D_SCROLL_SIZE_MIN = 25
    const val CHAT_3D_SCROLL_SIZE_MAX = 200
    const val CHAT_3D_SCROLL_SIZE_DEFAULT = 100

    const val CHAT_3D_SCROLL_SUBTLE = 0
    const val CHAT_3D_SCROLL_MEDIUM = 1
    const val CHAT_3D_SCROLL_STRONG = 2

    /** 3D-эффект цилиндрического скролла списков и чатов */
    @JvmField
    val chat3dScroll =
        addConfig("OEAppearanceChat3dScroll", ConfigItem.configTypeBool, false)

    /** Сила 3D-эффекта наклона (legacy-индекс для обратной совместимости) */
    @JvmField
    val chat3dScrollIntensity =
        addConfig("OEAppearanceChat3dScrollIntensity", ConfigItem.configTypeInt, CHAT_3D_SCROLL_MEDIUM)

    /** Угол 3D-эффекта наклона в градусах (настраивается слайдером 5°..60°) */
    @JvmField
    val chat3dScrollAngle =
        addConfig("OEAppearanceChat3dScrollAngle", ConfigItem.configTypeInt, CHAT_3D_SCROLL_ANGLE_DEFAULT)

    /** Размер/глубина зоны 3D-эффекта в процентах (25%..200%) */
    @JvmField
    val chat3dScrollSize =
        addConfig("OEAppearanceChat3dScrollSize", ConfigItem.configTypeInt, CHAT_3D_SCROLL_SIZE_DEFAULT)

    @JvmStatic
    fun chat3dScroll(): Boolean {
        ensureLoaded()
        return chat3dScroll.Bool()
    }

    @JvmStatic
    fun chat3dScrollAngle(): Int {
        ensureLoaded()
        val v = chat3dScrollAngle.Int()
        if (v in CHAT_3D_SCROLL_ANGLE_MIN..CHAT_3D_SCROLL_ANGLE_MAX) {
            return v
        }
        return CHAT_3D_SCROLL_ANGLE_DEFAULT
    }

    @JvmStatic
    fun chat3dScrollIntensity(): Int {
        ensureLoaded()
        return chat3dScrollIntensity.Int()
    }

    @JvmStatic
    fun chat3dScrollMaxAngle(): Float {
        ensureLoaded()
        return chat3dScrollAngle().toFloat()
    }

    @JvmStatic
    fun chat3dScrollSize(): Int {
        ensureLoaded()
        val v = chat3dScrollSize.Int()
        if (v in CHAT_3D_SCROLL_SIZE_MIN..CHAT_3D_SCROLL_SIZE_MAX) {
            return v
        }
        return CHAT_3D_SCROLL_SIZE_DEFAULT
    }

    // ---- Папки-чипсы Material 3 ----

    @JvmField
    val chipFoldersEnabled = addConfig("OEAppearanceChipFoldersEnabled", ConfigItem.configTypeBool, false)
    @JvmField
    val chipFoldersStyle = addConfig("OEAppearanceChipFoldersStyle", ConfigItem.configTypeInt, 0)
    @JvmField
    val chipFoldersShape = addConfig("OEAppearanceChipFoldersShape", ConfigItem.configTypeInt, 5)
    @JvmField
    val chipFoldersSize = addConfig("OEAppearanceChipFoldersSize", ConfigItem.configTypeInt, 1)
    @JvmField
    val chipFoldersSpacing = addConfig("OEAppearanceChipFoldersSpacing", ConfigItem.configTypeInt, 1)
    @JvmField
    val chipFoldersAnim = addConfig("OEAppearanceChipFoldersAnim", ConfigItem.configTypeInt, 0)
    @JvmField
    val chipFoldersAnimSpeed = addConfig("OEAppearanceChipFoldersAnimSpeed", ConfigItem.configTypeInt, 100)
    @JvmField
    val chipFoldersMd3Colors = addConfig("OEAppearanceChipFoldersMd3Colors", ConfigItem.configTypeBool, true)
    @JvmField
    val chipFoldersScrollDivider = addConfig("OEAppearanceChipFoldersScrollDivider", ConfigItem.configTypeBool, true)
    @JvmField
    val chipFoldersRadiusActive = addConfig("OEAppearanceChipFoldersRadiusActive", ConfigItem.configTypeInt, 20)
    @JvmField
    val chipFoldersRadiusInactive = addConfig("OEAppearanceChipFoldersRadiusInactive", ConfigItem.configTypeInt, 20)
    @JvmField
    val chipFoldersRadiusCustomActive = addConfig("OEAppearanceChipFoldersRadiusCustomActive", ConfigItem.configTypeInt, 11)
    @JvmField
    val chipFoldersRadiusOuter = addConfig("OEAppearanceChipFoldersRadiusOuter", ConfigItem.configTypeInt, 20)
    @JvmField
    val chipFoldersRadiusInner = addConfig("OEAppearanceChipFoldersRadiusInner", ConfigItem.configTypeInt, 8)
    @JvmField
    val chipFoldersRadiusAltActive = addConfig("OEAppearanceChipFoldersRadiusAltActive", ConfigItem.configTypeInt, 20)
    @JvmField
    val chipFoldersRadiusAltOuter = addConfig("OEAppearanceChipFoldersRadiusAltOuter", ConfigItem.configTypeInt, 20)
    @JvmField
    val chipFoldersCustomHeight = addConfig("OEAppearanceChipFoldersCustomHeight", ConfigItem.configTypeInt, 48)
    @JvmField
    val chipFoldersCustomSpacing = addConfig("OEAppearanceChipFoldersCustomSpacing", ConfigItem.configTypeInt, 6)
    @JvmField
    val chipFoldersBarBottomPadding = addConfig("OEAppearanceChipFoldersBarBottomPadding", ConfigItem.configTypeInt, 0)
    @JvmField
    val chipFoldersListTopPadding = addConfig("OEAppearanceChipFoldersListTopPadding", ConfigItem.configTypeInt, 5)
    @JvmField
    val chipFoldersColorActive = addConfig("OEAppearanceChipFoldersColorActive", ConfigItem.configTypeInt, 0)
    @JvmField
    val chipFoldersColorInactive = addConfig("OEAppearanceChipFoldersColorInactive", ConfigItem.configTypeInt, 0)
    @JvmField
    val chipFoldersColorTextActive = addConfig("OEAppearanceChipFoldersColorTextActive", ConfigItem.configTypeInt, 0)
    @JvmField
    val chipFoldersColorTextInactive = addConfig("OEAppearanceChipFoldersColorTextInactive", ConfigItem.configTypeInt, 0)

    // ---- Material Design 3 ----
    // switchStyle и sliderStyle уже есть у NagramX (NaConfig, дефолт 2 = MD3) — не дублируем.

    /** M3-индикаторы загрузки. Дефолт true, как в exteraGram. */
    @JvmField
    val newLoadingStyle =
        addConfig("OEAppearanceNewLoadingStyle", ConfigItem.configTypeBool, true)

    /** M3-шапка чата. Дефолт false, как в exteraGram. */
    @JvmField
    val newChatHeaderStyle =
        addConfig("OEAppearanceNewChatHeaderStyle", ConfigItem.configTypeBool, false)

    /** M3-нижняя панель вкладок. Дефолт false, как в exteraGram. */
    @JvmField
    val newNavigationBarStyle =
        addConfig("OEAppearanceNewNavigationBarStyle", ConfigItem.configTypeBool, false)

    @JvmField
    val m3ListItems =
        addConfig("OEAppearanceM3ListItems", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun m3ListItems(): Boolean {
        ensureLoaded()
        return m3ListItems.Bool()
    }

    @JvmStatic
    fun newLoadingStyle(): Boolean {
        ensureLoaded()
        return newLoadingStyle.Bool()
    }

    @JvmStatic
    fun newChatHeaderStyle(): Boolean {
        ensureLoaded()
        return newChatHeaderStyle.Bool()
    }

    @JvmStatic
    fun newNavigationBarStyle(): Boolean {
        ensureLoaded()
        return newNavigationBarStyle.Bool()
    }

    @JvmField
    val md3Player =
        addConfig("OEAppearanceMd3Player", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun md3Player(): Boolean {
        ensureLoaded()
        return md3Player.Bool()
    }

    @JvmField
    val md3MiniPlayer =
        addConfig("OEAppearanceMd3MiniPlayer", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun md3MiniPlayer(): Boolean {
        ensureLoaded()
        return md3MiniPlayer.Bool()
    }

    @JvmField
    val md3QrScanner =
        addConfig("OEAppearanceMd3QrScanner", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun md3QrScanner(): Boolean {
        ensureLoaded()
        return md3QrScanner.Bool()
    }

    @JvmField
    val md3Dictation =
        addConfig("OEAppearanceMd3Dictation", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun md3Dictation(): Boolean {
        ensureLoaded()
        return md3Dictation.Bool()
    }

    @JvmField
    val localPremiumFolderIcons =
        addConfig("OEAppearanceLocalPremiumFolderIcons", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun localPremiumFolderIcons(): Boolean {
        ensureLoaded()
        return localPremiumFolderIcons.Bool()
    }

    @JvmField
    val lrclibAllowed =
        addConfig("OEPlayerLrclibAllowed", ConfigItem.configTypeBool, false)

    // ---- Стиль и визуальный редактор плеера (exteraless MD3) ----

    @JvmField
    val playerCoverStyle = addConfig("OEPlayerCoverStyle", ConfigItem.configTypeInt, 0)

    @JvmField
    val playerCoverSize = addConfig("OEPlayerCoverSize", ConfigItem.configTypeInt, 100)

    @JvmField
    val playerCoverRadius = addConfig("OEPlayerCoverRadius", ConfigItem.configTypeInt, 28)

    @JvmField
    val playerDiscSpin = addConfig("OEPlayerDiscSpin", ConfigItem.configTypeBool, true)

    @JvmField
    val playerCoverSwipe = addConfig("OEPlayerCoverSwipe", ConfigItem.configTypeBool, true)

    @JvmField
    val playerTitleAlign = addConfig("OEPlayerTitleAlign", ConfigItem.configTypeInt, 0)

    @JvmField
    val playerTitleSize = addConfig("OEPlayerTitleSize", ConfigItem.configTypeInt, 1)

    @JvmField
    val playerTitleAbove = addConfig("OEPlayerTitleAbove", ConfigItem.configTypeBool, false)

    @JvmField
    val playerOrder = addConfig("OEPlayerOrder", ConfigItem.configTypeString, "")

    @JvmField
    val playerShowActions = addConfig("OEPlayerShowActions", ConfigItem.configTypeBool, true)

    @JvmField
    val playerShowModes = addConfig("OEPlayerShowModes", ConfigItem.configTypeBool, true)

    @JvmField
    val playerShowLike = addConfig("OEPlayerShowLike", ConfigItem.configTypeBool, true)

    @JvmField
    val playerShowSource = addConfig("OEPlayerShowSource", ConfigItem.configTypeBool, true)

    @JvmField
    val playerWavy = addConfig("OEPlayerWavy", ConfigItem.configTypeBool, true)

    @JvmField
    val playerControlsSize = addConfig("OEPlayerControlsSize", ConfigItem.configTypeInt, 1)

    @JvmField
    val playerActionsStyle = addConfig("OEPlayerActionsStyle", ConfigItem.configTypeInt, 0)

    @JvmField
    val playerColors = addConfig("OEPlayerColors", ConfigItem.configTypeInt, 0)

    @JvmField
    val playerBackground = addConfig("OEPlayerBackground", ConfigItem.configTypeInt, 0)

    @JvmField
    val playerCoverExtend = addConfig("OEPlayerCoverExtend", ConfigItem.configTypeBool, true)

    @JvmField
    val playerMiniCover = addConfig("OEPlayerMiniCover", ConfigItem.configTypeInt, 0)

    @JvmField
    val playerMiniShape = addConfig("OEPlayerMiniShape", ConfigItem.configTypeInt, 0)

    @JvmField
    val playerMiniProgress = addConfig("OEPlayerMiniProgress", ConfigItem.configTypeInt, 0)

    @JvmField
    val playerMiniColors = addConfig("OEPlayerMiniColors", ConfigItem.configTypeInt, 1)

    @JvmField
    val playerMiniCompact = addConfig("OEPlayerMiniCompact", ConfigItem.configTypeBool, false)

    @JvmField
    val playerMiniArtist = addConfig("OEPlayerMiniArtist", ConfigItem.configTypeBool, true)

    @JvmField
    val playerMiniPrevious = addConfig("OEPlayerMiniPrevious", ConfigItem.configTypeBool, false)

    @JvmField
    val playerMiniNext = addConfig("OEPlayerMiniNext", ConfigItem.configTypeBool, true)

    @JvmField
    val playerMiniClose = addConfig("OEPlayerMiniClose", ConfigItem.configTypeBool, true)

    /** Волнистая линия прогресса в мини-плеере: по умолчанию true. */
    @JvmField
    val playerMiniWavy = addConfig("OEPlayerMiniWavy", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerMiniWavy(): Boolean {
        ensureLoaded()
        return playerMiniWavy.Bool()
    }

    @JvmField
    val playerMiniTop = addConfig("OEPlayerMiniTop", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerStyleItems(): List<ConfigItem> {
        ensureLoaded()
        return listOf(
            playerCoverStyle, playerCoverSize, playerCoverRadius, playerDiscSpin, playerCoverSwipe,
            playerTitleAlign, playerTitleSize, playerTitleAbove, playerOrder, playerShowActions,
            playerShowModes, playerShowLike, playerShowSource, playerWavy, playerControlsSize, playerActionsStyle,
            playerColors, playerBackground, playerCoverExtend, playerMiniCover, playerMiniShape, playerMiniProgress,
            playerMiniColors, playerMiniCompact, playerMiniArtist, playerMiniPrevious, playerMiniNext,
            playerMiniClose, playerWaveAmplitude, playerWaveSpeed
        )
    }

    // ---- Расширенные настройки плеера (MetroList / Material 3) ----

    /** Стиль фона плеера: 0 — Следовать теме / Цвет обложки, 1 — Размытая обложка, 2 — Градиент. */
    @JvmField
    val playerBackgroundStyle =
        addConfig("OEAppearancePlayerBackgroundStyle", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun playerBackgroundStyle(): Int {
        ensureLoaded()
        return playerBackgroundStyle.Int()
    }

    /** Стиль ползунка: 0 — Волнистый (M3/Android 13+), 1 — Прямой. */
    @JvmField
    val playerSeekbarStyle =
        addConfig("OEAppearancePlayerSeekbarStyle", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun playerSeekbarStyle(): Int {
        ensureLoaded()
        return playerSeekbarStyle.Int()
    }

    @JvmField
    val playerActionButtons = addConfig("OEPlayerActionButtons", ConfigItem.configTypeString, "speed,lyrics,playlist,sleep,queue")

    @JvmStatic
    fun playerActionButtons(): String {
        ensureLoaded()
        val s = playerActionButtons.String()
        return if (s.isNullOrEmpty()) "speed,lyrics,playlist,sleep,queue" else s
    }

    @JvmField
    val playerSeekbarIndicator = addConfig("OEPlayerSeekbarIndicator", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun playerSeekbarIndicator(): Int {
        ensureLoaded()
        return playerSeekbarIndicator.Int()
    }

    @JvmField
    val playerSeekbarThickness = addConfig("OEPlayerSeekbarThickness", ConfigItem.configTypeInt, 4)

    @JvmStatic
    fun playerSeekbarThickness(): Int {
        ensureLoaded()
        val v = playerSeekbarThickness.Int()
        return if (v in 2..16) v else 4
    }

    /** Высота волны для WavySeekBar (в dp): по умолчанию 4 dp. */
    @JvmField
    val playerWaveAmplitude = addConfig("OEPlayerWaveAmplitude", ConfigItem.configTypeInt, 4)

    @JvmStatic
    fun playerWaveAmplitude(): Int {
        ensureLoaded()
        val v = playerWaveAmplitude.Int()
        return if (v in 1..16) v else 4
    }

    /** Скорость анимации волны: по умолчанию 6. */
    @JvmField
    val playerWaveSpeed = addConfig("OEPlayerWaveSpeed", ConfigItem.configTypeInt, 6)

    @JvmStatic
    fun playerWaveSpeed(): Int {
        ensureLoaded()
        val v = playerWaveSpeed.Int()
        return if (v in 1..20) v else 6
    }

    /** Включает MD3 / волнистый прогресс-бар на аудиосообщениях (музыке) в чатах. */
    @JvmField
    val chatMediaSeekbarEnabled = addConfig("OEAppearanceChatMediaSeekbarEnabled", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun chatMediaSeekbarEnabled(): Boolean {
        ensureLoaded()
        return chatMediaSeekbarEnabled.Bool()
    }

    /** Включает MD3 / волнистый прогресс-бар в классическом аудиоплеере. */
    @JvmField
    val classicPlayerSeekbarEnabled = addConfig("OEAppearanceClassicPlayerSeekbarEnabled", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun classicPlayerSeekbarEnabled(): Boolean {
        ensureLoaded()
        return classicPlayerSeekbarEnabled.Bool()
    }

    /** Стиль линии для медиа в чатах и классического плеера: 0 = волнистая (MD3), 1 = прямая MD3. */
    @JvmField
    val mediaSeekbarStyle = addConfig("OEAppearanceMediaSeekbarStyle", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun mediaSeekbarStyle(): Int {
        ensureLoaded()
        val v = mediaSeekbarStyle.Int()
        return if (v in 0..1) v else 0
    }

    /** Индикатор для медиа в чатах и классического плеера: 0 = чёрточка, 1 = кружочек, 2 = без всего. */
    @JvmField
    val mediaSeekbarIndicator = addConfig("OEAppearanceMediaSeekbarIndicator", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun mediaSeekbarIndicator(): Int {
        ensureLoaded()
        val v = mediaSeekbarIndicator.Int()
        return if (v in 0..2) v else 0
    }


    /** Толщина слайдеров MD3 (SeekBarView): по умолчанию 8 dp. */
    @JvmField
    val sliderThickness = addConfig("OEAppearanceSliderThickness", ConfigItem.configTypeInt, 8)

    @JvmStatic
    fun sliderThickness(): Int {
        ensureLoaded()
        val v = sliderThickness.Int()
        return v.coerceIn(2, 24)
    }

    /** Размер тумблеров (Switch) в процентах: 70..130, по умолчанию 100. */
    @JvmField
    val switchSize = addConfig("OEAppearanceSwitchSize", ConfigItem.configTypeInt, 100)

    @JvmStatic
    fun switchSize(): Int {
        ensureLoaded()
        return switchSize.Int().coerceIn(70, 130)
    }

    // ---- QR-код (MD3 и кастомизация) ----

    const val QR_SHAPE_ROUNDED = 0
    const val QR_SHAPE_DOTS = 1
    const val QR_SHAPE_SQUIRCLE = 2
    const val QR_SHAPE_DIAMOND = 3
    const val QR_SHAPE_SQUARE = 4

    const val QR_COLOR_MONET_PRIMARY = 0
    const val QR_COLOR_MONET_SECONDARY = 1
    const val QR_COLOR_MONET_TERTIARY = 2
    const val QR_COLOR_THEME_ACCENT = 3
    const val QR_COLOR_SCENE_DEFAULT = 4

    @JvmField
    val md3QrShare =
        addConfig("OEAppearanceMd3QrShare", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun md3QrShare(): Boolean {
        ensureLoaded()
        return md3QrShare.Bool()
    }

    @JvmField
    val freeQrPremium =
        addConfig("OEAppearanceFreeQrPremium", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun freeQrPremium(): Boolean {
        ensureLoaded()
        return freeQrPremium.Bool()
    }

    @JvmField
    val md3QrCode =
        addConfig("OEAppearanceMd3QrCode", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun md3QrCode(): Boolean {
        ensureLoaded()
        return md3QrCode.Bool()
    }

    @JvmField
    val md3QrShape =
        addConfig("OEAppearanceMd3QrShape", ConfigItem.configTypeInt, Md3AvatarShapes.SHAPE_SQUARE)

    @JvmStatic
    fun md3QrShape(): Int {
        ensureLoaded()
        val s = md3QrShape.Int()
        return if (s in 0 until Md3AvatarShapes.SHAPES_COUNT) s else Md3AvatarShapes.SHAPE_SQUARE
    }

    @JvmField
    val md3QrPixelShape =
        addConfig("OEAppearanceMd3QrPixelShape", ConfigItem.configTypeInt, QR_SHAPE_ROUNDED)

    @JvmStatic
    fun md3QrPixelShape(): Int {
        ensureLoaded()
        val s = md3QrPixelShape.Int()
        return if (s in 0..4) s else QR_SHAPE_ROUNDED
    }

    @JvmField
    val md3QrColorSource =
        addConfig("OEAppearanceMd3QrColorSource", ConfigItem.configTypeInt, QR_COLOR_MONET_PRIMARY)

    @JvmStatic
    fun md3QrColorSource(): Int {
        ensureLoaded()
        val c = md3QrColorSource.Int()
        return if (c in 0..4) c else QR_COLOR_MONET_PRIMARY
    }

    @JvmField
    val md3QrTopRightShape =
        addConfig("OEAppearanceMd3QrTopRightShape", ConfigItem.configTypeInt, Md3AvatarShapes.SHAPE_CLOVER_4)

    @JvmStatic
    fun md3QrTopRightShape(): Int {
        ensureLoaded()
        val s = md3QrTopRightShape.Int()
        return if (s in 0 until Md3AvatarShapes.SHAPES_COUNT) s else Md3AvatarShapes.SHAPE_CLOVER_4
    }

    @JvmField
    val md3QrBottomLeftShape =
        addConfig("OEAppearanceMd3QrBottomLeftShape", ConfigItem.configTypeInt, Md3AvatarShapes.SHAPE_BURST)

    @JvmStatic
    fun md3QrBottomLeftShape(): Int {
        ensureLoaded()
        val s = md3QrBottomLeftShape.Int()
        return if (s in 0 until Md3AvatarShapes.SHAPES_COUNT) s else Md3AvatarShapes.SHAPE_BURST
    }

    @JvmStatic
    fun getMd3QrColor(): Int {
        if (!md3QrCode()) return 0
        val source = md3QrColorSource()
        if (source == QR_COLOR_SCENE_DEFAULT) return 0
        return when (source) {
            QR_COLOR_MONET_PRIMARY -> {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    tw.nekomimi.nekogram.helpers.MonetHelper.getColorOrNull("primary")
                        ?: org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_featuredStickers_addButton)
                } else {
                    org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_featuredStickers_addButton)
                }
            }
            QR_COLOR_MONET_SECONDARY -> {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    tw.nekomimi.nekogram.helpers.MonetHelper.getColorOrNull("secondary")
                        ?: org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_chats_actionBackground)
                } else {
                    org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_chats_actionBackground)
                }
            }
            QR_COLOR_MONET_TERTIARY -> {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                    tw.nekomimi.nekogram.helpers.MonetHelper.getColorOrNull("tertiary")
                        ?: org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_switchTrackChecked)
                } else {
                    org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_switchTrackChecked)
                }
            }
            QR_COLOR_THEME_ACCENT -> {
                org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_windowBackgroundWhiteBlueHeader)
            }
            else -> 0
        }
    }

    /** Стиль кнопок плеера: 0 — Цвета обложки (динамический), 1 — Акцент темы (Monet). */
    @JvmField
    val playerColorStyle =
        addConfig("OEAppearancePlayerColorStyle", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun playerColorStyle(): Int {
        ensureLoaded()
        return playerColorStyle.Int()
    }

    /** Свайп по обложке влево/вправо для переключения треков. */
    @JvmField
    val playerSwipeTrack =
        addConfig("OEAppearancePlayerSwipeTrack", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerSwipeTrack(): Boolean {
        ensureLoaded()
        return playerSwipeTrack.Bool()
    }

    /** Обрезать обложку под квадратное соотношение (квадрат с радиусом). */
    @JvmField
    val playerCropCover =
        addConfig("OEAppearancePlayerCropCover", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerCropCover(): Boolean {
        ensureLoaded()
        return playerCropCover.Bool()
    }

    /** Не выключать экран при развернутом плеере (FLAG_KEEP_SCREEN_ON). */
    @JvmField
    val playerKeepScreenOn =
        addConfig("OEAppearancePlayerKeepScreenOn", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerKeepScreenOn(): Boolean {
        ensureLoaded()
        return playerKeepScreenOn.Bool()
    }

    const val COVER_SHAPE_DISABLED = -1
    const val COVER_SHAPE_CYCLE = -2
    const val COVER_SHAPE_RANDOM = -3
    const val COVER_SHAPE_FOLLOW = -4

    /** Форма обложки альбома в плеере: -1 (выключено), -2 (циклически), -3 (случайно) или ID фигуры >= 0. */
    @JvmField
    val playerCoverShape =
        addConfig("OEAppearancePlayerCoverShape", ConfigItem.configTypeInt, COVER_SHAPE_CYCLE)

    @JvmStatic
    fun playerCoverShape(): Int {
        ensureLoaded()
        return playerCoverShape.Int()
    }

    /** Форма обложки в мини-плеере: -4 (как в основном плеере), -1 (выключено), -2 (циклически), -3 (случайно) или ID фигуры >= 0. */
    @JvmField
    val playerMiniCoverShape =
        addConfig("OEAppearancePlayerMiniCoverShape", ConfigItem.configTypeInt, COVER_SHAPE_FOLLOW)

    @JvmStatic
    fun playerMiniCoverShape(): Int {
        ensureLoaded()
        return playerMiniCoverShape.Int()
    }

    /** Заменять обложку на видео при обнаружении (Canvas). */
    @JvmField
    val playerVideoCover =
        addConfig("OEAppearancePlayerVideoCover", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerVideoCover(): Boolean {
        ensureLoaded()
        return playerVideoCover.Bool()
    }

    /** Останавливать воспроизведение при отключении звука (громкость 0). */
    @JvmField
    val playerPauseOnMute =
        addConfig("OEAppearancePlayerPauseOnMute", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerPauseOnMute(): Boolean {
        ensureLoaded()
        return playerPauseOnMute.Bool()
    }

    /** Возобновлять воспроизведение при подключении Bluetooth. */
    @JvmField
    val playerResumeOnBluetooth =
        addConfig("OEAppearancePlayerResumeOnBluetooth", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerResumeOnBluetooth(): Boolean {
        ensureLoaded()
        return playerResumeOnBluetooth.Bool()
    }

    /** Плавный переход (кроссфейд) между музыкальными треками. */
    @JvmField
    val playerCrossfade =
        addConfig("OEAppearancePlayerCrossfade", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerCrossfade(): Boolean {
        ensureLoaded()
        return playerCrossfade.Bool()
    }

    /** Длительность кроссфейда в секундах (обратная совместимость). */
    @JvmField
    val playerCrossfadeDuration =
        addConfig("OEAppearancePlayerCrossfadeDuration", ConfigItem.configTypeInt, 3)

    @JvmStatic
    fun playerCrossfadeDuration(): Int {
        return playerCrossfadeFadeOutDuration()
    }

    /** Длительность затухания (Fade Out) кроссфейда в секундах (0..12, по умолчанию 3). */
    @JvmField
    val playerCrossfadeFadeOutDuration =
        addConfig("OEAppearancePlayerCrossfadeFadeOutDuration", ConfigItem.configTypeInt, 3)

    @JvmStatic
    fun playerCrossfadeFadeOutDuration(): Int {
        ensureLoaded()
        val d = playerCrossfadeFadeOutDuration.Int()
        return if (d in 0..12) d else 3
    }

    /** Длительность нарастания (Fade In) кроссфейда в секундах (0..12, по умолчанию 3). */
    @JvmField
    val playerCrossfadeFadeInDuration =
        addConfig("OEAppearancePlayerCrossfadeFadeInDuration", ConfigItem.configTypeInt, 3)

    @JvmStatic
    fun playerCrossfadeFadeInDuration(): Int {
        ensureLoaded()
        val d = playerCrossfadeFadeInDuration.Int()
        return if (d in 0..12) d else 3
    }

    /** Стиль текста песни: 0 — Стандартный, 1 — Выразительная волна (Google Sans Flex). */
    @JvmField
    val playerLyricsStyle =
        addConfig("OEAppearancePlayerLyricsStyle", ConfigItem.configTypeInt, 1)

    @JvmStatic
    fun playerLyricsStyle(): Int {
        ensureLoaded()
        return playerLyricsStyle.Int()
    }

    /** Размер шрифта текста песни: 0 — Нормальный (22sp), 1 — Крупный (26sp), 2 — Огромный (32sp). */
    @JvmField
    val playerLyricsTextSize =
        addConfig("OEAppearancePlayerLyricsTextSize", ConfigItem.configTypeInt, 1)

    @JvmStatic
    fun playerLyricsTextSize(): Int {
        ensureLoaded()
        return playerLyricsTextSize.Int()
    }

    /** Размытие неактивных строк текста (Blur inactive lines, эффект караоке). */
    @JvmField
    val playerLyricsBlur =
        addConfig("OEAppearancePlayerLyricsBlur", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsBlur(): Boolean {
        ensureLoaded()
        return playerLyricsBlur.Bool()
    }

    /** Автоматическая прокрутка текста песни к активной строке. */
    @JvmField
    val playerLyricsAutoScroll =
        addConfig("OEAppearancePlayerLyricsAutoScroll", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsAutoScroll(): Boolean {
        ensureLoaded()
        return playerLyricsAutoScroll.Bool()
    }

    /** Экспериментальный текст (MetroList / Enhanced animation). */
    @JvmField
    val playerLyricsExperimental =
        addConfig("OEAppearancePlayerLyricsExperimental", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsExperimental(): Boolean {
        ensureLoaded()
        return playerLyricsExperimental.Bool()
    }

    /** Расположение текста: 0 — По центру, 1 — Слева. */
    @JvmField
    val playerLyricsAlignment =
        addConfig("OEAppearancePlayerLyricsAlignment", ConfigItem.configTypeInt, 0)

    @JvmStatic
    fun playerLyricsAlignment(): Int {
        ensureLoaded()
        return playerLyricsAlignment.Int()
    }

    /** Разделять по ролям (бэк-вокал). */
    @JvmField
    val playerLyricsSplitRoles =
        addConfig("OEAppearancePlayerLyricsSplitRoles", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsSplitRoles(): Boolean {
        ensureLoaded()
        return playerLyricsSplitRoles.Bool()
    }

    /** Менять текст песни по касанию (Seek to line on tap). */
    @JvmField
    val playerLyricsTapToSeek =
        addConfig("OEAppearancePlayerLyricsTapToSeek", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsTapToSeek(): Boolean {
        ensureLoaded()
        return playerLyricsTapToSeek.Bool()
    }

    /** Скрывать строку состояния в полноэкранном режиме текста. */
    @JvmField
    val playerLyricsHideStatusBar =
        addConfig("OEAppearancePlayerLyricsHideStatusBar", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsHideStatusBar(): Boolean {
        ensureLoaded()
        return playerLyricsHideStatusBar.Bool()
    }

    /** Романизация текста (транслитерация кириллицы/иероглифов). */
    @JvmField
    val playerLyricsRomanize =
        addConfig("OEAppearancePlayerLyricsRomanize", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerLyricsRomanize(): Boolean {
        ensureLoaded()
        return playerLyricsRomanize.Bool()
    }

    // ---- Провайдеры текстов (MetroList) ----

    @JvmField
    val playerLyricsLrcLib =
        addConfig("OEAppearancePlayerLyricsLrcLib", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsLrcLib(): Boolean {
        ensureLoaded()
        return playerLyricsLrcLib.Bool()
    }

    @JvmField
    val playerLyricsKuGou =
        addConfig("OEAppearancePlayerLyricsKuGou", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsKuGou(): Boolean {
        ensureLoaded()
        return playerLyricsKuGou.Bool()
    }

    @JvmField
    val playerLyricsBetterLyrics =
        addConfig("OEAppearancePlayerLyricsBetterLyrics", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsBetterLyrics(): Boolean {
        ensureLoaded()
        return playerLyricsBetterLyrics.Bool()
    }

    @JvmField
    val playerLyricsPaxsenix =
        addConfig("OEAppearancePlayerLyricsPaxsenix", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsPaxsenix(): Boolean {
        ensureLoaded()
        return playerLyricsPaxsenix.Bool()
    }

    @JvmField
    val playerLyricsLyricsPlus =
        addConfig("OEAppearancePlayerLyricsLyricsPlus", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsLyricsPlus(): Boolean {
        ensureLoaded()
        return playerLyricsLyricsPlus.Bool()
    }

    @JvmField
    val playerLyricsZemer =
        addConfig("OEAppearancePlayerLyricsZemer", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerLyricsZemer(): Boolean {
        ensureLoaded()
        return playerLyricsZemer.Bool()
    }

    @JvmField
    val playerLyricsProviderOrder =
        addConfig("OEAppearancePlayerLyricsProviderOrder", ConfigItem.configTypeString, "BetterLyrics,LrcLib,Paxsenix,LyricsPlus,KuGou,Zemer")

    @JvmStatic
    fun playerLyricsProviderOrder(): String {
        ensureLoaded()
        val s = playerLyricsProviderOrder.String()
        return if (s.isNullOrBlank()) "BetterLyrics,LrcLib,Paxsenix,LyricsPlus,KuGou,Zemer" else s
    }

    @JvmStatic
    fun hasOnlineLyricsProvider(): Boolean {
        ensureLoaded()
        return playerLyricsLrcLib.Bool() ||
                playerLyricsBetterLyrics.Bool() ||
                playerLyricsPaxsenix.Bool() ||
                playerLyricsLyricsPlus.Bool() ||
                playerLyricsKuGou.Bool() ||
                playerLyricsZemer.Bool()
    }

    // ---- Перевод текста песни (привязан к переводчику чатов) ----

    @JvmField
    val playerLyricsTranslate =
        addConfig("OEAppearancePlayerLyricsTranslate", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun playerLyricsTranslate(): Boolean {
        ensureLoaded()
        return playerLyricsTranslate.Bool()
    }

    @JvmField
    val playerLyricsAudioRecognition =
        addConfig("OEAppearancePlayerLyricsAudioRecognition", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun playerLyricsAudioRecognition(): Boolean {
        ensureLoaded()
        return playerLyricsAudioRecognition.Bool()
    }

    @JvmField
    val songrecFetchCover =
        addConfig("OEAppearanceSongrecFetchCover", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun songrecFetchCover(): Boolean {
        ensureLoaded()
        return songrecFetchCover.Bool()
    }

    @JvmField
    val lyricsSongrecCover = songrecFetchCover

    @JvmStatic
    fun lyricsSongrecCover(): Boolean {
        return songrecFetchCover()
    }

    @JvmField
    val songrecBackgroundRecognition =
        addConfig("OEAppearanceSongrecBackgroundRecognition", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun songrecBackgroundRecognition(): Boolean {
        ensureLoaded()
        return songrecBackgroundRecognition.Bool()
    }

    @JvmField
    val profileMusicCard =
        addConfig("OEAppearanceProfileMusicCard", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun profileMusicCard(): Boolean {
        ensureLoaded()
        return profileMusicCard.Bool()
    }

    /** Широкая нижняя панель как в Telegram iOS. Уступает M3-панели, если включены обе. */
    @JvmField
    val iosNavigationBarStyle =
        addConfig("OEAppearanceIosNavigationBarStyle", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun iosNavigationBarStyle(): Boolean {
        ensureLoaded()
        return iosNavigationBarStyle.Bool()
    }

    @JvmField
    val iosFirstFolderOnTabTap =
        addConfig("OEAppearanceIosFirstFolderOnTabTap", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun iosFirstFolderOnTabTap(): Boolean {
        ensureLoaded()
        return iosFirstFolderOnTabTap.Bool()
    }

    @JvmField
    val iosChatHeader =
        addConfig("OEAppearanceIosChatHeader", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun iosChatHeader(): Boolean {
        ensureLoaded()
        return iosChatHeader.Bool()
    }

    // ---- AI-функции Telegram ----

    /** Прячет кнопку AI-редактора в поле ввода, вложениях и подписи к медиа. */
    @JvmField
    val hideAiEditor =
        addConfig("OEAppearanceHideAiEditor", ConfigItem.configTypeBool, false)

    /** Прячет кнопку «саммари» на сообщении. */
    @JvmField
    val hideMessageSummary =
        addConfig("OEAppearanceHideMessageSummary", ConfigItem.configTypeBool, false)

    /** Прячет блок «Cocoon AI Summary» в Instant View. */
    @JvmField
    val hideIvSummary =
        addConfig("OEAppearanceHideIvSummary", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun hideAiEditor(): Boolean {
        ensureLoaded()
        return hideAiEditor.Bool()
    }

    @JvmStatic
    fun hideMessageSummary(): Boolean {
        ensureLoaded()
        return hideMessageSummary.Bool()
    }

    @JvmStatic
    fun hideIvSummary(): Boolean {
        ensureLoaded()
        return hideIvSummary.Bool()
    }

    // ---- Боковое меню ----

    /** Своя шторка бокового меню вместо стоковой. Дефолт false, как в exteraGram. */
    @JvmField
    val navigationDrawer =
        addConfig("OEAppearanceNavigationDrawer", ConfigItem.configTypeBool, false)

    /** Иммерсивная анимация открытия шторки. Дефолт false, как в exteraGram. */
    @JvmField
    val immersiveDrawerAnimation =
        addConfig("OEAppearanceImmersiveDrawer", ConfigItem.configTypeBool, false)

    /** Порядок и видимость пунктов бокового меню, сериализованный список id. */
    @JvmField
    val mainMenuLayout =
        addConfig("OEAppearanceMainMenuLayout", ConfigItem.configTypeString, "")

    // ---- Лента ----

    /**
     * Показывать ленту нижней вкладкой — на месте вкладки «Контакты».
     * Дефолт false, как в exteraGram (BooleanPref(0)).
     */
    @JvmField
    val showFeedTab = addConfig("OEAppearanceShowFeedTab", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun showFeedTab(): Boolean {
        ensureLoaded()
        return showFeedTab.Bool()
    }

    /** Счётчик непрочитанных постов на вкладке ленты. */
    @JvmField
    val showFeedUnreadCounter =
        addConfig("OEAppearanceFeedUnreadCounter", ConfigItem.configTypeBool, true)

    @JvmStatic
    fun showFeedUnreadCounter(): Boolean {
        ensureLoaded()
        return showFeedUnreadCounter.Bool()
    }

    /** Скрыть аватарки каналов в ленте */
    @JvmField
    val hideFeedChannelAvatars =
        addConfig("OEAppearanceFeedHideChannelAvatars", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun hideFeedChannelAvatars(): Boolean {
        ensureLoaded()
        return hideFeedChannelAvatars.Bool()
    }

    /** Скрыть вкладку Аккаунты в корне настроек */
    @JvmField
    val hideSettingsAccounts =
        addConfig("OEAppearanceHideSettingsAccounts", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun hideSettingsAccounts(): Boolean {
        ensureLoaded()
        return hideSettingsAccounts.Bool()
    }

    @JvmStatic
    fun navigationDrawer(): Boolean {
        ensureLoaded()
        return navigationDrawer.Bool()
    }

    @JvmStatic
    fun immersiveDrawerAnimation(): Boolean {
        ensureLoaded()
        return immersiveDrawerAnimation.Bool()
    }

    // ---- Геттеры для Java (в том числе для горячих мест отрисовки) ----

    @JvmStatic
    fun avatarCorners(): Int {
        ensureLoaded()
        return avatarCorners.Int()
    }

    @JvmStatic
    fun singleCornerRadius(): Boolean {
        ensureLoaded()
        return singleCornerRadius.Bool()
    }

    @JvmStatic
    fun avatarShapeUsers(): Int {
        ensureLoaded()
        return avatarShapeUsers.Int()
    }

    @JvmStatic
    fun avatarShapeBots(): Int {
        ensureLoaded()
        return avatarShapeBots.Int()
    }

    @JvmStatic
    fun avatarShapeGroups(): Int {
        ensureLoaded()
        return avatarShapeGroups.Int()
    }

    @JvmStatic
    fun avatarShapeChannels(): Int {
        ensureLoaded()
        return avatarShapeChannels.Int()
    }

    @JvmStatic
    fun avatarShapeSelf(): Int {
        ensureLoaded()
        return avatarShapeSelf.Int()
    }

    @JvmStatic
    fun mediaGroupCarousel(): Boolean {
        ensureLoaded()
        return mediaGroupCarousel.Bool()
    }

    @JvmField
    val avatarShapesById =
        addConfig("OEAppearanceAvatarShapesById", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun avatarShapesById(): Boolean {
        ensureLoaded()
        return avatarShapesById.Bool()
    }

    @JvmStatic
    @JvmOverloads
    fun getAvatarShape(peerType: Int, peerId: Long = 0L): Int {
        ensureLoaded()
        val typeShape = when (peerType) {
            Md3AvatarShapes.PEER_TYPE_BOT -> avatarShapeBots.Int()
            Md3AvatarShapes.PEER_TYPE_GROUP -> avatarShapeGroups.Int()
            Md3AvatarShapes.PEER_TYPE_CHANNEL -> avatarShapeChannels.Int()
            Md3AvatarShapes.PEER_TYPE_SELF -> avatarShapeSelf.Int()
            else -> avatarShapeUsers.Int()
        }
        if (typeShape != 0) {
            return typeShape
        }
        if (avatarShapesById.Bool() && peerId != 0L && peerType != Md3AvatarShapes.PEER_TYPE_SELF) {
            val absId = Math.abs(peerId)
            return (absId % (Md3AvatarShapes.SHAPES_COUNT - 1).toLong()).toInt() + 1
        }
        return 0
    }

    @JvmStatic
    fun hasAnyCustomAvatarShape(): Boolean {
        ensureLoaded()
        return avatarShapesById.Bool() ||
                avatarShapeUsers.Int() != 0 ||
                avatarShapeBots.Int() != 0 ||
                avatarShapeGroups.Int() != 0 ||
                avatarShapeChannels.Int() != 0 ||
                avatarShapeSelf.Int() != 0
    }

    @JvmStatic
    fun senderMiniAvatars(): Boolean {
        ensureLoaded()
        return senderMiniAvatars.Bool()
    }

    /** Текст заголовка списка чатов: 0 — имя приложения, 1 — username, 2 — имя, 3 — «Чаты». */
    @JvmStatic
    fun titleText(): Int {
        ensureLoaded()
        return titleText.Int()
    }

    const val TITLE_TEXT_CUSTOM = 4

    private const val TITLE_TEXT_MIGRATED = "OEAppearanceTitleTextMigrated"

    @JvmStatic
    fun titleTextScrolls(): Boolean = when (titleText()) {
        1, 2, TITLE_TEXT_CUSTOM -> true
        else -> false
    }

    @JvmStatic
    fun folderNameAsTitle(): Boolean = NekoConfig.tabsTitleType.Int() == NekoXConfig.TITLE_TYPE_ICON

    /** Прятать ли эмодзи-статус в шапке списка чатов. */
    @JvmStatic
    fun hideActionBarStatus(): Boolean {
        ensureLoaded()
        return hideActionBarStatus.Bool()
    }

    /** true, если аватарки должны остаться обычными кругами — быстрый выход из хот-пути. */
    @JvmStatic
    fun avatarCornersDefault(): Boolean = avatarCorners() >= AVATAR_CORNERS_MAX

    /**
     * Квадратность аватарки: 0 — круг, 1 — квадрат.
     *
     * Обратная величина к [avatarCorners] и ровно то, что exteraGram зовёт
     * `getAvatarSquareness()`. Нужна там, где геометрия зависит от формы —
     * например, онлайн-точку на квадратной аватарке надо уводить в угол,
     * иначе она наползает на картинку.
     */
    @JvmStatic
    fun avatarSquareness(): Float =
        1f - (avatarCorners().coerceIn(0, AVATAR_CORNERS_MAX).toFloat() / AVATAR_CORNERS_MAX)

    /**
     * Смещение онлайн-точки от края аватарки.
     * У круга — заданное значение, у квадрата — по диагонали от угла.
     */
    @JvmStatic
    fun onlineDotOffset(base: Float, radius: Float): Float =
        base + ((radius / Math.sqrt(2.0)).toFloat() - base) * avatarSquareness()

    // ---- Секции настроек ----

    /** Радиус скругления карточек-секций, dp. 0 — острые углы (как сток). */
    @JvmStatic
    fun sectionRadius(): Int {
        ensureLoaded()
        return sectionRadius.Int()
    }

    /** Отдельные заголовки секций (заголовок — своя карточка). */
    @JvmStatic
    fun separateHeaders(): Boolean {
        ensureLoaded()
        return separateHeaders.Bool()
    }

    /**
     * Выносить ли заголовки секций из карточки — с учётом стиля разделителя.
     *
     * В режиме «Сегменты» каждая строка сама по себе карточка, и заголовок
     * внутри неё выглядел бы чужеродно, поэтому exteraGram включает вынос
     * принудительно (ExteraConfig.getSectionsSeparatedHeaders: SEGMENTS || pref).
     */
    @JvmStatic
    fun sectionsSeparatedHeaders(): Boolean {
        return separateHeaders() || dividerStyle() == DIVIDER_SEGMENTS || m3ListItems()
    }

    @JvmStatic
    fun sectionsSeparatedHeadersForced(): Boolean {
        return dividerStyle() == DIVIDER_SEGMENTS || m3ListItems()
    }

    /** Стиль разделителя внутри карточки: 0 — скрыт, 1 — линия, 2 — сегменты. */
    @JvmStatic
    fun dividerStyle(): Int {
        ensureLoaded()
        return dividerStyle.Int()
    }

    @JvmField
    val hideFloatingDate = addConfig("OEAppearanceHideFloatingDate", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun hideFloatingDate(): Boolean {
        ensureLoaded()
        return hideFloatingDate.Bool()
    }

    @JvmField
    val hideMuteIcon = addConfig("OEAppearanceHideMuteIcon", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun hideMuteIcon(): Boolean {
        ensureLoaded()
        return hideMuteIcon.Bool()
    }

    @JvmField
    val hidePinnedByDefault = addConfig("OEAppearanceHidePinnedByDefault", ConfigItem.configTypeBool, false)

    @JvmStatic
    fun hidePinnedByDefault(): Boolean {
        ensureLoaded()
        return hidePinnedByDefault.Bool()
    }

    const val DIVIDER_HIDDEN = 0
    const val DIVIDER_LINE = 1
    const val DIVIDER_SEGMENTS = 2

    /**
     * Кэш для [dividerHidden]. `Theme.getColor` — самый горячий путь отрисовки,
     * ходить туда через [ensureLoaded] на каждый вызов нельзя.
     * Обновляется из [invalidateDividerStyle] при смене настройки.
     */
    @Volatile
    private var dividerHiddenCache: Boolean? = null

    /**
     * Гасить ли `key_divider` целиком. У exteraGram прозрачный цвет отдаётся во всех режимах,
     * кроме [DIVIDER_LINE] — поэтому стоковые `drawLine(..., Theme.dividerPaint)`
     * перестают рисовать без правки самих ячеек
     */
    @JvmStatic
    fun dividerHidden(): Boolean {
        val cached = dividerHiddenCache
        if (cached != null) return cached
        val value = try {
            dividerStyle() != DIVIDER_LINE || m3ListItems()
        } catch (e: Exception) {
            false
        }
        dividerHiddenCache = value
        return value
    }

    /** Звать при смене стиля разделителя. */
    @JvmStatic
    fun invalidateDividerStyle() {
        dividerHiddenCache = null
    }

    /**
     * Радиус закругления для аватарки со стороной [size] пикселей.
     * При максимуме слайдера возвращает size / 2, то есть круг.
     */
    @JvmStatic
    @JvmOverloads
    fun getAvatarCorners(size: Float, cornerType: Int = CORNER_TYPE_DEFAULT, hasStories: Boolean = false): Int {
        val corners = avatarCorners()
        if (corners <= 0) return 0
        var value = size * corners / (AVATAR_CORNERS_MAX * 2.0)
        if (hasStories) {
            value -= AndroidUtilities.dpf2(2.5f)
        }
        if (!singleCornerRadius()) {
            when (cornerType) {
                CORNER_TYPE_FORUM -> value = value.toInt() * 42.0 / 64.0
                CORNER_TYPE_COMMUNITY -> value = value * 40.0 / 72.0
            }
        }
        if (value <= 0) return 0
        return Math.ceil(value).toInt()
    }

    const val CORNER_TYPE_DEFAULT = 0
    const val CORNER_TYPE_FORUM = 1
    const val CORNER_TYPE_COMMUNITY = 2

    private fun addConfig(key: String, type: Int, defaultValue: Any?): ConfigItem {
        val item = ConfigItem(key, type, defaultValue)
        configs.add(item)
        return item
    }

    private fun addConfig(item: ConfigItem): ConfigItem {
        configs.add(item)
        return item
    }

    @JvmStatic
    fun ensureLoaded() {
        if (!configLoaded) loadConfig(false)
    }

    @JvmStatic
    fun init() {
        loadConfig(false)
    }

    @JvmStatic
    fun loadConfig(force: Boolean) {
        synchronized(sync) {
            if (configLoaded && !force) return
            if (ApplicationLoader.applicationContext == null) return
            val preferences = getPreferences()
            for (item in configs) {
                try {
                    when (item.type) {
                        ConfigItem.configTypeBool ->
                            item.value = preferences.getBoolean(item.key, item.defaultValue as Boolean)

                        ConfigItem.configTypeInt ->
                            item.value = preferences.getInt(item.key, item.defaultValue as Int)

                        ConfigItem.configTypeLong ->
                            item.value = preferences.getLong(item.key, item.defaultValue as Long)

                        ConfigItem.configTypeFloat ->
                            item.value = preferences.getFloat(item.key, item.defaultValue as Float)

                        ConfigItem.configTypeString ->
                            item.value = preferences.getString(item.key, item.defaultValue as String?)
                    }
                } catch (e: Exception) {
                    FileLog.e(e)
                }
            }
            configLoaded = true
        }
        migrateLegacyKeys()
    }

    private fun migrateLegacyKeys() {
        val legacyHidden = getPreferences().getBoolean("HideDividers", false)
        if (legacyHidden && dividerStyle.Int() != DIVIDER_HIDDEN) {
            dividerStyle.setConfigInt(DIVIDER_HIDDEN)
        } else if (!legacyHidden && dividerStyle.Int() == DIVIDER_HIDDEN) {
            NaConfig.hideDividers.setConfigBool(true)
        }
        migrateLegacyTitleName()
        migrateCustomTitle()
        migrateCenterTitle()
        migrateIosChatHeader()
        migrateModernStyles()
        migrateDecorations()
    }

    private fun migrateCenterTitle() {
        if (centerTitle.Bool()) {
            setCenterTitle(true)
            centerTitle.setConfigBool(false)
        }
        val type = NaConfig.centerActionBarTitleType.Int()
        if (type == 2 || type == 3) {
            NaConfig.centerActionBarTitleType.setConfigInt(1)
        }
    }

    private fun migrateIosChatHeader() {
        if (getPreferences().contains(iosChatHeader.key)) return
        iosChatHeader.setConfigBool(NaConfig.centerActionBarTitle.Bool())
    }

    private fun migrateModernStyles() {
        if (NaConfig.switchStyle.Int() == 1) {
            NaConfig.switchStyle.setConfigInt(2)
        }
    }

    private fun migrateDecorations() {
        val actionBar = NekoConfig.actionBarDecoration.Int()
        val chat = NaConfig.chatDecoration.Int()
        val snow = if (actionBar == 1 || chat == 1) 1 else 0
        if (actionBar != snow) {
            NekoConfig.actionBarDecoration.setConfigInt(snow)
        }
        if (chat != snow) {
            NaConfig.chatDecoration.setConfigInt(snow)
        }
    }

    private const val LEGACY_DEFAULT_TITLE = "Nagram X"

    private fun migrateLegacyTitleName() {
        if (NaConfig.customTitle.String() != LEGACY_DEFAULT_TITLE) return
        NaConfig.customTitle.setConfigString(NaConfig.customTitle.defaultValue as String)
        if (titleText.Int() == TITLE_TEXT_CUSTOM) {
            titleText.setConfigInt(0)
        }
    }

    private fun migrateCustomTitle() {
        val preferences = getPreferences()
        if (preferences.getBoolean(TITLE_TEXT_MIGRATED, false)) return
        if (titleText.Int() == 0) {
            if (NaConfig.customTitleUserName.Bool()) {
                titleText.setConfigInt(2)
            } else if (NaConfig.customTitle.String() != NaConfig.customTitle.defaultValue) {
                titleText.setConfigInt(TITLE_TEXT_CUSTOM)
            }
        }
        NaConfig.customTitleUserName.setConfigBool(false)
        preferences.edit().putBoolean(TITLE_TEXT_MIGRATED, true).apply()
    }

    /** Возвращает контрастный цвет текста/иконки поверх bgColor с гарантией WCAG AA >= 4.5:1 в HCT. */
    @JvmStatic
    fun contrastOnAccent(bgColor: Int): Int {
        val opaqueBg = bgColor or 0xFF000000.toInt()
        val bgHct = Hct.fromInt(opaqueBg)
        val bgTone = bgHct.tone
        val preferDark = bgTone >= 55.0
        val targetTone = if (preferDark) {
            val d = Contrast.darker(bgTone, Contrast.RATIO_70)
            if (d >= 0.0) d else {
                val d45 = Contrast.darker(bgTone, Contrast.RATIO_45)
                if (d45 >= 0.0) d45 else 0.0
            }
        } else {
            val l = Contrast.lighter(bgTone, Contrast.RATIO_70)
            if (l >= 0.0) l else {
                val l45 = Contrast.lighter(bgTone, Contrast.RATIO_45)
                if (l45 >= 0.0) l45 else 100.0
            }
        }
        val candidate = Hct.from(bgHct.hue, bgHct.chroma.coerceAtMost(24.0), targetTone).toInt() or 0xFF000000.toInt()
        if (ColorUtils.calculateContrast(candidate, opaqueBg) >= 4.5) {
            return candidate
        }
        val whiteContrast = ColorUtils.calculateContrast(0xFFFFFFFF.toInt(), opaqueBg)
        val blackContrast = ColorUtils.calculateContrast(0xFF000000.toInt(), opaqueBg)
        return if (whiteContrast >= blackContrast) 0xFFFFFFFF.toInt() else 0xFF000000.toInt()
    }

    private fun shadeToTone(shade: Int): Int? = when (shade) {
        0 -> 100
        10 -> 99
        50 -> 95
        100 -> 90
        200 -> 80
        300 -> 70
        400 -> 60
        500 -> 50
        600 -> 40
        700 -> 30
        800 -> 20
        900 -> 10
        1000 -> 0
        else -> null
    }

    /**
     * Resolves any M3 semantic role, fixed role, tonal role (e.g. primary_70), or legacy Monet shade
     * (e.g. a1_600, n1_900) directly from a [DynamicScheme], with monotonic AMOLED surface elevation.
     */
    @JvmStatic
    fun resolveSchemeToken(scheme: DynamicScheme, token: String, isAmoled: Boolean): Int? {
        val base = when {
            token.endsWith("_light") -> token.removeSuffix("_light")
            token.endsWith("_dark") -> token.removeSuffix("_dark")
            else -> token
        }
        val amoledDark = isAmoled && scheme.isDark
        val resolved: Int? = when (base) {
            "primary" -> scheme.primary
            "on_primary" -> scheme.onPrimary
            "primary_container" -> scheme.primaryContainer
            "on_primary_container" -> scheme.onPrimaryContainer
            "inverse_primary" -> scheme.inversePrimary
            "surface_tint" -> scheme.surfaceTint
            "secondary" -> scheme.secondary
            "on_secondary" -> scheme.onSecondary
            "secondary_container" -> scheme.secondaryContainer
            "on_secondary_container" -> scheme.onSecondaryContainer
            "tertiary" -> scheme.tertiary
            "on_tertiary" -> scheme.onTertiary
            "tertiary_container" -> scheme.tertiaryContainer
            "on_tertiary_container" -> scheme.onTertiaryContainer
            "error" -> scheme.error
            "on_error" -> scheme.onError
            "error_container" -> scheme.errorContainer
            "on_error_container" -> scheme.onErrorContainer
            "background" -> if (amoledDark) 0xFF000000.toInt() else scheme.background
            "on_background" -> scheme.onBackground
            "surface" -> if (amoledDark) 0xFF000000.toInt() else scheme.surface
            "on_surface" -> scheme.onSurface
            "surface_variant" -> scheme.surfaceVariant
            "on_surface_variant" -> scheme.onSurfaceVariant
            "surface_dim" -> if (amoledDark) 0xFF000000.toInt() else scheme.surfaceDim
            "surface_bright" -> if (amoledDark) scheme.neutralPalette.tone(22) else scheme.surfaceBright
            "surface_container_lowest" -> if (amoledDark) 0xFF000000.toInt() else scheme.surfaceContainerLowest
            "surface_container_low" -> if (amoledDark) scheme.neutralPalette.tone(6) else scheme.surfaceContainerLow
            "surface_container" -> if (amoledDark) scheme.neutralPalette.tone(10) else scheme.surfaceContainer
            "surface_container_high" -> if (amoledDark) scheme.neutralPalette.tone(15) else scheme.surfaceContainerHigh
            "surface_container_highest" -> if (amoledDark) scheme.neutralPalette.tone(20) else scheme.surfaceContainerHighest
            "outline" -> scheme.outline
            "outline_variant" -> scheme.outlineVariant
            "inverse_surface" -> scheme.inverseSurface
            "inverse_on_surface" -> scheme.inverseOnSurface
            "scrim" -> scheme.scrim
            "shadow" -> scheme.shadow
            "primary_fixed" -> scheme.primaryFixed
            "primary_fixed_dim" -> scheme.primaryFixedDim
            "on_primary_fixed" -> scheme.onPrimaryFixed
            "on_primary_fixed_variant", "on_primary_fixed_dim" -> scheme.onPrimaryFixedVariant
            "secondary_fixed" -> scheme.secondaryFixed
            "secondary_fixed_dim" -> scheme.secondaryFixedDim
            "on_secondary_fixed" -> scheme.onSecondaryFixed
            "on_secondary_fixed_variant", "on_secondary_fixed_dim" -> scheme.onSecondaryFixedVariant
            "tertiary_fixed" -> scheme.tertiaryFixed
            "tertiary_fixed_dim" -> scheme.tertiaryFixedDim
            "on_tertiary_fixed" -> scheme.onTertiaryFixed
            "on_tertiary_fixed_variant", "on_tertiary_fixed_dim" -> scheme.onTertiaryFixedVariant
            else -> null
        }
        if (resolved != null) return resolved

        val idx = base.lastIndexOf('_')
        if (idx <= 0 || idx >= base.length - 1) return null
        val prefix = base.substring(0, idx)
        val num = base.substring(idx + 1).toIntOrNull() ?: return null
        val shadePalette: TonalPalette? = when (prefix) {
            "a1" -> scheme.primaryPalette
            "a2" -> scheme.secondaryPalette
            "a3" -> scheme.tertiaryPalette
            "n1" -> scheme.neutralPalette
            "n2" -> scheme.neutralVariantPalette
            else -> null
        }
        if (shadePalette != null) {
            val tone = shadeToTone(num) ?: return null
            return shadePalette.tone(tone)
        }
        val tonePalette: TonalPalette? = when (prefix) {
            "primary" -> scheme.primaryPalette
            "secondary" -> scheme.secondaryPalette
            "tertiary" -> scheme.tertiaryPalette
            "neutral" -> scheme.neutralPalette
            "neutral_variant" -> scheme.neutralVariantPalette
            else -> null
        }
        if (tonePalette != null && num in 0..100) {
            return tonePalette.tone(num)
        }
        return null
    }

    /** Возвращает цвет из Monet (если активна Monet-тема) либо из текущей активной темы через выбранную палитру MD3 DynamicScheme. */
    @JvmStatic
    fun resolveThemeToken(token: String, defaultColor: Int): Int {
        val activeTheme = Theme.getActiveTheme()
        if (Build.VERSION.SDK_INT >= 31 && activeTheme != null && activeTheme.isMonet()) {
            val mc = MonetHelper.getColorOrNull(token)
            if (mc != null && mc != 0) return mc
        }
        var seed = Theme.getColor(Theme.key_featuredStickers_addButton)
        if (seed == 0) seed = Theme.getColor(Theme.key_chats_actionBackground)
        if (seed == 0) seed = if (defaultColor != 0) defaultColor else 0xFF4285F4.toInt()
        val isDark = when {
            token.endsWith("_light") -> false
            token.endsWith("_dark") -> true
            else -> Theme.isCurrentThemeDark()
        }
        val scheme = createDynamicScheme(monetPaletteStyle(), Hct.fromInt(seed or 0xFF000000.toInt()), isDark, 0.0)
        val resolved = resolveSchemeToken(scheme, token, isDark && isCurrentThemeAmoled())
        return resolved ?: (if (defaultColor != 0) defaultColor else seed)
    }

    const val FAB_ANIM_STYLE_SPRING = 0
    const val FAB_ANIM_STYLE_SMOOTH = 1
    const val FAB_ANIM_STYLE_CASCADE = 2
    const val FAB_ANIM_STYLE_SNAP = 3

    @JvmStatic
    fun getFabAnimStyle(): Int {
        val value = getPreferences().getInt("OEAppearanceFabAnimStyle", FAB_ANIM_STYLE_SPRING)
        return if (value < FAB_ANIM_STYLE_SPRING || value > FAB_ANIM_STYLE_SNAP) FAB_ANIM_STYLE_SPRING else value
    }

    @JvmStatic
    fun getFabAnimSpeedPercent(): Int {
        val value = getPreferences().getInt("OEAppearanceFabAnimSpeed", 100)
        return value.coerceIn(50, 200)
    }

    @JvmStatic
    fun getFabAnimDurationMultiplier(): Float = 100f / getFabAnimSpeedPercent()

    /** Сбрасывает настройки экрана Appearance к значениям по умолчанию. */
    @JvmStatic
    fun reset() {
        synchronized(sync) {
            val editor = getPreferences().edit()
            for (item in configs) {
                editor.remove(item.key)
                item.value = item.defaultValue
            }
            editor.apply()
        }
        GlassOutlineStyle.dispatchChange()
    }
}
