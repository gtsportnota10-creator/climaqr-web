package com.gtbot.climaqrpro

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.textfield.TextInputEditText
import org.json.JSONArray
import java.util.Calendar

class DetalhesEquipamentoActivity : AppCompatActivity() {

    private var idEquipamento: Long = -1
    private var qrCodeId: String = ""
    private var clienteNome: String = ""
    private var equipamentoDesc: String = ""
    private var historicoParaZap: JSONArray? = null
    private lateinit var rvHistorico: RecyclerView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalhes_equipamento)

        // 1. Recuperar dados do Intent
        idEquipamento = intent.getLongExtra("ID_EQUIPAMENTO", -1)
        qrCodeId = intent.getStringExtra("QR_CODE_ID") ?: "S/ID"
        clienteNome = intent.getStringExtra("CLIENTE") ?: "---"
        val marca = intent.getStringExtra("MARCA") ?: ""
        val modelo = intent.getStringExtra("MODELO") ?: ""
        val localizacao = intent.getStringExtra("LOCAL") ?: "---"
        val relatorioGeral = intent.getStringExtra("RELATORIO_GERAL") ?: "Sem relatório técnico."
        val statusInicialAlerta = intent.getBooleanExtra("STATUS_ALERTA", false) // Pega o status do banco

        equipamentoDesc = "$marca $modelo".trim()

        // 2. Ligar componentes e Status
        findViewById<TextView>(R.id.detalheCliente).text = clienteNome
        findViewById<TextView>(R.id.detalheMarcaModelo).text = equipamentoDesc
        findViewById<TextView>(R.id.detalheLocal).text = localizacao
        findViewById<TextView>(R.id.detalheRelatorioTecnico).text = relatorioGeral

        // CONFIGURAÇÃO DA BOLINHA DE STATUS
        val indicador = findViewById<View>(R.id.indicadorStatus)
        val txtStatus = findViewById<TextView>(R.id.txtStatusTexto)
        val btnStatus = findViewById<LinearLayout>(R.id.btnAlterarStatus)

        // Define a cor inicial baseada no que vem do banco
        if (statusInicialAlerta) {
            indicador.setBackgroundResource(R.drawable.shape_bolinha_vermelha)
            txtStatus.text = "Status: URGENTE"
        } else {
            indicador.setBackgroundResource(R.drawable.shape_bolinha_verde)
            txtStatus.text = "Status: EM DIA"
        }

        // 3. Configurar RecyclerView
        rvHistorico = findViewById(R.id.rvHistoricoManutencoes)
        rvHistorico.layoutManager = LinearLayoutManager(this)

        // 4. Cliques dos Botões

        // CLIQUE NA BOLINHA (Mudar Status)
        btnStatus.setOnClickListener {
            val opcoes = arrayOf("Manutenção em Dia (Verde)", "Urgente / Parado (Vermelho)")

            androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Alterar Status do Aparelho")
                .setItems(opcoes) { _, which ->
                    val novoStatusAlerta = (which == 1) // Se for 1, é urgente (true)

                    // Atualiza Visual
                    if (novoStatusAlerta) {
                        indicador.setBackgroundResource(R.drawable.shape_bolinha_vermelha)
                        txtStatus.text = "Status: URGENTE"
                    } else {
                        indicador.setBackgroundResource(R.drawable.shape_bolinha_verde)
                        txtStatus.text = "Status: EM DIA"
                    }

                    // Salva no Supabase (já usamos sua função pronta)
                    SupabaseClient.atualizarStatusAlerta(idEquipamento, novoStatusAlerta) { sucesso ->
                        runOnUiThread {
                            if (!sucesso) Toast.makeText(this, "Erro ao atualizar banco", Toast.LENGTH_SHORT).show()
                        }
                    }
                }.show()
        }

        findViewById<Button>(R.id.btnEditarEquipamento).setOnClickListener {
            abrirTelaEdicao(marca, modelo, localizacao, relatorioGeral)
        }

        findViewById<Button>(R.id.btnNovaManutencao).setOnClickListener {
            abrirDialogoManutencao()
        }

        findViewById<Button>(R.id.btnGerarRelatorio).setOnClickListener {
            if (historicoParaZap != null && historicoParaZap!!.length() > 0) {
                enviarRelatorioWhatsapp()
            } else {
                Toast.makeText(this, "Nenhum histórico para enviar", Toast.LENGTH_SHORT).show()
            }
        }

        if (idEquipamento != -1L) {
            carregarHistorico()
        }
    }

    // Função para abrir a tela de cadastro em modo edição
    private fun abrirTelaEdicao(marca: String, modelo: String, local: String, relatorio: String) {
        val intent = Intent(this, CadastroEquipamentoActivity::class.java).apply {
            putExtra("MODO_EDICAO", true)
            putExtra("ID_EQUIPAMENTO", idEquipamento.toString())
            putExtra("CLIENTE", clienteNome)
            putExtra("MARCA", marca)
            putExtra("MODELO", modelo)
            putExtra("LOCAL", local)
            putExtra("RELATORIO_GERAL", relatorio)
            putExtra("QR_CODE_ID", qrCodeId)
        }
        startActivity(intent)
    }

    private fun enviarRelatorioWhatsapp() {
        val mensagem = StringBuilder()
        mensagem.append("*RELATÓRIO TÉCNICO - CLIMAQR PRO*\n")
        mensagem.append("----------------------------------------\n")
        mensagem.append("*Cliente:* $clienteNome\n")
        mensagem.append("*Equipamento:* $equipamentoDesc\n")
        mensagem.append("*Local:* ${findViewById<TextView>(R.id.detalheLocal).text}\n")
        mensagem.append("----------------------------------------\n\n")
        mensagem.append("*HISTÓRICO DE MANUTENÇÕES:*\n\n")

        historicoParaZap?.let { dados ->
            for (i in 0 until dados.length()) {
                val item = dados.getJSONObject(i)
                val dataServico = item.optString("data_servico", "---")
                val servico = item.optString("tipo_servico", "---")
                val tecnico = item.optString("tecnico_responsavel", "---")
                val proximaData = item.optString("proxima_data", "Não agendada")

                mensagem.append("✅ *Serviço em: $dataServico*\n")
                mensagem.append("*Tipo:* $servico\n")
                mensagem.append("*Técnico:* $tecnico\n")
                mensagem.append("*Próxima Manutenção:* $proximaData\n")
                mensagem.append("------------------\n")
            }
        }

        mensagem.append("\n_Gerado por: $clienteNome via ClimaQR Pro_")

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, mensagem.toString())
        }

        try {
            val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                setPackage("com.whatsapp")
                putExtra(Intent.EXTRA_TEXT, mensagem.toString())
            }
            startActivity(whatsappIntent)
        } catch (e: Exception) {
            val chooser = Intent.createChooser(sendIntent, "Enviar relatório via:")
            startActivity(chooser)
        }
    }

    // REMOVA O "private" DAQUI!
    fun carregarHistorico() {
        SupabaseClient.buscarManutencoes(idEquipamento) { jsonArray ->
            runOnUiThread {
                if (jsonArray != null) {
                    historicoParaZap = jsonArray
                    exibirHistorico(jsonArray)
                } else {
                    Toast.makeText(this, "Erro ao carregar histórico", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun exibirHistorico(dados: JSONArray) {
        val txtAvisoVazio = findViewById<TextView>(R.id.txtAvisoVazio)
        if (dados.length() == 0) {
            txtAvisoVazio.visibility = View.VISIBLE
        } else {
            txtAvisoVazio.visibility = View.GONE
            rvHistorico.adapter = ManutencaoAdapter(dados)
        }
    }

    private fun abrirDialogoManutencao() {
        val view = layoutInflater.inflate(R.layout.dialog_nova_manutencao, null)

        val editTipo = view.findViewById<TextInputEditText>(R.id.editTipoServico)
        val editDesc = view.findViewById<TextInputEditText>(R.id.editDescricaoManutencao)
        val editTecnico = view.findViewById<TextInputEditText>(R.id.editTecnicoNome)
        val editData = view.findViewById<TextInputEditText>(R.id.editDataProximaManut)
        val btnSalvar = view.findViewById<Button>(R.id.btnSalvarManut)
        val btnCancelar = view.findViewById<Button>(R.id.btnCancelarManut)

        val dialog = AlertDialog.Builder(this).create()
        dialog.setView(view)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        // --- O CALENDÁRIO ESTÁ DE VOLTA AQUI ---
        editData?.setOnClickListener {
            val c = Calendar.getInstance()
            DatePickerDialog(this, { _, year, month, day ->
                // Formata a data para dd/mm/aaaa
                val dataFormatada = String.format("%02d/%02d/%04d", day, month + 1, year)
                editData.setText(dataFormatada)
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show()
        }

        // --- LÓGICA DO BOTÃO SALVAR ---
        btnSalvar?.setOnClickListener {
            val tipo = editTipo?.text.toString().trim()
            val desc = editDesc?.text.toString().trim()
            val tecnico = editTecnico?.text.toString().trim()
            val dataP = editData?.text.toString().trim()

            if (tipo.isNotEmpty()) {
                val prefs = getSharedPreferences("ClimaQR_Prefs", MODE_PRIVATE)
                val empresaLogada = prefs.getString("empresa_logada", "") ?: ""

                SupabaseClient.salvarManutencao(
                    idEquipamento, qrCodeId, tipo, desc, tecnico, dataP, empresaLogada
                ) { sucesso ->
                    runOnUiThread {
                        if (sucesso) {
                            Toast.makeText(this, "Manutenção registrada!", Toast.LENGTH_SHORT).show()

                            // Atualiza a bolinha de status para Verde
                            findViewById<View>(R.id.indicadorStatus).setBackgroundResource(R.drawable.shape_bolinha_verde)
                            findViewById<TextView>(R.id.txtStatusTexto).text = "Status: EM DIA"

                            carregarHistorico() // Atualiza a lista na tela de fundo
                            dialog.dismiss()    // Fecha o diálogo branco
                        } else {
                            Toast.makeText(this, "Erro ao salvar no banco", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } else {
                editTipo?.error = "Informe o tipo de serviço"
            }
        }

        // Botão Cancelar
        btnCancelar?.setOnClickListener {
            dialog.dismiss()
        }

        dialog.show()
    }

}


