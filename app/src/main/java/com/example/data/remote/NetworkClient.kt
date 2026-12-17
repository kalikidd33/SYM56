package com.example.data.remote

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

object NetworkClient {

  private val userAgentInterceptor = Interceptor { chain ->
    val request = chain.request().newBuilder()
      .header("User-Agent", "DocketPulse/1.0 (Android Public Records Explorer)")
      .header("Accept", "application/json")
      .build()
    chain.proceed(request)
  }

  private val loggingInterceptor = HttpLoggingInterceptor().apply {
    level = HttpLoggingInterceptor.Level.BASIC
  }

  private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
    .addInterceptor(userAgentInterceptor)
    .addInterceptor(loggingInterceptor)
    .connectTimeout(15, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .build()

  private val moshi: Moshi = Moshi.Builder()
    .addLast(KotlinJsonAdapterFactory())
    .build()

  val fbiWantedApi: FbiWantedApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://api.fbi.gov/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(FbiWantedApi::class.java)
  }

  val interpolApi: InterpolApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://ws-public.interpol.int/")
      .client(okHttpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(InterpolApi::class.java)
  }

  val dynamicOpenDataApi: DynamicOpenDataApi by lazy {
    Retrofit.Builder()
      .baseUrl("https://data.cityofchicago.org/")
      .client(okHttpClient)
      .build()
      .create(DynamicOpenDataApi::class.java)
  }
}
