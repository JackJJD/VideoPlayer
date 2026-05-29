package com.example.videoplayer

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.videoplayer.data.PlaybackRecord
import com.example.videoplayer.data.StorageManager
import com.example.videoplayer.player.PlayerActivity
import com.example.videoplayer.settings.SettingsActivity
import com.google.android.material.bottomnavigation.BottomNavigationView

class MainActivity : AppCompatActivity() {
    private lateinit var storageManager: StorageManager
    private lateinit var recyclerView: RecyclerView
    private lateinit var bottomNavigation: BottomNavigationView
    private var videos: List<VideoItem> = emptyList()
    private var history: List<PlaybackRecord> = emptyList()
    private var currentTab = "local"

    data class VideoItem(
        val uri: String,
        val title: String,
        val duration: Long
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        storageManager = StorageManager(this)
        recyclerView = findViewById(R.id.recyclerView)
        bottomNavigation = findViewById(R.id.bottomNavigation)

        recyclerView.layoutManager = LinearLayoutManager(this)

        // 设置底部导航
        bottomNavigation.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.nav_local -> {
                    currentTab = "local"
                    updateList()
                    true
                }
                R.id.nav_history -> {
                    currentTab = "history"
                    updateList()
                    true
                }
                R.id.nav_settings -> {
                    startActivity(Intent(this, SettingsActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY))
                    false
                }
                else -> false
            }
        }

        // 检查权限
        checkPermissions()
    }

    override fun onResume() {
        super.onResume()
        history = storageManager.getHistory()
        updateList()
    }

    private fun checkPermissions() {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_VIDEO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

        if (ContextCompat.checkSelfPermission(this, permission) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(permission), 100)
        } else {
            loadVideos()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 100 && grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            loadVideos()
        } else {
            Toast.makeText(this, "需要存储权限才能查看视频", Toast.LENGTH_SHORT).show()
        }
    }

    private fun loadVideos() {
        videos = emptyList()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATA
        )

        contentResolver.query(
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            "${MediaStore.Video.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val videoList = mutableListOf<VideoItem>()
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
            val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn)
                val duration = cursor.getLong(durationColumn)
                val uri = "content://media/external/video/media/$id"
                videoList.add(VideoItem(uri, name, duration))
            }
            videos = videoList
        }
        updateList()
    }

    private fun updateList() {
        val items = if (currentTab == "history") {
            history.map { VideoItem(it.uri, it.title, it.duration) }
        } else {
            videos
        }

        val adapter = VideoAdapter(items, currentTab == "history") { item ->
            openPlayer(item.uri, item.title)
        }.apply {
            onDelete = { uri ->
                storageManager.deleteRecord(uri)
                history = storageManager.getHistory()
                updateList()
            }
        }
        recyclerView.adapter = adapter
    }

    private fun openPlayer(uri: String, title: String) {
        val intent = Intent(this, PlayerActivity::class.java).apply {
            putExtra("uri", uri)
            putExtra("title", title)
        }
        startActivity(intent)
    }
}
