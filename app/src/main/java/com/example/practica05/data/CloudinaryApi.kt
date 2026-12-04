package com.example.practica05.data

import com.google.gson.annotations.SerializedName
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

data class CloudinaryRespuesta(
    @SerializedName("secure_url") val secureUrl: String? = null
)

interface CloudinaryApi {
    @Multipart
    @POST("v1_1/xjg1em4o/image/upload")
    suspend fun subir(
        @Part archivo: MultipartBody.Part,
        @Part("upload_preset") preset: RequestBody
    ): CloudinaryRespuesta
}

object CloudinaryClient {
    val api: CloudinaryApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.cloudinary.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(CloudinaryApi::class.java)
    }
}