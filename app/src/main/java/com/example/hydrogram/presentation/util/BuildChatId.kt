package com.example.hydrogram.presentation.util

fun buildChatId(myUid: String, targetUid: String): String {
    return listOf(myUid, targetUid).sorted().joinToString("_")
}