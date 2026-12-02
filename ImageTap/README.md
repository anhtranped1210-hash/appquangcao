# ImageTap

Ứng dụng Android dò ảnh mẫu trên màn hình và chạm vào tâm vùng khớp. Tương thích Android 11 trở lên (API 30+).

## Mở và xuất APK

1. Giải nén thư mục `ImageTap`.
2. Mở Android Studio, chọn **Open**, rồi chọn thư mục `ImageTap`.
3. Chờ Gradle đồng bộ. Nếu Android Studio hỏi cài Android SDK Platform 35, chọn cài đặt.
4. Chọn **Build > Build Bundle(s) / APK(s) > Build APK(s)**.
5. APK debug nằm tại `app/build/outputs/apk/debug/app-debug.apk`.

## Cài đặt và sử dụng

1. Cài APK, mở ImageTap.
2. Chọn ảnh mẫu. Nên dùng ảnh cắt từ đúng màn hình trên cùng thiết bị để kích thước và màu sắc trùng nhau.
3. Bật quyền Trợ năng của ImageTap trong Cài đặt Android.
4. Cho phép hiển thị trên ứng dụng khác.
5. Mở ứng dụng cần thao tác, chạm nút nổi để bắt đầu dò; chạm lại để dừng.

Ảnh được xử lý cục bộ. Việc chụp màn hình và chạm được thực hiện qua AccessibilityService của Android. Một số ứng dụng bảo vệ nội dung hoặc chặn screenshot có thể không tương thích. Bản hiện tại dò ảnh ở kích thước đã chọn, lấy mẫu màu theo lưới và yêu cầu độ tương đồng cao.
