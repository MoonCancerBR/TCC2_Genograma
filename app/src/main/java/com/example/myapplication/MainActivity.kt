package com.example.myapplication

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.io.File
import org.json.JSONObject
import androidx.core.content.FileProvider

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerPacientes: RecyclerView
    private lateinit var adapter: PacientesAdapter
    private var firestoreListener: ListenerRegistration? = null

    // ------------------- ACTIVITY RESULT API ------------------- //
    private val importPacienteLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            importarPaciente(it)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val btnLogout = findViewById<Button>(R.id.btnLogout)
        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        recyclerPacientes = findViewById(R.id.pacientesRecyclerView)
        recyclerPacientes.layoutManager = LinearLayoutManager(this)

        findViewById<FloatingActionButton>(R.id.btnNovoPaciente).setOnClickListener {
            startActivity(Intent(this, FormActivity::class.java))
        }

        // Activity Result API para importar JSON
        val importPacienteLauncher = registerForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.GetContent()
        ) { uri ->
            uri?.let { importarPaciente(it) }
        }

        // Botão para importar paciente manualmente
        val btnImportarPaciente = findViewById<Button>(R.id.btnImportarPaciente)
        btnImportarPaciente.setOnClickListener {
            importPacienteLauncher.launch("application/json")
        }

        // Checa se o app foi aberto por um arquivo compartilhado
        intent?.data?.let { uri ->
            importarPaciente(uri)
        }
    }

    /** ---------------------- COMPARTILHAR PACIENTE ---------------------- **/
    fun compartilharPaciente(arquivo: File) {
        val uri: Uri = FileProvider.getUriForFile(
            this,
            "${packageName}.provider",
            arquivo
        )

        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        startActivity(Intent.createChooser(intent, "Compartilhar paciente"))
    }

    /** ---------------------- IMPORTAR PACIENTE ---------------------- **/
    private fun importarPaciente(uri: Uri) {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val pastaUsuario = File(filesDir, usuario.uid)
        if (!pastaUsuario.exists()) pastaUsuario.mkdirs()

        val filename = "dados_${System.currentTimeMillis()}.json"
        val destino = File(pastaUsuario, filename)

        try {
            contentResolver.openInputStream(uri)?.use { input ->
                destino.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            carregarLista()
            salvarPacienteNoFirestore(destino)
            Toast.makeText(this, "Paciente importado com sucesso!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao importar paciente: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun syncFromFirestore() {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()
        val pastaUsuario = File(filesDir, usuario.uid)
        if (!pastaUsuario.exists()) pastaUsuario.mkdirs()

        db.collection("usuarios")
            .document(usuario.uid)
            .collection("pacientes")
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener

                snapshots?.documents?.forEach { doc ->
                    val filename = doc.id
                    val json = doc.get("conteudo") ?: return@forEach
                    val arquivo = File(pastaUsuario, filename)
                    arquivo.writeText(JSONObject(json as Map<*, *>).toString(4))
                }

                carregarLista()
            }
    }

    override fun onResume() {
        super.onResume()
        syncFromFirestore()
    }

    override fun onPause() {
        super.onPause()
        firestoreListener?.remove()
    }

    private fun setupFirestoreListener() {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()
        val pastaUsuario = File(filesDir, usuario.uid)
        if (!pastaUsuario.exists()) pastaUsuario.mkdirs()

        firestoreListener = db.collection("usuarios")
            .document(usuario.uid)
            .collection("pacientes")
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener

                snapshots?.documents?.forEach { doc ->
                    val filename = doc.id
                    val jsonData = doc.getString("json") ?: return@forEach
                    val file = File(pastaUsuario, filename)
                    if (!file.exists() || file.readText() != jsonData) {
                        file.writeText(jsonData)
                    }
                }

                carregarLista()
            }
    }

    private fun carregarLista() {
        val arquivos = listarPacientes().toMutableList()

        adapter = PacientesAdapter(
            arquivos,
            onEditar = { arquivo ->
                startActivity(Intent(this, FormActivity::class.java).apply {
                    putExtra("filename", arquivo.name)
                })
            },
            onVer = { arquivo ->
                startActivity(Intent(this, ViewJsonActivity::class.java).apply {
                    putExtra("filename", arquivo.name)
                })
            },
            onExcluir = { arquivo ->
                excluirPaciente(arquivo)
            },
            onVerGenograma = { arquivo ->
                startActivity(Intent(this, GenogramaActivity::class.java).apply {
                    putExtra("filename", arquivo.name)
                })
            },
            onCompartilhar = { arquivo ->
                compartilharPaciente(arquivo)
            }
        )

        recyclerPacientes.adapter = adapter
    }

    private fun listarPacientes(): List<File> {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return emptyList()
        val pastaUsuario = File(filesDir, usuario.uid)
        if (!pastaUsuario.exists()) pastaUsuario.mkdir()

        return pastaUsuario.listFiles()
            ?.filter { it.name.startsWith("dados_") && it.name.endsWith(".json") }
            ?: emptyList()
    }

    private fun excluirPaciente(arquivo: File) {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()
        val filename = arquivo.name

        arquivo.delete()

        db.collection("usuarios")
            .document(usuario.uid)
            .collection("pacientes")
            .document(filename)
            .delete()
    }

    fun salvarPacienteNoFirestore(arquivo: File) {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()
        val jsonString = arquivo.readText()

        db.collection("usuarios")
            .document(usuario.uid)
            .collection("pacientes")
            .document(arquivo.name)
            .set(mapOf("json" to jsonString))
    }
}
