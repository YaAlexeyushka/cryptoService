package ru.samsung.itacademy.mdev.getusdrate

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import java.math.BigDecimal

class RateCheckService : Service() {
    val handler = Handler(Looper.getMainLooper())
    var rateCheckAttempt = 0
    lateinit var startRate: BigDecimal
    lateinit var targetRate: BigDecimal
    var deltaThreshold: BigDecimal = BigDecimal.ZERO
    var previousRate: BigDecimal? = null
    var notificationId = ALERT_NOTIFICATION_ID_START
    val rateCheckInteractor = RateCheckInteractor()

    val rateCheckRunnable: Runnable = Runnable {
        if (rateCheckAttempt >= RATE_CHECK_ATTEMPTS_MAX) {
            Toast.makeText(this, "Достигнут лимит проверок ($RATE_CHECK_ATTEMPTS_MAX)", Toast.LENGTH_SHORT).show()
            stopSelf()
        } else {
            requestAndCheckRate()
        }
    }

    private fun requestAndCheckRate() {
        rateCheckAttempt++
        Log.d(TAG, "requestAndCheckRate attempt #$rateCheckAttempt")

        GlobalScope.launch(Dispatchers.Main) {
            val rate = rateCheckInteractor.requestRate()
            if (rate.isNotEmpty()) {
                val currentRate = BigDecimal(rate)
                Log.d(TAG, "currentRate = $currentRate, targetRate = $targetRate, previousRate = $previousRate")

                val prevRate = previousRate
                if (prevRate != null && deltaThreshold > BigDecimal.ZERO) {
                    val change = currentRate.subtract(prevRate)
                    val absChange = change.abs()
                    if (absChange >= deltaThreshold) {
                        val direction = if (change > BigDecimal.ZERO) "↑" else "↓"
                        val sign = if (change > BigDecimal.ZERO) "+" else ""
                        sendRateChangeNotification(direction, currentRate, sign + change.toPlainString())
                    }
                }

                previousRate = currentRate

                if ((startRate < targetRate && currentRate >= targetRate) ||
                    (startRate > targetRate && currentRate <= targetRate)) {
                    Toast.makeText(
                        this@RateCheckService,
                        "ETH достиг целевого курса: $currentRate USD",
                        Toast.LENGTH_LONG
                    ).show()
                    sendTargetReachedNotification(currentRate)
                    stopSelf()
                    return@launch
                }
            }
            handler.postDelayed(rateCheckRunnable, RATE_CHECK_INTERVAL)
        }
    }

    private fun sendRateChangeNotification(direction: String, currentRate: BigDecimal, changeStr: String) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("$direction ETH: $currentRate USD")
            .setContentText("Изменение: $changeStr USD")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        if (Build.VERSION.SDK_INT >= 21) {
            builder.setVibrate(LongArray(0))
        }

        try {
            NotificationManagerCompat.from(this).notify(notificationId++, builder.build())
        } catch (e: SecurityException) {
            Log.e(TAG, "No notification permission", e)
        }
    }

    private fun sendTargetReachedNotification(currentRate: BigDecimal) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, ALERT_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("ETH достиг целевого курса!")
            .setContentText("Текущий курс: $currentRate USD (цель: $targetRate USD)")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(this).notify(notificationId++, builder.build())
        } catch (e: SecurityException) {
            Log.e(TAG, "No notification permission", e)
        }
    }

    override fun onBind(p0: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannels()
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("CryptoTracker")
            .setContentText("Отслеживание курса ETH...")
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .build()
        startForeground(NOTIFICATION_ID, notification)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startRate = BigDecimal(intent?.getStringExtra(ARG_START_RATE) ?: "0")
        targetRate = BigDecimal(intent?.getStringExtra(ARG_TARGET_RATE) ?: "0")
        val deltaStr = intent?.getStringExtra(ARG_DELTA)
        deltaThreshold = try {
            if (!deltaStr.isNullOrEmpty()) BigDecimal(deltaStr) else BigDecimal.ZERO
        } catch (e: NumberFormatException) {
            BigDecimal.ZERO
        }
        previousRate = startRate

        Log.d(TAG, "onStartCommand startRate=$startRate targetRate=$targetRate delta=$deltaThreshold")

        handler.post(rateCheckRunnable)

        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(rateCheckRunnable)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)

            val serviceChannel = NotificationChannel(
                CHANNEL_ID,
                "Фоновое отслеживание",
                NotificationManager.IMPORTANCE_LOW
            )
            manager.createNotificationChannel(serviceChannel)

            val alertChannel = NotificationChannel(
                ALERT_CHANNEL_ID,
                "Уведомления об изменении курса",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Уведомления при изменении курса на заданную величину"
            }
            manager.createNotificationChannel(alertChannel)
        }
    }

    companion object {
        const val TAG = "RateCheckService"
        const val RATE_CHECK_INTERVAL = 5000L
        const val RATE_CHECK_ATTEMPTS_MAX = 100
        const val CHANNEL_ID = "crypto_rate_channel"
        const val ALERT_CHANNEL_ID = "crypto_alert_channel"
        const val NOTIFICATION_ID = 1
        const val ALERT_NOTIFICATION_ID_START = 100

        const val ARG_START_RATE = "ARG_START_RATE"
        const val ARG_TARGET_RATE = "ARG_TARGET_RATE"
        const val ARG_DELTA = "ARG_DELTA"

        fun startService(context: Context, startRate: String, targetRate: String, delta: String) {
            val intent = Intent(context, RateCheckService::class.java).apply {
                putExtra(ARG_START_RATE, startRate)
                putExtra(ARG_TARGET_RATE, targetRate)
                putExtra(ARG_DELTA, delta)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            context.stopService(Intent(context, RateCheckService::class.java))
        }
    }
}
