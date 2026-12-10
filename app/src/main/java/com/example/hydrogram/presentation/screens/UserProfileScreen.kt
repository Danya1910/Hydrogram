package com.example.hydrogram.presentation.screens

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil.ImageLoader
import coil.compose.AsyncImage
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.Message
import com.example.hydrogram.domain.model.User
import com.example.hydrogram.domain.model.UserPresence
import com.example.hydrogram.presentation.states.UserState
import com.example.hydrogram.presentation.util.GlassBackground
import com.example.hydrogram.presentation.util.GlassBorder
import com.example.hydrogram.presentation.util.SharedPhotoItem
import com.example.hydrogram.presentation.util.UserInfoRowItem
import com.example.hydrogram.presentation.util.formatLastSeen
import com.example.hydrogram.presentation.util.formatMessageDate
import com.example.hydrogram.presentation.util.formatPhoneNumber
import com.example.hydrogram.presentation.viewModel.UserViewModel
import com.example.hydrogram.presentation.widgets.SeparatorLine
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.Gray
import com.example.hydrogram.ui.theme.LightBlack
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.SfProText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.internal.concurrent.formatDuration
import kotlin.math.roundToInt

@Composable
fun UserProfileScreen(
    userViewModel: UserViewModel,
    navController: NavController,
    userId: String,
) {
    Scaffold { paddingValues ->
        Content(
            userViewModel = userViewModel,
            navController = navController,
            userId = userId,
            paddingValues = paddingValues,
        )
    }
}

