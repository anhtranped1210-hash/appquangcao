from pathlib import Path

root = Path("AutoClose-V1")
src = root / "app/src/main/java/vn/autoclose/v1"

def edit(path, old, new):
    s = path.read_text(encoding="utf-8")
    if s.count(old) != 1:
        raise RuntimeError(f"Unexpected source: {path}, count={s.count(old)}")
    path.write_text(s.replace(old, new), encoding="utf-8")

service = src / "CloseService.kt"
edit(service, 'val found = mutableListOf<Candidate>(); var scanned = 0', '''val found = mutableListOf<Candidate>(); var scanned = 0
        var gameMenu = false
        var readable = 0''')
edit(service, 'val kind = classify(n.contentDescription) ?: classify(n.text)', '''val labels = listOfNotNull(n.text, n.contentDescription).map { it.toString().trim().lowercase(Locale.ROOT) }
                if (labels.isNotEmpty()) readable++
                if (labels.any { it.contains("buff vàng") || it.contains("atk buff") || it.contains("xem quảng cáo") || it.contains("tăng tốc độ atk") }) gameMenu = true
                val kind = classify(n.contentDescription) ?: classify(n.text)''')
edit(service, 'val distinct = found.distinctBy { it.key }\n        if (distinct.size != 1) { previous = ""; return }', '''val distinct = found.distinctBy { it.key }
        fun diagnostic(message: String) {
            if (Session.status(this) != message) Session.status(this, message)
        }
        if (gameMenu) {
            previous = ""
            diagnostic("Đang ở bảng Buff hoặc menu xem quảng cáo; hãy tự mở quảng cáo.")
            return
        }
        if (distinct.size != 1) {
            previous = ""
            diagnostic(if (distinct.size > 1) "Có nhiều nút đóng; không bấm để tránh nhầm."
                else if (readable == 0) "Không đọc được chữ/nút từ game. Có thể game dùng giao diện hình ảnh."
                else "Đang chờ nút X / >>> khả dụng.")
            return
        }''')
edit(src / "MainActivity.kt", 'V1.0  •  Hỗ trợ đóng quảng cáo', 'V1.1  •  Hỗ trợ đóng quảng cáo')
edit(src / "MainActivity.kt", 'Mở quảng cáo trong game. Kéo bảng cài đặt nhanh xuống, bấm ô Đóng quảng cáo, rồi vuốt đóng bảng nhanh.', 'Tự bấm Xem quảng cáo trong game trước. Khi quảng cáo đã mở, kéo bảng cài đặt nhanh xuống, bấm ô Đóng quảng cáo, rồi vuốt đóng bảng nhanh.')
edit(root / "app/build.gradle.kts", 'versionCode = 1; versionName = "1.0.0"', 'versionCode = 2; versionName = "1.1.0"')
print("AutoClose V1.1 patch applied.")
