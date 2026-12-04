package com.example.practica05

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST

data class LoginRequest(
    val usuario: String,
    val password: String
)

data class LoginResponse(
    val ok: Boolean,
    val operador: String? = null,
    val mensaje: String? = null
)

interface AuthApi {
    @POST("login.php")
    suspend fun login(@Body request: LoginRequest): Response<LoginResponse>

    @POST("registro.php")
    suspend fun registrar(@Body request: LoginRequest): Response<LoginResponse>
}

object RetrofitClient {
    private const val BASE_URL = "http://10.0.2.2/api_practica05/"

    val api: AuthApi by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AuthApi::class.java)
    }
}
