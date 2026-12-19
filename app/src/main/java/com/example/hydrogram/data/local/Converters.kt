package com.example.hydrogram.data.local

import androidx.room.TypeConverter
import com.example.hydrogram.domain.model.ReplyData
import com.google.common.reflect.TypeToken
import com.google.gson.Gson

class RoomConverters {
    private val gson = Gson()

    @TypeConverter
    fun fromStringList(list: List<String>?): String? = list?.let { gson.toJson(it) }

    @TypeConverter
    fun toStringList(json: String?): List<String>? = json?.let {
        gson.fromJson(it, object : TypeToken<List<String>>() {}.type)
    }

    @TypeConverter
    fun fromFloatList(list: List<Float>?): String? = list?.let { gson.toJson(it) }

    @TypeConverter
    fun toFloatList(json: String?): List<Float>? = json?.let {
        gson.fromJson(it, object : TypeToken<List<Float>>() {}.type)
    }

    @TypeConverter
    fun fromReplyData(replyData: ReplyData?): String? = replyData?.let { gson.toJson(it) }

    @TypeConverter
    fun toReplyData(json: String?): ReplyData? = json?.let {
        gson.fromJson(it, ReplyData::class.java)
    }
}