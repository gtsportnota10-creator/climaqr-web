package com.gtbot.climaqrpro


data class Equipamento(
    val id: Long = 0,
    val id_qrcode: String = "",
    val cliente_nome: String = "",
    val marca: String = "",
    val modelo: String = "",
    val localizacao: String = "",
    val data_manutencao_atual: String = "",
    val data_proxima_manutencao: String = "",
    val descricao_servico: String = "",
    val relatorio_geral: String = "", // NOVO: Prontuário Técnico [cite: 2026-02-26]
    val status_alerta: Boolean = false // NOVO: Controle do ícone de alerta [cite: 2026-02-26]
)