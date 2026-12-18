package com.example.hydrogram.presentation.widgets

import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.materialcore.Icon
import com.example.hydrogram.R
import com.example.hydrogram.ui.theme.LightBlack
import com.example.hydrogram.ui.theme.SfProText
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeChild


@Composable
fun SaveImageBanner(
    text: String,
    hazeState: HazeState,
) {

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .height(50.dp)
            .fillMaxWidth()
            .padding(
                horizontal = 12.dp
            )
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
                    backgroundColor = LightBlack,
                    blurRadius = 10.dp,
                    tint = HazeTint(color = LightBlack.copy(alpha = 0.45f)),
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
            .padding(horizontal = 15.dp)
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_image),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(30.dp)
        )
        Spacer(modifier = Modifier.width(15.dp))
        Text(
            text = text,
            fontSize = 14.sp,
            fontWeight = FontWeight.Normal,
            fontFamily = SfProText,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier
                .basicMarquee()
        )
    }

}