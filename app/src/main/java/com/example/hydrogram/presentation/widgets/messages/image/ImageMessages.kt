package com.example.hydrogram.presentation.widgets.messages.image

import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.text.format.DateFormat
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.geometry.isUnspecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.modifier.modifierLocalConsumer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.domain.model.ReplyData
import com.example.hydrogram.presentation.screens.PlaceholderContent
import com.example.hydrogram.presentation.screens.decodeBase64Image
import com.example.hydrogram.presentation.util.ReactionsBlock
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.Green
import com.example.hydrogram.ui.theme.LightGreen
import com.example.hydrogram.ui.theme.MineMessageTimeColor
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.SfProText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date
import kotlin.math.roundToInt
import kotlin.text.startsWith

@Composable
fun PenpalImageMessage(
    message: Message.Image,
    onReply: (Message.Image) -> Unit,
    onDoubleClick: (Boolean) -> Unit,
    onLongClick: (Boolean) -> Unit,
    onReactionClick: () -> Unit,
    mineId: String,
    mineAvatar: String,
    penpalAvatar: String,
    senderName: String,
    setCurrentFullSizeImage: (String?, String?, Long?) -> Unit,
) {

    val formattedTime = DateFormat.format("HH:mm", Date(message.timestamp)).toString()

    var dragAmount by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    var isHapticTriggered by remember { mutableStateOf(false) }

    val animatedOffset by animateFloatAsState(
        targetValue = if (dragAmount == 0f) 0f else dragAmount,
        label = "SwipeOffset"
    )

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val maxWidth = (screenWidthDp * 0.7f).coerceAtMost(280.dp)
    val maxHeight = 360.dp

    val density = LocalDensity.current

    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(LocalContext.current)
            .data(message.image)
            .crossfade(true)
            .build()
    )

    val intrinsic = painter.intrinsicSize
    val hasIntrinsic = intrinsic.isSpecified &&
            !intrinsic.isUnspecified &&
            intrinsic.width > 0f &&
            intrinsic.height > 0f

    // Натуральные размеры картинки, вписанные в maxWidth × maxHeight
    val (naturalWidthPx, naturalHeightPx) = remember(intrinsic, maxWidth, maxHeight, density) {
        if (hasIntrinsic) {
            val maxW = with(density) { maxWidth.toPx() }
            val maxH = with(density) { maxHeight.toPx() }

            var w = intrinsic.width
            var h = intrinsic.height

            if (w > maxW) {
                h *= maxW / w
                w = maxW
            }
            if (h > maxH) {
                w *= maxH / h
                h = maxH
            }
            w to h
        } else {
            val w = with(density) { maxWidth.toPx() }
            val h = w * 0.75f
            w to h
        }
    }

    val naturalWidthDp = with(density) { naturalWidthPx.toDp() }
    val naturalHeightDp = with(density) { naturalHeightPx.toDp() }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAmount < -150f) {
                            onReply(message)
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
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .animateContentSize(
                    animationSpec = tween(200, easing = FastOutSlowInEasing)
                )
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Box(
                    modifier = Modifier
                        .width(naturalWidthDp)
                        .height(naturalHeightDp)
                        .clip(RoundedCornerShape(12.dp))
                        .combinedClickable(
                            onClick = {
                                setCurrentFullSizeImage(
                                    message.image,
                                    senderName,
                                    message.timestamp
                                )
                            },
                            onDoubleClick = {
                                onDoubleClick(
                                    message.reactions?.get(mineId) != null
                                )
                            },
                            onLongClick = {
                                onLongClick(false)
                            }
                        )
                ) {
                    Image(
                        painter = painter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 7.dp, bottom = 7.dp)
                            .background(
                                color = Color.Black.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = formattedTime,
                            fontFamily = SfProText,
                            fontWeight = FontWeight.Normal,
                            fontSize = 11.sp,
                            color = Color.White,
                            letterSpacing = (-0.08).sp
                        )
                    }
                }
            }

            ReactionsBlock(
                message = message,
                mineId = mineId,
                mineAvatar = mineAvatar,
                penpalAvatar = penpalAvatar,
                onReactionClick = onReactionClick,
                mineColors = Blue to Color(0xFFCCE3F8),
            )
        }
    }
}

