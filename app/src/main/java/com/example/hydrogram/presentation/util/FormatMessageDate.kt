package com.example.hydrogram.presentation.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatMessageDate(timestamp: Long): String {
    val locale = Locale("ru")
    val formatter = SimpleDateFormat("d MMM yyyy 'в' HH:mm", locale)
    return formatter.format(Date(timestamp))
}