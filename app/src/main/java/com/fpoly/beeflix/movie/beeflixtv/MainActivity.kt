package com.fpoly.beeflix.movie.beeflixtv

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.appcompat.app.AppCompatActivity
import com.fpoly.beeflix.movie.beeflixtv.databinding.ActivityMainBinding

import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.security.KeyStore
import java.security.SecureRandom
import java.security.cert.CertificateFactory
import javax.net.ssl.SSLContext
import javax.net.ssl.TrustManagerFactory
import org.java_websocket.client.WebSocketClient
import org.java_websocket.handshake.ServerHandshake
import org.java_websocket.drafts.Draft_6455
import java.net.URI

/**
 * Loads [MainFragment].
 */
class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private var ws: WebSocketClient? = null
    private var code: String? = null
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        registerTV()
    }

    private fun registerTV() {
        val api = RetrofitClient.getClient().create(ApiService::class.java)
        val call = api.registerTV()

        call.enqueue(object : Callback<RegisterResponse> {
            override fun onResponse(
                call: Call<RegisterResponse>,
                response: Response<RegisterResponse>
            ) {
                if (response.isSuccessful && response.body() != null) {
                    val res = response.body()!!
                    code = res.code

                    runOnUiThread {
                        binding.tvCode.text = res.code
                        binding.tvStatus.text = "📺 Waiting for mobile..."
                    }

                    Log.i("BeeFlixTV", "✅ TV Registered: ${res.code}")
                    openWebSocket(res.wsUrl, res.code)
                } else {
                    runOnUiThread {
                        binding.tvStatus.text = "❌ Register failed: ${response.code()}"
                    }
                }
            }

            override fun onFailure(call: Call<RegisterResponse>, t: Throwable) {
                runOnUiThread {
                    binding.tvStatus.text = "❌ Network error: ${t.message}"
                }
                Log.e("BeeFlixTV", "Register error", t)
            }
        })
    }

    //    private fun openWebSocket(wsUrl: String, code: String) {
//        try {
//            val uri = URI(wsUrl)
//
//            // ✅ Dùng SSLContext đã cấu hình từ fullchain.pem
//            val sslContext = getCustomSslContext()
//
//            // ⚙️ Khởi tạo WebSocketClient với Draft_6455
//            ws = object : WebSocketClient(uri, Draft_6455()) {
//                override fun onOpen(handshakedata: ServerHandshake?) {
//                    Log.i("BeeFlixTV", "✅ WebSocket connected (secure)")
//                    send("""{"action":"join_tv","code":"$code"}""")
//                    runOnUiThread {
//                        binding.tvStatus.text = "🟢 Connected to server"
//                    }
//                }
//
//                override fun onMessage(message: String?) {
//                    if (message.isNullOrEmpty()) return
//                    Log.i("BeeFlixTV", "📩 WS message: $message")
//
//                    try {
//                        val json = JSONObject(message)
//                        when (json.optString("type")) {
//                            "mobile_connected" -> {
//                                runOnUiThread {
//                                    binding.tvStatus.text = "📱 Mobile connected!"
//                                }
//                            }
//
//                            "play_video" -> {
//                                val link = json.getString("link")
//                                val title = json.optString("title", "Unknown")
//                                Log.i("BeeFlixTV", "🎬 Play video: $title ($link)")
//                                runOnUiThread {
//                                    val intent =
//                                        Intent(this@MainActivity, PlayerActivity::class.java)
//                                    intent.putExtra("VIDEO_URL", link)
//                                    intent.putExtra("VIDEO_TITLE", title)
//                                    startActivity(intent)
//                                }
//                            }
//
//                            "command" -> {
//                                Log.i("BeeFlixTV", "🧭 Command: ${json.optJSONObject("payload")}")
//                            }
//                        }
//                    } catch (e: Exception) {
//                        Log.e("BeeFlixTV", "💥 Parse error: ${e.message}")
//                    }
//                }
//
//                override fun onClose(code: Int, reason: String?, remote: Boolean) {
//                    Log.w("BeeFlixTV", "❌ WebSocket closed: $reason")
//                    runOnUiThread {
//                        binding.tvStatus.text = "⚠️ Disconnected"
//                    }
//                }
//
//                override fun onError(ex: Exception?) {
//                    Log.e("BeeFlixTV", "💥 WebSocket error: ${ex?.message}", ex)
//                    runOnUiThread {
//                        binding.tvStatus.text = "❌ WS error: ${ex?.message}"
//                    }
//                }
//            }
//
//            // 🧠 Áp dụng SSL cho WebSocket
//            ws?.setSocketFactory(sslContext.socketFactory)
//            ws?.connect()
//
//        } catch (e: Exception) {
//            Log.e("BeeFlixTV", "⚠️ Error creating WebSocket", e)
//            runOnUiThread {
//                binding.tvStatus.text = "❌ Cannot connect WebSocket"
//            }
//        }
//    }
    private fun openWebSocket(wsUrl: String, code: String) {
        val sslContext = getCustomSslContext()
        CastWebSocketManager.connect(applicationContext, wsUrl, code, sslContext)
    }

    private fun getCustomSslContext(): SSLContext {
        val cf = CertificateFactory.getInstance("X.509")
        val caInput = resources.openRawResource(R.raw.fullchain) // fullchain.pem
        val ca = cf.generateCertificate(caInput)
        caInput.close()

        val keyStore = KeyStore.getInstance(KeyStore.getDefaultType())
        keyStore.load(null, null)
        keyStore.setCertificateEntry("ca", ca)

        val tmf = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm())
        tmf.init(keyStore)

        val sslContext = SSLContext.getInstance("TLS")
        sslContext.init(null, tmf.trustManagers, SecureRandom())
        return sslContext
    }


}