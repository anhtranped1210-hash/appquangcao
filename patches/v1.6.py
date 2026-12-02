from pathlib import Path
root=Path("AutoClose-V1")
src=root/"app/src/main/java/vn/autoclose/v1"
def edit(p,a,b):
    s=p.read_text(encoding="utf-8")
    assert s.count(a)==1,(str(p),a,s.count(a))
    p.write_text(s.replace(a,b),encoding="utf-8")

(src/"MainActivity.kt").write_text("""package vn.autoclose.v1

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.widget.*

class MainActivity : Activity() {
    private lateinit var state: TextView
    private val handler = Handler(Looper.getMainLooper())
    private val refresh = object : Runnable {
        override fun run() {
            state.text = if (CloseService.connected) "Trợ năng: đã kết nối" else "Trợ năng: chưa kết nối"
            handler.postDelayed(this,500)
        }
    }
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BuffTimers.clear(this)
        val body=LinearLayout(this).apply {
            orientation=LinearLayout.VERTICAL
            setPadding(dp(24),dp(52),dp(24),dp(28))
            setBackgroundColor(Color.rgb(243,246,245))
        }
        fun label(s:String,size:Float):TextView=TextView(this).apply {
            text=s; textSize=size; setTextColor(Color.rgb(30,48,45))
            setPadding(0,dp(8),0,dp(12)); body.addView(this)
        }
        fun button(s:String,action:()->Unit) {
            body.addView(Button(this).apply { text=s; isAllCaps=false; setOnClickListener { action() } })
        }
        label("AutoClose",34f)
        label("V1.6 • Đóng quảng cáo",16f)
        state=label("",16f)
        button("Cấp quyền trợ năng") { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
        val toggle=Switch(this).apply {
            text="Bật hỗ trợ"; textSize=18f; isChecked=Session.enabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> Session.enable(this@MainActivity,checked) }
        }
        body.addView(toggle)
        label("1. Bật hỗ trợ rồi mở game.\\n2. Tự mở quảng cáo.\\n3. Bấm nút nổi ĐÓNG QC để nhận diện và đóng khi nút khả dụng.",16f)
        label("Không cần chọn game trong danh sách. Nếu không thấy nút nổi, thêm ô Đóng quảng cáo vào bảng cài đặt nhanh và bấm khi đang ở game.",14f)
        button("Dừng ngay") { toggle.isChecked=false; Session.stop(this,"Đã dừng") }
        setContentView(ScrollView(this).apply { addView(body) })
    }
    override fun onResume(){super.onResume();handler.removeCallbacks(refresh);handler.post(refresh)}
    override fun onPause(){handler.removeCallbacks(refresh);super.onPause()}
}
""",encoding="utf-8")

p=src/"CloseService.kt"
edit(p,'companion object { @Volatile var connected = false; private set }','''companion object {
        @Volatile var connected = false; private set
        @Volatile var foreground = ""; private set
        @Volatile var foregroundAt = 0L; private set
    }
    private fun observeForeground() {
        val pkg=rootInActiveWindow?.packageName?.toString() ?: return
        if(pkg==packageName || pkg=="com.android.systemui" || pkg=="android") return
        val app=try { packageManager.getApplicationInfo(pkg,0) } catch (_: Exception) { return }
        val system=(app.flags and android.content.pm.ApplicationInfo.FLAG_SYSTEM)!=0
        val game=app.category==android.content.pm.ApplicationInfo.CATEGORY_GAME ||
            (app.flags and android.content.pm.ApplicationInfo.FLAG_IS_GAME)!=0
        if(game || (!system && packageManager.getLaunchIntentForPackage(pkg)!=null)) {
            foreground=pkg; foregroundAt=SystemClock.elapsedRealtime()
        } else { foreground=""; foregroundAt=0L }
        if(game && Session.enabled(this) && !Session.active(this) && Session.target(this)!=pkg) {
            Session.choose(this,pkg,"Game đang mở")
        }
    }''')
edit(p,'try { BuffTimers.tick(this@CloseService); inspect(); controls.update() } catch','try { observeForeground(); inspect(); controls.update() } catch')
p=src/"ArmTile.kt"
edit(p,'''else if (!Session.arm(this)) Toast.makeText(this, "Chọn game, bật ứng dụng và cấp quyền trợ năng trước", Toast.LENGTH_LONG).show()
        else Toast.makeText(this, "Đã bật 90 giây. Vuốt đóng bảng nhanh để quay lại quảng cáo.", Toast.LENGTH_LONG).show()''','''else {
            val pkg=CloseService.foreground
            if(!Session.enabled(this) || !CloseService.connected || pkg.isEmpty() ||
                android.os.SystemClock.elapsedRealtime()-CloseService.foregroundAt>20000L) {
                Toast.makeText(this,"Bật trợ năng, mở game rồi bấm ô này.",Toast.LENGTH_LONG).show()
            } else {
                Session.choose(this,pkg,"Ứng dụng đang mở")
                if(Session.arm(this)) Toast.makeText(this,"Đã bật phiên 90 giây. Đóng bảng nhanh.",Toast.LENGTH_SHORT).show()
            }
        }''')
edit(root/"app/build.gradle.kts",'versionCode = 6; versionName = "1.5.0"','versionCode = 7; versionName = "1.6.0"')
print("V1.6 applied")
