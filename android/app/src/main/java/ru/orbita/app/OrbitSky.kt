package ru.orbita.app

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.*
import kotlin.random.Random

/** Иллюстрация по мотивам web/sky.js. Координаты заданы в долях высоты. */
class OrbitSky(context: Context) : View(context) {
    private val brush = Paint(Paint.ANTI_ALIAS_FLAG)
    private fun color(hex: String) = Color.parseColor("#" + hex)

    private fun gradient(top: Float, bottom: Float, vararg colors: String) {
        brush.shader = LinearGradient(0f, top, 0f, bottom,
            colors.map(::color).toIntArray(), null, Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) = with(canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val random = Random(41)
        brush.color = Color.WHITE
        gradient(0f, h, "141441","31257D","7051CE","F28EAF","FFD493")
        drawRect(0f, 0f, w, h, brush)
        brush.shader = null
        repeat(110) {
            val x = random.nextFloat() * w
            val y = random.nextFloat() * h * .8f
            val r = (.002f + random.nextFloat() * .004f) * h
            brush.alpha = random.nextInt(90, 256)
            drawCircle(x, y, r, brush)
            if (it % 13 == 0) {
                drawOval(x-r, y-5*r, x+r, y+5*r, brush)
                drawOval(x-4*r, y-r, x+4*r, y+r, brush)
            }
        }
        brush.alpha = 255
        save()
        translate(w * .46f, h * .38f)
        rotate(-27f)
        brush.shader = LinearGradient(0f,0f,h*.43f,0f,Color.WHITE,Color.TRANSPARENT,Shader.TileMode.CLAMP)
        drawOval(0f, -h*.005f, h*.43f, h*.005f, brush)
        restore()
        planet(this, w*.758f, h*.48f, min(w*.115f,h*.257f))
        // Слои гор перекрывают нижнюю часть неба.
        listOf("9461B3", "593A95", "31216B", "191640").forEachIndexed { i, hex ->
            brush.color = color(hex)
            val ridge = Path()
            ridge.moveTo(0f,h)
            var noise = 0f
            for (step in 0..400) {
                val x = step / 400f
                noise = noise * .87f + (random.nextFloat() - .5f) * .025f
                val y = .76f + i*.043f + .055f*sin(x*6+i*2) + .025f*cos(x*17+i) + noise
                ridge.lineTo(x*w, y*h)
            }
            ridge.lineTo(w,h)
            drawPath(ridge, brush)
        }
    }

    private fun planet(canvas: Canvas, x: Float, y: Float, r: Float) = with(canvas) {
        save()
        translate(x,y)
        rotate(-23f)
        brush.shader = RadialGradient(0f,0f,1.52f*r,color("AAFFADCE"),Color.TRANSPARENT,Shader.TileMode.CLAMP)
        drawCircle(0f,0f,1.52f*r,brush)
        gradient(-r,r,"FFF6BE","FFAF94","F5709E","8B4ACD","4930AC")
        drawCircle(0f,0f,r,brush)
        brush.shader = null
        save()
        clipPath(Path().apply { addCircle(0f,0f,r,Path.Direction.CW) })
        val random = Random(25)
        brush.color = color("28FFF5CE")
        repeat(38) {
            val left = (random.nextFloat()*2 - 1.8f)*r
            val top = (random.nextFloat()*2 - 1)*r
            drawOval(left,top,left+random.nextFloat()*r*1.6f,top+random.nextFloat()*r*.09f,brush)
        }
        restore()
        brush.style = Paint.Style.STROKE
        fun ring(radius: Float, stroke: Float, hex: String) {
            brush.strokeWidth = r * stroke
            brush.color = color(hex)
            val a = Math.toDegrees(acos(.96 / radius)).toFloat()
            val b = r*radius
            drawArc(-b,-b*.19f,b,b*.19f,180+a,-180-2*a,false,brush)
        }
        ring(1.86f,.019f,"FFE2EA")
        ring(1.68f,.117f,"FFF0CA")
        ring(1.53f,.041f,"FFD2BE")
        brush.style = Paint.Style.FILL
        restore()
    }
}
