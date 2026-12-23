package now.waterdamagerepair.leaktest

import android.Manifest
import android.app.AlarmManager
import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ActivityNotFoundException
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        val channel = NotificationChannel(Clock.CHANNEL, getString(R.string.channel), NotificationManager.IMPORTANCE_HIGH)
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }
}

/** The two clocks of the app: the time between two meter readings, and the ten minutes of a toilet test. */
enum class Clock(val title: Int, val body: Int) {
    METER(R.string.note_meter_title, R.string.note_meter_body),
    TOILET(R.string.note_toilet_title, R.string.note_toilet_body);

    private fun intent(context: Context, flags: Int) = PendingIntent.getBroadcast(
        context, ordinal, Intent(context, ClockReceiver::class.java).putExtra(WHICH, ordinal), flags or PendingIntent.FLAG_IMMUTABLE,
    )

    /** Android may run it some minutes late to save the battery: the arithmetic uses the real time, so a late reading is as good. */
    fun set(context: Context, at: Long) {
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, intent(context, PendingIntent.FLAG_UPDATE_CURRENT)!!)
    }

    fun cancel(context: Context) {
        intent(context, PendingIntent.FLAG_NO_CREATE)?.let { context.getSystemService(AlarmManager::class.java).cancel(it) }
        context.getSystemService(NotificationManager::class.java).cancel(ordinal)
    }

    companion object {
        const val CHANNEL = "timers"
        const val WHICH = "which"
        fun allowed(context: Context) = Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }
}

class ClockReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val clock = Clock.entries.getOrNull(intent.getIntExtra(Clock.WHICH, -1)) ?: return
        if (!Clock.allowed(context) || Shown.now) return
        val open = Intent(context, MainActivity::class.java).putExtra(Clock.WHICH, clock.ordinal)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val note = NotificationCompat.Builder(context, Clock.CHANNEL)
            .setSmallIcon(R.drawable.ic_note)
            .setColor(context.getColor(R.color.brand))
            .setContentTitle(context.getString(clock.title))
            .setContentText(context.getString(clock.body))
            .setStyle(NotificationCompat.BigTextStyle().bigText(context.getString(clock.body)))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(PendingIntent.getActivity(context, clock.ordinal, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
            .setAutoCancel(true)
            .build()
        context.getSystemService(NotificationManager::class.java).notify(clock.ordinal, note)
    }
}

/** Whether the app is on the screen, where its own clock already says that the time is up. */
object Shown { @Volatile var now = false }

object Brand {
    const val EMAIL = "hello@waterdamagerepair.now"

    /** A page of waterdamagerepair.now, marked as opened from this app. */
    fun page(path: String, place: String): Uri = "https://waterdamagerepair.now$path".toUri().buildUpon()
        .appendQueryParameter("utm_source", "android_leak_app")
        .appendQueryParameter("utm_medium", "app")
        .appendQueryParameter("utm_campaign", place)
        .build()
}

/** Opens a page of our site in the reader's own browser. */
fun Context.browse(page: Uri) {
    try {
        startActivity(Intent(Intent.ACTION_VIEW, page))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, getString(R.string.no_browser, page.host), Toast.LENGTH_LONG).show()
    }
}

fun Context.write() {
    try {
        startActivity(Intent(Intent.ACTION_SENDTO, "mailto:${Brand.EMAIL}?subject=Leak%20Detector%20${BuildConfig.VERSION_NAME}".toUri()))
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(this, Brand.EMAIL, Toast.LENGTH_LONG).show()
    }
}

fun Context.share(title: String, text: String) {
    val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(send, title))
}
