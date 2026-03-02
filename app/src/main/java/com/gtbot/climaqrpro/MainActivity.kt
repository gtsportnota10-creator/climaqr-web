package com.gtbot.climaqrpro

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        // 1. MAPEIA O NOVO CAMPO (Certifique-se que o ID no XML é editEmpresaNome)
        val editEmpresa = findViewById<EditText>(R.id.editEmpresaNome)
        val editTelefone = findViewById<EditText>(R.id.editTelefone)
        val editSenha = findViewById<EditText>(R.id.editSenha)
        val btnEntrar = findViewById<Button>(R.id.btnEntrar)

        val prefs = getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresaSalva = prefs.getString("ultima_empresa", "")
        val telefoneSalvo = prefs.getString("ultimo_telefone", "")
        val senhaSalva = prefs.getString("ultima_senha", "")

        // --- LÓGICA DE LOGIN AUTOMÁTICO (Agora com 3 campos) ---
        if (!empresaSalva.isNullOrEmpty() && !telefoneSalvo.isNullOrEmpty() && !senhaSalva.isNullOrEmpty()) {
            Toast.makeText(this, "Validando acesso...", Toast.LENGTH_SHORT).show()

            SupabaseClient.realizarLogin(empresaSalva, telefoneSalvo, senhaSalva) { usuarioJson ->
                runOnUiThread {
                    if (usuarioJson != null) {
                        verificarValidadeEEntrar(usuarioJson)
                    } else {
                        editEmpresa.setText(empresaSalva)
                        editTelefone.setText(telefoneSalvo)
                    }
                }
            }
        }

        btnEntrar.setOnClickListener {
            val empresa = editEmpresa.text.toString().trim()
            val telefone = editTelefone.text.toString().trim()
            val senha = editSenha.text.toString().trim()

            if (empresa.isNotEmpty() && telefone.isNotEmpty() && senha.isNotEmpty()) {
                // CHAMADA AO SUPABASE COM OS 3 CAMPOS
                SupabaseClient.realizarLogin(empresa, telefone, senha) { usuarioJson ->
                    runOnUiThread {
                        if (usuarioJson != null) {
                            // SALVA TUDO PARA O PRÓXIMO ACESSO AUTOMÁTICO
                            prefs.edit().apply {
                                putString("ultima_empresa", empresa)
                                putString("ultimo_telefone", telefone)
                                putString("ultima_senha", senha)
                                apply()
                            }
                            verificarValidadeEEntrar(usuarioJson)
                        } else {
                            Toast.makeText(this, "Dados incorretos ou empresa não cadastrada", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } else {
                Toast.makeText(this, "Preencha todos os campos", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun verificarValidadeEEntrar(usuario: org.json.JSONObject) {
        try {
            val estaAtiva = usuario.optBoolean("assinatura_ativa", false)
            val validadeStr = usuario.optString("data_expiracao", "2000-01-01")

            val formatoEntrada = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val dataValidade = formatoEntrada.parse(validadeStr)
            val hoje = Date()

            if (estaAtiva && dataValidade != null && dataValidade.after(hoje)) {
                // CAPTURA O NOME DA EMPRESA DO JSON (Coluna 'empresa_nome' do banco)
                val nomeEmpresa = usuario.optString("nome_empresa", "Empresa")

                val prefs = getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
                prefs.edit().putString("empresa_logada", nomeEmpresa).apply()

                Toast.makeText(this, "Bem-vindo, $nomeEmpresa!", Toast.LENGTH_SHORT).show()

                val intent = Intent(this, DashboardActivity::class.java)
                startActivity(intent)
                finish()
            } else {
                // gtsportnota10-criador: Lembrando que o plano vitalício não existirá.
                val mensagem = if (!estaAtiva) "Assinatura desativada." else "Plano expirado em $validadeStr."
                Toast.makeText(this, "$mensagem Entre em contato com o suporte.", Toast.LENGTH_LONG).show()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao processar dados de acesso.", Toast.LENGTH_SHORT).show()
        }
    }
}