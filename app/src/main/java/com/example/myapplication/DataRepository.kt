package com.example.myapplication

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.io.File
import org.json.JSONObject

class DataRepository(private val context: Context) {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()


    private val firestore = FirebaseFirestore.getInstance()

    private fun getUserId(): String? = auth.currentUser?.uid

    // Coleção de pacientes no Firestore
    private fun getPacientesCollection() = getUserId()?.let { uid ->
        db.collection("usuarios").document(uid).collection("pacientes")
    }

    // ====================================================================
    // OPERAÇÕES DE PERSISTÊNCIA
    // ====================================================================

    suspend fun savePaciente(paciente: Paciente): Paciente? {
        val collection = getPacientesCollection() ?: return null
        val docRef = if (paciente.id.isEmpty()) collection.document() else collection.document(paciente.id)
        val pacienteToSave = paciente.copy(id = docRef.id)

        return try {
            docRef.set(pacienteToSave, SetOptions.merge()).await()
            pacienteToSave
        } catch (e: Exception) {
            null
        }
    }

    suspend fun getPaciente(pacienteId: String): Paciente? {
        val docRef = getPacientesCollection()?.document(pacienteId) ?: return null
        return try {
            docRef.get(com.google.firebase.firestore.Source.DEFAULT).await().toObject(Paciente::class.java)
        } catch (e: Exception) {
            null
        }
    }

    // Método 'getPacientes' adicionado
    suspend fun getPacientes(): List<Paciente> {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return emptyList()
        val snapshot = firestore.collection("usuarios").document(usuario.uid)
            .collection("pacientes").get(com.google.firebase.firestore.Source.DEFAULT).await()

        return snapshot.documents.mapNotNull { doc ->
            doc.toObject(Paciente::class.java)
        }
    }

    suspend fun getAllPacientes(): List<Paciente> {
        val collection = getPacientesCollection() ?: return emptyList()
        return try {
            collection.get(com.google.firebase.firestore.Source.DEFAULT).await().toObjects(Paciente::class.java)
        } catch (e: Exception) {
            emptyList()
        }
    }

    // Dentro da classe DataRepository
    suspend fun deletePaciente(pacienteId: String) {
        // 1. Excluir do Firestore
        val usuario = FirebaseAuth.getInstance().currentUser ?: throw Exception("Usuário não autenticado.")
        firestore.collection("usuarios").document(usuario.uid)
            .collection("pacientes").document(pacienteId).delete().await()

        // 2. Excluir arquivos locais (Genogramas e Ecomapas)
        val dir = File(context.filesDir, usuario.uid)
        dir.listFiles { file ->
            file.name.startsWith("${pacienteId}_")
        }?.forEach { file ->
            file.delete()
        }
    }


    // ====================================================================
    // OPERAÇÕES DE ARQUIVO (Compartilhamento/Importação)
    // ====================================================================

    // Salva o JSON completo do paciente no armazenamento local para compartilhamento
    fun savePacienteJsonLocally(paciente: Paciente): File? {
        val userId = getUserId() ?: return null
        val pastaUsuario = File(context.filesDir, userId)
        if (!pastaUsuario.exists()) pastaUsuario.mkdirs()

        val filename = "paciente_${paciente.id}.json"
        val file = File(pastaUsuario, filename)

        return try {
            file.writeText(paciente.toJsonObject().toString(4))
            file
        } catch (e: Exception) {
            null
        }
    }

    // Lógica de importação (será implementada na MainActivity)
    suspend fun importPacienteFromJson(jsonString: String): Paciente? {
        return try {
            val json = JSONObject(jsonString)
            val paciente = Paciente(
                id = "", // O ID será gerado no savePaciente
                nome = json.optString("nome", ""),
                sexo = json.optString("sexo", ""),
                idade = json.optInt("idade", 0),
                infoSaude = json.optString("infoSaude", ""),
                // Nota: A lógica para importar genogramas e ecomapas do JSON completo
                // e reconstruir as listas Paciente.genogramas e Paciente.ecomapas
                // deve ser adicionada aqui se o JSON de exportação for completo.
                // Por enquanto, apenas os dados básicos são importados.
            )
            // Salva o novo paciente no Firestore
            savePaciente(paciente)
        } catch (e: Exception) {
            null
        }
    }
}
