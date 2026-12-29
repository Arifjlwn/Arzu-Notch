package com.arzunotch.app.service.notification

import android.app.Notification
import android.app.NotificationManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.arzunotch.app.core.media.BitmapColorHelper
import com.arzunotch.app.features.island.IslandActionItem
import com.arzunotch.app.features.island.IslandController
import com.arzunotch.app.features.island.IslandSystemBridge
import com.arzunotch.app.features.island.MediaInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

class IslandNotificationListener : NotificationListenerService(), IslandSystemBridge {

    companion object {
        fun requestRebind(context: Context) {
            try {
                NotificationListenerService.requestRebind(
                    ComponentName(context, IslandNotificationListener::class.java)
                )
            } catch (_: Exception) { }
        }
    }

    private val listenerScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaSyncJob: Job? = null

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var listenerComponent: ComponentName? = null

    private val mediaArtCache = ConcurrentHashMap<String, Bitmap>()
    private val mediaTitleCache = ConcurrentHashMap<String, String>()
    private val mediaArtistCache = ConcurrentHashMap<String, String>()

    private val countRegex = Regex("""\s*\((\d+)\s+(?:messages?|pesan)\)$""", RegexOption.IGNORE_CASE)
    private val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindBestMediaController(controllers)
    }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            pushCurrentMedia()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushCurrentMedia()
        }

        override fun onSessionDestroyed() {
            activeController?.unregisterCallback(this)
            activeController = null
            refreshActiveMediaSessions()
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        IslandController.viewModel.ensureLoaded(this)
        IslandController.viewModel.attachBridge(this)
        listenerComponent = ComponentName(this, IslandNotificationListener::class.java)
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        try {
            val component = listenerComponent ?: return
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, component)
        } catch (_: Exception) { }

        refreshActiveMediaSessions()
        startMediaSyncLoop()
    }

    override fun onListenerDisconnected() {
        teardownMedia()
        IslandController.viewModel.detachBridge(this)
        super.onListenerDisconnected()
    }

    override fun onDestroy() {
        teardownMedia()
        IslandController.viewModel.detachBridge(this)
        super.onDestroy()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val notification = sbn.notification ?: return
        val extras = notification.extras ?: return

        // Tangkap MediaSession dari notifikasi musik SEBELUM filter ongoing/category
        val mediaToken = extractMediaToken(notification)
        if (mediaToken != null || notification.category == Notification.CATEGORY_TRANSPORT) {
            cacheMediaNotificationMeta(sbn.packageName, notification)
            if (mediaToken != null) {
                try {
                    val controller = MediaController(this, mediaToken)
                    bindControllerIfBetter(controller)
                } catch (_: Exception) { }
            }
            pushCurrentMedia()
            return
        }

        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (sbn.isOngoing) return

        // Filter notifikasi silent/rendah yang bikin notch berantakan
        val ranking = Ranking()
        val hasRanking = try {
            currentRanking?.getRanking(sbn.key, ranking) == true
        } catch (_: Exception) {
            false
        }
        if (hasRanking && ranking.importance < NotificationManager.IMPORTANCE_DEFAULT) return

        var rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        var text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        val messagingStyle = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        if (messagingStyle != null && messagingStyle.messages.isNotEmpty()) {
            val latestMsg = messagingStyle.messages.last()
            val convTitle = messagingStyle.conversationTitle?.toString()?.trim().orEmpty()
            val senderName = latestMsg.person?.name?.toString()?.trim().orEmpty()
            val msgText = latestMsg.text?.toString()?.trim().orEmpty()

            if (convTitle.isNotEmpty()) {
                rawTitle = convTitle
                if (senderName.isNotEmpty() && msgText.isNotEmpty()) {
                    text = "$senderName: $msgText"
                } else if (msgText.isNotEmpty()) {
                    text = msgText
                }
            } else if (senderName.isNotEmpty()) {
                rawTitle = senderName
                if (msgText.isNotEmpty()) text = msgText
            }
        }

        if (rawTitle.isEmpty()) return

        val lowerText = text.lowercase(Locale.ROOT)
        if (lowerText.contains("checking for new messages") ||
            lowerText.contains("whatsapp web is currently active") ||
            lowerText.contains("running in the background")
        ) {
            return
        }

        var badgeCount = ""
        val countMatch = countRegex.find(rawTitle)
        if (countMatch != null) {
            badgeCount = countMatch.groupValues[1]
            rawTitle = rawTitle.removeRange(countMatch.range).trim()
        }

        val appIcon = try {
            BitmapColorHelper.safeDrawableToBitmap(packageManager.getApplicationIcon(sbn.packageName))
        } catch (_: Exception) {
            BitmapColorHelper.safeIconToBitmap(this, notification.smallIcon)
        }
        val largeIcon = BitmapColorHelper.safeIconToBitmap(this, notification.getLargeIcon())
        val accentHex = BitmapColorHelper.extractAccentColorHex(appIcon ?: largeIcon, 0xFF6EA8FF)
        val ts = if (sbn.postTime > 0L) timeFormat.format(Date(sbn.postTime)) else ""

        val parsedActions = notification.actions.orEmpty()
            .filter {
                val lbl = it.title?.toString()?.trim().orEmpty().lowercase(Locale.ROOT)
                lbl.isNotEmpty() && lbl != "switch account" && lbl != "ganti akun"
            }
            .mapIndexedNotNull { index, action ->
                val label = action.title?.toString()?.trim().orEmpty()
                if (label.isEmpty() || action.actionIntent == null) return@mapIndexedNotNull null
                val remotes = action.remoteInputs?.toList().orEmpty()
                IslandActionItem(
                    id = index,
                    label = label,
                    isReply = remotes.isNotEmpty(),
                    pendingIntent = action.actionIntent,
                    remoteInputs = remotes
                )
            }
            .take(3)

        IslandController.viewModel.showNotification(
            title = rawTitle,
            subtitle = text,
            packageName = sbn.packageName,
            key = sbn.key,
            contentIntent = notification.contentIntent,
            appIcon = appIcon,
            largeIcon = largeIcon,
            timestamp = ts,
            badgeCount = badgeCount,
            accentColorHex = accentHex,
            actions = parsedActions
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn != null && sbn.packageName == activeController?.packageName) {
            refreshActiveMediaSessions()
        }
        IslandController.viewModel.onNotificationRemoved(sbn?.key)
    }

    override fun onMediaPlayPause() {
        val controller = activeController ?: run {
            refreshActiveMediaSessions()
            activeController
        } ?: return
        val state = controller.playbackState?.state
        if (state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING) {
            controller.transportControls.pause()
        } else {
            controller.transportControls.play()
        }
    }

    override fun onMediaNext() {
        activeController?.transportControls?.skipToNext()
    }

    override fun onMediaPrev() {
        activeController?.transportControls?.skipToPrevious()
    }

    override fun onMediaSeek(positionMs: Long) {
        activeController?.transportControls?.seekTo(positionMs)
    }

    override fun onCancelSystemNotification(key: String) {
        try {
            cancelNotification(key)
        } catch (_: Exception) { }
    }

    private fun startMediaSyncLoop() {
        mediaSyncJob?.cancel()
        mediaSyncJob = listenerScope.launch {
            while (true) {
                delay(2500L)
                refreshActiveMediaSessions()
            }
        }
    }

    private fun refreshActiveMediaSessions() {
        val list = ArrayList<MediaController>()
        try {
            val component = listenerComponent
            if (component != null) {
                mediaSessionManager?.getActiveSessions(component)?.let { list.addAll(it) }
            }
        } catch (_: Exception) { }

        // Fallback baca langsung dari activeNotifications (Spotify / YT Music / HyperOS)
        try {
            activeNotifications?.forEach { sbn ->
                val notif = sbn.notification ?: return@forEach
                val token = extractMediaToken(notif) ?: return@forEach
                cacheMediaNotificationMeta(sbn.packageName, notif)
                if (list.none { it.sessionToken == token }) {
                    try {
                        list.add(MediaController(this, token))
                    } catch (_: Exception) { }
                }
            }
        } catch (_: Exception) { }

        bindBestMediaController(list)
    }

    private fun bindControllerIfBetter(candidate: MediaController) {
        val current = activeController
        val candPlaying = candidate.playbackState?.state == PlaybackState.STATE_PLAYING
        val currPlaying = current?.playbackState?.state == PlaybackState.STATE_PLAYING
        if (current == null || candPlaying || !currPlaying) {
            if (current?.sessionToken != candidate.sessionToken) {
                current?.unregisterCallback(mediaCallback)
                activeController = candidate
                activeController?.registerCallback(mediaCallback)
            }
        }
    }

    private fun bindBestMediaController(controllers: List<MediaController>?) {
        val chosen = controllers?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_BUFFERING
        } ?: controllers?.firstOrNull {
            it.metadata != null
        }

        if (chosen?.sessionToken == activeController?.sessionToken) {
            pushCurrentMedia()
            return
        }

        activeController?.unregisterCallback(mediaCallback)
        activeController = chosen
        activeController?.registerCallback(mediaCallback)
        pushCurrentMedia()
    }

    private fun pushCurrentMedia() {
        val controller = activeController
        if (controller == null) {
            IslandController.viewModel.updateMedia(null)
            return
        }

        val metadata = controller.metadata
        val pkg = controller.packageName
        val pb = controller.playbackState
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING ||
            pb?.state == PlaybackState.STATE_BUFFERING

        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf { it.isNotBlank() }
            ?: mediaTitleCache[pkg].orEmpty()
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
            ?: mediaArtistCache[pkg].orEmpty()

        if (title.isBlank()) {
            IslandController.viewModel.updateMedia(null)
            return
        }

        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
        val rawPos = pb?.position ?: 0L
        val lastUpdate = pb?.lastPositionUpdateTime ?: 0L
        val speed = pb?.playbackSpeed ?: 1f
        val computedPos = if (isPlaying && lastUpdate > 0L) {
            val delta = ((SystemClock.elapsedRealtime() - lastUpdate) * speed).toLong()
            val max = if (duration > 0L) duration else Long.MAX_VALUE
            (rawPos + delta).coerceIn(0L, max)
        } else {
            rawPos.coerceAtLeast(0L)
        }

        val art = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
            ?: mediaArtCache[pkg]
        val accentHex = BitmapColorHelper.extractAccentColorHex(art, 0xFF4ADE80)

        IslandController.viewModel.updateMedia(
            MediaInfo(
                title = title,
                artist = artist,
                albumArt = art,
                accentColorHex = accentHex,
                isPlaying = isPlaying,
                positionMs = computedPos,
                durationMs = duration,
                packageName = pkg
            )
        )
    }

    private fun extractMediaToken(notification: Notification): MediaSession.Token? {
        val extras = notification.extras ?: return null
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
            } else {
                @Suppress("DEPRECATION")
                extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun cacheMediaNotificationMeta(pkg: String, notification: Notification) {
        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val artist = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        if (title.isNotBlank()) mediaTitleCache[pkg] = title
        if (artist.isNotBlank()) mediaArtistCache[pkg] = artist
        BitmapColorHelper.safeIconToBitmap(this, notification.getLargeIcon(), 128)?.let {
            mediaArtCache[pkg] = it
        }
    }

    private fun teardownMedia() {
        mediaSyncJob?.cancel()
        mediaSyncJob = null
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) { }
        activeController?.unregisterCallback(mediaCallback)
        activeController = null
    }
}