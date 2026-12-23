package com.example.hydrogram.presentation.screen

import android.Manifest
import android.annotation.SuppressLint
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.LiveLocation
import com.example.hydrogram.presentation.util.createCircularAvatarMarker
import com.example.hydrogram.presentation.util.loadAvatarBitmap
import com.example.hydrogram.presentation.util.toMinutesRounded
import com.example.hydrogram.presentation.viewModel.LiveLocationViewModel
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
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.OnlineTileSourceBase
import org.osmdroid.util.GeoPoint
import org.osmdroid.util.MapTileIndex
import org.osmdroid.views.CustomZoomButtonsController
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File
import kotlin.math.roundToInt

@SuppressLint("ClickableViewAccessibility")
@Composable
fun LiveLocationScreen(
    chatId: String,
    myUserId: String,
    friendUserId: String,
    viewModel: LiveLocationViewModel,
    myAvatarUrl: String,
    friendAvatarUrl: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    val offsetY = remember { Animatable(0f) }
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { 120.dp.toPx() }

    var hasCenteredInitially by remember { mutableStateOf(false) }

    val mapHaze = remember { HazeState() }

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
            osmdroidTileCache = File(context.cacheDir, "osmdroid")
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
            zoomController.setVisibility(CustomZoomButtonsController.Visibility.NEVER)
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
            kotlinx.coroutines.delay(1_000L)
        }
    }

    val remainingMillis = ((uiState.myLocation?.expiresTime ?: 0L) - currentTime)
        .coerceAtLeast(0L)
    val timeToEndOfBroadcasting = remainingMillis.toMinutesRounded(true).toInt()


    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(0, offsetY.value.roundToInt()) }
            .nestedScroll(blockSheetScrollConnection)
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
                                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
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
        }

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

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(all = 5.dp),
        ) {
            LocationActionButtons(
                onResumeClick = {
                    permissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                },
                onFinishClick = {
                    viewModel.stopSharing()
                },
                timeToEnd = timeToEndOfBroadcasting,
                remainingMillis = remainingMillis,
                hazeState = mapHaze,
            )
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

@Composable
private fun LocationActionButtons(
    onResumeClick: () -> Unit,
    onFinishClick: () -> Unit,
    timeToEnd: Int = 0,
    remainingMillis: Long = 0L,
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
        Spacer(modifier = Modifier.height(3.dp))
        LocationActionButtonItem(
            icon = R.drawable.ic_location_off,
            onClick = {
                onFinishClick()
            },
            label = "Остановить трансляцию",
            text = "обновлено только что",
            color = Red,
        )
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
    totalDurationMillis: Long = 15 * 60_000L,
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