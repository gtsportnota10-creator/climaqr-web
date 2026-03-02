package com.gtbot.climaqrpro

import android.app.AlertDialog
import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.*

class ManutencaoAdapter(private val dados: JSONArray) :
    RecyclerView.Adapter<ManutencaoAdapter.ViewHolder>() {

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val tipo: TextView = view.findViewById(R.id.txtTipoServico)
        val data: TextView = view.findViewById(R.id.txtDataServico)
        val descricao: TextView = view.findViewById(R.id.txtDescricaoServico)
        val tecnico: TextView = view.findViewById(R.id.txtTecnico)
        val proximaData: TextView = view.findViewById(R.id.txtProximaData)
        val imgStatus: ImageView = view.findViewById(R.id.imgStatus)
        // REFERÊNCIA PARA A LIXEIRA
        val btnExcluir: ImageView = view.findViewById(R.id.btnExcluirManutencao)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_manutencao, parent, false)
        return ViewHolder(view)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val item = dados.getJSONObject(position)
        val context = holder.itemView.context

        // Recupera o ID da manutenção para poder excluir
        val idManutencao = item.optLong("id", -1L)

        holder.tipo.text = item.optString("tipo_servico", "Serviço")
        holder.descricao.text = item.optString("descricao_servico", "Sem detalhes")
        holder.tecnico.text = "Técnico: ${item.optString("tecnico_responsavel", "---")}"

        // 1. Data do Serviço
        val dataCrua = item.optString("data_servico", "")
        if (dataCrua.isNotEmpty() && dataCrua.contains("-")) {
            holder.data.text = dataCrua.split("T")[0].split("-").reversed().joinToString("/")
        } else {
            holder.data.text = dataCrua
        }

        // 2. Data da Próxima Manutenção
        val prox = item.optString("proxima_data", "Não agendada")
        holder.proximaData.text = "🗓 Próxima: $prox"

        // --- LÓGICA DE STATUS ---
        configurarStatusManutencao(holder, prox)

        holder.btnExcluir.setOnClickListener {
            val context = holder.itemView.context

            // Criamos o builder sem o estilo escuro para não dar conflito
            val builder = androidx.appcompat.app.AlertDialog.Builder(context)
            builder.setTitle("Excluir Registro")
            builder.setMessage("Deseja realmente apagar esta manutenção?")

            // Configuramos os botões para usar a cor do seu app
            builder.setPositiveButton("SIM") { _, _ ->
                if (idManutencao != -1L) {
                    SupabaseClient.excluirManutencao(idManutencao) { sucesso ->
                        (context as? DetalhesEquipamentoActivity)?.let { activity ->
                            activity.runOnUiThread {
                                if (sucesso) {
                                    Toast.makeText(context, "Removido!", Toast.LENGTH_SHORT).show()
                                    activity.carregarHistorico()
                                } else {
                                    Toast.makeText(context, "Erro ao excluir", Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                }
            }
            builder.setNegativeButton("NÃO", null)

            val dialog = builder.create()

            // Isso garante que o diálogo de exclusão siga o design limpo do resto do app
            dialog.setOnShowListener {
                dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#1565C0"))
                dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.GRAY)
            }

            dialog.show()
        }
    }

    private fun configurarStatusManutencao(holder: ViewHolder, proxData: String) {
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
        val hoje = Calendar.getInstance()

        hoje.set(Calendar.HOUR_OF_DAY, 0)
        hoje.set(Calendar.MINUTE, 0)
        hoje.set(Calendar.SECOND, 0)
        hoje.set(Calendar.MILLISECOND, 0)

        try {
            if (proxData.isNotEmpty() && proxData != "Não agendada") {
                val dataVencimento = sdf.parse(proxData)

                if (dataVencimento != null) {
                    val diffMillis = dataVencimento.time - hoje.time.time
                    val diasParaVencer = diffMillis / (1000 * 60 * 60 * 24)

                    when {
                        diasParaVencer < 0 -> holder.imgStatus.setColorFilter(Color.RED)
                        diasParaVencer <= 7 -> holder.imgStatus.setColorFilter(Color.YELLOW)
                        else -> holder.imgStatus.setColorFilter(Color.GREEN)
                    }
                }
            } else {
                holder.imgStatus.setColorFilter(Color.GRAY)
            }
        } catch (e: Exception) {
            holder.imgStatus.setColorFilter(Color.GRAY)
        }
    }

    override fun getItemCount() = dados.length()
}