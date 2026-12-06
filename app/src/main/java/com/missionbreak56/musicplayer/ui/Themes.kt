package com.missionbreak56.musicplayer.ui

import android.content.Context
import android.content.res.Resources
import android.graphics.Color
import android.graphics.Typeface
import android.view.View
import androidx.core.content.res.ResourcesCompat
import com.google.android.material.color.MaterialColors
import com.missionbreak56.musicplayer.R
import com.missionbreak56.musicplayer.data.Prefs

/** The eight accent themes the user can pick from. */
object Themes {
    val styles = intArrayOf(
        R.style.Theme_MissionPlayer_T0, R.style.Theme_MissionPlayer_T1,
        R.style.Theme_MissionPlayer_T2, R.style.Theme_MissionPlayer_T3,
        R.style.Theme_MissionPlayer_T4, R.style.Theme_MissionPlayer_T5,
        R.style.Theme_MissionPlayer_T6, R.style.Theme_MissionPlayer_T7,
        R.style.Theme_MissionPlayer_T8, R.style.Theme_MissionPlayer_T9, R.style.Theme_MissionPlayer_T10, R.style.Theme_MissionPlayer_T11, R.style.Theme_MissionPlayer_T12, R.style.Theme_MissionPlayer_T13, R.style.Theme_MissionPlayer_T14
    )
    val colors = intArrayOf(
        R.color.t0_primary, R.color.t1_primary, R.color.t2_primary, R.color.t3_primary,
        R.color.t4_primary, R.color.t5_primary, R.color.t6_primary, R.color.t7_primary,
        R.color.x8_primary, R.color.x9_primary, R.color.x10_primary, R.color.x11_primary, R.color.x12_primary, R.color.x13_primary, R.color.x14_primary
    )

    fun style(index: Int): Int = styles[index.coerceIn(0, styles.lastIndex)]

    // ----- Advanced customization -----

    /** Accent palette (same order as the Overlay.AccentN styles). */
    val accentColors = intArrayOf(
        0xFFE53935.toInt(), 0xFFFB8C00.toInt(), 0xFFFFB300.toInt(), 0xFFC0CA33.toInt(),
        0xFF43A047.toInt(), 0xFF26C6A2.toInt(), 0xFF00ACC1.toInt(), 0xFF29B6F6.toInt(),
        0xFF1E88E5.toInt(), 0xFF3F51B5.toInt(), 0xFF7E57C2.toInt(), 0xFFAB47BC.toInt(),
        0xFFEC407A.toInt(), 0xFF8E2442.toInt(), 0xFF8D6E63.toInt(), 0xFF78909A.toInt()
    )
    private val accentOverlays = intArrayOf(
        R.style.Overlay_Accent0, R.style.Overlay_Accent1, R.style.Overlay_Accent2, R.style.Overlay_Accent3,
        R.style.Overlay_Accent4, R.style.Overlay_Accent5, R.style.Overlay_Accent6, R.style.Overlay_Accent7,
        R.style.Overlay_Accent8, R.style.Overlay_Accent9, R.style.Overlay_Accent10, R.style.Overlay_Accent11,
        R.style.Overlay_Accent12, R.style.Overlay_Accent13, R.style.Overlay_Accent14, R.style.Overlay_Accent15
    )

    /**
     * Font options. Index 0 follows the theme; the rest are overlays that also replace the theme's
     * text view style (several complete themes set their own font there and would win otherwise).
     * Indexes are saved in the settings, so new fonts are only ever added at the end.
     */
    class FontOption(
        val pt: String,
        val en: String,
        /** Android system family, or null when the font is bundled in [fontRes]. */
        val family: String?,
        val fontRes: Int = 0
    ) {
        val label: String get() = tr(pt, en)
    }

