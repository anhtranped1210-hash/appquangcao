package vn.autoclose.v1

import android.app.Activity
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.WindowManager
import android.widget.*

class MainActivity : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val names = listOf("ATK ×10", "Vàng ×10", "Tốc độ ATK ×2")
    private val readyAt = LongArray(3)
    private val counts = IntArray(3)
    private var running = false
    private var fast = true
    private var current = -1
    private var next = 0
    private var phase = 0
    private var deadline = 0L
    private var armedAt = 0L
    private lateinit var root: LinearLayout
    private lateinit var status: TextView
    private lateinit var summary: TextView
    private lateinit var startStop: Button
    private lateinit var mode: Switch
    private lateinit var board: LinearLayout
    private lateinit var ad: LinearLayout
    private lateinit var adText: TextView
    private lateinit var close: Button
    private val cards = mutableListOf<Button>()
    private val green = Color.rgb(35,130,70)
    private val red = Color.rgb(160,48,48)
    private val ink = Color.rgb(31,43,49)
    private fun now()=SystemClock.elapsedRealtime()
    private fun dp(v:Int)=(resources.displayMetrics.density*v).toInt()
    private fun rounded(c:Int)=GradientDrawable().apply {setColor(c);cornerRadius=dp(10).toFloat()}
    private fun label(s:String,size:Float,bold:Boolean=false):TextView=TextView(this).apply{
        text=s;textSize=size;setTextColor(ink);gravity=Gravity.CENTER
        if(bold)setTypeface(null,Typeface.BOLD)
        setPadding(dp(8),dp(8),dp(8),dp(8))
    }
    private fun button(s:String,c:Int):Button=Button(this).apply{
        text=s;isAllCaps=false;setTextColor(Color.WHITE);textSize=16f;background=rounded(c)
        setPadding(dp(10),dp(10),dp(10),dp(10))
    }
    private fun add(parent:LinearLayout,view:android.view.View){
        parent.addView(view,LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(8)})
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        root=LinearLayout(this).apply{
            orientation=LinearLayout.VERTICAL;setPadding(dp(16),dp(24),dp(16),dp(16))
            setBackgroundColor(Color.rgb(243,246,245))
        }
        add(root,label("AutoClose Lab",28f,true))
        add(root,label("MÔ PHỎNG • Không quảng cáo thật",14f))
        status=label("Đã dừng",16f,true);add(root,status)
        summary=label("",14f);add(root,summary)
        mode=Switch(this).apply{
            text="Thử nhanh: hồi 15 giây (tắt = 15 phút)"
            isChecked=true
            setOnCheckedChangeListener{_,v->fast=v}
        }
        add(root,mode)
        startStop=button("START",green)
        startStop.setOnClickListener{if(running)stop() else start()}
        add(root,startStop)
        board=LinearLayout(this).apply{orientation=LinearLayout.HORIZONTAL}
        for(i in names.indices){
            val col=LinearLayout(this).apply{
                orientation=LinearLayout.VERTICAL;setPadding(dp(4),dp(4),dp(4),dp(4))
            }
            add(col,label(names[i],15f,true))
            val b=button("Xem quảng cáo",green)
            b.setOnClickListener{if(current<0 && now()>=readyAt[i])openAd(i)}
            cards.add(b);add(col,b)
            board.addView(col,LinearLayout.LayoutParams(0,-2,1f))
        }
        add(root,board)
        ad=LinearLayout(this).apply{orientation=LinearLayout.VERTICAL;visibility=android.view.View.GONE}
        adText=label("",22f,true);add(ad,adText)
        close=button("",ink).apply{
            setOnClickListener{
                if(current>=0 && now()>=deadline){
                    if(phase==1){phase=2;deadline=now()+2000;armedAt=0}
                    else if(phase==2)finishAd()
                    render()
                }
            }
        }
        add(ad,close);add(root,ad)
        add(root,button("Đặt lại thử nghiệm",ink).apply{
            setOnClickListener{stop();current=-1;phase=0;next=0;readyAt.fill(0);counts.fill(0);render()}
        })
        setContentView(ScrollView(this).apply{addView(root)})
        render()
    }
    private fun start(){
        running=true;mode.isEnabled=false
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        handler.removeCallbacks(loop);handler.post(loop);render()
    }
    private fun stop(){
        running=false;mode.isEnabled=true;handler.removeCallbacks(loop)
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);render()
    }
    private fun openAd(i:Int){current=i;phase=1;deadline=now()+4000;armedAt=0;render()}
    private fun finishAd(){
        if(current<0)return
        counts[current]++
        readyAt[current]=now()+if(fast)15000L else 900000L
        next=(current+1)%3;current=-1;phase=0;armedAt=0;render()
    }
    private val loop=object:Runnable{
        override fun run(){
            if(!running)return
            render()
            if(current<0){
                for(step in 0..2){
                    val i=(next+step)%3
                    if(cards[i].isEnabled){cards[i].performClick();break}
                }
            }else if(close.isEnabled){
                if(armedAt==0L)armedAt=now()
                else if(now()-armedAt>=500){armedAt=0;close.performClick()}
            }
            handler.postDelayed(this,250)
        }
    }
    private fun render(){
        startStop.text=if(running)"STOP" else "START"
        startStop.background=rounded(if(running)red else green)
        summary.text="Hoàn tất: "+names.indices.joinToString("  |  "){names[it]+": "+counts[it]}
        status.text=when{
            !running->"Đã dừng"
            current>=0->"Đang xử lý: "+names[current]
            else->"Đang tìm ô Buff sẵn sàng"
        }
        board.visibility=if(current<0)android.view.View.VISIBLE else android.view.View.GONE
        ad.visibility=if(current>=0)android.view.View.VISIBLE else android.view.View.GONE
        for(i in cards.indices){
            val sec=((readyAt[i]-now()).coerceAtLeast(0)+999)/1000
            cards[i].text=if(sec==0L)"Xem quảng cáo" else String.format(java.util.Locale.ROOT,"%02d:%02d",sec/60,sec%60)
            cards[i].isEnabled=sec==0L
            cards[i].background=rounded(if(sec==0L)green else Color.rgb(171,100,35))
        }
        if(current>=0){
            val sec=((deadline-now()).coerceAtLeast(0)+999)/1000
            adText.text=if(phase==1)"Video mô phỏng • "+sec+"s" else "Màn hình kết thúc • "+sec+"s"
            close.isEnabled=sec==0L
            close.text=if(sec>0)"Chưa thể đóng" else if(phase==1)">>" else "X"
            close.alpha=if(close.isEnabled)1f else .4f
        }
    }
    override fun onPause(){stop();super.onPause()}
    override fun onDestroy(){handler.removeCallbacksAndMessages(null);super.onDestroy()}
}