@Composable
fun PenpalReplyImageMessage(
    message: Message.Image,
    onReply: (Message.Image) -> Unit,
    replyName: String,
    onReplyMessageClick: (String) -> Unit,
    onDoubleClick: (Boolean) -> Unit,
    onLongClick: (Boolean) -> Unit,
    onReactionClick: () -> Unit,
    mineId: String,
    mineAvatar: String,
    penpalAvatar: String,
    senderName: String,
    setCurrentFullSizeImage: (String?, String?, Long?) -> Unit,
) {

    val formattedTime = DateFormat.format("HH:mm", Date(message.timestamp)).toString()

    var dragAmount by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    var isHapticTriggered by remember { mutableStateOf(false) }

    val animatedOffset by animateFloatAsState(
        targetValue = if (dragAmount == 0f) 0f else dragAmount,
        label = "SwipeOffset"
    )

    val isBase64 = remember(message.image) {
        !message.image.isNullOrBlank() && message.image.startsWith("data:image/jpeg;base64,")
    }

    var imageSize by remember { mutableStateOf<Pair<Int?, Int?>?>(null) }

    LaunchedEffect(message.image) {
        if (isBase64) {
            val bitmap = withContext(Dispatchers.IO) {
                decodeBase64Image(message.image)
            }
            imageSize = if (bitmap != null) {
                bitmap.width to bitmap.height
            } else {
                null to null
            }
        } else {
            imageSize = null to null
        }
    }

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val maxWidth = (screenWidthDp * 0.7f).coerceAtMost(280.dp)
    val maxHeight = 360.dp

    val density = LocalDensity.current

    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(LocalContext.current)
            .data(message.image)
            .crossfade(true)
            .build()
    )

    val intrinsic = painter.intrinsicSize
    val hasIntrinsic = intrinsic.isSpecified &&
            !intrinsic.isUnspecified &&
            intrinsic.width > 0f &&
            intrinsic.height > 0f

    val (naturalWidthPx, naturalHeightPx) = remember(intrinsic, maxWidth, maxHeight, density) {
        if (hasIntrinsic) {
            val maxW = with(density) { maxWidth.toPx() }
            val maxH = with(density) { maxHeight.toPx() }

            var w = intrinsic.width
            var h = intrinsic.height

            if (w > maxW) {
                h *= maxW / w
                w = maxW
            }
            if (h > maxH) {
                w *= maxH / h
                h = maxH
            }
            w to h
        } else {
            val w = with(density) { maxWidth.toPx() }
            val h = w * 0.75f
            w to h
        }
    }

    val aspectRatio = if (naturalHeightPx > 0f) naturalWidthPx / naturalHeightPx else 4f / 3f
    val naturalWidthDp = with(density) { naturalWidthPx.toDp() }

    val hasReply = message.replyData != null

    val cardWidthDp: Dp = if (hasReply) maxWidth else naturalWidthDp

    val imageHeightDp: Dp = if (hasIntrinsic) {
        cardWidthDp / aspectRatio
    } else {
        with(density) { naturalHeightPx.toDp() }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAmount < -150f) {
                            onReply(message)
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
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Column(
            modifier = Modifier
                .animateContentSize(
                    animationSpec = tween(200, easing = FastOutSlowInEasing)
                )
        ) {
            Card(
                modifier = Modifier
                    .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                    .width(cardWidthDp)
                    .clip(
                        shape = RoundedCornerShape(12.dp)
                    ),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                setCurrentFullSizeImage(
                                    message.image,
                                    senderName,
                                    message.timestamp
                                )
                            },
                            onDoubleClick = {
                                onDoubleClick(
                                    message.reactions?.get(mineId) != null
                                )
                            },
                            onLongClick = {
                                onLongClick(false)
                            }
                        )
                ) {

                    message.replyData?.let {
                        PenpalReplyBlockContent(
                            reply = message.replyData,
                            replyName = replyName,
                            onReplyMessageClick = onReplyMessageClick,
                        )
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(imageHeightDp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            painter = painter,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 8.dp, bottom = 8.dp)
                                .background(
                                    color = Color.Black.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = formattedTime,
                                fontFamily = SfProText,
                                fontWeight = FontWeight.Normal,
                                fontSize = 11.sp,
                                color = Color.White,
                                letterSpacing = (-0.08).sp
                            )
                        }
                    }
                }
            }

            ReactionsBlock(
                message = message,
                mineId = mineId,
                mineAvatar = mineAvatar,
                penpalAvatar = penpalAvatar,
                onReactionClick = onReactionClick,
                mineColors = Blue to Color(0xFFCCE3F8),
            )
        }
    }
}

