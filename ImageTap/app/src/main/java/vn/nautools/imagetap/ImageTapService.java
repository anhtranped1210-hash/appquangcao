package vn.nautools.imagetap;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.ColorSpace;
import android.graphics.Path;
import android.hardware.HardwareBuffer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.TextView;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageTapService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private WindowManager wm;
    private TextView bubble;
    private boolean running = false, scanning = false, matched = false;
    private long lastTap = 0;
    private Bitmap template;
    private final Runnable scanLoop = new Runnable() {
        @Override public void run() {
            if (!running || scanning) return;
            if (template == null) template = loadTemplate();
            if (template == null) { setBubble("ẢNH?"); running = false; return; }
            scanning = true;
            takeScreenshot(Display.DEFAULT_DISPLAY, worker, new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult result) {
                    Bitmap shot = null;
                    HardwareBuffer buffer = result.getHardwareBuffer();
                    try {
                        Bitmap hw = Bitmap.wrapHardwareBuffer(buffer, ColorSpace.get(ColorSpace.Named.SRGB));
                        if (hw != null) shot = hw.copy(Bitmap.Config.ARGB_8888, false);
                    } catch (Exception ignored) { }
                    finally { buffer.close(); }
                    final Bitmap frame = shot;
                    if (frame == null) { scanning = false; schedule(); return; }
                    worker.execute(() -> {
                        int[] point = find(frame, template);
                        frame.recycle();
                        handler.post(() -> {
                            scanning = false;
                            if (!running) return;
                            long now = System.currentTimeMillis();
                            if (point != null && (!matched || now - lastTap > 1800)) {
                                matched = true; lastTap = now;
                                tap(point[0], point[1]); setBubble("ĐÃ CHẠM");
                            } else if (point == null) { matched = false; setBubble("DÒ ẢNH"); }
                            schedule();
                        });
                    });
                }
                @Override public void onFailure(int errorCode) {
                    scanning = false; handler.post(() -> { if (running) { setBubble("LỖI"); schedule(); } });
                }
            });
        }
    };

    @Override public void onServiceConnected() { super.onServiceConnected(); wm = (WindowManager)getSystemService(WINDOW_SERVICE); showBubble(); }
    @Override public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent event) {
        if (bubble == null && android.provider.Settings.canDrawOverlays(this)) showBubble();
    }
    @Override public void onInterrupt() { stop(); }
    @Override public void onDestroy() { stop(); if (bubble != null) try { wm.removeView(bubble); } catch (Exception ignored) {} worker.shutdownNow(); super.onDestroy(); }

    private void showBubble() {
        if (bubble != null || !android.provider.Settings.canDrawOverlays(this)) return;
        bubble = new TextView(this); bubble.setText("▶"); bubble.setTextColor(Color.WHITE); bubble.setTextSize(15); bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(makeBackground(0xFF167D6A)); bubble.setElevation(12f);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(dp(64), dp(56), WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                android.graphics.PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END; p.x = dp(12); p.y = dp(180);
        bubble.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY; int startX, startY; boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) { downX=e.getRawX(); downY=e.getRawY(); startX=p.x; startY=p.y; moved=false; return true; }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    float dx=e.getRawX()-downX, dy=e.getRawY()-downY;
                    if (Math.abs(dx)+Math.abs(dy)>12) moved=true;
                    if (moved) { p.x=Math.max(0,startX-(int)dx); p.y=Math.max(0,startY+(int)dy); wm.updateViewLayout(bubble,p); }
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP && !moved) toggle(); return true;
            }
        });
        wm.addView(bubble, p);
    }

    private void toggle() {
        if (running) { stop(); return; }
        template = loadTemplate();
        if (template == null) { setBubble("ẢNH?"); return; }
        running=true; matched=false; lastTap=0; setBubble("DÒ ẢNH"); schedule();
    }
    private void stop() { running=false; handler.removeCallbacks(scanLoop); setBubble("▶"); }
    private void schedule() { if (running) handler.postDelayed(scanLoop, 650); }
    private void setBubble(String s) { handler.post(() -> { if (bubble != null) bubble.setText(s); }); }
    private Bitmap loadTemplate() {
        try {
            String raw = getSharedPreferences("imagetap", MODE_PRIVATE).getString("template_uri", null);
            if (raw == null) return null;
            Bitmap b = BitmapFactory.decodeStream(getContentResolver().openInputStream(Uri.parse(raw)));
            if (b == null) return null;
            return b;
        } catch (Exception e) { return null; }
    }

    private int[] find(Bitmap screen, Bitmap target) {
        int sw=screen.getWidth(), sh=screen.getHeight(), tw=target.getWidth(), th=target.getHeight();
        if (tw < 8 || th < 8 || tw > sw || th > sh) return null;
        int[] s=new int[sw*sh], t=new int[tw*th]; screen.getPixels(s,0,sw,0,0,sw,sh); target.getPixels(t,0,tw,0,0,tw,th);
        int nx=9, ny=7, checks=0, badMax=0;
        int[][] sample=new int[nx*ny][2];
        for(int j=0;j<ny;j++) for(int i=0;i<nx;i++) { sample[checks][0]=Math.min(tw-1,(i*tw)/(nx-1)); sample[checks][1]=Math.min(th-1,(j*th)/(ny-1)); checks++; }
        badMax=checks/5;
        for(int y=0;y<=sh-th;y+=2) for(int x=0;x<=sw-tw;x+=2) {
            int bad=0;
            for(int k=0;k<checks;k++) {
                int tx=sample[k][0], ty=sample[k][1];
                int a=t[ty*tw+tx], b=s[(y+ty)*sw+x+tx];
                int d=Math.abs(Color.red(a)-Color.red(b))+Math.abs(Color.green(a)-Color.green(b))+Math.abs(Color.blue(a)-Color.blue(b));
                if(d>105 && ++bad>badMax) break;
            }
            if(bad<=badMax) return new int[]{x+tw/2,y+th/2};
        }
        return null;
    }

    private void tap(int x,int y) {
        Path path=new Path(); path.moveTo(x,y);
        GestureDescription gesture=new GestureDescription.Builder().addStroke(new GestureDescription.StrokeDescription(path,0,75)).build();
        dispatchGesture(gesture,null,null);
    }
    private android.graphics.drawable.GradientDrawable makeBackground(int color) {
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(18)); d.setStroke(dp(1),0x66FFFFFF); return d;
    }
    private int dp(int x) { return (int)(x*getResources().getDisplayMetrics().density+0.5f); }
}
