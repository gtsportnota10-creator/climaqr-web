package com.gtbot.climaqrpro

import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

object SupabaseClient {
    private const val API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inhudmdlenpka2pubmRhdnR3aHR4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzE4MzQ0MDAsImV4cCI6MjA4NzQxMDQwMH0.o7BnsxP53byL6lEUEN9MHygM0VnBJKWiswo25lJ_Ga0"
    private const val BASE_URL = "https://xnvgezzdkjnndavtwhtx.supabase.co/rest/v1"

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .build()

    // --- LOGIN ---
    // --- LOGIN ---
    fun realizarLogin(empresa: String, telefone: String, senha: String, callback: (JSONObject?) -> Unit) {
        // Codifica para evitar erros com espaços (ex: "MINHA EMPRESA")
        val empresaEncoded = android.net.Uri.encode(empresa)

        // CORREÇÃO: O nome da coluna na sua tabela de perfis é 'nome_empresa'
        val url = "$BASE_URL/perfis_empresa?nome_empresa=eq.$empresaEncoded&telefone=eq.$telefone&senha=eq.$senha&select=*"

        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: "[]"
                val jsonArray = JSONArray(body)

                if (response.isSuccessful && jsonArray.length() > 0) {
                    callback(jsonArray.getJSONObject(0))
                } else {
                    // Log para você ver no console do Android se o Supabase retornou erro
                    println("Erro Login: ${response.code} - $body")
                    callback(null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(null)
            }
        }.start()
    }

