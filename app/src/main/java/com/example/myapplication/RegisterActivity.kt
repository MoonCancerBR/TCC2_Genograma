package com.example.myapplication

import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth

class RegisterActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register)

        auth = FirebaseAuth.getInstance()

        val emailEdit = findViewById<EditText>(R.id.editEmail)
        val senhaEdit = findViewById<EditText>(R.id.editSenha)
        val confirmarSenhaEdit = findViewById<EditText>(R.id.editConfirmarSenha)
        val btnRegistrar = findViewById<Button>(R.id.btnRegistrar)
        val textLogin = findViewById<TextView>(R.id.textLogin)

        btnRegistrar.setOnClickListener {
            val email = emailEdit.text.toString().trim()
            val senha = senhaEdit.text.toString().trim()
            val confirmarSenha = confirmarSenhaEdit.text.toString().trim()

            if (email.isEmpty() || senha.isEmpty() || confirmarSenha.isEmpty()) {
                Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (senha != confirmarSenha) {
                Toast.makeText(this, "As senhas não coincidem", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            auth.createUserWithEmailAndPassword(email, senha)
                .addOnSuccessListener {
                    Toast.makeText(this, "Conta criada com sucesso!", Toast.LENGTH_SHORT).show()
                    startActivity(Intent(this, LoginActivity::class.java))
                    finish()
                }
                .addOnFailureListener {
                    Toast.makeText(this, "Erro ao registrar: ${it.message}", Toast.LENGTH_LONG).show()
                }
        }

        textLogin.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }
}
