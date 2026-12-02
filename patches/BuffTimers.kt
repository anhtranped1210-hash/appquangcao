package vn.autoclose.v1

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.SystemClock

object BuffTimers {
    val names = listOf("ATK Buff ×10", "Buff vàng ×10", "Tốc độ ATK ×2")
    private const val CHANNEL = "buff_ready"
    private fun prefs(c: Context) = c.getSharedPreferences("buff_timers", Context.MODE_PRIVATE)
    fun enabled(c: Context) = prefs(c).getBoolean("enabled", false)
    fun setEnabled(c: Context, enabled: Boolean) {
        prefs(c).edit().putBoolean("enabled", enabled).apply()
        if (!enabled) for(i in names.indices) c.getSystemService(NotificationManager::class.java).cancel(310+i)
    }
    fun remaining(c: Context, i: Int): Long {
        return (prefs(c).getLong("end"+i,0L)-SystemClock.elapsedRealtime()).coerceIn(0L,900000L)
    }
    fun restart(c: Context, i: Int) {
        if(i !in names.indices) return
        prefs(c).edit().putLong("end"+i,SystemClock.elapsedRealtime()+900000L).putBoolean("pending"+i,true).apply()
        c.getSystemService(NotificationManager::class.java).cancel(310+i)
    }
    fun clear(c: Context) {
        prefs(c).edit().clear().apply()
        for(i in names.indices) c.getSystemService(NotificationManager::class.java).cancel(310+i)
    }
    fun tick(c: Context) {
        if(!enabled(c)) return
        val manager=c.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL,"Buff sẵn sàng",NotificationManager.IMPORTANCE_DEFAULT))
        if(!manager.areNotificationsEnabled()) return
        for(i in names.indices) {
            if(!prefs(c).getBoolean("pending"+i,false) || remaining(c,i)>0L) continue
            val intent=PendingIntent.getActivity(c,310+i,Intent(c,MainActivity::class.java),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val notification=Notification.Builder(c,CHANNEL)
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle(names[i]+" · Hết 15 phút")
                .setContentText("Kiểm tra Buff trong game và tự mở quảng cáo nếu sẵn sàng.")
                .setContentIntent(intent).setAutoCancel(true).build()
            manager.notify(310+i,notification)
            prefs(c).edit().putBoolean("pending"+i,false).apply()
        }
    }
}
