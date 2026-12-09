package com.example.hydrogram.presentation.screens

import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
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
import com.example.hydrogram.presentation.util.formatPhoneNumber
import com.example.hydrogram.presentation.viewModel.UserViewModel
import com.example.hydrogram.presentation.widgets.SeparatorLine
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.LightBlack
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.SfProText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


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

    LaunchedEffect(currentUserMedia) {
        Log.d("Media", currentUserMedia.toString())
    }

    val scrollState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val overScrollAnim = remember {
        Animatable(0f)
    }

    val overScrollY = overScrollAnim.value

    var isDragging by remember {
        mutableStateOf(false)
    }

    val nestedScrollConnection = remember {
        object : NestedScrollConnection {

            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {

                val atTop =
                    scrollState.firstVisibleItemIndex == 0 &&
                            scrollState.firstVisibleItemScrollOffset == 0
                if (atTop && available.y > 0f) {

                    isDragging = true

                    coroutineScope.launch {

                        val newValue =
                            (overScrollAnim.value + available.y * 0.45f)
                                .coerceIn(0f, 400f)

                        overScrollAnim.snapTo(newValue)
                    }

                    return Offset(
                        x = 0f,
                        y = available.y,
                    )
                }


                if (overScrollAnim.value > 0f && available.y < 0f) {

                    isDragging = true

                    coroutineScope.launch {

                        val newValue =
                            (overScrollAnim.value + available.y)
                                .coerceAtLeast(0f)

                        overScrollAnim.snapTo(newValue)
                    }

                    return Offset(
                        x = 0f,
                        y = available.y,
                    )
                }

                return Offset.Zero
            }

            override suspend fun onPostFling(
                consumed: Velocity,
                available: Velocity,
            ): Velocity {

                if (!isDragging) {
                    return super.onPostFling(
                        consumed,
                        available
                    )
                }

                isDragging = false

                if (overScrollAnim.value > 120f) {

                    overScrollAnim.animateTo(
                        targetValue = 400f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow,
                        ),
                    )

                } else {

                    overScrollAnim.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                }

                return super.onPostFling(
                    consumed,
                    available
                )
            }
        }
    }

    val collapseFraction by remember {
        derivedStateOf {

            if (scrollState.firstVisibleItemIndex == 0) {

                (
                        scrollState.firstVisibleItemScrollOffset
                            .toFloat() / 240f
                        )
                    .coerceIn(0f, 1f)

            } else {
                1f
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(paddingValues)
            .nestedScroll(nestedScrollConnection)
    ) {

        when (val state = userData) {

            is UserState.Loading -> {

                UserInfoHat(
                    user = User(
                        name = "Loading...",
                    ),
                    navController = navController,
                    presenceState = presenceState,
                    collapseFraction = collapseFraction,
                    overScrollY = overScrollY,
                    onCloseExpanded = {
                        coroutineScope.launch {
                            overScrollAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                        }
                    },
                )
            }

            is UserState.Error -> {

                UserInfoHat(
                    user = User(
                        name = "Error...",
                    ),
                    navController = navController,
                    presenceState = presenceState,
                    collapseFraction = collapseFraction,
                    overScrollY = overScrollY,
                    onCloseExpanded = {
                        coroutineScope.launch {
                            overScrollAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                        }
                    },
                )
            }

            is UserState.Success -> {

                val user = state.user

                val aboutUser = user?.aboutUser
                val birthday = user?.birthdayDate
                val userName = user?.userName

                val items = listOfNotNull(

                    UserInfoRowItem(
                        title = "мобильный",
                        text = formatPhoneNumber(
                            rawInput = user?.phone ?: ""
                        ),
                        textColor = Blue,
                        onClick = {},
                    ),

                    if (!userName.isNullOrEmpty()) {

                        UserInfoRowItem(
                            title = "имя пользователя",
                            text = "@$userName",
                            textColor = Blue,
                            onClick = {},
                        )

                    } else {
                        null
                    },

                    if (!birthday.isNullOrEmpty()) {

                        UserInfoRowItem(
                            title = "день рождения",
                            text = birthday,
                            textColor = LightBlack,
                            onClick = {},
                        )

                    } else {
                        null
                    },

                    if (!aboutUser.isNullOrEmpty()) {

                        UserInfoRowItem(
                            title = "о себе",
                            text = aboutUser,
                            textColor = LightBlack,
                            onClick = {},
                        )

                    } else {
                        null
                    },
                )

                Log.d(
                    "UserProfileScreen",
                    "данные пользователя: $user"
                )

                val density = LocalDensity.current
                val overScrollDp = remember(overScrollY) {
                    with(density) { (overScrollY * 0.40f).toDp() }
                }
                val baseHatHeight = 318.dp

                LazyColumn(
                    state = scrollState,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            color = LightGrayBackground
                        )
                ) {

                    item {
                        Spacer(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(baseHatHeight + overScrollDp)
                                .background(
                                    color = LightGrayBackground
                                )
                        )
                    }


                    item {
                        MenuRow(items = items)
                    }

                    item {

                        Spacer(
                            modifier = Modifier.height(16.dp)
                        )

                        ChatDataRow()
                    }

                    item {

                        Spacer(
                            modifier = Modifier.height(40.dp)
                        )
                    }
                }
                UserInfoHat(
                    user = user,
                    navController = navController,
                    presenceState = presenceState,
                    collapseFraction = collapseFraction,
                    overScrollY = overScrollY,
                    onCloseExpanded = {

                        coroutineScope.launch {

                            overScrollAnim.animateTo(
                                targetValue = 0f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessMedium,
                                ),
                            )
                        }
                    },
                )

            }
        }
    }
}


