package com.example.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class PacientesAdapter(
    private val pacientes: MutableList<Paciente>, // Alterado de File para Paciente
    private val onExcluir: (Paciente) -> Unit, // Alterado de File para Paciente
    private val onCompartilhar: (Paciente) -> Unit,
    private val onVer: (Paciente) -> Unit // Novo callback para visualização
) : RecyclerView.Adapter<PacientesAdapter.PacienteViewHolder>() {

    class PacienteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvNomePaciente: TextView = view.findViewById(R.id.tvNomePaciente)
        val btnExcluir: Button = view.findViewById(R.id.btnExcluir)
        val btnCompartilhar: Button = view.findViewById(R.id.btnCompartilhar)
        val btnVer: Button = view.findViewById(R.id.btnVer) // Novo botão de visualização
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PacienteViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_paciente, parent, false)
        return PacienteViewHolder(view)
    }

    override fun onBindViewHolder(holder: PacienteViewHolder, position: Int) {
        val paciente = pacientes[position] // Agora é um objeto Paciente
        holder.tvNomePaciente.text = paciente.nome
        holder.btnCompartilhar.setOnClickListener { onCompartilhar(paciente) }
        holder.btnVer.setOnClickListener { onVer(paciente) } // Adiciona o listener para o botão "Ver"

        holder.btnExcluir.setOnClickListener {
            onExcluir(paciente) // Chama o callback de exclusão na MainActivity
            // A remoção da lista e o notifyItemRemoved deve ser feito na MainActivity
            // após a exclusão bem-sucedida no repositório.
        }
    }

    override fun getItemCount() = pacientes.size

    // Função para atualizar a lista (necessária para o novo fluxo)
    fun updateList(newList: List<Paciente>) {
        pacientes.clear()
        pacientes.addAll(newList)
        notifyDataSetChanged()
    }
}
