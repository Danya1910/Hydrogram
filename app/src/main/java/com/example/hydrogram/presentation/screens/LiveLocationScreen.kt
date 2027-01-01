package com.example.hydrogram.presentation.screen

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.util.Log
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.presentation.util.MapLayerType
import com.example.hydrogram.presentation.util.createCircularAvatarMarker
import com.example.hydrogram.presentation.util.createMineMarker
import com.example.hydrogram.presentation.util.loadAvatarBitmap
import com.example.hydrogram.presentation.viewModel.ChatViewModel
import com.example.hydrogram.presentation.viewModel.LiveLocationViewModel
import com.example.hydrogram.presentation.widgets.SeparatorLine
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.Gray
import com.example.hydrogram.ui.theme.Green
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.SfProText
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.haze
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.MapTileProviderBasic
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.TilesOverlay
import java.io.File
import kotlin.math.roundToInt

@SuppressLint("ClickableViewAccessibility")
@Composable
fun LiveLocationScreen(
    chatId: String,
    myUserId: String,
    friendUserId: String,
    viewModel: LiveLocationViewModel,
    chatViewModel: ChatViewModel,
    myAvatarUrl: String,
    friendAvatarUrl: String,
    onDismiss: () -> Unit,
    myName: String,
) {
    val context = LocalContext.current
    val appContext = remember(context) { context.applicationContext }
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_COARSE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            viewModel.observeMyLocating()
        }
    }

    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            viewModel.observeMyLocating()
        } else {
            permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    remember(appContext) {
        Configuration.getInstance().apply {
            userAgentValue = "HydrogramMessenger/1.0 (Android)"
            val baseDir = File(appContext.cacheDir, "osmdroid").apply { mkdirs() }
            val cacheDir = File(baseDir, "tiles").apply { mkdirs() }
            osmdroidBasePath = baseDir
            osmdroidTileCache = cacheDir
            tileDownloadThreads = 8
            tileFileSystemThreads = 8
        }
        true
    }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val myLocation by viewModel.myLocation.collectAsStateWithLifecycle()
    val offsetY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 120.dp.toPx() }
    val mapHaze = remember { HazeState() }

    var myMarkerIcon by remember { mutableStateOf<Drawable?>(null) }
    var friendMarkerIcon by remember { mutableStateOf<Drawable?>(null) }

    LaunchedEffect(chatId, myUserId, friendUserId) {
        viewModel.observeChatLocations(chatId, myUserId, friendUserId)
    }

    var mapType by remember { mutableStateOf(MapLayerType.SCHEMA) }
    val hybridOverlay = remember(appContext) { buildHybridLabelsOverlay(appContext) }
    var isMapSelectionActive by remember { mutableStateOf(false) }
    var isTimeSelectionActive by remember { mutableStateOf(false) }


    LaunchedEffect(myAvatarUrl, friendAvatarUrl) {
        val client = OkHttpClient()
        if (myAvatarUrl.isNotBlank()) {
            val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                loadAvatarBitmap(client, myAvatarUrl)
            }
            if (bmp != null) {
                myMarkerIcon = createCircularAvatarMarker(context, bmp, borderColor = Blue)
            }
        }
        if (friendAvatarUrl.isNotBlank()) {
            val bmp = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                loadAvatarBitmap(client, friendAvatarUrl)
            }
            if (bmp != null) {
                friendMarkerIcon = createCircularAvatarMarker(context, bmp, borderColor = Color.White)
            }
        }
    }

    var hasCenteredOnDevice by remember { mutableStateOf(false) }
    var hasCenteredOnFirebase by remember { mutableStateOf(false) }

    val mapView = remember(context) {
        MapView(context).apply {
            setTileSource(buildEsriTileSource(MapLayerType.SCHEMA))
            setMultiTouchControls(true)
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
            controller.setZoom(15.0)
            controller.setCenter(GeoPoint(54.4815, 53.471))
        }
    }

    LaunchedEffect(myLocation, uiState) {
        Log.d(
            "LOC_TEST",
            "myLocation=$myLocation | uiState.my=${uiState.myLocation} | friend=${uiState.friendLocation} | isSharing=${uiState.isSharingMyLocation}"
        )
    }

    LaunchedEffect(myLocation) {
        val loc = myLocation
        if (!hasCenteredOnDevice && loc != null) {
            mapView.controller.setZoom(15.0)
            mapView.controller.animateTo(GeoPoint(loc.latitude, loc.longitude))
            hasCenteredOnDevice = true
        }
    }

    LaunchedEffect(uiState.friendLocation, uiState.myLocation) {
        val target = uiState.friendLocation ?: uiState.myLocation
        if (!hasCenteredOnFirebase && !hasCenteredOnDevice && target != null) {
            mapView.controller.setZoom(15.0)
            mapView.controller.animateTo(GeoPoint(target.latitude, target.longitude))
            hasCenteredOnFirebase = true
        }
    }

    LaunchedEffect(mapType) {
        mapView.setTileSource(buildEsriTileSource(mapType))
        mapView.overlays.remove(hybridOverlay)
        if (mapType == MapLayerType.HYBRID) {
            mapView.overlays.add(0, hybridOverlay)
        }
        mapView.invalidate()
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    mapView.onResume()
                    hasLocationPermission = ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_FINE_LOCATION
                    ) == PackageManager.PERMISSION_GRANTED ||
                            ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                }
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            mapView.onResume()
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onDetach()
        }
    }



    val blockSheetScrollConnection = remember {
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset = available
        }
    }

    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(uiState.myLocation?.expiresTime) {
        while (true) {
            currentTime = System.currentTimeMillis()
            delay(1_000L)
        }
    }

    val remainingMillis = ((uiState.myLocation?.expiresTime ?: 0L) - currentTime)
        .coerceAtLeast(0L)

    val timeToEndOfBroadcasting = formatRemainingTimeNumber(remainingMillis)


    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .nestedScroll(blockSheetScrollConnection)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                if (isTimeSelectionActive)
                    isTimeSelectionActive = false
                if (isMapSelectionActive)
                    isMapSelectionActive = false
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .haze(
                    mapHaze
                )
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = {
                    mapView.apply {
                        setOnTouchListener { v, event ->
                            when (event.actionMasked) {
                                MotionEvent.ACTION_DOWN -> {
                                    if (isMapSelectionActive) {
                                        isMapSelectionActive = false
                                    }
                                    if (isTimeSelectionActive) {
                                        isTimeSelectionActive = false
                                    }
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                }

                                MotionEvent.ACTION_MOVE -> {
                                    v.parent?.requestDisallowInterceptTouchEvent(true)
                                }

                                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                                    v.parent?.requestDisallowInterceptTouchEvent(false)
                                }
                            }
                            false
                        }
                    }
                },
                update = { view ->
                    val activeMyLocation = uiState.myLocation ?: myLocation

                    if(uiState.isSharingMyLocation) {
                        updateOrRemoveMarker(
                            mapView = view,
                            markerId = "my_marker",
                            location = activeMyLocation,
                            title = "Вы",
                            customIcon = myMarkerIcon,
                            isMineSimpleMarker = (myMarkerIcon == null)
                        )
                    } else {
                        updateOrRemoveMarker(
                            mapView = view,
                            markerId = "my_simple_marker",
                            location = myLocation,
                            title = "Вы",
                            customIcon = myMarkerIcon,
                            isMineSimpleMarker = true
                        )
                    }

                    updateOrRemoveMarker(
                        mapView = view,
                        markerId = "friend_marker",
                        location = uiState.friendLocation,
                        title = "Собеседник",
                        customIcon = friendMarkerIcon
                    )

                    view.invalidate()
                }

            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 160.dp)
        ) {
            AnimatedContent(
                targetState = isMapSelectionActive,
                transitionSpec = {
                    (scaleIn(
                        initialScale = 0.7f,
                        transformOrigin = TransformOrigin(1f, 1f),
                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f)
                    ) + fadeIn(animationSpec = tween(180)))
                        .togetherWith(
                            scaleOut(
                                targetScale = 0.7f,
                                transformOrigin = TransformOrigin(1f, 1f),
                                animationSpec = tween(150)
                            ) + fadeOut(animationSpec = tween(150))
                        )
                },
                label = "MapLayerToggleAnimation"
            ) { isSelectionActive ->
                if (isSelectionActive) {
                    LayerSelection(
                        currentLayer = mapType,
                        onMapClick = {
                            mapType = MapLayerType.SCHEMA
                            isMapSelectionActive = false
                        },
                        onSatelliteClick = {
                            mapType = MapLayerType.SATELLITE
                            isMapSelectionActive = false
                        },
                        onHybridClick = {
                            mapType = MapLayerType.HYBRID
                            isMapSelectionActive = false
                        },
                        hazeState = mapHaze,
                    )
                } else {
                    MapActions(
                        onMapClick = {
                            isMapSelectionActive = true
                        },
                        onGeoClick = {
                            val target = myLocation
                                ?: uiState.friendLocation
                                ?: uiState.myLocation
                            if (target != null) {
                                mapView.controller.animateTo(
                                    GeoPoint(target.latitude, target.longitude)
                                )
                            }
                        },
                        hazeState = mapHaze,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(all = 5.dp),
        ) {
            LocationActionButtons(
                onResumeClick = {
                    isTimeSelectionActive = true

                },
                onFinishClick = {
                    viewModel.stopSharing()
                },
                timeToEnd = timeToEndOfBroadcasting,
                remainingMillis = remainingMillis,
                isSharing = uiState.isSharingMyLocation,
                hazeState = mapHaze,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.Center)
        ) {
            AnimatedVisibility(
                visible = isTimeSelectionActive,
                enter = fadeIn(
                    animationSpec = tween(180)
                ) + scaleIn(
                    initialScale = 0.8f,
                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    )
                ),
                exit = fadeOut(
                    animationSpec = tween(140)
                ) + scaleOut(
                    targetScale = 0.8f,
                    transformOrigin = TransformOrigin(0.5f, 0.5f),
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMedium
                    )
                )
            ) {
                TimeSelection(
                    onClick = { time ->
                        if (!hasLocationPermission) {
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            viewModel.startSharing(
                                userId = myUserId,
                                durationMinutes = time,
                                chatId = chatId,
                                myName = myName,
                                myAvatar = myAvatarUrl,
                                friendId = friendUserId,
                                friendAvatar = friendAvatarUrl,
                            )
                            isTimeSelectionActive = false
                        }
                    },
                    hazeState = mapHaze,
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp)
                .draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            val newOffset = (offsetY.value + delta).coerceAtLeast(0f)
                            offsetY.snapTo(newOffset)
                        }
                    },
                    onDragStopped = { velocity ->
                        coroutineScope.launch {
                            if (offsetY.value > dismissThresholdPx || velocity > 1000f) {
                                offsetY.animateTo(1500f, tween(200))
                                onDismiss()
                            } else {
                                offsetY.animateTo(0f, spring())
                            }
                        }
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black,
                                    Color.Black.copy(alpha = 0.5f),
                                    Color.Transparent
                                )
                            ),
                            blendMode = BlendMode.DstIn
                        )
                    }
                    .hazeChild(
                        state = mapHaze,
                        style = HazeStyle(
                            backgroundColor = LightGrayBackground,
                            blurRadius = 14.dp,
                            tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.75f)),
                            noiseFactor = 0.001f
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = 16.dp,
                    )
                    .padding(
                        bottom = 3.dp
                    )
            ) {
                BackButton(
                    onClick = {
                        onDismiss()
                    },
                    hazeState = mapHaze,
                )
            }
        }
    }
}