@Composable
private fun UserInfoHat(
    user: User?,
    navController: NavController,
    presenceState: UserPresence,
    collapseFraction: Float,
    overScrollY: Float,
    onCloseExpanded: () -> Unit,
) {

    val density = LocalDensity.current


    val stretchProgress =
        (overScrollY / 400f)
            .coerceIn(0f, 1f)


    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.dp

    val targetScale =
        screenWidth.value / 104f

    val avatarScale =
        1f + (targetScale - 1f) * stretchProgress


    val avatarTranslationY =
        overScrollY * 0.35f


    val cornerRadius =
        52f * (1f - stretchProgress)


    val contentAlpha =
        (
                1f - stretchProgress * 2.2f
                ).coerceIn(0f, 1f)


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

    Log.d(
        "LastSeen",
        "screen=X, lastSeen=${presenceState.lastSeen}, now=${System.currentTimeMillis()}"
    )

    Log.d(
        "LastSeen",
        "BEFORE format: presenceState.lastSeen=${presenceState.lastSeen}, isOnline=${presenceState.isOnline}"
    )
    val presenceText = remember(
        presenceState.lastSeen,
        now,
    ) {
        when {
            user == null -> "был(а) недавно"
            presenceState.isOnline -> "онлайн"
            else -> formatLastSeen(
                lastSeenTimestamp = presenceState.lastSeen,
                now = now,
            )
        }
    }
    Log.d("LastSeen", "AFTER format: '$presenceText'")

    val maxShiftPx = with(density) { 10.dp.toPx() }

    val bottomPaddingPx = (overScrollY * 0.05f)
        .coerceIn(0f, maxShiftPx)

    var textWidthPx by remember { mutableStateOf(0f) }
    var presenceTextWidthPx by remember { mutableStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = LightGrayBackground,
            )
    ) {


        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 56.dp)
                .graphicsLayer {

                    if (overScrollY == 0f) {


                        translationX =
                            collapseFraction * -100f

                        translationY =
                            collapseFraction * -10f

                        val collapseScale =
                            1f -
                                    collapseFraction * 0.2f

                        scaleX = collapseScale
                        scaleY = collapseScale

                    } else {


                        scaleX = avatarScale
                        scaleY = avatarScale

                        translationY =
                            avatarTranslationY
                    }
                }
        ) {

            val avatarModifier =
                Modifier
                    .size(104.dp)
                    .clip(
                        RoundedCornerShape(
                            cornerRadius.dp
                        )
                    )


            AsyncImage(
                model = user?.avatarUrl,
                contentDescription = null,
                placeholder = painterResource(
                    R.drawable.ic_avatar
                ),
                error = painterResource(
                    R.drawable.ic_avatar
                ),
                contentScale = ContentScale.Crop,
                modifier = avatarModifier,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 16.dp,
                    vertical = 8.dp
                )
        ) {

            GlassButton(
                icon = R.drawable.ic_arrow_left,
                onClick = {

                    if (overScrollY > 0f) {

                        onCloseExpanded()

                    } else {

                        navController.popBackStack()
                    }
                }
            )

            Spacer(
                modifier = Modifier.weight(1f)
            )

            GlassButton(
                text = "Edit",
                onClick = {}
            )
        }

        val configuration = LocalConfiguration.current
        val screenWidthPx = configuration.screenWidthDp * density.density

        Column(
            horizontalAlignment = Alignment.Start,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    if (overScrollY == 0f) {
                        translationY = collapseFraction * -145f
                    } else {
                        translationY = overScrollY
                    }
                }
        ) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .layout { measurable, constraints ->
                        val dynamicHeightDp =
                            (165f - (collapseFraction * 150f)).coerceAtLeast(15f).dp
                        val dynamicHeightPx = dynamicHeightDp.roundToPx()

                        val placeable = measurable.measure(
                            constraints.copy(
                                minHeight = dynamicHeightPx,
                                maxHeight = dynamicHeightPx
                            )
                        )
                        layout(placeable.width, placeable.height) {
                            placeable.placeRelative(0, 0)
                        }
                    }
            )
            Column(
                modifier = Modifier
                    .padding(
                        horizontal = 16.dp,
                    )
            ) {
                Text(
                    text = user?.name ?: "Unknown",
                    onTextLayout = { result ->
                        if (result.lineCount > 0) {
                            val lineLeft = result.getLineLeft(0)
                            val lineRight = result.getLineRight(0)
                            textWidthPx = lineRight - lineLeft
                        }
                    },
                    fontFamily = SfProText,
                    fontSize = (28 - (collapseFraction * 8f)).sp,
                    color = LightBlack,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.38.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            val containerWidthPx = size.width
                            val fullShift = -(containerWidthPx - textWidthPx) / 2f

                            if (overScrollY == 0f) {
                                translationX = collapseFraction * fullShift
                            } else {
                                translationX = stretchProgress * fullShift
                                translationY = -bottomPaddingPx
                            }
                        }
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = presenceText,
                    onTextLayout = { result ->
                        if (result.lineCount > 0) {
                            val lineLeft = result.getLineLeft(0)
                            val lineRight = result.getLineRight(0)
                            presenceTextWidthPx = lineRight - lineLeft
                        }
                    },
                    fontFamily = SfProText,
                    fontSize = (15 - (collapseFraction * 3f)).sp,
                    color = Color.Gray,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.25).sp,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 5.dp)
                        .graphicsLayer {
                            val containerWidthPx = size.width

                            val shiftName = -(containerWidthPx - textWidthPx) / 2f

                            val presenceCompensation = (presenceTextWidthPx - textWidthPx) / 2f

                            val fullShift = shiftName + presenceCompensation

                            if (overScrollY == 0f) {
                                translationX = collapseFraction * fullShift
                            } else {
                                translationX = stretchProgress * fullShift
                                translationY = -bottomPaddingPx - 2.dp.toPx()
                            }
                        }
                )

                Spacer(modifier = Modifier.height((16 - (collapseFraction * 16f)).dp))
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .graphicsLayer {
                        alpha = if (overScrollY == 0f) (1f - collapseFraction * 3f).coerceIn(
                            0f,
                            1f
                        ) else contentAlpha

                        if (overScrollY > 0f) {
                            translationY = overScrollY * 0.1f
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                ActionRow()
            }

            Spacer(modifier = Modifier.height(16.dp))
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
                ambientColor = Color.Black.copy(alpha = 0.9f),
            )
            .clip(
                shape = CircleShape
            )
            .background(
                brush = GlassBackground,
                shape = CircleShape
            )
            .border(
                width = 1.dp,
                shape = CircleShape,
                brush = GlassBorder,
            )
            .clickable {
                onClick()
            }
            .padding(horizontal = 10.dp)
    ) {
        if (text != null) {
            Text(
                text = text,
                fontFamily = SfProText,
                color = Color.Black,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
            )
        }
        if (icon != null) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = Color.Black,
            )
        }
    }
}

