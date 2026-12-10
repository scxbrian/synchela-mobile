package ke.co.scxlabs.synchela.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * GENERATED from synchela-web/assets/icons.svg by gen_icons.py; do not edit by hand.
 * Each icon is the web's 24x24 line glyph. They are drawn in black and tinted where used,
 * the way the web's currentColor works.
 */
object SynchelaIcons {
    private class Scope(val b: ImageVector.Builder) {
        fun p(d: String, fill: Boolean, stroke: Boolean, width: Float) {
            b.addPath(
                pathData = addPathNodes(d),
                fill = if (fill) SolidColor(Color.Black) else null,
                stroke = if (stroke) SolidColor(Color.Black) else null,
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
            )
        }
    }

    private fun icon(name: String, block: Scope.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).also { Scope(it).block() }.build()

    val home: ImageVector by lazy {
        icon("home") {
            p("M3 11.5 12 4l9 7.5", fill = false, stroke = true, width = 1.75f)
            p("M5.5 10v9.5a.5.5 0 0 0 .5.5h4v-6h4v6h4a.5.5 0 0 0 .5-.5V10", fill = false, stroke = true, width = 1.75f)
        }
    }
    val list: ImageVector by lazy {
        icon("list") {
            p("M7.5 3.0H16.5A2.5 2.5 0 0 1 19.0 5.5V18.5A2.5 2.5 0 0 1 16.5 21.0H7.5A2.5 2.5 0 0 1 5.0 18.5V5.5A2.5 2.5 0 0 1 7.5 3.0Z", fill = false, stroke = true, width = 1.75f)
            p("M9 8h6M9 12h6M9 16h3.5", fill = false, stroke = true, width = 1.75f)
        }
    }
    val camera: ImageVector by lazy {
        icon("camera") {
            p("M4 8.5A1.5 1.5 0 0 1 5.5 7H8l1.2-2h5.6L16 7h2.5A1.5 1.5 0 0 1 20 8.5v9a1.5 1.5 0 0 1-1.5 1.5h-13A1.5 1.5 0 0 1 4 17.5z", fill = false, stroke = true, width = 1.75f)
            p("M8.5 13.0A3.5 3.5 0 1 0 15.5 13.0A3.5 3.5 0 1 0 8.5 13.0Z", fill = false, stroke = true, width = 1.75f)
        }
    }
    val chart: ImageVector by lazy {
        icon("chart") {
            p("M4 5v14h16", fill = false, stroke = true, width = 1.75f)
            p("m7.5 14.5 3.5-4.5 3 3 4.5-6", fill = false, stroke = true, width = 1.75f)
        }
    }
    val gauge: ImageVector by lazy {
        icon("gauge") {
            p("M4.5 17a8.5 8.5 0 1 1 15 0", fill = false, stroke = true, width = 1.75f)
            p("m12 13 3.5-4.5", fill = false, stroke = true, width = 1.75f)
            p("M10.8 13.0A1.2 1.2 0 1 0 13.2 13.0A1.2 1.2 0 1 0 10.8 13.0Z", fill = false, stroke = true, width = 1.75f)
        }
    }
    val plus: ImageVector by lazy {
        icon("plus") {
            p("M12 5v14M5 12h14", fill = false, stroke = true, width = 1.75f)
        }
    }
    val contrast: ImageVector by lazy {
        icon("contrast") {
            p("M3.5 12.0A8.5 8.5 0 1 0 20.5 12.0A8.5 8.5 0 1 0 3.5 12.0Z", fill = false, stroke = true, width = 1.75f)
            p("M12 3.5a8.5 8.5 0 0 1 0 17z", fill = true, stroke = true, width = 1.75f)
        }
    }
    val arrowUp: ImageVector by lazy {
        icon("arrow-up") {
            p("M12 19V5M6 11l6-6 6 6", fill = false, stroke = true, width = 2.25f)
        }
    }
    val arrowDown: ImageVector by lazy {
        icon("arrow-down") {
            p("M12 5v14M6 13l6 6 6-6", fill = false, stroke = true, width = 2.25f)
        }
    }
    val income: ImageVector by lazy {
        icon("income") {
            p("M12 4v11M7.5 10.5 12 15l4.5-4.5", fill = false, stroke = true, width = 1.75f)
            p("M5 19.5h14", fill = false, stroke = true, width = 1.75f)
        }
    }
    val expense: ImageVector by lazy {
        icon("expense") {
            p("M12 15V4M7.5 8.5 12 4l4.5 4.5", fill = false, stroke = true, width = 1.75f)
            p("M5 19.5h14", fill = false, stroke = true, width = 1.75f)
        }
    }
    val wallet: ImageVector by lazy {
        icon("wallet") {
            p("M6.0 6.5H18.0A2.5 2.5 0 0 1 20.5 9.0V16.0A2.5 2.5 0 0 1 18.0 18.5H6.0A2.5 2.5 0 0 1 3.5 16.0V9.0A2.5 2.5 0 0 1 6.0 6.5Z", fill = false, stroke = true, width = 1.75f)
            p("M20.5 11.5H16a2 2 0 0 0 0 4h4.5", fill = false, stroke = true, width = 1.75f)
        }
    }
    val transfer: ImageVector by lazy {
        icon("transfer") {
            p("M4 8h13M13.5 4.5 17 8l-3.5 3.5", fill = false, stroke = true, width = 1.75f)
            p("M20 16H7M10.5 12.5 7 16l3.5 3.5", fill = false, stroke = true, width = 1.75f)
        }
    }
    val message: ImageVector by lazy {
        icon("message") {
            p("M4 6.5A2.5 2.5 0 0 1 6.5 4h11A2.5 2.5 0 0 1 20 6.5v7a2.5 2.5 0 0 1-2.5 2.5H11l-4.5 3.5V16A2.5 2.5 0 0 1 4 13.5z", fill = false, stroke = true, width = 1.75f)
        }
    }
    val bank: ImageVector by lazy {
        icon("bank") {
            p("M3.5 9.5 12 4.5l8.5 5z", fill = false, stroke = true, width = 1.75f)
            p("M6 11.5v6M10 11.5v6M14 11.5v6M18 11.5v6", fill = false, stroke = true, width = 1.75f)
            p("M4 20h16", fill = false, stroke = true, width = 1.75f)
        }
    }
    val cash: ImageVector by lazy {
        icon("cash") {
            p("M5.5 6.5H18.5A2.5 2.5 0 0 1 21.0 9.0V15.0A2.5 2.5 0 0 1 18.5 17.5H5.5A2.5 2.5 0 0 1 3.0 15.0V9.0A2.5 2.5 0 0 1 5.5 6.5Z", fill = false, stroke = true, width = 1.75f)
            p("M9.5 12.0A2.5 2.5 0 1 0 14.5 12.0A2.5 2.5 0 1 0 9.5 12.0Z", fill = false, stroke = true, width = 1.75f)
        }
    }
    val phone: ImageVector by lazy {
        icon("phone") {
            p("M9.5 3.0H14.5A2.5 2.5 0 0 1 17.0 5.5V18.5A2.5 2.5 0 0 1 14.5 21.0H9.5A2.5 2.5 0 0 1 7.0 18.5V5.5A2.5 2.5 0 0 1 9.5 3.0Z", fill = false, stroke = true, width = 1.75f)
            p("M11 17.5h2", fill = false, stroke = true, width = 1.75f)
        }
    }
    val logout: ImageVector by lazy {
        icon("logout") {
            p("M14 4h3.5A2.5 2.5 0 0 1 20 6.5v11a2.5 2.5 0 0 1-2.5 2.5H14", fill = false, stroke = true, width = 1.75f)
            p("M9.5 8 5.5 12l4 4M5.5 12H15", fill = false, stroke = true, width = 1.75f)
        }
    }
    val chevronLeft: ImageVector by lazy {
        icon("chevron-left") {
            p("m14.5 6-6 6 6 6", fill = false, stroke = true, width = 2f)
        }
    }
    val chevronRight: ImageVector by lazy {
        icon("chevron-right") {
            p("m9.5 6 6 6-6 6", fill = false, stroke = true, width = 2f)
        }
    }
    val tag: ImageVector by lazy {
        icon("tag") {
            p("M20.59 13.41l-7.17 7.17a2 2 0 0 1-2.83 0L2 12V2h10l8.59 8.59a2 2 0 0 1 0 2.82z", fill = false, stroke = true, width = 1.75f)
            p("M7 7L7.01 7", fill = false, stroke = true, width = 1.75f)
        }
    }
    val edit: ImageVector by lazy {
        icon("edit") {
            p("M12 20h9", fill = false, stroke = true, width = 1.75f)
            p("M16.5 3.5a2.12 2.12 0 1 1 3 3L7 19l-4 1 1-4Z", fill = false, stroke = true, width = 1.75f)
        }
    }
    val trash: ImageVector by lazy {
        icon("trash") {
            p("M3 6h18", fill = false, stroke = true, width = 1.75f)
            p("M8 6V4a1 1 0 0 1 1-1h6a1 1 0 0 1 1 1v2", fill = false, stroke = true, width = 1.75f)
            p("M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6", fill = false, stroke = true, width = 1.75f)
        }
    }
    val close: ImageVector by lazy {
        icon("close") {
            p("M18 6 6 18M6 6l12 12", fill = false, stroke = true, width = 2f)
        }
    }
    val utensils: ImageVector by lazy {
        icon("utensils") {
            p("M4 3v7a3 3 0 0 0 6 0V3", fill = false, stroke = true, width = 1.8f)
            p("M7 3v18", fill = false, stroke = true, width = 1.8f)
            p("M19 3v18", fill = false, stroke = true, width = 1.8f)
            p("M19 3c-2.5 0-4 2.2-4 5.5 0 2.5 1.5 4.5 4 4.5", fill = false, stroke = true, width = 1.8f)
        }
    }
    val car: ImageVector by lazy {
        icon("car") {
            p("M5 11l1.5-4.5A2 2 0 0 1 8.4 5h7.2a2 2 0 0 1 1.9 1.5L19 11", fill = false, stroke = true, width = 1.8f)
            p("M3 11h18v6a1 1 0 0 1-1 1h-1a1 1 0 0 1-1-1v-1H6v1a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1v-6Z", fill = false, stroke = true, width = 1.8f)
            p("M6.0 14.0A1.0 1.0 0 1 0 8.0 14.0A1.0 1.0 0 1 0 6.0 14.0Z", fill = false, stroke = true, width = 1.8f)
            p("M16.0 14.0A1.0 1.0 0 1 0 18.0 14.0A1.0 1.0 0 1 0 16.0 14.0Z", fill = false, stroke = true, width = 1.8f)
        }
    }
    val bolt: ImageVector by lazy {
        icon("bolt") {
            p("M13 2 4 14h7l-1 8 9-12h-7l1-8Z", fill = false, stroke = true, width = 1.8f)
        }
    }
    val sim: ImageVector by lazy {
        icon("sim") {
            p("M6 3h8l4 4v14a1 1 0 0 1-1 1H6a1 1 0 0 1-1-1V4a1 1 0 0 1 1-1Z", fill = false, stroke = true, width = 1.8f)
            p("M9.0 11.0H15.0A1.0 1.0 0 0 1 16.0 12.0V17.0A1.0 1.0 0 0 1 15.0 18.0H9.0A1.0 1.0 0 0 1 8.0 17.0V12.0A1.0 1.0 0 0 1 9.0 11.0Z", fill = false, stroke = true, width = 1.8f)
            p("M12 11v7M8 14.5h8", fill = false, stroke = true, width = 1.8f)
        }
    }
    val piggy: ImageVector by lazy {
        icon("piggy") {
            p("M19 11c0-3.3-3.1-6-7-6-3.5 0-6.4 2.2-6.9 5.1L3 11v3l2.2.8C5.9 16.7 7.8 18 10 18v2h2v-2h2v2h2v-2.4c1.8-.9 3-2.6 3-4.6h1.5v-2H19Z", fill = false, stroke = true, width = 1.8f)
            p("M7.7 10.0A0.8 0.8 0 1 0 9.3 10.0A0.8 0.8 0 1 0 7.7 10.0Z", fill = true, stroke = true, width = 1.8f)
        }
    }
    val card: ImageVector by lazy {
        icon("card") {
            p("M5.5 5.0H18.5A2.5 2.5 0 0 1 21.0 7.5V16.5A2.5 2.5 0 0 1 18.5 19.0H5.5A2.5 2.5 0 0 1 3.0 16.5V7.5A2.5 2.5 0 0 1 5.5 5.0Z", fill = false, stroke = true, width = 1.8f)
            p("M3 10h18M7 15h4", fill = false, stroke = true, width = 1.8f)
        }
    }
    val cart: ImageVector by lazy {
        icon("cart") {
            p("M7.5 19.5A1.5 1.5 0 1 0 10.5 19.5A1.5 1.5 0 1 0 7.5 19.5Z", fill = false, stroke = true, width = 1.8f)
            p("M16.0 19.5A1.5 1.5 0 1 0 19.0 19.5A1.5 1.5 0 1 0 16.0 19.5Z", fill = false, stroke = true, width = 1.8f)
            p("M3 4h2.5l2.2 11h10.5l2-8H6.5", fill = false, stroke = true, width = 1.8f)
        }
    }
    val health: ImageVector by lazy {
        icon("health") {
            p("M5.5 5.0H18.5A2.5 2.5 0 0 1 21.0 7.5V16.5A2.5 2.5 0 0 1 18.5 19.0H5.5A2.5 2.5 0 0 1 3.0 16.5V7.5A2.5 2.5 0 0 1 5.5 5.0Z", fill = false, stroke = true, width = 1.8f)
            p("M12 9v6M9 12h6", fill = false, stroke = true, width = 1.8f)
        }
    }
    val film: ImageVector by lazy {
        icon("film") {
            p("M5.0 4.0H19.0A2.0 2.0 0 0 1 21.0 6.0V18.0A2.0 2.0 0 0 1 19.0 20.0H5.0A2.0 2.0 0 0 1 3.0 18.0V6.0A2.0 2.0 0 0 1 5.0 4.0Z", fill = false, stroke = true, width = 1.8f)
            p("M3 9h18M8 4v5M14 4v5", fill = false, stroke = true, width = 1.8f)
        }
    }
    val repeat: ImageVector by lazy {
        icon("repeat") {
            p("m17 2 4 4-4 4", fill = false, stroke = true, width = 1.8f)
            p("M3 11V9a3 3 0 0 1 3-3h15", fill = false, stroke = true, width = 1.8f)
            p("m7 22-4-4 4-4", fill = false, stroke = true, width = 1.8f)
            p("M21 13v2a3 3 0 0 1-3 3H3", fill = false, stroke = true, width = 1.8f)
        }
    }
    val briefcase: ImageVector by lazy {
        icon("briefcase") {
            p("M5.0 7.0H19.0A2.0 2.0 0 0 1 21.0 9.0V18.0A2.0 2.0 0 0 1 19.0 20.0H5.0A2.0 2.0 0 0 1 3.0 18.0V9.0A2.0 2.0 0 0 1 5.0 7.0Z", fill = false, stroke = true, width = 1.8f)
            p("M8 7V5a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2", fill = false, stroke = true, width = 1.8f)
            p("M3 12h18", fill = false, stroke = true, width = 1.8f)
        }
    }
    val gift: ImageVector by lazy {
        icon("gift") {
            p("M4.0 8.0H20.0A1.0 1.0 0 0 1 21.0 9.0V11.0A1.0 1.0 0 0 1 20.0 12.0H4.0A1.0 1.0 0 0 1 3.0 11.0V9.0A1.0 1.0 0 0 1 4.0 8.0Z", fill = false, stroke = true, width = 1.8f)
            p("M5 12v8a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-8M12 8v13", fill = false, stroke = true, width = 1.8f)
            p("M12 8H8.5a2.5 2.5 0 1 1 0-5C11 3 12 8 12 8Zm0 0h3.5a2.5 2.5 0 1 0 0-5C13 3 12 8 12 8Z", fill = false, stroke = true, width = 1.8f)
        }
    }
    val education: ImageVector by lazy {
        icon("education") {
            p("M2 10 12 5l10 5-10 5-10-5Z", fill = false, stroke = true, width = 1.8f)
            p("M6 12v5c0 1.7 2.7 3 6 3s6-1.3 6-3v-5", fill = false, stroke = true, width = 1.8f)
        }
    }
    val settings: ImageVector by lazy {
        icon("settings") {
            p("M9.0 12.0A3.0 3.0 0 1 0 15.0 12.0A3.0 3.0 0 1 0 9.0 12.0Z", fill = false, stroke = true, width = 1.75f)
            p("M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 0 1-4 0v-.09A1.65 1.65 0 0 0 9 19.4a1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 0 1 0-4h.09A1.65 1.65 0 0 0 4.6 9a1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33H9a1.65 1.65 0 0 0 1-1.51V3a2 2 0 0 1 4 0v.09a1.65 1.65 0 0 0 1 1.51 1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82V9c.26.604.852.997 1.51 1H21a2 2 0 0 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1Z", fill = false, stroke = true, width = 1.75f)
        }
    }
    val user: ImageVector by lazy {
        icon("user") {
            p("M8.0 8.0A4.0 4.0 0 1 0 16.0 8.0A4.0 4.0 0 1 0 8.0 8.0Z", fill = false, stroke = true, width = 1.75f)
            p("M4 20c1.8-3.6 5-5.5 8-5.5s6.2 1.9 8 5.5", fill = false, stroke = true, width = 1.75f)
        }
    }
    val eyeOff: ImageVector by lazy {
        icon("eye-off") {
            p("M17.94 17.94A10.07 10.07 0 0 1 12 20c-7 0-11-8-11-8a18.45 18.45 0 0 1 5.06-5.94", fill = false, stroke = true, width = 2f)
            p("M9.9 4.24A9.12 9.12 0 0 1 12 4c7 0 11 8 11 8a18.5 18.5 0 0 1-2.16 3.19", fill = false, stroke = true, width = 2f)
            p("M1 1L23 23", fill = false, stroke = true, width = 2f)
        }
    }
    val lock: ImageVector by lazy {
        icon("lock") {
            p("M5.0 11.0H19.0A2.0 2.0 0 0 1 21.0 13.0V20.0A2.0 2.0 0 0 1 19.0 22.0H5.0A2.0 2.0 0 0 1 3.0 20.0V13.0A2.0 2.0 0 0 1 5.0 11.0Z", fill = false, stroke = true, width = 2f)
            p("M7 11V7a5 5 0 0 1 10 0v4", fill = false, stroke = true, width = 2f)
        }
    }
    val shield: ImageVector by lazy {
        icon("shield") {
            p("M12 22s8-4 8-10V5l-8-3-8 3v7c0 6 8 10 8 10z", fill = false, stroke = true, width = 2f)
        }
    }
    val arrowLeft: ImageVector by lazy {
        icon("arrow-left") {
            p("M19 12H5M12 19l-7-7 7-7", fill = false, stroke = true, width = 2f)
        }
    }
    val copy: ImageVector by lazy {
        icon("copy") {
            p("M11.0 9.0H20.0A2.0 2.0 0 0 1 22.0 11.0V20.0A2.0 2.0 0 0 1 20.0 22.0H11.0A2.0 2.0 0 0 1 9.0 20.0V11.0A2.0 2.0 0 0 1 11.0 9.0Z", fill = false, stroke = true, width = 2f)
            p("M5 15H4a2 2 0 0 1-2-2V4a2 2 0 0 1 2-2h9a2 2 0 0 1 2 2v1", fill = false, stroke = true, width = 2f)
        }
    }
    val upload: ImageVector by lazy {
        icon("upload") {
            p("M21 15v4a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-4M17 8l-5-5-5 5M12 3v12", fill = false, stroke = true, width = 2f)
        }
    }
    val file: ImageVector by lazy {
        icon("file") {
            p("M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z", fill = false, stroke = true, width = 2f)
            p("M14 2v6h6M16 13H8M16 17H8", fill = false, stroke = true, width = 2f)
        }
    }
    val chevronDown: ImageVector by lazy {
        icon("chevron-down") {
            p("M6 9l6 6 6-6", fill = false, stroke = true, width = 2f)
        }
    }
    val check: ImageVector by lazy {
        icon("check") {
            p("M20 6L9 17l-5-5", fill = false, stroke = true, width = 2.5f)
        }
    }
    val fingerprint: ImageVector by lazy {
        icon("fingerprint") {
            p("M12 10a2 2 0 0 0-2 2c0 1.02-.1 2.51-.26 4", fill = false, stroke = true, width = 2f)
            p("M14 13.12c0 2.38 0 6.38-1 8.88", fill = false, stroke = true, width = 2f)
            p("M17.29 21.02c.12-.6.43-2.3.5-3.02", fill = false, stroke = true, width = 2f)
            p("M2 12a10 10 0 0 1 18-6", fill = false, stroke = true, width = 2f)
            p("M2 16h.01", fill = false, stroke = true, width = 2f)
            p("M21.8 16c.2-2 .131-5.354 0-6", fill = false, stroke = true, width = 2f)
            p("M5 19.5C5.5 18 6 15 6 12a6 6 0 0 1 .34-2", fill = false, stroke = true, width = 2f)
            p("M8.65 22c.21-.66.45-1.32.57-2", fill = false, stroke = true, width = 2f)
            p("M9 6.8a6 6 0 0 1 9 5.2v2", fill = false, stroke = true, width = 2f)
        }
    }
    val face: ImageVector by lazy {
        icon("face") {
            p("M3 7V5a2 2 0 0 1 2-2h2", fill = false, stroke = true, width = 2f)
            p("M17 3h2a2 2 0 0 1 2 2v2", fill = false, stroke = true, width = 2f)
            p("M21 17v2a2 2 0 0 1-2 2h-2", fill = false, stroke = true, width = 2f)
            p("M7 21H5a2 2 0 0 1-2-2v-2", fill = false, stroke = true, width = 2f)
            p("M8 14s1.5 2 4 2 4-2 4-2", fill = false, stroke = true, width = 2f)
            p("M9 9h.01", fill = false, stroke = true, width = 2f)
            p("M15 9h.01", fill = false, stroke = true, width = 2f)
        }
    }
    val eye: ImageVector by lazy {
        icon("eye") {
            p("M2.062 12.348a1 1 0 0 1 0-.696 10.75 10.75 0 0 1 19.876 0 1 1 0 0 1 0 .696 10.75 10.75 0 0 1-19.876 0", fill = false, stroke = true, width = 2f)
            p("M9.0 12.0A3.0 3.0 0 1 0 15.0 12.0A3.0 3.0 0 1 0 9.0 12.0Z", fill = false, stroke = true, width = 2f)
        }
    }
    val mail: ImageVector by lazy {
        icon("mail") {
            p("M4.0 4.0H20.0A2.0 2.0 0 0 1 22.0 6.0V18.0A2.0 2.0 0 0 1 20.0 20.0H4.0A2.0 2.0 0 0 1 2.0 18.0V6.0A2.0 2.0 0 0 1 4.0 4.0Z", fill = false, stroke = true, width = 2f)
            p("m22 7-8.97 5.7a1.94 1.94 0 0 1-2.06 0L2 7", fill = false, stroke = true, width = 2f)
        }
    }
    val image: ImageVector by lazy {
        icon("image") {
            p("M5.0 3.0H19.0A2.0 2.0 0 0 1 21.0 5.0V19.0A2.0 2.0 0 0 1 19.0 21.0H5.0A2.0 2.0 0 0 1 3.0 19.0V5.0A2.0 2.0 0 0 1 5.0 3.0Z", fill = false, stroke = true, width = 2f)
            p("M7.0 9.0A2.0 2.0 0 1 0 11.0 9.0A2.0 2.0 0 1 0 7.0 9.0Z", fill = false, stroke = true, width = 2f)
            p("m21 15-3.09-3.09a2 2 0 0 0-2.82 0L6 21", fill = false, stroke = true, width = 2f)
        }
    }
    val zap: ImageVector by lazy {
        icon("zap") {
            p("M4 14a1 1 0 0 1-.78-1.63l9.9-10.2a.5.5 0 0 1 .86.46l-1.92 6.02A1 1 0 0 0 13 10h7a1 1 0 0 1 .78 1.63l-9.9 10.2a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14z", fill = false, stroke = true, width = 2f)
        }
    }
    val zapOff: ImageVector by lazy {
        icon("zap-off") {
            p("M10.513 4.856 13.12 2.17a.5.5 0 0 1 .86.46l-1.377 4.317", fill = false, stroke = true, width = 2f)
            p("M15.656 10H20a1 1 0 0 1 .78 1.63l-1.72 1.773", fill = false, stroke = true, width = 2f)
            p("M16.273 16.273 10.88 21.83a.5.5 0 0 1-.86-.46l1.92-6.02A1 1 0 0 0 11 14H4a1 1 0 0 1-.78-1.63l4.507-4.643", fill = false, stroke = true, width = 2f)
            p("m2 2 20 20", fill = false, stroke = true, width = 2f)
        }
    }

