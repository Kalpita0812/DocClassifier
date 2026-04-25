package com.example.hybridfl.network

import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.POST
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient

// Request payload
data class FLUpdatePayload(
    val counts: Map<String, Int>
)

// Response model
data class FLServerResponse(
    val percentages: Map<String, Float>?,
    val fl_status: String?,
    val battery: Float?,
    val compute: Int?
)

interface FLEndpoint {
    @POST("predict")
    suspend fun sendUpdate(@Body payload: FLUpdatePayload): Response<FLServerResponse>
}

object NetworkClient {
    private const val BASE_URL = "https://docclassifier-1.onrender.com/"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val retrofit = Retrofit.Builder()
        .baseUrl(BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val api: FLEndpoint = retrofit.create(FLEndpoint::class.java)
}
