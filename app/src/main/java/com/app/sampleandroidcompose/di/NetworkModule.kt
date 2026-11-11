package com.app.sampleandroidcompose.di

import android.util.Log
import com.app.sampleandroidcompose.BuildConfig
import com.app.sampleandroidcompose.data.services.AppService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    private const val BASE_URL = "https://comicvine.gamespot.com/api/"

    private const val TIMEOUT_SEC = 60L

    //Key names
    private const val USER_AGENT_KEY = "User-Agent"
    private const val ACCEPT_KEY = "Accept"

    //Key values
    // Comic Vine blocks generic User-Agents, so identify the app specifically
    private const val USER_AGENT_VALUE = "SampleAndroidCompose/1.0 (Android)"
    private const val ACCEPT_VALUE = "application/json"

    private val API_KEY_REGEX = Regex("api_key=[^&\\s]+")


    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor {
        // Redact the API key so it never appears in logcat
        return HttpLoggingInterceptor { message ->
            Log.d("OkHttp", message.replace(API_KEY_REGEX, "api_key=REDACTED"))
        }.setLevel(
            if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC
            else HttpLoggingInterceptor.Level.NONE
        )
    }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        logging: HttpLoggingInterceptor
    ): OkHttpClient {
        val okHttpClient = OkHttpClient.Builder()
            .readTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
            .connectTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
            .addInterceptor { chain: Interceptor.Chain ->
                val original = chain.request()
                val url = original.url.newBuilder()
                    .addQueryParameter("api_key", BuildConfig.COMIC_VINE_API_KEY)
                    .addQueryParameter("format", "json")
                    .build()
                val request = original.newBuilder()
                    .url(url)
                    .header(USER_AGENT_KEY, USER_AGENT_VALUE)
                    .header(ACCEPT_KEY, ACCEPT_VALUE)
                    .build()
                chain.proceed(request)
            }


        okHttpClient.addInterceptor(logging)

        return okHttpClient.build()
    }


    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        // The envelope also has fields we don't model (limit, offset, version, ...). Gson skipped
        // unknown keys silently; kotlinx.serialization throws unless told to ignore them
        ignoreUnknownKeys = true
    }

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        return Retrofit.Builder()
            .client(okHttpClient)
            .baseUrl(BASE_URL)
            .addConverterFactory(json.asConverterFactory(ACCEPT_VALUE.toMediaType()))
            .build()
    }


    @Provides
    fun providesQuoteService(retrofit: Retrofit): AppService {
        return retrofit.create(AppService::class.java)
    }
}
