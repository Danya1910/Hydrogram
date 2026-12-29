package com.example.hydrogram.presentation.widgets.messages

import android.text.format.DateFormat
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.presentation.util.MessageCallbacks
import com.example.hydrogram.presentation.util.MessageData
import com.example.hydrogram.presentation.util.ReactionsBlock
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.Green
import com.example.hydrogram.ui.theme.LightGreen
import com.example.hydrogram.ui.theme.MineMessageTimeColor
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.SfProText
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.math.ceil
import kotlin.math.roundToInt


@Composable
fun LiveLocationMessage(
    message: Message.LiveLocation,
    messageCallbacks: MessageCallbacks,
    messageData: MessageData,
    isMine: Boolean,
    senderAvatarUrl: String,
    onMapClick: () -> Unit,
) {
    val formattedTime = DateFormat.format(
        "HH:mm", Date(message.timestamp)
    ).toString()

    var dragAmount by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    var isHapticTriggered by remember { mutableStateOf(false) }

    val animatedOffset by animateFloatAsState(
        targetValue = if (dragAmount == 0f) 0f else dragAmount,
        label = "SwipeOffset"
    )

    var mineReactionId: String? = null
    var mineReactionEmoji: String? = null
    var penpalReactionId: String? = null
    var penpalReactionEmoji: String? = null

    message.reactions?.entries?.forEach { entry ->
        if (entry.key == messageData.mineId) {
            mineReactionId = entry.key
            mineReactionEmoji = entry.value
        } else {
            penpalReactionId = entry.key
            penpalReactionEmoji = entry.value
        }
        Log.d("Reaction", "$mineReactionId reacted with $mineReactionEmoji")
        Log.d("Reaction", "$penpalReactionId reacted with $penpalReactionEmoji")
    }

    val bubbleAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleColor = if (isMine) LightGreen else Color.White
    val bubbleShape = if (isMine) {
        RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = 16.dp,
            bottomEnd = 2.dp
        )
    } else {
        RoundedCornerShape(
            topStart = 16.dp,
            topEnd = 16.dp,
            bottomStart = 2.dp,
            bottomEnd = 16.dp
        )
    }

    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(message.startedAt, message.durationMinutes) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            val totalMillis = message.durationMinutes * 60_000L
            if (currentTimeMillis >= message.startedAt + totalMillis) break
            delay(1000L)
        }
    }

    val totalDurationMillis = (message.durationMinutes * 60_000L).coerceAtLeast(1L)
    val elapsedMillis = (currentTimeMillis - message.startedAt).coerceIn(0L, totalDurationMillis)
    val remainingMillis = (totalDurationMillis - elapsedMillis).coerceAtLeast(0L)

    val remainingMinutes = ceil(remainingMillis / 60_000.0).toInt()
    val progress = remainingMillis.toFloat() / totalDurationMillis.toFloat()

    val displayValue = if (remainingMinutes >= 60) {
        ceil(remainingMinutes / 60.0).toInt()
    } else {
        remainingMinutes
    }

    BoxWithConstraints(
        contentAlignment = bubbleAlignment,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAmount < -150f) {
                            messageCallbacks.onReply(message)
                        }
                        dragAmount = 0f
                        isHapticTriggered = false
                    },
                    onDragCancel = {
                        dragAmount = 0f
                        isHapticTriggered = false
                    },
                    onHorizontalDrag = { change, dragAmountPx ->
                        change.consume()

                        val newOffset = (dragAmount + dragAmountPx).coerceIn(-200f, 0f)
                        dragAmount = newOffset

                        if (newOffset < -150f && !isHapticTriggered) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            isHapticTriggered = true
                        } else if (newOffset > -150f && isHapticTriggered) {
                            isHapticTriggered = false
                        }
                    }
                )
            }
    ) {
        val maxBubbleWidth = maxWidth * 0.85f

        Box(
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .heightIn(min = 32.dp)
                .widthIn(max = maxBubbleWidth)
                .clip(shape = bubbleShape)
                .background(color = bubbleColor)
                .combinedClickable(
                    onClick = {},
                    onDoubleClick = {
                        messageCallbacks.onDoubleClick(
                            message.reactions?.get(messageData.mineId) != null
                        )
                    },
                    onLongClick = {
                        messageCallbacks.onLongClick(false)
                    }
                )
        ) {
            Column(
                modifier = Modifier
                    .padding(
                        top = 1.dp,
                        start = 1.dp,
                        end = 1.dp,
                        bottom = 20.dp
                    )
                    .animateContentSize(
                        animationSpec = tween(200)
                    )
            ) {
                MapImitation(
                    avatarUrl = senderAvatarUrl,
                    onClick = {
                        onMapClick()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                AnimatedVisibility(
                    visible = displayValue != 0,
                    enter = slideInVertically(
                        initialOffsetY = { -it },
                        animationSpec = tween(300)
                    ) + fadeIn(animationSpec = tween(300)),
                    exit = slideOutVertically(
                        targetOffsetY = { -it },
                        animationSpec = tween(250)
                    ) + fadeOut(animationSpec = tween(250))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .padding(start = 10.dp, top = 4.dp, end = 56.dp)
                        ) {
                            Text(
                                text = "Трансляция геопозиции",
                                fontFamily = SfProText,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color.Black,
                                letterSpacing = (-0.43).sp,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = 16.dp)
                        ) {
                            LiveLocationTimerRing(
                                displayValue = displayValue,
                                progress = progress
                            )
                        }
                    }
                }
                ReactionsBlock(
                    message = message,
                    mineId = messageData.mineId,
                    mineAvatar = messageData.mineAvatar,
                    penpalAvatar = messageData.penpalAvatar,
                    onReactionClick = { messageCallbacks.onReactionClick() },
                    mineColors = Color(0xFF40C13B) to Green,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(horizontal = 10.dp)
                    .padding(bottom = 2.dp)
                    .align(Alignment.BottomEnd),
            ) {
                if (message.isEdited) {
                    EditedText()
                    Spacer(modifier = Modifier.width(5.dp))
                }
                Text(
                    text = formattedTime,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    fontFamily = SfProText,
                    color = if (isMine) MineMessageTimeColor else Color.Gray,
                )
                if (isMine) {
                    Spacer(modifier = Modifier.width(5.dp))
                    when (message.status) {
                        "read" -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_read_status),
                                contentDescription = null,
                                tint = MineMessageTimeColor,
                            )
                        }
                        "sent" -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_sent_status),
                                contentDescription = null,
                                tint = MineMessageTimeColor,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                        "error" -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_warming_sign),
                                contentDescription = null,
                                tint = Red,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        else -> {
                            Icon(
                                painter = painterResource(R.drawable.ic_sending),
                                contentDescription = null,
                                tint = MineMessageTimeColor,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun MapImitation(
    avatarUrl: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {

    Box(
        modifier = modifier
            .width(300.dp)
            .height(150.dp)
            .clip(
                RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                )
            )
            .clickable{
                onClick()
            }
    ) {
        Image(
            painter = painterResource(id = R.drawable.map),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .align(Alignment.Center)
                .size(50.dp)
                .clip(
                    shape = CircleShape,
                )
                .background(
                    color = Blue
                )
                .padding(
                    all = 5.dp
                )
        ) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(
                        shape = CircleShape,
                    )
            )
        }
    }

}

@Composable
fun LiveLocationTimerRing(
    displayValue: Int,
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
            text = displayValue.toString(),
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 14.sp,
            color = Blue,
        )
    }
}
