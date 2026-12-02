from pathlib import Path
import shutil
root=Path("AutoClose-V1")
src=root/"app/src/main/java/vn/autoclose/v1"
def edit(p,a,b):
    s=p.read_text(encoding="utf-8")
    assert s.count(a)==1,(p,a,s.count(a))
    p.write_text(s.replace(a,b),encoding="utf-8")
shutil.copyfile("patches/BuffTimers.kt",src/"BuffTimers.kt")
p=src/"MainActivity.kt"
edit(p, 'private lateinit var permission: TextView', '''private lateinit var permission: TextView
    private val buffLabels = mutableListOf<TextView>()''')
edit(p, 'V1.2  •  Nhận diện hai góc', 'V1.3  •  Quản lý Buff và đóng quảng cáo')
edit(p, 'status = label("", 16)', '''status = label("", 16)
        space(); label("04 Quản lý 3 Buff",20,true)
        label("Sau khi nhận Buff trong game, bấm Bắt đầu 15 phút cho Buff tương ứng. App chỉ nhắc khi hết giờ; không tự mở quảng cáo. Cần giữ trợ năng hoạt động.",14)
        val reminder = Switch(this).apply {
            text = "Bật nhắc Buff"; isChecked = BuffTimers.enabled(this@MainActivity)
            setOnCheckedChangeListener { _, checked -> BuffTimers.setEnabled(this@MainActivity, checked); render() }
        }
        body.addView(reminder)
        button("Cấp quyền thông báo") {
            if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 99)
            else startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE,packageName))
        }
        for (i in BuffTimers.names.indices) {
            space()
            buffLabels.add(label("",16,true))
            button("Đã nhận Buff: bắt đầu 15 phút") { BuffTimers.restart(this,i); render() }
        }
        button("Dừng tất cả và xóa bộ đếm") {
            BuffTimers.clear(this); reminder.isChecked = false
            Session.stop(this,"Bạn đã dừng toàn bộ phiên"); render()
        }''')
edit(p,'label("04 Kiểm thử",20,true)','label("05 Kiểm thử",20,true)')
edit(p,'status.text = "Trạng thái: ${Session.status(this)}" }','''status.text = "Trạng thái: ${Session.status(this)}"
        buffLabels.forEachIndexed { i, label ->
            val seconds=(BuffTimers.remaining(this,i)+999L)/1000L
            label.text=BuffTimers.names[i]+"  ·  "+if(seconds==0L) "Kiểm tra trong game" else String.format(java.util.Locale.ROOT,"%02d:%02d",seconds/60,seconds%60)
        }
    }''')
p=src/"CloseService.kt"
edit(p, 'try { inspect() } catch', 'try { BuffTimers.tick(this@CloseService); inspect() } catch')
p=root/"app/src/main/AndroidManifest.xml"
edit(p,'    <queries>', '    <uses-permission android:name="android.permission.POST_NOTIFICATIONS"/>\n    <queries>')
edit(root/"app/build.gradle.kts",'versionCode = 3; versionName = "1.2.0"','versionCode = 4; versionName = "1.3.0"')
print("V1.3 applied")