    val fonts: List<FontOption> = listOf(
        FontOption("Usar a fonte do tema", "Use the theme's font", null),
        FontOption("Serifada", "Serif", "serif"),
        FontOption("Monoespaçada", "Monospace", "monospace"),
        FontOption("Condensada", "Condensed", "sans-serif-condensed"),
        FontOption("Leve", "Light", "sans-serif-light"),
        FontOption("Média", "Medium", "sans-serif-medium"),
        FontOption("Casual", "Casual", "casual"),
        FontOption("Cursiva", "Cursive", "cursive"),
        FontOption("Pesada", "Black", "sans-serif-black"),
        FontOption("Padrão do sistema", "System default", "sans-serif"),
        FontOption("Fina", "Thin", "sans-serif-thin"),
        FontOption("Versalete", "Small caps", "sans-serif-smallcaps"),
        FontOption("Condensada leve", "Condensed light", "sans-serif-condensed-light"),
        FontOption("Condensada média", "Condensed medium", "sans-serif-condensed-medium"),
        FontOption("Serifada mono", "Serif mono", "serif-monospace"),
        FontOption("Arredondada (Fredoka)", "Rounded (Fredoka)", null, R.font.fredoka_one),
        FontOption("Manuscrita (Amatic)", "Handwritten (Amatic)", null, R.font.amatic_sc),
        FontOption("Rabisco (Intuitive)", "Scribble (Intuitive)", null, R.font.intuitive),
        FontOption("Serifa elegante (Source Serif)", "Elegant serif (Source Serif)", null, R.font.source_serif),
        FontOption("Moderna (Hanken Grotesk)", "Modern (Hanken Grotesk)", null, R.font.hanken_grotesk)
    )
    private val fontOverlays = intArrayOf(
        0, R.style.Overlay_Font1, R.style.Overlay_Font2, R.style.Overlay_Font3, R.style.Overlay_Font4,
        R.style.Overlay_Font5, R.style.Overlay_Font6, R.style.Overlay_Font7, R.style.Overlay_Font8,
        R.style.Overlay_Font9, R.style.Overlay_Font10, R.style.Overlay_Font11, R.style.Overlay_Font12,
        R.style.Overlay_Font13, R.style.Overlay_Font14, R.style.Overlay_Font15, R.style.Overlay_Font16,
        R.style.Overlay_Font17, R.style.Overlay_Font18, R.style.Overlay_Font19
    )

    /** Typeface used to preview a font option (null = whatever the theme uses). */
    fun typeface(context: Context, index: Int): Typeface? {
        val f = fonts.getOrNull(index) ?: return null
        return when {
            f.family != null -> Typeface.create(f.family, Typeface.NORMAL)
            f.fontRes != 0 -> try { ResourcesCompat.getFont(context, f.fontRes) } catch (_: Throwable) { null }
            else -> null
        }
    }

    // ----- Accent color wheel -----

    const val WHEEL_BASE = 100
    const val WHEEL_HUES = 72
    const val WHEEL_TONES = 5
    private val wheelTones = arrayOf(
        floatArrayOf(0.42f, 0.98f), floatArrayOf(0.62f, 0.95f), floatArrayOf(0.80f, 0.90f),
        floatArrayOf(0.92f, 0.74f), floatArrayOf(0.95f, 0.55f)
    )

    /** Accent code (as saved in [Prefs.accent]) for a wheel hue / tone. */
    fun wheelCode(hue: Int, tone: Int): Int =
        WHEEL_BASE + hue.coerceIn(0, WHEEL_HUES - 1) * 10 + tone.coerceIn(0, WHEEL_TONES - 1)

    fun isWheel(code: Int): Boolean = code >= WHEEL_BASE
    fun wheelHue(code: Int): Int = ((code - WHEEL_BASE) / 10).coerceIn(0, WHEEL_HUES - 1)
    fun wheelTone(code: Int): Int = ((code - WHEEL_BASE) % 10).coerceIn(0, WHEEL_TONES - 1)

    /** Color of a wheel hue (0..71, 5 degrees each) at a given tone (0 = pastel .. 4 = deep). */
    fun wheelColor(hue: Int, tone: Int): Int {
        val t = wheelTones[tone.coerceIn(0, WHEEL_TONES - 1)]
        return Color.HSVToColor(floatArrayOf(hue.coerceIn(0, WHEEL_HUES - 1) * 5f, t[0], t[1]))
    }

