package com.example.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.io.File

class PacientesAdapter(
    private val pacientes: MutableList<File>,
    private val onEditar: (File) -> Unit,
    private val onVer: (File) -> Unit,
    private val onExcluir: (File) -> Unit,
    private val onVerGenograma: (File) -> Unit, // novo callback
    private val onCompartilhar: (File) -> Unit
) : RecyclerView.Adapter<PacientesAdapter.PacienteViewHolder>() {

    class PacienteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNomePaciente: TextView = view.findViewById(R.id.tvNomePaciente)
        val btnEditar: Button = view.findViewById(R.id.btnEditar)
        val btnVer: Button = view.findViewById(R.id.btnVer)
        val btnExcluir: Button = view.findViewById(R.id.btnExcluir)
        val btnVerGenograma: Button = view.findViewById(R.id.btnVerGenograma) // novo botão

        val btnCompartilhar: Button = view.findViewById(R.id.btnCompartilhar)

    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PacienteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_paciente, parent, false)
        return PacienteViewHolder(view)
    }

    override fun onBindViewHolder(holder: PacienteViewHolder, position: Int) {
        val arquivo = pacientes[position]
        val nameDisplay = arquivo.name.removePrefix("dados_").removeSuffix(".json")
        holder.tvNomePaciente.text = nameDisplay

        holder.btnEditar.setOnClickListener { onEditar(arquivo) }
        holder.btnVer.setOnClickListener { onVer(arquivo) }
        holder.btnExcluir.setOnClickListener {
            onExcluir(arquivo)
            pacientes.removeAt(position)
            notifyItemRemoved(position)
        }
        holder.btnVerGenograma.setOnClickListener { onVerGenograma(arquivo) }
        holder.btnCompartilhar.setOnClickListener { onCompartilhar(arquivo) } // ação do compartilhar
    }

    override fun getItemCount() = pacientes.size
}