package vn.nautools.imagetap;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.File;

public class MainActivity extends Activity {
    private static final String PREFS="imagetap";
    private static final String STEP_COUNT="step_count";
    private LinearLayout stepsList;
    private TextView summary;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout page=new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(22),dp(24),dp(22),dp(20)); page.setBackgroundColor(0xFFF6F7F5);
        TextView title=new TextView(this); title.setText("ImageTap"); title.setTextSize(30);
        title.setTextColor(0xFF173A32); title.setTypeface(null,1); page.addView(title);
        TextView intro=new TextView(this);
        intro.setText("Tạo chuỗi chạm theo ảnh. Mở ứng dụng cần thao tác, chạm nút nổi để chụp từng bước theo đúng thứ tự.");
        intro.setTextSize(15); intro.setTextColor(0xFF46534F); intro.setPadding(0,dp(8),0,dp(14)); page.addView(intro);

        Button accessibility=button("Bật quyền Trợ năng"); page.addView(accessibility);
        accessibility.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        Button overlay=button("Cho phép nút nổi"); page.addView(overlay);
        overlay.setOnClickListener(v -> {
            if(!Settings.canDrawOverlays(this)) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
            else Toast.makeText(this,"Đã cho phép nút nổi",Toast.LENGTH_SHORT).show();
        });

        summary=new TextView(this); summary.setTextSize(16); summary.setTextColor(0xFF173A32);
        summary.setTypeface(null,1); summary.setPadding(0,dp(14),0,dp(8)); page.addView(summary);
        ScrollView scroll=new ScrollView(this); stepsList=new LinearLayout(this); stepsList.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(stepsList); LinearLayout.LayoutParams scrollLp=new LinearLayout.LayoutParams(-1,0,1); page.addView(scroll,scrollLp);

        Button clear=button("Xóa toàn bộ bước"); page.addView(clear);
        clear.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("Xóa kịch bản?")
                .setMessage("Tất cả ảnh mẫu và thứ tự các bước sẽ bị xóa.")
                .setNegativeButton("Hủy",null).setPositiveButton("Xóa",(d,w)->clearSteps()).show());

        TextView help=new TextView(this);
        help.setText("Cách dùng\n1. Bật Trợ năng và quyền nút nổi.\n2. Mở app cần thao tác. Chạm nút nổi → CHỤP BƯỚC MỚI. Kéo khung quanh nút hoặc hình cần nhận ra rồi lưu.\n3. Chụp các bước theo thứ tự. Chạm nút nổi → CHẠY. Bấm nút nổi lần nữa để dừng.\n\nMỗi bước chạm vào tâm vùng đã chọn. Giữ nguyên độ phân giải và cách hiển thị của app trong lúc chạy.");
        help.setTextSize(13); help.setTextColor(0xFF64706B); help.setPadding(0,dp(10),0,dp(4)); page.addView(help);
        setContentView(page); renderSteps();
    }

    @Override protected void onResume(){super.onResume();if(stepsList!=null)renderSteps();}

    private void renderSteps(){
        stepsList.removeAllViews();
        int count=getSharedPreferences(PREFS,MODE_PRIVATE).getInt(STEP_COUNT,0);
        summary.setText("Kịch bản: "+count+" bước");
        if(count==0){TextView empty=new TextView(this);empty.setText("Chưa có bước. Mở app đích và chụp bước đầu tiên bằng nút nổi.");empty.setTextColor(0xFF64706B);empty.setTextSize(14);empty.setPadding(0,dp(8),0,dp(14));stepsList.addView(empty);return;}
        for(int i=1;i<=count;i++){
            LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.HORIZONTAL);row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(dp(10),dp(8),dp(10),dp(8));row.setBackgroundColor(ColorCompat.card());
            LinearLayout.LayoutParams rowLp=new LinearLayout.LayoutParams(-1,dp(82));rowLp.bottomMargin=dp(8);stepsList.addView(row,rowLp);
            ImageView preview=new ImageView(this);preview.setScaleType(ImageView.ScaleType.FIT_CENTER);
            File image=new File(new File(getFilesDir(),"steps"),"step-"+i+".png");
            if(image.exists())preview.setImageURI(Uri.fromFile(image));
            row.addView(preview,new LinearLayout.LayoutParams(dp(100),dp(64)));
            TextView label=new TextView(this);label.setText("Bước "+i+"\nNhận ảnh → chạm tâm");label.setTextSize(14);label.setTextColor(0xFF283A34);label.setPadding(dp(12),0,0,0);
            row.addView(label,new LinearLayout.LayoutParams(0,-2,1));
        }
    }

    private void clearSteps(){
        File dir=new File(getFilesDir(),"steps");File[] files=dir.listFiles();
        if(files!=null)for(File f:files)f.delete();
        getSharedPreferences(PREFS,MODE_PRIVATE).edit().putInt(STEP_COUNT,0).apply();renderSteps();
        Toast.makeText(this,"Đã xóa kịch bản",Toast.LENGTH_SHORT).show();
    }

    private Button button(String label){Button b=new Button(this);b.setText(label);b.setAllCaps(false);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48));lp.bottomMargin=dp(6);b.setLayoutParams(lp);return b;}
    private int dp(int value){return (int)(value*getResources().getDisplayMetrics().density+0.5f);}

    private static final class ColorCompat {
        static int card(){return 0xFFE8EEEA;}
    }
}
