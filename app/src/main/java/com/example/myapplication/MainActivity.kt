package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import java.io.File
import org.json.JSONObject

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerPacientes: RecyclerView
    private lateinit var adapter: PacientesAdapter
    private var firestoreListener: ListenerRegistration? = null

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

        findViewById<FloatingActionButton>(R.id.btnNovoPaciente).setOnClickListener {
            startActivity(Intent(this, FormActivity::class.java))
        }

        recyclerPacientes.layoutManager = LinearLayoutManager(this)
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

                if (snapshots != null) {
                    for (doc in snapshots.documents) {
                        val filename = doc.id
                        val json = doc.get("conteudo") ?: continue
                        val arquivo = File(pastaUsuario, filename)

                        arquivo.writeText(JSONObject(json as Map<*, *>).toString(4))
                    }

                    carregarLista()
                }
            }
    }


    override fun onResume() {
        super.onResume()
        syncFromFirestore()
    }

    override fun onPause() {
        super.onPause()
        firestoreListener?.remove() // remove listener para não vazar memória
    }

    /** ---------------------- SYNC FIRESTORE ---------------------- **/

    private fun setupFirestoreListener() {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return

        val db = FirebaseFirestore.getInstance()
        val pastaUsuario = File(filesDir, usuario.uid)
        if (!pastaUsuario.exists()) pastaUsuario.mkdirs()

        // Listener em tempo real
        firestoreListener = db.collection("usuarios")
            .document(usuario.uid)
            .collection("pacientes")
            .addSnapshotListener { snapshots, error ->
                if (error != null) return@addSnapshotListener

                // Baixar/atualizar arquivos locais
                snapshots?.documents?.forEach { doc ->
                    val filename = doc.id
                    val jsonData = doc.getString("json") ?: return@forEach
                    val file = File(pastaUsuario, filename)

                    // Só atualiza se local não existe ou conteúdo é diferente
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
            }
        )

        recyclerPacientes.adapter = adapter
    }

    /** ---------------------- MANIPULAÇÃO DE ARQUIVOS ---------------------- **/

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

        // Excluir localmente
        arquivo.delete()

        // Excluir no Firestore
        db.collection("usuarios")
            .document(usuario.uid)
            .collection("pacientes")
            .document(filename)
            .delete()
    }

    /** ---------------------- SALVAR ALTERAÇÕES ---------------------- **/

    // Função pública que FormActivity pode chamar após salvar JSON localmente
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
