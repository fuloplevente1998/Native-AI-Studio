package com.example.ui.components

import com.repforge.app.localization.I18nOverlay
import androidx.compose.runtime.remember

import com.repforge.app.ui.theme.trainPilotBorder

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import com.repforge.app.ui.theme.SoftShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import com.repforge.app.ui.theme.TrainPilotTextButton as TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.example.localization.LocalTrainPilotStrings
import com.example.ui.theme.LocalTrainPilotPalette
import com.example.ui.theme.liquidWindowMaterial
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.android.gms.maps.GoogleMapOptions
import com.example.ui.components.mapcontrols.MapAppearanceSelector

import com.example.model.AppLanguage

/**
 * High-detail Margitsziget / Danube / Margit híd GPS Route Map Canvas
 * Matching Mockup 3/4 #3 (`Edzésútvonal`) & Mockup 2/4 #4 (`Kültéri mérés`).
 */
/**
 * Shared saved-workout / live-outdoor GPS map.
 * Styling changes only the map presentation, not its recorded coordinates or tracking lifecycle.
 */
@Composable
fun NativeWorkoutRouteMapBox(
    modifier: Modifier = Modifier,
    interactiveControls: Boolean = true,
    routeKeys: List<String> = emptyList(),
    refreshToken: Int = 0,
    mapContentPadding: androidx.compose.foundation.layout.PaddingValues = androidx.compose.foundation.layout.PaddingValues(0.dp),
    showZoomControls: Boolean = true,
    fitRecordedRoute: Boolean = false,
    outdoorLiquidControls: Boolean = false
) {
    val palette = LocalTrainPilotPalette.current
    val context = androidx.compose.ui.platform.LocalContext.current
    val preferences = remember(context) {
        com.repforge.app.data.store.TrainPilotSettingsStore(context.applicationContext)
    }
    val mapAppearance by preferences.mapAppearanceFlow.collectAsState(
        initial = com.repforge.app.data.store.MapAppearance.FOLLOW_APP)
    val darkMapMode = mapAppearance.isDark(palette.isDark)
    val liquidOutdoorMap = outdoorLiquidControls && palette.isLiquidGlass
    val preferenceScope = rememberCoroutineScope()
    val mapStyle = remember(context, darkMapMode) {
        if (darkMapMode) com.google.android.gms.maps.model.MapStyleOptions.loadRawResourceStyle(
            context, com.repforge.app.R.raw.trainpilot_map_dark
        ) else null
    }
    // A different workout must never momentarily show the previous workout's private route.
    var segments by remember(routeKeys) {
        mutableStateOf<List<List<Pair<Double, Double>>>>(emptyList())
    }
    var routeRead by remember(routeKeys) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(routeKeys, refreshToken) {
        segments = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            com.repforge.app.ui.journal.WorkoutRouteCoordinates.loadAll(context, routeKeys)?.segments.orEmpty()
                .map { segment -> segment.filter { (lat, lon) ->
                    lat.isFinite() && lon.isFinite() && lat in -90.0..90.0 && lon in -180.0..180.0
                } }
        }
        routeRead = true
    }
    val points = remember(segments) {
        segments.flatten().map { (lat, lon) -> com.google.android.gms.maps.model.LatLng(lat, lon) }
    }
    val drawableSegments = remember(segments) {
        recordedPolylineSegments(segments).map { segment ->
            segment.map { (lat, lon) -> com.google.android.gms.maps.model.LatLng(lat, lon) }
        }
    }
    val endpoints = remember(segments) { recordedMapEndpoints(segments) }
    val configured = remember(context) { com.repforge.app.NativeMapsConfiguration.configured(context) }
    val playServicesAvailable = remember(context) {
        runCatching { com.google.android.gms.common.GoogleApiAvailability.getInstance()
            .isGooglePlayServicesAvailable(context) == com.google.android.gms.common.ConnectionResult.SUCCESS }.getOrDefault(false)
    }
    val recordedRouteKey = routeKeys.takeIf { fitRecordedRoute }
    val waitingForRecordedRoute = fitRecordedRoute && points.isEmpty()
    var loaded by remember(recordedRouteKey) { mutableStateOf(false) }
    var timedOut by remember(recordedRouteKey) { mutableStateOf(false) }
    var retry by remember(recordedRouteKey) { mutableIntStateOf(0) }
    androidx.compose.runtime.LaunchedEffect(configured, playServicesAvailable, retry, recordedRouteKey, waitingForRecordedRoute) {
        loaded = false
        timedOut = false
        if (configured && playServicesAvailable && !waitingForRecordedRoute) {
            kotlinx.coroutines.delay(15_000)
            if (!loaded) timedOut = true
        }
    }
    BoxWithConstraints(modifier.clip(SoftShape(24.dp)).background(palette.background)
        .trainPilotBorder(1.dp, palette.cardBorder, SoftShape(24.dp)), contentAlignment = Alignment.Center) {
        // Native Google zoom/logo controls must fit between the actual map overlays.
        // On cramped windows gesture zoom remains enabled; avoid buried +/- buttons.
        val googleControlsHeight = maxHeight - mapContentPadding.calculateTopPadding() -
            mapContentPadding.calculateBottomPadding()
        val lang = LocalTrainPilotStrings.current.language
        if (waitingForRecordedRoute) {
            val message = if (!routeRead && routeKeys.isNotEmpty()) when (lang) {
                AppLanguage.HU -> "Útvonal betöltése…"
                AppLanguage.EN -> I18nOverlay.en("Loading route…")
                AppLanguage.DE -> "Route wird geladen…"
                AppLanguage.RO -> "Se încarcă traseul…"
            } else when (lang) {
                AppLanguage.HU -> "Nincs mentett útvonal."
                AppLanguage.EN -> I18nOverlay.en("No saved route.")
                AppLanguage.DE -> "Keine gespeicherte Route."
                AppLanguage.RO -> "Nu există un traseu salvat."
            }
            Text(message, color = palette.textSecondary, modifier = Modifier.padding(12.dp))
        } else if (!configured || !playServicesAvailable) {
            val missingMapsText = if (!configured) {
                when (lang) {
                    AppLanguage.HU -> "Google Maps nincs beállítva. Az útvonal helyben megmarad."
                    AppLanguage.EN -> I18nOverlay.en("Google Maps is not configured. The route remains saved locally.")
                    AppLanguage.DE -> "Google Maps ist nicht konfiguriert. Die Route bleibt lokal gespeichert."
                    AppLanguage.RO -> "Google Maps nu este configurat. Traseul rămâne salvat local."
                }
            } else {
                when (lang) {
                    AppLanguage.HU -> "A térképhez Google Play-szolgáltatások szükségesek. Az útvonal helyben megmarad."
                    AppLanguage.EN -> I18nOverlay.en("Google Play Services are required for the map. The route remains saved locally.")
                    AppLanguage.DE -> "Für die Karte sind Google Play-Dienste erforderlich. Die Route bleibt lokal gespeichert."
                    AppLanguage.RO -> "Serviciile Google Play sunt necesare pentru hartă. Traseul rămâne salvat local."
                }
            }
            Text(missingMapsText,
                style = MaterialTheme.typography.bodySmall, color = palette.textSecondary,
                modifier = Modifier.padding(12.dp))
        } else {
            val startAndFinishTitle = when (lang) {
                AppLanguage.HU -> "Rajt és cél"
                AppLanguage.EN -> I18nOverlay.en("Start and finish")
                AppLanguage.DE -> "Start und Ziel"
                AppLanguage.RO -> "Start și sosire"
            }
            val startTitle = when (lang) {
                AppLanguage.HU -> "Rajt"
                AppLanguage.EN -> I18nOverlay.en("Start")
                AppLanguage.DE -> "Start"
                AppLanguage.RO -> "Start"
            }
            val finishTitle = when (lang) {
                AppLanguage.HU -> "Cél"
                AppLanguage.EN -> I18nOverlay.en("Finish")
                AppLanguage.DE -> "Ziel"
                AppLanguage.RO -> "Sosire"
            }
            val density = androidx.compose.ui.platform.LocalDensity.current
            val fitPadding = with(density) { minOf(48.dp, maxWidth / 4, maxHeight / 4).roundToPx() }
            androidx.compose.runtime.key(retry, recordedRouteKey) {
                val firstPoint = points.firstOrNull()
                val camera = com.google.maps.android.compose.rememberCameraPositionState {
                    if (fitRecordedRoute && firstPoint != null) {
                        position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(firstPoint, 16f)
                    }
                }
                val bounds = remember(points, fitRecordedRoute) {
                    if (!fitRecordedRoute || firstPoint == null || points.none { it != firstPoint }) null
                    else com.google.android.gms.maps.model.LatLngBounds.builder().apply {
                        points.forEach { include(it) }
                    }.build()
                }
                androidx.compose.runtime.LaunchedEffect(loaded, firstPoint, bounds) {
                    if (loaded && firstPoint != null) {
                        val update = if (bounds != null) {
                            com.google.android.gms.maps.CameraUpdateFactory.newLatLngBounds(bounds, fitPadding)
                        } else {
                            com.google.android.gms.maps.CameraUpdateFactory.newLatLngZoom(firstPoint, 16f)
                        }
                        camera.move(update)
                    }
                }
                com.google.maps.android.compose.GoogleMap(
                    modifier = Modifier.fillMaxSize(), cameraPositionState = camera,
                    googleMapOptionsFactory = {
                        GoogleMapOptions().apply {
                            if (liquidOutdoorMap && darkMapMode) backgroundColor(palette.background.toArgb())
                        }
                    },
                    properties = com.google.maps.android.compose.MapProperties(mapStyleOptions = mapStyle),
                    contentPadding = mapContentPadding,
                    onMapLoaded = { loaded = true; timedOut = false },
                    uiSettings = com.google.maps.android.compose.MapUiSettings(
                        zoomControlsEnabled = interactiveControls && showZoomControls && googleControlsHeight >= 180.dp,
                        scrollGesturesEnabled = interactiveControls,
                        zoomGesturesEnabled = interactiveControls, rotationGesturesEnabled = interactiveControls)
                ) {
                    // Distinct paused/ownership segments are never connected by a synthetic line.
                    drawableSegments.forEach { segment ->
                        com.google.maps.android.compose.Polyline(points = segment, color = palette.primary, width = 8f)
                    }
                    endpoints?.let { recorded ->
                        val startPoint = com.google.android.gms.maps.model.LatLng(
                            recorded.start.first, recorded.start.second)
                        com.google.maps.android.compose.Marker(
                            state = com.google.maps.android.compose.MarkerState(position = startPoint),
                            title = if (recorded.finish == null) startAndFinishTitle else startTitle,
                            icon = com.google.android.gms.maps.model.BitmapDescriptorFactory.defaultMarker(
                                com.google.android.gms.maps.model.BitmapDescriptorFactory.HUE_AZURE)
                        )
                        recorded.finish?.let { (lat, lon) ->
                            com.google.maps.android.compose.Marker(
                                state = com.google.maps.android.compose.MarkerState(
                                    position = com.google.android.gms.maps.model.LatLng(lat, lon)),
                                title = finishTitle,
                                icon = com.google.android.gms.maps.model.BitmapDescriptorFactory.defaultMarker(
                                    com.google.android.gms.maps.model.BitmapDescriptorFactory.HUE_ORANGE)
                            )
                        }
                    }
                }
            }
            MapAppearanceSelector(
                appearance = mapAppearance,
                outdoorLiquidControls = outdoorLiquidControls,
                onSelect = { selected -> preferenceScope.launch { preferences.setMapAppearance(selected) } },
                modifier = Modifier.align(Alignment.TopEnd)
                    .padding(top = mapContentPadding.calculateTopPadding() + 8.dp, end = 8.dp)
            )
            if (!loaded) {
                val mapStatusText = if (timedOut) {
                    when (lang) {
                        AppLanguage.HU -> "A térkép nem töltődött be. Ellenőrizd az internetet és a Maps-kulcs engedélyezését."
                        AppLanguage.EN -> I18nOverlay.en("The map did not load. Check your internet connection and Maps API key.")
                        AppLanguage.DE -> "Karte wurde nicht geladen. Internetverbindung und Maps-Schlüssel prüfen."
                        AppLanguage.RO -> "Harta nu s-a încărcat. Verifică internetul și cheia Maps."
                    }
                } else {
                    when (lang) {
                        AppLanguage.HU -> "Google Maps betöltése…"
                        AppLanguage.EN -> I18nOverlay.en("Loading Google Maps…")
                        AppLanguage.DE -> "Google Maps wird geladen…"
                        AppLanguage.RO -> "Se încarcă Google Maps…"
                    }
                }
                val retryLabel = when (lang) {
                    AppLanguage.HU -> "Újrapróbálás"
                    AppLanguage.EN -> I18nOverlay.en("Retry")
                    AppLanguage.DE -> "Erneut versuchen"
                    AppLanguage.RO -> "Reîncearcă"
                }
                val statusShape = SoftShape(12.dp)
                Surface(
                    color = if (liquidOutdoorMap) Color.Transparent else palette.surfaceCard.copy(alpha = 0.94f),
                    shape = statusShape,
                    modifier = if (liquidOutdoorMap) Modifier.liquidWindowMaterial(palette, statusShape) else Modifier
                ) {
                    Column(Modifier.padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(mapStatusText, style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary)
                        if (timedOut) TextButton(onClick = { retry += 1 }) { Text(retryLabel) }
                    }
                }
            }
        }
    }
}
