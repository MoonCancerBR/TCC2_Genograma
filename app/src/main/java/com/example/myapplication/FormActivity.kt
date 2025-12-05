package com.example.myapplication

import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.myapplication.DataRepository
import com.example.myapplication.Genograma
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class FormActivity : AppCompatActivity() {

    private lateinit var mainLayout: LinearLayout

    // containers dinâmicos
    private lateinit var patientSiblingsContainer: LinearLayout
    private lateinit var patientChildrenContainer: LinearLayout
    private lateinit var fatherUnclesContainer: LinearLayout
    private lateinit var motherUnclesContainer: LinearLayout

    // filename quando em edição
    private var editingFilename: String? = null
    private var isEditing: Boolean = false

    // opções
    private val statusOptions = listOf("", "Vivo", "Falecido")
    private val relOptions = listOf("Forte", "Fraca", "Conflituosa", "Neutra")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(com.example.myapplication.R.layout.activity_form)
        mainLayout = findViewById(R.id.formContainer)

        patientSiblingsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        patientChildrenContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fatherUnclesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        motherUnclesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        buildForm()

        // Checa se está em modo de edição
        if (intent.hasExtra("itemId")) {
            isEditing = true
            editingFilename = intent.getStringExtra("itemId")
            loadFromPatientData()
        }

        // Preenche os dados básicos do paciente (correção da redundância)
        if (intent.hasExtra("pacienteId")) {
            val pacienteId = intent.getStringExtra("pacienteId")!!
            lifecycleScope.launch {
                val repository = DataRepository(this@FormActivity)
                val paciente = repository.getPaciente(pacienteId)

                if (paciente != null) {
                    // Preenche os campos do paciente
                    findEditText("paciente_nome")?.setText(paciente.nome)
                    findEditText("paciente_idade")?.setText(paciente.idade.toString())
                    setSpinnerByValue(findSpinner("paciente_sexo"), paciente.sexo)
                    findEditText("paciente_info_saude")?.setText(paciente.infoSaude)

                    // Torna os campos somente leitura para evitar alteração no formulário do genograma
                    findEditText("paciente_nome")?.isEnabled = false
                    findEditText("paciente_idade")?.isEnabled = false
                    findSpinner("paciente_sexo")?.isEnabled = false
                    findEditText("paciente_info_saude")?.isEnabled = false
                }
            }
        }

        // botão salvar (estilizado)
        val btnSalvar = Button(this).apply {
            text = "Salvar Genograma"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1976D2"))
            setOnClickListener { onSave() }
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(16, 32, 16, 32)
        mainLayout.addView(btnSalvar, lp)
    }

    private fun loadFromPatientData() {
        val pacienteId = intent.getStringExtra("pacienteId")
        val itemId = intent.getStringExtra("itemId")
        if (pacienteId == null || itemId == null) {
            Toast.makeText(this, "Erro: IDs não fornecidos para edição.", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            val repository = DataRepository(this@FormActivity)
            val paciente = repository.getPaciente(pacienteId)
            val genograma = paciente?.genogramas?.find { it.id == itemId }

            if (genograma != null) {
                val json = JSONObject(genograma.jsonConteudo)
                populateForm(json)
            } else {
                Toast.makeText(this@FormActivity, "Genograma não encontrado para edição.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    // ---------- Monta o formulário (estrutura) ----------
    private fun buildForm() {
        mainLayout.addView(sectionTitle("PARTE 1 — INFORMAÇÕES DO PACIENTE"))
        mainLayout.addView(editWithTag("Nome do Paciente:", "paciente_nome"))
        mainLayout.addView(editWithTag("Idade:", "paciente_idade", InputType.TYPE_CLASS_NUMBER))
        mainLayout.addView(spinnerWithTag("Sexo:", listOf("Masculino", "Feminino", "Outro"), "paciente_sexo"))
        mainLayout.addView(numberFieldWithCallback("Possui irmãos? Se sim, quantos?", "paciente_qtd_irmaos", ::generateSiblings))
        mainLayout.addView(patientSiblingsContainer)
        mainLayout.addView(numberFieldWithCallback("Possui filhos? Se sim, quantos?", "paciente_qtd_filhos", ::generateChildren))
        mainLayout.addView(patientChildrenContainer)
        mainLayout.addView(editLongWithTag("Alguma informação relevante sobre saúde pessoal?", "paciente_info_saude"))

        mainLayout.addView(sectionTitle("\nPARTE 2 — INFORMAÇÕES DOS PAIS"))
        mainLayout.addView(sectionTitle("Pai"))
        mainLayout.addView(personBlockParent("pai"))
        mainLayout.addView(numberFieldWithCallback("Esse Pai possui irmãos? Se sim, quantos?", "pai_qtd_irmaos", ::generateFatherUncles))
        mainLayout.addView(fatherUnclesContainer)

        mainLayout.addView(sectionTitle("Mãe"))
        mainLayout.addView(personBlockParent("mae"))
        mainLayout.addView(numberFieldWithCallback("Essa Mãe possui irmãos? Se sim, quantos?", "mae_qtd_irmaos", ::generateMotherUncles))
        mainLayout.addView(motherUnclesContainer)

        mainLayout.addView(sectionTitle("\nPARTE 3 — INFORMAÇÕES DOS AVÓS"))
        mainLayout.addView(personBlockAvo("avo_paterno", fixedSex = "Masculino", label = "Avô Paterno"))
        mainLayout.addView(personBlockAvo("avo_paterna", fixedSex = "Feminino", label = "Avó Paterna"))
        mainLayout.addView(personBlockAvo("avo_materno", fixedSex = "Masculino", label = "Avô Materno"))
        mainLayout.addView(personBlockAvo("avo_materna", fixedSex = "Feminino", label = "Avó Materna"))
    }

    // ---------- Salvamento / construção do JSON ----------
    private fun onSave() {
        val rootJson = buildJson()
        val pacienteId = intent.getStringExtra("pacienteId")

        if (pacienteId == null) {
            Toast.makeText(this, "Erro: ID do paciente não fornecido.", Toast.LENGTH_LONG).show()
            return
        }

        lifecycleScope.launch {
            val repository = DataRepository(this@FormActivity)
            val paciente = repository.getPaciente(pacienteId)

            if (paciente != null) {
                val genogramaId = if (isEditing) editingFilename!! else UUID.randomUUID().toString()

                val genograma = Genograma(
                    id = genogramaId,
                    dataCriacao = System.currentTimeMillis(),
                    jsonConteudo = rootJson.toString()
                )

                val existingIndex = paciente.genogramas.indexOfFirst { it.id == genograma.id }
                if (existingIndex != -1) {
                    paciente.genogramas[existingIndex] = genograma // Edição
                } else {
                    paciente.genogramas.add(genograma) // Novo
                }

                val updatedPaciente = repository.savePaciente(paciente)

                if (updatedPaciente != null) {
                    Toast.makeText(this@FormActivity, "Genograma salvo com sucesso!", Toast.LENGTH_LONG).show()
                    finish() // Volta para a PatientDetailActivity
                } else {
                    Toast.makeText(this@FormActivity, "Erro ao salvar Genograma no servidor.", Toast.LENGTH_LONG).show()
                }
            } else {
                Toast.makeText(this@FormActivity, "Erro: Paciente não encontrado.", Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun buildJson(): JSONObject {
        val root = JSONObject()
        val paciente = JSONObject()
        paciente.put("nome", findEditTextText("paciente_nome"))
        paciente.put("idade", findEditTextText("paciente_idade"))
        paciente.put("sexo", findSpinnerText("paciente_sexo"))
        paciente.put("irmaos_qtd", findEditTextText("paciente_qtd_irmaos").toIntOrNull() ?: 0)
        paciente.put("filhos_qtd", findEditTextText("paciente_qtd_filhos").toIntOrNull() ?: 0)
        paciente.put("info_saude", findEditTextText("paciente_info_saude"))
        root.put("paciente", paciente)

        val irmaosArr = JSONArray()
        for (i in 1..(paciente.optInt("irmaos_qtd", 0))) irmaosArr.put(personToJson("irmao", i))
        root.put("irmaos", irmaosArr)

        val filhosArr = JSONArray()
        for (i in 1..(paciente.optInt("filhos_qtd", 0))) filhosArr.put(personToJson("filho", i))
        root.put("filhos", filhosArr)

        val paisArr = JSONArray()
        paisArr.put(jsonFromParent("pai"))
        paisArr.put(jsonFromParent("mae"))
        root.put("pais", paisArr)

        val tiosP = JSONArray()
        val paiQtd = findEditTextText("pai_qtd_irmaos").toIntOrNull() ?: 0
        for (i in 1..paiQtd) tiosP.put(personToJson("tioP", i))
        root.put("tiosPaternos", tiosP)

        val tiosM = JSONArray()
        val maeQtd = findEditTextText("mae_qtd_irmaos").toIntOrNull() ?: 0
        for (i in 1..maeQtd) tiosM.put(personToJson("tioM", i))
        root.put("tiosMaternos", tiosM)

        val avosArr = JSONArray()
        val avosPrefixes = listOf("avo_paterno", "avo_paterna", "avo_materno", "avo_materna")
        for (p in avosPrefixes) {
            val o = JSONObject()
            o.put("tipo", p)
            o.put("nome", findEditTextText("${p}_nome"))
            o.put("idade", findEditTextText("${p}_idade"))
            o.put("sexo", findTextViewText("${p}_sexo"))
            o.put("status", findSpinnerText("${p}_status"))
            o.put("relacionamento", findSpinnerText("${p}_rel"))
            o.put("descricao", findEditTextText("${p}_rel_desc"))
            o.put("motivo_morte", findEditTextText("${p}_motivo_morte"))
            o.put("info_saude", findEditTextText("${p}_info_saude"))
            avosArr.put(o)
        }
        root.put("avos", avosArr)

        return root
    }

    private fun personToJson(prefix: String, index: Int): JSONObject {
        val base = "${prefix}_$index"
        val o = JSONObject()
        o.put("nome", findEditTextText("${base}_nome"))
        o.put("idade", findEditTextText("${base}_idade"))
        o.put("sexo", findSpinnerText("${base}_sexo"))
        o.put("status", findSpinnerText("${base}_status"))
        o.put("relacionamento", findSpinnerText("${base}_rel"))
        o.put("descricao", findEditTextText("${base}_rel_desc"))
        o.put("motivo_morte", findEditTextText("${base}_motivo_morte"))
        o.put("info_saude", findEditTextText("${base}_info_saude"))
        return o
    }

    private fun jsonFromParent(prefix: String): JSONObject {
        val base = "${prefix}_1"
        val o = JSONObject()
        o.put("tipo", if (prefix == "pai") "Pai" else "Mãe")
        o.put("nome", findEditTextText("${base}_nome"))
        o.put("idade", findEditTextText("${base}_idade"))
        o.put("sexo", findTextViewText("${base}_sexo"))
        o.put("status", findSpinnerText("${base}_status"))
        o.put("relacionamento", findSpinnerText("${base}_rel"))
        o.put("descricao", findEditTextText("${base}_rel_desc"))
        o.put("motivo_morte", findEditTextText("${base}_motivo_morte"))
        o.put("info_saude", findEditTextText("${base}_info_saude"))
        o.put("irmaos_qtd", findEditTextText("${prefix}_qtd_irmaos").toIntOrNull() ?: 0)
        return o
    }

    // ---------- Geradores de blocos dinâmicos ----------
    private fun generateSiblings(qtd: Int) {
        patientSiblingsContainer.removeAllViews()
        for (i in 1..qtd) {
            patientSiblingsContainer.addView(sectionTitle("Irmão $i"))
            patientSiblingsContainer.addView(personBlockDynamic("irmao", i))
        }
    }

    private fun generateChildren(qtd: Int) {
        patientChildrenContainer.removeAllViews()
        for (i in 1..qtd) {
            patientChildrenContainer.addView(sectionTitle("Filho $i"))
            patientChildrenContainer.addView(personBlockDynamic("filho", i))
        }
    }

    private fun generateFatherUncles(qtd: Int) {
        fatherUnclesContainer.removeAllViews()
        for (i in 1..qtd) {
            fatherUnclesContainer.addView(sectionTitle("Tio Paterno $i"))
            fatherUnclesContainer.addView(personBlockDynamic("tioP", i))
        }
    }

    private fun generateMotherUncles(qtd: Int) {
        motherUnclesContainer.removeAllViews()
        for (i in 1..qtd) {
            motherUnclesContainer.addView(sectionTitle("Tio Materno $i"))
            motherUnclesContainer.addView(personBlockDynamic("tioM", i))
        }
    }

    // ---------- Helpers de UI (componentes reutilizáveis) ----------
    private fun sectionTitle(text: String): TextView {
        return TextView(this).apply {
            this.text = text
            this.textSize = 18f
            setTextColor(Color.parseColor("#1976D2"))
            setPadding(0, 12, 0, 8)
        }
    }

    private fun editWithTag(hint: String, tag: String, inputType: Int = InputType.TYPE_CLASS_TEXT): LinearLayout {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 8, 0, 8) }
        val label = TextView(this).apply { text = hint; setTextColor(Color.parseColor("#0D47A1")) }
        l.addView(label)
        val et = EditText(this).apply {
            this.hint = hint
            this.tag = tag
            this.inputType = inputType
        }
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
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 8, 0, 8) }
        val tv = TextView(this).apply { text = label; setTextColor(Color.parseColor("#0D47A1")) }
        l.addView(tv)
        val spinner = Spinner(this).apply {
            val adapter = ArrayAdapter(this@FormActivity, android.R.layout.simple_spinner_item, options)
            adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
            this.adapter = adapter
            this.tag = tag
            this.background = ContextCompat.getDrawable(this@FormActivity, com.example.myapplication.R.drawable.edittext_background)
            setPadding(12, 12, 12, 12)
        }
        l.addView(spinner)
        return l
    }

    private fun numberFieldWithCallback(label: String, tag: String, callback: (Int) -> Unit): LinearLayout {
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 8, 0, 8) }
        val lbl = TextView(this).apply { text = label; setTextColor(Color.parseColor("#0D47A1")) }
        l.addView(lbl)
        val et = EditText(this).apply {
            hint = "Digite um número"
            inputType = InputType.TYPE_CLASS_NUMBER
            this.tag = tag
        }
        estilizarCampo(et)
        et.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                val qtd = et.text.toString().toIntOrNull() ?: 0
                callback(qtd)
                true
            } else false
        }
        l.addView(et)
        return l
    }

    private fun personBlockDynamic(prefix: String, index: Int): LinearLayout {
        val base = "${prefix}_$index"
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 16, 16, 16); background = ContextCompat.getDrawable(this@FormActivity, com.example.myapplication.R.drawable.edittext_background) }
        l.addView(editWithTag("Nome completo:", "${base}_nome"))
        l.addView(editWithTag("Idade:", "${base}_idade", InputType.TYPE_CLASS_NUMBER))
        l.addView(spinnerWithTag("Sexo:", listOf("", "Masculino", "Feminino", "Outro"), "${base}_sexo"))
        val statusLayout = spinnerWithTag("Status atual:", statusOptions, "${base}_status")
        l.addView(statusLayout)
        val livingContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "${base}_living_container" }
        val deceasedContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "${base}_deceased_container" }
        l.addView(livingContainer)
        l.addView(deceasedContainer)
        val spStatus = statusLayout.findViewWithTag<Spinner>("${base}_status")
        spStatus?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val sel = spStatus.selectedItem?.toString() ?: ""
                livingContainer.removeAllViews()
                deceasedContainer.removeAllViews()
                if (sel == "Vivo") {
                    livingContainer.addView(spinnerWithTag("Relacionamento:", relOptions, "${base}_rel"))
                    livingContainer.addView(editLongWithTag("Descrição do relacionamento:", "${base}_rel_desc"))
                } else if (sel == "Falecido") {
                    deceasedContainer.addView(editLongWithTag("Motivo da morte:", "${base}_motivo_morte"))
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        l.addView(editLongWithTag("Informações de saúde:", "${base}_info_saude"))
        return l
    }

    private fun personBlockParent(prefix: String): LinearLayout {
        val base = "${prefix}_1"
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 16, 16, 16); background = ContextCompat.getDrawable(this@FormActivity, com.example.myapplication.R.drawable.edittext_background) }
        val fixedSex = if (prefix == "pai") "Masculino" else "Feminino"
        l.addView(editWithTag("Nome:", "${base}_nome"))
        l.addView(editWithTag("Idade:", "${base}_idade", InputType.TYPE_CLASS_NUMBER))
        l.addView(TextView(this).apply { text = "Sexo: $fixedSex"; tag = "${base}_sexo"; textSize = 16f; setPadding(8,8,8,8) })
        val statusLayout = spinnerWithTag("Status atual:", statusOptions, "${base}_status")
        l.addView(statusLayout)
        val livingContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "${base}_living_container" }
        val deceasedContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "${base}_deceased_container" }
        l.addView(livingContainer)
        l.addView(deceasedContainer)
        val spStatus = statusLayout.findViewWithTag<Spinner>("${base}_status")
        spStatus?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val sel = spStatus.selectedItem?.toString() ?: ""
                livingContainer.removeAllViews()
                deceasedContainer.removeAllViews()
                if (sel == "Vivo") {
                    livingContainer.addView(spinnerWithTag("Relacionamento com o paciente:", relOptions, "${base}_rel"))
                    livingContainer.addView(editLongWithTag("Descrição do relacionamento:", "${base}_rel_desc"))
                } else if (sel == "Falecido") {
                    deceasedContainer.addView(editLongWithTag("Motivo da morte:", "${base}_motivo_morte"))
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        l.addView(editLongWithTag("Informações de saúde:", "${base}_info_saude"))
        return l
    }

    private fun personBlockAvo(prefix: String, fixedSex: String, label: String): LinearLayout {
        val base = prefix
        val l = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(16, 16, 16, 16); background = ContextCompat.getDrawable(this@FormActivity, com.example.myapplication.R.drawable.edittext_background) }
        l.addView(TextView(this).apply { text = label; textSize = 18f; setTextColor(Color.parseColor("#0D47A1")) })
        l.addView(editWithTag("Nome:", "${base}_nome"))
        l.addView(editWithTag("Idade:", "${base}_idade", InputType.TYPE_CLASS_NUMBER))
        l.addView(TextView(this).apply { text = "Sexo: $fixedSex"; tag = "${base}_sexo"; textSize = 16f; setPadding(8,8,8,8) })
        val statusLayout = spinnerWithTag("Status atual:", statusOptions, "${base}_status")
        l.addView(statusLayout)
        val livingContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "${base}_living_container" }
        val deceasedContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; tag = "${base}_deceased_container" }
        l.addView(livingContainer)
        l.addView(deceasedContainer)
        val spStatus = statusLayout.findViewWithTag<Spinner>("${base}_status")
        spStatus?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val sel = spStatus.selectedItem?.toString() ?: ""
                livingContainer.removeAllViews()
                deceasedContainer.removeAllViews()
                if (sel == "Vivo") {
                    livingContainer.addView(spinnerWithTag("Relacionamento com o paciente:", relOptions, "${base}_rel"))
                    livingContainer.addView(editLongWithTag("Descrição do relacionamento:", "${base}_rel_desc"))
                } else if (sel == "Falecido") {
                    deceasedContainer.addView(editLongWithTag("Motivo da morte:", "${base}_motivo_morte"))
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        l.addView(editLongWithTag("Informações de saúde:", "${base}_info_saude"))
        return l
    }

    // ---------- Funções utilitárias para buscar widgets e popular o form ----------
    private fun estilizarCampo(et: EditText) {
        et.background = ContextCompat.getDrawable(this, com.example.myapplication.R.drawable.edittext_background)
        et.setPadding(24, 20, 24, 20)
    }

    private fun findEditText(tag: String): EditText? = findViewRecursive(mainLayout, tag) as? EditText
    private fun findSpinner(tag: String): Spinner? = findViewRecursive(mainLayout, tag) as? Spinner
    private fun findEditTextText(tag: String): String = findEditText(tag)?.text?.toString() ?: ""
    private fun findSpinnerText(tag: String): String = findSpinner(tag)?.selectedItem?.toString() ?: ""
    private fun findTextViewText(tag: String): String = (findViewRecursive(mainLayout, tag) as? TextView)?.text?.toString() ?: ""

    private fun findViewRecursive(parent: ViewGroup, tag: String): View? {
        var view: View? = parent.findViewWithTag(tag)
        if (view != null) return view
        for (i in 0 until parent.childCount) {
            val child = parent.getChildAt(i)
            if (child is ViewGroup) {
                view = findViewRecursive(child, tag)
                if (view != null) return view
            }
        }
        return null
    }

    private fun populateForm(root: JSONObject) {
        val paciente = root.optJSONObject("paciente") ?: JSONObject()
        findEditText("paciente_nome")?.setText(paciente.optString("nome", ""))
        findEditText("paciente_idade")?.setText(paciente.optString("idade", ""))
        setSpinnerByValue(findSpinner("paciente_sexo"), paciente.optString("sexo", ""))
        val qtdIrmaos = paciente.optInt("irmaos_qtd", 0)
        findEditText("paciente_qtd_irmaos")?.setText(if(qtdIrmaos > 0) qtdIrmaos.toString() else "")
        generateSiblings(qtdIrmaos)
        val qtdFilhos = paciente.optInt("filhos_qtd", 0)
        findEditText("paciente_qtd_filhos")?.setText(if(qtdFilhos > 0) qtdFilhos.toString() else "")
        generateChildren(qtdFilhos)
        findEditText("paciente_info_saude")?.setText(paciente.optString("info_saude", ""))

        val irmaosArr = root.optJSONArray("irmaos") ?: JSONArray()
        for (i in 0 until irmaosArr.length()) {
            populatePersonBlock(irmaosArr.getJSONObject(i), "irmao", i + 1)
        }

        val filhosArr = root.optJSONArray("filhos") ?: JSONArray()
        for (i in 0 until filhosArr.length()) {
            populatePersonBlock(filhosArr.getJSONObject(i), "filho", i + 1)
        }

        val paisArr = root.optJSONArray("pais") ?: JSONArray()
        if (paisArr.length() > 0) populateParentBlock(paisArr.getJSONObject(0), "pai")
        if (paisArr.length() > 1) populateParentBlock(paisArr.getJSONObject(1), "mae")

        val tiosPArr = root.optJSONArray("tiosPaternos") ?: JSONArray()
        findEditText("pai_qtd_irmaos")?.setText(if(tiosPArr.length() > 0) tiosPArr.length().toString() else "")
        generateFatherUncles(tiosPArr.length())
        for (i in 0 until tiosPArr.length()) {
            populatePersonBlock(tiosPArr.getJSONObject(i), "tioP", i + 1)
        }

        val tiosMArr = root.optJSONArray("tiosMaternos") ?: JSONArray()
        findEditText("mae_qtd_irmaos")?.setText(if(tiosMArr.length() > 0) tiosMArr.length().toString() else "")
        generateMotherUncles(tiosMArr.length())
        for (i in 0 until tiosMArr.length()) {
            populatePersonBlock(tiosMArr.getJSONObject(i), "tioM", i + 1)
        }

        val avosArr = root.optJSONArray("avos") ?: JSONArray()
        val avosPrefixes = listOf("avo_paterno", "avo_paterna", "avo_materno", "avo_materna")
        for (i in 0 until avosArr.length()) {
            val obj = avosArr.getJSONObject(i)
            val pfx = avosPrefixes.getOrNull(i) ?: continue
            populateAvoBlock(obj, pfx)
        }
    }

    private fun populatePersonBlock(obj: JSONObject, prefix: String, index: Int) {
        val base = "${prefix}_$index"
        findEditText("${base}_nome")?.setText(obj.optString("nome", ""))
        findEditText("${base}_idade")?.setText(obj.optString("idade", ""))
        setSpinnerByValue(findSpinner("${base}_sexo"), obj.optString("sexo", ""))
        val status = obj.optString("status", "")
        setSpinnerByValue(findSpinner("${base}_status"), status)
        if (status == "Vivo") {
            setSpinnerByValue(findSpinner("${base}_rel"), obj.optString("relacionamento", ""))
            findEditText("${base}_rel_desc")?.setText(obj.optString("descricao", ""))
        } else if (status == "Falecido") {
            findEditText("${base}_motivo_morte")?.setText(obj.optString("motivo_morte", ""))
        }
        findEditText("${base}_info_saude")?.setText(obj.optString("info_saude", ""))
    }

    private fun populateParentBlock(obj: JSONObject, prefix: String) {
        val base = "${prefix}_1"
        findEditText("${base}_nome")?.setText(obj.optString("nome", ""))
        findEditText("${base}_idade")?.setText(obj.optString("idade", ""))
        val status = obj.optString("status", "")
        setSpinnerByValue(findSpinner("${base}_status"), status)
        if (status == "Vivo") {
            setSpinnerByValue(findSpinner("${base}_rel"), obj.optString("relacionamento", ""))
            findEditText("${base}_rel_desc")?.setText(obj.optString("descricao", ""))
        } else if (status == "Falecido") {
            findEditText("${base}_motivo_morte")?.setText(obj.optString("motivo_morte", ""))
        }
        findEditText("${base}_info_saude")?.setText(obj.optString("info_saude", ""))
    }

    private fun populateAvoBlock(obj: JSONObject, prefix: String) {
        findEditText("${prefix}_nome")?.setText(obj.optString("nome", ""))
        findEditText("${prefix}_idade")?.setText(obj.optString("idade", ""))
        val status = obj.optString("status", "")
        setSpinnerByValue(findSpinner("${prefix}_status"), status)
        if (status == "Vivo") {
            setSpinnerByValue(findSpinner("${prefix}_rel"), obj.optString("relacionamento", ""))
            findEditText("${prefix}_rel_desc")?.setText(obj.optString("descricao", ""))
        } else if (status == "Falecido") {
            findEditText("${prefix}_motivo_morte")?.setText(obj.optString("motivo_morte", ""))
        }
        findEditText("${prefix}_info_saude")?.setText(obj.optString("info_saude", ""))
    }

    private fun setSpinnerByValue(spinner: Spinner?, value: String) {
        spinner?.let {
            val adapter = it.adapter
            for (i in 0 until adapter.count) {
                if (adapter.getItem(i).toString() == value) {
                    it.setSelection(i)
                    return
                }
            }
        }
    }
}

