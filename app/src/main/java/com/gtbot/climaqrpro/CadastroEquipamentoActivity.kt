package com.gtbot.climaqrpro

import android.app.DatePickerDialog
import android.content.Context
import android.os.Bundle
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.MaterialAutoCompleteTextView
import com.google.android.material.textfield.TextInputEditText
import java.text.SimpleDateFormat
import java.util.*

class CadastroEquipamentoActivity : AppCompatActivity() {

    private lateinit var editDataProxima: TextInputEditText
    private lateinit var editDataAtual: TextInputEditText
    private lateinit var editMarca: TextInputEditText
    private lateinit var editModelo: TextInputEditText
    private lateinit var editLocalizacao: TextInputEditText
    private lateinit var editDescricaoServico: TextInputEditText
    private lateinit var editRelatorioGeral: TextInputEditText
    private lateinit var spinnerClientes: MaterialAutoCompleteTextView
    private val calendar = Calendar.getInstance()

    // Variáveis para controlar o modo de edição
    private var modoEdicao = false
    private var idEquipamentoEdicao: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_cadastro_equipamento)

        // 1. Inicialização
        editDataProxima = findViewById(R.id.editDataProxima)
        editDataAtual = findViewById(R.id.editDataAtual)
        editMarca = findViewById(R.id.editMarca)
        editModelo = findViewById(R.id.editModelo)
        editLocalizacao = findViewById(R.id.editLocalizacao)

        // ESTA É A LINHA QUE SALVA SEU CÓDIGO DA TELA PRETA:
        editDescricaoServico = findViewById(R.id.editDescricaoServico)

        editRelatorioGeral = findViewById(R.id.editRelatorioGeral)
        spinnerClientes = findViewById(R.id.spinnerClientes)
        val btnFinalizar = findViewById<MaterialButton>(R.id.btnFinalizarCadastro)

        // 2. Captura os dados e preenche com "false" no filtro
        val clienteRecebido = intent.getStringExtra("CLIENTE_NOME")
        if (!clienteRecebido.isNullOrEmpty()) {
            spinnerClientes.setText(clienteRecebido, false)
        }

        // 3. Preencher data de hoje
        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
        editDataAtual.setText(sdf.format(Date()))

        // 4. Carrega a lista de clientes
        carregarClientesReais()

        // 5. Verificação de Edição
        verificarModoEdicao(btnFinalizar)

        // 6. Configurações de clique
        // DICA: Use a função mostrarCalendario que já tem no seu código
        editDataProxima.setOnClickListener { mostrarCalendario(editDataProxima) }
        editDataAtual.setOnClickListener { mostrarCalendario(editDataAtual) }

        btnFinalizar.setOnClickListener {
            validarEEnviar()
        }
    }

    private fun verificarModoEdicao(btn: MaterialButton) {
        modoEdicao = intent.getBooleanExtra("MODO_EDICAO", false)
        if (modoEdicao) {
            idEquipamentoEdicao = intent.getStringExtra("ID_EQUIPAMENTO")

            spinnerClientes.setText(intent.getStringExtra("CLIENTE"), false)
            editLocalizacao.setText(intent.getStringExtra("LOCAL"))
            editRelatorioGeral.setText(intent.getStringExtra("RELATORIO_GERAL"))

            // Pegando as datas se for edição
            editDataAtual.setText(intent.getStringExtra("DATA_ATUAL") ?: "")
            editDataProxima.setText(intent.getStringExtra("DATA_PROXIMA") ?: "")

            val marcaModelo = intent.getStringExtra("MARCA_MODELO") ?: ""
            if (marcaModelo.contains(" - ")) {
                val partes = marcaModelo.split(" - ")
                editMarca.setText(partes[0])
                editModelo.setText(partes[1])
            } else {
                editMarca.setText(intent.getStringExtra("MARCA"))
                editModelo.setText(intent.getStringExtra("MODELO"))
            }

            btn.text = "ATUALIZAR EQUIPAMENTO"
            btn.setIconResource(android.R.drawable.ic_menu_save)
        }
    }

    private fun carregarClientesReais() {
        val prefs = getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresaLogada = prefs.getString("empresa_logada", "") ?: ""

        if (empresaLogada.isEmpty()) {
            Toast.makeText(this, "Erro: Empresa não identificada", Toast.LENGTH_SHORT).show()
            return
        }

        SupabaseClient.buscarClientes(empresaLogada) { jsonArray ->
            runOnUiThread {
                if (jsonArray != null && jsonArray.length() > 0) {
                    val nomesLista = mutableListOf<String>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        nomesLista.add(obj.getString("nome"))
                    }

                    val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, nomesLista)
                    spinnerClientes.setAdapter(adapter)
                    spinnerClientes.setOnClickListener { spinnerClientes.showDropDown() }
                }
            }
        }
    }

    private fun mostrarCalendario(editText: TextInputEditText) {
        val dateSetListener = DatePickerDialog.OnDateSetListener { _, year, month, dayOfMonth ->
            calendar.set(year, month, dayOfMonth)
            val format = SimpleDateFormat("dd/MM/yyyy", Locale("pt", "BR"))
            editText.setText(format.format(calendar.time))
        }

        DatePickerDialog(
            this, dateSetListener,
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    private fun validarEEnviar() {
        val cliente = spinnerClientes.text.toString().trim()
        val marca = editMarca.text.toString().trim()
        val modelo = editModelo.text.toString().trim()
        val localizacao = editLocalizacao.text.toString().trim()
        val dataAtual = editDataAtual.text.toString().trim()
        val dataProxima = editDataProxima.text.toString().trim()
        val relatorio = editRelatorioGeral.text.toString().trim()

        val descricao = if (editDescricaoServico.text.isNullOrEmpty()) "Cadastro Inicial" else editDescricaoServico.text.toString()

        var qrId = intent.getStringExtra("QR_CODE_ID") ?: ""
        if (qrId.isEmpty() && !modoEdicao) {
            val timestamp = System.currentTimeMillis().toString().takeLast(5)
            qrId = "MANUAL-$timestamp"
        }

        // --- LOGICA DA PAGINA WEB (Acréscimo necessário) ---
        val linkWebFinal = "https://climaqr.vercel.app/?id=$qrId"
        // ---------------------------------------------------

        val prefs = getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresaLogada = prefs.getString("empresa_logada", "") ?: ""

        if (cliente.isEmpty() || marca.isEmpty() || modelo.isEmpty() || localizacao.isEmpty()) {
            Toast.makeText(this, "Preencha os campos obrigatórios!", Toast.LENGTH_SHORT).show()
            return
        }

        if (modoEdicao) {
            Toast.makeText(this, "Atualizando dados...", Toast.LENGTH_SHORT).show()

            SupabaseClient.atualizarEquipamento(
                id = idEquipamentoEdicao ?: "",
                cliente = cliente,
                marca = marca,
                modelo = modelo,
                localizacao = localizacao,
                relatorioGeral = relatorio
            ) { sucesso ->
                runOnUiThread {
                    if (sucesso) {
                        Toast.makeText(this, "Dados atualizados!", Toast.LENGTH_LONG).show()
                        finish()
                    } else {
                        Toast.makeText(this, "Erro ao atualizar no Supabase.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else {
            Toast.makeText(this, "Salvando no banco...", Toast.LENGTH_SHORT).show()

            SupabaseClient.salvarEquipamento(
                qrId = qrId,
                cliente = cliente,
                marca = marca,
                modelo = modelo,
                localizacao = localizacao,
                dataAtual = dataAtual,
                dataProxima = dataProxima,
                descricao = descricao,
                relatorioGeral = relatorio,
                empresaNome = empresaLogada
            ) { sucesso ->
                runOnUiThread {
                    if (sucesso) {
                        Toast.makeText(this, "Equipamento salvo com sucesso!", Toast.LENGTH_SHORT).show()
                        // Em vez de fechar, mostramos o QR Code com o link oficial para print ou foto
                        exibirDialogQrCode(qrId, linkWebFinal)
                    } else {
                        Toast.makeText(this, "Erro ao salvar. Verifique sua conexão.", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }

    // Adicione esta função logo abaixo da validarEEnviar para usar seu layout XML
    private fun exibirDialogQrCode(idLimpo: String, urlCompleta: String) {
        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        val dialogView = layoutInflater.inflate(R.layout.dialog_qrcode, null)
        builder.setView(dialogView)

        val txtCodigo = dialogView.findViewById<android.widget.TextView>(R.id.txtCodigoGerado)
        val imgQr = dialogView.findViewById<android.widget.ImageView>(R.id.imgQrGerado)

        txtCodigo.text = "ID: $idLimpo"

        try {
            val barcodeEncoder = com.journeyapps.barcodescanner.BarcodeEncoder()
            val bitmap = barcodeEncoder.encodeBitmap(urlCompleta, com.google.zxing.BarcodeFormat.QR_CODE, 500, 500)
            imgQr.setImageBitmap(bitmap)
        } catch (e: Exception) {
            e.printStackTrace()
        }

        builder.setPositiveButton("FECHAR E SAIR") { _, _ -> finish() }
        builder.setCancelable(false)
        builder.show()
    }

}