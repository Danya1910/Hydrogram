package com.example.hydrogram.presentation.widgets.messages

import android.text.format.DateFormat
import android.util.Log
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.presentation.util.MessageCallbacks
import com.example.hydrogram.presentation.util.MessageData
import com.example.hydrogram.presentation.util.ReactionsBlock
import com.example.hydrogram.ui.theme.Green
import com.example.hydrogram.ui.theme.LightGreen
import com.example.hydrogram.ui.theme.MineMessageTimeColor
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.SfProText
import java.util.Date
import kotlin.math.roundToInt


@Composable
fun LiveLocationMessage(
    message: Message.LiveLocation,
    messageCallbacks: MessageCallbacks,
    messageData: MessageData,
    isMine: Boolean,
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



    BoxWithConstraints(
        contentAlignment = Alignment.CenterEnd,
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
                .clip(
                    shape = RoundedCornerShape(
                        bottomEnd = 2.dp,
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = 16.dp,
                    )
                )
                .background(
                    color = LightGreen,
                )
                .combinedClickable(
                    onClick = {},
                    onDoubleClick = {
                        messageCallbacks.onDoubleClick(
                            message.reactions?.get(messageData.mineId) != null
                        )
                    },
                    onLongClick = {
                        messageCallbacks.onLongClick(
                            false
                        )
                    }
                )
        ) {
            message.text?.length?.let {
                if (it <= 20) {
                    Column(
                        modifier = Modifier
                            .padding(
                                top = 5.dp,
                                start = 10.dp,
                                end = if (message.isEdited) 122.dp else 68.dp,
                                bottom = 5.dp
                            )
                            .animateContentSize(
                                animationSpec = tween(200)
                            )
                    ) {
                        Text(
                            text = message.text,
                            fontFamily = SfProText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black,
                        )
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
                            .padding(bottom = 3.dp)
                            .align(
                                Alignment.BottomEnd
                            ),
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
                            color = MineMessageTimeColor,
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        if (message.status == "read") {
                            Icon(
                                painter = painterResource(R.drawable.ic_read_status),
                                contentDescription = null,
                                tint = MineMessageTimeColor,
                            )
                        } else if(message.status == "sent") {
                            Icon(
                                painter = painterResource(R.drawable.ic_sent_status),
                                contentDescription = null,
                                tint = MineMessageTimeColor,
                                modifier = Modifier.size(15.dp)
                            )
                        } else if(message.status == "error") {
                            Icon(
                                painter = painterResource(R.drawable.ic_warming_sign),
                                contentDescription = null,
                                tint = Red,
                                modifier = Modifier.size(11.dp)
                            )
                        } else  {
                            Icon(
                                painter = painterResource(R.drawable.ic_sending),
                                contentDescription = null,
                                tint = MineMessageTimeColor,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .padding(
                                top = 5.dp,
                                start = 10.dp,
                                end = if (message.isEdited) 70.dp else 16.dp,
                                bottom = 16.dp
                            )
                            .animateContentSize(
                                animationSpec = tween(200)
                            )
                    ) {
                        Text(
                            text = message.text,
                            fontFamily = SfProText,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.Black,
                            letterSpacing = (-0.43).sp,
                        )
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
                            .align(
                                Alignment.BottomEnd
                            ),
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
                            color = MineMessageTimeColor,
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        if (message.status == "read") {
                            Icon(
                                painter = painterResource(R.drawable.ic_read_status),
                                contentDescription = null,
                                tint = MineMessageTimeColor,
                            )
                        } else if(message.status == "sent") {
                            Icon(
                                painter = painterResource(R.drawable.ic_sent_status),
                                contentDescription = null,
                                tint = MineMessageTimeColor,
                                modifier = Modifier.size(15.dp)
                            )
                        } else if(message.status == "error") {
                            Icon(
                                painter = painterResource(R.drawable.ic_warming_sign),
                                contentDescription = null,
                                tint = Red,
                                modifier = Modifier.size(11.dp)
                            )
                        } else  {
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