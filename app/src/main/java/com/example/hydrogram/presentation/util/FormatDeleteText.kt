package com.example.hydrogram.presentation.util



fun formatDeleteText(
    countOfImages: Int,
): String {
    val lastTwoDigits = countOfImages % 100
    val lastDigit = countOfImages % 10

    val word = when {
        lastTwoDigits in 11..19 -> "фотографий"
        lastDigit == 1 -> "фотографию"
        lastDigit in 2..4 -> "фотографии"
        else -> "фотографий"
    }

    val prefix = if (lastTwoDigits != 11 && lastDigit == 1) "Всю" else "Все"

    return "$prefix $countOfImages $word"
}
