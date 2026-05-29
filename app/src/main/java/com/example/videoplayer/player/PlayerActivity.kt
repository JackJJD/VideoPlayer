package com.example.videoplayer.player

import android.content.pm.ActivityInfo
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageButton
import android.widget.SeekBar
import android.widget.TextView
import android.widget.VideoView
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.example.videoplayer.R
import com.example.videoplayer.data.PlaybackRecord
import com.example.videoplayer.data.StorageManager

class PlayerActivity : AppCompatActivity() {
    private lateinit var videoView: VideoView
    private lateinit var rootLayout: View
    private lateinit var storageManager: StorageManager
    private lateinit var tvTitle: TextView
    private lateinit var tvCurrentTime: TextView
    private lateinit var tvTotalTime: TextView
    private lateinit var tvSpeed: TextView
    private lateinit var tvSpeedIndicator: TextView
    private lateinit var tvSeekIndicator: TextView
    private lateinit var seekBar: SeekBar
    private lateinit var btnPlayPause: ImageButton
    private lateinit var btnPlayPauseBottom: ImageButton
    private lateinit var btnFullscreen: ImageButton
    private lateinit var topControls: View
    private lateinit var bottomControls: View

    private var uri: String = ""
    private var title: String = ""
    private var isLongPress = false
    private var longPressSpeed = 2.0f
    private var defaultSpeed = 1.0f
    private var currentSpeed = 1.0f
    private var lastPosition = 0L
    private var duration = 0L
    private var mediaPlayer: MediaPlayer? = null
    private var controlsVisible = false
    private var isFullscreen = false
    private var isTouching = false
    private var isDraggingSeekBar = false

    // 拖动快进快退相关
    private var touchStartX = 0f
    private var touchStartY = 0f
    private var isDragging = false
    private var dragThreshold = 50f // 拖动阈值
    private var seekAmount = 5000L // 快进/快退5秒