private fun updateOrRemoveMarker(
    mapView: MapView,
    markerId: String,
    location: LiveLocation?,
    title: String,
    customIcon: Drawable? = null,
    isMineSimpleMarker: Boolean = false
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

    val iconToUse = when {
        isMineSimpleMarker -> createMineMarker(mapView.context)
        customIcon != null -> customIcon
        else -> null
    }

    if (iconToUse != null) {
        marker.icon = iconToUse
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
    } else {
        marker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
    }

    marker.position = point
}


@Composable
private fun MapActions(
    onMapClick: () -> Unit,
    onGeoClick: () -> Unit,
    hazeState: HazeState,
) {

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .width(40.dp)
            .height(82.dp)
            .clip(
                shape = CircleShape
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.85f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = CircleShape
            ),
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_map),
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onMapClick()
                }
        )
        Spacer(modifier = Modifier.height(15.dp))
        Icon(
            painter = painterResource(R.drawable.ic_location_header),
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    onGeoClick()
                }
        )
    }
}

@Composable
private fun LayerSelection(
    currentLayer: MapLayerType,
    onMapClick: () -> Unit,
    onSatelliteClick: () -> Unit,
    onHybridClick: () -> Unit,
    hazeState: HazeState,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(
                shape = RoundedCornerShape(30.dp)
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.85f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = RoundedCornerShape(30.dp)

            )
            .padding(all = 16.dp),
    ) {
        LayerItem(
            isActive = currentLayer.label == "Схема",
            title = "Схема",
            onClick = {
                onMapClick()
            },
        )
        LayerItem(
            isActive = currentLayer.label == "Спутник",
            title = "Спутник",
            onClick = {
                onSatelliteClick()
            },
        )
        LayerItem(
            isActive = currentLayer.label == "Гибрид",
            title = "Гибрид",
            onClick = {
                onHybridClick()
            },
        )
    }
}