@Composable
private fun Content(
    userViewModel: UserViewModel,
    navController: NavController,
    userId: String,
    paddingValues: PaddingValues,
) {
    val userData by userViewModel.userState.collectAsStateWithLifecycle()
    val presenceState by userViewModel.opponentPresenceState.collectAsStateWithLifecycle()
    val currentUserMedia by userViewModel.sharedMediaState.collectAsStateWithLifecycle()

    LaunchedEffect(userId) {
        userViewModel.setTargetUserId(uid = userId)
    }

    // Состояние выбранной вкладки ("Media" или "Voice")
    var selectedTab by remember { mutableStateOf("Media") }

    val scrollState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val overScrollAnim = remember { Animatable(0f) }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val items = if (userData is UserState.Success) {
        val user = (userData as UserState.Success).user
        listOfNotNull(
            UserInfoRowItem("мобильный", formatPhoneNumber(user?.phone ?: ""), Blue, {}),
            if (!user?.userName.isNullOrEmpty()) {
                UserInfoRowItem("имя пользователя", "@${user?.userName}", Blue, {})
            } else {
                null
            },
            if (!user?.birthdayDate.isNullOrEmpty()) {
                UserInfoRowItem("день рождения", user?.birthdayDate ?: "", LightBlack, {})
            } else {
                null
            },
            if (!user?.aboutUser.isNullOrEmpty()) {
                UserInfoRowItem("о себе", user?.aboutUser ?: "", LightBlack, {})
            } else {
                null
            },
        )
    } else {
        emptyList()
    }

    val actionRowTotalHeight = 76.dp
    val menuHeight = if (items.isEmpty()) 0.dp else (items.size * 68 + 16).dp
    val baseHatHeight = 56.dp + 104.dp + 12.dp + 56.dp + actionRowTotalHeight + menuHeight

    val expandedHatHeight = screenWidth + 8.dp + menuHeight
    val maxStretchPx = with(density) { (screenWidth - 104.dp).toPx().coerceAtLeast(300f) }

    val baseHatHeightPx = with(density) { baseHatHeight.toPx() }
    val expandedHatHeightPx = with(density) { expandedHatHeight.toPx() }
    val collapseThresholdPx = baseHatHeightPx.coerceAtLeast(1f)

    val nestedScrollConnection = remember(collapseThresholdPx, maxStretchPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val atTop = scrollState.firstVisibleItemIndex == 0 &&
                        scrollState.firstVisibleItemScrollOffset == 0

                if (!atTop && overScrollAnim.value > 0f) {
                    coroutineScope.launch {
                        overScrollAnim.snapTo(0f)
                    }
                }

                if (atTop && available.y > 0f) {
                    coroutineScope.launch {
                        val newValue = (overScrollAnim.value + available.y * 0.65f).coerceIn(0f, maxStretchPx)
                        overScrollAnim.snapTo(newValue)
                    }
                    return Offset(0f, available.y)
                }

                if (overScrollAnim.value > 0f && available.y < 0f) {
                    coroutineScope.launch {
                        val newValue = (overScrollAnim.value + available.y).coerceAtLeast(0f)
                        overScrollAnim.snapTo(newValue)
                    }
                    return Offset(0f, available.y)
                }

                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                if (overScrollAnim.value > 0f) {
                    if (overScrollAnim.value > maxStretchPx * 0.35f) {
                        overScrollAnim.animateTo(
                            maxStretchPx,
                            spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow)
                        )
                    } else {
                        overScrollAnim.animateTo(
                            0f,
                            spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMediumLow)
                        )
                    }
                    return Velocity.Zero
                }

                val currentOffset = scrollState.firstVisibleItemScrollOffset.toFloat()
                val currentIndex = scrollState.firstVisibleItemIndex

                if (currentIndex == 0 && currentOffset > 0f && currentOffset < collapseThresholdPx) {
                    if (currentOffset < collapseThresholdPx * 0.5f) {
                        scrollState.animateScrollToItem(0, 0)
                    } else {
                        scrollState.animateScrollToItem(0, collapseThresholdPx.roundToInt())
                    }
                }
                return Velocity.Zero
            }
        }
    }
    val scrollOffsetPx by remember(collapseThresholdPx) {
        derivedStateOf {
            if (scrollState.firstVisibleItemIndex == 0) {
                scrollState.firstVisibleItemScrollOffset.toFloat().coerceIn(0f, collapseThresholdPx)
            } else {
                collapseThresholdPx
            }
        }
    }
    val collapseFraction by remember(collapseThresholdPx) {
        derivedStateOf {
            (scrollOffsetPx / collapseThresholdPx).coerceIn(0f, 1f)
        }
    }
    val overScrollPx by remember { derivedStateOf { overScrollAnim.value } }
    val stretchProgress by remember(maxStretchPx) {
        derivedStateOf { (overScrollPx / maxStretchPx).coerceIn(0f, 1f) }
    }
    val currentHatHeightPx = baseHatHeightPx + (expandedHatHeightPx - baseHatHeightPx) * stretchProgress
    val currentHatHeightDp = with(density) { currentHatHeightPx.toDp() }
    val audioVideoMessages = remember(currentUserMedia.voices) {
        currentUserMedia.voices.filter { it is Message.Voice || it is Message.CircleVideo }
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LightGrayBackground)
            .padding(paddingValues)
            .nestedScroll(nestedScrollConnection)
    ) {
        val currentUser = when (val state = userData) {
            is UserState.Loading -> User(name = "Loading...")
            is UserState.Error -> User(name = "Error...")
            is UserState.Success -> state.user
        }
// 1. Шапка профиля
        UserInfoHat(
            user = currentUser,
            presenceState = presenceState,
            collapseFraction = collapseFraction,
            stretchProgress = stretchProgress,
            modifier = Modifier.zIndex(1f),
            items = items.toTypedArray()
        )
// 2. Общий список с ChatDataRow и выбранным контентом (фотки или голосовые)
        LazyColumn(
            state = scrollState,
            modifier = Modifier
                .fillMaxSize()
                .zIndex(2f)
        ) {
            item(key = "header_spacer") {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(currentHatHeightDp)
                )
            }
            item(key = "chat_data_row") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(LightGrayBackground)
                        .padding(vertical = 8.dp)
                ) {
                    ChatDataRow(
                        selectedTab = selectedTab,
                        onTabSelected = { newTab -> selectedTab = newTab }
                    )
                }
            }
            if (selectedTab == "Media") {
                item(key = "media_grid") {
                    MediaList(
                        onImageClick = {},
                        images = currentUserMedia.photos.toTypedArray()
                    )
                }
            } else if (selectedTab == "Voice") {
                items(
                    items = audioVideoMessages,
                    key = { it.messageId }
                ) { message ->
                    VoiceMessageItem(
                        message = message,
                        onVoiceClick = {},
                        isPlaying = false,
                    )
                }
            }
            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(300.dp))
            }
        }
