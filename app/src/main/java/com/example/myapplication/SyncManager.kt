package com.example.myapplication.sync

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import java.io.File

class SyncManager(private val context: Context) {

    private val firestore = FirebaseFirestore.getInstance()
    private val user = FirebaseAuth.getInstance().currentUser

    fun syncAllIfOnline() {
        if (user == null || !isOnline()) return

        val userFolder = File(context.filesDir, user.uid)
        if (!userFolder.exists()) return

        syncFolder(userFolder, "pacientes")
        syncFolder(userFolder, "genogramas")
        syncFolder(userFolder, "ecomapas")
    }

    private fun syncFolder(baseDir: File, type: String) {
        val folder = File(baseDir, type)
        if (!folder.exists()) return

        folder.listFiles()?.forEach { file ->
            if (file.extension == "json") {
                val syncFile = File(file.absolutePath.replace(".json", ".sync"))

                val shouldSync = !syncFile.exists() || syncFile.readText() == "false"

                if (shouldSync) {
                    val json = file.readText()
                    val id = file.nameWithoutExtension

                    firestore.collection("users")
                        .document(user!!.uid)
                        .collection(type)
                        .document(id)
                        .set(mapOf("data" to json))
                        .addOnSuccessListener {
                            syncFile.writeText("true")
                        }
                }
            }
        }
    }

    private fun isOnline(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val capabilities = cm.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
