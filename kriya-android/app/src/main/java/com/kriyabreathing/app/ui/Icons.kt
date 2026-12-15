package com.kriyabreathing.app.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom line-icon set (J1#8): one consistent 24dp stroke family replacing
 * every emoji / text glyph in the UI (Master Prompt §8). Paths are drawn
 * with a small self-contained SVG-path interpreter over the public
 * PathBuilder DSL, so there is no icon-font or parser dependency.
 */
object KriyaIcons {
    private fun icon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(block).build()

    private fun ImageVector.Builder.line(data: String) {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathFillType = PathFillType.NonZero
        ) { svgPath(data) }
    }

    private fun ImageVector.Builder.fill(data: String) {
        path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero) { svgPath(data) }
    }

    /** Minimal SVG path interpreter: M/m L/l H/h V/v C/c A/a Z/z + implicit repeats. */
    private fun PathBuilder.svgPath(data: String) {
        val tokens = Regex("[MmLlHhVvCcAaZz]|[-+]?(?:\\d*\\.\\d+|\\d+\\.?)(?:[eE][-+]?\\d+)?")
            .findAll(data).map { it.value }.toList()
        var i = 0
        var cmd = ' '
        var cx = 0f; var cy = 0f; var sx = 0f; var sy = 0f
        fun num(): Float = tokens[i++].toFloat()
        fun flag(): Boolean {
            val t = tokens[i++]
            // Arc flags may be packed ("0 1 1" tokenised as numbers is fine).
            return t.toFloat() != 0f
        }
        while (i < tokens.size) {
            val t = tokens[i]
            if (t.length == 1 && t[0].isLetter()) { cmd = t[0]; i++ } // else implicit repeat of cmd
            when (cmd) {
                'M', 'm' -> {
                    val x = num(); val y = num()
                    if (cmd == 'm') { cx += x; cy += y } else { cx = x; cy = y }
                    moveTo(cx, cy); sx = cx; sy = cy
                    cmd = if (cmd == 'm') 'l' else 'L'
                }
                'L', 'l' -> {
                    val x = num(); val y = num()
                    if (cmd == 'l') { cx += x; cy += y } else { cx = x; cy = y }
                    lineTo(cx, cy)
                }
                'H', 'h' -> { val x = num(); cx = if (cmd == 'h') cx + x else x; lineTo(cx, cy) }
                'V', 'v' -> { val y = num(); cy = if (cmd == 'v') cy + y else y; lineTo(cx, cy) }
                'C', 'c' -> {
                    val x1 = num(); val y1 = num(); val x2 = num(); val y2 = num(); val x = num(); val y = num()
                    if (cmd == 'c') {
                        curveToRelative(x1, y1, x2, y2, x, y); cx += x; cy += y
                    } else {
                        curveTo(x1, y1, x2, y2, x, y); cx = x; cy = y
                    }
                }
                'A', 'a' -> {
                    val rx = num(); val ry = num(); val rot = num()
                    val large = flag(); val sweep = flag(); val x = num(); val y = num()
                    if (cmd == 'a') {
                        arcToRelative(rx, ry, rot, large, sweep, x, y); cx += x; cy += y
                    } else {
                        arcTo(rx, ry, rot, large, sweep, x, y); cx = x; cy = y
                    }
                }
                'Z', 'z' -> { close(); cx = sx; cy = sy; cmd = ' ' }
                else -> i++
            }
        }
    }

    val Back: ImageVector = icon("back") { line("M15 5 L8 12 L15 19") }
    val Forward: ImageVector = icon("forward") { line("M9 5 L16 12 L9 19") }
    val Breathe: ImageVector = icon("breathe") { line("M12 4 a8 8 0 1 1 0 16 a8 8 0 1 1 0 -16 M7 12 C9 9.5 11 9.5 12 12 C13 14.5 15 14.5 17 12 M12 8.5 a3.5 3.5 0 1 1 0 7 a3.5 3.5 0 1 1 0 -7") }
    val Home: ImageVector = icon("home") { line("M4 11 L12 4 L20 11 M6 9.5 V20 H18 V9.5 M10 20 V14 H14 V20") }
    val Library: ImageVector = icon("library") { line("M5 4 H9 V20 H5 Z M11 4 H15 V20 H11 Z M17.5 5 L20.5 6 L17 19.5 L14.5 18.5 Z") }
    val Learn: ImageVector = icon("learn") { line("M12 5 C9 3.5 6 3.5 4 4.5 V19 C6 18 9 18 12 19.5 C15 18 18 18 20 19 V4.5 C18 3.5 15 3.5 12 5 Z M12 5 V19.5") }
    val Diary: ImageVector = icon("diary") { line("M6 3.5 H18 V20.5 H6 Z M6 3.5 C6 3.5 4.5 4 4.5 6 V18 C4.5 20 6 20.5 6 20.5 M9.5 8.5 H15 M9.5 12 H15 M9.5 15.5 H13") }
    val Lock: ImageVector = icon("lock") { line("M7 11 V8 a5 5 0 0 1 10 0 V11 M5.5 11 H18.5 V20 H5.5 Z"); fill("M12 14.2 a1.6 1.6 0 1 1 0 3.2 a1.6 1.6 0 1 1 0 -3.2 Z") }
    val Check: ImageVector = icon("check") { line("M4.5 12.5 L9.5 17.5 L19.5 6.5") }
    val Play: ImageVector = icon("play") { fill("M8 5.5 L19 12 L8 18.5 Z") }
    val Pause: ImageVector = icon("pause") { fill("M7 5.5 H10.5 V18.5 H7 Z M13.5 5.5 H17 V18.5 H13.5 Z") }
    val Moon: ImageVector = icon("moon") { line("M20 14.5 A8.5 8.5 0 1 1 9.5 4 A7 7 0 0 0 20 14.5 Z") }
    val Sun: ImageVector = icon("sun") { line("M12 8 a4 4 0 1 1 0 8 a4 4 0 1 1 0 -8 M12 3 V5 M12 19 V21 M3 12 H5 M19 12 H21 M5.6 5.6 L7 7 M17 17 L18.4 18.4 M18.4 5.6 L17 7 M7 17 L5.6 18.4") }
    val Bell: ImageVector = icon("bell") { line("M6 16.5 V10 a6 6 0 0 1 12 0 V16.5 L18.5 19 H5.5 Z M10 21 a2.2 2.2 0 0 0 4 0") }
    val Lotus: ImageVector = icon("lotus") { line("M12 20 C12 20 6.5 16.5 5 11 C8 11.5 10 13 12 15.5 C14 13 16 11.5 19 11 C17.5 16.5 12 20 12 20 Z M12 15.5 C10.5 12 10.5 8.5 12 5 C13.5 8.5 13.5 12 12 15.5 Z M4 20.5 H20") }
    val Spark: ImageVector = icon("spark") { fill("M12 3 L13.8 10.2 L21 12 L13.8 13.8 L12 21 L10.2 13.8 L3 12 L10.2 10.2 Z") }
    val Share: ImageVector = icon("share") { line("M12 15 V4 M8 7.5 L12 3.5 L16 7.5 M5 12 V20 H19 V12") }
    val Voice: ImageVector = icon("voice") { line("M4 10 V14 H7.5 L12.5 18.5 V5.5 L7.5 10 Z M16 9.5 a4 4 0 0 1 0 5 M18.5 7 a7.5 7.5 0 0 1 0 10") }
    val Mic: ImageVector = icon("mic") { line("M12 3.5 a3 3 0 0 1 3 3 V11 a3 3 0 0 1 -6 0 V6.5 a3 3 0 0 1 3 -3 Z M5.5 11 a6.5 6.5 0 0 0 13 0 M12 17.5 V21 M8.5 21 H15.5") }
    val Keyboard: ImageVector = icon("keyboard") { line("M3.5 6.5 H20.5 V17.5 H3.5 Z M6.5 9.5 H7.5 M10.5 9.5 H11.5 M14.5 9.5 H15.5 M18 9.5 H19 M6.5 13 H7.5 M17 13 H18 M9.5 15.8 H14.5") }
    val VoiceOff: ImageVector = icon("voice_off") { line("M4 10 V14 H7.5 L12.5 18.5 V5.5 L7.5 10 Z M16.5 9.5 L21 14 M21 9.5 L16.5 14") }
    val Music: ImageVector = icon("music") { line("M9 18.5 V6 L20 4 V16 M9 18.5 a3 3 0 1 1 -3 -3 a3 3 0 1 1 3 3 M20 16 a3 3 0 1 1 -3 -3 a3 3 0 1 1 3 3") }
    val Calendar: ImageVector = icon("calendar") { line("M4.5 6 H19.5 V20 H4.5 Z M4.5 10 H19.5 M8.5 3.5 V7 M15.5 3.5 V7") }
    val Flame: ImageVector = icon("flame") { line("M12 21 a6 6 0 0 1 -6 -6 c0 -3 2 -4.5 3.5 -6.5 C11 6.5 11.5 4.5 11 3 C14 4.5 18 7.5 18 12 a6 6 0 0 1 -6 9 Z M12 21 a3 3 0 0 1 -3 -3 c0 -1.8 1.5 -2.8 3 -4.5 C13.5 15.2 15 16.2 15 18 a3 3 0 0 1 -3 3 Z") }
    val Wave: ImageVector = icon("wave") { line("M3 12 C6 6 9 6 12 12 C15 18 18 18 21 12 M3 17 C6 13 9 13 12 17 C15 21 18 21 21 17") }
    val People: ImageVector = icon("people") { line("M9 11 a3.5 3.5 0 1 1 0 -7 a3.5 3.5 0 1 1 0 7 M3.5 20 C4 16.5 6 14.5 9 14.5 C12 14.5 14 16.5 14.5 20 M16 4.5 a3.5 3.5 0 0 1 0 6.5 M17.5 14.8 C19.3 15.5 20.2 17.3 20.5 20") }
    val Clock: ImageVector = icon("clock") { line("M12 4 a8 8 0 1 1 0 16 a8 8 0 1 1 0 -16 M12 8 V12 L15.5 14") }
    val Search: ImageVector = icon("search") { line("M10.5 4.5 a6 6 0 1 1 0 12 a6 6 0 1 1 0 -12 M15.5 15.5 L20.5 20.5") }
    val Close: ImageVector = icon("close") { line("M6 6 L18 18 M18 6 L6 18") }
    val Heart: ImageVector = icon("heart") { line("M12 20 C7 16.5 4 13.5 4 9.8 C4 6.8 6.2 4.8 8.8 4.8 C10.2 4.8 11.4 5.5 12 6.5 C12.6 5.5 13.8 4.8 15.2 4.8 C17.8 4.8 20 6.8 20 9.8 C20 13.5 17 16.5 12 20 Z") }
    val Path: ImageVector = icon("path") { line("M6 20 C6 14 18 16 18 10 M6 20 a1.8 1.8 0 1 1 0 -3.6 a1.8 1.8 0 1 1 0 3.6 M18 10 a1.8 1.8 0 1 1 0 -3.6 a1.8 1.8 0 1 1 0 3.6") }
    val Chart: ImageVector = icon("chart") { line("M4 20 H20 M7.5 20 V13 M12 20 V8 M16.5 20 V11") }
    val Settings: ImageVector = icon("settings") { line("M12 8.5 a3.5 3.5 0 1 1 0 7 a3.5 3.5 0 1 1 0 -7 M12 2.8 V5 M12 19 V21.2 M2.8 12 H5 M19 12 H21.2 M5.5 5.5 L7 7 M17 17 L18.5 18.5 M18.5 5.5 L17 7 M7 17 L5.5 18.5") }
    val Download: ImageVector = icon("download") { line("M12 4 V15 M7.5 10.5 L12 15 L16.5 10.5 M4.5 19.5 H19.5") }
    val Trash: ImageVector = icon("trash") { line("M4.5 6.5 H19.5 M9.5 6.5 V4.5 H14.5 V6.5 M6.5 6.5 L7.5 20 H16.5 L17.5 6.5 M10 10 V16.5 M14 10 V16.5") }
    val Question: ImageVector = icon("question") { line("M12 4 a8 8 0 1 1 0 16 a8 8 0 1 1 0 -16 M9.8 9.5 a2.4 2.4 0 1 1 3.4 2.2 C12.4 12.3 12 13 12 14.2"); fill("M12 16.8 a1.1 1.1 0 1 1 0 2.2 a1.1 1.1 0 1 1 0 -2.2 Z") }
    val Rain: ImageVector = icon("rain") { line("M7 15 a4.5 4.5 0 1 1 .8 -8.9 A5.5 5.5 0 0 1 18.5 8 A4 4 0 0 1 17.5 15 Z M8.5 18.5 L7.8 20.5 M12.5 18.5 L11.8 20.5 M16.5 18.5 L15.8 20.5") }
    val Target: ImageVector = icon("target") { line("M12 4 a8 8 0 1 1 0 16 a8 8 0 1 1 0 -16 M12 8.5 a3.5 3.5 0 1 1 0 7 a3.5 3.5 0 1 1 0 -7") }
    val Sunrise: ImageVector = icon("sunrise") { line("M6 17 a6 6 0 0 1 12 0 M12 5 V8 M5.5 8.5 L7.5 10 M18.5 8.5 L16.5 10 M3 20.5 H21 M3 17.5 H5 M19 17.5 H21") }
}