    /** By the web's name, so data that names a glyph ("cart", "sim") finds it. */
    val byName: Map<String, ImageVector> by lazy {
        mapOf(
        "home" to home,
        "list" to list,
        "camera" to camera,
        "chart" to chart,
        "gauge" to gauge,
        "plus" to plus,
        "contrast" to contrast,
        "arrow-up" to arrowUp,
        "arrow-down" to arrowDown,
        "income" to income,
        "expense" to expense,
        "wallet" to wallet,
        "transfer" to transfer,
        "message" to message,
        "bank" to bank,
        "cash" to cash,
        "phone" to phone,
        "logout" to logout,
        "chevron-left" to chevronLeft,
        "chevron-right" to chevronRight,
        "tag" to tag,
        "edit" to edit,
        "trash" to trash,
        "close" to close,
        "utensils" to utensils,
        "car" to car,
        "bolt" to bolt,
        "sim" to sim,
        "piggy" to piggy,
        "card" to card,
        "cart" to cart,
        "health" to health,
        "film" to film,
        "repeat" to repeat,
        "briefcase" to briefcase,
        "gift" to gift,
        "education" to education,
        "settings" to settings,
        "user" to user,
        "eye-off" to eyeOff,
        "lock" to lock,
        "shield" to shield,
        "arrow-left" to arrowLeft,
        "copy" to copy,
        "upload" to upload,
        "file" to file,
        "chevron-down" to chevronDown,
        "check" to check,
        "fingerprint" to fingerprint,
        "face" to face,
        "eye" to eye,
        "mail" to mail,
        "image" to image,
        "zap" to zap,
        "zap-off" to zapOff,
        )
    }
}
