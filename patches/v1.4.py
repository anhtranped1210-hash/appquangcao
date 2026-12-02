from pathlib import Path
import shutil
root=Path("AutoClose-V1")
src=root/"app/src/main/java/vn/autoclose/v1"
def edit(p,a,b):
    s=p.read_text(encoding="utf-8")
    assert s.count(a)==1,(str(p),a,s.count(a))
    p.write_text(s.replace(a,b),encoding="utf-8")
shutil.copyfile("patches/FloatingControls.kt",src/"FloatingControls.kt")
p=src/"CloseService.kt"
edit(p,'private var wasActive = false','private var wasActive = false\n    private val controls by lazy { FloatingControls(this) }')
edit(p,'try { BuffTimers.tick(this@CloseService); inspect() } catch','try { BuffTimers.tick(this@CloseService); inspect(); controls.update() } catch')
edit(p,'override fun onDestroy() { connected = false;','override fun onDestroy() { controls.remove(); connected = false;')
edit(p,'if (!Session.active(this)) { if (wasActive) Session.stop(this, "Phiên đã kết thúc"); wasActive = false; return }','if (!Session.active(this)) { if (wasActive && Session.status(this).startsWith("Đang")) Session.stop(this, "Phiên đã kết thúc"); wasActive = false; return }')
p=src/"MainActivity.kt"
edit(p,'V1.3  •  Quản lý Buff và đóng quảng cáo','V1.4  •  Nút nổi và trạng thái')
edit(p,'Tự bấm Xem quảng cáo trong game trước. Khi quảng cáo đã mở, kéo bảng cài đặt nhanh xuống, bấm ô Đóng quảng cáo, rồi vuốt đóng bảng nhanh.','Chọn game, bật trợ năng và Cho phép hỗ trợ. Nút nổi ĐÓNG QC xuất hiện ở dưới bên phải trong game. Tự mở quảng cáo trước rồi bấm nút nổi; bấm DỪNG để kết thúc. Nếu nút nổi không xuất hiện, dùng ô Đóng quảng cáo trong bảng nhanh.')
edit(root/"app/build.gradle.kts",'versionCode = 4; versionName = "1.3.0"','versionCode = 5; versionName = "1.4.0"')
print("V1.4 applied")
