package vn.nautools.imagetap;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {
    private static final int PICK_IMAGE = 21;
    private TextView imageStatus;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(24), dp(26), dp(24), dp(24));
        page.setBackgroundColor(0xFFF6F7F5);

        TextView title = new TextView(this);
        title.setText("ImageTap"); title.setTextSize(30); title.setTextColor(0xFF173A32);
        title.setTypeface(null, 1);
        page.addView(title);

        TextView intro = new TextView(this);
        intro.setText("Chọn ảnh mẫu. Khi ảnh xuất hiện trên màn hình, nút nổi sẽ dò ảnh và chạm vào tâm vùng khớp.");
        intro.setTextSize(16); intro.setTextColor(0xFF46534F); intro.setPadding(0, dp(12), 0, dp(22));
        page.addView(intro);

        Button choose = button("1. Chọn ảnh mẫu");
        page.addView(choose);
        imageStatus = new TextView(this);
        imageStatus.setTextSize(14); imageStatus.setTextColor(0xFF46534F);
        imageStatus.setPadding(0, dp(8), 0, dp(18)); page.addView(imageStatus);
        String saved = getSharedPreferences("imagetap", MODE_PRIVATE).getString("template_uri", null);
        imageStatus.setText(saved == null ? "Chưa chọn ảnh" : "Đã lưu ảnh mẫu");
        choose.setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            pick.setType("image/*"); pick.addCategory(Intent.CATEGORY_OPENABLE);
            pick.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
            startActivityForResult(pick, PICK_IMAGE);
        });

        Button access = button("2. Bật quyền Trợ năng"); page.addView(access);
        access.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));

        Button overlay = button("3. Cho phép nút nổi"); page.addView(overlay);
        overlay.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent i = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + getPackageName()));
                startActivity(i);
            } else Toast.makeText(this, "Đã cho phép nút nổi", Toast.LENGTH_SHORT).show();
        });

        TextView note = new TextView(this);
        note.setText("Cách dùng: bật hai quyền một lần, chọn ảnh được chụp/cắt từ chính màn hình cần dò, mở ứng dụng đích rồi chạm nút nổi để BẮT ĐẦU hoặc DỪNG. Ảnh mẫu cần giữ nguyên kích thước hiển thị.");
        note.setTextSize(14); note.setTextColor(0xFF5F6965); note.setPadding(0, dp(22), 0, 0); page.addView(note);

        TextView privacy = new TextView(this);
        privacy.setText("Ảnh chỉ được xử lý trên thiết bị. Dịch vụ cần quyền Trợ năng để chụp màn hình và thực hiện thao tác chạm.");
        privacy.setTextSize(12); privacy.setTextColor(0xFF77817D); privacy.setPadding(0, dp(18), 0, 0); page.addView(privacy);
        setContentView(page);
    }

    private Button button(String label) {
        Button b = new Button(this); b.setText(label); b.setAllCaps(false);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, dp(54)); lp.bottomMargin = dp(8); b.setLayoutParams(lp); return b;
    }
    private int dp(int x) { return (int)(x * getResources().getDisplayMetrics().density + 0.5f); }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try {
                getContentResolver().takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION);
                getSharedPreferences("imagetap", MODE_PRIVATE).edit().putString("template_uri", uri.toString()).apply();
                imageStatus.setText("Đã chọn ảnh mẫu");
            } catch (Exception e) { Toast.makeText(this, "Không lưu được quyền đọc ảnh", Toast.LENGTH_LONG).show(); }
        }
    }
}
