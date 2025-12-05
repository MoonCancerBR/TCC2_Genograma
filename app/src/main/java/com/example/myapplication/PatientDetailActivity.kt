package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

class PatientDetailActivity : AppCompatActivity() {

    private lateinit var repository: DataRepository
    private lateinit var pacienteId: String
    private var paciente: Paciente? = null

    private lateinit var tvNomePaciente: TextView
    private lateinit var tvInfoBasica: TextView
    private lateinit var btnCriarGenograma: Button
    private lateinit var btnCriarEcomapa: Button
    private lateinit var recyclerGenogramas: RecyclerView
    private lateinit var recyclerEcomapas: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_patient_detail)

        repository = DataRepository(this)
        pacienteId = intent.getStringExtra("pacienteId") ?: run {
            Toast.makeText(this, "ID do paciente não fornecido.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        tvNomePaciente = findViewById(R.id.tvNomePaciente)
        tvInfoBasica = findViewById(R.id.tvInfoBasica)
        btnCriarGenograma = findViewById(R.id.btnCriarGenograma)
        btnCriarEcomapa = findViewById(R.id.btnCriarEcomapa)
        recyclerGenogramas = findViewById(R.id.recyclerGenogramas)
        recyclerEcomapas = findViewById(R.id.recyclerEcomapas)

        recyclerGenogramas.layoutManager = LinearLayoutManager(this)
        recyclerEcomapas.layoutManager = LinearLayoutManager(this)

        setupListeners()
    }

    override fun onResume() {
        super.onResume()
        loadPatientData()
    }

    private fun setupListeners() {
        btnCriarGenograma.setOnClickListener {
            // Leva para o formulário de Genograma (FormActivity)
            startActivity(Intent(this, FormActivity::class.java).apply {
                putExtra("pacienteId", pacienteId)
            })
        }

        btnCriarEcomapa.setOnClickListener {
            // Leva para o formulário de Ecomapa (EcomapaActivity)
            startActivity(Intent(this, EcomapaActivity::class.java).apply {
                putExtra("pacienteId", pacienteId)
            })
        }
    }

    private fun loadPatientData() {
        lifecycleScope.launch {
            paciente = repository.getPaciente(pacienteId)
            paciente?.let {
                tvNomePaciente.text = "${it.nome} (${it.idade} anos)"
                tvInfoBasica.text = "Sexo: ${it.sexo} | Saúde: ${it.infoSaude}"

                setupGenogramaAdapter(it.genogramas)
                setupEcomapaAdapter(it.ecomapas)
            } ?: run {
                Toast.makeText(this@PatientDetailActivity, "Paciente não encontrado.", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun setupGenogramaAdapter(genogramas: List<Genograma>) {
        val adapter = GenogramaEcomapaAdapter(
            items = genogramas.map {
                GenogramaEcomapaAdapter.Item(
                    id = it.id,
                    titulo = "Genograma - ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it.dataCriacao))}",
                    tipo = "Genograma"
                )
            }.toMutableList(),
            onVer = { id ->
                // Navegar para a visualização do Genograma
                startActivity(Intent(this, GenogramaActivity::class.java).apply {
                    putExtra("pacienteId", pacienteId)
                    putExtra("itemId", id)
                })
            },
            onEditar = { id ->
                // Navegar para a edição do Genograma (FormActivity)
                startActivity(Intent(this, FormActivity::class.java).apply {
                    putExtra("pacienteId", pacienteId)
                    putExtra("itemId", id)
                })
            },
            onExcluir = { id ->
                // Lógica de exclusão (será implementada no Repositório)
                Toast.makeText(this, "Excluir Genograma $id", Toast.LENGTH_SHORT).show()
            }
        )
        recyclerGenogramas.adapter = adapter
    }

    private fun setupEcomapaAdapter(ecomapas: List<Ecomapa>) {
        val adapter = GenogramaEcomapaAdapter(
            items = ecomapas.map {
                GenogramaEcomapaAdapter.Item(
                    id = it.id,
                    titulo = "Ecomapa - ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date(it.dataCriacao))}",
                    tipo = "Ecomapa"
                )
            }.toMutableList(),
            onVer = { id ->
                // Navegar para a visualização do Ecomapa
                startActivity(Intent(this, EcomapaViewActivity::class.java).apply {
                    putExtra("pacienteId", pacienteId)
                    putExtra("itemId", id)
                })
            },
            onEditar = { id ->
                // Navegar para a edição do Ecomapa (EcomapaActivity)
                startActivity(Intent(this, EcomapaActivity::class.java).apply {
                    putExtra("pacienteId", pacienteId)
                    putExtra("itemId", id)
                })
            },
            onExcluir = { id ->
                // Lógica de exclusão (será implementada no Repositório)
                Toast.makeText(this, "Excluir Ecomapa $id", Toast.LENGTH_SHORT).show()
            }
        )
        recyclerEcomapas.adapter = adapter
    }
}