@Composable
private fun LayerItem(
    isActive: Boolean,
    title: String,
    onClick: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(40.dp)
            .clip(
                shape = CircleShape
            )
            .clickable {
                onClick()
            }
            .padding(
                start = 15.dp,
                end = 30.dp
            ),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(18.dp)
        ) {
            if (isActive) {
                Icon(
                    painter = painterResource(R.drawable.ic_tick),
                    contentDescription = null,
                    tint = Color.Black,
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = title,
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            color = Color.Black,
        )
    }
}


@Composable
private fun TimeSelection(
    onClick: (Int) -> Unit,
    hazeState: HazeState,
) {
    Column(
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth(0.65f)
            .clip(
                shape = RoundedCornerShape(30.dp)
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.85f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = RoundedCornerShape(30.dp)

            )
            .padding(all = 16.dp),
    ) {
        TimeSelectionHeader(
            friendName = "Friend name"
        )
        Spacer(modifier = Modifier.height(6.dp))
        SeparatorLine(modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(6.dp))
        TimeItem(
            title = "На 15 минут",
            onClick = {
                onClick(15)
            },
        )
        TimeItem(
            title = "На 1 час",
            onClick = {
                onClick(60)
            },
        )
        TimeItem(
            title = "На 8 часов",
            onClick = {
                onClick(480)
            },
        )
    }
}


