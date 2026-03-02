package com.gtbot.climaqrpro

import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.RecyclerView
import org.json.JSONArray

class ClienteAdapter(private var clientes: JSONArray) : RecyclerView.Adapter<ClienteAdapter.ClienteViewHolder>() {

    class ClienteViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val nome = view.findViewById<TextView>(R.id.textNomeCliente)
        val endereco = view.findViewById<TextView>(R.id.textEnderecoCliente)
        val telefone = view.findViewById<TextView>(R.id.textTelefoneCliente)
        val contato = view.findViewById<TextView>(R.id.textContatoCliente)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClienteViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(R.layout.item_cliente, parent, false)
        return ClienteViewHolder(view)
    }

    override fun onBindViewHolder(holder: ClienteViewHolder, position: Int) {
        val cliente = clientes.getJSONObject(position)

        // 1. Preenchimento dos dados básicos
        holder.nome.text = cliente.optString("nome")
        holder.endereco.text = cliente.optString("endereco")
        holder.telefone.text = cliente.optString("telefone")
        holder.contato.text = "Contato: ${cliente.optString("contato")}"

        // 2. Lógica do Botão de Excluir no Card
// Certifique-se de que o ID no XML do item é btnExcluirCard
        holder.itemView.findViewById<ImageButton>(R.id.btnExcluirCard)?.setOnClickListener {
            val context = holder.itemView.context
            val idCliente = cliente.optString("id")
            val nomeCliente = cliente.optString("nome")

            // Criamos o Builder sem o .show() no final
            val builder = androidx.appcompat.app.AlertDialog.Builder(context)
            builder.setTitle("Excluir Cliente")
            builder.setMessage("Tem certeza que deseja excluir $nomeCliente?")

            builder.setPositiveButton("Excluir") { _, _ ->
                // Chama a função DELETE que criamos no SupabaseClient
                SupabaseClient.excluirCliente(idCliente) { sucesso ->
                    (context as? android.app.Activity)?.runOnUiThread {
                        if (sucesso) {
                            Toast.makeText(context, "Cliente removido!", Toast.LENGTH_SHORT).show()

                            // Remove do array local e atualiza a lista visualmente
                            clientes.remove(position)
                            notifyItemRemoved(position)
                            notifyItemRangeChanged(position, clientes.length())
                        } else {
                            Toast.makeText(context, "Erro ao excluir no banco.", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            builder.setNegativeButton("Cancelar", null)

            // Criamos a instância, mostramos e depois mudamos a cor dos botões para branco
            val dialog = builder.create()
            dialog.show()

            // Define as cores dos botões para branco
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setTextColor(android.graphics.Color.WHITE)
            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_NEGATIVE).setTextColor(android.graphics.Color.WHITE)
        }

        // 3. Clique para abrir a tela de Detalhes
        holder.itemView.setOnClickListener {
            val context = holder.itemView.context
            val intent = Intent(context, DetalhesClienteActivity::class.java)

            intent.putExtra("ID", cliente.optString("id"))
            intent.putExtra("NOME", cliente.optString("nome"))
            intent.putExtra("DOC", cliente.optString("documento"))
            intent.putExtra("TEL", cliente.optString("telefone"))
            intent.putExtra("CONTATO", cliente.optString("contato"))
            intent.putExtra("END", cliente.optString("endereco"))
            intent.putExtra("SETOR", cliente.optString("setor"))
            intent.putExtra("OBS", cliente.optString("observacoes"))

            context.startActivity(intent)
        }
    }

    override fun getItemCount(): Int = clientes.length()

    fun atualizarLista(novaLista: JSONArray) {
        this.clientes = novaLista
        notifyDataSetChanged()
    }

}