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

/**
 * Builds the networking stack with @Provides functions: objects that need a builder or setup
 * code, so Hilt can't create them from an @Inject constructor.
 *
 * The functions form a chain. Hilt reads each function's parameters and supplies them by calling
 * the matching provider first:
 *   HttpLoggingInterceptor → OkHttpClient → Retrofit (+ Json) → AppService → AppRepositoryImpl
 *
 * `object` (not class): the module holds no state, so a single static-like instance is enough.
 */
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


    /**
     * An interceptor sits between the app and the network and can inspect or change every request
     * and response. This one logs them to logcat. BASIC = the request line (method + full URL) and
     * the response status; debug builds only, since logs on a user's device are readable by anyone
     * with adb access.
     */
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

    // @Singleton matters here: an OkHttpClient owns a connection pool and thread pool, and every
    // request should share them. Creating a client per request wastes sockets and memory
    @Provides
    @Singleton
    fun provideOkHttpClient(
        logging: HttpLoggingInterceptor
    ): OkHttpClient {
        val okHttpClient = OkHttpClient.Builder()
            .readTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
            .connectTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
            .writeTimeout(TIMEOUT_SEC, TimeUnit.SECONDS)
            // Adds what every Comic Vine request needs (the API key, JSON format and headers) in
            // one place, so AppService's functions don't have to repeat them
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
                // Pass the modified request on to the next interceptor (and finally the network)
                chain.proceed(request)
            }

        // Interceptors run in the order added. Logging goes last so it logs the final request,
        // including the api_key added above (which is why the logger redacts it)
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

    // Retrofit turns the AppService interface into working HTTP calls. The converter factory
    // decodes JSON response bodies into the @Serializable data classes (and encodes request bodies)
    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient, json: Json): Retrofit {
        return Retrofit.Builder()
            .client(okHttpClient)
            .baseUrl(BASE_URL)
            .addConverterFactory(json.asConverterFactory(ACCEPT_VALUE.toMediaType()))
            .build()
    }

    // retrofit.create generates an implementation of the interface at runtime, reading its
    // annotations (@GET, @Query…). Not scoped: it's only injected into the singleton repository,
    // so it's created once anyway
    @Provides
    fun provideAppService(retrofit: Retrofit): AppService {
        return retrofit.create(AppService::class.java)
    }
}