@Composable
private fun TimeSelectionHeader(
    friendName: String,
) {
    Text(
        textAlign = TextAlign.Center,
        text = "Выберите, как долго $friendName сможет видеть," +
                " где Вы находитесь (даже когда приложение закрыто).",
        fontFamily = SfProText,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        color = Color.Black
    )
}

@Composable
private fun TimeItem(
    title: String,
    onClick: () -> Unit,
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(
                shape = CircleShape
            )
            .clickable {
                onClick()
            }
            .padding(
                start = 15.dp,
                end = 30.dp
            ),
    ) {
        Text(
            textAlign = TextAlign.Start,
            text = title,
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 16.sp,
            color = Color.Black,
        )
    }

}

@Composable
private fun LocationActionButtons(
    onResumeClick: () -> Unit,
    onFinishClick: () -> Unit,
    timeToEnd: Int = 0,
    remainingMillis: Long = 0L,
    isSharing: Boolean,
    hazeState: HazeState,
) {

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(
                shape = RoundedCornerShape(40.dp)
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.85f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = RoundedCornerShape(40.dp)
            )
            .padding(all = 6.dp),
    ) {
        LocationActionButtonItem(
            icon = R.drawable.ic_location,
            onClick = {
                onResumeClick()
            },
            label = "Трансляция геопозиции",
            text = "нажмите,чтобы продолжить",
            timeToEnd = timeToEnd,
            remainingMillis = remainingMillis,
            color = Green,
        )
        AnimatedVisibility(
            visible = isSharing,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = tween(220)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeOut(animationSpec = tween(160))
        ) {
            Column {
                Spacer(modifier = Modifier.height(3.dp))
                LocationActionButtonItem(
                    icon = R.drawable.ic_location_off,
                    onClick = onFinishClick,
                    label = "Остановить трансляцию",
                    text = "обновлено только что",
                    color = Red,
                )
            }
        }
    }

}

@Composable
private fun LocationActionButtonItem(
    icon: Int,
    onClick: () -> Unit,
    label: String,
    text: String,
    timeToEnd: Int = 0,
    remainingMillis: Long = 0L,
    totalDurationMillis: Long = 15 * 60_000L, // разобраться (скорее всего передавать на
    // сколько будут транслировать гео
    color: Color,
) {

    val isBroadcasting = timeToEnd > 0
    val progress = (remainingMillis.toFloat() / totalDurationMillis.toFloat())
        .coerceIn(0f, 1f)

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                onClick()
            }
            .padding(
                horizontal = 15.dp
            )
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(
                    shape = CircleShape
                )
                .background(
                    color = color,
                )
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(38.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = label,
                fontFamily = SfProText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = Color.Black,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = text,
                fontFamily = SfProText,
                fontWeight = FontWeight.Normal,
                fontSize = 16.sp,
                color = Gray,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (isBroadcasting) {
            LiveLocationTimerRing(
                timeToEnd = timeToEnd,
                progress = progress
            )
        }
    }
}

