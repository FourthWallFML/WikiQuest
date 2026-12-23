package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.QuestionMedia
import java.util.Locale
import kotlin.math.abs

@Composable
fun FlagPromptView(
    media: QuestionMedia.Flag,
    modifier: Modifier = Modifier
) {
    var imageLoaded by remember(media.flagImageUrl) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("flag_prompt_view"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
            shadowElevation = 2.dp,
            modifier = Modifier
                .widthIn(max = 260.dp)
                .fillMaxWidth(0.78f)
                .aspectRatio(1.52f)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(10.dp),
                contentAlignment = Alignment.Center
            ) {
                if (!imageLoaded) {
                    Text(
                        text = media.emojiFallback,
                        fontSize = 68.sp
                    )
                }
                AsyncImage(
                    model = media.flagImageUrl,
                    contentDescription = "Nationale vlag om te raden",
                    contentScale = ContentScale.Fit,
                    onSuccess = { imageLoaded = true },
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                )
            }
        }
    }
}

@Composable
fun CountryBadgeView(
    media: QuestionMedia.CountryBadge,
    modifier: Modifier = Modifier
) {
    var imageLoaded by remember(media.flagImageUrl) { mutableStateOf(false) }

    Row(
        modifier = modifier.testTag("country_badge_view"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(width = 40.dp, height = 28.dp)
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                if (!imageLoaded) {
                    Text(text = media.emojiFallback, fontSize = 18.sp)
                }
                AsyncImage(
                    model = media.flagImageUrl,
                    contentDescription = "Vlag van het land",
                    contentScale = ContentScale.Crop,
                    onSuccess = { imageLoaded = true },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.secondaryContainer
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = media.region,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
fun WorldMapLocationView(
    media: QuestionMedia.MapLocation,
    isRevealed: Boolean,
    modifier: Modifier = Modifier
) {
    var isZoomed by remember(media.latitude, media.longitude) { mutableStateOf(true) }
    val darkTheme = isSystemInDarkTheme()

    val pulseTransition = rememberInfiniteTransition(label = "map_pin_pulse")
    val pulseRadiusFactor by pulseTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 2.4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_radius"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    val oceanTop = if (darkTheme) Color(0xFF10253A) else Color(0xFF1A3B5C)
    val oceanBottom = if (darkTheme) Color(0xFF0A1A2B) else Color(0xFF122C47)
    val landFill = if (darkTheme) Color(0xFF3E5649) else Color(0xFFE7E2D0)
    val landStroke = if (darkTheme) Color(0xFF6B8A79) else Color(0xFF9EB09E)
    val gridColor = Color(0xFFFFFFFF).copy(alpha = 0.13f)
    val equatorColor = Color(0xFFFFD875).copy(alpha = 0.30f)
    val pinColor = Color(0xFFEF473A)

    Surface(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(216.dp)
            .testTag("world_map_location_view")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(oceanTop, oceanBottom)
                    )
                )

                // Compute viewport bounds in lon/lat degrees
                val lonSpan: Double
                val latSpan: Double
                val centerLon: Double
                val centerLat: Double

                if (isZoomed) {
                    val (targetLonSpan, targetLatSpan) = when (media.region) {
                        "Caraïben" -> 42.0 to 24.0
                        "VS (staten)" -> 64.0 to 36.0
                        "Europa" -> 68.0 to 38.0
                        else -> 120.0 to 64.0
                    }
                    lonSpan = targetLonSpan
                    latSpan = targetLatSpan
                    centerLon = media.longitude.coerceIn(-180.0 + lonSpan / 2.0, 180.0 - lonSpan / 2.0)
                    centerLat = media.latitude.coerceIn(-62.0 + latSpan / 2.0, 78.0 - latSpan / 2.0)
                } else {
                    lonSpan = 360.0
                    latSpan = 148.0
                    centerLon = 10.0
                    centerLat = 12.0
                }

                val minLon = centerLon - lonSpan / 2.0
                val maxLon = centerLon + lonSpan / 2.0
                val minLat = centerLat - latSpan / 2.0
                val maxLat = centerLat + latSpan / 2.0

                fun project(lon: Double, lat: Double): Offset {
                    val x = ((lon - minLon) / (maxLon - minLon)).toFloat() * size.width
                    val y = ((maxLat - lat) / (maxLat - minLat)).toFloat() * size.height
                    return Offset(x, y)
                }

                // Graticule grid lines
                val lonStep = when {
                    !isZoomed -> 30
                    lonSpan <= 50.0 -> 5
                    lonSpan <= 75.0 -> 10
                    else -> 15
                }
                val latStep = when {
                    !isZoomed -> 20
                    latSpan <= 30.0 -> 5
                    latSpan <= 45.0 -> 10
                    else -> 15
                }
                for (lon in -180..180 step lonStep) {
                    val x = project(lon.toDouble(), 0.0).x
                    if (x in 0f..size.width) {
                        drawLine(
                            color = gridColor,
                            start = Offset(x, 0f),
                            end = Offset(x, size.height),
                            strokeWidth = 1f
                        )
                    }
                }
                for (lat in -60..80 step latStep) {
                    val y = project(0.0, lat.toDouble()).y
                    if (y in 0f..size.height) {
                        val isEquator = lat == 0
                        drawLine(
                            color = if (isEquator) equatorColor else gridColor,
                            start = Offset(0f, y),
                            end = Offset(size.width, y),
                            strokeWidth = if (isEquator) 1.5f else 1f,
                            pathEffect = if (isEquator) PathEffect.dashPathEffect(floatArrayOf(10f, 8f)) else null
                        )
                    }
                }

                // Draw continent & major island polygons
                WORLD_LANDMASS_POLYGONS.forEach { polygon ->
                    if (polygon.size >= 3) {
                        val path = Path()
                        val firstPt = project(polygon[0].first, polygon[0].second)
                        path.moveTo(firstPt.x, firstPt.y)
                        for (i in 1 until polygon.size) {
                            val pt = project(polygon[i].first, polygon[i].second)
                            path.lineTo(pt.x, pt.y)
                        }
                        path.close()
                        drawPath(path = path, color = landFill)
                        drawPath(
                            path = path,
                            color = landStroke,
                            style = Stroke(
                                width = 1.6f,
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }

                // Target pin & animated beacon
                val pinPos = project(media.longitude, media.latitude)

                // Crosshair reticle lines around pin
                drawLine(
                    color = pinColor.copy(alpha = 0.32f),
                    start = Offset(pinPos.x - 24.dp.toPx(), pinPos.y),
                    end = Offset(pinPos.x + 24.dp.toPx(), pinPos.y),
                    strokeWidth = 1.5f
                )
                drawLine(
                    color = pinColor.copy(alpha = 0.32f),
                    start = Offset(pinPos.x, pinPos.y - 24.dp.toPx()),
                    end = Offset(pinPos.x, pinPos.y + 24.dp.toPx()),
                    strokeWidth = 1.5f
                )

                // Pulsing ring
                drawCircle(
                    color = pinColor.copy(alpha = pulseAlpha),
                    radius = 12.dp.toPx() * pulseRadiusFactor,
                    center = pinPos
                )

                // Outer white halo
                drawCircle(
                    color = Color.White,
                    radius = 8.5.dp.toPx(),
                    center = pinPos
                )
                // Inner crimson beacon
                drawCircle(
                    color = pinColor,
                    radius = 5.8.dp.toPx(),
                    center = pinPos
                )
            }

            // Zoom / World view toggle (48dp touch target)
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0E2136).copy(alpha = 0.84f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .clickable { isZoomed = !isZoomed }
                    .testTag("map_zoom_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (isZoomed) Icons.Rounded.ZoomOutMap else Icons.Rounded.ZoomIn,
                        contentDescription = if (isZoomed) "Toon hele wereldkaart" else "Zoom in op regio",
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isZoomed) "Wereld" else "Zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White
                    )
                }
            }

            // Coordinate readout pill in bottom-left
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color(0xFF0E2136).copy(alpha = 0.80f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(10.dp)
            ) {
                Text(
                    text = formatCoordinates(media.latitude, media.longitude),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFEAF2FA),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }

            // Revealed country pill in bottom-right once answered
            AnimatedVisibility(
                visible = isRevealed,
                enter = fadeIn(tween(240)),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFFBF8F1),
                    border = BorderStroke(1.dp, Color(0xFF144CC3).copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("map_revealed_label")
                ) {
                    Text(
                        text = media.revealedLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF10253A),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

private fun formatCoordinates(lat: Double, lon: Double): String {
    val ns = if (lat >= 0) "N" else "Z"
    val ew = if (lon >= 0) "O" else "W"
    return String.format(Locale.forLanguageTag("nl-NL"), "%.1f° %s, %.1f° %s", abs(lat), ns, abs(lon), ew)
}

// Simplified accurate geographic outlines (longitude, latitude) for editorial world map rendering
private val WORLD_LANDMASS_POLYGONS: List<List<Pair<Double, Double>>> = listOf(
    // North America + Central America
    listOf(
        -166.0 to 65.0, -156.0 to 71.0, -140.0 to 70.0, -125.0 to 70.0, -110.0 to 68.0,
        -95.0 to 69.0, -82.0 to 64.0, -78.0 to 53.0, -64.0 to 60.0, -55.0 to 52.0,
        -60.0 to 46.0, -67.0 to 45.0, -70.0 to 42.0, -75.0 to 35.0, -81.0 to 31.0,
        -80.0 to 25.0, -82.0 to 25.0, -83.0 to 30.0, -90.0 to 29.0, -97.0 to 26.0,
        -97.0 to 19.0, -90.0 to 21.0, -87.0 to 21.0, -88.0 to 16.0, -83.0 to 15.0,
        -83.0 to 10.0, -78.0 to 8.0, -80.0 to 7.0, -85.0 to 10.0, -92.0 to 15.0,
        -105.0 to 20.0, -110.0 to 25.0, -114.0 to 31.0, -117.0 to 32.0, -122.0 to 37.0,
        -124.0 to 42.0, -124.0 to 48.0, -130.0 to 54.0, -140.0 to 60.0, -152.0 to 60.0,
        -162.0 to 55.0, -166.0 to 60.0
    ),
    // Greenland
    listOf(
        -52.0 to 60.0, -43.0 to 60.0, -35.0 to 66.0, -22.0 to 71.0, -18.0 to 78.0,
        -35.0 to 82.0, -55.0 to 81.0, -68.0 to 76.0, -56.0 to 70.0, -52.0 to 65.0
    ),
    // Hawaii (main island group simplified)
    listOf(-156.2 to 20.4, -154.8 to 19.8, -155.5 to 18.9, -156.1 to 19.6),
    listOf(-158.3 to 21.7, -157.6 to 21.4, -158.0 to 21.2),
    // Bahamas (Andros / Great Abaco simplified)
    listOf(-78.4 to 25.2, -77.1 to 26.6, -76.5 to 25.0, -77.6 to 23.7),
    // Cuba
    listOf(-84.8 to 21.9, -82.0 to 23.1, -78.0 to 22.0, -74.2 to 20.2, -77.5 to 19.8, -81.8 to 22.0),
    // Hispaniola
    listOf(-74.4 to 18.4, -71.5 to 19.9, -68.4 to 18.6, -71.6 to 17.8),
    // Puerto Rico
    listOf(-67.2 to 18.4, -65.6 to 18.4, -65.8 to 17.9, -67.1 to 18.0),
    // Jamaica
    listOf(-78.3 to 18.3, -76.3 to 18.0, -77.5 to 17.7),
    // Trinidad
    listOf(-61.9 to 10.8, -60.9 to 10.8, -61.0 to 10.1, -61.8 to 10.1),
    // Barbados
    listOf(-59.7 to 13.3, -59.4 to 13.3, -59.5 to 13.0),
    // Lesser Antilles chain (Saint Lucia / Dominica / Antigua)
    listOf(-61.9 to 17.3, -61.5 to 17.2, -61.7 to 16.9),
    listOf(-61.6 to 15.6, -61.2 to 15.5, -61.4 to 15.1),
    listOf(-61.2 to 14.1, -60.8 to 13.9, -61.0 to 13.6),
    // Fiji (Viti Levu)
    listOf(177.2 to -17.3, 178.6 to -17.4, 178.5 to -18.2, 177.3 to -18.1),
    // South America
    listOf(
        -78.0 to 9.0, -75.0 to 11.0, -70.0 to 12.0, -62.0 to 10.5, -53.0 to 5.0,
        -49.0 to 0.0, -41.0 to -3.0, -35.0 to -6.0, -35.0 to -10.0, -39.0 to -15.0,
        -41.0 to -22.5, -48.0 to -26.0, -53.5 to -34.0, -58.0 to -38.0, -65.0 to -42.0,
        -67.0 to -50.0, -68.0 to -55.0, -73.0 to -53.0, -74.0 to -44.0, -72.0 to -34.0,
        -70.5 to -18.5, -77.0 to -12.0, -81.0 to -5.0, -79.5 to 2.0
    ),
    // Iceland
    listOf(-24.0 to 65.5, -19.0 to 66.3, -13.8 to 65.5, -15.0 to 63.8, -22.5 to 63.9),
    // Great Britain
    listOf(
        -5.5 to 50.1, -1.5 to 50.8, 1.7 to 52.5, 0.0 to 53.7, -2.0 to 55.8,
        -2.0 to 57.7, -5.0 to 58.6, -6.0 to 56.5, -4.5 to 54.5, -5.0 to 51.6
    ),
    // Ireland
    listOf(-10.2 to 51.8, -6.2 to 52.2, -5.8 to 54.8, -8.8 to 55.2, -10.0 to 53.5),
    // Mainland Eurasia (Europe + Asia)
    listOf(
        -9.3 to 38.7, -9.0 to 43.0, -2.0 to 43.4, -4.5 to 48.4, 2.0 to 51.0,
        5.0 to 53.2, 8.5 to 54.0, 8.5 to 57.0, 10.5 to 57.7, 11.0 to 54.5,
        14.0 to 54.0, 19.0 to 54.5, 21.0 to 56.5, 24.5 to 59.5, 28.0 to 60.0,
        21.0 to 64.5, 25.0 to 65.8, 18.0 to 62.0, 18.0 to 59.0, 13.0 to 55.5,
        10.5 to 59.5, 5.2 to 59.0, 5.0 to 62.0, 11.0 to 65.0, 17.0 to 69.0,
        26.0 to 71.0, 32.0 to 69.5, 41.0 to 67.0, 50.0 to 68.0, 62.0 to 69.5,
        75.0 to 72.5, 95.0 to 75.5, 115.0 to 73.5, 138.0 to 72.0, 162.0 to 69.5,
        179.0 to 66.0, 168.0 to 60.0, 158.0 to 52.0, 141.0 to 54.0, 135.0 to 44.0,
        129.0 to 35.0, 126.0 to 37.5, 124.0 to 40.0, 118.0 to 39.0, 122.0 to 37.0,
        121.0 to 31.0, 118.0 to 24.0, 110.0 to 20.0, 106.0 to 21.0, 109.0 to 12.0,
        104.0 to 10.0, 100.5 to 13.5, 103.8 to 1.4, 100.0 to 5.5, 98.0 to 16.0,
        92.0 to 21.5, 88.0 to 22.0, 80.5 to 13.0, 77.5 to 8.1, 73.0 to 19.0,
        67.0 to 24.8, 57.0 to 25.5, 50.0 to 29.5, 55.0 to 25.0, 59.5 to 22.5,
        54.0 to 17.0, 44.0 to 12.8, 39.0 to 21.5, 35.0 to 29.5, 34.5 to 32.0,
        36.0 to 36.5, 27.0 to 37.0, 26.5 to 40.5, 23.5 to 38.0, 20.0 to 40.5,
        14.0 to 45.5, 18.0 to 40.5, 15.5 to 38.0, 12.5 to 41.8, 8.5 to 44.4,
        3.5 to 43.2, 0.0 to 38.5, -5.5 to 36.0
    ),
    // Africa
    listOf(
        -6.0 to 35.8, 3.0 to 36.8, 10.5 to 37.0, 11.5 to 33.0, 15.0 to 32.0,
        20.0 to 32.5, 25.0 to 31.5, 32.5 to 31.2, 35.0 to 25.0, 39.0 to 17.0,
        43.0 to 12.0, 51.0 to 11.8, 46.0 to 3.0, 41.0 to -2.0, 40.0 to -11.0,
        35.0 to -20.0, 32.5 to -26.5, 28.0 to -33.0, 20.0 to -34.8, 18.2 to -33.8,
        14.5 to -23.0, 12.0 to -15.0, 12.0 to -6.0, 9.0 to 4.0, 2.0 to 6.2,
        -4.0 to 5.2, -8.0 to 4.5, -13.5 to 9.5, -17.4 to 14.7, -16.0 to 20.0,
        -13.5 to 27.5, -9.5 to 31.0
    ),
    // Madagascar
    listOf(49.3 to -12.0, 50.3 to -15.5, 47.0 to -25.0, 43.8 to -24.5, 44.5 to -18.5, 47.5 to -14.5),
    // Sri Lanka
    listOf(80.0 to 9.8, 81.8 to 7.5, 80.5 to 6.0, 79.7 to 7.8),
    // Japan (Honshu + Hokkaido + Kyushu simplified)
    listOf(
        130.5 to 31.5, 132.0 to 33.5, 136.0 to 34.0, 140.5 to 35.8, 141.5 to 41.0,
        145.0 to 43.5, 141.8 to 45.2, 139.8 to 40.5, 137.0 to 37.0, 132.0 to 35.2,
        129.8 to 33.0
    ),
    // Philippines
    listOf(120.5 to 18.4, 122.5 to 16.5, 126.2 to 7.5, 124.0 to 6.0, 121.0 to 10.5, 119.8 to 15.0),
    // Sumatra
    listOf(95.3 to 5.5, 99.5 to 3.0, 105.8 to -5.8, 103.5 to -5.0, 97.5 to 1.0),
    // Java
    listOf(105.5 to -6.2, 114.4 to -7.8, 114.0 to -8.6, 106.0 to -7.1),
    // Borneo
    listOf(109.0 to 1.5, 115.0 to 5.5, 118.8 to 5.0, 117.5 to -3.5, 111.5 to -3.2),
    // New Guinea
    listOf(131.0 to -1.5, 136.0 to -2.0, 145.0 to -5.0, 150.5 to -10.2, 147.0 to -9.8, 139.0 to -7.5, 132.5 to -4.0),
    // Australia
    listOf(
        114.0 to -22.0, 122.0 to -17.5, 130.5 to -12.0, 136.5 to -12.5, 138.0 to -16.5,
        142.5 to -11.0, 146.0 to -17.5, 153.5 to -28.0, 150.0 to -37.5, 144.0 to -38.5,
        138.5 to -35.5, 131.0 to -31.8, 122.0 to -34.0, 115.0 to -34.3, 113.5 to -26.0
    ),
    // Tasmania
    listOf(144.8 to -40.8, 148.2 to -41.0, 147.0 to -43.5, 145.3 to -42.5),
    // New Zealand North Island
    listOf(173.0 to -34.5, 178.4 to -37.8, 175.3 to -41.4, 173.8 to -39.2),
    // New Zealand South Island
    listOf(172.8 to -40.7, 174.1 to -41.6, 170.5 to -46.2, 166.5 to -45.8, 170.2 to -43.2)
)
