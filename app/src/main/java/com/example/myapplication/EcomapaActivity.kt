package com.example.myapplication

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.ViewGroup
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class EcomapaActivity : AppCompatActivity() {

    private lateinit var mainLayout: LinearLayout
    private lateinit var sistemasContainer: LinearLayout
    private val sistemasList = mutableListOf<LinearLayout>()
    private val relOptions = listOf("Forte", "Fraca", "Conflituosa", "Neutra")

    private lateinit var repository: DataRepository
    private var pacienteId: String? = null
    private var itemId: String? = null // ID do Ecomapa se estiver editando

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scrollView = ScrollView(this)
        mainLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scrollView.addView(mainLayout)
        setContentView(scrollView)

        repository = DataRepository(this)
        pacienteId = intent.getStringExtra("pacienteId")
        itemId = intent.getStringExtra("itemId")

        if (pacienteId == null) {
            Toast.makeText(this, "Erro: ID do paciente não fornecido.", Toast.LENGTH_SHORT).show()
            finish()
            return
        }

        // Preenche os dados básicos do paciente (correção da redundância)
        pacienteId?.let { id ->
            lifecycleScope.launch {
                val paciente = repository.getPaciente(id)
                if (paciente != null) {
                    // Preenche o campo de nome do paciente
                    findEditText("ecomapa_paciente_nome")?.setText(paciente.nome)
                    // Torna o campo somente leitura
                    findEditText("ecomapa_paciente_nome")?.isEnabled = false
                }
            }
        }

        buildForm()

        // Lógica de Edição (carregar dados)
        if (itemId != null) {
            loadEcomapaData(pacienteId!!, itemId!!)
        }

        // Botão Salvar
        val btnSalvar = Button(this).apply {
            text = "Salvar Ecomapa"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#4CAF50")) // Verde
            setOnClickListener { onSave() }
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, 30, 0, 30)
        mainLayout.addView(btnSalvar, lp)
    }

    private fun buildForm() {
        mainLayout.addView(sectionTitle("ECOMAPA — INFORMAÇÕES BÁSICAS"))
        // O campo de nome será preenchido e desabilitado pelo bloco de código acima
        mainLayout.addView(editWithTag("Nome do Paciente:", "ecomapa_paciente_nome"))

        mainLayout.addView(sectionTitle("\nSISTEMAS EXTERNOS"))
        sistemasContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        mainLayout.addView(sistemasContainer)

        val btnAddSistema = Button(this).apply {
            text = "Adicionar Sistema"
            setOnClickListener { addSistemaBlock() }
        }
        mainLayout.addView(btnAddSistema)

        // Adiciona um bloco inicial
        addSistemaBlock()
    }

    private fun addSistemaBlock() {
        val index = sistemasList.size + 1
        val block = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 16, 0, 16)
            setBackgroundColor(Color.parseColor("#F5F5F5"))
            tag = "sistema_bloco_$index"
        }

        block.addView(sectionTitle("Sistema $index"))
        block.addView(editWithTag("Nome do Sistema (Ex: Escola, Trabalho, Amigos):", "sistema_${index}_nome"))
        block.addView(spinnerWithTag("Tipo de Conexão:", relOptions, "sistema_${index}_conexao"))
        block.addView(editLongWithTag("Observações:", "sistema_${index}_obs"))

        sistemasContainer.addView(block)
        sistemasList.add(block)
    }

    private fun loadEcomapaData(pacienteId: String, itemId: String) {
        lifecycleScope.launch {
            val paciente = repository.getPaciente(pacienteId)
            val ecomapa = paciente?.ecomapas?.find { it.id == itemId }

            ecomapa?.let {
                // Aqui você precisará de uma função para preencher o formulário
                // com base no JSON salvo em 'it.jsonConteudo'
                Toast.makeText(this@EcomapaActivity, "Carregando Ecomapa para edição...", Toast.LENGTH_SHORT).show()
                // Exemplo: preencherFormulario(JSONObject(it.jsonConteudo))
            }
        }
    }

    private fun onSave() {
        val jsonConteudo = buildJson().toString()

        lifecycleScope.launch {
            val paciente = repository.getPaciente(pacienteId!!) ?: run {
                Toast.makeText(this@EcomapaActivity, "Erro: Paciente não encontrado.", Toast.LENGTH_SHORT).show()
                return@launch
            }

            val novoEcomapa = Ecomapa(
                id = itemId ?: UUID.randomUUID().toString(),
                dataCriacao = System.currentTimeMillis(),
                jsonConteudo = jsonConteudo
            )

            // Atualiza a lista de ecomapas do paciente
            if (itemId != null) {
                // Edição: substitui o ecomapa existente
                val index = paciente.ecomapas.indexOfFirst { it.id == itemId }
                if (index != -1) {
                    paciente.ecomapas[index] = novoEcomapa
                }
            } else {
                // Novo: adiciona à lista
                paciente.ecomapas.add(novoEcomapa)
            }

            val savedPaciente = repository.savePaciente(paciente)

            if (savedPaciente != null) {
                Toast.makeText(this@EcomapaActivity, "Ecomapa salvo com sucesso!", Toast.LENGTH_SHORT).show()
                // Retorna para o Hub do Paciente
                startActivity(Intent(this@EcomapaActivity, PatientDetailActivity::class.java).apply {
                    putExtra("pacienteId", pacienteId)
                    flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                })
                finish()
            } else {
                Toast.makeText(this@EcomapaActivity, "Erro ao salvar Ecomapa.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun buildJson(): JSONObject {
        val root = JSONObject()

        // Paciente
        val paciente = JSONObject()
        paciente.put("nome", findEditTextText("ecomapa_paciente_nome"))
        root.put("paciente", paciente)

        // Sistemas
        val sistemasArr = JSONArray()
        for (i in 1..sistemasList.size) {
            val o = JSONObject()
            o.put("nome", findEditTextText("sistema_${i}_nome"))
            o.put("conexao", findSpinnerText("sistema_${i}_conexao"))
            o.put("observacoes", findEditTextText("sistema_${i}_obs"))
            sistemasArr.put(o)
        }
        root.put("sistemas", sistemasArr)

        return root
    }

    // ---------- Funções utilitárias (Reutilizadas de FormActivity) ----------
    private fun sectionTitle(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            this.textSize = 18f
            setTextColor(Color.parseColor("#1976D2"))
            setPadding(0, 12, 0, 8)
        }
    }

    private fun editWithTag(hint: String, tag: String, inputType: Int = InputType.TYPE_CLASS_TEXT): LinearLayout {
        val l = LinearLayout(this); l.orientation = LinearLayout.VERTICAL
        val label = TextView(this).apply {
            text = hint
            setTextColor(Color.parseColor("#0D47A1"))
        }
        l.addView(label)
        val et = EditText(this)
        et.hint = hint
        et.tag = tag
        et.inputType = inputType
        estilizarCampo(et)
        l.addView(et)
        return l
    }

    private fun editLongWithTag(hint: String, tag: String): LinearLayout {
        val l = editWithTag(hint, tag)
        val et = l.findViewWithTag<EditText>(tag)
        et.minLines = 3
        return l
    }

    private fun spinnerWithTag(label: String, options: List<String>, tag: String): LinearLayout {
        val l = LinearLayout(this); l.orientation = LinearLayout.VERTICAL
        val tv = TextView(this).apply {
            text = label
            setTextColor(Color.parseColor("#0D47A1"))
        }
        l.addView(tv)
        val spinner = Spinner(this)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, options)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.tag = tag
        // spinner.background = ContextCompat.getDrawable(this, R.drawable.edittext_background) // Comentado para evitar erro se o drawable não existir
        spinner.setPadding(12, 12, 12, 12)
        l.addView(spinner)
        return l
    }

    private fun estilizarCampo(et: EditText) {
        // et.background = ContextCompat.getDrawable(this, R.drawable.edittext_background) // Comentado para evitar erro se o drawable não existir
        et.setPadding(24, 20, 24, 20)
        et.setTextColor(Color.BLACK)
        et.setHintTextColor(Color.GRAY)
    }

    private fun findEditText(tag: String): EditText? {
        return mainLayout.findViewWithTag(tag) as? EditText
    }

    private fun findEditTextText(tag: String): String {
        return findEditText(tag)?.text?.toString() ?: ""
    }

    private fun findSpinner(tag: String): Spinner? {
        return mainLayout.findViewWithTag(tag) as? Spinner
    }

    private fun findSpinnerText(tag: String): String {
        val sp = findSpinner(tag)
        return sp?.selectedItem?.toString() ?: ""
    }
}
