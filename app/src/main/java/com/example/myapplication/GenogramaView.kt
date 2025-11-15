package com.example.myapplication

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import org.json.JSONObject

class GenogramaView(context: Context, val json: JSONObject) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val size = 120f
    private val spacingX = 150f
    private val spacingY = 200f
    private val textSize = 30f

    // Controle de movimento (PAN)
    private var offsetX = 0f
    private var offsetY = 0f
    private var lastTouchX = 0f
    private var lastTouchY = 0f
    private var isDragging = false

    // Controle de zoom (PINCH)
    private var scaleFactor = 1.0f
    private val scaleDetector = ScaleGestureDetector(context, ScaleListener())

    // 🔁 Detecta rotação e redimensionamento da tela
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        // Reposiciona a visualização no centro ao girar
        if (oldw != 0 && oldh != 0) {
            val dx = (w - oldw) / 2f
            val dy = (h - oldh) / 2f
            offsetX += dx
            offsetY += dy
        }
        invalidate() // força redesenho
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scaleFactor, scaleFactor)
        canvas.drawColor(Color.WHITE)

        val paciente = json.getJSONObject("paciente")
        val irmaos = json.getJSONArray("irmaos")
        val filhos = json.getJSONArray("filhos")
        val pais = json.getJSONArray("pais")
        val tiosPaternos = json.getJSONArray("tiosPaternos")
        val tiosMaternos = json.getJSONArray("tiosMaternos")
        val avos = json.getJSONArray("avos")

        val centerX = width / 2f

        // -------------------- AVÓS --------------------
        val avoY = spacingY
        val avoSpacing = 140f

        val avoPaternoX = centerX - spacingX - avoSpacing / 2
        val avoPaternaX = centerX - spacingX + avoSpacing / 2
        drawMember(canvas, avoPaternoX, avoY, avos.getJSONObject(0))
        drawMember(canvas, avoPaternaX, avoY, avos.getJSONObject(1))
        drawLineRed(canvas, PointF(avoPaternoX, avoY), PointF(avoPaternaX, avoY))
        val paiX = (avoPaternoX + avoPaternaX) / 2

        val avoMaternoX = centerX + spacingX - avoSpacing / 2
        val avoMaternaX = centerX + spacingX + avoSpacing / 2
        drawMember(canvas, avoMaternoX, avoY, avos.getJSONObject(2))
        drawMember(canvas, avoMaternaX, avoY, avos.getJSONObject(3))
        drawLineRed(canvas, PointF(avoMaternoX, avoY), PointF(avoMaternaX, avoY))
        val maeX = (avoMaternoX + avoMaternaX) / 2

        val paisY = avoY + spacingY
        drawLineBlack(canvas, PointF(paiX, avoY), PointF(paiX, paisY))
        drawLineBlack(canvas, PointF(maeX, avoY), PointF(maeX, paisY))

        // -------------------- PAIS --------------------
        val pai = pais.getJSONObject(0)
        val mae = pais.getJSONObject(1)
        drawMember(canvas, paiX, paisY, pai)
        drawMember(canvas, maeX, paisY, mae)
        drawLineRed(canvas, PointF(paiX, paisY), PointF(maeX, paisY))

        // -------------------- TIOS --------------------
        val tioY = paisY
        var offset = -spacingX
        for (i in 0 until tiosPaternos.length()) {
            val t = tiosPaternos.getJSONObject(i)
            val x = paiX + offset
            drawMember(canvas, x, tioY, t)
            drawLineBlue(canvas, PointF(x, tioY), PointF(paiX, paisY))
            offset -= spacingX
        }

        offset = spacingX
        for (i in 0 until tiosMaternos.length()) {
            val t = tiosMaternos.getJSONObject(i)
            val x = maeX + offset
            drawMember(canvas, x, tioY, t)
            drawLineBlue(canvas, PointF(x, tioY), PointF(maeX, paisY))
            offset += spacingX
        }

        // -------------------- PACIENTE E IRMÃOS --------------------
        val pacienteY = paisY + spacingY
        val members = mutableListOf<JSONObject>()
        members.add(paciente)
        for (i in 0 until irmaos.length()) members.add(irmaos.getJSONObject(i))

        val startX = centerX - (members.size - 1) / 2f * spacingX
        val memberMap = mutableMapOf<JSONObject, PointF>()
        for ((i, m) in members.withIndex()) {
            val x = startX + i * spacingX
            drawMember(canvas, x, pacienteY, m)
            memberMap[m] = PointF(x, pacienteY)
        }

        drawLineBlack(canvas, PointF((paiX + maeX)/2, paisY), memberMap[paciente]!!)

        if (members.size > 1) {
            val yLine = pacienteY - size / 4
            val firstX = memberMap[members.first()]!!.x
            val lastX = memberMap[members.last()]!!.x
            paint.color = Color.BLUE
            paint.strokeWidth = 5f
            canvas.drawLine(firstX, yLine, lastX, yLine, paint)
            for (m in members) {
                val p = memberMap[m]!!
                drawLine(canvas, PointF(p.x, yLine), p)
            }
            paint.color = Color.BLACK
        }

        // -------------------- FILHOS --------------------
        val filhoY = pacienteY + spacingY
        if (filhos.length() > 0) {
            val startXFilho = centerX - (filhos.length()-1)/2f * spacingX
            for (i in 0 until filhos.length()) {
                val f = filhos.getJSONObject(i)
                val x = startXFilho + i * spacingX
                drawMember(canvas, x, filhoY, filhos.getJSONObject(i))
                drawLineBlack(canvas, memberMap[paciente]!!, PointF(x, filhoY))
            }
        }

        canvas.restore()
    }

    // ---- Funções auxiliares ----
    private fun drawMember(canvas: Canvas, x: Float, y: Float, member: JSONObject) {
        val sexo = member.optString("sexo", "Masculino")
        val status = member.optString("status", "Vivo")
        val nome = member.optString("nome", "")

        paint.color = if (status.contains("Falecido", true)) Color.GRAY else Color.GREEN
        paint.style = Paint.Style.FILL

        if (sexo.contains("Feminino", true))
            canvas.drawCircle(x, y, size / 2, paint)
        else
            canvas.drawRect(x - size / 2, y - size / 2, x + size / 2, y + size / 2, paint)

        paint.color = Color.BLACK
        paint.textSize = textSize
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(nome, x, y + size, paint)
    }

    private fun drawLine(canvas: Canvas, start: PointF, end: PointF) {
        paint.color = Color.BLACK
        paint.strokeWidth = 5f
        canvas.drawLine(start.x, start.y, end.x, end.y, paint)
    }

    private fun drawLineRed(canvas: Canvas, start: PointF, end: PointF) {
        paint.color = Color.RED
        paint.strokeWidth = 5f
        canvas.drawLine(start.x, start.y, end.x, end.y, paint)
        paint.color = Color.BLACK
    }

    private fun drawLineBlue(canvas: Canvas, start: PointF, end: PointF) {
        paint.color = Color.BLUE
        paint.strokeWidth = 5f
        canvas.drawLine(start.x, start.y, end.x, end.y, paint)
        paint.color = Color.BLACK
    }

    private fun drawLineBlack(canvas: Canvas, start: PointF, end: PointF) {
        paint.color = Color.BLACK
        paint.strokeWidth = 5f
        canvas.drawLine(start.x, start.y, end.x, end.y, paint)
    }

    // ---- Detecta arraste e zoom ----
    override fun onTouchEvent(event: MotionEvent): Boolean {
        scaleDetector.onTouchEvent(event)

        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
                isDragging = true
            }
            MotionEvent.ACTION_MOVE -> {
                if (!scaleDetector.isInProgress && isDragging) {
                    val dx = event.x - lastTouchX
                    val dy = event.y - lastTouchY
                    offsetX += dx
                    offsetY += dy
                    invalidate()
                }
                lastTouchX = event.x
                lastTouchY = event.y
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                isDragging = false
            }
        }
        return true
    }

    private inner class ScaleListener : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean {
            scaleFactor *= detector.scaleFactor
            scaleFactor = scaleFactor.coerceIn(0.5f, 3.0f) // limites de zoom
            invalidate()
            return true
        }
    }
}