// 3. Кнопки TopBar поверх всего
        TopBarButtons(
            isExpanded = stretchProgress > 0.1f,
            onBackClick = {
                if (stretchProgress > 0.1f) {
                    coroutineScope.launch {
                        overScrollAnim.animateTo(
                            0f,
                            spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium)
                        )
                    }
                } else {
                    navController.popBackStack()
                }
            },
            onEditClick = {},
            modifier = Modifier
                .align(Alignment.TopCenter)
                .zIndex(3f)
        )
    }
}
@Composable
private fun TopBarButtons(
    isExpanded: Boolean,
    onBackClick: () -> Unit,
    onEditClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        GlassButton(
            icon = R.drawable.ic_arrow_left,
            onClick = onBackClick
        )
        Spacer(modifier = Modifier.weight(1f))
        if (!isExpanded) {
            GlassButton(text = "Edit", onClick = onEditClick)
        }
    }
}
@Composable
private fun UserInfoHat(
    user: User?,
    presenceState: UserPresence,
    collapseFraction: Float,
    stretchProgress: Float,
    modifier: Modifier = Modifier,
    vararg items: UserInfoRowItem
) {
    val configuration = LocalConfiguration.current
    val density = LocalDensity.current
    val screenWidth = configuration.screenWidthDp.dp
    val targetScale = screenWidth.value / 104f
    val cornerRadius = 52f * (1f - stretchProgress)
    var nameWidthPx by remember { mutableFloatStateOf(0f) }
    var presenceWidthPx by remember { mutableFloatStateOf(0f) }
    val now by produceState(
        initialValue = System.currentTimeMillis(),
        presenceState.isOnline,
        presenceState.lastSeen,
        user,
    ) {
        if (presenceState.isOnline) return@produceState
        while (true) {
            value = System.currentTimeMillis()
            delay(30_000)
        }
    }
    val presenceText = remember(presenceState.lastSeen, now) {
        when {
            user == null -> "был(а) недавно"
            presenceState.isOnline -> "онлайн"
            else -> formatLastSeen(lastSeenTimestamp = presenceState.lastSeen, now = now)
        }
    }
    val collapseOffset = -collapseFraction * 300f
    val collapseAlpha = (1f - collapseFraction * 1.8f).coerceIn(0f, 1f)
    val startNameY = 172.dp
    val endNameY = screenWidth - 68.dp
    val currentNameY = startNameY + (endNameY - startNameY) * stretchProgress
    val startMenuY = 304.dp
    val endMenuY = screenWidth + 8.dp
    val currentMenuY = startMenuY + (endMenuY - startMenuY) * stretchProgress
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(color = LightGrayBackground)
    ) {
// 1. Аватар
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp * (1f - stretchProgress))
                .graphicsLayer {
                    val collapse = collapseFraction * (1f - stretchProgress)
                    val collapseScale = 1f - collapse * 0.4f
                    val stretchScale = 1f + (targetScale - 1f) * stretchProgress
                    scaleX = collapseScale * stretchScale
                    scaleY = collapseScale * stretchScale
                    val expandedOffsetY = (screenWidth.toPx() - 104.dp.toPx()) / 2f
                    translationY = (collapse * -150f) + (stretchProgress * expandedOffsetY)
                    alpha = if (stretchProgress > 0f) 1f else collapseAlpha
                }
        ) {
            AsyncImage(
                model = user?.avatarUrl,
                contentDescription = null,
                placeholder = painterResource(R.drawable.ic_avatar),
                error = painterResource(R.drawable.ic_avatar),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(104.dp)
                    .clip(RoundedCornerShape(cornerRadius.dp)),
            )
            if (stretchProgress > 0.05f) {
                Box(
                    modifier = Modifier
                        .size(104.dp)
                        .clip(RoundedCornerShape(cornerRadius.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.55f * stretchProgress)
                                ),
                                startY = 45f
                            )
                        )
                )
            }
        }
