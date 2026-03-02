package com.gtbot.climaqrpro

import android.content.Context
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import org.json.JSONArray

class ClientesFragment : Fragment() {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ClienteAdapter

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        // Infla o seu XML exato
        val view = inflater.inflate(R.layout.fragment_clientes, container, false)

        // 1. Configura o RecyclerView usando o ID 'rvClientes' do seu XML
        recyclerView = view.findViewById(R.id.rvClientes)
        recyclerView.layoutManager = LinearLayoutManager(context)

        adapter = ClienteAdapter(JSONArray())
        recyclerView.adapter = adapter

        // 2. Botão de Adicionar (ID 'fabAddCliente')
        val fab = view.findViewById<FloatingActionButton>(R.id.fabAddCliente)
        fab.setOnClickListener {
            val dialog = CadastroClienteDialogFragment()
            dialog.show(parentFragmentManager, "CadastroCliente")
        }

        carregarDadosDoBanco()

        return view
    }

    private fun carregarDadosDoBanco() {
        val prefs = requireContext().getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresaLogada = prefs.getString("empresa_logada", "") ?: ""

        if (empresaLogada.isNotEmpty()) {
            SupabaseClient.buscarClientes(empresaLogada) { jsonArray ->
                activity?.runOnUiThread {
                    if (jsonArray != null) {
                        adapter.atualizarLista(jsonArray)
                    } else {
                        Toast.makeText(context, "Erro ao carregar lista de clientes", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        carregarDadosDoBanco()
    }
}