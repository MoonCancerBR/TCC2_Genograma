package com.example.myapplication

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class GenogramaEcomapaAdapter(
    private val items: MutableList<Item>,
    private val onVer: (String) -> Unit,
    private val onEditar: (String) -> Unit,
    private val onExcluir: (String) -> Unit
) : RecyclerView.Adapter<GenogramaEcomapaAdapter.ItemViewHolder>() {

    data class Item(
        val id: String,
        val titulo: String,
        val tipo: String // "Genograma" ou "Ecomapa"
    )

    class ItemViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tvTitulo: TextView = view.findViewById(R.id.tvTitulo)
        val btnVer: Button = view.findViewById(R.id.btnVer)
        val btnEditar: Button = view.findViewById(R.id.btnEditar)
        val btnExcluir: Button = view.findViewById(R.id.btnExcluir)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ItemViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_genograma_ecomapa, parent, false)
        return ItemViewHolder(view)
    }

    override fun onBindViewHolder(holder: ItemViewHolder, position: Int) {
        val item = items[position]
        holder.tvTitulo.text = item.titulo

        holder.btnVer.setOnClickListener { onVer(item.id) }
        holder.btnEditar.setOnClickListener { onEditar(item.id) }
        holder.btnExcluir.setOnClickListener {
            onExcluir(item.id)
            // Lógica de remoção visual (idealmente, deve ser feita após a exclusão no repositório)
            items.removeAt(position)
            notifyItemRemoved(position)
        }
    }

    override fun getItemCount() = items.size
}