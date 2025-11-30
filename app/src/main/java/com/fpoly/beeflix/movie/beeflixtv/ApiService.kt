package com.fpoly.beeflix.movie.beeflixtv

import retrofit2.Call
import retrofit2.http.POST

/**
 * 🧩 ApiService - Khai báo các endpoint REST cho BeeFlix TV
 */
data class RegisterResponse(
    val message: String,
    val code: String,
    val expiresIn: Int,
    val wsUrl: String
)

interface ApiService {

    /**
     * 🟢 Gọi API đăng ký TV
     * URL đầy đủ: https://<ip>:443/api/cast/register-tv
     *
     * Response mẫu:
     * {
     *   "message": "Đăng ký mã kết nối TV thành công.",
     *   "code": "BF4721",
     *   "expiresIn": 300,
     *   "wsUrl": "wss://192.168.1.4:8081"
     * }
     */
    @POST("api/cast/register-tv")
    fun registerTV(): Call<RegisterResponse>
}