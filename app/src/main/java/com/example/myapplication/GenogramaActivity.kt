package com.example.myapplication

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.File
import com.google.firebase.auth.FirebaseAuth

class GenogramaActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val filename = intent.getStringExtra("filename") ?: ""
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val file = File(File(filesDir, usuario.uid), filename)

        if (!file.exists()) return

        val json = JSONObject(file.readText())
        setContentView(GenogramaView(this, json))
    }
}
