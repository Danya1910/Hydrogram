package com.example.hydrogram.presentation.screen

import android.Manifest
import android.graphics.drawable.Drawable
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.presentation.util.createCircularAvatarMarker
import com.example.hydrogram.presentation.util.loadAvatarBitmap
import com.example.hydrogram.presentation.viewModel.LiveLocationViewModel
import okhttp3.OkHttpClient
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun LiveLocationScreen(
    chatId: String,
    myUserId: String,
    friendUserId: String,
    viewModel: LiveLocationViewModel,
    myAvatarUrl: String,
    friendAvatarUrl: String,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var hasCenteredInitially by remember { mutableStateOf(false) }

    var myMarkerIcon by remember { mutableStateOf<Drawable?>(null) }
    var friendMarkerIcon by remember { mutableStateOf<Drawable?>(null) }

    LaunchedEffect(chatId, myUserId, friendUserId) {
        Configuration.getInstance().userAgentValue = context.packageName
        viewModel.observeChatLocations(chatId, myUserId, friendUserId)
    }

    LaunchedEffect(myAvatarUrl, friendAvatarUrl) {
        val client = OkHttpClient()

        myAvatarUrl.let { url ->
            loadAvatarBitmap(client, url)?.let { bmp ->
                myMarkerIcon = createCircularAvatarMarker(
                    context, bmp,
                    borderColor = android.graphics.Color.parseColor("#2AABEE")
                )
            }
        }
        friendAvatarUrl.let { url ->
            loadAvatarBitmap(client, url)?.let { bmp ->
                friendMarkerIcon = createCircularAvatarMarker(
                    context, bmp,
                    borderColor = android.graphics.Color.WHITE
                )
            }
        }
    }

    val host = listOf("server", "arcgisonline", "com").joinToString(".")
    val path = listOf(
        "ArcGIS",
        "rest",
        "services",
        "World_Street_Map",
        "MapServer",
        "tile"
    ).joinToString("/")
    val esriBaseUrl = "https://$host/$path/"

    val mapView = remember {
        Configuration.getInstance().apply {
            userAgentValue = "HydrogramMessenger/1.0 (Android)"
            osmdroidBasePath = context.cacheDir
            osmdroidTileCache = java.io.File(context.cacheDir, "osmdroid")
            tileDownloadThreads = 8
            tileFileSystemThreads = 8
        }

        val esriStreetSource = object : OnlineTileSourceBase(
            "EsriWorldStreetMap",
            0, 19, 256, ".jpg",
            arrayOf(esriBaseUrl)
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val z = MapTileIndex.getZoom(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                val x = MapTileIndex.getX(pMapTileIndex)
                return "$baseUrl$z/$y/$x"
            }
        }

        MapView(context).apply {
            setTileSource(esriStreetSource)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            controller.setCenter(GeoPoint(55.7961, 49.1064))
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.startSharing(chatId, myUserId, durationMinutes = 15)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView },
            update = { view ->
                updateOrRemoveMarker(
                    mapView = view,
                    markerId = "my_marker",
                    location = uiState.myLocation,
                    title = "Вы",
                    customIcon = myMarkerIcon
                )

                updateOrRemoveMarker(
                    mapView = view,
                    markerId = "friend_marker",
                    location = uiState.friendLocation,
                    title = "Собеседник",
                    customIcon = friendMarkerIcon
                )

                val target = uiState.friendLocation ?: uiState.myLocation
                if (!hasCenteredInitially && target != null) {
                    view.controller.animateTo(GeoPoint(target.latitude, target.longitude))
                    hasCenteredInitially = true
                }

                view.invalidate()
            }
        )

        val activeTarget = uiState.friendLocation ?: uiState.myLocation
        if (activeTarget != null) {
            FloatingActionButton(
                onClick = {
                    mapView.controller.animateTo(
                        GeoPoint(activeTarget.latitude, activeTarget.longitude)
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = "Найти на карте")
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (uiState.isSharingMyLocation) {
                    Button(
                        onClick = { viewModel.stopSharing() },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Остановить трансляцию геопозиции")
                    }
                } else {
                    Button(
                        onClick = {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Поделиться геопозицией на 15 мин")
                    }
                }
            }
        }
    }
}

private fun updateOrRemoveMarker(
    mapView: MapView,
    markerId: String,
    location: LiveLocation?,
    title: String,
    customIcon: Drawable? = null
) {
    val existingMarker = mapView.overlays
        .filterIsInstance<Marker>()
        .firstOrNull { it.id == markerId }

    if (location == null) {
        existingMarker?.let { mapView.overlays.remove(it) }
        return
    }

    val point = GeoPoint(location.latitude, location.longitude)
    val marker = existingMarker ?: Marker(mapView).apply {
        id = markerId
        this.title = title
        mapView.overlays.add(this)
    }

    if (customIcon != null) {
        marker.icon = customIcon
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    } else {
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    }

    marker.position = point
}