@Composable
private fun MenuRow(
    items: List<UserInfoRowItem>,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                vertical = 16.dp,
                horizontal = 16.dp,
            )
            .clip(
                shape = RoundedCornerShape(26.dp)
            )
            .background(
                color = Color.White,
            )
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
private fun MenuRowItem(
    item: UserInfoRowItem,
) {
    Column(
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .height(68.dp)
            .fillMaxWidth()
            .padding(
                horizontal = 16.dp,
            )
    ) {
        Text(
            text = item.title,
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            color = LightBlack,
            letterSpacing = (-0.23).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = item.text,
            fontFamily = SfProText,
            fontWeight = FontWeight.Medium,
            fontSize = 17.sp,
            color = item.textColor,
            letterSpacing = (-0.43).sp,
        )
    }
}

@Composable
private fun ActionRow() {
    Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
    ) {
        ActionRowItem(
            icon = R.drawable.ic_phone,
            title = "звонок",
            onClick = {},
            modifier = Modifier
                .weight(1f),
        )
        ActionRowItem(
            icon = R.drawable.ic_camera,
            title = "видео",
            onClick = {},
            modifier = Modifier
                .weight(1f),
        )
        ActionRowItem(
            icon = R.drawable.ic_bell,
            title = "звук",
            onClick = {},
            modifier = Modifier
                .weight(1f),
        )
        ActionRowItem(
            icon = R.drawable.ic_search_action_row,
            title = "поиск",
            onClick = {},
            modifier = Modifier
                .weight(1f),
        )
        ActionRowItem(
            icon = R.drawable.ic_ellipsis,
            title = "ещё",
            onClick = {},
            modifier = Modifier
                .weight(1f),
        )
    }
}


