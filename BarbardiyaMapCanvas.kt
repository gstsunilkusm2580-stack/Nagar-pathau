package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.geo.BarbardiyaGeo
import com.example.data.geo.GeoPoint
import com.example.data.model.DriverProfile
import com.example.data.model.VehicleType

/**
 * Interactive Barbardiya Municipality map canvas projecting official coordinates,
 * boundary fence, Babai River edge, ward landmarks, live drivers, and route lines.
 */
@Composable
fun BarbardiyaMapCanvas(
    pickup: GeoPoint?,
    dropoff: GeoPoint?,
    onlineDrivers: List<DriverProfile>,
    activeDriverLoc: GeoPoint? = null,
    activeDriverVehicle: VehicleType = VehicleType.BIKE,
    selectingPickup: Boolean = true,
    onMapTap: ((GeoPoint) -> Unit)? = null,
    onDetectGpsClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewLatMin = 28.300
    val viewLatMax = 28.445
    val viewLngMin = 81.330
    val viewLngMax = 81.540

    fun toScreen(lat: Double, lng: Double, width: Float, height: Float): Offset {
        val x = ((lng - viewLngMin) / (viewLngMax - viewLngMin)).toFloat() * width
        val y = (1f - ((lat - viewLatMin) / (viewLatMax - viewLatMin)).toFloat()) * height
        return Offset(x, y)
    }

    fun toGeo(offset: Offset, width: Float, height: Float): GeoPoint {
        val lng = viewLngMin + (offset.x / width) * (viewLngMax - viewLngMin)
        val lat = viewLatMin + (1f - (offset.y / height)) * (viewLatMax - viewLatMin)
        return GeoPoint(lat, lng)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(236.dp)
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFE7F2E9), Color(0xFFD9EBDD))
                )
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(onMapTap) {
                    if (onMapTap != null) {
                        detectTapGestures { offset ->
                            val tapped = toGeo(offset, size.width.toFloat(), size.height.toFloat())
                            onMapTap(tapped)
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height

            // Subtle survey grid lines
            val gridColor = Color(0xFF9FB8A7).copy(alpha = 0.25f)
            for (i in 1..5) {
                val gx = w * (i / 6f)
                val gy = h * (i / 6f)
                drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
                drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            }

            // Babai River ribbon along southern/eastern edge
            val riverPath = Path().apply {
                val p0 = toScreen(28.316, 81.334, w, h)
                val p1 = toScreen(28.332, 81.390, w, h)
                val p2 = toScreen(28.347, 81.447, w, h)
                val p3 = toScreen(28.356, 81.532, w, h)
                moveTo(p0.x, p0.y)
                cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y)
            }
            drawPath(
                path = riverPath,
                color = Color(0xFF60A5FA).copy(alpha = 0.45f),
                style = Stroke(width = 16f, cap = StrokeCap.Round)
            )

            // Barbardiya Municipality boundary polygon
            val boundaryPath = Path().apply {
                BarbardiyaGeo.BOUNDARY_POLYGON.forEachIndexed { idx, pt ->
                    val off = toScreen(pt.lat, pt.lng, w, h)
                    if (idx == 0) moveTo(off.x, off.y) else lineTo(off.x, off.y)
                }
                close()
            }
            drawPath(
                path = boundaryPath,
                color = Color(0xFF0F4C3A).copy(alpha = 0.09f)
            )
            drawPath(
                path = boundaryPath,
                color = Color(0xFF0F4C3A).copy(alpha = 0.72f),
                style = Stroke(
                    width = 4f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f), 0f)
                )
            )

            // Local road network connecting major Barbardiya wards
            val roadColor = Color(0xFFFFFFFF).copy(alpha = 0.85f)
            val highwayPairs = listOf(
                Pair(GeoPoint(28.3320, 81.3720), GeoPoint(28.3520, 81.4180)),
                Pair(GeoPoint(28.3520, 81.4180), GeoPoint(28.3667, 81.4333)),
                Pair(GeoPoint(28.3667, 81.4333), GeoPoint(28.3810, 81.4490)),
                Pair(GeoPoint(28.3810, 81.4490), GeoPoint(28.3940, 81.4710)),
                Pair(GeoPoint(28.3667, 81.4333), GeoPoint(28.3470, 81.4470)),
                Pair(GeoPoint(28.3667, 81.4333), GeoPoint(28.3740, 81.4120)),
                Pair(GeoPoint(28.3590, 81.4820), GeoPoint(28.3710, 81.4980)),
                Pair(GeoPoint(28.3667, 81.4333), GeoPoint(28.3590, 81.4820))
            )
            highwayPairs.forEach { (a, b) ->
                val sa = toScreen(a.lat, a.lng, w, h)
                val sb = toScreen(b.lat, b.lng, w, h)
                drawLine(roadColor, sa, sb, strokeWidth = 6f, cap = StrokeCap.Round)
            }

            // Ward landmark dots
            BarbardiyaGeo.LANDMARKS.forEach { lm ->
                val off = toScreen(lm.lat, lm.lng, w, h)
                drawCircle(Color(0xFF0F4C3A).copy(alpha = 0.45f), radius = 5f, center = off)
            }

            // Route line between pickup & dropoff
            if (pickup != null && dropoff != null) {
                val pOff = toScreen(pickup.lat, pickup.lng, w, h)
                val dOff = toScreen(dropoff.lat, dropoff.lng, w, h)
                drawLine(
                    color = Color(0xFFD97706),
                    start = pOff,
                    end = dOff,
                    strokeWidth = 6f,
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)
                )
            }

            // Online approved Barbardiya drivers
            onlineDrivers.forEach { drv ->
                val off = toScreen(drv.currentLat, drv.currentLng, w, h)
                val color = if (drv.vehicleType == VehicleType.BIKE.name) Color(0xFF0F4C3A) else Color(0xFFD97706)
                drawCircle(color.copy(alpha = 0.2f), radius = 18f, center = off)
                drawCircle(Color.White, radius = 9f, center = off)
                drawCircle(color, radius = 6f, center = off)
            }

            // Assigned live driver location
            if (activeDriverLoc != null) {
                val off = toScreen(activeDriverLoc.lat, activeDriverLoc.lng, w, h)
                val color = if (activeDriverVehicle == VehicleType.BIKE) Color(0xFF0F4C3A) else Color(0xFFD97706)
                drawCircle(color.copy(alpha = 0.25f), radius = 26f, center = off)
                drawCircle(Color.White, radius = 12f, center = off)
                drawCircle(color, radius = 8f, center = off)
            }

            // Pickup marker
            if (pickup != null) {
                val pOff = toScreen(pickup.lat, pickup.lng, w, h)
                drawCircle(Color(0xFF059669).copy(alpha = 0.25f), radius = 22f, center = pOff)
                drawCircle(Color.White, radius = 12f, center = pOff)
                drawCircle(Color(0xFF059669), radius = 8f, center = pOff)
            }

            // Dropoff marker
            if (dropoff != null) {
                val dOff = toScreen(dropoff.lat, dropoff.lng, w, h)
                drawCircle(Color(0xFFB91C1C).copy(alpha = 0.25f), radius = 22f, center = dOff)
                drawCircle(Color.White, radius = 12f, center = dOff)
                drawCircle(Color(0xFFB91C1C), radius = 8f, center = dOff)
            }
        }

        // Top-left geo-fence badge
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            shape = RoundedCornerShape(12.dp),
            tonalElevation = 2.dp,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = "Geo-fenced boundary",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Column {
                    Text(
                        text = "Barbardiya Municipality",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (onMapTap != null) {
                        Text(
                            text = if (selectingPickup) "Tap map to set Pickup" else "Tap map to set Drop-off",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Top-right GPS & external Google Maps buttons
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp)
        ) {
            if (pickup != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
                    shape = CircleShape,
                    tonalElevation = 2.dp
                ) {
                    IconButton(
                        onClick = {
                            val target = dropoff ?: pickup
                            val geoUri = Uri.parse("geo:${target.lat},${target.lng}?q=${target.lat},${target.lng}(Barbardiya+Ride)")
                            val intent = Intent(Intent.ACTION_VIEW, geoUri)
                            context.startActivity(intent)
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Directions,
                            contentDescription = "Open in Google Maps",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            if (onDetectGpsClick != null) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = CircleShape,
                    tonalElevation = 3.dp
                ) {
                    IconButton(
                        onClick = onDetectGpsClick,
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("detect_gps_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = "Detect my GPS location",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Bottom legend strip
        Surface(
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                LegendDot(Color(0xFF059669), "Pickup")
                LegendDot(Color(0xFFB91C1C), "Drop")
                LegendDot(Color(0xFF0F4C3A), "${onlineDrivers.size} Active")
            }
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
