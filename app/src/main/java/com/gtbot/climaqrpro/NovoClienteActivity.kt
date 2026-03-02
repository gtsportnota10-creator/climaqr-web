package com.gtbot.climaqrpro

import android.os.Bundle
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText

class NovoClienteActivity : AppCompatActivity() {

    private var idCliente: String? = null
    private var modoEdicao: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.dialog_cadastro_cliente)

        // 1. Captura os campos do XML conforme os IDs definidos
        val editNome = findViewById<TextInputEditText>(R.id.editNome)
        val editDocumento = findViewById<TextInputEditText>(R.id.editDocumento)
        val editTelefone = findViewById<TextInputEditText>(R.id.editTelefone)
        val editEndereco = findViewById<TextInputEditText>(R.id.editEndereco)
        val editSetor = findViewById<TextInputEditText>(R.id.editSetor)
        val editContato = findViewById<TextInputEditText>(R.id.editContato)
        val editObservacoes = findViewById<TextInputEditText>(R.id.editObservacoes)
        val btnSalvar = findViewById<Button>(R.id.btnSalvarCliente)
        val btnFechar = findViewById<ImageButton>(R.id.btnFechar)

        // 2. Recupera os dados enviados pela DetalhesClienteActivity
        idCliente = intent.getStringExtra("ID")
        modoEdicao = intent.getBooleanExtra("MODO_EDICAO", false)

        if (modoEdicao) {
            // Preenche os campos com os dados existentes para edição
            editNome.setText(intent.getStringExtra("NOME"))
            editDocumento.setText(intent.getStringExtra("DOC"))
            editTelefone.setText(intent.getStringExtra("TEL"))
            editEndereco.setText(intent.getStringExtra("END"))
            editContato.setText(intent.getStringExtra("CONTATO"))
            editSetor.setText(intent.getStringExtra("SETOR"))
            editObservacoes.setText(intent.getStringExtra("OBS"))

            // Altera o texto do botão para refletir a ação de edição
            btnSalvar.text = "ATUALIZAR CLIENTE"
        }

        // 3. Botão Fechar para cancelar a operação
        btnFechar.setOnClickListener { finish() }

        // 4. Configuração do clique no botão principal
        btnSalvar.setOnClickListener {
            val nome = editNome.text.toString()
            if (nome.isNotEmpty()) {
                salvarNoSupabase(nome)
            } else {
                Toast.makeText(this, "O nome é obrigatório!", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun salvarNoSupabase(nome: String) {
        // Coleta os valores atuais de todos os campos
        val documento = findViewById<TextInputEditText>(R.id.editDocumento).text.toString()
        val telefone = findViewById<TextInputEditText>(R.id.editTelefone).text.toString()
        val endereco = findViewById<TextInputEditText>(R.id.editEndereco).text.toString()
        val setor = findViewById<TextInputEditText>(R.id.editSetor).text.toString()
        val contato = findViewById<TextInputEditText>(R.id.editContato).text.toString()
        val observacoes = findViewById<TextInputEditText>(R.id.editObservacoes).text.toString()

        if (modoEdicao && idCliente != null) {
            // === LÓGICA DE ATUALIZAÇÃO (PATCH) ===
            // Chama a nova função no SupabaseClient que usa o método PATCH
            SupabaseClient.atualizarCliente(
                idCliente!!, nome, documento, telefone, contato, endereco, observacoes, setor
            ) { sucesso ->
                runOnUiThread {
                    if (sucesso) {
                        Toast.makeText(this, "Cliente atualizado com sucesso!", Toast.LENGTH_SHORT).show()
                        finish() // Retorna para a tela anterior com os dados salvos
                    } else {
                        Toast.makeText(this, "Erro ao atualizar. Verifique sua conexão.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        } else {
            // === LÓGICA DE NOVO CADASTRO (POST) ===
            val prefs = getSharedPreferences("ClimaQR_Prefs", MODE_PRIVATE)
            val empresaLogada = prefs.getString("empresa_logada", "") ?: ""

            SupabaseClient.salvarCliente(
                empresaLogada, nome, documento, telefone, contato, endereco, observacoes, setor
            ) { sucesso ->
                runOnUiThread {
                    if (sucesso) {
                        Toast.makeText(this, "Cliente cadastrado com sucesso!", Toast.LENGTH_SHORT).show()
                        finish()
                    } else {
                        Toast.makeText(this, "Erro ao cadastrar novo cliente.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }
}