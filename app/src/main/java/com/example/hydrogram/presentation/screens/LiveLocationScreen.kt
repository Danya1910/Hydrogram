package com.example.hydrogram.presentation.screen

import android.Manifest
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
import com.example.hydrogram.presentation.viewModel.LiveLocationViewModel
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.tileprovider.tilesource.XYTileSource
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker

@Composable
fun LiveLocationScreen(
    chatId: String,
    myUserId: String,
    friendUserId: String,
    viewModel: LiveLocationViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    // Флаг, чтобы камера автоматически подъехала к точке только один раз при открытии
    var hasCenteredInitially by remember { mutableStateOf(false) }

    // Инициализируем osmdroid и запускаем подписку на оба узла в Firebase
    LaunchedEffect(chatId, myUserId, friendUserId) {
        Configuration.getInstance().userAgentValue = context.packageName
        viewModel.observeChatLocations(chatId, myUserId, friendUserId)
    }

    // Создаём экземпляр MapView один раз на время жизни экрана
    val mapView = remember {
        // 1. СНАЧАЛА настраиваем User-Agent и кэш (строго ДО создания MapView!)
        Configuration.getInstance().apply {
            userAgentValue = "HydrogramMessenger/1.0 (Android)"
            osmdroidBasePath = context.cacheDir
            osmdroidTileCache = java.io.File(context.cacheDir, "osmdroid")
        }

        val esriStreetSource = object : OnlineTileSourceBase(
            "EsriWorldStreetMap",
            0, 19, 256, ".jpg",
            arrayOf("https://arcgisonline.com")
        ) {
            override fun getTileURLString(pMapTileIndex: Long): String {
                val z = MapTileIndex.getZoom(pMapTileIndex)
                val y = MapTileIndex.getY(pMapTileIndex)
                val x = MapTileIndex.getX(pMapTileIndex)
                return "$baseUrl$z/$y/$x"
            }
        }

        // 2. ТЕПЕРЬ создаем саму карту
        MapView(context).apply {
            setTileSource(esriStreetSource)
            setMultiTouchControls(true)
            controller.setZoom(16.0)
            controller.setCenter(GeoPoint(55.7961, 49.1064))
        }
    }

    // Привязываем жизненный цикл MapView к Compose-экрану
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
        // Сама карта на весь экран
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { mapView },
            update = { view ->
                // 1. Обновляем ваш маркер
                updateOrRemoveMarker(
                    mapView = view,
                    markerId = "my_marker",
                    location = uiState.myLocation,
                    title = "Вы"
                )

                // 2. Обновляем маркер собеседника
                updateOrRemoveMarker(
                    mapView = view,
                    markerId = "friend_marker",
                    location = uiState.friendLocation,
                    title = "Собеседник"
                )

                // Центрируем камеру при первом получении координат
                val target = uiState.friendLocation ?: uiState.myLocation
                if (!hasCenteredInitially && target != null) {
                    view.controller.animateTo(GeoPoint(target.latitude, target.longitude))
                    hasCenteredInitially = true
                }

                view.invalidate()
            }
        )

        // Кнопка центрирования камеры (справа сверху)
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

        // Нижняя панель управления трансляцией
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
    title: String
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
        setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
        this.title = title
        mapView.overlays.add(this)
    }

    marker.position = point
}
