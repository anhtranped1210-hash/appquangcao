from pathlib import Path
import shutil

root = Path("AutoClose-V1")
src = root / "app/src/main/java/vn/autoclose/v1"
def edit(p,a,b):
    s=p.read_text(encoding="utf-8")
    assert s.count(a)==1, (p,a,s.count(a))
    p.write_text(s.replace(a,b),encoding="utf-8")
shutil.copyfile("patches/CornerMatcher.kt", src/"CornerMatcher.kt")
p=src/"CloseService.kt"
edit(p, "import android.graphics.Rect", """import android.graphics.Rect
import android.graphics.Bitmap
import android.graphics.Path
import android.accessibilityservice.GestureDescription
import android.os.Build
import android.view.Display
import kotlin.math.hypot""")
edit(p, "private var wasActive = false", """private var wasActive = false
    private var capturePending = false
    private var lastCapture = 0L
    private var visualPrevious: CornerMatcher.Hit? = null
    private var visualSession = -1L

    private fun scanVisual(target: String, windowId: Int, now: Long) {
        if (Build.VERSION.SDK_INT < 30 || capturePending || now - lastCapture < 1100) return
        val armed = Session.started
        if (visualSession != armed) { visualSession = armed; visualPrevious = null }
        capturePending = true
        lastCapture = now
        try {
            takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
                override fun onFailure(errorCode: Int) {
                    capturePending = false
                    visualPrevious = null
                    if (Session.active(this@CloseService)) Session.status(this@CloseService, "Không chụp được màn hình; chỉ dùng trợ năng.")
                }
                override fun onSuccess(result: ScreenshotResult) {
                    capturePending = false
                    val buffer = result.hardwareBuffer
                    var hardware: Bitmap? = null
                    var copy: Bitmap? = null
                    try {
                        if (!Session.active(this@CloseService) || Session.started != armed) return
                        val activeRoot = rootInActiveWindow ?: return
                        if (activeRoot.packageName?.toString() != target || activeRoot.windowId != windowId) return
                        hardware = Bitmap.wrapHardwareBuffer(buffer, result.colorSpace)
                        copy = hardware?.copy(Bitmap.Config.ARGB_8888, false) ?: return
                        val bitmap = copy ?: return
                        val bounds = Rect(); activeRoot.getBoundsInScreen(bounds)
                        if (bounds.left != 0 || bounds.top != 0 || bounds.width() != bitmap.width || bounds.height() != bitmap.height) { visualPrevious = null; return }
                        val hit = CornerMatcher.find(bitmap)
                        val prior = visualPrevious
                        visualPrevious = hit
                        if (hit == null) return
                        Session.status(this@CloseService, "Nhận diện hình dạng: ${hit.kind}")
                        if (prior == null || prior.kind != hit.kind || hypot(prior.x-hit.x,prior.y-hit.y) > bitmap.height * .025f) return
                        if (!Session.active(this@CloseService) || Session.started != armed || rootInActiveWindow?.windowId != windowId) return
                        visualPrevious = null
                        lastClick = SystemClock.elapsedRealtime()
                        val path = Path().apply { moveTo(hit.x,hit.y) }
                        val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,60)).build()
                        dispatchGesture(gesture, object : GestureResultCallback() {
                            override fun onCompleted(gestureDescription: GestureDescription?) {
                                if (Session.started != armed || !Session.active(this@CloseService)) return
                                Session.record(this@CloseService, hit.kind)
                                if(hit.kind=="X" || Session.steps>=3) Session.stop(this@CloseService,"Hoàn tất phiên: đã chạm nút ${hit.kind}")
                            }
                        }, handler)
                    } catch (_: Exception) {
                        visualPrevious = null
                    } finally { copy?.recycle(); hardware?.recycle(); buffer.close() }
                }
            })
        } catch (_: Exception) { capturePending=false; visualPrevious=null }
    }""")
edit(p, 'if (gameMenu) {\n            previous = ""', 'if (gameMenu) {\n            visualPrevious = null\n            previous = ""')
edit(p, 'else "Đang chờ nút X / >>> khả dụng.")\n            return', '''else "Đang chờ nút X / >>> khả dụng.")
            if (distinct.isEmpty()) scanVisual(target, root.windowId, now)
            else visualPrevious = null
            return''')
edit(p, 'val c = distinct.first()', 'visualPrevious = null\n        val c = distinct.first()')
edit(p, '/** No blind taps, no gestures, no internet. Only explicit clickable nodes. */', '/** User-armed closing assistance; no ad initiation or repeated rewards. */')
edit(root/"app/src/main/res/xml/accessibility.xml", 'android:canPerformGestures="false"', 'android:canPerformGestures="true"\n    android:canTakeScreenshot="true"')
edit(src/"MainActivity.kt", "V1.1  •  Hỗ trợ đóng quảng cáo", "V1.2  •  Nhận diện hai góc")
edit(src/"MainActivity.kt", "Không thu thập dữ liệu, không tự mở quảng cáo, không bấm tọa độ mù. Chỉ nhận diện nút có thông tin trợ năng ở góc trên.", "Không tự mở quảng cáo. Android 11+ có thể đọc ảnh màn hình trong phiên đã bật để nhận diện X và >> màu trắng ở hai góc trên. Ảnh chỉ xử lý trong bộ nhớ, không lưu hoặc gửi. Có thể nhận diện nhầm; dừng bằng ô cài đặt nhanh.")
edit(root/"app/build.gradle.kts", 'versionCode = 2; versionName = "1.1.0"', 'versionCode = 3; versionName = "1.2.0"')
print("V1.2 applied")
