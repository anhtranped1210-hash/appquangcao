package vn.autoclose.v1

import android.graphics.Bitmap
import kotlin.math.*

/** Local, conservative matching of the two supplied white icon shapes. */
object CornerMatcher {
    data class Hit(val x: Float, val y: Float, val kind: String, val score: Float)
    private val masks = listOf("X" to listOf(
        ".................",".................","..##.........#...","..###.......##...",
        "...###.....##....","....###...##.....",".....###.##......","......####.......",
        ".......###.......","......#####......",".....##..###.....","....##....###....",
        "...##......###...","..##........##...",".................",".................","................."
    ), ">>>" to listOf(
        ".................",".................","..##....##.......","..###...###......",
        "...###...###.....","....###...###....",".....###...###...","......###...###..",
        ".......##....##..","......##....##...",".....##....##....","....##....##.....",
        "...##....##......","..##....##.......","..#.....#........",".................","................."
    ))
    fun find(source: Bitmap): Hit? {
        if (source.width < source.height) return null
        val w = min(768, source.width)
        val h = (source.height.toDouble()*w/source.width).roundToInt()
        if (h < 140) return null
        val bitmap = Bitmap.createScaledBitmap(source,w,h,true)
        val pixels = IntArray(w*h)
        bitmap.getPixels(pixels,0,w,0,0,w,h)
        if (bitmap !== source) bitmap.recycle()
        val luma = IntArray(pixels.size) { i ->
            val c = pixels[i]; (((c shr 16 and 255)*77 + (c shr 8 and 255)*150 + (c and 255)*29) shr 8)
        }
        val hits = mutableListOf<Hit>()
        val sides = listOf(0 to (w*.15).toInt(), (w*.85).toInt() to w)
        for (size in (max(12,(h*.035).toInt())..max(14,(h*.095).toInt()) step 2)) {
            val offsets = IntArray(17){ ((it+.5)*size/17).toInt().coerceIn(0,size-1) }
            for ((lo,hi) in sides) for (y in 0..max(0,(h*.17).toInt()-size) step 2) for (x in lo..(hi-size) step 2) {
                // Dark center or entirely flat patches cannot contain the sample icon.
                for ((kind,rows) in masks) {
                    var fg=0; var bg=0; var fn=0; var bn=0; var bright=0; var dark=0
                    for (j in 0..16) for (i in 0..16) {
                        val v=luma[(y+offsets[j])*w+x+offsets[i]]
                        if(rows[j][i]=='#'){fg+=v;fn++;if(v>=160)bright++}
                        else {bg+=v;bn++;if(v<155)dark++}
                    }
                    val a=fg.toFloat()/fn; val b=bg.toFloat()/bn
                    val p=bright.toFloat()/fn; val q=dark.toFloat()/bn
                    if(a>=174 && a-b>=80 && p>=.72f && q>=.82f) {
                        val score=(p+q)/2f + (a-b)/1500f
                        hits.add(Hit((x+size/2f)*source.width/w,(y+size/2f)*source.height/h,kind,score))
                    }
                }
            }
        }
        val top=hits.maxByOrNull{it.score} ?: return null
        val radius=source.height*.045f
        // Reject another distinct plausible target, including an alternate corner.
        if(hits.any{it.score>=top.score-.04f && hypot(it.x-top.x,it.y-top.y)>radius})return null
        return top
    }
}
