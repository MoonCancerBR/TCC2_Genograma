package com.example.myapplication

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File
import com.google.firebase.auth.FirebaseAuth

class ViewJsonActivity : AppCompatActivity() {

    private lateinit var txtJson: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_json)
        txtJson = findViewById(R.id.txtJson)

        val filename = intent.getStringExtra("filename")
        val usuario = FirebaseAuth.getInstance().currentUser

        if (!filename.isNullOrEmpty() && usuario != null) {
            val f = File(File(filesDir, usuario.uid), filename)
            if (f.exists()) {
                txtJson.text = f.readText()
            } else {
                txtJson.text = "Arquivo não encontrado: $filename"
            }
        } else {
            txtJson.text = "Arquivo não especificado."
        }
    }
}
