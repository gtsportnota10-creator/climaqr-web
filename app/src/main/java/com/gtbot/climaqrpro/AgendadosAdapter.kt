package com.gtbot.climaqrpro

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray

class AgendadosAdapter(private val dados: JSONArray) :
    RecyclerView.Adapter<AgendadosAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        // IDs que você definiu no item_agendado_home.xml
        val local: TextView = view.findViewById(R.id.txtLocalAgendado)
        val cliente: TextView = view.findViewById(R.id.txtClienteAgendado)
        val data: TextView = view.findViewById(R.id.txtDataAgendada)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_agendado_home, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = dados.getJSONObject(position)

        // 1. NOME DO APARELHO (Marca + Modelo + Localização)
        val marca = item.optString("marca", "Marca")
        val modelo = item.optString("modelo", "Modelo")
        val sala = item.optString("localizacao", "Sem local")

        // Exemplo: "Samsung WindFree (Sala 01)"
        holder.local.text = "❄️ $marca $modelo ($sala)"

        // 2. CLIENTE
        val nomeCliente = item.optString("cliente_nome", "Cliente não definido")
        holder.cliente.text = "👤 Cliente: $nomeCliente"

        // 3. DATA DO AGENDAMENTO (CUIDADO COM O NOME DA COLUNA AQUI)
        // No seu SupabaseClient, a coluna chama 'data_proxima_manutencao'
        val dataAgendada = item.optString("data_proxima_manutencao", "Sem data")

        if (dataAgendada == "---" || dataAgendada.isEmpty()) {
            holder.data.text = "🗓️ Sem agendamento"
        } else {
            holder.data.text = "🗓️ Agendado para: $dataAgendada"
        }
    }

    override fun getItemCount() = dados.length()
}