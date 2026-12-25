package com.example.liquidmusic

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class InstalledAppInfo(
    val packageName: String,
    val label: String,
    val isMusicApp: Boolean,
    val suggestedAccentColor: Long? = null,
    val icon: Drawable? = null,
)

object InstalledAppsProvider {

    val knownMusicPackages: Map<String, Long> = mapOf(
        "com.spotify.music" to 0xFF1DB954L,
        "com.google.android.apps.youtube.music" to 0xFFFF0033L,
        "com.google.android.youtube" to 0xFFFF2D55L,
        "com.apple.android.music" to 0xFFFA243CL,
        "com.amazon.mp3" to 0xFF25D1DAL,
        "com.jio.media.jiobeats" to 0xFF2BC5B4L,
        "com.gaana" to 0xFFE72C30L,
        "com.bsbportal.music" to 0xFFEF4444L,
        "com.soundcloud.android" to 0xFFFF5500L,
        "com.aspiro.tidal" to 0xFF38BDF8L,
        "deezer.android.app" to 0xFFA238FFL,
        "org.videolan.vlc" to 0xFFFF8800L,
        "com.maxmpz.audioplayer" to 0xFF00E5FFL,
        "in.krosbits.musicolet" to 0xFF34D399L,
        "com.sec.android.app.music" to 0xFF818CF8L,
        "au.com.shiftyjelly.pocketcasts" to 0xFFF43E37L,
        "com.hungama.myplay.activity" to 0xFFF472B6L,
        "com.resso.android" to 0xFFFF3B6BL,
        "com.anghami" to 0xFFA855F7L,
    )

    suspend fun loadApps(context: Context): List<InstalledAppInfo> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val selfPkg = context.packageName
        val musicPackages = mutableSetOf<String>().apply {
            addAll(knownMusicPackages.keys)
        }

        // 1. Discover apps declaring APP_MUSIC category.
        val appMusicIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_MUSIC)
        }
        queryIntentActivitiesCompat(pm, appMusicIntent).forEach { info ->
            musicPackages.add(info.activityInfo.packageName)
        }

        // 2. Discover apps exposing MediaBrowserService (Spotify, YouTube Music, podcasts, local players).
        val mediaBrowserIntent = Intent("android.media.browse.MediaBrowserService")
        queryIntentServicesCompat(pm, mediaBrowserIntent).forEach { info ->
            musicPackages.add(info.serviceInfo.packageName)
        }

        // 3. Discover apps handling audio/* playback.
        val audioViewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(Uri.parse("content://example/audio.mp3"), "audio/*")
        }
        queryIntentActivitiesCompat(pm, audioViewIntent).forEach { info ->
            musicPackages.add(info.activityInfo.packageName)
        }

        // 4. Collect all launchable apps (filtered to visible packages via <queries>).
        val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val launchableMap = linkedMapOf<String, InstalledAppInfo>()

        queryIntentActivitiesCompat(pm, launcherIntent).forEach { resolveInfo ->
            val pkg = resolveInfo.activityInfo.packageName
            if (pkg == selfPkg || launchableMap.containsKey(pkg)) return@forEach

            val appInfo = resolveInfo.activityInfo.applicationInfo
            val isCategoryAudio = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                appInfo.category == ApplicationInfo.CATEGORY_AUDIO

            val isMusic = pkg in musicPackages || isCategoryAudio
            val label = runCatching {
                resolveInfo.loadLabel(pm).toString().trim()
            }.getOrDefault(pkg)
            val icon = runCatching {
                resolveInfo.loadIcon(pm)
            }.getOrNull()

            launchableMap[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label.ifEmpty { pkg },
                isMusicApp = isMusic,
                suggestedAccentColor = knownMusicPackages[pkg],
                icon = icon,
            )
        }

        // Include any queried known/discovered music app even if it uses a non-standard launcher.
        musicPackages.forEach { pkg ->
            if (pkg == selfPkg || launchableMap.containsKey(pkg)) return@forEach
            val appInfo = runCatching { getAppInfoCompat(pm, pkg) }.getOrNull() ?: return@forEach
            val label = runCatching { pm.getApplicationLabel(appInfo).toString().trim() }
                .getOrDefault(pkg)
            val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()
            launchableMap[pkg] = InstalledAppInfo(
                packageName = pkg,
                label = label.ifEmpty { pkg },
                isMusicApp = true,
                suggestedAccentColor = knownMusicPackages[pkg],
                icon = icon,
            )
        }

        launchableMap.values.sortedWith(
            compareByDescending<InstalledAppInfo> { it.isMusicApp }
                .thenBy { it.label.lowercase() },
        )
    }

    private fun queryIntentActivitiesCompat(
        pm: PackageManager,
        intent: Intent,
    ) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(intent, 0)
    }

    private fun queryIntentServicesCompat(
        pm: PackageManager,
        intent: Intent,
    ) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentServices(intent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentServices(intent, 0)
    }

    private fun getAppInfoCompat(
        pm: PackageManager,
        packageName: String,
    ): ApplicationInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getApplicationInfo(packageName, 0)
    }
}
