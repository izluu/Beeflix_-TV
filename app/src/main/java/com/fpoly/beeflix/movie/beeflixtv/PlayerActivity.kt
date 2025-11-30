package com.fpoly.beeflix.movie.beeflixtv

import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.google.android.exoplayer2.ExoPlayer
import com.google.android.exoplayer2.MediaItem
import com.google.android.exoplayer2.Player
import com.google.android.exoplayer2.ui.PlayerView

/**
 * 🎬 PlayerActivity
 * Phát video từ link được gửi từ WebSocket (BeeFlix Cast)
 * Có thể cập nhật phim mới mà không cần restart Activity.
 */
class PlayerActivity : AppCompatActivity() {

    private lateinit var playerView: PlayerView
    private var player: ExoPlayer? = null
    private var currentUrl: String? = null

    private val castReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == "ACTION_PLAY_NEW_VIDEO") {
                val link = intent.getStringExtra("VIDEO_URL")
                val title = intent.getStringExtra("VIDEO_TITLE") ?: "BeeFlix Movie"
                if (!link.isNullOrEmpty()) {
                    Log.i("BeeFlixTV", "📡 Nhận phim mới: $title\n🔗 $link")
                    updateVideo(link)
                }
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_player)
        playerView = findViewById(R.id.playerView)

        val videoUrl = intent.getStringExtra("VIDEO_URL")
        val videoTitle = intent.getStringExtra("VIDEO_TITLE") ?: "BeeFlix Movie"

        if (videoUrl.isNullOrEmpty()) {
            Log.e("BeeFlixTV", "❌ Không có link video để phát.")
            finish()
            return
        }

        Log.i("BeeFlixTV", "▶️ Đang phát phim: $videoTitle\n🔗 $videoUrl")

        initializePlayer(videoUrl)

        // Đăng ký nhận broadcast khi có video mới
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(
                castReceiver,
                IntentFilter("ACTION_PLAY_NEW_VIDEO"),
                Context.RECEIVER_EXPORTED
            )
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(castReceiver, IntentFilter("ACTION_PLAY_NEW_VIDEO"))
        }
    }

    /**
     * ⚙️ Khởi tạo ExoPlayer và bắt đầu phát video
     */
    private fun initializePlayer(videoUrl: String) {
        currentUrl = videoUrl
        player = ExoPlayer.Builder(this).build()
        playerView.player = player

        val mediaItem = MediaItem.fromUri(Uri.parse(videoUrl))
        player?.setMediaItem(mediaItem)
        player?.prepare()
        player?.playWhenReady = true

        player?.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_BUFFERING -> Log.d("BeeFlixTV", "⏳ Đang tải...")
                    Player.STATE_READY -> Log.d("BeeFlixTV", "✅ Sẵn sàng phát.")
                    Player.STATE_ENDED -> Log.d("BeeFlixTV", "🏁 Phim đã phát xong.")
                }
            }

            override fun onPlayerError(error: com.google.android.exoplayer2.PlaybackException) {
                Log.e("BeeFlixTV", "💥 Lỗi khi phát phim: ${error.message}")
            }
        })
    }

    /**
     * 🔁 Cập nhật video mới khi TV đang phát
     */
    private fun updateVideo(newUrl: String) {
        if (player == null) {
            initializePlayer(newUrl)
            return
        }

        if (newUrl == currentUrl) {
            Log.i("BeeFlixTV", "⚠️ Phim trùng link, bỏ qua.")
            return
        }

        Log.i("BeeFlixTV", "🔁 Chuyển sang phim mới: $newUrl")
        currentUrl = newUrl

        val newMediaItem = MediaItem.fromUri(Uri.parse(newUrl))
        player?.setMediaItem(newMediaItem)
        player?.prepare()
        player?.playWhenReady = true
    }

    /**
     * 🧹 Giải phóng tài nguyên khi Activity bị dừng
     */
    override fun onStop() {
        super.onStop()
        player?.pause()
    }

    override fun onDestroy() {
        super.onDestroy()
        releasePlayer()
        unregisterReceiver(castReceiver)
    }

    private fun releasePlayer() {
        player?.release()
        player = null
    }
}
