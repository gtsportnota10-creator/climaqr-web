package com.gtbot.climaqrpro

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

class EquipamentosFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView

    // 1. ALTERADO: Agora o launcher chama a função que decide a tela
    private val barcodeLauncher = registerForActivityResult(ScanContract()) { result ->
        if (result.contents == null) {
            Toast.makeText(requireContext(), "Cancelado", Toast.LENGTH_LONG).show()
        } else {
            // AQUI ESTÁ A MUDANÇA: Verifica no banco antes de abrir
            processarLeituraEEncaminhar(result.contents)
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_equipamentos, container, false)

        recyclerView = view.findViewById(R.id.recyclerViewEquipamentos)
        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        val fab = view.findViewById<FloatingActionButton>(R.id.fabAddEquipamento)
        fab.setOnClickListener { iniciarScanner() }

        carregarEquipamentos()

        return view
    }

    override fun onResume() {
        super.onResume()
        carregarEquipamentos()
    }

    private fun carregarEquipamentos() {
        val context = context ?: return
        val prefs = context.getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresa = prefs.getString("empresa_logada", "") ?: ""

        if (empresa.isEmpty()) {
            Toast.makeText(context, "Empresa não identificada", Toast.LENGTH_SHORT).show()
            return
        }

        SupabaseClient.buscarEquipamentos(empresa) { lista ->
            activity?.runOnUiThread {
                if (view == null) return@runOnUiThread

                if (lista != null && lista.isNotEmpty()) {
                    val adapter = EquipamentoAdapter(lista)
                    recyclerView.adapter = adapter
                } else {
                    recyclerView.adapter = null
                    // Toast removido para não aparecer toda vez que a lista estiver vazia
                }
            }
        }
    }

    private fun iniciarScanner() {
        val options = ScanOptions().apply {
            setDesiredBarcodeFormats(ScanOptions.QR_CODE)
            setPrompt("Aponte para o QR Code do Adesivo")
            setBeepEnabled(true)
            setOrientationLocked(false)
        }
        barcodeLauncher.launch(options)
    }

    // 2. NOVA FUNÇÃO: Decide se abre DETALHES ou CADASTRO
    // 2. FUNÇÃO AJUSTADA: Agora ela entende tanto o ID puro quanto o LINK WEB
    private fun processarLeituraEEncaminhar(resultadoLido: String) {
        Toast.makeText(requireContext(), "Buscando dados...", Toast.LENGTH_SHORT).show()

        // --- AQUI ESTÁ A SACADA ---
        // Se o que foi lido contiver "id=", pegamos só o que vem depois.
        // Se não (caso seja um QR antigo), usamos o texto puro.
        val qrIdLimpo = if (resultadoLido.contains("id=")) {
            resultadoLido.substringAfter("id=")
        } else {
            resultadoLido
        }

        // Agora usamos o qrIdLimpo para buscar no banco
        SupabaseClient.buscarEquipamentoPorQR(qrIdLimpo) { obj ->
            activity?.runOnUiThread {
                if (obj != null) {
                    // SE EXISTE: Abre DetalhesActivity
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
                    // SE NÃO EXISTE: Abre Cadastro com o ID limpo
                    val intent = Intent(requireContext(), CadastroEquipamentoActivity::class.java)
                    intent.putExtra("QR_CODE_ID", qrIdLimpo)
                    startActivity(intent)
                }
            }
        }
    }
}