// 2. Имя и Статус
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = currentNameY)
                .graphicsLayer {
                    translationY = collapseOffset
                    alpha = collapseAlpha
                }
        ) {
            val containerWidthPx = with(density) { (screenWidth - 32.dp).toPx() }
            Text(
                text = user?.name ?: "Unknown",
                fontFamily = SfProText,
                fontSize = 28.sp,
                color = lerp(LightBlack, Color.White, stretchProgress),
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.38.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                onTextLayout = { result ->
                    if (result.lineCount > 0) {
                        nameWidthPx = result.getLineRight(0) - result.getLineLeft(0)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        val leftShift = -((containerWidthPx - nameWidthPx) / 2f).coerceAtLeast(0f)
                        translationX = leftShift * stretchProgress
                    }
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = presenceText,
                fontFamily = SfProText,
                fontSize = 15.sp,
                color = lerp(Color.Gray, Color.White.copy(alpha = 0.85f), stretchProgress),
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.25).sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                onTextLayout = { result ->
                    if (result.lineCount > 0) {
                        presenceWidthPx = result.getLineRight(0) - result.getLineLeft(0)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        val leftShift = -((containerWidthPx - presenceWidthPx) / 2f).coerceAtLeast(0f)
                        translationX = leftShift * stretchProgress
                    }
            )
        }
// 3. ActionRow
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 228.dp, start = 16.dp, end = 16.dp, bottom = 8.dp)
                .graphicsLayer {
                    translationY = collapseOffset + (stretchProgress * 40f)
                    alpha = (collapseAlpha * (1f - stretchProgress * 2.5f)).coerceIn(0f, 1f)
                },
            contentAlignment = Alignment.Center
        ) {
            ActionRow()
        }
