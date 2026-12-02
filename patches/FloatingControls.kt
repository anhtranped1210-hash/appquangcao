package vn.autoclose.v1

import android.accessibilityservice.AccessibilityService
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Button
import android.os.SystemClock

/** Small visible user-controlled panel, away from the two recognition regions. */
class FloatingControls(private val service: AccessibilityService) {
    private val wm = service.getSystemService(WindowManager::class.java)
    private var panel: LinearLayout? = null
    private var action: Button? = null
    private var info: TextView? = null
    private var expanded = false
    private fun dp(n: Int) = (n * service.resources.displayMetrics.density).toInt()
    fun update() {
        val target = Session.target(service)
        if (!Session.enabled(service) || target.isEmpty() || service.rootInActiveWindow?.packageName?.toString() != target) {
            remove()
            return
        }
        if (panel == null) create()
        val active = Session.active(service)
        action?.text = if (active) "DỪNG" else "ĐÓNG QC"
        action?.setTextColor(Color.WHITE)
        action?.background = GradientDrawable().apply {
            setColor(if(active) Color.rgb(157,43,43) else Color.rgb(36,107,98))
            cornerRadius = dp(18).toFloat()
        }
        info?.visibility = if(expanded || active) View.VISIBLE else View.GONE
        info?.text = if (active) {
            val remaining = (90 - (SystemClock.elapsedRealtime() - Session.started)/1000).coerceAtLeast(0)
            "Đang quét • "+remaining+"s\n"+Session.status(service)
        } else Session.status(service)
    }
    private fun create() {
        val container = LinearLayout(service).apply {
            orientation=LinearLayout.VERTICAL
            gravity=Gravity.CENTER
            setPadding(dp(6),dp(6),dp(6),dp(6))
            background=GradientDrawable().apply {
                setColor(Color.rgb(29,42,40))
                cornerRadius=dp(18).toFloat()
            }
            importantForAccessibility=View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        val label=TextView(service).apply {
            textSize=11f
            setTextColor(Color.WHITE)
            maxLines=3
            gravity=Gravity.CENTER
            setPadding(dp(4),dp(2),dp(4),dp(4))
        }
        val btn=Button(service).apply {
            isAllCaps=false
            textSize=12f
            minHeight=0
            minimumHeight=0
            setPadding(dp(10),dp(7),dp(10),dp(7))
            setOnClickListener {
                if(Session.active(service)) Session.stop(service,"Bạn đã dừng phiên")
                else if(!Session.arm(service)) Session.status(service,"Kiểm tra quyền trợ năng và game đã chọn")
                expanded=true
                update()
            }
            setOnLongClickListener { expanded=!expanded; update(); true }
        }
        container.addView(label,LinearLayout.LayoutParams(dp(150),-2))
        container.addView(btn,LinearLayout.LayoutParams(-2,dp(38)))
        val params=WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT).apply {
            gravity=Gravity.BOTTOM or Gravity.RIGHT
            x=dp(12); y=dp(24)
        }
        try {
            wm.addView(container,params)
            panel=container; action=btn; info=label
        } catch (_: Exception) { Session.status(service,"Không hiển thị được nút nổi") }
    }
    fun remove() {
        panel?.let { try { wm.removeViewImmediate(it) } catch (_: Exception) {} }
        panel=null; action=null; info=null; expanded=false
    }
}
