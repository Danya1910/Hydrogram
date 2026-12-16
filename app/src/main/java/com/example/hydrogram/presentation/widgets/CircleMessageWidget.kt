package com.example.hydrogram.presentation.widgets

import android.view.Gravity
import android.view.TextureView
import android.widget.FrameLayout
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.presentation.states.ActiveVoiceState
import com.example.hydrogram.presentation.util.VideoPlayerManager
import com.example.hydrogram.ui.theme.DateSeparatorGreen
import com.example.hydrogram.ui.theme.Green
import kotlinx.coroutines.launch
import kotlin.math.roundToInt


@OptIn(UnstableApi::class)
@Composable
fun CircleMessageWidget(
    message: Message.CircleVideo,
    videoPlayerManager: VideoPlayerManager,
    voiceState: ActiveVoiceState,
    onPlayPauseClick: () -> Unit,
    onCloseClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = voiceState.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 80, easing = LinearEasing),
        label = "MiniCircleProgress"
    )

    val density = LocalDensity.current
    val coroutineScope = rememberCoroutineScope()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        val circleSize = maxWidth * 0.35f
        val margin = 5.dp

        val maxWidthPx = with(density) { maxWidth.toPx() }
        val maxHeightPx = with(density) { maxHeight.toPx() }
        val circleSizePx = with(density) { circleSize.toPx() }
        val marginPx = with(density) { margin.toPx() }

        val leftX = marginPx
        val rightX = (maxWidthPx - circleSizePx - marginPx).coerceAtLeast(leftX)
        val topY = with(density) { 2   .dp.toPx() }
        val bottomY = (maxHeightPx - circleSizePx - with(density) { 80.dp.toPx() })
            .coerceAtLeast(topY)

        val dismissThresholdPx = circleSizePx * 0.45f

        val offsetX = remember { Animatable(rightX) }
        val offsetY = remember { Animatable(topY) }

        val overDragLeft = (leftX - offsetX.value).coerceAtLeast(0f)
        val overDragRight = (offsetX.value - rightX).coerceAtLeast(0f)
        val maxOverDrag = maxOf(overDragLeft, overDragRight)
        val dismissAlpha = (1f - (maxOverDrag / (dismissThresholdPx * 1.4f))).coerceIn(0.25f, 1f)

        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        offsetX.value.roundToInt(),
                        offsetY.value.roundToInt()
                    )
                }
                .graphicsLayer {
                    alpha = dismissAlpha
                }
                .size(circleSize)
                .pointerInput(rightX, bottomY) {
                    detectDragGestures(
                        onDrag = { change, dragAmount ->
                            change.consume()
                            coroutineScope.launch {
                                val newX = offsetX.value + dragAmount.x
                                val newY = (offsetY.value + dragAmount.y)
                                    .coerceIn(topY - marginPx, bottomY + marginPx)
                                offsetX.snapTo(newX)
                                offsetY.snapTo(newY)
                            }
                        },
                        onDragEnd = {
                            val isDismissedLeft = offsetX.value < leftX - dismissThresholdPx
                            val isDismissedRight = offsetX.value > rightX + dismissThresholdPx

                            if (isDismissedLeft || isDismissedRight) {
                                val exitX = if (isDismissedLeft) -circleSizePx * 1.2f else maxWidthPx + circleSizePx * 0.2f
                                coroutineScope.launch {
                                    offsetX.animateTo(
                                        targetValue = exitX,
                                        animationSpec = tween(durationMillis = 180)
                                    )
                                    onCloseClick()
                                }
                            } else {
                                val centerX = offsetX.value + circleSizePx / 2f
                                val centerY = offsetY.value + circleSizePx / 2f

                                val targetX = if (centerX < maxWidthPx / 2f) leftX else rightX
                                val targetY = if (centerY < maxHeightPx / 2f) topY else bottomY

                                val springSpec = spring<Float>(
                                    dampingRatio = Spring.DampingRatioLowBouncy,
                                    stiffness = Spring.StiffnessMediumLow
                                )

                                coroutineScope.launch {
                                    launch { offsetX.animateTo(targetX, springSpec) }
                                    launch { offsetY.animateTo(targetY, springSpec) }
                                }
                            }
                        }
                    )
                }
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(color = DateSeparatorGreen.copy(alpha = 0.65f))
                    .border(width = 1.dp, color = Green, shape = CircleShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onPlayPauseClick
                    )
            ) {
                AndroidView(
                    factory = { ctx ->
                        AspectRatioFrameLayout(ctx).apply {
                            layoutParams = FrameLayout.LayoutParams(
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                FrameLayout.LayoutParams.MATCH_PARENT,
                                Gravity.CENTER
                            )
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            val texture = TextureView(ctx).apply {
                                layoutParams = FrameLayout.LayoutParams(
                                    FrameLayout.LayoutParams.MATCH_PARENT,
                                    FrameLayout.LayoutParams.MATCH_PARENT
                                )
                            }
                            addView(texture)
                            videoPlayerManager.attachSurface(texture)
                        }
                    },
                    onRelease = { frameLayout ->
                        val texture = frameLayout.getChildAt(0) as? TextureView
                        if (texture != null) {
                            videoPlayerManager.detachSurface(texture)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                CircularProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(3.dp),
                    color = Color.White,
                    trackColor = Color.Transparent,
                    strokeWidth = 3.dp,
                )

                AnimatedVisibility(
                    visible = !voiceState.isPlaying,
                    enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.7f),
                    exit = fadeOut(tween(150)) + scaleOut(targetScale = 0.7f)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.45f))
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_play),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier
                                .size(16.dp)
                                .padding(start = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