    // --- CLIENTES ---
    fun salvarCliente(
        empresaNome: String,
        nome: String,
        documento: String,
        telefone: String,
        contato: String,
        endereco: String,
        observacoes: String,
        setor: String,
        callback: (Boolean) -> Unit
    ) {
        val url = "$BASE_URL/clientes"
        val json = JSONObject().apply {
            put("empresa_nome", empresaNome)
            put("nome", nome)
            put("documento", documento)
            put("telefone", telefone)
            put("contato", contato)
            put("endereco", endereco)
            put("observacoes", observacoes)
            put("setor", setor)
        }

        val body = RequestBody.create("application/json; charset=utf-8".toMediaTypeOrNull(), json.toString())
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .post(body)
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                callback(response.isSuccessful)
            } catch (e: Exception) {
                callback(false)
            }
        }.start()
    }

    fun buscarClientes(empresaNome: String, callback: (JSONArray?) -> Unit) {
        val url = "$BASE_URL/clientes?empresa_nome=eq.$empresaNome&select=*"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                callback(if (response.isSuccessful && body != null) JSONArray(body) else null)
            } catch (e: Exception) {
                callback(null)
            }
        }.start()
    }

    fun atualizarCliente(
        idCliente: String,
        nome: String,
        documento: String,
        telefone: String,
        contato: String,
        endereco: String,
        observacoes: String,
        setor: String,
        callback: (Boolean) -> Unit
    ) {
        val url = "$BASE_URL/clientes?id=eq.$idCliente"
        val json = JSONObject().apply {
            put("nome", nome)
            put("documento", documento)
            put("telefone", telefone)
            put("contato", contato)
            put("endereco", endereco)
            put("observacoes", observacoes)
            put("setor", setor)
        }
        val body = RequestBody.create("application/json; charset=utf-8".toMediaTypeOrNull(), json.toString())
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .patch(body)
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                callback(response.isSuccessful)
            } catch (e: Exception) {
                callback(false)
            }
        }.start()
    }

    fun excluirCliente(idCliente: String, callback: (Boolean) -> Unit) {
        val url = "$BASE_URL/clientes?id=eq.$idCliente"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .delete()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                callback(response.isSuccessful)
            } catch (e: Exception) {
                callback(false)
            }
        }.start()
    }

    // --- EQUIPAMENTOS ---
    fun salvarEquipamento(
        qrId: String,
        cliente: String,
        marca: String,
        modelo: String,
        localizacao: String,
        dataAtual: String,
        dataProxima: String,
        descricao: String,
        relatorioGeral: String,
        empresaNome: String,
        callback: (Boolean) -> Unit
    ) {
        val url = "$BASE_URL/equipamentos"
        val json = JSONObject().apply {
            put("id_qrcode", qrId)
            put("cliente_nome", cliente)
            put("marca", marca)
            put("modelo", modelo)
            put("localizacao", localizacao)
            put("data_manutencao_atual", dataAtual)
            put("data_proxima_manutencao", dataProxima)
            put("relatorio_geral", relatorioGeral)
            put("empresa_nome", empresaNome)
            put("status_alerta", false)
        }

        val body = RequestBody.create("application/json; charset=utf-8".toMediaTypeOrNull(), json.toString())
        val request = Request.Builder().url(url).addHeader("apikey", API_KEY).addHeader("Authorization", "Bearer $API_KEY").post(body).build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                callback(response.isSuccessful)
            } catch (e: Exception) {
                callback(false)
            }
        }.start()
    }


    fun buscarEquipamentosPorCliente(clienteNome: String, empresaNome: String, callback: (List<Equipamento>?) -> Unit) {
        // Filtramos por cliente E por empresa para não misturar dados
        val url = "$BASE_URL/equipamentos?cliente_nome=eq.${android.net.Uri.encode(clienteNome)}&empresa_nome=eq.${android.net.Uri.encode(empresaNome)}&select=*"

        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                if (response.isSuccessful && body != null) {
                    val jsonArray = JSONArray(body)
                    val lista = mutableListOf<Equipamento>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        lista.add(Equipamento(
                            id = obj.optLong("id"),
                            id_qrcode = obj.optString("id_qrcode"),
                            cliente_nome = obj.optString("cliente_nome"),
                            marca = obj.optString("marca"),
                            modelo = obj.optString("modelo"),
                            localizacao = obj.optString("localizacao"),
                            data_manutencao_atual = obj.optString("data_manutencao_atual", "---"),
                            data_proxima_manutencao = obj.optString("data_proxima_manutencao", "---"),
                            descricao_servico = obj.optString("descricao_servico", "---"),
                            relatorio_geral = obj.optString("relatorio_geral", ""),
                            status_alerta = obj.optBoolean("status_alerta", false)
                        ))
                    }
                    callback(lista)
                } else { callback(null) }
            } catch (e: Exception) { callback(null) }
        }.start()
    }

    fun buscarEquipamentos(empresaNome: String, callback: (List<Equipamento>?) -> Unit) {
        val url = "$BASE_URL/equipamentos?empresa_nome=eq.$empresaNome&select=*"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                if (response.isSuccessful && body != null) {
                    val jsonArray = JSONArray(body)
                    val lista = mutableListOf<Equipamento>()
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        lista.add(Equipamento(
                            id = obj.optLong("id"),
                            id_qrcode = obj.optString("id_qrcode"),
                            cliente_nome = obj.optString("cliente_nome"),
                            marca = obj.optString("marca"),
                            modelo = obj.optString("modelo"),
                            localizacao = obj.optString("localizacao"),
                            data_manutencao_atual = obj.optString("data_manutencao_atual", "---"),
                            data_proxima_manutencao = obj.optString("data_proxima_manutencao", "---"),
                            descricao_servico = obj.optString("descricao_servico", "Sem descrição"),
                            relatorio_geral = obj.optString("relatorio_geral", ""),
                            status_alerta = obj.optBoolean("status_alerta", false)
                        ))
                    }
                    callback(lista)
                } else { callback(null) }
            } catch (e: Exception) { callback(null) }
        }.start()
    }

    fun salvarManutencao(
        equipamentoId: Long,
        qrCodeVinculado: String,
        tipoServico: String,
        descricao: String,
        tecnico: String,
        proximaData: String,
        empresaNome: String,
        callback: (Boolean) -> Unit
    ) {
        val url = "$BASE_URL/manutencoes"
        val dataHoje = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())

        val json = JSONObject().apply {
            put("equipamento_id", equipamentoId)
            put("qrcode_vinculado", qrCodeVinculado)
            put("tipo_servico", tipoServico)
            put("descricao_servico", descricao)
            put("tecnico_responsavel", tecnico)
            put("proxima_data", proximaData)
            put("data_servico", dataHoje)
            put("empresa_nome", empresaNome)
        }

        val body = RequestBody.create("application/json; charset=utf-8".toMediaTypeOrNull(), json.toString())
        val request = Request.Builder().url(url).addHeader("apikey", API_KEY).addHeader("Authorization", "Bearer $API_KEY").post(body).build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                if (response.isSuccessful) {
                    // CORREÇÃO AQUI: Só atualiza o alerta se o ID for válido (maior que 0)
                    if (equipamentoId > 0) {
                        atualizarStatusAlerta(equipamentoId, false) {
                            callback(true)
                        }
                    } else {
                        // Se for cadastro inicial (ID 0), apenas retorna sucesso direto!
                        callback(true)
                    }
                } else {
                    println("Erro Supabase Manutenção: ${response.body?.string()}")
                    callback(false)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(false)
            }
        }.start()
    }
    fun excluirManutencao(idManutencao: Long, callback: (Boolean) -> Unit) {
        val url = "$BASE_URL/manutencoes?id=eq.$idManutencao"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .delete()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                callback(response.isSuccessful)
            } catch (e: Exception) {
                callback(false)
            }
        }.start()
    }
    fun buscarManutencoes(equipamentoId: Long, callback: (JSONArray?) -> Unit) {
        val url = "$BASE_URL/manutencoes?equipamento_id=eq.$equipamentoId&select=*&order=data_servico.desc"
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string()
                callback(if (response.isSuccessful && body != null) JSONArray(body) else null)
            } catch (e: Exception) { callback(null) }
        }.start()
    }

    fun atualizarStatusAlerta(equipamentoId: Long, status: Boolean, callback: (Boolean) -> Unit) {
        val url = "$BASE_URL/equipamentos?id=eq.$equipamentoId"
        val json = JSONObject().apply { put("status_alerta", status) }
        val body = RequestBody.create("application/json; charset=utf-8".toMediaTypeOrNull(), json.toString())
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .patch(body)
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                callback(response.isSuccessful)
            } catch (e: Exception) { callback(false) }
        }.start()
    }

    // --- CONTADORES ---
    fun contarClientesDaEmpresa(empresaNome: String, callback: (Long) -> Unit) {
        val url = "$BASE_URL/clientes?empresa_nome=eq.$empresaNome&select=count"
        executarContagem(url, callback)
    }

    fun contarEquipamentosDaEmpresa(empresaNome: String, callback: (Long) -> Unit) {
        val url = "$BASE_URL/equipamentos?empresa_nome=eq.$empresaNome&select=count"
        executarContagem(url, callback)
    }

    private fun executarContagem(url: String, callback: (Long) -> Unit) {
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .addHeader("Range", "0-0")
            .addHeader("Prefer", "count=exact")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val contentRange = response.header("Content-Range")
                val total = contentRange?.split("/")?.lastOrNull()?.toLong() ?: 0L
                callback(total)
            } catch (e: Exception) { callback(0L) }
        }.start()
    }

    fun gerarTextoQrVirgem(empresaNome: String): String {
        val timestamp = System.currentTimeMillis().toString().takeLast(5)
        val random = (100..999).random()
        return "${empresaNome.uppercase()}-$timestamp-$random"
    }
    // --- ATUALIZAR EQUIPAMENTO (EDIÇÃO) ---
    fun atualizarEquipamento(
        id: String,
        cliente: String,
        marca: String,
        modelo: String,
        localizacao: String,
        relatorioGeral: String,
        callback: (Boolean) -> Unit
    ) {
        val url = "$BASE_URL/equipamentos?id=eq.$id"

        val json = JSONObject().apply {
            put("cliente_nome", cliente)
            put("marca", marca)
            put("modelo", modelo)
            put("localizacao", localizacao)
            put("relatorio_geral", relatorioGeral)
        }

        val body = RequestBody.create(
            "application/json; charset=utf-8".toMediaTypeOrNull(),
            json.toString()
        )

        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .patch(body)
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                callback(response.isSuccessful)
            } catch (e: Exception) {
                callback(false)
            }
        }.start()
    }
    // --- NOVOS CONTADORES PARA O DASHBOARD ---

    // 1. Conta manutenções realizadas no mês atual
    fun contarManutencoesDoMes(empresaNome: String, callback: (Long) -> Unit) {
        // Mudança: Tiramos a "/" do início para o filtro ser mais abrangente
        val mesAnoAtual = java.text.SimpleDateFormat("MM/yyyy", java.util.Locale.getDefault()).format(java.util.Date())

        // Usamos 'ilike' com asteriscos em ambos os lados para garantir que encontre em qualquer parte da data
        val url = "$BASE_URL/manutencoes?empresa_nome=eq.$empresaNome&data_servico=ilike.*$mesAnoAtual*&select=count"

        executarContagem(url, callback)
    }

    // 2. Conta equipamentos com manutenção agendada para hoje ou futuro
    fun contarAgendados(empresaNome: String, callback: (Long) -> Unit) {
        // Para simplificar no seu formato dd/MM/yyyy, buscamos equipamentos da empresa
        // que tenham uma data de próxima manutenção preenchida
        val url = "$BASE_URL/equipamentos?empresa_nome=eq.$empresaNome&data_proxima_manutencao=neq.---&select=count"
        executarContagem(url, callback)
    }

    // --- BUSCAR LISTA COMPLETA DE AGENDADOS PARA O RECYCLERVIEW ---
    fun buscarTodasProximasManutencoes(empresa: String, callback: (JSONArray?) -> Unit) {
        // Filtramos equipamentos da empresa que tenham data de próxima manutenção diferente de "---"
        // E ordenamos pela data para os mais próximos aparecerem primeiro
        val url = "$BASE_URL/equipamentos?empresa_nome=eq.$empresa&data_proxima_manutencao=neq.---&select=*&order=data_proxima_manutencao.asc"

        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: "[]"
                if (response.isSuccessful) {
                    callback(JSONArray(body))
                } else {
                    callback(null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(null)
            }
        }.start()
    }

    fun buscarProdutividadeRelatorio(empresaNome: String, callback: (JSONArray?) -> Unit) {
        // Usamos apenas o mês e ano sem a barra fixa no início
        val mesAno = SimpleDateFormat("MM/yyyy", Locale.getDefault()).format(Date())

        // O filtro 'ilike.*02/2026*' é infalível: ele acha o texto em qualquer lugar da data
        val url = "$BASE_URL/manutencoes?empresa_nome=eq.$empresaNome&data_servico=ilike.*$mesAno*&select=*"

        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val body = response.body?.string() ?: "[]"
                callback(JSONArray(body))
            } catch (e: Exception) {
                callback(null)
            }
        }.start()
    }
    // COLE AQUI:
    fun buscarEquipamentoPorQR(qrId: String, callback: (JSONObject?) -> Unit) {
        // ESTA É A LINHA ADICIONADA:
        // Se o qrId for uma URL (ex: https://site.com/v/ID), ela pega só o que vem depois da última barra.
        // Se for apenas o ID (ex: MANUAL-123), ela mantém o ID intacto.
        val idLimpo = qrId.substringAfterLast("/")

        // Filtra pelo id_qrcode que está no adesivo (usando o idLimpo agora)
        val url = "$BASE_URL/equipamentos?id_qrcode=eq.$idLimpo&select=*,manutencoes(*)"

        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", API_KEY)
            .addHeader("Authorization", "Bearer $API_KEY")
            .get()
            .build()

        Thread {
            try {
                val response = client.newCall(request).execute()
                val resBody = response.body?.string()
                if (response.isSuccessful && resBody != null) {
                    val array = JSONArray(resBody)
                    if (array.length() > 0) {
                        // Retorna o primeiro equipamento encontrado com a lista de manutenções dentro
                        callback(array.getJSONObject(0))
                    } else {
                        callback(null) // QR Code ainda não cadastrado no banco
                    }
                } else {
                    callback(null)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                callback(null)
            }
        }.start()
    }
}


