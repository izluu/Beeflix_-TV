package com.fpoly.beeflix.movie.beeflixtv

import android.content.Context
import android.content.Intent
import android.util.Log
import com.fpoly.beeflix.movie.beeflixtv.PlayerActivity
import org.java_websocket.client.WebSocketClient
import org.java_websocket.drafts.Draft_6455
import org.java_websocket.handshake.ServerHandshake
import org.json.JSONObject
import java.net.URI
import javax.net.ssl.SSLContext

object CastWebSocketManager {
    private var ws: WebSocketClient? = null
    var isConnected = false

    fun connect(context: Context, wsUrl: String, code: String, sslContext: SSLContext) {
        if (ws != null && ws!!.isOpen) return // tránh reconnect liên tục

        val uri = URI(wsUrl)
        ws = object : WebSocketClient(uri, Draft_6455()) {

            override fun onOpen(handshakedata: ServerHandshake?) {
                Log.i("BeeFlixTV", "✅ WebSocket connected (persistent)")
                send("""{"action":"join_tv","code":"$code"}""")
                isConnected = true
            }

            override fun onMessage(message: String?) {
                if (message.isNullOrEmpty()) return
                Log.i("BeeFlixTV", "📩 Message: $message")

                try {
                    val json = JSONObject(message)
                    when (json.optString("type")) {
                        "play_video" -> {
                            val link = json.getString("link")
                            val title = json.optString("title", "Unknown")

                            Log.i("BeeFlixTV", "🎬 Nhận play_video: $title ($link)")

                            val intent = Intent(context, PlayerActivity::class.java).apply {
                                putExtra("VIDEO_URL", link)
                                putExtra("VIDEO_TITLE", title)
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }

                            context.startActivity(intent)
                        }

                    }
                } catch (e: Exception) {
                    Log.e("BeeFlixTV", "❌ Error parsing: ${e.message}")
                }
            }

            override fun onClose(code: Int, reason: String?, remote: Boolean) {
                Log.w("BeeFlixTV", "⚠️ WebSocket closed: $reason")
                isConnected = false
            }

            override fun onError(ex: Exception?) {
                Log.e("BeeFlixTV", "❌ WebSocket error: ${ex?.message}", ex)
                isConnected = false
            }
        }

        ws?.setSocketFactory(sslContext.socketFactory)
        ws?.connect()
    }

    fun disconnect() {
        try {
            ws?.close()
            ws = null
            isConnected = false
        } catch (e: Exception) {
            Log.e("BeeFlixTV", "⚠️ Error closing socket: ${e.message}")
        }
    }
}