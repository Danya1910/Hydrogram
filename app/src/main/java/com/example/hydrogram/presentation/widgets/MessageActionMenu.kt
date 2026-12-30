package com.example.hydrogram.presentation.widgets

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hydrogram.R
import com.example.hydrogram.ui.theme.LightBlack
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.SfProText
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild


@Composable
fun MessageActionMenu(
    onReactionClick: ((String) -> Unit)?,
    onCopyClick: (() -> Unit)? = null,
    onEditClick: (() -> Unit)? = null,
    onAnswerClick: (() -> Unit)?,
    onDeleteClick: () -> Unit,
    hazeState: HazeState,
) {


    val listOfReactions = listOf(
        "\u2764\uFE0F",
        "\uD83D\uDC4D",
        "\uD83D\uDC4E",
        "\uD83D\uDD25",
        "\uD83E\uDD70",
        "\uD83D\uDE0A",
        "\uD83D\uDC35",
    )

    Column(
        horizontalAlignment = Alignment.End,
        modifier = Modifier
            .padding(end = 25.dp)
    ) {
        onReactionClick?.let {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(start = 35.dp, end = 16.dp)
                    .height(47.dp)
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(40.dp),
                        ambientColor = Color.Black.copy(alpha = 0.16f),
                        spotColor = Color.Black.copy(alpha = 0.16f),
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
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 10.dp)
                    .align(
                        alignment = Alignment.Start,
                    )
            ) {
                Box {
                    Spacer(
                        modifier = Modifier
                            .matchParentSize()
                    )
                    Spacer(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(1.dp)
                            .clip(CircleShape)
                    )
                }
                listOfReactions.forEach { reaction ->
                    Text(
                        text = reaction,
                        fontFamily = SfProText,
                        fontWeight = FontWeight.Normal,
                        fontSize = 22.sp,
                        modifier = Modifier
                            .clickable {
                                onReactionClick(reaction)
                            }
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .width(238.dp)
                .clip(
                    shape = RoundedCornerShape(34.dp),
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
                    shape = RoundedCornerShape(34.dp)
                )
        ) {
            Spacer(
                modifier = Modifier
                    .matchParentSize()
            )
            Spacer(
                modifier = Modifier
                    .matchParentSize()
                    .padding(1.dp)
                    .clip(
                        shape = RoundedCornerShape(34.dp)
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
            ) {
                if(onAnswerClick != null) {
                    RowMessageAction(
                        item = RowMessageActionItem(
                            icon = R.drawable.ic_reply,
                            title = "Ответить",
                            onClick = {
                                onAnswerClick()

                            },
                            color = LightBlack,
                        )
                    )
                }
                onCopyClick?.let {
                    RowMessageAction(
                        item = RowMessageActionItem(
                            icon = R.drawable.ic_copy,
                            title = "Скопировать",
                            onClick = {
                                onCopyClick()
                            },
                            color = LightBlack,
                        )
                    )
                }
                onEditClick?.let {
                    RowMessageAction(
                        item = RowMessageActionItem(
                            icon = R.drawable.ic_edit,
                            title = "Изменить",
                            onClick = {
                                onEditClick()
                            },
                            color = LightBlack,
                        )
                    )
                }
                RowMessageAction(
                    item = RowMessageActionItem(
                        icon = R.drawable.ic_trashbox,
                        title = "Удалить",
                        onClick = {
                                onDeleteClick()
                        },
                        color = Red,
                    )
                )
            }
        }
    }
}

@Composable
private fun RowMessageAction(
    item: RowMessageActionItem,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clickable {
                item.onClick()
            }
            .padding(horizontal = 27.dp)

    ) {
        Icon(
            painter = painterResource(
                item.icon
            ),
            contentDescription = null,
            tint = item.color,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = item.title,
            fontFamily = SfProText,
            fontWeight = FontWeight.Normal,
            fontSize = 17.sp,
            color = item.color,
            letterSpacing = -(0.43).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

data class RowMessageActionItem(
    val icon: Int,
    val title: String,
    val onClick: () -> Unit,
    val color: Color,
)