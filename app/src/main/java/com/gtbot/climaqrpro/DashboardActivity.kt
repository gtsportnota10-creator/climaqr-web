package com.gtbot.climaqrpro

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.zxing.BarcodeFormat
import com.journeyapps.barcodescanner.BarcodeEncoder
import java.io.File
import java.io.FileOutputStream

class DashboardActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard)

        // 1. Inicializa o botão de Gerar QR
        val btnGerar = findViewById<ImageButton>(R.id.btnGerarQrVirgem)
        btnGerar.setOnClickListener {
            mostrarDialogoConfiguracao()
        }

        val bottomNav = findViewById<BottomNavigationView>(R.id.bottom_navigation)
        bottomNav.itemIconTintList = null

        // 2. Lógica do Menu com controle de visibilidade do botão e transparência
        bottomNav.setOnItemSelectedListener { item ->
            val selectedFragment: Fragment = when (item.itemId) {
                R.id.nav_inicio -> {
                    btnGerar.visibility = View.VISIBLE
                    InicioFragment()
                }
                R.id.nav_clientes -> {
                    btnGerar.visibility = View.GONE
                    ClientesFragment()
                }
                R.id.nav_equipamentos -> {
                    btnGerar.visibility = View.GONE
                    EquipamentosFragment()
                }
                else -> InicioFragment()
            }

            substituirFragment(selectedFragment)

            bottomNav.post {
                atualizarTransparenciaMenu(bottomNav)
            }
            true
        }

        bottomNav.post { atualizarTransparenciaMenu(bottomNav) }

        // 3. Botão Sair
        val btnSair = findViewById<ImageButton>(R.id.btnSair)
        btnSair.setOnClickListener {
            val prefs = getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
            prefs.edit().clear().apply()
            Toast.makeText(this, "Até logo!", Toast.LENGTH_SHORT).show()
            val intent = Intent(this, MainActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
            finish()
        }

        if (savedInstanceState == null) {
            substituirFragment(InicioFragment())
            btnGerar.visibility = View.VISIBLE
        }
    }

    private fun mostrarDialogoConfiguracao() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(50, 40, 50, 40)
            setBackgroundColor(Color.parseColor("#333333"))
        }

        val edtQtd = EditText(this).apply {
            hint = "Qtd de adesivos"; setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
        }
        val edtTamCm = EditText(this).apply {
            hint = "cm (ex: 4.0)"; setTextColor(Color.WHITE); setHintTextColor(Color.LTGRAY)
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            setText("4.0")
        }

        val spinnerFolha = Spinner(this)
        val opcoes = arrayOf("A4 (21.0 x 29.7 cm)", "A5 (14.8 x 21.0 cm)", "Ofício (21.6 x 35.6 cm)", "Térmica (8.0 x 8.0 cm)")
        spinnerFolha.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, opcoes)

        val checkWhatsapp = CheckBox(this).apply {
            text = "Enviar para o WhatsApp após gerar"; setTextColor(Color.WHITE)
            buttonTintList = android.content.res.ColorStateList.valueOf(Color.parseColor("#4CAF50"))
        }

        layout.addView(TextView(this).apply { text = "Quantidade Total:"; setTextColor(Color.WHITE) })
        layout.addView(edtQtd)
        layout.addView(TextView(this).apply { text = "Largura do QR (cm):"; setTextColor(Color.WHITE); setPadding(0, 20, 0, 0) })
        layout.addView(edtTamCm)
        layout.addView(TextView(this).apply { text = "Papel:"; setTextColor(Color.WHITE); setPadding(0, 20, 0, 0) })
        layout.addView(spinnerFolha)
        layout.addView(checkWhatsapp)

        val dialog = AlertDialog.Builder(this)
            .setTitle("Configurações de Impressão")
            .setView(layout)
            .setPositiveButton("Gerar PDF") { _, _ ->
                val qtd = edtQtd.text.toString().toIntOrNull() ?: 1
                val tamCm = edtTamCm.text.toString().toFloatOrNull() ?: 4.0f
                gerarPdfProfissional(qtd, tamCm, spinnerFolha.selectedItemPosition, checkWhatsapp.isChecked)
            }
            .setNegativeButton("Cancelar", null).create()

        dialog.show()
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Color.parseColor("#4CAF50"))
        dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Color.parseColor("#F44336"))
    }

    private fun gerarPdfProfissional(quantidade: Int, tamCm: Float, tipoPapel: Int, enviarWhats: Boolean) {
        val prefs = getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresaLogada = prefs.getString("empresa_logada", "EMPRESA") ?: "EMPRESA"
        val nomeArquivoLimpo = empresaLogada.replace(" ", "_").filter { it.isLetterOrDigit() || it == '_' }

        val pdfDocument = PdfDocument()
        val barcodeEncoder = BarcodeEncoder()
        val paint = Paint()

        val tamPt = tamCm * 28.35f

        val (largPagina, altPagina) = when(tipoPapel) {
            1 -> 420 to 595   // A5
            2 -> 612 to 1008  // Ofício
            3 -> 227 to 227   // Térmica
            else -> 595 to 842 // A4
        }

        val margemEsq = 25f
        val margemTopo = 30f
        val espacamentoHorizontal = 18f
        val espacamentoVertical = 8f

        var x = margemEsq
        var y = margemTopo
        var paginaAtual: PdfDocument.Page? = null
        var canvas: Canvas? = null

        for (i in 1..quantidade) {
            var tamanhoFonteBase = tamPt / 7f
            val alturaOcupadaPeloTexto = tamanhoFonteBase * 2.2f

            if (canvas == null || (y + tamPt + alturaOcupadaPeloTexto) > altPagina - 20f) {
                if (paginaAtual != null) pdfDocument.finishPage(paginaAtual)
                val info = PdfDocument.PageInfo.Builder(largPagina, altPagina, pdfDocument.pages.size + 1).create()
                paginaAtual = pdfDocument.startPage(info)
                canvas = paginaAtual.canvas
                x = margemEsq
                y = margemTopo
            }

            // 1. GERA O ID DO EQUIPAMENTO (Ex: EMPRESA-123)
            val codigoId = SupabaseClient.gerarTextoQrVirgem(empresaLogada)

            // 2. MONTA O LINK PARA O CLIENTE VER NO NAVEGADOR (Padrão para Web)
            // Ajustado para o formato final que sua página web vai receber
            // O segredo é o "/?id=" no final para o seu script.js ler o código
            val linkWeb = "https://climaqr.vercel.app/?id=$codigoId"

            try {
                // 3. DESENHA O QR CODE COM O LINK WEB (Para qualquer celular ler)
                val hints = HashMap<com.google.zxing.EncodeHintType, Any>()
                hints[com.google.zxing.EncodeHintType.MARGIN] = 0

                // Gerando o QR com a variável linkWeb
                val bitmap = barcodeEncoder.encodeBitmap(linkWeb, BarcodeFormat.QR_CODE, 500, 500, hints)
                canvas?.drawBitmap(bitmap, null, android.graphics.RectF(x, y, x + tamPt, y + tamPt), paint)

                paint.color = Color.BLACK
                paint.textAlign = Paint.Align.CENTER
                paint.isFakeBoldText = true

                val meioDoAdesivo = x + (tamPt / 2f)

                // O texto impresso embaixo continua sendo apenas o ID curto e amigável
                val partes = codigoId.split("-", limit = 2)

                paint.textSize = tamanhoFonteBase
                val larguraDoNome = paint.measureText(partes[0])
                val larguraMaxima = tamPt - 2f

                if (larguraDoNome > larguraMaxima) {
                    paint.textSize = tamanhoFonteBase * (larguraMaxima / larguraDoNome)
                }

                canvas?.drawText(partes[0], meioDoAdesivo, y + tamPt + paint.textSize + 2f, paint)
                val ultimaPosicaoY = y + tamPt + paint.textSize + 2f

                if (partes.size > 1) {
                    paint.textSize = tamPt / 8.5f
                    canvas?.drawText(partes[1], meioDoAdesivo, ultimaPosicaoY + paint.textSize + 1f, paint)
                }

                val larguraDaColuna = tamPt + espacamentoHorizontal
                x += larguraDaColuna

                if (x + tamPt > largPagina - margemEsq) {
                    x = margemEsq
                    y += tamPt + alturaOcupadaPeloTexto + espacamentoVertical
                }

            } catch (e: Exception) { e.printStackTrace() }
        }

        if (paginaAtual != null) pdfDocument.finishPage(paginaAtual)

        val file = File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Adesivos_$nomeArquivoLimpo.pdf")
        try {
            val fos = FileOutputStream(file)
            pdfDocument.writeTo(fos)
            fos.flush()
            fos.close()
            if (enviarWhats) compartilharNoWhatsapp(file)
            else Toast.makeText(this, "PDF Gerado!", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao salvar", Toast.LENGTH_SHORT).show()
        } finally {
            pdfDocument.close()
        }
    }

    private fun compartilharNoWhatsapp(file: File) {
        val prefs = getSharedPreferences("ClimaQR_Prefs", Context.MODE_PRIVATE)
        val empresaLogada = prefs.getString("empresa_logada", "EMPRESA") ?: "EMPRESA"

        try {
            val uri: Uri = FileProvider.getUriForFile(this, "${packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            startActivity(Intent.createChooser(intent, "Enviar Adesivos $empresaLogada"))
        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao compartilhar", Toast.LENGTH_SHORT).show()
        }
    }

    private fun substituirFragment(fragment: Fragment) {
        supportFragmentManager.beginTransaction().replace(R.id.fragment_container, fragment).commit()
    }

    fun atualizarTransparenciaMenu(navView: BottomNavigationView) {
        val menu = navView.menu
        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)
            navView.findViewById<View>(item.itemId)?.alpha = if (item.isChecked) 1.0f else 0.4f
        }
    }
}