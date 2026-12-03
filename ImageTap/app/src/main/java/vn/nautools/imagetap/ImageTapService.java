package vn.nautools.imagetap;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorSpace;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.hardware.HardwareBuffer;
import android.os.Handler;
import android.os.Looper;
import android.view.Display;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ImageTapService extends AccessibilityService {
    private static final String PREFS = "imagetap";
    private static final String STEP_COUNT = "step_count";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private WindowManager windowManager;
    private TextView bubble;
    private View menu;
    private View cropWindow;
    private boolean running = false;
    private boolean scanning = false;
    private boolean repeatSequence = false;
    private int confirmedMatches = 0;
    private int pendingX = -1;
    private int pendingY = -1;
    private int currentStep = 0;
    private Bitmap captureBitmap;
    private ImageCropView cropView;

    private final Runnable scanLoop = new Runnable() {
        @Override public void run() {
            if (!running || scanning) return;
            int total = getStepCount();
            if (currentStep >= total) { finishSequence(); return; }
            Bitmap target = loadStep(currentStep);
            if (target == null) { stopSequence("LỖI ẢNH"); return; }
            scanning = true;
            if (bubble != null) bubble.setVisibility(View.INVISIBLE);
            takeScreenshot(Display.DEFAULT_DISPLAY, worker, new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult result) {
                    Bitmap frame = copyScreenshot(result);
                    handler.post(() -> { if (bubble != null) bubble.setVisibility(View.VISIBLE); });
                    if (frame == null) { target.recycle(); scanning = false; confirmedMatches = 0; scheduleScan(800); return; }
                    worker.execute(() -> {
                        int[] point = find(frame, target);
                        frame.recycle();
                        target.recycle();
                        handler.post(() -> {
                            scanning = false;
                            if (!running) return;
                            if (point != null && confirmedMatches == 0) {
                                pendingX=point[0]; pendingY=point[1]; confirmedMatches=1;
                                setBubble("KIỂM TRA " + (currentStep + 1) + "/" + getStepCount());
                                scheduleScan(300);
                            } else if (point != null && Math.abs(point[0]-pendingX)<=6 && Math.abs(point[1]-pendingY)<=6) {
                                confirmedMatches=0; pendingX=-1; pendingY=-1;
                                tap(point[0], point[1]);
                                currentStep++;
                                if (currentStep >= getStepCount() && repeatSequence) {
                                    currentStep=0;
                                    setBubble("LẶP 1/" + getStepCount());
                                    scheduleScan(1000);
                                } else if (currentStep >= getStepCount()) finishSequence();
                                else { setBubble("BƯỚC " + (currentStep + 1) + "/" + getStepCount()); scheduleScan(1000); }
                            } else if (point != null) {
                                pendingX=point[0]; pendingY=point[1]; confirmedMatches=1;
                                setBubble("KIỂM TRA " + (currentStep + 1) + "/" + getStepCount());
                                scheduleScan(300);
                            } else {
                                confirmedMatches=0; pendingX=-1; pendingY=-1;
                                setBubble("ĐỢI " + (currentStep + 1) + "/" + getStepCount());
                                scheduleScan(800);
                            }
                        });
                    });
                }
                @Override public void onFailure(int errorCode) {
                    target.recycle();
                    handler.post(() -> {
                        if (bubble != null) bubble.setVisibility(View.VISIBLE);
                        scanning = false;
                        confirmedMatches=0; pendingX=-1; pendingY=-1;
                        if (running) { setBubble("ĐỢI"); scheduleScan(1200); }
                    });
                }
            });
        }
    };

    @Override public void onServiceConnected() {
        super.onServiceConnected();
        windowManager = (WindowManager)getSystemService(WINDOW_SERVICE);
        showBubble();
    }

    @Override public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent event) {
        if (bubble == null && android.provider.Settings.canDrawOverlays(this)) showBubble();
    }

    @Override public void onInterrupt() { stopSequence("▶"); }

    @Override public void onDestroy() {
        stopSequence("▶");
        removeOverlay(menu); removeOverlay(cropWindow); removeOverlay(bubble);
        if (captureBitmap != null) captureBitmap.recycle();
        worker.shutdownNow();
        super.onDestroy();
    }

    private void showBubble() {
        if (bubble != null || !android.provider.Settings.canDrawOverlays(this)) return;
        bubble = new TextView(this);
        bubble.setText("▶"); bubble.setTextColor(Color.WHITE); bubble.setTextSize(14); bubble.setGravity(Gravity.CENTER);
        bubble.setBackground(background(0xFF167D6A)); bubble.setElevation(12f);
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(dp(70), dp(54),
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                android.graphics.PixelFormat.TRANSLUCENT);
        p.gravity = Gravity.TOP | Gravity.END; p.x = dp(12); p.y = dp(180);
        bubble.setOnTouchListener(new View.OnTouchListener() {
            float downX, downY; int startX, startY; boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                if (e.getAction() == MotionEvent.ACTION_DOWN) {
                    downX=e.getRawX(); downY=e.getRawY(); startX=p.x; startY=p.y; moved=false; return true;
                }
                if (e.getAction() == MotionEvent.ACTION_MOVE) {
                    float dx=e.getRawX()-downX, dy=e.getRawY()-downY;
                    if (Math.abs(dx)+Math.abs(dy)>12) moved=true;
                    if (moved) { p.x=Math.max(0,startX-(int)dx); p.y=Math.max(0,startY+(int)dy); windowManager.updateViewLayout(bubble,p); }
                    return true;
                }
                if (e.getAction() == MotionEvent.ACTION_UP && !moved) {
                    if (running) stopSequence("▶"); else showMenu();
                }
                return true;
            }
        });
        windowManager.addView(bubble,p);
    }

    private void showMenu() {
        removeOverlay(menu);
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL); panel.setPadding(dp(10),dp(8),dp(10),dp(8));
        panel.setBackground(background(0xF21B2824)); panel.setElevation(14f);
        int count = getStepCount();
        addMenuButton(panel,"＋  CHỤP BƯỚC MỚI",0xFF167D6A,() -> { hideMenu(); captureNewStep(); });
        addMenuButton(panel,"▶  CHẠY MỘT LẦN · " + count + " BƯỚC",0xFF275A4C,() -> { hideMenu(); startSequence(false); });
        addMenuButton(panel,"∞  LẶP LIÊN TỤC · " + count + " BƯỚC",0xFF315F50,() -> { hideMenu(); startSequence(true); });
        addMenuButton(panel,"ĐÓNG",0xFF43514B,() -> hideMenu());
        WindowManager.LayoutParams p=new WindowManager.LayoutParams(dp(224),-2,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                android.graphics.PixelFormat.TRANSLUCENT);
        p.gravity=Gravity.TOP|Gravity.END; p.x=dp(12); p.y=dp(240);
        menu=panel; windowManager.addView(menu,p);
    }

    private void addMenuButton(LinearLayout panel,String label,int color,Runnable action) {
        TextView item=new TextView(this); item.setText(label); item.setTextColor(Color.WHITE); item.setTextSize(14);
        item.setGravity(Gravity.CENTER_VERTICAL); item.setPadding(dp(12),0,dp(12),0); item.setBackground(background(color));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,dp(48)); lp.bottomMargin=dp(6); panel.addView(item,lp);
        item.setOnClickListener(v -> action.run());
    }

    private void hideMenu() { removeOverlay(menu); menu=null; }

    private void captureNewStep() {
        if (getStepCount() >= 30) { setBubble("ĐỦ 30"); return; }
        scanning=true;
        if (bubble != null) bubble.setVisibility(View.INVISIBLE);
        takeScreenshot(Display.DEFAULT_DISPLAY,worker,new TakeScreenshotCallback() {
            @Override public void onSuccess(ScreenshotResult result) {
                Bitmap shot=copyScreenshot(result);
                handler.post(() -> {
                    scanning=false;
                    if (bubble != null) bubble.setVisibility(View.VISIBLE);
                    if (shot == null) { setBubble("LỖI"); return; }
                    showCropWindow(shot);
                });
            }
            @Override public void onFailure(int errorCode) {
                handler.post(() -> { scanning=false; if (bubble!=null) bubble.setVisibility(View.VISIBLE); setBubble("LỖI"); });
            }
        });
    }

    private Bitmap copyScreenshot(ScreenshotResult result) {
        HardwareBuffer buffer=result.getHardwareBuffer();
        try {
            Bitmap hardware=Bitmap.wrapHardwareBuffer(buffer, ColorSpace.get(ColorSpace.Named.SRGB));
            return hardware==null?null:hardware.copy(Bitmap.Config.ARGB_8888,false);
        } catch (Exception e) { return null; }
        finally { buffer.close(); }
    }

    private void showCropWindow(Bitmap shot) {
        captureBitmap=shot;
        FrameLayout root=new FrameLayout(this);
        root.setBackgroundColor(Color.BLACK);
        cropView=new ImageCropView(this,shot);
        root.addView(cropView,new FrameLayout.LayoutParams(-1,-1));
        TextView title=new TextView(this); title.setText("Kéo khung ôm vùng cần nhận dạng"); title.setTextColor(Color.WHITE);
        title.setTextSize(15); title.setGravity(Gravity.CENTER); title.setBackgroundColor(0xE61B2824);
        FrameLayout.LayoutParams top=new FrameLayout.LayoutParams(-1,dp(54),Gravity.TOP); root.addView(title,top);
        LinearLayout footer=new LinearLayout(this); footer.setOrientation(LinearLayout.HORIZONTAL); footer.setPadding(dp(8),dp(8),dp(8),dp(8)); footer.setBackgroundColor(0xF21B2824);
        TextView cancel=footerButton("HỦY",0xFF43514B); TextView save=footerButton("LƯU BƯỚC",0xFF167D6A);
        footer.addView(cancel,new LinearLayout.LayoutParams(0,dp(50),1));
        LinearLayout.LayoutParams saveLp=new LinearLayout.LayoutParams(0,dp(50),1); saveLp.leftMargin=dp(8); footer.addView(save,saveLp);
        FrameLayout.LayoutParams bottom=new FrameLayout.LayoutParams(-1,dp(66),Gravity.BOTTOM); root.addView(footer,bottom);
        cancel.setOnClickListener(v -> closeCropWindow());
        save.setOnClickListener(v -> saveCapturedStep());
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(-1,-1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                android.graphics.PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.START;
        cropWindow=root; windowManager.addView(cropWindow,lp);
    }

    private TextView footerButton(String text,int color) {
        TextView b=new TextView(this); b.setText(text); b.setTextColor(Color.WHITE); b.setTextSize(14);
        b.setTypeface(null,1); b.setGravity(Gravity.CENTER); b.setBackground(background(color)); return b;
    }

    private void saveCapturedStep() {
        if (captureBitmap==null||cropView==null) return;
        RectF selection=cropView.getSelection();
        if (selection==null || selection.width()<dp(12) || selection.height()<dp(12)) { setBubble("CHỌN VÙNG"); return; }
        int left=Math.max(0,Math.round(selection.left/cropView.getWidth()*captureBitmap.getWidth()));
        int top=Math.max(0,Math.round(selection.top/cropView.getHeight()*captureBitmap.getHeight()));
        int right=Math.min(captureBitmap.getWidth(),Math.round(selection.right/cropView.getWidth()*captureBitmap.getWidth()));
        int bottom=Math.min(captureBitmap.getHeight(),Math.round(selection.bottom/cropView.getHeight()*captureBitmap.getHeight()));
        if (right-left<8||bottom-top<8) { setBubble("VÙNG QUÁ NHỎ"); return; }
        Bitmap crop=Bitmap.createBitmap(captureBitmap,left,top,right-left,bottom-top);
        int step=getStepCount()+1;
        File dir=new File(getFilesDir(),"steps"); if (!dir.exists()) dir.mkdirs();
        File out=stepFile(step);
        try (FileOutputStream stream=new FileOutputStream(out)) {
            crop.compress(Bitmap.CompressFormat.PNG,100,stream); stream.flush();
            getSharedPreferences(PREFS,MODE_PRIVATE).edit().putInt(STEP_COUNT,step).apply();
            closeCropWindow(); setBubble("ĐÃ LƯU " + step);
        } catch (Exception e) { setBubble("LỖI LƯU"); }
        crop.recycle();
    }

    private void closeCropWindow() {
        removeOverlay(cropWindow); cropWindow=null; cropView=null;
        if (captureBitmap!=null) { captureBitmap.recycle(); captureBitmap=null; }
    }

    private void startSequence(boolean repeat) {
        int count=getStepCount();
        if (count==0) { setBubble("0 BƯỚC"); return; }
        running=true; repeatSequence=repeat; currentStep=0; scanning=false;
        confirmedMatches=0; pendingX=-1; pendingY=-1;
        setBubble("BƯỚC 1/"+count); scheduleScan(100);
    }

    private void stopSequence(String text) {
        running=false; scanning=false; repeatSequence=false; confirmedMatches=0; pendingX=-1; pendingY=-1;
        handler.removeCallbacks(scanLoop); setBubble(text);
    }

    private void finishSequence() { stopSequence("XONG"); }
    private void scheduleScan(long delay) { if (running) handler.postDelayed(scanLoop,delay); }
    private void setBubble(String text) { handler.post(() -> { if (bubble!=null) bubble.setText(text); }); }
    private int getStepCount() { return getSharedPreferences(PREFS,MODE_PRIVATE).getInt(STEP_COUNT,0); }
    private File stepFile(int step) { return new File(new File(getFilesDir(),"steps"),"step-"+step+".png"); }
    private Bitmap loadStep(int step) { return BitmapFactory.decodeFile(stepFile(step+1).getAbsolutePath()); }

    private int[] find(Bitmap screen,Bitmap target) {
        float[] scales={1f,0.9f,1.1f,0.8f,1.2f,0.7f,1.3f,0.6f,0.5f,0.4f,0.3f,0.25f,1.4f,1.5f};
        int sw=screen.getWidth(),sh=screen.getHeight();
        int[] screenPixels=new int[sw*sh];
        screen.getPixels(screenPixels,0,sw,0,0,sw,sh);
        for(float scale:scales) {
            int tw=Math.max(8,Math.round(target.getWidth()*scale));
            int th=Math.max(8,Math.round(target.getHeight()*scale));
            if(tw>sw||th>sh) continue;
            Bitmap variant=(tw==target.getWidth()&&th==target.getHeight())
                    ?target:Bitmap.createScaledBitmap(target,tw,th,true);
            int[] point=findAtScale(screenPixels,sw,sh,variant);
            if(variant!=target) variant.recycle();
            if(point!=null) return point;
        }
        return null;
    }

    private int[] findAtScale(int[] screenPixels,int sw,int sh,Bitmap target) {
        int tw=target.getWidth(),th=target.getHeight();
        int[] t=new int[tw*th];
        target.getPixels(t,0,tw,0,0,tw,th);
        int[][] features=extractFeatures(t,tw,th);
        int total=features.length;
        int allowedMismatch=Math.max(2,total/8);
        for(int y=0;y<=sh-th;y+=4) for(int x=0;x<=sw-tw;x+=4) {
            int mismatch=0;
            for(int[] feature:features) {
                int a=feature[2],b=screenPixels[(y+feature[1])*sw+x+feature[0]];
                if(colorDistance(a,b)>230&&++mismatch>allowedMismatch) break;
            }
            if(mismatch<=allowedMismatch) {
                for(int oy=-3;oy<=3;oy++) for(int ox=-3;ox<=3;ox++) {
                    int exactX=x+ox,exactY=y+oy;
                    if(exactX>=0&&exactY>=0&&exactX+tw<=sw&&exactY+th<=sh
                            &&verifyCandidate(screenPixels,sw,features,exactX,exactY))
                        return new int[]{exactX+tw/2,exactY+th/2};
                }
            }
        }
        return null;
    }

    private int[][] extractFeatures(int[] pixels,int width,int height) {
        long red=0,green=0,blue=0,count=0;
        for(int x=0;x<width;x++) {
            int top=pixels[x],bottom=pixels[(height-1)*width+x];
            red+=Color.red(top)+Color.red(bottom); green+=Color.green(top)+Color.green(bottom); blue+=Color.blue(top)+Color.blue(bottom); count+=2;
        }
        for(int y=1;y<height-1;y++) {
            int left=pixels[y*width],right=pixels[y*width+width-1];
            red+=Color.red(left)+Color.red(right); green+=Color.green(left)+Color.green(right); blue+=Color.blue(left)+Color.blue(right); count+=2;
        }
        int bg=Color.rgb((int)(red/count),(int)(green/count),(int)(blue/count));
        int nx=Math.min(36,width),ny=Math.min(36,height);
        ArrayList<int[]> selected=new ArrayList<>();
        for(int j=0;j<ny;j++) for(int i=0;i<nx;i++) {
            int x=Math.min(width-1,(i*width)/(nx-1)),y=Math.min(height-1,(j*height)/(ny-1));
            int color=pixels[y*width+x];
            if(colorDistance(color,bg)>=105) selected.add(new int[]{x,y,color});
        }
        if(selected.size()<8) {
            selected.clear();
            for(int j=0;j<ny;j++) for(int i=0;i<nx;i++) {
                int x=Math.min(width-1,(i*width)/(nx-1)),y=Math.min(height-1,(j*height)/(ny-1));
                selected.add(new int[]{x,y,pixels[y*width+x]});
            }
        }
        int limit=Math.min(320,selected.size());
        int[][] result=new int[limit][3];
        for(int i=0;i<limit;i++) result[i]=selected.get((int)((long)i*selected.size()/limit));
        return result;
    }

    private boolean verifyCandidate(int[] screen,int sw,int[][] features,int x,int y) {
        int mismatch=0,allowed=Math.max(2,features.length/12);
        for(int[] feature:features) {
            int actual=screen[(y+feature[1])*sw+x+feature[0]];
            if(colorDistance(feature[2],actual)>230&&++mismatch>allowed) return false;
        }
        return true;
    }

    private int colorDistance(int a,int b) {
        return Math.abs(Color.red(a)-Color.red(b))+Math.abs(Color.green(a)-Color.green(b))+Math.abs(Color.blue(a)-Color.blue(b));
    }

    private void tap(int x,int y) {
        Path path=new Path(); path.moveTo(x,y);
        GestureDescription gesture=new GestureDescription.Builder()
                .addStroke(new GestureDescription.StrokeDescription(path,0,80)).build();
        dispatchGesture(gesture,null,null);
    }

    private void removeOverlay(View view) {
        if(view!=null&&windowManager!=null) try { windowManager.removeView(view); } catch(Exception ignored) { }
    }
    private android.graphics.drawable.GradientDrawable background(int color) {
        android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(16)); d.setStroke(dp(1),0x55FFFFFF); return d;
    }
    private int dp(int x) { return (int)(x*getResources().getDisplayMetrics().density+0.5f); }
}
