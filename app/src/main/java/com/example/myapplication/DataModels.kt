package com.example.myapplication

import com.google.firebase.firestore.DocumentId
import org.json.JSONObject
import java.io.Serializable
import java.util.UUID

// Classe principal que centraliza todos os dados
data class Paciente(
    @DocumentId // Usado pelo Firestore para mapear o ID do documento
    val id: String = "",
    val nome: String = "",
    val sexo: String = "",
    val idade: Int = 0,
    val infoSaude: String = "",
    val genogramas: MutableList<Genograma> = mutableListOf(),
    val ecomapas: MutableList<Ecomapa> = mutableListOf()
) : Serializable {
    // Converte o objeto Paciente para um JSONObject completo para compartilhamento/exportação
    fun toJsonObject(): JSONObject {
        val json = JSONObject()
        json.put("id", id)
        json.put("nome", nome)
        json.put("sexo", sexo)
        json.put("idade", idade)
        json.put("infoSaude", infoSaude)

        // Adicionar Genogramas e Ecomapas (detalhes omitidos para concisão, mas a lógica seria similar)
        // Ex: json.put("genogramas", Genograma.listToJsonArray(genogramas))
        return json
    }
}

data class Genograma(
    val id: String = UUID.randomUUID().toString(),
    val dataCriacao: Long = System.currentTimeMillis(),
    val jsonConteudo: String = "" // O JSON completo gerado pela FormActivity
) : Serializable

data class Ecomapa(
    val id: String = UUID.randomUUID().toString(),
    val dataCriacao: Long = System.currentTimeMillis(),
    val jsonConteudo: String = "" // O JSON completo gerado pela EcomapaActivity
) : Serializable
