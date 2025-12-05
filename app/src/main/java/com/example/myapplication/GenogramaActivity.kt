package com.example.myapplication

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import android.widget.Toast
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import org.json.JSONObject

class GenogramaActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pacienteId = intent.getStringExtra("pacienteId")
        val itemId = intent.getStringExtra("itemId")

        if (pacienteId == null || itemId == null) {
            Toast.makeText(this, "Erro: IDs não fornecidos para visualização.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        loadGenograma(pacienteId, itemId)
    }

    private fun loadGenograma(pacienteId: String, itemId: String) {
        lifecycleScope.launch {
            val repository = DataRepository(this@GenogramaActivity)
            val paciente = repository.getPaciente(pacienteId)
            val genograma = paciente?.genogramas?.find { it.id == itemId }

            if (genograma != null) {
                try {
                    val json = JSONObject(genograma.jsonConteudo)
                    setContentView(GenogramaView(this@GenogramaActivity, json))
                } catch (e: Exception) {
                    Toast.makeText(this@GenogramaActivity, "Erro ao processar JSON do Genograma.", Toast.LENGTH_LONG).show()
                    e.printStackTrace()
                    finish()
                }
            } else {
                Toast.makeText(this@GenogramaActivity, "Genograma não encontrado.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }
}