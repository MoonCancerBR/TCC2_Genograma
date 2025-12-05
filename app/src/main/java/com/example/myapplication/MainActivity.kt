package com.example.myapplication

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit
import com.example.myapplication.sync.SyncManager
import com.example.myapplication.sync.SyncWorker

private const val REQUEST_CODE_IMPORT_JSON = 1001

class MainActivity : AppCompatActivity() {

    private lateinit var repository: DataRepository
    private lateinit var adapter: PacientesAdapter
    private lateinit var recyclerView: RecyclerView
    private val pacientes = mutableListOf<Paciente>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        repository = DataRepository(this)

        // 🔄 Configura WorkManager para sincronização automática
        val workRequest = PeriodicWorkRequestBuilder<SyncWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "SyncWorker",
            ExistingPeriodicWorkPolicy.KEEP,
            workRequest
        )

        // Verifica intents (importação)
        handleIntent(intent)

        // RecyclerView
        recyclerView = findViewById(R.id.pacientesRecyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)

        adapter = PacientesAdapter(
            pacientes,
            onVer = { paciente ->
                val intent = Intent(this, PatientDetailActivity::class.java)
                intent.putExtra("pacienteId", paciente.id)
                startActivity(intent)
            },
            onExcluir = { paciente ->
                lifecycleScope.launch {
                    try {
                        repository.deletePaciente(paciente.id)
                        val position = pacientes.indexOf(paciente)
                        if (position != -1) {
                            pacientes.removeAt(position)
                            adapter.notifyItemRemoved(position)
                        }
                        Toast.makeText(this@MainActivity, "Paciente removido!", Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Erro: ${e.message}", Toast.LENGTH_LONG).show()
                    }
                }
            },
            onCompartilhar = { paciente ->
                lifecycleScope.launch {
                    val file = repository.savePacienteJsonLocally(paciente)
                    if (file != null) shareFile(file)
                }
            }
        )
        recyclerView.adapter = adapter

        // Botões
        findViewById<Button>(R.id.btnLogout).setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }

        findViewById<FloatingActionButton>(R.id.btnNovoPaciente).setOnClickListener {
            startActivity(Intent(this, BasicDataActivity::class.java))
        }

        findViewById<Button>(R.id.btnImportarPaciente).setOnClickListener {
            val intent = Intent(Intent.ACTION_GET_CONTENT).apply { type = "application/json" }
            startActivityForResult(intent, REQUEST_CODE_IMPORT_JSON)
        }
    }

    // Import via intent
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        val uri = when (intent.action) {
            Intent.ACTION_VIEW -> intent.data
            Intent.ACTION_SEND -> intent.getParcelableExtra(Intent.EXTRA_STREAM)
            else -> null
        }
        uri?.let { importPaciente(it) }
    }

    // Import via seletor de arquivos
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_IMPORT_JSON && resultCode == RESULT_OK) {
            data?.data?.let { importPaciente(it) }
        }
    }

    private fun importPaciente(uri: Uri) {
        lifecycleScope.launch {
            try {
                val jsonString = contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.readText()

                if (jsonString != null) {
                    val paciente = repository.importPacienteFromJson(jsonString)
                    if (paciente != null) {
                        Toast.makeText(this@MainActivity, "Importado com sucesso!", Toast.LENGTH_LONG).show()
                        loadPacientes()
                    }
                }
            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Erro: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }

    override fun onResume() {
        super.onResume()
        loadPacientes()
    }

    override fun onStart() {
        super.onStart()
        // ✨ Sincroniza tudo ao abrir
        SyncManager(this).syncAllIfOnline()
    }

    private fun loadPacientes() {
        lifecycleScope.launch {
            val lista = repository.getPacientes()
            pacientes.clear()
            pacientes.addAll(lista)
            adapter.notifyDataSetChanged()
        }
    }

    private fun shareFile(file: File) {
        val uri = FileProvider.getUriForFile(this, applicationContext.packageName + ".provider", file)
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        startActivity(Intent.createChooser(shareIntent, "Compartilhar Paciente"))
    }
}
