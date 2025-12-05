package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.UUID

class BasicDataActivity : AppCompatActivity() {

    private lateinit var repository: DataRepository
    private var isEditing = false
    private var pacienteId: String? = null

    private lateinit var editNome: EditText
    private lateinit var editIdade: EditText
    private lateinit var spinnerSexo: Spinner
    private lateinit var editInfoSaude: EditText
    private lateinit var btnSalvar: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_basic_data)

        repository = DataRepository(this)

        editNome = findViewById(R.id.editNome)
        editIdade = findViewById(R.id.editIdade)
        spinnerSexo = findViewById(R.id.spinnerSexo)
        editInfoSaude = findViewById(R.id.editInfoSaude)
        btnSalvar = findViewById(R.id.btnSalvarBasico)

        configurarSpinnerSexo()

        pacienteId = intent.getStringExtra("pacienteId")
        if (pacienteId != null) {
            isEditing = true
            btnSalvar.text = "Atualizar e voltar"
            carregarPaciente(pacienteId!!)
        }

        btnSalvar.setOnClickListener {
            salvarPaciente()
        }
    }

    private fun configurarSpinnerSexo() {
        val adapter = ArrayAdapter.createFromResource(
            this,
            R.array.sexo_options,
            android.R.layout.simple_spinner_item
        )
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinnerSexo.adapter = adapter
    }

    private fun carregarPaciente(id: String) {
        lifecycleScope.launch {
            val paciente = repository.getPaciente(id)

            paciente?.let {
                editNome.setText(it.nome)
                editIdade.setText(it.idade.toString())
                editInfoSaude.setText(it.infoSaude)

                val pos = (spinnerSexo.adapter as ArrayAdapter<String>)
                    .getPosition(it.sexo)
                spinnerSexo.setSelection(pos)
            }
        }
    }

    private fun salvarPaciente() {
        val nome = editNome.text.toString()
        val idade = editIdade.text.toString().toIntOrNull() ?: 0
        val sexo = spinnerSexo.selectedItem?.toString() ?: ""
        val infoSaude = editInfoSaude.text.toString()

        if (nome.isEmpty() || idade <= 0) {
            Toast.makeText(this, "Preencha nome e idade válidos.", Toast.LENGTH_SHORT).show()
            return
        }

        // 🔥 Garante ID local se for novo paciente
        val idFinal = pacienteId ?: UUID.randomUUID().toString()

        val paciente = Paciente(
            id = idFinal,
            nome = nome,
            sexo = sexo,
            idade = idade,
            infoSaude = infoSaude
        )

        lifecycleScope.launch {
            val saved = repository.savePaciente(paciente)

            // 🔥 Mesmo offline, saved será null, mas usamos o ID local
            val idParaAbrir = saved?.id ?: paciente.id

            Toast.makeText(this@BasicDataActivity, "Paciente salvo!", Toast.LENGTH_SHORT).show()

            if (isEditing) {
                finish()
            } else {
                Intent(this@BasicDataActivity, PatientDetailActivity::class.java).apply {
                    putExtra("pacienteId", idParaAbrir)
                    startActivity(this)
                }
                finish()
            }
        }
    }
}