@Composable
private fun ActionRowItem(
    icon: Int,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier,
) {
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
            .clip(
                shape = RoundedCornerShape(24.dp)
            )
            .background(
                color = Color.White,
            )
            .clickable {
                onClick()
            }
    ) {
        Column(
            verticalArrangement = Arrangement.Bottom,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    vertical = 10.dp
                )
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = null,
                tint = Blue
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = title,
                fontWeight = FontWeight.Normal,
                fontSize = 12.sp,
                fontFamily = SfProText,
                color = Blue,
            )
        }

    }
}

@Composable
private fun ChatDataRow() {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(41.dp)
            .padding(horizontal = 16.dp)
            .clip(
                shape = CircleShape
            )
            .background(
                brush = GlassBackground,
                shape = CircleShape,
            )
            .border(
                width = 1.dp,
                brush = GlassBorder,
                shape = CircleShape
            )
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 2.dp),
    ) {
        ChatDataItem(
            text = "Posts",
            isSelected = true,
        )
        ChatDataItem(
            text = "Gifts",
            isSelected = false,
        )
        ChatDataItem(
            text = "Media",
            isSelected = false,
        )
        ChatDataItem(
            text = "Files",
            isSelected = false,
        )
        ChatDataItem(
            text = "Music",
            isSelected = false,
        )
    }
}

@Composable
private fun ChatDataItem(
    text: String,
    isSelected: Boolean,
) {

    val boxColor = if (isSelected) LightGrayBackground else Color.Transparent

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(35.dp)
            .clip(
                shape = CircleShape,
            )
            .background(
                color = boxColor,
            )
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
            overflow = TextOverflow.Ellipsis,

            )
    }
}

@Composable
private fun MediaList(
    images: List<SharedPhotoItem>,
    onImageClick: (String) -> Unit,
) {

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(color = LightGrayBackground)
    ) {
        items(
            items = images,
            key = { it.id },
        ) { photoItem->
            MediaListItem(
                photoUrl = photoItem.imageUrl,
                onClick = { onImageClick(photoItem.messageId) },
            )
        }
    }
}

@Composable
private fun MediaListItem(
    photoUrl: String,
    onClick: () -> Unit,
) {
    AsyncImage(
        model = photoUrl,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clickable{
                onClick()
            }
        )
}