package com.example.myapplication

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.ScaleGestureDetector
import android.view.View
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.sin

class EcomapaView(context: Context, val json: JSONObject) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val sizePaciente = 150f
    private val sizeSistema = 100f
    private val radiusEcomapa = 400f // Raio para posicionar os sistemas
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

    // Classe auxiliar para armazenar a posição de um sistema
    data class SistemaPos(val nome: String, val conexao: String, val x: Float, val y: Float)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        canvas.save()
        canvas.translate(offsetX, offsetY)
        canvas.scale(scaleFactor, scaleFactor)
        canvas.drawColor(Color.WHITE)

        val paciente = json.optJSONObject("paciente")
        val sistemas = json.optJSONArray("sistemas")

        if (paciente == null || sistemas == null) return

        val centerX = width / 2f
        val centerY = height / 2f

        // 1. Desenhar o Paciente (Círculo Central)
        paint.color = Color.parseColor("#1976D2") // Azul
        paint.style = Paint.Style.FILL
        canvas.drawCircle(centerX, centerY, sizePaciente, paint)

        // Desenhar o nome do paciente
        paint.color = Color.WHITE
        paint.textSize = textSize
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(paciente.optString("nome", "Paciente"), centerX, centerY + textSize / 3, paint)

        // 2. Posicionar e Desenhar os Sistemas
        val numSistemas = sistemas.length()
        val sistemasPos = mutableListOf<SistemaPos>()

        for (i in 0 until numSistemas) {
            val sistema = sistemas.getJSONObject(i)
            val nome = sistema.optString("nome", "Sistema")
            val conexao = sistema.optString("conexao", "Neutra")

            // Calcular a posição em um círculo ao redor do paciente
            val angle = 360f / numSistemas * i
            val rad = Math.toRadians(angle.toDouble())
            val x = centerX + radiusEcomapa * cos(rad).toFloat()
            val y = centerY + radiusEcomapa * sin(rad).toFloat()

            sistemasPos.add(SistemaPos(nome, conexao, x, y))

            // Desenhar o círculo do sistema
            paint.color = Color.parseColor("#4CAF50") // Verde
            paint.style = Paint.Style.FILL
            canvas.drawCircle(x, y, sizeSistema, paint)

            // Desenhar o nome do sistema
            paint.color = Color.WHITE
            paint.textSize = textSize * 0.8f
            canvas.drawText(nome, x, y + textSize / 4, paint)
        }

        // 3. Desenhar as Conexões
        for (sistema in sistemasPos) {
            // Configurar o estilo da linha com base na conexão
            when (sistema.conexao) {
                "Forte" -> {
                    paint.color = Color.BLACK
                    paint.strokeWidth = 8f
                    paint.pathEffect = null // Linha sólida
                }
                "Fraca" -> {
                    paint.color = Color.BLACK
                    paint.strokeWidth = 4f
                    paint.pathEffect = DashPathEffect(floatArrayOf(20f, 10f), 0f) // Linha tracejada
                }
                "Conflituosa" -> {
                    paint.color = Color.RED
                    paint.strokeWidth = 6f
                    paint.pathEffect = null // Linha sólida (poderia ser serrilhada)
                }
                else -> { // Neutra
                    paint.color = Color.GRAY
                    paint.strokeWidth = 4f
                    paint.pathEffect = null
                }
            }

            // Desenhar a linha entre o paciente e o sistema
            canvas.drawLine(centerX, centerY, sistema.x, sistema.y, paint)
        }

        // Resetar o PathEffect para o próximo desenho
        paint.pathEffect = null
        canvas.restore()
    }

    // ---- Detecta arraste e zoom (Reutilizado de GenogramaView) ----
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
