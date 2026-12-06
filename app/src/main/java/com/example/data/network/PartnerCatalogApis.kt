package com.example.data.network

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class OnePieceApiCard(
    @Json(name = "card_id") val cardId: String? = null,
    @Json(name = "card_name") val cardName: String? = null,
    @Json(name = "set_name") val setName: String? = null,
    @Json(name = "market_price") val marketPrice: Double? = null,
    @Json(name = "card_image") val cardImage: String? = null,
    @Json(name = "rarity") val rarity: String? = null
)

interface OnePieceTcgApiService {
    @GET("sets/{setId}/")
    suspend fun fetchSetCards(@Path("setId") setId: String = "OP05"): List<OnePieceApiCard>

    companion object {
        fun create(): OnePieceTcgApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl("https://optcgapi.com/api/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(OnePieceTcgApiService::class.java)
        }
    }
}

@JsonClass(generateAdapter = true)
data class SportsCardsProResponse(
    val status: String? = null,
    val products: List<SportsCardsProProduct> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SportsCardsProProduct(
    val id: String? = null,
    @Json(name = "product-name") val productName: String? = null,
    @Json(name = "console-name") val consoleName: String? = null,
    @Json(name = "loose-price") val loosePriceCents: Long? = null,
    @Json(name = "graded-price") val gradedPriceCents: Long? = null,
    @Json(name = "manual-only-price") val psa10PriceCents: Long? = null
)

interface SportsCardsProApiService {
    @GET("products")
    suspend fun searchProducts(
        @Query("t") token: String,
        @Query("q") query: String
    ): SportsCardsProResponse

    companion object {
        fun create(): SportsCardsProApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(8, TimeUnit.SECONDS)
                .build()
            val moshi = Moshi.Builder()
                .addLast(KotlinJsonAdapterFactory())
                .build()
            return Retrofit.Builder()
                .baseUrl("https://www.sportscardspro.com/api/")
                .client(client)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
                .create(SportsCardsProApiService::class.java)
        }
    }
}