// 4. Info (MenuRow)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = currentMenuY)
                .graphicsLayer {
                    translationY = collapseOffset
                    alpha = collapseAlpha
                }
        ) {
            MenuRow(items = items)
        }
    }
}
@Composable
private fun GlassButton(
    icon: Int? = null,
    text: String? = null,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(44.dp)
            .widthIn(min = 44.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                clip = true,
                ambientColor = Color.Black.copy(alpha = 0.9f)
            )
            .clip(shape = CircleShape)
            .background(brush = GlassBackground, shape = CircleShape)
            .border(width = 1.dp, shape = CircleShape, brush = GlassBorder)
            .clickable { onClick() }
            .padding(horizontal = 10.dp)
    ) {
        if (text != null) {
            Text(
                text = text,
                fontFamily = SfProText,
                color = Color.Black,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium
            )
        }
        if (icon != null) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = Color.Black
            )
        }
    }
}
@Composable
private fun MenuRow(vararg items: UserInfoRowItem) {
    if (items.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp, horizontal = 16.dp)
            .clip(shape = RoundedCornerShape(26.dp))
            .background(color = Color.White)
    ) {
        items.forEachIndexed { index, item ->
            MenuRowItem(item = item)
            if (index != items.size - 1) {
                SeparatorLine(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                )
            }
        }
    }
}
@Composable
private fun MenuRowItem(item: UserInfoRowItem) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .height(68.dp)
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = item.title,
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            color = LightBlack,
            letterSpacing = (-0.23).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = item.text,
            fontFamily = SfProText,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            color = item.textColor,
            letterSpacing = (-0.43).sp
        )
    }
}
@Composable
private fun ActionRow() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        ActionRowItem(R.drawable.ic_phone, "звонок", {}, Modifier.weight(1f))
        ActionRowItem(R.drawable.ic_camera, "видео", {}, Modifier.weight(1f))
        ActionRowItem(R.drawable.ic_bell, "звук", {}, Modifier.weight(1f))
        ActionRowItem(R.drawable.ic_search_action_row, "поиск", {}, Modifier.weight(1f))
        ActionRowItem(R.drawable.ic_ellipsis, "ещё", {}, Modifier.weight(1f))
    }
}
@Composable
private fun ActionRowItem(icon: Int, title: String, onClick: () -> Unit, modifier: Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .height(60.dp)
            .shadow(
                elevation = 12.dp,
                shape = CircleShape,
                clip = false,
                ambientColor = Color.Black.copy(alpha = 0.9f),
                spotColor = Color.Black.copy(alpha = 0.2f)
            )
            .clip(shape = RoundedCornerShape(24.dp))
            .background(color = Color.White)
            .clickable { onClick() }
    ) {
        Column(
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 10.dp)
        ) {
            Icon(painterResource(icon), null, tint = Blue)
            Spacer(Modifier.height(5.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                fontFamily = SfProText,
                color = Blue
            )
        }
    }
}
@Composable
private fun ChatDataRow(
    selectedTab: String,
    onTabSelected: (String) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(41.dp)
            .padding(horizontal = 16.dp)
            .clip(shape = CircleShape)
            .background(brush = GlassBackground, shape = CircleShape)
            .border(width = 1.dp, brush = GlassBorder, shape = CircleShape)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 2.dp),
    ) {
        ChatDataItem(
            text = "Media",
            isSelected = selectedTab == "Media",
            onClick = { onTabSelected("Media") }
        )
        ChatDataItem(
            text = "Voice",
            isSelected = selectedTab == "Voice",
            onClick = { onTabSelected("Voice") }
        )
        ChatDataItem(
            text = "Posts",
            isSelected = selectedTab == "Posts",
            onClick = { onTabSelected("Posts") }
        )
        ChatDataItem(
            text = "Gifts",
            isSelected = selectedTab == "Gifts",
            onClick = { onTabSelected("Gifts") }
        )
        ChatDataItem(
            text = "Files",
            isSelected = selectedTab == "Files",
            onClick = { onTabSelected("Files") }
        )
        ChatDataItem(
            text = "Music",
            isSelected = selectedTab == "Music",
            onClick = { onTabSelected("Music") }
        )
    }
}
@Composable
private fun ChatDataItem(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(35.dp)
            .clip(shape = CircleShape)
            .background(color = if (isSelected) LightGrayBackground else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 19.dp)
    ) {
        Text(
            text = text,
            fontFamily = SfProText,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            color = LightBlack,
            letterSpacing = (-0.08).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
@Composable
private fun MediaList(onImageClick: (String) -> Unit, vararg images: SharedPhotoItem) {
    if (images.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(color = LightGrayBackground),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        images.toList().chunked(3).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                rowItems.forEach { photoItem ->
                    MediaListItem(
                        photoUrl = photoItem.imageUrl,
                        onClick = { onImageClick(photoItem.messageId) },
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(3 - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}
@Composable
private fun MediaListItem(photoUrl: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    AsyncImage(
        model = photoUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .aspectRatio(1f)
            .clickable { onClick() }
    )
}
@Composable
private fun VoiceMessageItem(
    message: Message,
    onVoiceClick: () -> Unit,
    isPlaying: Boolean,
) {
    val date = formatMessageDate(
        timestamp = message.timestamp
    )
    val voiceDuration = if (message is Message.Voice) {
            message.durationSeconds?.times(1000L)
    } else {
            (message as Message.CircleVideo).durationSeconds?.times(1000L)
    }


    val minutes = (voiceDuration?.div(1000))?.div(60)
    val seconds = (voiceDuration?.div(1000))?.rem(60)

    val duration = String.format(
        LocalLocale.current.platformLocale,
        "%02d:%02d",
        minutes,
        seconds
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .background(color = LightGrayBackground)
            .clickable { onVoiceClick() }
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(shape = CircleShape)
                .background(color = Blue)
        ) {
            if (message is Message.CircleVideo) {
                var thumbnail by remember(message.videoUrl) { mutableStateOf<Bitmap?>(null) }

                LaunchedEffect(message.videoUrl) {
                    withContext(Dispatchers.IO) {
                        val retriever = MediaMetadataRetriever()
                        try {
                            // Если это ссылка из интернета, передаем пустую карту заголовков
                            retriever.setDataSource(message.videoUrl, HashMap())
                            // Получаем кадр на 0-й микросекунде
                            thumbnail = retriever.getFrameAtTime(0, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        } finally {
                            retriever.release()
                        }
                    }
                }
                if (thumbnail != null) {
                    Image(
                        bitmap = thumbnail!!.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                    )
                } else {
                    // Заглушка, пока кадр грузится
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.Gray)
                    )
                }
            }
            AnimatedContent(
                targetState = isPlaying,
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
                    tint = Color.White,
                    modifier = Modifier
                        .padding(start = if (isPlaying) 0.dp else 3.dp),
                )
            }
        }
        Spacer(modifier = Modifier.width(15.dp))
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxHeight()
        ) {
            Text(
                text = "Голосовое сообщение",
                fontWeight = FontWeight.Medium,
                fontSize = 17.sp,
                fontFamily = SfProText,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$duration · $date",
                fontWeight = FontWeight.Normal,
                fontFamily = SfProText,
                fontSize = 15.sp,
                color = Gray,
                modifier = Modifier.basicMarquee()
            )
        }
    }
}