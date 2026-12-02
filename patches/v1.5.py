from pathlib import Path
root=Path("AutoClose-V1")
src=root/"app/src/main/java/vn/autoclose/v1"
def edit(p,a,b):
    s=p.read_text(encoding="utf-8")
    assert s.count(a)==1,(str(p),a,s.count(a))
    p.write_text(s.replace(a,b),encoding="utf-8")
p=src/"CloseService.kt"
edit(p, 'private var visualSession = -1L', '''private var visualSession = -1L
    private var pendingKind = ""
    private var pendingKey = ""
    private var pendingAt = 0L
    private var attemptedKey = ""''')
# Visual shape alone cannot establish that a real close button is visible or actionable.
s=p.read_text(encoding="utf-8")
start=s.index('                        Session.status(this@CloseService, "Nhận diện hình dạng:')
end=s.index('                    } catch (_: Exception) {',start)
s=s[:start]+'''                        if (prior != null && prior.kind == hit.kind &&
                            hypot(prior.x-hit.x,prior.y-hit.y) <= bitmap.height * .025f) {
                            Session.status(this@CloseService, "Nghi ngờ biểu tượng ${hit.kind}; chưa xác minh được nút. Chưa chạm.")
                        }
'''+s[end:]
p.write_text(s,encoding="utf-8")
edit(p,'outsideSince = 0 }','outsideSince = 0; pendingKind = ""; pendingKey = ""; pendingAt = 0L; attemptedKey = "" }')
edit(p,'diagnostic("Đang ở bảng Buff hoặc menu xem quảng cáo; hãy tự mở quảng cáo.")','''if (pendingKind.isNotEmpty()) {
                Session.stop(this, "Đã trở về bảng Buff sau thao tác; kết thúc phiên.")
                pendingKind = ""; pendingKey = ""; wasActive = false
            } else diagnostic("Đang ở bảng Buff hoặc menu xem quảng cáo; hãy tự mở quảng cáo.")''')
edit(p,'        if (distinct.size != 1) {','''        if (pendingKind.isNotEmpty()) {
            val stillPresent = distinct.any { it.key == pendingKey }
            if (now - pendingAt < 2200L) return
            if (!stillPresent) {
                if (pendingKind == "X") {
                    Session.stop(this, "Nút đóng đã biến mất; chưa xác nhận game trở lại.")
                    wasActive = false
                    pendingKind = ""; pendingKey = ""
                    return
                }
                pendingKind = ""; pendingKey = ""; attemptedKey = ""
            } else {
                diagnostic("Đã gửi thao tác nhưng nút còn hiện; chưa xác nhận đóng.")
                return
            }
        }
        if (distinct.size != 1) {''')
edit(p,'        val c = distinct.first()','''        val c = distinct.first()
        if (c.key == attemptedKey) { diagnostic("Nút chưa thay đổi; không chạm lại."); return }''')
edit(p,'            lastClick = now; previous = ""; Session.record(this, c.kind)\n            if (c.kind == "X" || Session.steps >= 3) { Session.stop(this, "Hoàn tất: đã bấm ${c.kind}"); wasActive = false }','''            lastClick = now; previous = ""
            attemptedKey = c.key; pendingKind = c.kind; pendingKey = c.key; pendingAt = now
            Session.record(this, c.kind)
            Session.status(this, "Đã gửi thao tác ${c.kind}; đang kiểm tra kết quả.")
            if (Session.steps >= 3 && c.kind != "X") { Session.stop(this, "Đã gửi 3 thao tác; chưa xác nhận quảng cáo đóng."); wasActive = false }''')
edit(p,'if (wasActive && Session.status(this).startsWith("Đang")) Session.stop(this, "Phiên đã kết thúc")','if (wasActive && Session.status(this).startsWith("Đang")) Session.stop(this, "Hết phiên; chưa xác nhận quảng cáo đóng")')
edit(src/"MainActivity.kt",'V1.4  •  Nút nổi và trạng thái','V1.5  •  Kiểm tra kết quả đóng')
edit(root/"app/build.gradle.kts",'versionCode = 5; versionName = "1.4.0"','versionCode = 6; versionName = "1.5.0"')
print("V1.5 applied")
