package com.gtbot.climaqrpro

import android.content.Context
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import org.json.JSONObject
import java.util.*

class RelatoriosFragment : Fragment() {

    private lateinit var txtMediaDiaria: TextView
    private lateinit var txtTecnicoDestaque: TextView

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla o layout que deixamos bonito
        val view = inflater.inflate(R.layout.fragment_relatorios, container, false)

        // Inicializa os textos
        txtMediaDiaria = view.findViewById(R.id.txtMediaDiaria)
        txtTecnicoDestaque = view.findViewById(R.id.txtTecnicoDestaque)


        // Carrega os dados assim que a tela abre
        carregarDadosRelatorio()

        return view
    }

    private fun carregarDadosRelatorio() {
        val prefs = requireContext().getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresa = prefs.getString("empresa_logada", "") ?: ""

        // LOG PARA DEBUG - Veja isso no Logcat do Android Studio
        android.util.Log.d("DEBUG_RELATORIO", "Empresa logada no celular: '$empresa'")

        SupabaseClient.buscarProdutividadeRelatorio(empresa) { listaBruta ->
            activity?.runOnUiThread {
                if (listaBruta == null) {
                    txtTecnicoDestaque.text = "Erro: Falha na conexão"
                    return@runOnUiThread
                }

                // LOG PARA DEBUG
                android.util.Log.d("DEBUG_RELATORIO", "Total de registros recebidos: ${listaBruta.length()}")

                if (listaBruta.length() == 0) {
                    txtTecnicoDestaque.text = "Banco retornou vazio para '$empresa'"
                    return@runOnUiThread
                }

                val mesAtual = "02/2026"
                val listaMes = mutableListOf<org.json.JSONObject>()
                val ranking = mutableMapOf<String, Int>()

                for (i in 0 until listaBruta.length()) {
                    val obj = listaBruta.getJSONObject(i)
                    val dataStr = obj.optString("data_servico", "")

                    if (dataStr.contains(mesAtual)) {
                        listaMes.add(obj)
                        val tec = obj.optString("tecnico_responsavel", "---")
                        ranking[tec] = ranking.getOrDefault(tec, 0) + 1
                    }
                }

                if (listaMes.isNotEmpty()) {
                    val diaHoje = java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_MONTH)
                    val media = listaMes.size.toDouble() / diaHoje
                    txtMediaDiaria.text = String.format("%.1f serv/dia", media)

                    val top = ranking.maxByOrNull { it.value }
                    txtTecnicoDestaque.text = "${top?.key} (${top?.value})"
                } else {
                    txtMediaDiaria.text = "0.0"
                    txtTecnicoDestaque.text = "Zero registros em $mesAtual"
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Atualiza os relatórios sempre que o usuário abrir a aba
        carregarDadosRelatorio()
    }
}