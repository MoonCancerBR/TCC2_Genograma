package com.example.myapplication

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.io.File

class GenogramaActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val filename = intent.getStringExtra("filename") ?: ""
        val file = File(filesDir, filename)
        val json = JSONObject(file.readText())

        setContentView(GenogramaView(this, json))
    }
}