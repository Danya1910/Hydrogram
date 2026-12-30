package com.example.hydrogram.presentation.widgets

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.presentation.states.ActiveVoiceState
import com.example.hydrogram.presentation.states.LocationUiState
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.Gray
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.SfProText
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlin.math.roundToInt


@Composable
fun CurrentVoiceMessageAndLocationWidget(
    voiceState: ActiveVoiceState,
    locationState: LocationUiState,
    onPlayPauseClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onCloseClick: () -> Unit,
    onCloseTranslationClick: () -> Unit,
    onWidgetClick: () -> Unit,
    onTranslationClick: () -> Unit,
    onSeekTo: (Float) -> Unit,
    hazeState: HazeState,
) {

    val rowInteractionSource = remember { MutableInteractionSource() }
    val isPressed by rowInteractionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
    )

    val animatedProgress by animateFloatAsState(
        targetValue = voiceState.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 10, easing = LinearEasing),
        label = "VoiceProgress"
    )

    val friendName = locationState.friendLocation?.senderName

    val translationName = buildTranslationName(
        friendName = friendName,
        isMeSharing = locationState.myLocation != null,
        isFriendSharing = locationState.friendLocation != null
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                shadowElevation = 24.dp.toPx()
                shape = CircleShape
                clip = false
                ambientShadowColor = Color.Black
                spotShadowColor = Color.Black
            }
            .clip(
                shape = CircleShape
            )
            .hazeChild(
                state = hazeState,
                style = HazeStyle(
                    backgroundColor = LightGrayBackground,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightGrayBackground.copy(alpha = 0.65f)),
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
            )
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                interactionSource = rowInteractionSource,
                indication = null,
                onClick = onWidgetClick
            )
    ) {
        AnimatedVisibility(
            visible = voiceState.message != null,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = tween(200)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeOut(animationSpec = tween(160))
        ) {
            Column(
                modifier = Modifier
                    .height(40.dp)
                    .fillMaxWidth()

            ) {
                Spacer(modifier = Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .padding(
                            horizontal = 12.dp
                        )
                ) {
                    Box(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onPlayPauseClick()
                            }
                    ) {
                        AnimatedContent(
                            targetState = voiceState.isPlaying,
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.6f)) togetherWith
                                        (fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 0.6f))
                            },
                            label = "PlayPauseAnimation"
                        ) { pause ->

                            Icon(
                                painter = painterResource(
                                    if (pause) R.drawable.ic_pause else R.drawable.ic_play
                                ),
                                contentDescription = null,
                                tint = Color.Black,
                                modifier = if (voiceState.isPlaying) {
                                    Modifier.size(16.dp)
                                } else {
                                    Modifier
                                        .width(18.dp)
                                        .height(24.dp)
                                        .padding(start = 3.dp)
                                },
                            )
                        }
                        Spacer(modifier = Modifier.width(24.dp))
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                    ) {
                        Text(
                            textAlign = TextAlign.Center,
                            text = voiceState.senderName,
                            fontSize = 12.sp,
                            fontFamily = SfProText,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black,
                            modifier = Modifier
                                .basicMarquee()
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            textAlign = TextAlign.Center,
                            text = if (voiceState.message is Message.CircleVideo) {
                                "Видеосообщение"
                            } else {
                                "Голосовое сообщение"
                            },
                            fontSize = 11.sp,
                            fontFamily = SfProText,
                            fontWeight = FontWeight.Normal,
                            color = Gray,
                            modifier = Modifier
                                .basicMarquee()
                        )
                    }


                    Box(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onSpeedClick()
                            }
                    ) {
                        AnimatedContent(
                            targetState = (voiceState.speed * 10).roundToInt(),
                            transitionSpec = {
                                (fadeIn(animationSpec = tween(220)) + scaleIn(initialScale = 0.6f)) togetherWith
                                        (fadeOut(animationSpec = tween(220)) + scaleOut(targetScale = 0.6f))
                            },
                            label = "SpeedAnimation"
                        ) { speedInt ->
                            Icon(
                                painter = painterResource(
                                    id = when (speedInt) {
                                        15 -> R.drawable.ic_15x_speed
                                        20 -> R.drawable.ic_2x_speed
                                        else -> R.drawable.ic_1x_speed
                                    }
                                ),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                onCloseClick()
                            }
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_cross),
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                Box(
                    contentAlignment = Alignment.BottomStart,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                if (size.width > 0) {
                                    onSeekTo((offset.x / size.width).coerceIn(0f, 1f))
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                if (size.width > 0) {
                                    onSeekTo((change.position.x / size.width).coerceIn(0f, 1f))
                                }
                            }
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(2.dp)
                            .background(Blue)
                    )
                }
            }
        }
        AnimatedVisibility(
            visible = translationName != null,
            enter = expandVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = tween(200)),
            exit = shrinkVertically(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeOut(animationSpec = tween(160))
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(40.dp)
                    .fillMaxWidth()
                    .clickable{
                        onTranslationClick()
                    }
                    .padding(horizontal = 12.dp)
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_location),
                    contentDescription = null,
                    tint = Color.Black,
                    modifier = Modifier.size(36.dp)
                )
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .weight(1f)
                ) {
                    Text(
                        textAlign = TextAlign.Center,
                        text = "Трансляция геопозиции",
                        fontSize = 12.sp,
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Medium,
                        color = Color.Black,
                        modifier = Modifier
                            .basicMarquee()
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        textAlign = TextAlign.Center,
                        text = translationName ?: "",
                        fontSize = 11.sp,
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Normal,
                        color = Gray,
                        modifier = Modifier
                            .basicMarquee()
                    )
                }
                Spacer(modifier = Modifier.width(20.dp))
                Box(
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            onCloseTranslationClick()
                        }
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_cross),
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }

}

private fun buildTranslationName(
    friendName: String?,
    isMeSharing: Boolean,
    isFriendSharing: Boolean,
): String? {
    return when {
        isMeSharing && isFriendSharing -> "$friendName, Вы"
        isFriendSharing -> friendName
        isMeSharing -> "Вы"
        else -> null
    }
}