    private val speedOptions = arrayOf("0.5x", "0.75x", "1.0x", "1.25x", "1.5x", "2.0x", "3.0x")
    private val speedValues = arrayOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f)

    private val handler = Handler(Looper.getMainLooper())
    private val updateProgress = object : Runnable {
        override fun run() {
            if (videoView.isPlaying && !isDraggingSeekBar) {
                val currentPos = videoView.currentPosition.toLong()
                tvCurrentTime.text = formatTime(currentPos)
                seekBar.progress = currentPos.toInt()
            }
            handler.postDelayed(this, 500)
        }
    }

    private val hideSpeedIndicator = Runnable {
        tvSpeedIndicator.visibility = View.GONE
    }

    private val hideSeekIndicator = Runnable {
        tvSeekIndicator.visibility = View.GONE
    }

    private val hideControls = Runnable {
        controlsVisible = false
        topControls.visibility = View.GONE
        bottomControls.visibility = View.GONE
        btnPlayPause.visibility = View.GONE
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)

        // 保持屏幕常亮
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // 隐藏系统栏
        hideSystemBars()

        storageManager = StorageManager(this)
        longPressSpeed = storageManager.getLongPressSpeed()
        defaultSpeed = storageManager.getDefaultSpeed()
        currentSpeed = defaultSpeed

        uri = intent.getStringExtra("uri") ?: ""
        title = intent.getStringExtra("title") ?: ""

        initViews()
        setupVideoView()
        restorePosition()
    }

    private fun hideSystemBars() {
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            or View.SYSTEM_UI_FLAG_FULLSCREEN
            or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
            or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
        )
    }

    private fun initViews() {
        rootLayout = findViewById(R.id.rootLayout)
        videoView = findViewById(R.id.videoView)
        tvTitle = findViewById(R.id.tvTitle)
        tvCurrentTime = findViewById(R.id.tvCurrentTime)
        tvTotalTime = findViewById(R.id.tvTotalTime)
        tvSpeed = findViewById(R.id.tvSpeed)
        tvSpeedIndicator = findViewById(R.id.tvSpeedIndicator)
        tvSeekIndicator = findViewById(R.id.tvSeekIndicator)
        seekBar = findViewById(R.id.seekBar)
        btnPlayPause = findViewById(R.id.btnPlayPause)
        btnPlayPauseBottom = findViewById(R.id.btnPlayPauseBottom)
        btnFullscreen = findViewById(R.id.btnFullscreen)
        topControls = findViewById(R.id.topControls)
        bottomControls = findViewById(R.id.bottomControls)

        tvTitle.text = title
        tvSpeed.text = "${currentSpeed}x"

        // 返回按钮
        findViewById<ImageButton>(R.id.btnBack).setOnClickListener {
            savePosition()
            finish()
        }

        // 全屏按钮
        btnFullscreen.setOnClickListener {
            toggleFullscreen()
        }

        // 播放/暂停按钮（中间）
        btnPlayPause.setOnClickListener {
            togglePlayPause()
            resetHideControlsTimer()
        }

        // 播放/暂停按钮（底部）
        btnPlayPauseBottom.setOnClickListener {
            togglePlayPause()
            resetHideControlsTimer()
        }

        // 倍速按钮
        tvSpeed.setOnClickListener {
            showSpeedDialog()
        }

        // 进度条拖动监听
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser) {
                    tvCurrentTime.text = formatTime(progress.toLong())
                }
            }

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isDraggingSeekBar = true
                handler.removeCallbacks(hideControls)
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isDraggingSeekBar = false
                seekBar?.let {
                    videoView.seekTo(it.progress)
                    savePosition()
                }
                resetHideControlsTimer()
            }
        })

        // 在根布局上设置触摸监听（支持长按倍速和拖动快进快退）
        rootLayout.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    touchStartX = event.x
                    touchStartY = event.y
                    isTouching = true
                    isDragging = false

                    // 长按检测
                    handler.postDelayed({
                        if (isTouching && !isDragging) {
                            isLongPress = true
                            setPlaybackSpeed(longPressSpeed)
                            showSpeedIndicator()
                        }
                    }, 300)
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val deltaX = event.x - touchStartX
                    val deltaY = event.y - touchStartY

                    // 判断是否开始拖动（水平移动超过阈值）
                    if (!isDragging && Math.abs(deltaX) > dragThreshold && Math.abs(deltaX) > Math.abs(deltaY)) {
                        isDragging = true
                        handler.removeCallbacksAndMessages(null) // 取消长按检测
                    }

                    // 处理拖动快进快退
                    if (isDragging) {
                        val screenWidth = rootLayout.width
                        val isRightSide = touchStartX > screenWidth / 2

                        if (deltaX > 0) {
                            // 向右拖动
                            if (isRightSide) {
                                // 右半部分：快进
                                showSeekIndicator("→ +5s")
                                seekForward(seekAmount)
                            } else {
                                // 左半部分：快退
                                showSeekIndicator("← -5s")
                                seekBackward(seekAmount)
                            }
                        } else {
                            // 向左拖动
                            if (isRightSide) {
                                // 右半部分：快退
                                showSeekIndicator("← -5s")
                                seekBackward(seekAmount)
                            } else {
                                // 左半部分：快进
                                showSeekIndicator("→ +5s")
                                seekForward(seekAmount)
                            }
                        }
                        touchStartX = event.x // 重置起始位置，实现连续拖动
                    }
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    isTouching = false

                    if (isLongPress) {
                        // 长按结束，恢复原速
                        isLongPress = false
                        setPlaybackSpeed(currentSpeed)
                        hideSpeedIndicatorDelayed(0)
                    } else if (!isDragging) {
                        // 短按，切换控制栏显示
                        toggleControls()
                    }

                    isDragging = false
                    handler.removeCallbacksAndMessages(null)
                    true
                }
                else -> false
            }
        }

        // VideoView 不处理触摸事件
        videoView.setOnTouchListener { _, _ -> false }
    }

    private fun togglePlayPause() {
        if (videoView.isPlaying) {
            videoView.pause()
            btnPlayPause.setImageResource(R.drawable.ic_play)
            btnPlayPauseBottom.setImageResource(R.drawable.ic_play)
        } else {
            videoView.start()
            btnPlayPause.setImageResource(R.drawable.ic_pause)
            btnPlayPauseBottom.setImageResource(R.drawable.ic_pause)
            handler.post(updateProgress)
        }
    }

    private fun toggleFullscreen() {
        if (isFullscreen) {
            // 切换到竖屏
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            isFullscreen = false
            btnFullscreen.setImageResource(R.drawable.ic_fullscreen)
        } else {
            // 切换到横屏
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            isFullscreen = true
            btnFullscreen.setImageResource(R.drawable.ic_fullscreen_exit)
        }
    }

    private fun seekForward(amount: Long) {
        val newPosition = (videoView.currentPosition + amount).coerceAtMost(duration)
        videoView.seekTo(newPosition.toInt())
        tvCurrentTime.text = formatTime(newPosition)
        seekBar.progress = newPosition.toInt()
    }

    private fun seekBackward(amount: Long) {
        val newPosition = (videoView.currentPosition - amount).coerceAtLeast(0)
        videoView.seekTo(newPosition.toInt())
        tvCurrentTime.text = formatTime(newPosition)
        seekBar.progress = newPosition.toInt()
    }

    private fun showSpeedDialog() {
        val currentIndex = speedValues.indexOfFirst { it == currentSpeed }
        AlertDialog.Builder(this)
            .setTitle("选择播放速度")
            .setSingleChoiceItems(speedOptions, currentIndex) { dialog, which ->
                currentSpeed = speedValues[which]
                tvSpeed.text = "${currentSpeed}x"
                setPlaybackSpeed(currentSpeed)
                storageManager.setDefaultSpeed(currentSpeed)
                dialog.dismiss()
            }
            .show()
    }

    private fun showSpeedIndicator() {
        tvSpeedIndicator.text = "${longPressSpeed}x"
        tvSpeedIndicator.visibility = View.VISIBLE
        handler.postDelayed(hideSpeedIndicator, 1500)
    }

    private fun hideSpeedIndicatorDelayed(delay: Long) {
        handler.removeCallbacks(hideSpeedIndicator)
        if (delay > 0) {
            handler.postDelayed(hideSpeedIndicator, delay)
        } else {
            tvSpeedIndicator.visibility = View.GONE
        }
    }

    private fun showSeekIndicator(text: String) {
        tvSeekIndicator.text = text
        tvSeekIndicator.visibility = View.VISIBLE
        handler.removeCallbacks(hideSeekIndicator)
        handler.postDelayed(hideSeekIndicator, 500)
    }

    private fun toggleControls() {
        if (controlsVisible) {
            controlsVisible = false
            topControls.visibility = View.GONE
            bottomControls.visibility = View.GONE
            btnPlayPause.visibility = View.GONE
            handler.removeCallbacks(hideControls)
        } else {
            controlsVisible = true
            topControls.visibility = View.VISIBLE
            bottomControls.visibility = View.VISIBLE
            btnPlayPause.visibility = View.VISIBLE
            resetHideControlsTimer()
        }
    }

    private fun resetHideControlsTimer() {
        handler.removeCallbacks(hideControls)
        handler.postDelayed(hideControls, 3000)
    }

    private fun setPlaybackSpeed(speed: Float) {
        mediaPlayer?.let { mp ->
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                try {
                    mp.playbackParams = mp.playbackParams.setSpeed(speed)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        }
    }

    private fun setupVideoView() {
        // 不使用 MediaController，使用自定义控制栏
        videoView.setMediaController(null)

        videoView.setOnPreparedListener { mp ->
            mediaPlayer = mp
            duration = mp.duration.toLong()
            tvTotalTime.text = formatTime(duration)
            seekBar.max = duration.toInt()

            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                try {
                    mp.playbackParams = mp.playbackParams.setSpeed(currentSpeed)
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }

            if (lastPosition > 0) {
                videoView.seekTo(lastPosition.toInt())
                seekBar.progress = lastPosition.toInt()
            }
            videoView.start()
            btnPlayPause.setImageResource(R.drawable.ic_pause)
            btnPlayPauseBottom.setImageResource(R.drawable.ic_pause)
            handler.post(updateProgress)

            // 自动隐藏控制栏
            handler.postDelayed(hideControls, 3000)
        }

        videoView.setOnCompletionListener {
            btnPlayPause.setImageResource(R.drawable.ic_play)
            btnPlayPauseBottom.setImageResource(R.drawable.ic_play)
            savePosition()
        }

        videoView.setVideoURI(Uri.parse(uri))
    }

    private fun restorePosition() {
        val record = storageManager.getHistory().find { it.uri == uri }
        if (record != null) {
            lastPosition = record.lastPosition
        }
    }

    private fun savePosition() {
        if (uri.isNotEmpty() && duration > 0) {
            val record = PlaybackRecord(
                uri = uri,
                title = title,
                lastPosition = videoView.currentPosition.toLong(),
                duration = duration,
                lastPlayedTime = System.currentTimeMillis()
            )
            storageManager.saveRecord(record)
        }
    }

    override fun onPause() {
        super.onPause()
        if (videoView.isPlaying) {
            videoView.pause()
            savePosition()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
        mediaPlayer?.release()
        mediaPlayer = null
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemBars()
        }
    }

    private fun formatTime(ms: Long): String {
        val totalSeconds = ms / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format("%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format("%02d:%02d", minutes, seconds)
        }
    }
}
