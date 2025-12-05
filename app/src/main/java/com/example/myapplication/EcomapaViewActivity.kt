package com.example.myapplication

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.json.JSONObject

class EcomapaViewActivity : AppCompatActivity() {

    private lateinit var repository: DataRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        repository = DataRepository(this)

        val pacienteId = intent.getStringExtra("pacienteId")
        val itemId = intent.getStringExtra("itemId") // ID do Ecomapa

        if (pacienteId == null || itemId == null) {
            // Lógica de erro ou fallback
            finish()
            return
        }

        loadEcomapa(pacienteId, itemId)
    }

    private fun loadEcomapa(pacienteId: String, itemId: String) {
        lifecycleScope.launch {
            val paciente = repository.getPaciente(pacienteId)
            val ecomapa = paciente?.ecomapas?.find { it.id == itemId }

            ecomapa?.let {
                try {
                    val json = JSONObject(it.jsonConteudo)
                    // Assume que EcomapaView é a View customizada
                    setContentView(EcomapaView(this@EcomapaViewActivity, json))
                } catch (e: Exception) {
                    // Tratar erro de parsing JSON
                    finish()
                }
            } ?: run {
                // Ecomapa não encontrado
                finish()
            }
        }
    }
}