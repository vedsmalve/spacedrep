package com.spacedrep.app.presentation.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.spacedrep.app.core.theme.LocalSpacedRepTokens

private val LogoIndigoBackground = Color(0xFF1E1B4B)
private val LogoOuterArcColor = Color(0xFF38BDF8)
private val LogoMiddleArcColor = Color(0xFF818CF8)
private val LogoInnerArcColor = Color(0xFFA78BFA)
private val LogoSparkColor = Color(0xFF38BDF8)

/**
 * Canonical SpacedRep brand mark matching res/drawable/ic_spacedrep_brand_mark.xml
 * and res/mipmap-anydpi-v26/ic_launcher.xml (108x108 geometry):
 * deep indigo shield, three concentric spaced-repetition arcs, cyan spark, and white base bar.
 */
@Composable
fun SpacedRepLogoMark(
    size: Dp = 32.dp,
    cornerRadius: Dp = (size.value * 0.24f).dp,
    modifier: Modifier = Modifier
) {
    val tokens = LocalSpacedRepTokens.current
    Surface(
        modifier = modifier.size(size),
        shape = RoundedCornerShape(cornerRadius),
        color = LogoIndigoBackground,
        border = BorderStroke(
            width = 1.dp,
            color = if (tokens.isDark) Color(0xFF312E81) else Color.Transparent
        )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val scaleX = this.size.width / 108f
                val scaleY = this.size.height / 108f
                fun sx(v: Float) = v * scaleX
                fun sy(v: Float) = v * scaleY
                val sMin = minOf(scaleX, scaleY)

                // Outer arc: M24,70 A36,36 0 0,1 84,70  => center (54,70), radius 36 -> angle ~180..360 (start 180, sweep 180)?
                // Wait: radius=36 at x=24..84 gives dx=30 => sin(a)=30/36 -> half-angle ~56.4 deg around top (-90 deg)!
                // Exact SVG arc endpoints (24,70) to (84,70) with r=36:
                // center cy = 70 + sqrt(36^2 - 30^2) = 70 + 19.90 = 89.90 -> sweep from 213.6 to 326.4 (112.9 deg)!
                // Let's draw exact circular arcs matching the exact SVG circle center & sweep:
                run {
                    val cx = 54f
                    val cy = 89.9f
                    val r = 36f
                    drawArc(
                        color = LogoOuterArcColor.copy(alpha = 0.48f),
                        startAngle = 213.5f,
                        sweepAngle = 113f,
                        useCenter = false,
                        topLeft = Offset(sx(cx - r), sy(cy - r)),
                        size = Size(sx(r * 2f), sy(r * 2f)),
                        style = Stroke(width = 3.2f * sMin, cap = StrokeCap.Round)
                    )
                }
                // Middle arc: M32,66 A26,26 0 0,1 76,66 => dx=22, dy=sqrt(26^2-22^2)=13.86 => cy=79.86
                run {
                    val cx = 54f
                    val cy = 79.86f
                    val r = 26f
                    drawArc(
                        color = LogoMiddleArcColor.copy(alpha = 0.82f),
                        startAngle = 212.2f,
                        sweepAngle = 115.6f,
                        useCenter = false,
                        topLeft = Offset(sx(cx - r), sy(cy - r)),
                        size = Size(sx(r * 2f), sy(r * 2f)),
                        style = Stroke(width = 3.6f * sMin, cap = StrokeCap.Round)
                    )
                }
                // Inner arc: M40,62 A16,16 0 0,1 68,62 => dx=14, dy=sqrt(16^2-14^2)=7.75 => cy=69.75
                run {
                    val cx = 54f
                    val cy = 69.75f
                    val r = 16f
                    drawArc(
                        color = LogoInnerArcColor,
                        startAngle = 209.0f,
                        sweepAngle = 122.0f,
                        useCenter = false,
                        topLeft = Offset(sx(cx - r), sy(cy - r)),
                        size = Size(sx(r * 2f), sy(r * 2f)),
                        style = Stroke(width = 4.0f * sMin, cap = StrokeCap.Round)
                    )
                }
                // Cyan spark node at (54, 42), r=6
                drawCircle(
                    color = LogoSparkColor,
                    radius = 6f * sMin,
                    center = Offset(sx(54f), sy(42f))
                )
                // Grounded base platform bar (50, 68, width=8, height=4, rx=1.5)
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(sx(50f), sy(68f)),
                    size = Size(sx(8f), sy(4f)),
                    cornerRadius = CornerRadius(1.5f * sMin, 1.5f * sMin)
                )
            }
        }
    }
}