    private val wheelOverlays = arrayOf(
        intArrayOf(R.style.Overlay_Wheel_0_0, R.style.Overlay_Wheel_0_1, R.style.Overlay_Wheel_0_2, R.style.Overlay_Wheel_0_3, R.style.Overlay_Wheel_0_4),
        intArrayOf(R.style.Overlay_Wheel_1_0, R.style.Overlay_Wheel_1_1, R.style.Overlay_Wheel_1_2, R.style.Overlay_Wheel_1_3, R.style.Overlay_Wheel_1_4),
        intArrayOf(R.style.Overlay_Wheel_2_0, R.style.Overlay_Wheel_2_1, R.style.Overlay_Wheel_2_2, R.style.Overlay_Wheel_2_3, R.style.Overlay_Wheel_2_4),
        intArrayOf(R.style.Overlay_Wheel_3_0, R.style.Overlay_Wheel_3_1, R.style.Overlay_Wheel_3_2, R.style.Overlay_Wheel_3_3, R.style.Overlay_Wheel_3_4),
        intArrayOf(R.style.Overlay_Wheel_4_0, R.style.Overlay_Wheel_4_1, R.style.Overlay_Wheel_4_2, R.style.Overlay_Wheel_4_3, R.style.Overlay_Wheel_4_4),
        intArrayOf(R.style.Overlay_Wheel_5_0, R.style.Overlay_Wheel_5_1, R.style.Overlay_Wheel_5_2, R.style.Overlay_Wheel_5_3, R.style.Overlay_Wheel_5_4),
        intArrayOf(R.style.Overlay_Wheel_6_0, R.style.Overlay_Wheel_6_1, R.style.Overlay_Wheel_6_2, R.style.Overlay_Wheel_6_3, R.style.Overlay_Wheel_6_4),
        intArrayOf(R.style.Overlay_Wheel_7_0, R.style.Overlay_Wheel_7_1, R.style.Overlay_Wheel_7_2, R.style.Overlay_Wheel_7_3, R.style.Overlay_Wheel_7_4),
        intArrayOf(R.style.Overlay_Wheel_8_0, R.style.Overlay_Wheel_8_1, R.style.Overlay_Wheel_8_2, R.style.Overlay_Wheel_8_3, R.style.Overlay_Wheel_8_4),
        intArrayOf(R.style.Overlay_Wheel_9_0, R.style.Overlay_Wheel_9_1, R.style.Overlay_Wheel_9_2, R.style.Overlay_Wheel_9_3, R.style.Overlay_Wheel_9_4),
        intArrayOf(R.style.Overlay_Wheel_10_0, R.style.Overlay_Wheel_10_1, R.style.Overlay_Wheel_10_2, R.style.Overlay_Wheel_10_3, R.style.Overlay_Wheel_10_4),
        intArrayOf(R.style.Overlay_Wheel_11_0, R.style.Overlay_Wheel_11_1, R.style.Overlay_Wheel_11_2, R.style.Overlay_Wheel_11_3, R.style.Overlay_Wheel_11_4),
        intArrayOf(R.style.Overlay_Wheel_12_0, R.style.Overlay_Wheel_12_1, R.style.Overlay_Wheel_12_2, R.style.Overlay_Wheel_12_3, R.style.Overlay_Wheel_12_4),
        intArrayOf(R.style.Overlay_Wheel_13_0, R.style.Overlay_Wheel_13_1, R.style.Overlay_Wheel_13_2, R.style.Overlay_Wheel_13_3, R.style.Overlay_Wheel_13_4),
        intArrayOf(R.style.Overlay_Wheel_14_0, R.style.Overlay_Wheel_14_1, R.style.Overlay_Wheel_14_2, R.style.Overlay_Wheel_14_3, R.style.Overlay_Wheel_14_4),
        intArrayOf(R.style.Overlay_Wheel_15_0, R.style.Overlay_Wheel_15_1, R.style.Overlay_Wheel_15_2, R.style.Overlay_Wheel_15_3, R.style.Overlay_Wheel_15_4),
        intArrayOf(R.style.Overlay_Wheel_16_0, R.style.Overlay_Wheel_16_1, R.style.Overlay_Wheel_16_2, R.style.Overlay_Wheel_16_3, R.style.Overlay_Wheel_16_4),
        intArrayOf(R.style.Overlay_Wheel_17_0, R.style.Overlay_Wheel_17_1, R.style.Overlay_Wheel_17_2, R.style.Overlay_Wheel_17_3, R.style.Overlay_Wheel_17_4),
        intArrayOf(R.style.Overlay_Wheel_18_0, R.style.Overlay_Wheel_18_1, R.style.Overlay_Wheel_18_2, R.style.Overlay_Wheel_18_3, R.style.Overlay_Wheel_18_4),
        intArrayOf(R.style.Overlay_Wheel_19_0, R.style.Overlay_Wheel_19_1, R.style.Overlay_Wheel_19_2, R.style.Overlay_Wheel_19_3, R.style.Overlay_Wheel_19_4),
        intArrayOf(R.style.Overlay_Wheel_20_0, R.style.Overlay_Wheel_20_1, R.style.Overlay_Wheel_20_2, R.style.Overlay_Wheel_20_3, R.style.Overlay_Wheel_20_4),
        intArrayOf(R.style.Overlay_Wheel_21_0, R.style.Overlay_Wheel_21_1, R.style.Overlay_Wheel_21_2, R.style.Overlay_Wheel_21_3, R.style.Overlay_Wheel_21_4),
        intArrayOf(R.style.Overlay_Wheel_22_0, R.style.Overlay_Wheel_22_1, R.style.Overlay_Wheel_22_2, R.style.Overlay_Wheel_22_3, R.style.Overlay_Wheel_22_4),
        intArrayOf(R.style.Overlay_Wheel_23_0, R.style.Overlay_Wheel_23_1, R.style.Overlay_Wheel_23_2, R.style.Overlay_Wheel_23_3, R.style.Overlay_Wheel_23_4),
        intArrayOf(R.style.Overlay_Wheel_24_0, R.style.Overlay_Wheel_24_1, R.style.Overlay_Wheel_24_2, R.style.Overlay_Wheel_24_3, R.style.Overlay_Wheel_24_4),
        intArrayOf(R.style.Overlay_Wheel_25_0, R.style.Overlay_Wheel_25_1, R.style.Overlay_Wheel_25_2, R.style.Overlay_Wheel_25_3, R.style.Overlay_Wheel_25_4),
        intArrayOf(R.style.Overlay_Wheel_26_0, R.style.Overlay_Wheel_26_1, R.style.Overlay_Wheel_26_2, R.style.Overlay_Wheel_26_3, R.style.Overlay_Wheel_26_4),
        intArrayOf(R.style.Overlay_Wheel_27_0, R.style.Overlay_Wheel_27_1, R.style.Overlay_Wheel_27_2, R.style.Overlay_Wheel_27_3, R.style.Overlay_Wheel_27_4),
        intArrayOf(R.style.Overlay_Wheel_28_0, R.style.Overlay_Wheel_28_1, R.style.Overlay_Wheel_28_2, R.style.Overlay_Wheel_28_3, R.style.Overlay_Wheel_28_4),
        intArrayOf(R.style.Overlay_Wheel_29_0, R.style.Overlay_Wheel_29_1, R.style.Overlay_Wheel_29_2, R.style.Overlay_Wheel_29_3, R.style.Overlay_Wheel_29_4),
        intArrayOf(R.style.Overlay_Wheel_30_0, R.style.Overlay_Wheel_30_1, R.style.Overlay_Wheel_30_2, R.style.Overlay_Wheel_30_3, R.style.Overlay_Wheel_30_4),
        intArrayOf(R.style.Overlay_Wheel_31_0, R.style.Overlay_Wheel_31_1, R.style.Overlay_Wheel_31_2, R.style.Overlay_Wheel_31_3, R.style.Overlay_Wheel_31_4),
        intArrayOf(R.style.Overlay_Wheel_32_0, R.style.Overlay_Wheel_32_1, R.style.Overlay_Wheel_32_2, R.style.Overlay_Wheel_32_3, R.style.Overlay_Wheel_32_4),
        intArrayOf(R.style.Overlay_Wheel_33_0, R.style.Overlay_Wheel_33_1, R.style.Overlay_Wheel_33_2, R.style.Overlay_Wheel_33_3, R.style.Overlay_Wheel_33_4),
        intArrayOf(R.style.Overlay_Wheel_34_0, R.style.Overlay_Wheel_34_1, R.style.Overlay_Wheel_34_2, R.style.Overlay_Wheel_34_3, R.style.Overlay_Wheel_34_4),
        intArrayOf(R.style.Overlay_Wheel_35_0, R.style.Overlay_Wheel_35_1, R.style.Overlay_Wheel_35_2, R.style.Overlay_Wheel_35_3, R.style.Overlay_Wheel_35_4),
        intArrayOf(R.style.Overlay_Wheel_36_0, R.style.Overlay_Wheel_36_1, R.style.Overlay_Wheel_36_2, R.style.Overlay_Wheel_36_3, R.style.Overlay_Wheel_36_4),
        intArrayOf(R.style.Overlay_Wheel_37_0, R.style.Overlay_Wheel_37_1, R.style.Overlay_Wheel_37_2, R.style.Overlay_Wheel_37_3, R.style.Overlay_Wheel_37_4),
        intArrayOf(R.style.Overlay_Wheel_38_0, R.style.Overlay_Wheel_38_1, R.style.Overlay_Wheel_38_2, R.style.Overlay_Wheel_38_3, R.style.Overlay_Wheel_38_4),
        intArrayOf(R.style.Overlay_Wheel_39_0, R.style.Overlay_Wheel_39_1, R.style.Overlay_Wheel_39_2, R.style.Overlay_Wheel_39_3, R.style.Overlay_Wheel_39_4),
        intArrayOf(R.style.Overlay_Wheel_40_0, R.style.Overlay_Wheel_40_1, R.style.Overlay_Wheel_40_2, R.style.Overlay_Wheel_40_3, R.style.Overlay_Wheel_40_4),
        intArrayOf(R.style.Overlay_Wheel_41_0, R.style.Overlay_Wheel_41_1, R.style.Overlay_Wheel_41_2, R.style.Overlay_Wheel_41_3, R.style.Overlay_Wheel_41_4),
        intArrayOf(R.style.Overlay_Wheel_42_0, R.style.Overlay_Wheel_42_1, R.style.Overlay_Wheel_42_2, R.style.Overlay_Wheel_42_3, R.style.Overlay_Wheel_42_4),
        intArrayOf(R.style.Overlay_Wheel_43_0, R.style.Overlay_Wheel_43_1, R.style.Overlay_Wheel_43_2, R.style.Overlay_Wheel_43_3, R.style.Overlay_Wheel_43_4),
        intArrayOf(R.style.Overlay_Wheel_44_0, R.style.Overlay_Wheel_44_1, R.style.Overlay_Wheel_44_2, R.style.Overlay_Wheel_44_3, R.style.Overlay_Wheel_44_4),
        intArrayOf(R.style.Overlay_Wheel_45_0, R.style.Overlay_Wheel_45_1, R.style.Overlay_Wheel_45_2, R.style.Overlay_Wheel_45_3, R.style.Overlay_Wheel_45_4),
        intArrayOf(R.style.Overlay_Wheel_46_0, R.style.Overlay_Wheel_46_1, R.style.Overlay_Wheel_46_2, R.style.Overlay_Wheel_46_3, R.style.Overlay_Wheel_46_4),
        intArrayOf(R.style.Overlay_Wheel_47_0, R.style.Overlay_Wheel_47_1, R.style.Overlay_Wheel_47_2, R.style.Overlay_Wheel_47_3, R.style.Overlay_Wheel_47_4),
        intArrayOf(R.style.Overlay_Wheel_48_0, R.style.Overlay_Wheel_48_1, R.style.Overlay_Wheel_48_2, R.style.Overlay_Wheel_48_3, R.style.Overlay_Wheel_48_4),
        intArrayOf(R.style.Overlay_Wheel_49_0, R.style.Overlay_Wheel_49_1, R.style.Overlay_Wheel_49_2, R.style.Overlay_Wheel_49_3, R.style.Overlay_Wheel_49_4),
        intArrayOf(R.style.Overlay_Wheel_50_0, R.style.Overlay_Wheel_50_1, R.style.Overlay_Wheel_50_2, R.style.Overlay_Wheel_50_3, R.style.Overlay_Wheel_50_4),
        intArrayOf(R.style.Overlay_Wheel_51_0, R.style.Overlay_Wheel_51_1, R.style.Overlay_Wheel_51_2, R.style.Overlay_Wheel_51_3, R.style.Overlay_Wheel_51_4),
        intArrayOf(R.style.Overlay_Wheel_52_0, R.style.Overlay_Wheel_52_1, R.style.Overlay_Wheel_52_2, R.style.Overlay_Wheel_52_3, R.style.Overlay_Wheel_52_4),
        intArrayOf(R.style.Overlay_Wheel_53_0, R.style.Overlay_Wheel_53_1, R.style.Overlay_Wheel_53_2, R.style.Overlay_Wheel_53_3, R.style.Overlay_Wheel_53_4),
        intArrayOf(R.style.Overlay_Wheel_54_0, R.style.Overlay_Wheel_54_1, R.style.Overlay_Wheel_54_2, R.style.Overlay_Wheel_54_3, R.style.Overlay_Wheel_54_4),
        intArrayOf(R.style.Overlay_Wheel_55_0, R.style.Overlay_Wheel_55_1, R.style.Overlay_Wheel_55_2, R.style.Overlay_Wheel_55_3, R.style.Overlay_Wheel_55_4),
        intArrayOf(R.style.Overlay_Wheel_56_0, R.style.Overlay_Wheel_56_1, R.style.Overlay_Wheel_56_2, R.style.Overlay_Wheel_56_3, R.style.Overlay_Wheel_56_4),
        intArrayOf(R.style.Overlay_Wheel_57_0, R.style.Overlay_Wheel_57_1, R.style.Overlay_Wheel_57_2, R.style.Overlay_Wheel_57_3, R.style.Overlay_Wheel_57_4),
        intArrayOf(R.style.Overlay_Wheel_58_0, R.style.Overlay_Wheel_58_1, R.style.Overlay_Wheel_58_2, R.style.Overlay_Wheel_58_3, R.style.Overlay_Wheel_58_4),
        intArrayOf(R.style.Overlay_Wheel_59_0, R.style.Overlay_Wheel_59_1, R.style.Overlay_Wheel_59_2, R.style.Overlay_Wheel_59_3, R.style.Overlay_Wheel_59_4),
        intArrayOf(R.style.Overlay_Wheel_60_0, R.style.Overlay_Wheel_60_1, R.style.Overlay_Wheel_60_2, R.style.Overlay_Wheel_60_3, R.style.Overlay_Wheel_60_4),
        intArrayOf(R.style.Overlay_Wheel_61_0, R.style.Overlay_Wheel_61_1, R.style.Overlay_Wheel_61_2, R.style.Overlay_Wheel_61_3, R.style.Overlay_Wheel_61_4),
        intArrayOf(R.style.Overlay_Wheel_62_0, R.style.Overlay_Wheel_62_1, R.style.Overlay_Wheel_62_2, R.style.Overlay_Wheel_62_3, R.style.Overlay_Wheel_62_4),
        intArrayOf(R.style.Overlay_Wheel_63_0, R.style.Overlay_Wheel_63_1, R.style.Overlay_Wheel_63_2, R.style.Overlay_Wheel_63_3, R.style.Overlay_Wheel_63_4),
        intArrayOf(R.style.Overlay_Wheel_64_0, R.style.Overlay_Wheel_64_1, R.style.Overlay_Wheel_64_2, R.style.Overlay_Wheel_64_3, R.style.Overlay_Wheel_64_4),
        intArrayOf(R.style.Overlay_Wheel_65_0, R.style.Overlay_Wheel_65_1, R.style.Overlay_Wheel_65_2, R.style.Overlay_Wheel_65_3, R.style.Overlay_Wheel_65_4),
        intArrayOf(R.style.Overlay_Wheel_66_0, R.style.Overlay_Wheel_66_1, R.style.Overlay_Wheel_66_2, R.style.Overlay_Wheel_66_3, R.style.Overlay_Wheel_66_4),
        intArrayOf(R.style.Overlay_Wheel_67_0, R.style.Overlay_Wheel_67_1, R.style.Overlay_Wheel_67_2, R.style.Overlay_Wheel_67_3, R.style.Overlay_Wheel_67_4),
        intArrayOf(R.style.Overlay_Wheel_68_0, R.style.Overlay_Wheel_68_1, R.style.Overlay_Wheel_68_2, R.style.Overlay_Wheel_68_3, R.style.Overlay_Wheel_68_4),
        intArrayOf(R.style.Overlay_Wheel_69_0, R.style.Overlay_Wheel_69_1, R.style.Overlay_Wheel_69_2, R.style.Overlay_Wheel_69_3, R.style.Overlay_Wheel_69_4),
        intArrayOf(R.style.Overlay_Wheel_70_0, R.style.Overlay_Wheel_70_1, R.style.Overlay_Wheel_70_2, R.style.Overlay_Wheel_70_3, R.style.Overlay_Wheel_70_4),
        intArrayOf(R.style.Overlay_Wheel_71_0, R.style.Overlay_Wheel_71_1, R.style.Overlay_Wheel_71_2, R.style.Overlay_Wheel_71_3, R.style.Overlay_Wheel_71_4)
    )

