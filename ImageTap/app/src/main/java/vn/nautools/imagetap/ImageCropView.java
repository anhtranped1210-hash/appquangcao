package vn.nautools.imagetap;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

public class ImageCropView extends View {
    private final Bitmap image;
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final RectF selection=new RectF();
    private float startX,startY;
    private boolean selected=false;

    public ImageCropView(Context context,Bitmap image) { super(context); this.image=image; }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if(image==null||getWidth()==0||getHeight()==0) return;
        RectF dest=new RectF(0,0,getWidth(),getHeight());
        canvas.drawBitmap(image,null,dest,paint);
        canvas.drawColor(0x66000000);
        if(selected) {
            int save=canvas.save(); canvas.clipRect(selection);
            canvas.drawBitmap(image,null,dest,paint); canvas.restoreToCount(save);
            paint.setColor(0xFF54E0B3); paint.setStyle(Paint.Style.STROKE); paint.setStrokeWidth(dp(3));
            canvas.drawRoundRect(selection,dp(7),dp(7),paint);
            paint.setStyle(Paint.Style.FILL); paint.setColor(Color.WHITE); paint.setTextSize(dp(14));
            canvas.drawText("VÙNG NHẬN DẠNG",selection.left+dp(6),Math.max(dp(18),selection.top-dp(8)),paint);
        }
    }

    @Override public boolean onTouchEvent(MotionEvent event) {
        float x=Math.max(0,Math.min(getWidth(),event.getX()));
        float y=Math.max(0,Math.min(getHeight(),event.getY()));
        if(event.getAction()==MotionEvent.ACTION_DOWN) { startX=x; startY=y; selection.set(x,y,x,y); selected=true; invalidate(); return true; }
        if(event.getAction()==MotionEvent.ACTION_MOVE) { selection.set(Math.min(startX,x),Math.min(startY,y),Math.max(startX,x),Math.max(startY,y)); invalidate(); return true; }
        if(event.getAction()==MotionEvent.ACTION_UP) { selection.set(Math.min(startX,x),Math.min(startY,y),Math.max(startX,x),Math.max(startY,y)); invalidate(); return true; }
        return true;
    }

    public RectF getSelection() { return selected?new RectF(selection):null; }
    private float dp(int value) { return value*getResources().getDisplayMetrics().density; }
}
