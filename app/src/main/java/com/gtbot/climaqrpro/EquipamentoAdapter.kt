package com.gtbot.climaqrpro

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.*

class EquipamentoAdapter(private val lista: List<Equipamento>) :
    RecyclerView.Adapter<EquipamentoAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val cliente: TextView = view.findViewById(R.id.txtClienteNome)
        val marcaModelo: TextView = view.findViewById(R.id.txtMarcaModelo)
        val local: TextView = view.findViewById(R.id.txtLocalizacao)
        // Referências para a nova bolinha e texto de status
        val indicadorStatus: View = view.findViewById(R.id.indicadorStatusCard)
        val txtStatus: TextView = view.findViewById(R.id.txtStatusCard)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_equipamento, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = lista[position]
        val context = holder.itemView.context

        holder.cliente.text = item.cliente_nome
        holder.marcaModelo.text = "${item.marca} - ${item.modelo}"
        holder.local.text = "Local: ${item.localizacao}"

        // --- LÓGICA DE STATUS (BOLINHA) ---
        configurarStatusBolinha(holder, item)

        holder.itemView.setOnClickListener {
            // 1. MARCAR COMO VISTO HOJE (Mantendo sua lógica de histórico de visualização)
            val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
            val hojeStr = sdf.format(Date())
            val prefs = context.getSharedPreferences("AlertasVistos", Context.MODE_PRIVATE)
            prefs.edit().putBoolean("visto_${item.id}_$hojeStr", true).apply()

            // 2. ABRIR DETALHES (Passando o status atual para a próxima tela)
            val intent = Intent(context, DetalhesEquipamentoActivity::class.java).apply {
                putExtra("ID_EQUIPAMENTO", item.id)
                putExtra("CLIENTE", item.cliente_nome)
                putExtra("MARCA", item.marca)
                putExtra("MODELO", item.modelo)
                putExtra("LOCAL", item.localizacao)
                putExtra("RELATORIO_GERAL", item.relatorio_geral)
                putExtra("STATUS_ALERTA", item.status_alerta) // Passa o status para a DetalhesActivity
            }
            context.startActivity(intent)
        }
    }

    private fun configurarStatusBolinha(holder: ViewHolder, item: Equipamento) {
        val context = holder.itemView.context

        // 1. Prioridade: Se o técnico marcou manualmente como Alerta/Urgente
        if (item.status_alerta) {
            holder.indicadorStatus.setBackgroundResource(R.drawable.shape_bolinha_vermelha)
            holder.txtStatus.text = "URGENTE"
            holder.txtStatus.setTextColor(Color.parseColor("#C62828"))
            return
        }

        // 2. Se não estiver em alerta manual, verificamos a data de vencimento (Sua lógica dinâmica)
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val hojeStr = sdf.format(Date())
        val proxDataStr = item.data_proxima_manutencao

        if (!proxDataStr.isNullOrEmpty() && proxDataStr != "---" && proxDataStr != "Não agendada") {
            try {
                val dataVencimento = sdf.parse(proxDataStr)
                val hojeDate = sdf.parse(hojeStr)

                if (dataVencimento != null && hojeDate != null) {
                    val diffMillis = dataVencimento.time - hojeDate.time
                    val diasParaVencer = diffMillis / (1000 * 60 * 60 * 24)

                    if (diasParaVencer < 0) {
                        // Vencido automaticamente
                        holder.indicadorStatus.setBackgroundResource(R.drawable.shape_bolinha_vermelha)
                        holder.txtStatus.text = "VENCIDO"
                        holder.txtStatus.setTextColor(Color.RED)
                    } else if (diasParaVencer <= 7) {
                        // Próximo de vencer
                        holder.indicadorStatus.setBackgroundResource(R.drawable.shape_bolinha_vermelha) // Ou amarela se você criar o drawable
                        holder.txtStatus.text = "VENCE EM ${diasParaVencer}D"
                        holder.txtStatus.setTextColor(Color.parseColor("#E67E22"))
                    } else {
                        // Tudo OK
                        holder.indicadorStatus.setBackgroundResource(R.drawable.shape_bolinha_verde)
                        holder.txtStatus.text = "EM DIA"
                        holder.txtStatus.setTextColor(Color.parseColor("#2E7D32"))
                    }
                }
            } catch (e: Exception) {
                statusPadrao(holder)
            }
        } else {
            statusPadrao(holder)
        }
    }

    private fun statusPadrao(holder: ViewHolder) {
        holder.indicadorStatus.setBackgroundResource(R.drawable.shape_bolinha_verde)
        holder.txtStatus.text = "EM DIA"
        holder.txtStatus.setTextColor(Color.parseColor("#2E7D32"))
    }

    override fun getItemCount() = lista.size
}