@Composable
fun LiveLocationTimerRing(
    timeToEnd: Int,
    progress: Float,
    modifier: Modifier = Modifier
) {
    val strokeWidth = 2.dp
    val clampedProgress = progress.coerceIn(0f, 1f)
    val elapsedProgress = 1f - clampedProgress

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(25.dp)
            .drawBehind {
                val strokePx = strokeWidth.toPx()
                val arcSize = Size(size.width - strokePx, size.height - strokePx)
                val topLeft = Offset(strokePx / 2f, strokePx / 2f)

                drawArc(
                    color = Blue.copy(alpha = 0.25f),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx)
                )

                if (clampedProgress > 0f) {
                    drawArc(
                        color = Blue,
                        startAngle = -90f + (360f * elapsedProgress),
                        sweepAngle = 360f * clampedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
    ) {
        Text(
            text = timeToEnd.toString(),
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            color = Blue,
        )
    }
}

@Composable
private fun BackButton(
    onClick: () -> Unit,
    hazeState: HazeState,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(45.dp)
            .shadow(
                elevation = 20.dp,
                shape = CircleShape,
                clip = true,
                ambientColor = Color.Black.copy(alpha = 0.9f),
            )
            .clip(
                shape = CircleShape
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.85f)),
                    noiseFactor = 0.001f
                ),
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.85f),
                        Color.Black.copy(alpha = 0.06f),
                        Color.White.copy(alpha = 0.55f),
                    ),
                ),
                shape = RoundedCornerShape(40.dp)
            )
            .clickable {
                onClick()
            }
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_cross),
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(20.dp)
        )
    }
}

private fun buildEsriTileSource(type: MapLayerType): OnlineTileSourceBase {
    val host = listOf("server", "arcgisonline", "com").joinToString(".")
    val path = listOf(
        "ArcGIS",
        "rest",
        "services",
        type.serviceName,
        "MapServer",
        "tile"
    ).joinToString("/")
    val baseUrl = "https://$host/$path/"

    return object : OnlineTileSourceBase(
        "Esri_${type.name}",
        0, 17, 256, ".jpg",
        arrayOf(baseUrl)
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            val z = MapTileIndex.getZoom(pMapTileIndex)
            val y = MapTileIndex.getY(pMapTileIndex)
            val x = MapTileIndex.getX(pMapTileIndex)
            return "$baseUrl$z/$y/$x"
        }
    }
}

private fun buildHybridLabelsOverlay(context: Context): TilesOverlay {
    val host = listOf("server", "arcgisonline", "com").joinToString(".")
    val path = listOf(
        "ArcGIS",
        "rest",
        "services",
        "Reference",
        "World_Boundaries_and_Places",
        "MapServer",
        "tile"
    ).joinToString("/")
    val labelsUrl = "https://$host/$path/"

    val labelsSource = object : OnlineTileSourceBase(
        "Esri_Hybrid_Labels",
        0, 17, 256, ".png",
        arrayOf(labelsUrl)
    ) {
        override fun getTileURLString(pMapTileIndex: Long): String {
            val z = MapTileIndex.getZoom(pMapTileIndex)
            val y = MapTileIndex.getY(pMapTileIndex)
            val x = MapTileIndex.getX(pMapTileIndex)
            val url = "$baseUrl$z/$y/$x"
            Log.d("TileURL", "z=$z y=$y x=$x url=$url")
            return url
        }
    }
    val provider = MapTileProviderBasic(context, labelsSource)
    return TilesOverlay(provider, context).apply {
        loadingBackgroundColor = android.graphics.Color.TRANSPARENT
        loadingLineColor = android.graphics.Color.TRANSPARENT
    }
}


fun formatRemainingTimeNumber(remainingMillis: Long): Int {
    val totalMinutes = (remainingMillis / 60_000L).coerceAtLeast(0L)
    return when {
        totalMinutes < 60L -> totalMinutes.toInt()
        else -> (totalMinutes / 60L).toInt()
    }
}