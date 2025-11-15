package com.example.myapplication

import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.io.File

class ViewJsonActivity : AppCompatActivity() {

    private lateinit var txtJson: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_view_json)
        txtJson = findViewById(R.id.txtJson)

        val filename = intent.getStringExtra("filename")
        if (!filename.isNullOrEmpty()) {
            val f = File(filesDir, filename)
            if (f.exists()) {
                val content = f.readText()
                txtJson.text = content
            } else {
                txtJson.text = "Arquivo não encontrado: $filename"
            }
        } else {
            txtJson.text = "Arquivo não especificado."
        }
    }
}
