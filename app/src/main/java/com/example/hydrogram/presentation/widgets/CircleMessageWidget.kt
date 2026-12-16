package com.example.hydrogram.presentation.widgets

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.example.hydrogram.domain.model.Message


@Composable
fun  CircleMessageWidget(
    message: Message.CircleVideo,
    onPlayPauseClick: () -> Unit,
    onSeekTo: (Float) -> Unit,
) {

    Box(
        modifier = Modifier
            .fillMaxWidth(0.35f)
            .aspectRatio(1f)
            .clip(
                shape = CircleShape
            )
    )

}