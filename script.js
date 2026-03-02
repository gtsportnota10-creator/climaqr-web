// CONFIGURAÇÕES DO SEU SUPABASE
const API_KEY = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.eyJpc3MiOiJzdXBhYmFzZSIsInJlZiI6Inhudmdlenpka2pubmRhdnR3aHR4Iiwicm9sZSI6ImFub24iLCJpYXQiOjE3NzE4MzQ0MDAsImV4cCI6MjA4NzQxMDQwMH0.o7BnsxP53byL6lEUEN9MHygM0VnBJKWiswo25lJ_Ga0";
const BASE_URL = "https://xnvgezzdkjnndavtwhtx.supabase.co/rest/v1";

async function buscarEquipamento() {
    // 1. Pega o ID que vem na URL (ex: ?id=MANUAL-12345)
    const urlParams = new URLSearchParams(window.location.search);
    const qrId = urlParams.get('id');

    if (!qrId) {
        mostrarErro("QR Code inválido ou ID ausente.");
        return;
    }

    try {
        // 2. Consulta o Supabase (igual à sua função buscarEquipamentoPorQR no Android)
        const response = await fetch(`${BASE_URL}/equipamentos?id_qrcode=eq.${qrId}&select=*`, {
            method: 'GET',
            headers: {
                'apikey': API_KEY,
                'Authorization': `Bearer ${API_KEY}`
            }
        });

        const dados = await response.json();

        if (dados && dados.length > 0) {
            preencherPagina(dados[0]);
        } else {
            mostrarErro("Equipamento não encontrado no sistema.");
        }

    } catch (error) {
        console.error(error);
        mostrarErro("Erro de conexão com o servidor.");
    }
}

function preencherPagina(equipamento) {
    document.getElementById('loading').classList.add('hidden');
    document.getElementById('conteudo').classList.remove('hidden');

    // Preenche os textos
    document.getElementById('marca-modelo').innerText = `${equipamento.marca} - ${equipamento.modelo}`;
    document.getElementById('cliente').innerText = equipamento.cliente_nome;
    document.getElementById('local').innerText = equipamento.localizacao;
    document.getElementById('data-atual').innerText = equipamento.data_manutencao_atual;
    document.getElementById('data-proxima').innerText = equipamento.data_proxima_manutencao;
    document.getElementById('relatorio-texto').innerText = equipamento.relatorio_geral || "Nenhuma observação técnica.";

    // Lógica da Bolinha de Status (fiel ao seu EquipamentoAdapter.kt)
    const bolinha = document.getElementById('status-bolinha');
    
    if (equipamento.status_alerta) {
        bolinha.className = 'status-vermelho';
    } else {
        // Se não for alerta manual, você pode adicionar a lógica de data vencida aqui depois
        bolinha.className = 'status-verde';
    }
}

function mostrarErro(mensagem) {
    document.getElementById('loading').classList.add('hidden');
    const erroDiv = document.getElementById('erro');
    erroDiv.innerText = mensagem;
    erroDiv.classList.remove('hidden');
}

// Inicia a busca assim que a página carrega
window.onload = buscarEquipamento;