package de.schenkei.mobileterminal

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import de.schenkei.mobileterminal.data.HostRepository
import de.schenkei.mobileterminal.data.ThemeRepository
import de.schenkei.mobileterminal.session.SessionManager

/**
 * App-Singleton. Haelt langlebige Dependencies (SessionManager, Repositories).
 * Wir verzichten vorerst auf Hilt — Manual-DI reicht, bis mehrere Module dazu kommen.
 */
class MobileTerminalApp : Application() {

    lateinit var sessionManager: SessionManager
        private set

    lateinit var hostRepository: HostRepository
        private set

    lateinit var themeRepository: ThemeRepository
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        hostRepository = HostRepository(applicationContext)
        themeRepository = ThemeRepository(applicationContext)
        sessionManager = SessionManager(applicationContext)
        ensureNotificationChannel()
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            SESSION_CHANNEL_ID,
            getString(R.string.session_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = getString(R.string.session_channel_description)
            setShowBadge(false)
        }
        nm.createNotificationChannel(channel)
    }

    companion object {
        const val SESSION_CHANNEL_ID = "mt.session"

        private lateinit var instance: MobileTerminalApp
        fun get(): MobileTerminalApp = instance
    }
}
