package com.gtbot.climaqrpro

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageButton
import android.widget.Toast
import androidx.fragment.app.DialogFragment
import com.google.android.material.textfield.TextInputEditText

class CadastroClienteDialogFragment : DialogFragment() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Mantém o tema de tela cheia para combinar com o visual do app
        setStyle(STYLE_NORMAL, android.R.style.Theme_Material_Light_NoActionBar_Fullscreen)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.dialog_cadastro_cliente, container, false)

        // 1. Inicialização dos campos
        val editNome = view.findViewById<TextInputEditText>(R.id.editNome)
        val editDocumento = view.findViewById<TextInputEditText>(R.id.editDocumento)
        val editTelefone = view.findViewById<TextInputEditText>(R.id.editTelefone)
        val editContato = view.findViewById<TextInputEditText>(R.id.editContato)
        val editEndereco = view.findViewById<TextInputEditText>(R.id.editEndereco)
        val editSetor = view.findViewById<TextInputEditText>(R.id.editSetor)
        val editObservacoes = view.findViewById<TextInputEditText>(R.id.editObservacoes)

        val btnSalvar = view.findViewById<Button>(R.id.btnSalvarCliente)
        val btnFechar = view.findViewById<ImageButton>(R.id.btnFecharDialog) // Caso tenha o X no topo

        // Botão para fechar o Dialog sem salvar
        btnFechar?.setOnClickListener { dismiss() }

        // 2. Lógica do botão Salvar
        btnSalvar.setOnClickListener {
            // Recupera a empresa logada das SharedPreferences
            val prefs = requireContext().getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
            val empresaLogada = prefs.getString("empresa_logada", "") ?: ""

            // Captura os dados
            val nome = editNome.text.toString().trim()
            val doc = editDocumento.text.toString().trim()
            val tel = editTelefone.text.toString().trim()
            val contato = editContato.text.toString().trim()
            val end = editEndereco.text.toString().trim()
            val setor = editSetor.text.toString().trim()
            val obs = editObservacoes.text.toString().trim()

            // Validação básica
            if (empresaLogada.isEmpty()) {
                Toast.makeText(context, "Erro: Empresa não identificada. Saia e entre novamente.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            if (nome.isEmpty()) {
                editNome.error = "Nome é obrigatório"
                return@setOnClickListener
            }

            // 3. Envio para o Supabase usando o Client que organizamos
            btnSalvar.isEnabled = false // Evita cliques duplos
            btnSalvar.text = "Salvando..."

            SupabaseClient.salvarCliente(
                empresaNome = empresaLogada,
                nome = nome,
                documento = doc,
                telefone = tel,
                contato = contato,
                endereco = end,
                observacoes = obs,
                setor = setor
            ) { sucesso ->
                activity?.runOnUiThread {
                    btnSalvar.isEnabled = true
                    btnSalvar.text = "SALVAR CLIENTE"

                    if (sucesso) {
                        Toast.makeText(context, "Cliente $nome cadastrado!", Toast.LENGTH_SHORT).show()
                        dismiss() // Fecha o dialog
                    } else {
                        Toast.makeText(context, "Erro ao salvar. Verifique a conexão.", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }

        return view
    }
}