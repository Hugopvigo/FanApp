package com.mediatracker

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.StrictMode
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.mediatracker.BuildConfig
import dagger.hilt.android.HiltAndroidApp
import okio.Path.Companion.toOkioPath
import timber.log.Timber

@HiltAndroidApp
class MediaTrackerApp : Application(), SingletonImageLoader.Factory {
    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .penaltyLog()
                    .build(),
            )
            Timber.plant(Timber.DebugTree())
            FirebaseCrashlytics.getInstance().isCrashlyticsCollectionEnabled = true
        }
        createNotificationChannels()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .crossfade(true)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.25).build() }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("image_cache").toOkioPath())
                .maxSizeBytes(64L * 1024 * 1024)
                .build()
        }
        .build()

    private fun createNotificationChannels() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val pushChannel = NotificationChannel(
            CHANNEL_PUSH,
            "FanApp Notifications",
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = "Push notifications from FanApp"
        }

        val achievementsChannel = NotificationChannel(
            CHANNEL_ACHIEVEMENTS,
            "Achievements",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Achievement unlocked notifications"
            enableVibration(true)
        }

        val streaksChannel = NotificationChannel(
            CHANNEL_STREAKS,
            "Streaks",
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = "Streak milestone notifications"
            enableVibration(true)
        }

        val systemChannel = NotificationChannel(
            CHANNEL_SYSTEM,
            "System",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "System and app updates"
        }

        manager.createNotificationChannels(
            listOf(pushChannel, achievementsChannel, streaksChannel, systemChannel)
        )
    }

    companion object {
        const val CHANNEL_PUSH = "fanapp_push"
        const val CHANNEL_ACHIEVEMENTS = "fanapp_achievements"
        const val CHANNEL_STREAKS = "fanapp_streaks"
        const val CHANNEL_SYSTEM = "fanapp_system"
    }
}