    private val cornerOverlays = intArrayOf(
        0, R.style.Overlay_Corner1, R.style.Overlay_Corner2, R.style.Overlay_Corner3
    )
    private val backgroundOverlays = intArrayOf(
        0, R.style.Overlay_Bg1, R.style.Overlay_Bg2, R.style.Overlay_Bg3, R.style.Overlay_Bg4, R.style.Overlay_Bg5
    )

    /** Light / night preview colors of each background option (index 0 = the default look). */
    val backgroundPreviews = arrayOf(
        intArrayOf(0xFFF6F6FA.toInt(), 0xFF000000.toInt()),
        intArrayOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt()),
        intArrayOf(0xFFF1F2F4.toInt(), 0xFF121316.toInt()),
        intArrayOf(0xFFEDF2FA.toInt(), 0xFF0A1020.toInt()),
        intArrayOf(0xFFF5EEE1.toInt(), 0xFF17120D.toInt()),
        intArrayOf(0xFFEBF3EC.toInt(), 0xFF0B140D.toInt())
    )
    val cornerCount = cornerOverlays.size
    val fontCount = fonts.size
    val backgroundCount = backgroundOverlays.size

    /** The 16 ready-made accent colors were removed; keep their users' color as a free color. */
    fun migrateLegacyAccent() {
        val a = Prefs.accent
        if (a in accentColors.indices) {
            val hsv = FloatArray(3)
            Color.colorToHSV(accentColors[a], hsv)
            val hue = Math.round(hsv[0] / 5f) % WHEEL_HUES
            Prefs.accent = wheelCode(hue, 2)
        }
    }

    /** Layers the user's look settings over the chosen theme. */
    fun applyOverlays(theme: Resources.Theme, resources: Resources, packageName: String) {
        backgroundOverlays.getOrNull(Prefs.backgroundStyle)?.takeIf { it != 0 }?.let { theme.applyStyle(it, true) }
        val accent = Prefs.accent
        if (isWheel(accent)) {
            theme.applyStyle(wheelOverlays[wheelHue(accent)][wheelTone(accent)], true)
        } else if (accent in accentOverlays.indices) {
            theme.applyStyle(accentOverlays[accent], true)
        }
        fontOverlays.getOrNull(Prefs.fontStyle)?.takeIf { it != 0 }?.let { theme.applyStyle(it, true) }
    }
}

fun View.primaryColor(): Int = MaterialColors.getColor(this, androidx.appcompat.R.attr.colorPrimary)

fun View.onSurfaceColor(): Int = MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurface)

fun View.onSurfaceVariantColor(): Int =
    MaterialColors.getColor(this, com.google.android.material.R.attr.colorOnSurfaceVariant)

object Format {
    fun time(ms: Long): String {
        val total = (ms / 1000).coerceAtLeast(0)
        val minutes = total / 60
        val seconds = total % 60
        return String.format(java.util.Locale.US, "%d:%02d", minutes, seconds)
    }
}
