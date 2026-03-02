package com.gtbot.climaqrpro

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton

class DetalhesClienteActivity : AppCompatActivity() {

    private lateinit var rvMaquinas: RecyclerView
    // 1. DECLARE O ADAPTER AQUI NO TOPO
    private var meuAdapter: EquipamentoAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_detalhes_cliente)

        // 2. Recupera os dados (Mantém igual)
        val idCliente = intent.getStringExtra("ID")
        val nome = intent.getStringExtra("NOME") ?: "Não informado"
        val documento = intent.getStringExtra("DOC") ?: "Não informado"
        val telefone = intent.getStringExtra("TEL") ?: "Não informado"
        val endereco = intent.getStringExtra("END") ?: "Não informado"
        val contato = intent.getStringExtra("CONTATO") ?: "---"
        val setor = intent.getStringExtra("SETOR") ?: "---"
        val observacoes = intent.getStringExtra("OBS") ?: ""

        // Preenchimento de texto (Mantém igual)
        findViewById<TextView>(R.id.txtDetalheNome).text = nome
        findViewById<TextView>(R.id.txtDetalheDocumento).text = "CPF/CNPJ: $documento"
        findViewById<TextView>(R.id.txtDetalheTelefone).text = "Telefone: $telefone"
        findViewById<TextView>(R.id.txtDetalheEndereco).text = "Endereço: $endereco"
        findViewById<TextView>(R.id.txtDetalheContato).text = "Contato: $contato"
        findViewById<TextView>(R.id.txtDetalheSetor).text = "Setor: $setor"
        findViewById<TextView>(R.id.txtDetalheObservacoes).text = if (observacoes.isEmpty()) "Sem observações" else "Obs: $observacoes"

        // 3. Configura RecyclerView
        rvMaquinas = findViewById(R.id.rvMaquinas)
        rvMaquinas.layoutManager = LinearLayoutManager(this)

        // 4. Botão EDITAR (Mantém igual)
        findViewById<ImageButton>(R.id.btnEditarCliente).setOnClickListener {
            val intentEditar = Intent(this, NovoClienteActivity::class.java).apply {
                putExtra("ID", idCliente); putExtra("NOME", nome); putExtra("DOC", documento)
                putExtra("TEL", telefone); putExtra("CONTATO", contato); putExtra("SETOR", setor)
                putExtra("END", endereco); putExtra("OBS", observacoes); putExtra("MODO_EDICAO", true)
            }
            startActivity(intentEditar)
            finish()
        }

        // 5. Botão EXCLUIR (Mantém igual)
        findViewById<ImageButton>(R.id.btnExcluirCliente)?.setOnClickListener {
            // ... seu código de exclusão atual ...
        }

        // 6. Botão Voltar (Mantém igual)
        findViewById<ImageButton>(R.id.btnFecharDetalhes)?.setOnClickListener { finish() }

        // 7. Botão Add Máquina
        findViewById<FloatingActionButton>(R.id.fabAddMaquina).setOnClickListener {
            val prefs = getSharedPreferences("ClimaQR_Prefs", MODE_PRIVATE)
            val empresaLogada = prefs.getString("empresa_logada", "") ?: ""
            val intentCad = Intent(this, CadastroEquipamentoActivity::class.java).apply {
                putExtra("CLIENTE_NOME", nome)
                putExtra("EMPRESA_NOME", empresaLogada)
            }
            startActivity(intentCad)
        }
    }

    // UNIFICAMOS AS DUAS FUNÇÕES EM UMA SÓ QUE FUNCIONA BEM:
    private fun carregarDadosDoCliente() {
        // Pegamos o nome que veio da Intent original do onCreate
        val nomeCliente = intent.getStringExtra("NOME") ?: ""
        val prefs = getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresa = prefs.getString("empresa_logada", "") ?: ""

        if (nomeCliente.isNotEmpty()) {
            SupabaseClient.buscarEquipamentos(empresa) { listaCompleta ->
                // Filtramos os equipamentos deste cliente
                val listaFiltrada = listaCompleta?.filter {
                    it.cliente_nome.equals(nomeCliente, ignoreCase = true)
                } ?: emptyList()

                runOnUiThread {
                    // Criamos o adapter com a lista filtrada
                    meuAdapter = EquipamentoAdapter(listaFiltrada)
                    rvMaquinas.adapter = meuAdapter
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Agora o onResume chama a função que atualiza o RecyclerView
        carregarDadosDoCliente()
    }
}