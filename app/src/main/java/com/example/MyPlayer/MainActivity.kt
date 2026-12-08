package com.example.myplayer

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.Toast
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class MainActivity : Activity() {
    private lateinit var view: PlayerView
    private var player: ExoPlayer? = null
    private var uri: Uri? = null
    private val positions by lazy { getSharedPreferences("positions", MODE_PRIVATE) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        view = PlayerView(this)
        view.setShowSubtitleButton(true)
        val open = Button(this).apply {
            text = "Open file"
            setOnClickListener { pickFile() }
        }
        view.setControllerVisibilityListener(
            PlayerView.ControllerVisibilityListener { open.visibility = it }
        )
        val root = FrameLayout(this)
        root.addView(view)
        root.addView(open, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
        setContentView(root)

        uri = state?.getString("uri")?.let(Uri::parse) ?: intent.data
        if (uri == null) pickFile()
    }

    private fun pickFile() {
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("*/*")
            .putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("video/*", "audio/*"))
        startActivityForResult(pick, 1)
    }

    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        super.onActivityResult(request, result, data)
        if (result == RESULT_OK) data?.data?.let(::open)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.data?.let(::open)
    }

    private fun open(newUri: Uri) {
        savePosition()
        uri = newUri
        load()
    }

    private fun load() {
        val p = player ?: return
        val u = uri ?: return
        p.setMediaItem(MediaItem.fromUri(u), positions.getLong(u.toString(), 0L))
        p.prepare()
        p.play()
    }

    private fun savePosition() {
        val p = player ?: return
        val u = uri ?: return
        if (p.playbackState == Player.STATE_IDLE) return
        val position = if (p.playbackState == Player.STATE_ENDED) 0L else p.currentPosition
        positions.edit().putLong(u.toString(), position).apply()
    }

    override fun onStart() {
        super.onStart()
        player = ExoPlayer.Builder(this).build().also {
            it.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    view.keepScreenOn = isPlaying
                }
                override fun onPlayerError(error: PlaybackException) {
                    Toast.makeText(this@MainActivity, "Can't play this file", Toast.LENGTH_LONG).show()
                }
            })
            view.player = it
        }
        load()
    }

    override fun onStop() {
        savePosition()
        view.player = null
        player?.release()
        player = null
        super.onStop()
    }

    override fun onSaveInstanceState(out: Bundle) {
        super.onSaveInstanceState(out)
        out.putString("uri", uri?.toString())
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
    }
}