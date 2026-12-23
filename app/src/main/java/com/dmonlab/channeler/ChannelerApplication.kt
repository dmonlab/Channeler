package com.dmonlab.channeler

import android.app.Application
import android.os.Build
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import com.dmonlab.channeler.data.remote.FourChanClientFactory
import com.dmonlab.channeler.data.work.ArchiveSyncScheduler
import com.dmonlab.channeler.data.work.WatchSyncScheduler
import com.dmonlab.channeler.di.AppContainer
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class ChannelerApplication : Application(), ImageLoaderFactory {

    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        // Milestone 5: schedule the periodic constrained archive sync worker. Re-enqueueing
        // with UPDATE keeps the interval/constraints aligned with saved preferences.
        ArchiveSyncScheduler.schedulePeriodic(this, container.archiveSyncPreferences)
        WatchSyncScheduler.schedulePeriodic(this)
        container.applicationScope.launch {
            container.uploadMediaPreparer.cleanupOrphanedUploads(maxAgeMillis = 0L)
        }
    }

    /**
     * Coil uses its own OkHttp client for i.4cdn.org thumbnails/full-size images,
     * separate from the rate-limited API client. It shares the descriptive User-Agent so
     * CDN requests identify the app cleanly.
     */
    override fun newImageLoader(): ImageLoader {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", FourChanClientFactory.USER_AGENT)
                    .build()
                chain.proceed(request)
            }
            .build()
        return ImageLoader.Builder(this)
            .okHttpClient(client)
            .components {
                // ImageDecoder animates GIFs/WebP on API 28+; Coil's GIF decoder covers 24-27.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .crossfade(true)
            .build()
    }
}
