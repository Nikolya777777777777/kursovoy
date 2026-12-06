package com.voltpoint.app.ui.map

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.Canvas as ComposeCanvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.voltpoint.app.domain.model.StationAvailability
import com.voltpoint.app.ui.theme.Palette
import com.voltpoint.app.ui.theme.rgb
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker

data class MapMarker(
    val id: Long,
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val availability: StationAvailability,
)

data class MapCenter(val latitude: Double, val longitude: Double, val zoom: Double, val key: Any)

@Composable
fun StationMap(
    markers: List<MapMarker>,
    center: MapCenter?,
    modifier: Modifier = Modifier,
    onMarkerClick: (Long) -> Unit = {},
    pickedPoint: Pair<Double, Double>? = null,
    onMapTap: ((Double, Double) -> Unit)? = null,
) {
    val context = LocalContext.current
    val mapView = remember { createMapView(context) }
    val currentMarkerClick by rememberUpdatedState(onMarkerClick)
    val currentMapTap by rememberUpdatedState(onMapTap)

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    LaunchedEffect(center?.key) {
        center?.let {
            mapView.controller.setZoom(it.zoom)
            mapView.controller.setCenter(GeoPoint(it.latitude, it.longitude))
        }
    }

    Box(modifier) {
        AndroidView(
            factory = { mapView },
            update = { map ->
                map.overlays.removeAll { it is Marker || it is MapEventsOverlay }
                if (currentMapTap != null) {
                    map.overlays.add(0, MapEventsOverlay(object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint): Boolean {
                            currentMapTap?.invoke(p.latitude, p.longitude)
                            return true
                        }

                        override fun longPressHelper(p: GeoPoint): Boolean = false
                    }))
                }
                markers.forEach { m ->
                    map.overlays.add(Marker(map).apply {
                        position = GeoPoint(m.latitude, m.longitude)
                        title = "${m.title} — ${m.availability.label}"
                        icon = markerIcon(map.context, m.availability)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setOnMarkerClickListener { _, _ ->
                            currentMarkerClick(m.id)
                            true
                        }
                    })
                }
                pickedPoint?.let { (lat, lon) ->
                    map.overlays.add(Marker(map).apply {
                        position = GeoPoint(lat, lon)
                        title = "Обрана точка"
                        icon = pickedIcon(map.context)
                        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
                        setOnMarkerClickListener { _, _ -> true }
                    })
                }
                map.invalidate()
            },
        )
        Attribution(Modifier.align(Alignment.BottomStart))
    }
}

@SuppressLint("ClickableViewAccessibility")
private fun createMapView(context: Context): MapView = MapView(context).apply {
    setTileSource(TileSourceFactory.MAPNIK)
    setMultiTouchControls(true)
    isTilesScaledToDpi = true
    minZoomLevel = 5.0
    maxZoomLevel = 19.0
    controller.setZoom(11.0)
    controller.setCenter(GeoPoint(50.4501, 30.5234))

    setOnTouchListener { v, _ ->
        v.parent?.requestDisallowInterceptTouchEvent(true)
        false
    }
}

@Composable
private fun Attribution(modifier: Modifier) {
    val context = LocalContext.current
    Surface(
        color = Color.White.copy(alpha = 0.9f),
        shape = MaterialTheme.shapes.extraSmall,
        modifier = modifier
            .padding(6.dp)
            .clickable(onClickLabel = "Відкрити сторінку ліцензії OpenStreetMap") {
                runCatching {
                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.openstreetmap.org/copyright")))
                }
            },
    ) {
        Text(
            "© OpenStreetMap contributors",
            style = MaterialTheme.typography.labelSmall,
            color = rgb(Palette.Text),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

private val iconCache = mutableMapOf<String, Drawable>()

private fun colorOf(availability: StationAvailability): Int = 0xFF000000.toInt() or when (availability) {
    StationAvailability.AVAILABLE -> Palette.Accent
    StationAvailability.BUSY -> Palette.Warning
    StationAvailability.UNAVAILABLE -> Palette.Error
}

internal fun markerIcon(context: Context, availability: StationAvailability): Drawable =
    iconCache.getOrPut("station_${availability.name}") {
        drawIcon(context, colorOf(availability)) { canvas, c, r, white ->
            when (availability) {
                StationAvailability.AVAILABLE -> Unit  
                StationAvailability.BUSY -> canvas.drawCircle(c, c, r * 0.38f, white)  
                StationAvailability.UNAVAILABLE -> canvas.drawRect(c - r * 0.5f, c - r * 0.14f, c + r * 0.5f, c + r * 0.14f, white)
            }
        }
    }

private fun pickedIcon(context: Context): Drawable = iconCache.getOrPut("picked") {
    drawIcon(context, 0xFF000000.toInt() or Palette.AccentDark) { canvas, c, r, white ->
        canvas.drawCircle(c, c, r * 0.25f, white)
    }
}

private fun drawIcon(
    context: Context,
    color: Int,
    inner: (Canvas, Float, Float, Paint) -> Unit,
): Drawable {
    val density = context.resources.displayMetrics.density
    val size = (28 * density).toInt()
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val c = size / 2f
    val stroke = 2.5f * density
    val r = c - stroke
    val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = android.graphics.Color.WHITE }
    canvas.drawCircle(c, c, c, white)
    canvas.drawCircle(c, c, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
    inner(canvas, c, r, white)
    return BitmapDrawable(context.resources, bitmap)
}

@Composable
fun MapLegend(modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        StationAvailability.entries.forEach { availability ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                LegendDot(availability)
                Text(availability.label, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

@Composable
private fun LegendDot(availability: StationAvailability) {
    val color = Color(colorOf(availability))
    ComposeCanvas(Modifier.size(14.dp)) {
        val r = size.minDimension / 2
        drawCircle(Color.White, r)
        drawCircle(color, r * 0.82f)
        when (availability) {
            StationAvailability.AVAILABLE -> Unit
            StationAvailability.BUSY -> drawCircle(Color.White, r * 0.32f)
            StationAvailability.UNAVAILABLE -> drawRect(
                Color.White,
                topLeft = Offset(center.x - r * 0.42f, center.y - r * 0.12f),
                size = androidx.compose.ui.geometry.Size(r * 0.84f, r * 0.24f),
            )
        }
    }
}

