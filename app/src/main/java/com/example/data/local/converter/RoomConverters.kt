package com.example.data.local.converter

import androidx.room.TypeConverter
import com.example.domain.model.*
import org.json.JSONArray
import org.json.JSONObject

class RoomConverters {

    // --- List<String> ---
    @TypeConverter
    fun fromStringList(list: List<String>?): String {
        if (list == null || list.isEmpty()) return ""
        val jsonArray = JSONArray()
        list.forEach { jsonArray.put(it) }
        return jsonArray.toString()
    }

    @TypeConverter
    fun toStringList(data: String?): List<String> {
        if (data.isNullOrBlank()) return emptyList()
        return try {
            val jsonArray = JSONArray(data)
            val list = mutableListOf<String>()
            for (i in 0 until jsonArray.length()) {
                list.add(jsonArray.getString(i))
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- Map<String, String> ---
    @TypeConverter
    fun fromStringMap(map: Map<String, String>?): String {
        if (map == null || map.isEmpty()) return ""
        val jsonObject = JSONObject()
        map.forEach { (key, value) -> jsonObject.put(key, value) }
        return jsonObject.toString()
    }

    @TypeConverter
    fun toStringMap(data: String?): Map<String, String> {
        if (data.isNullOrBlank()) return emptyMap()
        return try {
            val jsonObject = JSONObject(data)
            val map = mutableMapOf<String, String>()
            val keys = jsonObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = jsonObject.optString(key, "")
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    // --- Map<String, Int> ---
    @TypeConverter
    fun fromStringIntMap(map: Map<String, Int>?): String {
        if (map == null || map.isEmpty()) return ""
        val jsonObject = JSONObject()
        map.forEach { (key, value) -> jsonObject.put(key, value) }
        return jsonObject.toString()
    }

    @TypeConverter
    fun toStringIntMap(data: String?): Map<String, Int> {
        if (data.isNullOrBlank()) return emptyMap()
        return try {
            val jsonObject = JSONObject(data)
            val map = mutableMapOf<String, Int>()
            val keys = jsonObject.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                map[key] = jsonObject.optInt(key, 0)
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    // --- List<QuranDetailedError> ---
    @TypeConverter
    fun fromQuranDetailedErrorList(list: List<QuranDetailedError>?): String {
        if (list == null || list.isEmpty()) return ""
        val jsonArray = JSONArray()
        list.forEach { item ->
            val obj = JSONObject()
            obj.put("id", item.id)
            obj.put("ayah", item.ayah)
            obj.put("errorType", item.errorType)
            obj.put("description", item.description)
            obj.put("note", item.note)
            jsonArray.put(obj)
        }
        return jsonArray.toString()
    }

    @TypeConverter
    fun toQuranDetailedErrorList(data: String?): List<QuranDetailedError> {
        if (data.isNullOrBlank()) return emptyList()
        return try {
            val jsonArray = JSONArray(data)
            val list = mutableListOf<QuranDetailedError>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    QuranDetailedError(
                        id = obj.optString("id", ""),
                        ayah = obj.optInt("ayah", 1),
                        errorType = obj.optString("errorType", ""),
                        description = obj.optString("description", ""),
                        note = obj.optString("note", "")
                    )
                )
            }
            list
        } catch (e: Exception) {
            emptyList()
        }
    }

    // --- RecitationErrorBreakdown ---
    @TypeConverter
    fun fromRecitationErrorBreakdown(breakdown: RecitationErrorBreakdown?): String {
        if (breakdown == null) return ""
        val obj = JSONObject().apply {
            put("memorizationErrors", breakdown.memorizationErrors)
            put("tajweedErrors", breakdown.tajweedErrors)
            put("tashkeelErrors", breakdown.tashkeelErrors)
            put("waqfErrors", breakdown.waqfErrors)
            put("recitationErrors", breakdown.recitationErrors)
            put("pronunciationErrors", breakdown.pronunciationErrors)
            put("forgettingErrors", breakdown.forgettingErrors)
            put("promptingErrors", breakdown.promptingErrors)
            put("madErrors", breakdown.madErrors)
            put("ghunnahErrors", breakdown.ghunnahErrors)
            put("otherErrors", breakdown.otherErrors)
        }
        return obj.toString()
    }

    @TypeConverter
    fun toRecitationErrorBreakdown(data: String?): RecitationErrorBreakdown {
        if (data.isNullOrBlank()) return RecitationErrorBreakdown()
        return try {
            val obj = JSONObject(data)
            RecitationErrorBreakdown(
                memorizationErrors = obj.optInt("memorizationErrors", 0),
                tajweedErrors = obj.optInt("tajweedErrors", 0),
                tashkeelErrors = obj.optInt("tashkeelErrors", 0),
                waqfErrors = obj.optInt("waqfErrors", 0),
                recitationErrors = obj.optInt("recitationErrors", 0),
                pronunciationErrors = obj.optInt("pronunciationErrors", 0),
                forgettingErrors = obj.optInt("forgettingErrors", 0),
                promptingErrors = obj.optInt("promptingErrors", 0),
                madErrors = obj.optInt("madErrors", 0),
                ghunnahErrors = obj.optInt("ghunnahErrors", 0),
                otherErrors = obj.optInt("otherErrors", 0)
            )
        } catch (e: Exception) {
            RecitationErrorBreakdown()
        }
    }
}
