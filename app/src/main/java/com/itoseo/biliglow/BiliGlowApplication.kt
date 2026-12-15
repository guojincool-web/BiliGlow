package com.itoseo.biliglow

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.EventListener
import coil.request.ErrorResult
import coil.request.ImageRequest
import com.itoseo.biliglow.data.AppGraph
import com.itoseo.biliglow.data.BILI_USER_AGENT
import com.itoseo.biliglow.data.PreferIpv4Dns
import java.util.concurrent.TimeUnit
import okhttp3.Dispatcher
import okhttp3.OkHttpClient

class BiliGlowApplication : Application(), ImageLoaderFactory {
    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }

    override fun newImageLoader(): ImageLoader {
        val builder = ImageLoader.Builder(this)
            .okHttpClient {
            OkHttpClient.Builder()
                .dispatcher(
                    Dispatcher().apply {
                        maxRequests = 64
                        maxRequestsPerHost = 32
                    },
                )
                .dns(PreferIpv4Dns)
                .retryOnConnectionFailure(true)
                .connectTimeout(8, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .callTimeout(24, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    var failure: java.io.IOException? = null
                    var attempt = 0
                    while (attempt < 2) {
                        try {
                            return@addInterceptor chain.proceed(chain.request())
                        } catch (error: java.io.IOException) {
                            failure = error
                            attempt += 1
                        }
                    }
                    throw failure ?: java.io.IOException("image request failed")
                }
                .addInterceptor { chain ->
                    val original = chain.request()
                    val builder = original.newBuilder()
                        .header("User-Agent", BILI_USER_AGENT)
                        .header("Referer", "https://www.bilibili.com/")
                    chain.proceed(builder.build())
                }
                .build()
            }
            .crossfade(false)
            .respectCacheHeaders(false)
            .bitmapConfig(Bitmap.Config.RGB_565)
        if (BuildConfig.DEBUG) {
            builder.eventListener(
                object : EventListener {
                    override fun onError(request: ImageRequest, result: ErrorResult) {
                        Log.w("BiliGlowImage", "${request.data} -> ${result.throwable}", result.throwable)
                    }
                },
            )
        }
        return builder.build()
    }
}
