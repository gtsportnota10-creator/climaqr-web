package com.gtbot.climaqrpro

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.fragment.app.Fragment
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import android.widget.Toast
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import org.json.JSONObject
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
// Verifique se o AgendadosAdapter está no mesmo package
class InicioFragment : Fragment() {

    private lateinit var txtQuantidadeClientes: TextView
    private lateinit var txtQuantidadeEquipamentos: TextView
    private lateinit var txtManutencoesMes: TextView
    private lateinit var txtProximasManutencoes: TextView
    private lateinit var txtLocalAgendado: TextView
    private lateinit var txtDataAgendada: TextView

    // 1. CONFIGURA O LANÇADOR DA CÂMERA (SCANNER)
    private val barcodeLauncher = registerForActivityResult(ScanContract()) { result ->
        if (result.contents == null) {
            Toast.makeText(requireContext(), "Cancelado", Toast.LENGTH_LONG).show()
        } else {
            val qrLido = result.contents
            processarResultadoQr(qrLido)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // 1. Infla o layout (Certifique-se que o nome do XML é fragment_inicio)
        val view = inflater.inflate(R.layout.fragment_inicio, container, false)

        // 2. Inicializa apenas o que sobrou no XML (Os cards coloridos)
        txtQuantidadeClientes = view.findViewById(R.id.txtQuantidadeClientes)
        txtQuantidadeEquipamentos = view.findViewById(R.id.txtQuantidadeEquipamentos)
        txtManutencoesMes = view.findViewById(R.id.txtManutencoesMes)
        txtProximasManutencoes = view.findViewById(R.id.txtProximasManutencoes)

        // IMPORTANTE: Remova o txtLocalAgendado e txtDataAgendada daqui,
        // pois eles agora fazem parte do 'item_agendado_home.xml' e não desta tela principal.

        // 3. Configura o Scanner de QR Code
        view.findViewById<View>(R.id.fabAddEquipamento)?.setOnClickListener {
            val options = ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt("Aponte para o adesivo ClimaQR")
                setBeepEnabled(true)
                setOrientationLocked(false)
            }
            barcodeLauncher.launch(options)
        }

        // 4. Dispara a atualização dos contadores e da LISTA (RecyclerView)
        atualizarContadores(view)

        return view
    }

    // A FUNÇÃO COM O NOME QUE VOCÊ QUER E A LÓGICA EXTRA
    private fun abrirCadastroEquipamento(qrId: String) {
        SupabaseClient.buscarEquipamentoPorQR(qrId) { obj ->
            activity?.runOnUiThread {
                if (obj != null) {
                    val intent = Intent(requireContext(), DetalhesEquipamentoActivity::class.java).apply {
                        putExtra("ID_EQUIPAMENTO", obj.getLong("id"))
                        putExtra("QR_CODE_ID", obj.getString("id_qrcode"))
                        putExtra("CLIENTE", obj.getString("cliente_nome"))
                        putExtra("MARCA", obj.getString("marca"))
                        putExtra("MODELO", obj.getString("modelo"))
                        putExtra("LOCAL", obj.getString("localizacao"))
                        putExtra("RELATORIO_GERAL", obj.getString("relatorio_geral"))
                        putExtra("STATUS_ALERTA", obj.optBoolean("status_alerta", false))
                    }
                    startActivity(intent)
                } else {
                    val intent = Intent(requireContext(), CadastroEquipamentoActivity::class.java)
                    intent.putExtra("QR_CODE_ID", qrId)
                    startActivity(intent)
                }
            }
        }
    }

    // 3. A MÁGICA: DECIDIR PARA QUAL TELA IR
    private fun processarResultadoQr(qrId: String) {
        SupabaseClient.buscarEquipamentoPorQR(qrId) { obj ->
            activity?.runOnUiThread {
                if (obj != null) {
                    // JÁ EXISTE: Abre Detalhes
                    val intent = Intent(activity, DetalhesEquipamentoActivity::class.java).apply {
                        putExtra("ID_EQUIPAMENTO", obj.getLong("id"))
                        putExtra("QR_CODE_ID", obj.getString("id_qrcode"))
                        putExtra("CLIENTE", obj.getString("cliente_nome"))
                        putExtra("MARCA", obj.getString("marca"))
                        putExtra("MODELO", obj.getString("modelo"))
                        putExtra("LOCAL", obj.getString("localizacao"))
                        putExtra("RELATORIO_GERAL", obj.getString("relatorio_geral"))
                        putExtra("STATUS_ALERTA", obj.optBoolean("status_alerta", false))
                    }
                    startActivity(intent)
                } else {
                    // NOVO: Abre Cadastro
                    val intent = Intent(activity, CadastroEquipamentoActivity::class.java)
                    intent.putExtra("QR_CODE_ID", qrId)
                    startActivity(intent)
                }
            }
        }
    }

    private fun atualizarContadores(view: View) {
        val prefs = requireContext().getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresa = prefs.getString("empresa_logada", "") ?: ""

        if (empresa.isEmpty()) return

        // 1. Contadores dos Cards Coloridos (Mantido)
        SupabaseClient.contarClientesDaEmpresa(empresa) { totalC ->
            activity?.runOnUiThread { txtQuantidadeClientes.text = totalC.toString() }
        }
        SupabaseClient.contarEquipamentosDaEmpresa(empresa) { totalE ->
            activity?.runOnUiThread { txtQuantidadeEquipamentos.text = totalE.toString() }
        }
        SupabaseClient.contarManutencoesDoMes(empresa) { totalMes ->
            activity?.runOnUiThread { txtManutencoesMes.text = totalMes.toString() }
        }

        // 2. Carregar a Lista de Agendados (A MUDANÇA ESTÁ AQUI)
        val rvAgendados = view.findViewById<RecyclerView>(R.id.rvAgendados)
        val txtAvisoVazio = view.findViewById<TextView>(R.id.txtAvisoVazioHome)

        // Chamamos a função que busca TODOS os agendados da empresa
        SupabaseClient.buscarTodasProximasManutencoes(empresa) { jsonArray ->
            activity?.runOnUiThread {
                if (jsonArray != null && jsonArray.length() > 0) {
                    // Atualiza o número no card vermelho
                    txtProximasManutencoes.text = jsonArray.length().toString()

                    // Configura o RecyclerView
                    txtAvisoVazio.visibility = View.GONE
                    rvAgendados.visibility = View.VISIBLE
                    rvAgendados.layoutManager = LinearLayoutManager(requireContext())
                    rvAgendados.adapter = AgendadosAdapter(jsonArray)
                } else {
                    txtProximasManutencoes.text = "0"
                    txtAvisoVazio.visibility = View.VISIBLE
                    rvAgendados.visibility = View.GONE
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        view?.let { atualizarContadores(it) }
    }
}