@Composable
private fun PenpalReplyBlockContent(
    reply: ReplyData,
    replyName: String,
    onReplyMessageClick: (String) -> Unit,
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)
            .height(41.dp)
            .clip(shape = RoundedCornerShape(4.dp))
            .background(color = Color(0xFFFFEBD6))
            .clickable {
                onReplyMessageClick(reply.messageId)
            }
            .padding(end = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(41.dp)
                .background(color = Color(0xFFFDB86F))
        )
        Spacer(modifier = Modifier.width(7.dp))

        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (reply.type) {
                "sticker" -> {
                    Text(
                        text = replyName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color(0xFFFDB86F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Стикер",
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                "text" -> {
                    Text(
                        text = replyName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color(0xFFFDB86F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = reply.content,
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                "voice" -> {
                    Text(
                        text = replyName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color(0xFFFDB86F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Голосовое сообщение",
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color(0xFFFDB86F),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReplyImagePreview(content = reply.content)
                        Spacer(modifier = Modifier.width(5.dp))
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = replyName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = -(0.23).sp,
                                color = Color(0xFFFDB86F),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Фотография",
                                fontFamily = SfProText,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = -(0.23).sp,
                                color = Color(0xFFEFB578),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MineImageMessage(
    message: Message.Image,
    onReply: (Message.Image) -> Unit,
    onDoubleClick: (Boolean) -> Unit,
    onLongClick: (Boolean) -> Unit,
    onReactionClick: () -> Unit,
    mineId: String,
    mineAvatar: String,
    penpalAvatar: String,
    senderName: String,
    setCurrentFullSizeImage: (String?, String?, Long?) -> Unit,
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

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val maxWidth = (screenWidthDp * 0.7f).coerceAtMost(280.dp)
    val maxHeight = 360.dp

    val density = LocalDensity.current

    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(LocalContext.current)
            .data(message.image)
            .crossfade(true)
            .build()
    )

    val intrinsic = painter.intrinsicSize
    val hasIntrinsic = intrinsic.isSpecified &&
            !intrinsic.isUnspecified &&
            intrinsic.width > 0f &&
            intrinsic.height > 0f

    // Натуральные размеры картинки, вписанные в maxWidth × maxHeight
    val (naturalWidthPx, naturalHeightPx) = remember(intrinsic, maxWidth, maxHeight, density) {
        if (hasIntrinsic) {
            val maxW = with(density) { maxWidth.toPx() }
            val maxH = with(density) { maxHeight.toPx() }

            var w = intrinsic.width
            var h = intrinsic.height

            if (w > maxW) {
                h *= maxW / w
                w = maxW
            }
            if (h > maxH) {
                w *= maxH / h
                h = maxH
            }
            w to h
        } else {
            val w = with(density) { maxWidth.toPx() }
            val h = w * 0.75f
            w to h
        }
    }


    val naturalWidthDp = with(density) { naturalWidthPx.toDp() }
    val naturalHeightDp = with(density) { naturalHeightPx.toDp() }

    val hasCaption = !message.caption.isNullOrBlank()



    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAmount < -150f) {
                            onReply(message)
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
            },
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .animateContentSize(
                    animationSpec = tween(200, easing = FastOutSlowInEasing)
                )
        ) {
            Card(
                shape = RoundedCornerShape(12.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (hasCaption) LightGreen else Color.White
                ),
                modifier = Modifier.width(naturalWidthDp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(naturalHeightDp)
                            .clip(
                                if (hasCaption) RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)
                                else RoundedCornerShape(12.dp)
                            )
                            .combinedClickable(
                                onClick = {
                                    setCurrentFullSizeImage(
                                        message.image,
                                        senderName,
                                        message.timestamp
                                    )
                                },
                                onDoubleClick = {
                                    onDoubleClick(
                                        message.reactions?.get(mineId) != null
                                    )
                                },
                                onLongClick = {
                                    onLongClick(false)
                                }
                            )
                    ) {
                        Log.d("CHAT_UI", "Отрисовка MineImageMessage для ссылки: ${message.image}")
                        Image(
                            painter = painter,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (!hasCaption) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 7.dp, bottom = 7.dp)
                                    .background(
                                        color = Color.Black.copy(alpha = 0.5f),
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                ) {
                                    Text(
                                        text = formattedTime,
                                        fontFamily = SfProText,
                                        fontWeight = FontWeight.Normal,
                                        fontSize = 11.sp,
                                        color = Color.White,
                                        letterSpacing = (-0.08).sp,
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    if (message.status == "read") {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_read_status),
                                            contentDescription = null,
                                            tint = MineMessageTimeColor,
                                        )
                                    } else if (message.status == "sent") {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_sent_status),
                                            contentDescription = null,
                                            tint = MineMessageTimeColor,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    } else if (message.status == "error") {
                                        Icon(
                                            painter = painterResource(R.drawable.ic_warming_sign),
                                            contentDescription = null,
                                            tint = Red,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    } else {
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
                    if (hasCaption) {
                        ImageCaptionBlock(
                            caption = message.caption!!,
                            formattedTime = formattedTime,
                            isMine = true,
                            status = message.status
                        )
                    }
                }
            }
            ReactionsBlock(
                message = message,
                mineId = mineId,
                mineAvatar = mineAvatar,
                penpalAvatar = penpalAvatar,
                onReactionClick = onReactionClick,
                mineColors = Color(0xFF40C13B) to Green,
            )
        }
    }
}

@Composable
fun MineReplyImageMessage(
    message: Message.Image,
    onReply: (Message.Image) -> Unit,
    replyName: String,
    onReplyMessageClick: (String) -> Unit,
    onDoubleClick: (Boolean) -> Unit,
    onLongClick: (Boolean) -> Unit,
    onReactionClick: () -> Unit,
    mineId: String,
    mineAvatar: String,
    penpalAvatar: String,
    senderName: String,
    setCurrentFullSizeImage: (String?, String?, Long?) -> Unit,
) {

    val formattedTime = DateFormat.format("HH:mm", Date(message.timestamp)).toString()

    var dragAmount by remember { mutableFloatStateOf(0f) }
    val haptic = LocalHapticFeedback.current
    var isHapticTriggered by remember { mutableStateOf(false) }

    val animatedOffset by animateFloatAsState(
        targetValue = if (dragAmount == 0f) 0f else dragAmount,
        label = "SwipeOffset"
    )

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val maxWidth = (screenWidthDp * 0.7f).coerceAtMost(280.dp)
    val maxHeight = 360.dp

    val density = LocalDensity.current

    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(LocalContext.current)
            .data(message.image)
            .crossfade(true)
            .build()
    )

    val intrinsic = painter.intrinsicSize
    val hasIntrinsic = intrinsic.isSpecified &&
            !intrinsic.isUnspecified &&
            intrinsic.width > 0f &&
            intrinsic.height > 0f

    val (naturalWidthPx, naturalHeightPx) = remember(intrinsic, maxWidth, maxHeight, density) {
        if (hasIntrinsic) {
            val maxW = with(density) { maxWidth.toPx() }
            val maxH = with(density) { maxHeight.toPx() }

            var w = intrinsic.width
            var h = intrinsic.height

            if (w > maxW) {
                h *= maxW / w
                w = maxW
            }
            if (h > maxH) {
                w *= maxH / h
                h = maxH
            }
            w to h
        } else {
            val w = with(density) { maxWidth.toPx() }
            val h = w * 0.75f
            w to h
        }
    }

    val aspectRatio = if (naturalHeightPx > 0f) naturalWidthPx / naturalHeightPx else 4f / 3f
    val naturalWidthDp = with(density) { naturalWidthPx.toDp() }

    val hasReply = message.replyData != null

    val cardWidthDp: Dp = if (hasReply) maxWidth else naturalWidthDp

    val imageHeightDp: Dp = if (hasIntrinsic) {
        cardWidthDp / aspectRatio
    } else {
        with(density) { naturalHeightPx.toDp() }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAmount < -150f) onReply(message)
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
            },
        contentAlignment = Alignment.CenterEnd
    ) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = Modifier.animateContentSize(
                animationSpec = tween(200, easing = FastOutSlowInEasing)
            )
        ) {
            Card(
                modifier = Modifier
                    .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                    .width(cardWidthDp)
                    .clip(RoundedCornerShape(12.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(containerColor = LightGreen)
            ) {
                Column(
                    horizontalAlignment = Alignment.Start,
                    modifier = Modifier
                        .fillMaxWidth()
                        .combinedClickable(
                            onClick = {
                                setCurrentFullSizeImage(
                                    message.image,
                                    senderName,
                                    message.timestamp
                                )
                            },
                            onDoubleClick = {
                                onDoubleClick(message.reactions?.get(mineId) != null)
                            },
                            onLongClick = { onLongClick(false) }
                        )
                ) {

                    message.replyData?.let { reply ->
                        ReplyBlockContent(
                            reply = reply,
                            replyName = replyName,
                            onReplyMessageClick = onReplyMessageClick,
                        )
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(imageHeightDp)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        Image(
                            painter = painter,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(end = 7.dp, bottom = 7.dp)
                                .background(
                                    color = Color.Black.copy(alpha = 0.5f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = formattedTime,
                                    fontFamily = SfProText,
                                    fontWeight = FontWeight.Normal,
                                    fontSize = 11.sp,
                                    color = Color.White,
                                    letterSpacing = (-0.08).sp,
                                )
                                Spacer(Modifier.width(4.dp))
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

            ReactionsBlock(
                message = message,
                mineId = mineId,
                mineAvatar = mineAvatar,
                penpalAvatar = penpalAvatar,
                onReactionClick = onReactionClick,
                mineColors = Color(0xFF40C13B) to Green,
            )
        }
    }
}

@Composable
private fun ReplyBlockContent(
    reply: ReplyData,
    replyName: String,
    onReplyMessageClick: (String) -> Unit,
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 8.dp, bottom = 4.dp)
            .height(41.dp)
            .clip(shape = RoundedCornerShape(4.dp))
            .background(color = Color(0xFFFFEBD6))
            .clickable {
                onReplyMessageClick(reply.messageId)
            }
            .padding(end = 8.dp)
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(41.dp)
                .background(color = Color(0xFF42C23A))
        )
        Spacer(modifier = Modifier.width(7.dp))

        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (reply.type) {
                "sticker" -> {
                    Text(
                        text = replyName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color(0xFF42C23A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Стикер",
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                "text" -> {
                    Text(
                        text = replyName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color(0xFF42C23A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = reply.content,
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                "voice" -> {
                    Text(
                        text = replyName,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color(0xFF42C23A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "Голосовое сообщение",
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Normal,
                        fontSize = 15.sp,
                        letterSpacing = -(0.23).sp,
                        color = Color(0xFF42C23A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        ReplyImagePreview(content = reply.content)
                        Spacer(modifier = Modifier.width(5.dp))
                        Column(
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = replyName,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                letterSpacing = -(0.23).sp,
                                color = Color(0xFF42C23A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "Фотография",
                                fontFamily = SfProText,
                                fontWeight = FontWeight.Normal,
                                fontSize = 15.sp,
                                letterSpacing = -(0.23).sp,
                                color = Color(0xFF42C23A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun ReplyImagePreview(content: String?) {
    val isBase64 = remember(content) {
        !content.isNullOrBlank() && content.startsWith("data:image/jpeg;base64,")
    }

    var bitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember { mutableStateOf(true) }

    LaunchedEffect(content) {
        isLoading = true
        if (isBase64) {
            bitmap = withContext(Dispatchers.IO) {
                decodeBase64Image(content)
            }
        } else {
            bitmap = null
        }
        isLoading = false
    }

    Box(
        modifier = Modifier.size(36.dp)
    ) {
        if (isBase64) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap!!.asImageBitmap(),
                    contentDescription = "Превью изображения в ответе",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.LightGray)
                )
            } else {
                PlaceholderContent()
            }
        } else {
            AsyncImage(
                model = content,
                contentDescription = "Превью изображения в ответе",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                placeholder = painterResource(R.drawable.ic_avatar),
                error = painterResource(R.drawable.ic_avatar),
            )
        }
    }
}

@Composable
fun ImageCollage(
    message: Message.Image,
    onReply: (Message.Image) -> Unit,
    replyName: String,
    onReplyMessageClick: (String) -> Unit,
    onDoubleClick: (Boolean) -> Unit,
    onLongClick: (Boolean) -> Unit,
    onReactionClick: () -> Unit,
    mineId: String,
    mineAvatar: String,
    penpalAvatar: String,
    senderName: String,
    setCurrentFullSizeImage: (String?, String?, Long?) -> Unit,
    isMine: Boolean,
) {

    val spacing = 1.dp

    val images = message.images

    val containerAspectRatio = when (images?.size) {
        2 -> 1.5f    // 2 фото в ряд — шире
        3 -> 1f         // треугольник — квадрат
        4 -> 1f         // 2x2 — квадрат
        5 -> 1f         // 2+3 — квадрат
        else -> 1f
    }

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

    val configuration = LocalConfiguration.current
    val screenWidthDp = configuration.screenWidthDp.dp
    val maxWidth = (screenWidthDp * 0.7f).coerceAtMost(280.dp)
    val maxHeight = 360.dp

    val density = LocalDensity.current

    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(LocalContext.current)
            .data(message.images?.first())
            .crossfade(true)
            .build()
    )

    val intrinsic = painter.intrinsicSize
    val hasIntrinsic = intrinsic.isSpecified &&
            !intrinsic.isUnspecified &&
            intrinsic.width > 0f &&
            intrinsic.height > 0f

    val (naturalWidthPx, naturalHeightPx) = remember(intrinsic, maxWidth, maxHeight, density) {
        if (hasIntrinsic) {
            val maxW = with(density) { maxWidth.toPx() }
            val maxH = with(density) { maxHeight.toPx() }

            var w = intrinsic.width
            var h = intrinsic.height

            if (w > maxW) {
                h *= maxW / w
                w = maxW
            }
            if (h > maxH) {
                w *= maxH / h
                h = maxH
            }
            w to h
        } else {
            val w = with(density) { maxWidth.toPx() }
            val h = w * 0.75f
            w to h
        }
    }


    val naturalWidthDp = with(density) { naturalWidthPx.toDp() }
    val naturalHeightDp = with(density) { naturalHeightPx.toDp() }

    LaunchedEffect(message.replyData) {
        Log.d("Reply", message.replyData.toString())
    }

    val hasCaption = !message.caption.isNullOrBlank()


    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (dragAmount < -150f) {
                            onReply(message)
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
            },
        contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
    ) {

        val cardWidth = if (message.images?.size == 1) naturalWidthDp else maxWidth

        Column(
            horizontalAlignment = if (isMine) Alignment.End else Alignment.Start,
            modifier = Modifier
                .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                .animateContentSize(animationSpec = tween(200, easing = FastOutSlowInEasing))
        ) {
            Card(
                modifier = Modifier
                    .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                    .width(cardWidth)
                    .clip(RoundedCornerShape(12.dp)),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                colors = CardDefaults.cardColors(containerColor = if (isMine) LightGreen else Color.White)
            ) {
                Column(
                    horizontalAlignment = Alignment.End,
                    modifier = Modifier
                        .offset { IntOffset(animatedOffset.roundToInt(), 0) }
                        .animateContentSize(
                            animationSpec = tween(200, easing = FastOutSlowInEasing)
                        )
                ) {

                    Column(
                        horizontalAlignment = Alignment.Start,
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        message.replyData?.let { reply ->
                            if (isMine) {
                                ReplyBlockContent(
                                    reply = reply,
                                    replyName = replyName,
                                    onReplyMessageClick = onReplyMessageClick,
                                )
                            } else PenpalReplyBlockContent(
                                reply = reply,
                                replyName = replyName,
                                onReplyMessageClick = onReplyMessageClick,
                            )
                        }
                        when (message.images?.size) {
                            1 -> {
                                Box(
                                    modifier = Modifier
                                        .width(naturalWidthDp)
                                        .height(naturalHeightDp)
                                        .clip(
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                setCurrentFullSizeImage(
                                                    message.image,
                                                    senderName,
                                                    message.timestamp
                                                )
                                            },
                                            onDoubleClick = {
                                                onDoubleClick(
                                                    message.reactions?.get(mineId) != null
                                                )
                                            },
                                            onLongClick = {
                                                onLongClick(false)
                                            }
                                        )
                                ) {
                                    Image(
                                        painter = painter,
                                        contentDescription = null,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isMine) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 7.dp, bottom = 7.dp)
                                                .background(
                                                    color = Color.Black.copy(alpha = 0.5f),
                                                )
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.End,
                                            ) {
                                                Text(
                                                    text = formattedTime,
                                                    fontFamily = SfProText,
                                                    fontWeight = FontWeight.Normal,
                                                    fontSize = 11.sp,
                                                    color = Color.White,
                                                    letterSpacing = (-0.08).sp,
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                if (message.status == "read") {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_read_status),
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_sent_status),
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 7.dp, bottom = 7.dp)
                                                .background(
                                                    color = Color.Black.copy(alpha = 0.5f),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = formattedTime,
                                                fontFamily = SfProText,
                                                fontWeight = FontWeight.Normal,
                                                fontSize = 11.sp,
                                                color = Color.White,
                                                letterSpacing = (-0.08).sp
                                            )
                                        }
                                    }
                                }
                            }

                            else -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(1f)
                                        .aspectRatio(containerAspectRatio)

                                ) {
                                    when (message.images?.size) {
                                        2 -> {
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.spacedBy(
                                                    spacing
                                                )
                                            ) {
                                                CollageImage(
                                                    url = images[0],
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight(),
                                                    onImageClick = {
                                                        setCurrentFullSizeImage(
                                                            images[0],
                                                            senderName,
                                                            message.timestamp
                                                        )
                                                    },
                                                    onDoubleClick = {
                                                        Log.d("Image", "double click")
                                                        onDoubleClick(
                                                            message.reactions?.get(mineId) != null
                                                        )
                                                    },
                                                    onLongClick = {
                                                        Log.d("Image", "long click")
                                                        onLongClick(false)
                                                    },
                                                )
                                                CollageImage(
                                                    url = images[1],
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight(),
                                                    onImageClick = {
                                                        setCurrentFullSizeImage(
                                                            images[1],
                                                            senderName,
                                                            message.timestamp
                                                        )
                                                    },
                                                    onDoubleClick = {
                                                        Log.d("Image", "double click")
                                                        onDoubleClick(
                                                            message.reactions?.get(mineId) != null
                                                        )
                                                    },
                                                    onLongClick = {
                                                        Log.d("Image", "long click")
                                                        onLongClick(false)
                                                    },
                                                )
                                            }
                                        }

                                        3 -> {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize(),
                                                horizontalArrangement = Arrangement.spacedBy(
                                                    spacing
                                                )
                                            ) {
                                                CollageImage(
                                                    url = images[0],
                                                    modifier = Modifier
                                                        .weight(1.5f)
                                                        .fillMaxHeight(),
                                                    onImageClick = {
                                                        setCurrentFullSizeImage(
                                                            images[0],
                                                            senderName,
                                                            message.timestamp
                                                        )
                                                    },
                                                    onDoubleClick = {
                                                        Log.d("Image", "double click")
                                                        onDoubleClick(
                                                            message.reactions?.get(mineId) != null
                                                        )
                                                    },
                                                    onLongClick = {
                                                        Log.d("Image", "long click")
                                                        onLongClick(false)
                                                    },
                                                )
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxHeight(),
                                                    verticalArrangement = Arrangement.spacedBy(
                                                        spacing
                                                    )
                                                ) {
                                                    CollageImage(
                                                        url = images[1],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[1],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                    CollageImage(
                                                        url = images[2],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[2],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                }
                                            }
                                        }

                                        4 -> {
                                            Column(
                                                modifier = Modifier.fillMaxSize(),
                                                verticalArrangement = Arrangement.spacedBy(
                                                    spacing
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(
                                                        spacing
                                                    )
                                                ) {
                                                    CollageImage(
                                                        url = images[0],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[0],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                    CollageImage(
                                                        url = images[1],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[1],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                }
                                                Row(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(
                                                        spacing
                                                    )
                                                ) {
                                                    CollageImage(
                                                        url = images[2],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[2],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                    CollageImage(
                                                        url = images[3],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[3],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                }
                                            }
                                        }

                                        5 -> {
                                            Column(
                                                verticalArrangement = Arrangement.spacedBy(
                                                    spacing
                                                )
                                            ) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(
                                                        spacing
                                                    )
                                                ) {
                                                    CollageImage(
                                                        url = images[0],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[0],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                    CollageImage(
                                                        url = images[1],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[1],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                }
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(
                                                        spacing
                                                    )
                                                ) {
                                                    CollageImage(
                                                        url = images[2],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[2],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                    CollageImage(
                                                        url = images[3],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[3],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                    CollageImage(
                                                        url = images[4],
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .fillMaxHeight(),
                                                        onImageClick = {
                                                            setCurrentFullSizeImage(
                                                                images[4],
                                                                senderName,
                                                                message.timestamp
                                                            )
                                                        },
                                                        onDoubleClick = {
                                                            Log.d("Image", "double click")
                                                            onDoubleClick(
                                                                message.reactions?.get(mineId) != null
                                                            )
                                                        },
                                                        onLongClick = {
                                                            Log.d("Image", "long click")
                                                            onLongClick(false)
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (isMine) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 7.dp, bottom = 7.dp)
                                                .background(
                                                    color = Color.Black.copy(alpha = 0.5f),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.End,
                                            ) {
                                                Text(
                                                    text = formattedTime,
                                                    fontFamily = SfProText,
                                                    fontWeight = FontWeight.Normal,
                                                    fontSize = 11.sp,
                                                    color = Color.White,
                                                    letterSpacing = (-0.08).sp,
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                if (message.status == "read") {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_read_status),
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        painter = painterResource(R.drawable.ic_sent_status),
                                                        contentDescription = null,
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(end = 7.dp, bottom = 7.dp)
                                                .background(
                                                    color = Color.Black.copy(alpha = 0.5f),
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .padding(horizontal = 8.dp, vertical = 3.dp)
                                        ) {
                                            Text(
                                                text = formattedTime,
                                                fontFamily = SfProText,
                                                fontWeight = FontWeight.Normal,
                                                fontSize = 11.sp,
                                                color = Color.White,
                                                letterSpacing = (-0.08).sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val hasReaction = remember(message.reactions, mineId) {
                message.reactions?.get(mineId) != null ||
                        (message.reactions?.values?.any { it != null } == true)
            }

            AnimatedVisibility(
                visible = hasReaction,
                enter = expandVertically(animationSpec = tween(200, easing = FastOutSlowInEasing)) +
                        fadeIn(tween(200)),
                exit = shrinkVertically(animationSpec = tween(180, easing = FastOutLinearInEasing)) +
                        fadeOut(tween(180)),
            ) {
                Spacer(modifier = Modifier.height(5.dp))
            }
            ReactionsBlock(
                message = message,
                mineId = mineId,
                mineAvatar = mineAvatar,
                penpalAvatar = penpalAvatar,
                onReactionClick = onReactionClick,
                mineColors = Color(0xFF40C13B) to Green,
            )
        }
    }
}

@Composable
private fun CollageImage(
    url: String,
    modifier: Modifier,
    onImageClick: () -> Unit,
    onDoubleClick: () -> Unit,
    onLongClick: () -> Unit,
) {

    var imageAspect by remember { mutableFloatStateOf(1f) }

    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .fillMaxSize()
            .combinedClickable(
                onClick = { onImageClick() },
                onDoubleClick = {
                    onDoubleClick()
                },
                onLongClick = {
                    onLongClick()
                }
            ),
        onSuccess = { state ->
            val drawable = state.result.drawable

            if (drawable is BitmapDrawable) {
                val width = drawable.bitmap.width
                val height = drawable.bitmap.height
                imageAspect = width.toFloat() / height.toFloat()
            }
        }

    )
}

@Composable
private fun ImageCaptionBlock(
    caption: String,
    formattedTime: String,
    isMine: Boolean,
    status: String,
    modifier: Modifier = Modifier
) {
    val timeColor = if (isMine) MineMessageTimeColor else Color.Gray

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text(
            text = caption,
            fontFamily = SfProText,
            fontSize = 16.sp,
            fontWeight = FontWeight.Normal,
            color = Color.Black,
            modifier = Modifier.padding(
                end = if (isMine) 62.dp else 44.dp,
                bottom = 2.dp
            )
        )

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.align(Alignment.BottomEnd)
        ) {
            Text(
                text = formattedTime,
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                fontFamily = SfProText,
                color = timeColor,
            )
            if (isMine) {
                Spacer(modifier = Modifier.width(4.dp))
                when (status) {
                    "read" -> Icon(
                        painter = painterResource(R.drawable.ic_read_status),
                        contentDescription = null,
                        tint = timeColor,
                    )
                    "sent" -> Icon(
                        painter = painterResource(R.drawable.ic_sent_status),
                        contentDescription = null,
                        tint = timeColor,
                        modifier = Modifier.size(14.dp)
                    )
                    "error" -> Icon(
                        painter = painterResource(R.drawable.ic_warming_sign),
                        contentDescription = null,
                        tint = Red,
                        modifier = Modifier.size(11.dp)
                    )
                    else -> Icon(
                        painter = painterResource(R.drawable.ic_sending),
                        contentDescription = null,
                        tint = timeColor,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}
