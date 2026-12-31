package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.data.AhsaDistrict
import com.example.data.HarajConstants
import com.example.ui.theme.HarajBlue
import com.example.ui.theme.HarajBlueSoft
import com.example.ui.theme.HarajDivider
import com.example.ui.theme.HarajPriceGreen
import com.example.ui.theme.HarajTextPrimary
import com.example.ui.theme.HarajTextSecondary
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlin.math.roundToInt

fun hasConfiguredMapsKey(): Boolean {
    val key = BuildConfig.MAPS_API_KEY
    return key.isNotBlank() && key != "MY_MAPS_API_KEY"
}

fun openInGoogleMaps(context: Context, latitude: Double, longitude: Double, label: String) {
    val uri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude(${Uri.encode(label)})")
    val mapIntent = Intent(Intent.ACTION_VIEW, uri).apply {
        setPackage("com.google.android.apps.maps")
    }
    try {
        if (mapIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(mapIntent)
        } else {
            val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
        }
    } catch (_: Exception) {
        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$latitude,$longitude")
        context.startActivity(Intent(Intent.ACTION_VIEW, webUri))
    }
}

@Composable
fun AhsaMapCard(
    latitude: Double,
    longitude: Double,
    selectedDistrict: String,
    interactivePicker: Boolean = false,
    onLocationSelected: ((AhsaDistrict) -> Unit)? = null,
    onMapClick: ((Double, Double) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val useGoogleMap = hasConfiguredMapsKey()

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, HarajDivider, RoundedCornerShape(14.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (interactivePicker) 210.dp else 170.dp)
                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp))
        ) {
            if (useGoogleMap) {
                val target = LatLng(latitude, longitude)
                val cameraState = rememberCameraPositionState {
                    position = CameraPosition.fromLatLngZoom(target, if (interactivePicker) 11f else 13f)
                }
                LaunchedEffect(latitude, longitude) {
                    cameraState.animate(CameraUpdateFactory.newLatLngZoom(target, if (interactivePicker) 11.5f else 13.5f))
                }
                GoogleMap(
                    modifier = Modifier.fillMaxSize(),
                    cameraPositionState = cameraState,
                    uiSettings = MapUiSettings(
                        zoomControlsEnabled = false,
                        mapToolbarEnabled = false,
                        myLocationButtonEnabled = false
                    ),
                    onMapClick = { latLng ->
                        if (interactivePicker) {
                            onMapClick?.invoke(latLng.latitude, latLng.longitude)
                        }
                    }
                ) {
                    Marker(
                        state = MarkerState(position = target),
                        title = selectedDistrict,
                        snippet = "الأحساء، المملكة العربية السعودية"
                    )
                }
            } else {
                InteractiveAhsaStylizedMap(
                    selectedDistrict = selectedDistrict,
                    interactivePicker = interactivePicker,
                    onDistrictClick = { district ->
                        onLocationSelected?.invoke(district)
                        onMapClick?.invoke(district.latitude, district.longitude)
                    }
                )
            }

            // District pill badge overlay
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocationOn,
                        contentDescription = null,
                        tint = HarajBlue,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "الأحساء - $selectedDistrict",
                        style = MaterialTheme.typography.labelMedium,
                        color = HarajTextPrimary
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (useGoogleMap) Icons.Filled.Map else Icons.Filled.MyLocation,
                    contentDescription = null,
                    tint = HarajTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = String.format("%.4f, %.4f", latitude, longitude),
                    style = MaterialTheme.typography.bodySmall,
                    color = HarajTextSecondary
                )
            }

            TextButton(
                onClick = { openInGoogleMaps(context, latitude, longitude, "حراج الأحساء - $selectedDistrict") },
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                colors = ButtonDefaults.textButtonColors(contentColor = HarajBlue),
                modifier = Modifier.testTag("open_google_maps_button")
            ) {
                Text(
                    text = "خرائط جوجل",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Filled.OpenInNew,
                    contentDescription = "فتح في خرائط جوجل",
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

@Composable
private fun InteractiveAhsaStylizedMap(
    selectedDistrict: String,
    interactivePicker: Boolean,
    onDistrictClick: (AhsaDistrict) -> Unit
) {
    val landColor = Color(0xFFEFF4F1)
    val oasisColor = Color(0xFFD5EBD9)
    val roadColor = Color(0xFFFFFFFF)
    val highwayColor = Color(0xFFFBE2A7)
    val gridColor = Color(0xFFE2E8EE)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(landColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Subtle coordinate grid
            for (i in 1..6) {
                val x = w * i / 7f
                drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                val y = h * i / 7f
                drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
            }

            // Al-Ahsa palm oasis organic patch
            val oasisPath = Path().apply {
                moveTo(w * 0.25f, h * 0.16f)
                cubicTo(w * 0.58f, h * 0.08f, w * 0.88f, h * 0.22f, w * 0.84f, h * 0.62f)
                cubicTo(w * 0.80f, h * 0.86f, w * 0.42f, h * 0.88f, w * 0.28f, h * 0.62f)
                cubicTo(w * 0.18f, h * 0.46f, w * 0.20f, h * 0.28f, w * 0.25f, h * 0.16f)
                close()
            }
            drawPath(oasisPath, oasisColor)

            // Main highways connecting Hofuf, Mubarraz, Oyoun, Omran, Jafar
            val hwyNorthSouth = Path().apply {
                moveTo(w * 0.36f, 0f)
                quadraticTo(w * 0.42f, h * 0.40f, w * 0.46f, h)
            }
            drawPath(hwyNorthSouth, highwayColor, style = Stroke(width = 6.dp.toPx()))

            val hwyEastWest = Path().apply {
                moveTo(0f, h * 0.56f)
                quadraticTo(w * 0.48f, h * 0.48f, w, h * 0.42f)
            }
            drawPath(hwyEastWest, roadColor, style = Stroke(width = 5.dp.toPx()))

            val ringRoad = Path().apply {
                moveTo(w * 0.30f, h * 0.34f)
                quadraticTo(w * 0.56f, h * 0.28f, w * 0.74f, h * 0.56f)
            }
            drawPath(
                ringRoad,
                color = HarajBlue.copy(alpha = 0.22f),
                style = Stroke(
                    width = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )
            )
        }

        // Interactive district markers
        androidx.compose.foundation.layout.BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val maxW = constraints.maxWidth.toFloat()
            val maxH = constraints.maxHeight.toFloat()
            HarajConstants.DISTRICTS.forEach { district ->
                val isSelected = district.name == selectedDistrict
                val pxX = (district.mapX * maxW).roundToInt()
                val pxY = (district.mapY * maxH).roundToInt()
                Box(
                    modifier = Modifier
                        .offset { IntOffset(pxX - 58, pxY - 42) }
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = interactivePicker) { onDistrictClick(district) }
                        .padding(4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) HarajBlue else Color.White,
                            shadowElevation = if (isSelected) 4.dp else 1.dp,
                            modifier = Modifier.border(
                                width = 1.dp,
                                color = if (isSelected) HarajBlue else HarajDivider,
                                shape = RoundedCornerShape(10.dp)
                            )
                        ) {
                            Text(
                                text = district.name,
                                fontSize = if (isSelected) 11.sp else 10.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else HarajTextPrimary,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(if (isSelected) 14.dp else 9.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) HarajPriceGreen else HarajBlue.copy(alpha = 0.6f))
                                .border(2.dp, Color.White, CircleShape)
                        )
                    }
                }
            }
        }

        if (interactivePicker) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = HarajBlueSoft.copy(alpha = 0.92f),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
            ) {
                Text(
                    text = "اضغط على أي حي لتحديد الموقع",
                    style = MaterialTheme.typography.labelSmall,
                    color = HarajBlue,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
