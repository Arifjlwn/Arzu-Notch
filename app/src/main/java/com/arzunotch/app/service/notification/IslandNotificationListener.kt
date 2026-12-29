package com.arzunotch.app.service.notification

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.arzunotch.app.core.media.BitmapColorHelper
import com.arzunotch.app.features.island.IslandActionItem
import com.arzunotch.app.features.island.IslandController
import com.arzunotch.app.features.island.IslandSystemBridge
import com.arzunotch.app.features.island.MediaInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class IslandNotificationListener : NotificationListenerService(), IslandSystemBridge {

    private var mediaSessionManager: MediaSessionManager? = null
    private var activeController: MediaController? = null
    private var listenerComponent: ComponentName? = null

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
            IslandController.viewModel.updateMedia(null)
        }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        IslandController.viewModel.attachBridge(this)
        listenerComponent = ComponentName(this, IslandNotificationListener::class.java)
        mediaSessionManager = getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        try {
            val component = listenerComponent ?: return
            mediaSessionManager?.addOnActiveSessionsChangedListener(sessionsListener, component)
            val controllers = mediaSessionManager?.getActiveSessions(component)
            bindBestMediaController(controllers)
        } catch (_: Exception) { }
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
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
        if (notification.category == Notification.CATEGORY_TRANSPORT) return
        if (sbn.isOngoing) return

        val extras = notification.extras ?: return
        var rawTitle = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        var text = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim()
            ?.takeIf { it.isNotEmpty() }
            ?: extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()

        // Parsing MessagingStyle biar WA/Telegram rapi (nama pengirim + pesan asli)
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

        val parsedActions = notification.actions.orEmpty().mapIndexedNotNull { index, action ->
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
        }.take(3)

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
        IslandController.viewModel.onNotificationRemoved(sbn?.key)
    }

    override fun onMediaPlayPause() {
        val controller = activeController ?: return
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
        val metadata = controller?.metadata
        if (controller == null || metadata == null) {
            IslandController.viewModel.updateMedia(null)
            return
        }

        val pb = controller.playbackState
        val isPlaying = pb?.state == PlaybackState.STATE_PLAYING ||
            pb?.state == PlaybackState.STATE_BUFFERING
        val duration = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)
        val rawPos = pb?.position ?: 0L
        val lastUpdate = pb?.lastPositionUpdateTime ?: 0L
        val speed = pb?.playbackSpeed ?: 1f
        val computedPos = if (isPlaying && lastUpdate > 0L) {
            (rawPos + ((SystemClock.elapsedRealtime() - lastUpdate) * speed).toLong()).coerceIn(0L, duration.takeIf { it > 0L } ?: Long.MAX_VALUE)
        } else {
            rawPos.coerceAtLeast(0L)
        }

        val art = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val accentHex = BitmapColorHelper.extractAccentColorHex(art, 0xFF4ADE80)
        val title = metadata.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        val artist = metadata.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty()

        IslandController.viewModel.updateMedia(
            MediaInfo(
                title = title,
                artist = artist,
                albumArt = art,
                accentColorHex = accentHex,
                isPlaying = isPlaying,
                positionMs = computedPos,
                durationMs = duration,
                packageName = controller.packageName
            )
        )
    }

    private fun teardownMedia() {
        try {
            mediaSessionManager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) { }
        activeController?.unregisterCallback(mediaCallback)
        activeController = null
    }
}