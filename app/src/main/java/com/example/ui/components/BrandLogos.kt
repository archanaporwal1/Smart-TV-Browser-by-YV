package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.SearchEngine
import com.example.data.model.SmartOmniboxResolver
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.TheaterVoid

/**
 * Authentic YouTube rounded-rectangle play button mark.
 */
@Composable
fun YouTubeBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Canvas(modifier = modifier.size(width = size * 1.32f, height = size * 0.94f)) {
        val w = this.size.width
        val h = this.size.height
        drawRoundRect(
            color = Color(0xFFFF0000),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(h * 0.28f, h * 0.28f)
        )
        val triW = w * 0.26f
        val triH = h * 0.42f
        val cx = w * 0.52f
        val cy = h * 0.5f
        val play = Path().apply {
            moveTo(cx - triW * 0.45f, cy - triH * 0.5f)
            lineTo(cx + triW * 0.55f, cy)
            lineTo(cx - triW * 0.45f, cy + triH * 0.5f)
            close()
        }
        drawPath(play, color = Color.White)
    }
}

/**
 * Authentic 4-color Google 'G' mark rendered on a crisp white circular badge.
 */
@Composable
fun GoogleBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(50))
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.76f)) {
            val stroke = this.size.minDimension * 0.22f
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)

            // Red top arc
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = -145f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            // Yellow left arc
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = 145f,
                sweepAngle = 70f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            // Green bottom arc
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 40f,
                sweepAngle = 105f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            // Blue right-bottom arc
            drawArc(
                color = Color(0xFF4285F4),
                startAngle = -6f,
                sweepAngle = 52f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Butt)
            )
            // Blue horizontal crossbar
            drawLine(
                color = Color(0xFF4285F4),
                start = Offset(this.size.width * 0.50f, this.size.height * 0.50f),
                end = Offset(this.size.width * 0.96f, this.size.height * 0.50f),
                strokeWidth = stroke,
                cap = StrokeCap.Butt
            )
        }
    }
}

/**
 * Authentic Microsoft Bing ribbon 'b' mark in Bing teal/blue.
 */
@Composable
fun BingBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF008373)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize(0.76f)) {
            val w = this.size.width
            val h = this.size.height
            // Left vertical stem + bottom-right fold
            val stem = Path().apply {
                moveTo(w * 0.22f, h * 0.10f)
                lineTo(w * 0.42f, h * 0.16f)
                lineTo(w * 0.42f, h * 0.68f)
                lineTo(w * 0.78f, h * 0.52f)
                lineTo(w * 0.78f, h * 0.70f)
                lineTo(w * 0.36f, h * 0.92f)
                lineTo(w * 0.22f, h * 0.84f)
                close()
            }
            drawPath(stem, color = Color.White)

            // Upper angled ribbon triangle
            val ribbon = Path().apply {
                moveTo(w * 0.46f, h * 0.34f)
                lineTo(w * 0.78f, h * 0.46f)
                lineTo(w * 0.78f, h * 0.62f)
                lineTo(w * 0.54f, h * 0.52f)
                close()
            }
            drawPath(ribbon, color = Color(0xFF69F0AE))
        }
    }
}

/**
 * Authentic Yahoo! purple emblem with tilted exclamation mark.
 */
@Composable
fun YahooBrandLogo(
    modifier: Modifier = Modifier,
    size: Dp = 24.dp
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF6001D2)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "y!",
            color = Color.White,
            fontSize = (size.value * 0.54f).sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = (size.value * 0.56f).sp
        )
    }
}

/**
 * Renders the authentic brand logo corresponding to a SearchEngine.
 */
@Composable
fun SearchEngineBrandLogo(
    engine: SearchEngine,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp
) {
    when (engine) {
        SearchEngine.GOOGLE -> GoogleBrandLogo(modifier = modifier, size = size)
        SearchEngine.BING -> BingBrandLogo(modifier = modifier, size = size)
        SearchEngine.YAHOO -> YahooBrandLogo(modifier = modifier, size = size)
    }
}

/**
 * Renders the authentic brand mark for known Quicklink sites (YouTube, Google, Bing, Yahoo,
 * YourView News, Wikipedia, Khan Academy, NASA) with clean fallback for custom pinned sites.
 */
@Composable
fun QuicklinkBrandLogo(
    title: String,
    url: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val host = SmartOmniboxResolver.extractHost(url)
    when {
        host.contains("youtube.com") || host.contains("youtu.be") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1F1214))
                    .border(1.dp, Color(0x55FF0000), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                YouTubeBrandLogo(size = size * 0.56f)
            }
        }
        host.contains("google.") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF182232))
                    .border(1.dp, Color(0x554285F4), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                GoogleBrandLogo(size = size * 0.62f)
            }
        }
        host.contains("bing.com") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0E2926))
                    .border(1.dp, Color(0x55008373), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                BingBrandLogo(size = size * 0.62f)
            }
        }
        host.contains("yahoo.com") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF23113A))
                    .border(1.dp, Color(0x666001D2), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                YahooBrandLogo(size = size * 0.62f)
            }
        }
        host.contains("yourview.in") -> {
            Image(
                painter = painterResource(id = R.drawable.yv_logo),
                contentDescription = "YourView News",
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, GoldAccent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
            )
        }
        host.contains("wikipedia.org") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF3F4F6))
                    .border(1.dp, Color(0xFF94A3B8), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "W",
                    fontFamily = FontFamily.Serif,
                    fontSize = (size.value * 0.52f).sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )
            }
        }
        host.contains("khanacademy.org") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0A2A24))
                    .border(1.dp, Color(0xFF14BF96), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(size * 0.55f)) {
                    val w = this.size.width
                    val h = this.size.height
                    val hex = Path().apply {
                        moveTo(w * 0.5f, 0f)
                        lineTo(w * 0.94f, h * 0.25f)
                        lineTo(w * 0.94f, h * 0.75f)
                        lineTo(w * 0.5f, h)
                        lineTo(w * 0.06f, h * 0.75f)
                        lineTo(w * 0.06f, h * 0.25f)
                        close()
                    }
                    drawPath(hex, color = Color(0xFF14BF96))
                    drawCircle(color = Color.White, radius = w * 0.14f, center = Offset(w * 0.5f, h * 0.34f))
                    drawArc(
                        color = Color.White,
                        startAngle = 15f,
                        sweepAngle = 150f,
                        useCenter = false,
                        topLeft = Offset(w * 0.24f, h * 0.40f),
                        size = Size(w * 0.52f, h * 0.36f),
                        style = Stroke(width = w * 0.11f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }
        host.contains("nasa.gov") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF0B3D91))
                    .border(1.dp, Color(0x8838BDF8), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "NASA",
                    fontSize = (size.value * 0.26f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CrispWhite
                )
            }
        }
        host.contains("diksha.gov.in") || host.contains("ncert.nic.in") -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF2B1B06))
                    .border(1.dp, Color(0x88F59E0B), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (host.contains("diksha")) "DIKSHA" else "NCERT",
                    fontSize = (size.value * 0.21f).sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color(0xFFFBBF24)
                )
            }
        }
        else -> {
            Box(
                modifier = modifier
                    .size(size)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TheaterVoid.copy(alpha = 0.88f))
                    .border(1.dp, accentColor, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (title.isNotBlank()) {
                    Text(
                        text = title.take(1).uppercase(),
                        fontSize = (size.value * 0.44f).sp,
                        fontWeight = FontWeight.Bold,
                        color = accentColor
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Public,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.padding(6.dp)
                    )
                }
            }
        }
    }
}
