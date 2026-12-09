package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Monochrome 2dp stroke Lucide-style outline vector icon system.
 * Uses uniform 24x24 viewport, 2f rounded stroke, and SolidColor(Color.Black)
 * so Material3 Icon(..., tint = ...) tints cleanly across all themes & dark mode.
 */
object LucideIcons {
    private val StrokeBrush = SolidColor(Color.Black)

    private fun lucideIcon(
        name: String,
        block: ImageVector.Builder.() -> Unit
    ): ImageVector = ImageVector.Builder(
        name = name,
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply(block).build()

    private fun ImageVector.Builder.strokePath(block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = StrokeBrush,
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block
        )
    }

    private fun PathBuilder.circle(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx + r, cy)
        arcTo(r, r, 0f, isMoreThanHalf = false, isPositiveArc = true, cx - r, cy)
        close()
    }

    private fun PathBuilder.roundRect(x: Float, y: Float, w: Float, h: Float, r: Float) {
        val rx = r.coerceAtMost(w / 2f).coerceAtMost(h / 2f)
        moveTo(x + rx, y)
        lineTo(x + w - rx, y)
        arcTo(rx, rx, 0f, false, true, x + w, y + rx)
        lineTo(x + w, y + h - rx)
        arcTo(rx, rx, 0f, false, true, x + w - rx, y + h)
        lineTo(x + rx, y + h)
        arcTo(rx, rx, 0f, false, true, x, y + h - rx)
        lineTo(x, y + rx)
        arcTo(rx, rx, 0f, false, true, x + rx, y)
        close()
    }

    val Home: ImageVector by lazy {
        lucideIcon("lucide_home") {
            strokePath {
                moveTo(3f, 10f)
                lineTo(12f, 3f)
                lineTo(21f, 10f)
                verticalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 19f, 22f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 20f)
                close()
                moveTo(9f, 22f)
                verticalLineTo(12f)
                horizontalLineTo(15f)
                verticalLineTo(22f)
            }
        }
    }

    val CheckSquare: ImageVector by lazy {
        lucideIcon("lucide_check_square") {
            strokePath {
                roundRect(3f, 3f, 18f, 18f, 3f)
                moveTo(8.5f, 12.2f)
                lineTo(11f, 14.7f)
                lineTo(15.8f, 9.5f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        lucideIcon("lucide_sparkles") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(13.8f, 8.2f)
                lineTo(19f, 10f)
                lineTo(13.8f, 11.8f)
                lineTo(12f, 17f)
                lineTo(10.2f, 11.8f)
                lineTo(5f, 10f)
                lineTo(10.2f, 8.2f)
                close()
                moveTo(19f, 15f)
                lineTo(19.8f, 17.2f)
                lineTo(22f, 18f)
                lineTo(19.8f, 18.8f)
                lineTo(19f, 21f)
                lineTo(18.2f, 18.8f)
                lineTo(16f, 18f)
                lineTo(18.2f, 17.2f)
                close()
            }
        }
    }

    val Settings: ImageVector by lazy {
        lucideIcon("lucide_settings") {
            strokePath {
                circle(12f, 12f, 3.2f)
                moveTo(12f, 2.5f)
                lineTo(12f, 5f)
                moveTo(12f, 19f)
                lineTo(12f, 21.5f)
                moveTo(2.5f, 12f)
                lineTo(5f, 12f)
                moveTo(19f, 12f)
                lineTo(21.5f, 12f)
                moveTo(5.3f, 5.3f)
                lineTo(7.1f, 7.1f)
                moveTo(16.9f, 16.9f)
                lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f)
                lineTo(16.9f, 7.1f)
                moveTo(7.1f, 16.9f)
                lineTo(5.3f, 18.7f)
                circle(12f, 12f, 7.2f)
            }
        }
    }

    val Cat: ImageVector by lazy {
        lucideIcon("lucide_cat") {
            strokePath {
                moveTo(12f, 5f)
                curveTo(14.8f, 5f, 16.8f, 5.8f, 17.8f, 6.4f)
                lineTo(20.2f, 4f)
                lineTo(20.5f, 9.2f)
                curveTo(21f, 10.4f, 21f, 12f, 21f, 13.4f)
                curveTo(21f, 17.6f, 17.2f, 20.5f, 12f, 20.5f)
                curveTo(6.8f, 20.5f, 3f, 17.6f, 3f, 13.4f)
                curveTo(3f, 12f, 3f, 10.4f, 3.5f, 9.2f)
                lineTo(3.8f, 4f)
                lineTo(6.2f, 6.4f)
                curveTo(7.2f, 5.8f, 9.2f, 5f, 12f, 5f)
                close()
                moveTo(8.5f, 12f)
                lineTo(8.5f, 12.6f)
                moveTo(15.5f, 12f)
                lineTo(15.5f, 12.6f)
                moveTo(10.8f, 15.2f)
                lineTo(12f, 16.2f)
                lineTo(13.2f, 15.2f)
            }
        }
    }

    val Droplet: ImageVector by lazy {
        lucideIcon("lucide_droplet") {
            strokePath {
                moveTo(12f, 2.5f)
                curveTo(12f, 2.5f, 5.5f, 10f, 5.5f, 14.5f)
                arcTo(6.5f, 6.5f, 0f, false, false, 18.5f, 14.5f)
                curveTo(18.5f, 10f, 12f, 2.5f, 12f, 2.5f)
                close()
            }
        }
    }

    val Camera: ImageVector by lazy {
        lucideIcon("lucide_camera") {
            strokePath {
                moveTo(4f, 7f)
                horizontalLineTo(7.5f)
                lineTo(9.2f, 4.5f)
                horizontalLineTo(14.8f)
                lineTo(16.5f, 7f)
                horizontalLineTo(20f)
                arcTo(2f, 2f, 0f, false, true, 22f, 9f)
                verticalLineTo(18f)
                arcTo(2f, 2f, 0f, false, true, 20f, 20f)
                horizontalLineTo(4f)
                arcTo(2f, 2f, 0f, false, true, 2f, 18f)
                verticalLineTo(9f)
                arcTo(2f, 2f, 0f, false, true, 4f, 7f)
                close()
                circle(12f, 13.2f, 3.4f)
            }
        }
    }

    val Video: ImageVector by lazy {
        lucideIcon("lucide_video") {
            strokePath {
                roundRect(2.5f, 6f, 13.5f, 12f, 2.2f)
                moveTo(16f, 10.5f)
                lineTo(21.5f, 7.5f)
                verticalLineTo(16.5f)
                lineTo(16f, 13.5f)
                close()
            }
        }
    }

    val Check: ImageVector by lazy {
        lucideIcon("lucide_check") {
            strokePath {
                moveTo(5f, 12.5f)
                lineTo(9.5f, 17f)
                lineTo(19f, 7f)
            }
        }
    }

    val CheckCheck: ImageVector by lazy {
        lucideIcon("lucide_check_check") {
            strokePath {
                moveTo(2.5f, 13f)
                lineTo(6.5f, 17f)
                lineTo(15f, 7.5f)
                moveTo(9.5f, 17f)
                lineTo(11f, 18.5f)
                lineTo(21f, 7.5f)
            }
        }
    }

    val CircleCheck: ImageVector by lazy {
        lucideIcon("lucide_circle_check") {
            strokePath {
                circle(12f, 12f, 9f)
                moveTo(8.5f, 12.3f)
                lineTo(11f, 14.8f)
                lineTo(15.8f, 9.6f)
            }
        }
    }

    val CircleAlert: ImageVector by lazy {
        lucideIcon("lucide_circle_alert") {
            strokePath {
                circle(12f, 12f, 9f)
                moveTo(12f, 8f)
                verticalLineTo(12.5f)
                moveTo(12f, 16f)
                verticalLineTo(16.2f)
            }
        }
    }

    val ChevronDown: ImageVector by lazy {
        lucideIcon("lucide_chevron_down") {
            strokePath {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }
    }

    val ChevronUp: ImageVector by lazy {
        lucideIcon("lucide_chevron_up") {
            strokePath {
                moveTo(6f, 15f)
                lineTo(12f, 9f)
                lineTo(18f, 15f)
            }
        }
    }

    val ChevronLeft: ImageVector by lazy {
        lucideIcon("lucide_chevron_left") {
            strokePath {
                moveTo(15f, 6f)
                lineTo(9f, 12f)
                lineTo(15f, 18f)
            }
        }
    }

    val ChevronRight: ImageVector by lazy {
        lucideIcon("lucide_chevron_right") {
            strokePath {
                moveTo(9f, 6f)
                lineTo(15f, 12f)
                lineTo(9f, 18f)
            }
        }
    }

    val ArrowLeft: ImageVector by lazy {
        lucideIcon("lucide_arrow_left") {
            strokePath {
                moveTo(19f, 12f)
                horizontalLineTo(5f)
                moveTo(11f, 6f)
                lineTo(5f, 12f)
                lineTo(11f, 18f)
            }
        }
    }

    val ArrowRight: ImageVector by lazy {
        lucideIcon("lucide_arrow_right") {
            strokePath {
                moveTo(5f, 12f)
                horizontalLineTo(19f)
                moveTo(13f, 6f)
                lineTo(19f, 12f)
                lineTo(13f, 18f)
            }
        }
    }

    val RotateCcw: ImageVector by lazy {
        lucideIcon("lucide_rotate_ccw") {
            strokePath {
                moveTo(4f, 5f)
                verticalLineTo(10f)
                horizontalLineTo(9f)
                moveTo(4.5f, 9.8f)
                arcTo(8.5f, 8.5f, 0f, true, true, 5.2f, 16f)
            }
        }
    }

    val RefreshCw: ImageVector by lazy {
        lucideIcon("lucide_refresh_cw") {
            strokePath {
                moveTo(20f, 4f)
                verticalLineTo(9f)
                horizontalLineTo(15f)
                moveTo(4f, 20f)
                verticalLineTo(15f)
                horizontalLineTo(9f)
                moveTo(19.5f, 8.8f)
                arcTo(8f, 8f, 0f, false, false, 6f, 6.4f)
                moveTo(4.5f, 15.2f)
                arcTo(8f, 8f, 0f, false, false, 18f, 17.6f)
            }
        }
    }

    val Gauge: ImageVector by lazy {
        lucideIcon("lucide_gauge") {
            strokePath {
                circle(12f, 12f, 9f)
                moveTo(12f, 12f)
                lineTo(16f, 8f)
                moveTo(12f, 12f)
                lineTo(12.2f, 12.2f)
            }
        }
    }

    val BookOpen: ImageVector by lazy {
        lucideIcon("lucide_book_open") {
            strokePath {
                moveTo(2.5f, 5f)
                horizontalLineTo(8.5f)
                arcTo(3.5f, 3.5f, 0f, false, true, 12f, 8.5f)
                verticalLineTo(20f)
                arcTo(2.5f, 2.5f, 0f, false, false, 9.5f, 17.5f)
                horizontalLineTo(2.5f)
                close()
                moveTo(21.5f, 5f)
                horizontalLineTo(15.5f)
                arcTo(3.5f, 3.5f, 0f, false, false, 12f, 8.5f)
                verticalLineTo(20f)
                arcTo(2.5f, 2.5f, 0f, false, true, 14.5f, 17.5f)
                horizontalLineTo(21.5f)
                close()
            }
        }
    }

    val Mic: ImageVector by lazy {
        lucideIcon("lucide_mic") {
            strokePath {
                roundRect(9f, 3f, 6f, 11f, 3f)
                moveTo(5.5f, 11f)
                arcTo(6.5f, 6.5f, 0f, false, false, 18.5f, 11f)
                moveTo(12f, 17.5f)
                verticalLineTo(21f)
                moveTo(8.5f, 21f)
                horizontalLineTo(15.5f)
            }
        }
    }

    val Volume2: ImageVector by lazy {
        lucideIcon("lucide_volume_2") {
            strokePath {
                moveTo(3f, 9.5f)
                horizontalLineTo(7f)
                lineTo(12f, 5.5f)
                verticalLineTo(18.5f)
                lineTo(7f, 14.5f)
                horizontalLineTo(3f)
                close()
                moveTo(15.5f, 9f)
                arcTo(4f, 4f, 0f, false, true, 15.5f, 15f)
                moveTo(18.5f, 6.5f)
                arcTo(7.5f, 7.5f, 0f, false, true, 18.5f, 17.5f)
            }
        }
    }

    val VolumeX: ImageVector by lazy {
        lucideIcon("lucide_volume_x") {
            strokePath {
                moveTo(3f, 9.5f)
                horizontalLineTo(7f)
                lineTo(12f, 5.5f)
                verticalLineTo(18.5f)
                lineTo(7f, 14.5f)
                horizontalLineTo(3f)
                close()
                moveTo(16f, 9.5f)
                lineTo(21f, 14.5f)
                moveTo(21f, 9.5f)
                lineTo(16f, 14.5f)
            }
        }
    }

    val Download: ImageVector by lazy {
        lucideIcon("lucide_download") {
            strokePath {
                moveTo(12f, 4f)
                verticalLineTo(15f)
                moveTo(7.5f, 10.5f)
                lineTo(12f, 15f)
                lineTo(16.5f, 10.5f)
                moveTo(4f, 17f)
                verticalLineTo(19f)
                arcTo(1.5f, 1.5f, 0f, false, false, 5.5f, 20.5f)
                horizontalLineTo(18.5f)
                arcTo(1.5f, 1.5f, 0f, false, false, 20f, 19f)
                verticalLineTo(17f)
            }
        }
    }

    val Share2: ImageVector by lazy {
        lucideIcon("lucide_share_2") {
            strokePath {
                circle(18f, 5.5f, 2.5f)
                circle(6f, 12f, 2.5f)
                circle(18f, 18.5f, 2.5f)
                moveTo(8.2f, 10.8f)
                lineTo(15.8f, 6.7f)
                moveTo(8.2f, 13.2f)
                lineTo(15.8f, 17.3f)
            }
        }
    }

    val FileText: ImageVector by lazy {
        lucideIcon("lucide_file_text") {
            strokePath {
                moveTo(6f, 3f)
                horizontalLineTo(14.5f)
                lineTo(19f, 7.5f)
                verticalLineTo(20f)
                arcTo(1.5f, 1.5f, 0f, false, true, 17.5f, 21.5f)
                horizontalLineTo(6f)
                arcTo(1.5f, 1.5f, 0f, false, true, 4.5f, 20f)
                verticalLineTo(4.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 6f, 3f)
                close()
                moveTo(14f, 3f)
                verticalLineTo(8f)
                horizontalLineTo(19f)
                moveTo(8.5f, 12.5f)
                horizontalLineTo(15.5f)
                moveTo(8.5f, 16.5f)
                horizontalLineTo(13.5f)
            }
        }
    }

    val Shield: ImageVector by lazy {
        lucideIcon("lucide_shield") {
            strokePath {
                moveTo(12f, 2.8f)
                lineTo(19.5f, 5.8f)
                verticalLineTo(11.5f)
                curveTo(19.5f, 16.3f, 16.2f, 19.8f, 12f, 21.2f)
                curveTo(7.8f, 19.8f, 4.5f, 16.3f, 4.5f, 11.5f)
                verticalLineTo(5.8f)
                close()
            }
        }
    }

    val ShieldCheck: ImageVector by lazy {
        lucideIcon("lucide_shield_check") {
            strokePath {
                moveTo(12f, 2.8f)
                lineTo(19.5f, 5.8f)
                verticalLineTo(11.5f)
                curveTo(19.5f, 16.3f, 16.2f, 19.8f, 12f, 21.2f)
                curveTo(7.8f, 19.8f, 4.5f, 16.3f, 4.5f, 11.5f)
                verticalLineTo(5.8f)
                close()
                moveTo(8.8f, 12.2f)
                lineTo(11f, 14.4f)
                lineTo(15.5f, 9.8f)
            }
        }
    }

    val Lock: ImageVector by lazy {
        lucideIcon("lucide_lock") {
            strokePath {
                roundRect(4.5f, 11f, 15f, 10f, 2.2f)
                moveTo(7.5f, 11f)
                verticalLineTo(7.5f)
                arcTo(4.5f, 4.5f, 0f, false, true, 16.5f, 7.5f)
                verticalLineTo(11f)
            }
        }
    }

    val Unlock: ImageVector by lazy {
        lucideIcon("lucide_unlock") {
            strokePath {
                roundRect(4.5f, 11f, 15f, 10f, 2.2f)
                moveTo(7.5f, 11f)
                verticalLineTo(7.5f)
                arcTo(4.5f, 4.5f, 0f, false, true, 16f, 6f)
            }
        }
    }

    val Sliders: ImageVector by lazy {
        lucideIcon("lucide_sliders") {
            strokePath {
                moveTo(4f, 21f)
                verticalLineTo(14f)
                moveTo(4f, 10f)
                verticalLineTo(3f)
                moveTo(12f, 21f)
                verticalLineTo(12f)
                moveTo(12f, 8f)
                verticalLineTo(3f)
                moveTo(20f, 21f)
                verticalLineTo(16f)
                moveTo(20f, 12f)
                verticalLineTo(3f)
                moveTo(2f, 14f)
                horizontalLineTo(6f)
                moveTo(10f, 8f)
                horizontalLineTo(14f)
                moveTo(18f, 16f)
                horizontalLineTo(22f)
            }
        }
    }

    val Play: ImageVector by lazy {
        lucideIcon("lucide_play") {
            strokePath {
                moveTo(6.5f, 4.5f)
                lineTo(19f, 12f)
                lineTo(6.5f, 19.5f)
                close()
            }
        }
    }

    val Pause: ImageVector by lazy {
        lucideIcon("lucide_pause") {
            strokePath {
                roundRect(6f, 4.5f, 4f, 15f, 1f)
                roundRect(14f, 4.5f, 4f, 15f, 1f)
            }
        }
    }

    val Square: ImageVector by lazy {
        lucideIcon("lucide_square") {
            strokePath {
                roundRect(5f, 5f, 14f, 14f, 2f)
            }
        }
    }

    val Eye: ImageVector by lazy {
        lucideIcon("lucide_eye") {
            strokePath {
                moveTo(2.5f, 12f)
                curveTo(5f, 6.8f, 8.8f, 5f, 12f, 5f)
                curveTo(15.2f, 5f, 19f, 6.8f, 21.5f, 12f)
                curveTo(19f, 17.2f, 15.2f, 19f, 12f, 19f)
                curveTo(8.8f, 19f, 5f, 17.2f, 2.5f, 12f)
                close()
                circle(12f, 12f, 2.8f)
            }
        }
    }

    val Sun: ImageVector by lazy {
        lucideIcon("lucide_sun") {
            strokePath {
                circle(12f, 12f, 4f)
                moveTo(12f, 2.5f)
                verticalLineTo(4.5f)
                moveTo(12f, 19.5f)
                verticalLineTo(21.5f)
                moveTo(2.5f, 12f)
                horizontalLineTo(4.5f)
                moveTo(19.5f, 12f)
                horizontalLineTo(21.5f)
                moveTo(5.3f, 5.3f)
                lineTo(6.8f, 6.8f)
                moveTo(17.2f, 17.2f)
                lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f)
                lineTo(17.2f, 6.8f)
                moveTo(6.8f, 17.2f)
                lineTo(5.3f, 18.7f)
            }
        }
    }

    val Moon: ImageVector by lazy {
        lucideIcon("lucide_moon") {
            strokePath {
                moveTo(20f, 14.5f)
                arcTo(8.5f, 8.5f, 0f, true, true, 9.5f, 4f)
                arcTo(6.8f, 6.8f, 0f, false, false, 20f, 14.5f)
                close()
            }
        }
    }

    val AlarmClock: ImageVector by lazy {
        lucideIcon("lucide_alarm_clock") {
            strokePath {
                circle(12f, 13f, 7.5f)
                moveTo(12f, 9f)
                verticalLineTo(13f)
                lineTo(14.8f, 14.8f)
                moveTo(5f, 3.5f)
                lineTo(3f, 5.8f)
                moveTo(19f, 3.5f)
                lineTo(21f, 5.8f)
            }
        }
    }

    val Armchair: ImageVector by lazy {
        lucideIcon("lucide_armchair") {
            strokePath {
                moveTo(5f, 11f)
                verticalLineTo(7f)
                arcTo(2f, 2f, 0f, false, true, 7f, 5f)
                horizontalLineTo(17f)
                arcTo(2f, 2f, 0f, false, true, 19f, 7f)
                verticalLineTo(11f)
                moveTo(3.5f, 11f)
                horizontalLineTo(5.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 7f, 12.5f)
                verticalLineTo(14f)
                horizontalLineTo(17f)
                verticalLineTo(12.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 18.5f, 11f)
                horizontalLineTo(20.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 22f, 12.5f)
                verticalLineTo(17f)
                horizontalLineTo(2f)
                verticalLineTo(12.5f)
                arcTo(1.5f, 1.5f, 0f, false, true, 3.5f, 11f)
                close()
                moveTo(5f, 17f)
                verticalLineTo(19.5f)
                moveTo(19f, 17f)
                verticalLineTo(19.5f)
            }
        }
    }

    val ShoppingBag: ImageVector by lazy {
        lucideIcon("lucide_shopping_bag") {
            strokePath {
                moveTo(5f, 7.5f)
                horizontalLineTo(19f)
                lineTo(20f, 20f)
                horizontalLineTo(4f)
                close()
                moveTo(8.5f, 7.5f)
                verticalLineTo(6.5f)
                arcTo(3.5f, 3.5f, 0f, false, true, 15.5f, 6.5f)
                verticalLineTo(7.5f)
            }
        }
    }

    val Award: ImageVector by lazy {
        lucideIcon("lucide_award") {
            strokePath {
                circle(12f, 9f, 5.5f)
                moveTo(8.5f, 13.5f)
                lineTo(7f, 21f)
                lineTo(12f, 18.2f)
                lineTo(17f, 21f)
                lineTo(15.5f, 13.5f)
            }
        }
    }

    val Gift: ImageVector by lazy {
        lucideIcon("lucide_gift") {
            strokePath {
                roundRect(3.5f, 8.5f, 17f, 3.5f, 1f)
                roundRect(5f, 12f, 14f, 8.5f, 1.5f)
                moveTo(12f, 8.5f)
                verticalLineTo(20.5f)
                moveTo(12f, 8.5f)
                curveTo(10f, 8.5f, 7.5f, 7f, 7.5f, 5f)
                curveTo(7.5f, 3.6f, 9f, 3f, 10.2f, 4f)
                lineTo(12f, 8.5f)
                moveTo(12f, 8.5f)
                curveTo(14f, 8.5f, 16.5f, 7f, 16.5f, 5f)
                curveTo(16.5f, 3.6f, 15f, 3f, 13.8f, 4f)
                lineTo(12f, 8.5f)
            }
        }
    }

    val MessageCircle: ImageVector by lazy {
        lucideIcon("lucide_message_circle") {
            strokePath {
                moveTo(20f, 11.5f)
                arcTo(8.2f, 8.2f, 0f, false, true, 7.8f, 18.6f)
                lineTo(3.5f, 20f)
                lineTo(4.9f, 15.7f)
                arcTo(8.2f, 8.2f, 0f, true, true, 20f, 11.5f)
                close()
            }
        }
    }

    val Palette: ImageVector by lazy {
        lucideIcon("lucide_palette") {
            strokePath {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, false, 12f, 21f)
                curveTo(13.8f, 21f, 14.5f, 19.8f, 14.5f, 18.5f)
                curveTo(14.5f, 17.2f, 15.3f, 16.3f, 16.5f, 16.3f)
                horizontalLineTo(18f)
                curveTo(19.9f, 16.3f, 21f, 14.8f, 21f, 12.8f)
                arcTo(9f, 9f, 0f, false, false, 12f, 3f)
                close()
                circle(7.8f, 10.2f, 0.8f)
                circle(11.5f, 7.2f, 0.8f)
                circle(16f, 9.8f, 0.8f)
                circle(7.8f, 14.8f, 0.8f)
            }
        }
    }

    val Wand2: ImageVector by lazy {
        lucideIcon("lucide_wand_2") {
            strokePath {
                moveTo(4f, 20f)
                lineTo(16.5f, 7.5f)
                moveTo(14f, 4f)
                lineTo(14.6f, 5.6f)
                lineTo(16.2f, 6.2f)
                lineTo(14.6f, 6.8f)
                lineTo(14f, 8.4f)
                lineTo(13.4f, 6.8f)
                lineTo(11.8f, 6.2f)
                lineTo(13.4f, 5.6f)
                close()
                moveTo(19f, 11f)
                lineTo(19.5f, 12.2f)
                lineTo(20.8f, 12.7f)
                lineTo(19.5f, 13.2f)
                lineTo(19f, 14.5f)
                lineTo(18.5f, 13.2f)
                lineTo(17.2f, 12.7f)
                lineTo(18.5f, 12.2f)
                close()
            }
        }
    }

    val Bell: ImageVector by lazy {
        lucideIcon("lucide_bell") {
            strokePath {
                moveTo(6f, 16f)
                horizontalLineTo(18f)
                lineTo(17f, 14f)
                verticalLineTo(10f)
                arcTo(5f, 5f, 0f, false, false, 7f, 10f)
                verticalLineTo(14f)
                close()
                moveTo(10f, 19f)
                arcTo(2.2f, 2.2f, 0f, false, false, 14f, 19f)
            }
        }
    }

    val Plus: ImageVector by lazy {
        lucideIcon("lucide_plus") {
            strokePath {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5f, 12f)
                horizontalLineTo(19f)
            }
        }
    }

    val Trash2: ImageVector by lazy {
        lucideIcon("lucide_trash_2") {
            strokePath {
                moveTo(4f, 6.5f)
                horizontalLineTo(20f)
                moveTo(9f, 6.5f)
                verticalLineTo(4.5f)
                horizontalLineTo(15f)
                verticalLineTo(6.5f)
                moveTo(6.5f, 6.5f)
                lineTo(7.5f, 19.5f)
                horizontalLineTo(16.5f)
                lineTo(17.5f, 6.5f)
                moveTo(10f, 10.5f)
                verticalLineTo(16f)
                moveTo(14f, 10.5f)
                verticalLineTo(16f)
            }
        }
    }

    val Cube: ImageVector by lazy {
        lucideIcon("lucide_cube") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(20f, 7.5f)
                verticalLineTo(16.5f)
                lineTo(12f, 21f)
                lineTo(4f, 16.5f)
                verticalLineTo(7.5f)
                close()
                moveTo(12f, 12f)
                verticalLineTo(21f)
                moveTo(12f, 12f)
                lineTo(20f, 7.5f)
                moveTo(12f, 12f)
                lineTo(4f, 7.5f)
            }
        }
    }

    val Globe: ImageVector by lazy {
        lucideIcon("lucide_globe") {
            strokePath {
                circle(12f, 12f, 9f)
                moveTo(3f, 12f)
                horizontalLineTo(21f)
                moveTo(12f, 3f)
                curveTo(14.8f, 6f, 14.8f, 18f, 12f, 21f)
                curveTo(9.2f, 18f, 9.2f, 6f, 12f, 3f)
            }
        }
    }

    val Dumbbell: ImageVector by lazy {
        lucideIcon("lucide_dumbbell") {
            strokePath {
                moveTo(7.5f, 12f)
                horizontalLineTo(16.5f)
                roundRect(4.5f, 7.5f, 3f, 9f, 1f)
                roundRect(16.5f, 7.5f, 3f, 9f, 1f)
                moveTo(2.5f, 9.5f)
                verticalLineTo(14.5f)
                moveTo(21.5f, 9.5f)
                verticalLineTo(14.5f)
            }
        }
    }

    val Flame: ImageVector by lazy {
        lucideIcon("lucide_flame") {
            strokePath {
                moveTo(12f, 2.8f)
                curveTo(15.2f, 6.2f, 18.5f, 9.5f, 18.5f, 14f)
                arcTo(6.5f, 6.5f, 0f, true, true, 5.5f, 14f)
                curveTo(5.5f, 11.2f, 7f, 8.8f, 8.5f, 7.2f)
                curveTo(8.8f, 9.4f, 10.2f, 10.4f, 10.8f, 10.6f)
                curveTo(10.5f, 7.8f, 11f, 5f, 12f, 2.8f)
                close()
            }
        }
    }

    val Heart: ImageVector by lazy {
        lucideIcon("lucide_heart") {
            strokePath {
                moveTo(12f, 20f)
                curveTo(12f, 20f, 4f, 14.8f, 4f, 9.2f)
                arcTo(4.3f, 4.3f, 0f, false, true, 12f, 6.8f)
                arcTo(4.3f, 4.3f, 0f, false, true, 20f, 9.2f)
                curveTo(20f, 14.8f, 12f, 20f, 12f, 20f)
                close()
            }
        }
    }

    val User: ImageVector by lazy {
        lucideIcon("lucide_user") {
            strokePath {
                circle(12f, 8f, 3.8f)
                moveTo(5f, 20f)
                arcTo(7f, 6f, 0f, false, true, 19f, 20f)
            }
        }
    }

    val Star: ImageVector by lazy {
        lucideIcon("lucide_star") {
            strokePath {
                moveTo(12f, 3f)
                lineTo(14.7f, 8.6f)
                lineTo(20.8f, 9.5f)
                lineTo(16.4f, 13.8f)
                lineTo(17.4f, 19.9f)
                lineTo(12f, 17f)
                lineTo(6.6f, 19.9f)
                lineTo(7.6f, 13.8f)
                lineTo(3.2f, 9.5f)
                lineTo(9.3f, 8.6f)
                close()
            }
        }
    }

    val Activity: ImageVector by lazy {
        lucideIcon("lucide_activity") {
            strokePath {
                moveTo(2.5f, 12f)
                horizontalLineTo(6.5f)
                lineTo(9.5f, 4.5f)
                lineTo(14.5f, 19.5f)
                lineTo(17.5f, 12f)
                horizontalLineTo(21.5f)
            }
        }
    }

    val Image: ImageVector by lazy {
        lucideIcon("lucide_image") {
            strokePath {
                roundRect(3.5f, 4f, 17f, 16f, 2.2f)
                circle(8.5f, 9f, 1.5f)
                moveTo(20.5f, 15.5f)
                lineTo(16f, 11f)
                lineTo(6.5f, 20f)
            }
        }
    }

    val FlipHorizontal: ImageVector by lazy {
        lucideIcon("lucide_flip_horizontal") {
            strokePath {
                moveTo(8f, 5f)
                lineTo(3f, 12f)
                lineTo(8f, 19f)
                close()
                moveTo(16f, 5f)
                lineTo(21f, 12f)
                lineTo(16f, 19f)
                close()
                moveTo(12f, 3.5f)
                verticalLineTo(20.5f)
            }
        }
    }

    val TreePine: ImageVector by lazy {
        lucideIcon("lucide_tree_pine") {
            strokePath {
                moveTo(12f, 2.5f)
                lineTo(17.5f, 9.5f)
                horizontalLineTo(14.5f)
                lineTo(19f, 16.5f)
                horizontalLineTo(5f)
                lineTo(9.5f, 9.5f)
                horizontalLineTo(6.5f)
                close()
                moveTo(12f, 16.5f)
                verticalLineTo(21f)
            }
        }
    }

    val Calendar: ImageVector by lazy {
        lucideIcon("lucide_calendar") {
            strokePath {
                roundRect(3.5f, 5f, 17f, 16f, 2f)
                moveTo(8f, 3f)
                verticalLineTo(6.5f)
                moveTo(16f, 3f)
                verticalLineTo(6.5f)
                moveTo(3.5f, 10f)
                horizontalLineTo(20.5f)
            }
        }
    }

    val Send: ImageVector by lazy {
        lucideIcon("lucide_send") {
            strokePath {
                moveTo(20.5f, 3.5f)
                lineTo(10f, 14f)
                moveTo(20.5f, 3.5f)
                lineTo(14f, 20.5f)
                lineTo(10f, 14f)
                lineTo(3.5f, 10f)
                close()
            }
        }
    }

    val X: ImageVector by lazy {
        lucideIcon("lucide_x") {
            strokePath {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
        }
    }

    val Circle: ImageVector by lazy {
        lucideIcon("lucide_circle") {
            strokePath {
                circle(12f, 12f, 9f)
            }
        }
    }

    val Clock: ImageVector by lazy {
        lucideIcon("lucide_clock") {
            strokePath {
                circle(12f, 12f, 9f)
                moveTo(12f, 7f)
                verticalLineTo(12f)
                lineTo(15.5f, 14f)
            }
        }
    }

    val Mail: ImageVector by lazy {
        lucideIcon("lucide_mail") {
            strokePath {
                roundRect(3f, 5f, 18f, 14f, 2f)
                moveTo(3.5f, 6.5f)
                lineTo(12f, 13f)
                lineTo(20.5f, 6.5f)
            }
        }
    }

    val Upload: ImageVector by lazy {
        lucideIcon("lucide_upload") {
            strokePath {
                moveTo(21f, 15f)
                verticalLineTo(19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(15f)
                moveTo(17f, 8f)
                lineTo(12f, 3f)
                lineTo(7f, 8f)
                moveTo(12f, 3f)
                verticalLineTo(15f)
            }
        }
    }

    val Link: ImageVector by lazy {
        lucideIcon("lucide_link") {
            strokePath {
                moveTo(10f, 13f)
                arcTo(5f, 5f, 0f, false, false, 17.54f, 13.54f)
                lineTo(20.54f, 10.54f)
                arcTo(5f, 5f, 0f, false, false, 13.47f, 3.47f)
                lineTo(11.75f, 5.18f)
                moveTo(14f, 11f)
                arcTo(5f, 5f, 0f, false, false, 6.46f, 10.46f)
                lineTo(3.46f, 13.46f)
                arcTo(5f, 5f, 0f, false, false, 10.53f, 20.53f)
                lineTo(12.24f, 18.82f)
            }
        }
    }

    val Key: ImageVector by lazy {
        lucideIcon("lucide_key") {
            strokePath {
                circle(7.5f, 15.5f, 4.5f)
                moveTo(10.7f, 12.3f)
                lineTo(20f, 3f)
                moveTo(16.5f, 6.5f)
                lineTo(19f, 9f)
                moveTo(19f, 4f)
                lineTo(21f, 6f)
            }
        }
    }

    val Music: ImageVector by lazy {
        lucideIcon("lucide_music") {
            strokePath {
                moveTo(9f, 18f)
                verticalLineTo(5f)
                lineTo(21f, 3f)
                verticalLineTo(16f)
                circle(6f, 18f, 3f)
                circle(18f, 16f, 3f)
            }
        }
    }

    val Pin: ImageVector by lazy {
        lucideIcon("lucide_pin") {
            strokePath {
                moveTo(12f, 17f)
                verticalLineTo(22f)
                moveTo(5f, 17f)
                horizontalLineTo(19f)
                verticalLineTo(15.5f)
                curveTo(19f, 14f, 17f, 13f, 16.5f, 11f)
                lineTo(15.5f, 5.5f)
                lineTo(17f, 3.5f)
                horizontalLineTo(7f)
                lineTo(8.5f, 5.5f)
                lineTo(7.5f, 11f)
                curveTo(7f, 13f, 5f, 14f, 5f, 15.5f)
                close()
            }
        }
    }

    val Pencil: ImageVector by lazy {
        lucideIcon("lucide_pencil") {
            strokePath {
                moveTo(17f, 3.5f)
                arcTo(2.1f, 2.1f, 0f, false, true, 20f, 6.5f)
                lineTo(7.5f, 19f)
                lineTo(3f, 20.5f)
                lineTo(4.5f, 16f)
                close()
                moveTo(14.5f, 6f)
                lineTo(17.5f, 9f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        lucideIcon("lucide_arrow_up") {
            strokePath {
                moveTo(12f, 19f)
                verticalLineTo(5f)
                moveTo(5.5f, 11.5f)
                lineTo(12f, 5f)
                lineTo(18.5f, 11.5f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        lucideIcon("lucide_arrow_down") {
            strokePath {
                moveTo(12f, 5f)
                verticalLineTo(19f)
                moveTo(5.5f, 12.5f)
                lineTo(12f, 19f)
                lineTo(18.5f, 12.5f)
            }
        }
    }

    val AlertTriangle: ImageVector by lazy {
        lucideIcon("lucide_alert_triangle") {
            strokePath {
                moveTo(10.3f, 4.2f)
                lineTo(2.4f, 18f)
                arcTo(2f, 2f, 0f, false, false, 4.1f, 21f)
                horizontalLineTo(19.9f)
                arcTo(2f, 2f, 0f, false, false, 21.6f, 18f)
                lineTo(13.7f, 4.2f)
                arcTo(2f, 2f, 0f, false, false, 10.3f, 4.2f)
                close()
                moveTo(12f, 9.5f)
                verticalLineTo(13.5f)
                moveTo(12f, 17f)
                horizontalLineTo(12.01f)
            }
        }
    }

    val EyeOff: ImageVector by lazy {
        lucideIcon("lucide_eye_off") {
            strokePath {
                moveTo(10.6f, 10.6f)
                arcTo(2.8f, 2.8f, 0f, false, false, 13.4f, 13.4f)
                moveTo(17.9f, 17.9f)
                curveTo(16.1f, 19.1f, 14.1f, 19.6f, 12f, 19.6f)
                curveTo(8.5f, 19.6f, 5f, 17.3f, 2.5f, 12f)
                curveTo(3.8f, 9.4f, 5.4f, 7.6f, 7.2f, 6.4f)
                moveTo(10.4f, 5.1f)
                curveTo(10.9f, 5f, 11.5f, 5f, 12f, 5f)
                curveTo(15.5f, 5f, 19f, 7.3f, 21.5f, 12f)
                curveTo(20.9f, 13.2f, 20.1f, 14.3f, 19.2f, 15.2f)
                moveTo(3f, 3f)
                lineTo(21f, 21f)
            }
        }
    }

    val Phone: ImageVector by lazy {
        lucideIcon("lucide_phone") {
            strokePath {
                moveTo(21f, 16.5f)
                verticalLineTo(19.2f)
                arcTo(2f, 2f, 0f, false, true, 18.8f, 21.2f)
                curveTo(11f, 20.4f, 4.6f, 14f, 3.8f, 6.2f)
                arcTo(2f, 2f, 0f, false, true, 5.8f, 4f)
                horizontalLineTo(8.5f)
                arcTo(1.8f, 1.8f, 0f, false, true, 10.3f, 5.5f)
                lineTo(10.9f, 8.2f)
                arcTo(1.8f, 1.8f, 0f, false, true, 10.4f, 9.9f)
                lineTo(9.1f, 11.2f)
                curveTo(10.2f, 13.2f, 11.8f, 14.8f, 13.8f, 15.9f)
                lineTo(15.1f, 14.6f)
                arcTo(1.8f, 1.8f, 0f, false, true, 16.8f, 14.1f)
                lineTo(19.5f, 14.7f)
                arcTo(1.8f, 1.8f, 0f, false, true, 21f, 16.5f)
                close()
            }
        }
    }

    val LogOut: ImageVector by lazy {
        lucideIcon("lucide_log_out") {
            strokePath {
                moveTo(9f, 21f)
                horizontalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                verticalLineTo(5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                horizontalLineTo(9f)
                moveTo(16f, 17f)
                lineTo(21f, 12f)
                lineTo(16f, 7f)
                moveTo(21f, 12f)
                horizontalLineTo(9f)
            }
        }
    }
}
