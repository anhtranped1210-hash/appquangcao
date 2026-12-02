# AutoClose V1.0.0

Mã nguồn Android (Kotlin), Android 8.0 trở lên. Không yêu cầu Internet, root, máy chủ, ghi màn hình hay quyền chạm tọa độ. Chỉ thao tác với nút trợ năng có thể bấm trong ứng dụng được chọn. Không tự mở quảng cáo, không tạo lượt xem hoặc cày thưởng.

## Tạo APK trên Windows
1. Cài Android Studio tại https://developer.android.com/studio. Cài SDK Platform 35 và Build Tools 35.0.0 qua SDK Manager.
2. Giải nén thư mục dự án, chọn Open trong Android Studio. Chọn JDK 17 (hoặc JDK nhúng tương thích) và Gradle 8.11.1. Dự án không kèm wrapper nhị phân vì môi trường tạo gói không có Gradle; nếu IDE yêu cầu, tải Gradle 8.11.1 tại https://gradle.org/releases/ và chọn bản cài đặt local trong Settings > Build, Execution, Deployment > Build Tools > Gradle.
3. Đồng bộ Gradle. Chọn Build > Generate App Bundles or APKs > Generate APKs (tên menu có thể khác tùy phiên bản). Hoặc chạy `gradle :app:assembleDebug` trong thư mục dự án.
4. APK nằm tại `app/build/outputs/apk/debug/app-debug.apk`. Đây là APK debug được Gradle ký tự động, dùng để thử trên máy cá nhân, chưa phải APK phát hành Play Store.

## Tạo APK qua GitHub Actions (không cần Android Studio)
Tạo repository của bạn, tải toàn bộ nội dung thư mục dự án (kể cả `.github/workflows/build.yml`) lên. Mở Actions > Build V1 APK > Run workflow. Sau khi build thành công, tải artifact AutoClose-V1-APK và giải nén APK. Không có repository nào được tạo tự động từ cuộc trò chuyện này.

## Cài và dùng
1. Cài APK debug trên Android; chỉ cấp quyền cài từ nguồn này cho ứng dụng bạn tin tưởng. Một số máy Android 13+ chặn quyền trợ năng đối với APK cài ngoài; nếu hệ điều hành không cho phép, không thể dùng dịch vụ này trên máy đó.
2. Chọn game trong AutoClose, mở cài đặt trợ năng và bật dịch vụ AutoClose V1, bật công tắc Cho phép hỗ trợ.
3. Thêm ô Đóng quảng cáo vào bảng cài đặt nhanh bằng nút chỉnh sửa (bút chì hoặc dấu + tùy máy).
4. Tự mở một quảng cáo trong game. Kéo bảng nhanh, bấm ô Đóng quảng cáo, vuốt đóng bảng nhanh ngay. Mỗi phiên tối đa 90 giây, dừng khi bấm X, sau 3 thao tác bỏ qua hoặc rời game. Bấm lại ô khi muốn dừng. Có thể tắt công tắc hoặc quyền trợ năng bất cứ lúc nào.
5. Kiểm thử nội bộ: nhấn Chạy quảng cáo mô phỏng. Chờ 4 giây để >>> hiện, rồi 2 giây để X hiện. Sau khi đóng, quay về trang chính; nhớ chọn lại game.

## Phạm vi và giới hạn
- Chỉ đọc nhãn nút đúng X/×/Close hoặc >>>/»/Skip (có biến thể tiếng Việt), nút phải hiển thị, bật, có ACTION_CLICK, ở góc trên và ổn định qua hai lần quét. Không bấm khi có nhiều ứng viên. Nút giả có nhãn tương tự vẫn có thể bị nhầm; V1 không thể xác thực rằng một cửa sổ thật sự là quảng cáo, vì thế chỉ bật phiên khi quảng cáo đang mở.
- Không tự nhấp khi thoát sang app khác; kết thúc nếu rời mục tiêu hơn 1,6 giây sau khi đã nhận diện app. Không xử lý quảng cáo chạy trong package khác, nút chỉ là hình/canvas, nút không có nhãn trợ năng hoặc nằm ở vị trí ngoài vùng quét. Không dùng tọa độ hoặc nhận diện ảnh ở V1.
- Phiên chỉ được người dùng kích hoạt qua Quick Settings, tối đa 90 giây; không chạy liên tục. Không dùng để tự tạo lượt xem/nhấp hoặc thu phần thưởng tự động.
- Chưa biên dịch APK hoặc kiểm thử trên thiết bị thật: môi trường tạo gói không có Android SDK/Gradle và không tải được chúng. Đã kiểm tra cấu trúc tệp và cú pháp XML; cần build và kiểm thử trước khi sử dụng thực tế.
