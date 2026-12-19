package com.example.hydrogram.presentation.widgets

import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.hydrogram.R
import com.example.hydrogram.domain.model.User
import com.example.hydrogram.domain.model.UserPresence
import com.example.hydrogram.presentation.util.GlassBackground
import com.example.hydrogram.presentation.util.GlassBorder
import com.example.hydrogram.presentation.util.formatLastSeen
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.LightBlack
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.OfflineStatusColor
import com.example.hydrogram.ui.theme.SfProText
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild
import kotlinx.coroutines.delay


@Composable
fun TopChatBar(
    user: User,
    onUserClick: () -> Unit,
    onBackClick: () -> Unit,
    presenceState: UserPresence,
    isFavorites: Boolean,
    hazeState: HazeState,
) {

    Log.d("LastSeen", "screen=X, lastSeen=${presenceState.lastSeen}, now=${System.currentTimeMillis()}")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .statusBarsPadding()
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
    ) {
        BackButton(
            onBackClick = {
                onBackClick()
            },
            hazeState = hazeState,
        )
        Spacer(modifier = Modifier.width(30.dp))
        if (!isFavorites) {
            UserName(
                onUserClick = {
                    onUserClick()
                },
                user = user,
                presenceState = presenceState,
                hazeState = hazeState,
            )
            Spacer(modifier = Modifier.width(30.dp))
            UserIcon(
                user = user,
                onIconClick = {
                    onUserClick()
                },
            )
        } else {
            FavoritesName(
                onUserClick = {
                    onUserClick()
                },
            )
            Spacer(modifier = Modifier.width(30.dp))
            FavoritesIcon(
                onIconClick = {
                    onUserClick()
                },
            )
        }
    }
}

@Composable
private fun BackButton(
    onBackClick: () -> Unit,
    hazeState: HazeState,
) {

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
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
                shape = RoundedCornerShape(40.dp)
            )
            .clickable {
                onBackClick()
            }
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_arrow_left),
            contentDescription = null,
            tint = Color.Black,
        )
    }
}

@Composable
private fun UserIcon(
    user: User?,
    onIconClick: () -> Unit,
) {

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .shadow(
                elevation = 20.dp,
                shape = CircleShape,
                clip = true,
                ambientColor = Color.Black.copy(alpha = 0.9f),
            )
            .background(
                brush = GlassBackground,
                shape = CircleShape
            )
            .border(
                width = 1.dp,
                brush = GlassBorder,
                shape = CircleShape
            )
            .clip(
                shape = CircleShape
            )
            .clickable {
                onIconClick()
            }
    ) {

        AsyncImage(
            model = user?.avatarUrl ?: "",
            contentDescription = null,
            placeholder = painterResource(R.drawable.ic_avatar),
            error = painterResource(R.drawable.ic_avatar),
            contentScale = ContentScale.Crop,
            onError = { state ->
                // Выведет в лог конкретное исключение (например, UnknownHostException, HttpException)
                Log.e("CoilError", "Ошибка загрузки: ", state.result.throwable)
            },
            modifier = Modifier
                .size(38.dp)
                .clip(shape = CircleShape)
        )
    }
}


@Composable
private fun FavoritesIcon(
    onIconClick: () -> Unit,
) {

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(44.dp)
            .background(
                brush = GlassBackground,
                shape = CircleShape
            )
            .border(
                width = 1.dp,
                brush = GlassBorder,
                shape = CircleShape
            )
            .clip(
                shape = CircleShape
            )
            .clickable {
                onIconClick()
            }
    ) {
        Image(
            painter = painterResource(R.drawable.ic_favorites),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(38.dp)
                .clip(shape = CircleShape),
        )
    }
}

@Composable
private fun UserName(
    onUserClick: () -> Unit,
    user: User,
    presenceState: UserPresence,
    hazeState: HazeState,
) {

    val now by produceState(
        initialValue = System.currentTimeMillis(),
        presenceState.isOnline,
        presenceState.lastSeen,
    ) {
        if (presenceState.isOnline) return@produceState
        while (true) {
            value = System.currentTimeMillis()
            delay(30_000)
        }
    }

    Log.d("LastSeen", "BEFORE format: presenceState.lastSeen=${presenceState.lastSeen}, isOnline=${presenceState.isOnline}")
    val formattedLastSeenTime = formatLastSeen(
        lastSeenTimestamp = presenceState.lastSeen,
        now = now,
    )
    Log.d("LastSeen", "AFTER format: '$formattedLastSeenTime'")

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth(0.62f)
            .height(44.dp)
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
                shape = RoundedCornerShape(40.dp)
            )
            .clickable {
                onUserClick()
            }
            .padding(horizontal = 17.dp, vertical = 5.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxHeight()
        ) {
            Text(
                text = user.name,
                fontFamily = SfProText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = (-0.23).sp,
                color = LightBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (presenceState.isOnline) "В сети" else formattedLastSeenTime,
                fontFamily = SfProText,
                fontWeight = FontWeight.Medium,
                fontSize = 12.sp,
                color = if (presenceState.isOnline) Blue else OfflineStatusColor,
            )
        }
    }
}

@Composable
private fun FavoritesName(
    onUserClick: () -> Unit,
) {


    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth(fraction = 0.6f)
            .height(44.dp)
            .background(
                brush = GlassBackground,
                shape = CircleShape
            )
            .border(
                width = 1.dp,
                brush = GlassBorder,
                shape = CircleShape
            )
            .clip(
                shape = CircleShape
            )
            .clickable {
                onUserClick()
            }
            .padding(horizontal = 17.dp, vertical = 5.dp)
    ) {
        Column(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxHeight()
        ) {
            Text(
                text = "Избранное",
                fontFamily = SfProText,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                letterSpacing = (-0.23).sp,
                color = LightBlack,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

        }
    }
}

@Composable
@Preview(showBackground = true, backgroundColor = 0xFF7D5260)
private fun TopChatBarPreview(
) {
//
//    val user = User(
//        name = "Dog"
//    )
//
//        TopChatBar(
//            user = user,
//            onUserClick = {},
//            onBackClick = {},
//            presenceState = UserPresence(),
//        )
}