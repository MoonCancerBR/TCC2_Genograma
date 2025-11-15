package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.firebase.auth.FirebaseAuth
import java.io.File

class MainActivity : AppCompatActivity() {

    private lateinit var recyclerPacientes: RecyclerView
    private lateinit var adapter: PacientesAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)   // ← ISSO TEM QUE VIR ANTES DE findViewById

        // ---- BOTÃO DE LOGOUT ----
        val btnLogout = findViewById<Button>(R.id.btnLogout)
        btnLogout.setOnClickListener {
            FirebaseAuth.getInstance().signOut()

            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }

        recyclerPacientes = findViewById(R.id.pacientesRecyclerView)

        // ---- NOVO PACIENTE ----
        findViewById<FloatingActionButton>(R.id.btnNovoPaciente).setOnClickListener {
            val intent = Intent(this, FormActivity::class.java)
            startActivity(intent)
        }
    }

    override fun onResume() {
        super.onResume()
        carregarLista()
    }

    private fun carregarLista() {
        val arquivos = listarPacientes().toMutableList()
        adapter = PacientesAdapter(
            arquivos,
            onEditar = { arquivo ->
                val intent = Intent(this, FormActivity::class.java)
                intent.putExtra("filename", arquivo.name)
                startActivity(intent)
            },
            onVer = { arquivo ->
                val intent = Intent(this, ViewJsonActivity::class.java)
                intent.putExtra("filename", arquivo.name)
                startActivity(intent)
            },
            onExcluir = { arquivo ->
                if (arquivo.delete()) {
                    Snackbar.make(recyclerPacientes, "Paciente excluído!", Snackbar.LENGTH_SHORT).show()
                } else {
                    Snackbar.make(recyclerPacientes, "Erro ao excluir!", Snackbar.LENGTH_SHORT).show()
                }
            },
            onVerGenograma = { arquivo ->
                val intent = Intent(this, GenogramaActivity::class.java)
                intent.putExtra("filename", arquivo.name)
                startActivity(intent)
            }
        )
        recyclerPacientes.layoutManager = LinearLayoutManager(this)
        recyclerPacientes.adapter = adapter
    }

    private fun listarPacientes(): List<File> {
        return filesDir.listFiles()
            ?.filter { it.name.startsWith("dados_") && it.name.endsWith(".json") }
            ?: emptyList()
    }

}
