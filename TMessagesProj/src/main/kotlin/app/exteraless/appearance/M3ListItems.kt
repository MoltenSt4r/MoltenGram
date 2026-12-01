package app.exteraless.appearance

import androidx.core.graphics.ColorUtils
import com.google.android.material.color.utilities.Hct
import org.telegram.ui.ActionBar.Theme

object M3ListItems {

    @JvmStatic
    fun enabled(): Boolean = AppearanceConfig.m3ListItems()

    @JvmStatic
    fun rowHeight(stockDp: Int): Int = if (stockDp == 50 && enabled()) 56 else stockDp

    @JvmStatic
    fun detailRowHeight(stockDp: Int): Int = if (stockDp == 64 && enabled()) 72 else stockDp

    @JvmStatic
    fun shadowHeight(nextIsHeader: Boolean, stockDp: Int): Int {
        if (!enabled()) return stockDp
        return if (nextIsHeader) 10 else 16
    }

    @JvmStatic
    fun tonalBackground(top: Int, bottom: Int): Int = tonalBackground(top, bottom, Theme.isCurrentThemeDark())

    @JvmStatic
    fun tonalForeground(top: Int, bottom: Int): Int = tonalForeground(top, bottom, Theme.isCurrentThemeDark())

    @JvmStatic
    fun tonalBackground(top: Int, bottom: Int, dark: Boolean): Int {
        // Dark: HCT tone 28 container; Light: HCT tone 90 container (paired with tone 88 / 24 icon => >= 7:1 contrast).
        return hctTone(top, bottom, if (dark) 28.0 else 90.0, isForeground = false)
    }

    @JvmStatic
    fun tonalForeground(top: Int, bottom: Int, dark: Boolean): Int {
        return hctTone(top, bottom, if (dark) 88.0 else 24.0, isForeground = true)
    }

    private fun hctTone(top: Int, bottom: Int, targetTone: Double, isForeground: Boolean): Int {
        val blended = ColorUtils.blendARGB(top or 0xFF000000.toInt(), bottom or 0xFF000000.toInt(), 0.5f)
        val hct = Hct.fromInt(blended)
        val isNeutral = (top == 0 && bottom == 0) || hct.chroma < 4.0
        val chroma = if (isNeutral) {
            if (isForeground) 6.0 else 4.0
        } else {
            if (isForeground) hct.chroma.coerceIn(32.0, 56.0) else hct.chroma.coerceIn(28.0, 48.0)
        }
        return Hct.from(hct.hue, chroma, targetTone).toInt() or 0xFF000000.toInt()
    }
}
