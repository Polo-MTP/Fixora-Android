package com.fixora.app.feature.availability.ui

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewModelScope
import com.fixora.app.BuildConfig
import com.fixora.app.R
import com.fixora.app.core.designsystem.theme.Mist200
import com.fixora.app.core.designsystem.theme.Mist50
import com.fixora.app.core.designsystem.theme.Navy800
import com.fixora.app.core.designsystem.theme.Navy900
import com.fixora.app.core.designsystem.theme.Orange500
import com.fixora.app.core.designsystem.theme.Slate500
import com.fixora.app.core.designsystem.theme.White
import com.fixora.app.feature.availability.location.Coordinates
import com.fixora.app.feature.availability.location.LocationSource
import com.fixora.app.feature.servicerequest.ui.trip.TripMapLifecycle
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon
import javax.inject.Inject
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/** Radio en el que le llegan solicitudes de emergencia al técnico (EMERGENCY_RADIUS_KM de la API). */
const val SERVICE_ZONE_KM = 10.0

/** Puntos de un círculo de [radiusKm] alrededor de [center], para dibujar la zona en el mapa. */
fun zoneCircle(center: Coordinates, radiusKm: Double = SERVICE_ZONE_KM, steps: Int = 64): List<Coordinates> {
    val earthKm = 6371.0
    val lat = Math.toRadians(center.latitude)
    val lng = Math.toRadians(center.longitude)
    val distance = radiusKm / earthKm
    return (0..steps).map { i ->
        val bearing = 2 * Math.PI * i / steps
        val pointLat = asin(sin(lat) * cos(distance) + cos(lat) * sin(distance) * cos(bearing))
        val pointLng = lng + atan2(sin(bearing) * sin(distance) * cos(lat), cos(distance) - sin(lat) * sin(pointLat))
        Coordinates(Math.toDegrees(pointLat), Math.toDegrees(pointLng))
    }
}

/** Dónde está el técnico, para el minimapa del inicio. No pide el permiso: eso lo hace el interruptor. */
@HiltViewModel
class ZoneMapViewModel @Inject constructor(
    private val location: LocationSource,
) : ViewModel() {
    private val _position = MutableStateFlow<Coordinates?>(null)
    val position: StateFlow<Coordinates?> = _position.asStateFlow()

    private val _hasPermission = MutableStateFlow(location.hasPermission())
    val hasPermission: StateFlow<Boolean> = _hasPermission.asStateFlow()

    fun refresh() {
        _hasPermission.value = location.hasPermission()
        if (!_hasPermission.value) return
        viewModelScope.launch { location.current()?.let { _position.value = it } }
    }
}

/**
 * Minimapa del inicio del proveedor (ANDROID-32): su ubicación y la zona de 10 km en la que le
 * llegan solicitudes. Es solo para ver: no se mueve con el dedo.
 */
@Composable
fun ZoneMiniMap(isOnline: Boolean, modifier: Modifier = Modifier, viewModel: ZoneMapViewModel = hiltViewModel()) {
    val position by viewModel.position.collectAsState()
    val hasPermission by viewModel.hasPermission.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    // Al ponerse en línea se concede el permiso o se mueve el técnico: se vuelve a ubicar.
    LaunchedEffect(isOnline) { viewModel.refresh() }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(180.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Mist50)
            .border(1.dp, Mist200, RoundedCornerShape(16.dp)),
    ) {
        val current = position
        if (current != null) {
            ZoneMap(center = current, isOnline = isOnline, modifier = Modifier.fillMaxSize())
            Text(
                stringResource(R.string.zone_map_label, SERVICE_ZONE_KM.toInt()),
                style = MaterialTheme.typography.labelLarge,
                color = Navy900,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(10.dp)
                    .shadow(2.dp, CircleShape)
                    .clip(CircleShape)
                    .background(White)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            )
        } else {
            Column(Modifier.align(Alignment.Center).padding(24.dp)) {
                Text(
                    stringResource(if (hasPermission) R.string.zone_map_locating else R.string.zone_map_no_permission),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate500,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private const val ZONE_SOURCE = "zone"
private const val ME_SOURCE = "me"

@Composable
private fun ZoneMap(center: Coordinates, isOnline: Boolean, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val mapView = remember {
        MapLibre.getInstance(context)
        MapView(context).apply { onCreate(Bundle()) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    TripMapLifecycle(mapView)

    LaunchedEffect(mapView) {
        mapView.getMapAsync { loaded ->
            map = loaded
            loaded.uiSettings.setAllGesturesEnabled(false)
            loaded.uiSettings.isCompassEnabled = false
            loaded.setStyle(Style.Builder().fromUri(BuildConfig.MAP_STYLE_URL)) { ready ->
                ready.addSource(GeoJsonSource(ZONE_SOURCE))
                ready.addSource(GeoJsonSource(ME_SOURCE))
                ready.addLayer(
                    FillLayer("zone-fill", ZONE_SOURCE).withProperties(
                        PropertyFactory.fillColor(Navy800.toArgb()),
                        PropertyFactory.fillOpacity(0.08f),
                    ),
                )
                ready.addLayer(
                    LineLayer("zone-line", ZONE_SOURCE).withProperties(
                        PropertyFactory.lineColor(Navy800.toArgb()),
                        PropertyFactory.lineWidth(1.5f),
                        PropertyFactory.lineOpacity(0.5f),
                    ),
                )
                ready.addLayer(
                    CircleLayer("me-dot", ME_SOURCE).withProperties(
                        PropertyFactory.circleRadius(7f),
                        PropertyFactory.circleColor(Orange500.toArgb()),
                        PropertyFactory.circleStrokeWidth(3f),
                        PropertyFactory.circleStrokeColor(White.toArgb()),
                    ),
                )
                style = ready
            }
        }
    }

    LaunchedEffect(style, center) {
        val ready = style ?: return@LaunchedEffect
        val ring = zoneCircle(center).map { Point.fromLngLat(it.longitude, it.latitude) }
        ready.getSourceAs<GeoJsonSource>(ZONE_SOURCE)?.setGeoJson(Feature.fromGeometry(Polygon.fromLngLats(listOf(ring))))
        ready.getSourceAs<GeoJsonSource>(ME_SOURCE)
            ?.setGeoJson(FeatureCollection.fromFeatures(listOf(Feature.fromGeometry(Point.fromLngLat(center.longitude, center.latitude)))))
    }

    // Fuera de línea la zona se ve tenue: todavía no le llegan solicitudes.
    LaunchedEffect(style, isOnline) {
        val ready = style ?: return@LaunchedEffect
        ready.getLayer("zone-fill")?.setProperties(PropertyFactory.fillOpacity(if (isOnline) 0.12f else 0.05f))
    }

    LaunchedEffect(map, center) {
        val loaded = map ?: return@LaunchedEffect
        val bounds = LatLngBounds.Builder().includes(zoneCircle(center).map { LatLng(it.latitude, it.longitude) }).build()
        val padding = (16 * context.resources.displayMetrics.density).toInt()
        loaded.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds, padding))
    }

    AndroidView(factory = { mapView }, modifier = modifier)
}
