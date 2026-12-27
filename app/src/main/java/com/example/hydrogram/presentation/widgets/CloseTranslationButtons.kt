package com.example.hydrogram.presentation.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.hydrogram.ui.theme.Blue
import com.example.hydrogram.ui.theme.LightGrayBackground
import com.example.hydrogram.ui.theme.Red
import com.example.hydrogram.ui.theme.SfProText

@Composable
fun CloseTranslationButtons(
    onStopClick: () -> Unit,
    onCancelClick: () -> Unit,
) {

    Column (
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(bottom = 10.dp)
            .padding(horizontal = 16.dp)
    ) {
        Buttons(
            text = "Остановить трансляцию",
            color = Red,
            onClick = {
                onStopClick()
            }
        )
        Spacer(modifier = Modifier.height(15.dp))
        Buttons(
            text = "Отмена",
            color = Blue,
            onClick = {
                onCancelClick()
            }
        )
    }

}

@Composable
private fun Buttons(
    text: String,
    color: Color,
    onClick: () -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(
                shape = RoundedCornerShape(15.dp)
            )
            .background(
                color = LightGrayBackground
            )
            .clickable{
                onClick()
            }
    ) {
        Text(
            textAlign = TextAlign.Center,
            text = text,
            fontSize = 22.sp,
            fontFamily = SfProText,
            fontWeight = FontWeight.Medium,
            color = color
        )
    }
}