package com.example.videoplayer.data

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class StorageManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("video_player_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()
    private val maxHistory = 20

    // 播放历史
    fun getHistory(): List<PlaybackRecord> {
        val json = prefs.getString("playback_history", null) ?: return emptyList()
        val type = object : TypeToken<List<PlaybackRecord>>() {}.type
        return try {
            gson.fromJson(json, type)
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun saveRecord(record: PlaybackRecord) {
        val history = getHistory().toMutableList()
        history.removeAll { it.uri == record.uri }
        history.add(0, record)
        if (history.size > maxHistory) {
            history.removeAt(history.size - 1)
        }
        prefs.edit().putString("playback_history", gson.toJson(history)).apply()
    }

    fun deleteRecord(uri: String) {
        val history = getHistory().toMutableList()
        history.removeAll { it.uri == uri }
        prefs.edit().putString("playback_history", gson.toJson(history)).apply()
    }

    fun clearHistory() {
        prefs.edit().remove("playback_history").apply()
    }

    // 设置
    fun getLongPressSpeed(): Float {
        return prefs.getFloat("long_press_speed", 2.0f)
    }

    fun setLongPressSpeed(speed: Float) {
        prefs.edit().putFloat("long_press_speed", speed).apply()
    }

    fun getDefaultSpeed(): Float {
        return prefs.getFloat("default_speed", 1.0f)
    }

    fun setDefaultSpeed(speed: Float) {
        prefs.edit().putFloat("default_speed", speed).apply()
    }
}
