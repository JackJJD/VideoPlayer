package com.example.videoplayer.settings

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.videoplayer.R
import com.example.videoplayer.data.StorageManager
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup

class SettingsActivity : AppCompatActivity() {
    private lateinit var storageManager: StorageManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        storageManager = StorageManager(this)

        setupLongPressSpeed()
        setupDefaultSpeed()
        setupClearHistory()
    }

    private fun setupLongPressSpeed() {
        val chipGroup = findViewById<ChipGroup>(R.id.chipGroupLongPress)
        val currentSpeed = storageManager.getLongPressSpeed()

        // 设置选中状态
        when (currentSpeed) {
            1.5f -> findViewById<Chip>(R.id.chip15).isChecked = true
            2.0f -> findViewById<Chip>(R.id.chip20).isChecked = true
            2.5f -> findViewById<Chip>(R.id.chip25).isChecked = true
            3.0f -> findViewById<Chip>(R.id.chip30).isChecked = true
        }

        chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val speed = when (checkedIds[0]) {
                    R.id.chip15 -> 1.5f
                    R.id.chip20 -> 2.0f
                    R.id.chip25 -> 2.5f
                    R.id.chip30 -> 3.0f
                    else -> 2.0f
                }
                storageManager.setLongPressSpeed(speed)
            }
        }
    }

    private fun setupDefaultSpeed() {
        val chipGroup = findViewById<ChipGroup>(R.id.chipGroupDefault)
        val currentSpeed = storageManager.getDefaultSpeed()

        // 设置选中状态
        when (currentSpeed) {
            0.5f -> findViewById<Chip>(R.id.chipDefault05).isChecked = true
            0.75f -> findViewById<Chip>(R.id.chipDefault075).isChecked = true
            1.0f -> findViewById<Chip>(R.id.chipDefault10).isChecked = true
            1.5f -> findViewById<Chip>(R.id.chipDefault15).isChecked = true
            2.0f -> findViewById<Chip>(R.id.chipDefault20).isChecked = true
        }

        chipGroup.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isNotEmpty()) {
                val speed = when (checkedIds[0]) {
                    R.id.chipDefault05 -> 0.5f
                    R.id.chipDefault075 -> 0.75f
                    R.id.chipDefault10 -> 1.0f
                    R.id.chipDefault15 -> 1.5f
                    R.id.chipDefault20 -> 2.0f
                    else -> 1.0f
                }
                storageManager.setDefaultSpeed(speed)
            }
        }
    }

    private fun setupClearHistory() {
        findViewById<android.widget.TextView>(R.id.tvClearHistory).setOnClickListener {
            AlertDialog.Builder(this)
                .setTitle("确认清除")
                .setMessage("确定要清除所有播放历史吗？")
                .setPositiveButton("清除") { _, _ ->
                    storageManager.clearHistory()
                    Toast.makeText(this, "播放历史已清除", Toast.LENGTH_SHORT).show()
                }
                .setNegativeButton("取消", null)
                .show()
        }
    }
}
