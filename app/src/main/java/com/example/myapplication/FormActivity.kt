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
import androidx.core.view.children
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions


class FormActivity : AppCompatActivity() {

    private lateinit var mainLayout: LinearLayout

    // containers dinâmicos
    private lateinit var patientSiblingsContainer: LinearLayout
    private lateinit var patientChildrenContainer: LinearLayout
    private lateinit var fatherUnclesContainer: LinearLayout
    private lateinit var motherUnclesContainer: LinearLayout

    // filename quando em edição
    private var editingFilename: String? = null

    // opções
    private val statusOptions = listOf("", "Vivo", "Falecido")
    private val relOptions = listOf("Forte", "Fraca", "Conflituosa", "Neutra")

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_form)
        mainLayout = findViewById(R.id.formContainer)

        patientSiblingsContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        patientChildrenContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        fatherUnclesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        motherUnclesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        buildForm()

        // checar edição
        editingFilename = intent.getStringExtra("filename")
        editingFilename?.let { loadFromFile(it) }

        // botão salvar (estilizado)
        val btnSalvar = Button(this).apply {
            text = "Salvar"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1976D2"))
            setOnClickListener { onSave() }
        }
        val lp = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        lp.setMargins(0, 30, 0, 30)
        mainLayout.addView(btnSalvar, lp)
    }

    // ---------- Monta o formulário (estrutura) ----------
    private fun buildForm() {
        // PACIENTE (apenas dados básicos)
        mainLayout.addView(sectionTitle("PARTE 1 — INFORMAÇÕES DO PACIENTE"))
        mainLayout.addView(editWithTag("Nome do Paciente:", "paciente_nome"))
        mainLayout.addView(editWithTag("Idade:", "paciente_idade", InputType.TYPE_CLASS_NUMBER))
        mainLayout.addView(spinnerWithTag("Sexo:", listOf("Masculino", "Feminino", "Outro"), "paciente_sexo"))

        // irmãos (quantidade gera blocos dinâmicos)
        mainLayout.addView(numberFieldWithCallback("Possui irmãos? Se sim, quantos?", "paciente_qtd_irmaos") { qtd ->
            generateSiblings(qtd)
        })
        mainLayout.addView(patientSiblingsContainer)

        // filhos
        mainLayout.addView(numberFieldWithCallback("Possui filhos? Se sim, quantos?", "paciente_qtd_filhos") { qtd ->
            generateChildren(qtd)
        })
        mainLayout.addView(patientChildrenContainer)

        mainLayout.addView(editLongWithTag("Alguma informação relevante sobre saúde pessoal?", "paciente_info_saude"))

        // PAIS
        mainLayout.addView(sectionTitle("\nPARTE 2 — INFORMAÇÕES DOS PAIS"))
        // Pai (sexo fixo e não editável)
        mainLayout.addView(sectionTitle("Pai"))
        mainLayout.addView(personBlockParent("pai"))           // usa tags pai_nome_1 etc
        mainLayout.addView(numberFieldWithCallback("Esse Pai possui irmãos? Se sim, quantos?", "pai_qtd_irmaos") { qtd ->
            generateFatherUncles(qtd)
        })
        mainLayout.addView(fatherUnclesContainer)

        // Mãe
        mainLayout.addView(sectionTitle("Mãe"))
        mainLayout.addView(personBlockParent("mae"))
        mainLayout.addView(numberFieldWithCallback("Essa Mãe possui irmãos? Se sim, quantos?", "mae_qtd_irmaos") { qtd ->
            generateMotherUncles(qtd)
        })
        mainLayout.addView(motherUnclesContainer)

        // AVÓS - sempre 4 blocos (2 paternos, 2 maternos), sexo fixo e não editável
        mainLayout.addView(sectionTitle("\nPARTE 3 — INFORMAÇÕES DOS AVÓS"))
        mainLayout.addView(personBlockAvo("avo_paterno", fixedSex = "Masculino", label = "Avô Paterno"))
        mainLayout.addView(personBlockAvo("avo_paterna", fixedSex = "Feminino", label = "Avó Paterna"))
        mainLayout.addView(personBlockAvo("avo_materno", fixedSex = "Masculino", label = "Avô Materno"))
        mainLayout.addView(personBlockAvo("avo_materna", fixedSex = "Feminino", label = "Avó Materna"))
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
        spinner.background = ContextCompat.getDrawable(this, R.drawable.edittext_background)
        // padding interno para spinner
        spinner.setPadding(12, 12, 12, 12)
        l.addView(spinner)
        return l
    }

    private fun numberFieldWithCallback(label: String, tag: String, callback: (Int) -> Unit): LinearLayout {
        val l = LinearLayout(this); l.orientation = LinearLayout.VERTICAL
        val lbl = TextView(this).apply { text = label; setTextColor(Color.parseColor("#0D47A1")) }
        l.addView(lbl)
        val et = EditText(this)
        et.hint = "Digite um número"
        et.inputType = InputType.TYPE_CLASS_NUMBER
        et.tag = tag
        estilizarCampo(et)
        // quando perder foco, dispara callback
        et.setOnFocusChangeListener { _, hasFocus ->
            if (!hasFocus) {
                val qtd = et.text.toString().toIntOrNull() ?: 0
                callback(qtd)
            }
        }
        // também no done do teclado
        et.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE || actionId == EditorInfo.IME_ACTION_NEXT || actionId == EditorInfo.IME_ACTION_GO) {
                val qtd = et.text.toString().toIntOrNull() ?: 0
                callback(qtd)
                true
            } else false
        }
        l.addView(et)
        return l
    }

    // ---------- Blocos de pessoas ----------

    // bloco para irmãos/filhos/tios (dinâmico)
    private fun personBlockDynamic(prefix: String, index: Int): LinearLayout {
        val base = "${prefix}_$index"
        val l = LinearLayout(this); l.orientation = LinearLayout.VERTICAL
        l.addView(TextView(this).apply { text = "" }) // separador opcional
        l.addView(editWithTag("Nome completo:", "${base}_nome"))
        l.addView(editWithTag("Idade:", "${base}_idade", InputType.TYPE_CLASS_NUMBER))
        l.addView(spinnerWithTag("Sexo:", listOf("", "Masculino", "Feminino", "Outro"), "${base}_sexo"))

        // status (vazio / Vivo / Falecido)
        val statusLayout = spinnerWithTag("Status atual (deixe em branco se desconhecido):", statusOptions, "${base}_status")
        l.addView(statusLayout)

        // containers para campos condicionais
        val livingContainer = LinearLayout(this); livingContainer.orientation = LinearLayout.VERTICAL; livingContainer.tag = "${base}_living_container"
        val deceasedContainer = LinearLayout(this); deceasedContainer.orientation = LinearLayout.VERTICAL; deceasedContainer.tag = "${base}_deceased_container"
        l.addView(livingContainer)
        l.addView(deceasedContainer)

        // configura listener do spinner de status
        val spStatus = statusLayout.findViewWithTag<Spinner>("${base}_status")
        spStatus?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val sel = spStatus.selectedItem?.toString() ?: ""
                livingContainer.removeAllViews()
                deceasedContainer.removeAllViews()
                if (sel == "Vivo") {
                    livingContainer.addView(spinnerWithTag("Como você classificaria seu relacionamento com ele?", relOptions, "${base}_rel"))
                    livingContainer.addView(editLongWithTag("Descreva brevemente como é seu relacionamento:", "${base}_rel_desc"))
                } else if (sel == "Falecido") {
                    deceasedContainer.addView(editLongWithTag("Motivo da morte:", "${base}_motivo_morte"))
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        l.addView(editLongWithTag("Alguma informação relevante sobre saúde?", "${base}_info_saude"))
        return l
    }

    // bloco para pai/mãe (sexo fixo e não editável)
    private fun personBlockParent(prefix: String): LinearLayout {
        val base = "${prefix}_1"
        val l = LinearLayout(this); l.orientation = LinearLayout.VERTICAL
        l.addView(editWithTag("Nome do ${if (prefix=="pai") "Pai" else "Mãe"}:", "${base}_nome"))
        l.addView(editWithTag("Idade:", "${base}_idade", InputType.TYPE_CLASS_NUMBER))
        // sexo fixo exibido como TextView (não editável)
        val sexo = if (prefix == "pai") "Masculino" else "Feminino"
        l.addView(TextView(this).apply { text = "Sexo: $sexo" ; tag = "${base}_sexo"; setTextColor(Color.DKGRAY) })
        // status
        val statusLayout = spinnerWithTag("Status atual (deixe em branco se desconhecido):", statusOptions, "${base}_status")
        l.addView(statusLayout)
        val livingContainer = LinearLayout(this); livingContainer.orientation = LinearLayout.VERTICAL; livingContainer.tag = "${base}_living_container"
        val deceasedContainer = LinearLayout(this); deceasedContainer.orientation = LinearLayout.VERTICAL; deceasedContainer.tag = "${base}_deceased_container"
        l.addView(livingContainer); l.addView(deceasedContainer)
        val spStatus = statusLayout.findViewWithTag<Spinner>("${base}_status")
        spStatus?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val sel = spStatus.selectedItem?.toString() ?: ""
                livingContainer.removeAllViews(); deceasedContainer.removeAllViews()
                if (sel == "Vivo") {
                    livingContainer.addView(spinnerWithTag("Como você classificaria seu relacionamento com ele?", relOptions, "${base}_rel"))
                    livingContainer.addView(editLongWithTag("Descreva brevemente como é seu relacionamento:", "${base}_rel_desc"))
                } else if (sel == "Falecido") {
                    deceasedContainer.addView(editLongWithTag("Motivo da morte:", "${base}_motivo_morte"))
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        l.addView(editLongWithTag("Alguma informação relevante sobre saúde?", "${base}_info_saude"))
        return l
    }

    // bloco para avós (sexo fixo e não editável, label custom)
    private fun personBlockAvo(prefix: String, fixedSex: String, label: String): LinearLayout {
        val base = prefix
        val l = LinearLayout(this); l.orientation = LinearLayout.VERTICAL
        l.addView(TextView(this).apply { text = label; setTextColor(Color.parseColor("#0D47A1")) })
        l.addView(editWithTag("Nome completo:", "${base}_nome"))
        l.addView(editWithTag("Idade:", "${base}_idade", InputType.TYPE_CLASS_NUMBER))
        l.addView(TextView(this).apply { text = "Sexo: $fixedSex"; tag = "${base}_sexo"; setTextColor(Color.DKGRAY) })
        // status + conditional
        val statusLayout = spinnerWithTag("Status atual (deixe em branco se desconhecido):", statusOptions, "${base}_status")
        l.addView(statusLayout)
        val livingContainer = LinearLayout(this); livingContainer.orientation = LinearLayout.VERTICAL; livingContainer.tag = "${base}_living_container"
        val deceasedContainer = LinearLayout(this); deceasedContainer.orientation = LinearLayout.VERTICAL; deceasedContainer.tag = "${base}_deceased_container"
        l.addView(livingContainer); l.addView(deceasedContainer)
        val spStatus = statusLayout.findViewWithTag<Spinner>("${base}_status")
        spStatus?.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                val sel = spStatus.selectedItem?.toString() ?: ""
                livingContainer.removeAllViews(); deceasedContainer.removeAllViews()
                if (sel == "Vivo") {
                    livingContainer.addView(spinnerWithTag("Como você classificaria seu relacionamento com ele?", relOptions, "${base}_rel"))
                    livingContainer.addView(editLongWithTag("Descreva brevemente como é seu relacionamento:", "${base}_rel_desc"))
                } else if (sel == "Falecido") {
                    deceasedContainer.addView(editLongWithTag("Motivo da morte:", "${base}_motivo_morte"))
                }
            }

            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }
        l.addView(editLongWithTag("Alguma informação relevante sobre saúde?", "${base}_info_saude"))
        return l
    }

    // ---------- Geradores de blocos dinâmicos (chamados pelos campos numéricos) ----------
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

    // ---------- Salvamento / construção do JSON ----------
    private fun onSave() {
        val json = buildJson()

        val usuario = FirebaseAuth.getInstance().currentUser
        if (usuario == null) {
            Toast.makeText(this, "Erro: usuário não autenticado.", Toast.LENGTH_SHORT).show()
            return
        }

        val pastaUsuario = File(filesDir, usuario.uid)
        if (!pastaUsuario.exists()) pastaUsuario.mkdirs()

        val db = FirebaseFirestore.getInstance()

        // Gerar filename novo ou usar o existente
        val filename = editingFilename ?: run {
            val nome = findEditText("paciente_nome")?.text?.toString()?.trim()?.ifEmpty { "sem_nome" } ?: "sem_nome"
            val safe = nome.replace(Regex("[^a-zA-Z0-9_]"), "_")
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
            "dados_${safe}_$ts.json"
        }

        // Salva localmente
        val file = File(pastaUsuario, filename)
        file.writeText(json.toString(4))

        // Salva/atualiza no Firestore
        val dados = hashMapOf(
            "filename" to filename,
            "conteudo" to json.toMap()
        )

        db.collection("usuarios")
            .document(usuario.uid)
            .collection("pacientes")
            .document(filename)
            .set(dados, SetOptions.merge()) // merge evita sobrescrever tudo
            .addOnSuccessListener {
                Toast.makeText(this, if (editingFilename != null) "Atualizado!" else "Salvo!", Toast.LENGTH_SHORT).show()
                finish() // volta pro MainActivity
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Erro ao salvar no Firestore: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }



    private fun saveToFirestore(filename: String, jsonObj: JSONObject) {
        val usuario = FirebaseAuth.getInstance().currentUser ?: return
        val db = FirebaseFirestore.getInstance()

        val mapa = jsonObj.toMap()  // converter JSON para Map

        db.collection("usuarios")
            .document(usuario.uid)
            .collection("pacientes")
            .document(filename)
            .set(mapa, SetOptions.merge())
            .addOnSuccessListener {
                Toast.makeText(this, "Sincronizado com a nuvem!", Toast.LENGTH_SHORT).show()
            }
            .addOnFailureListener { e ->
                Toast.makeText(this, "Falha ao sincronizar: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun JSONObject.toMap(): Map<String, Any> {
        val map = mutableMapOf<String, Any>()
        val keys = this.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = this.get(key)
            map[key] = when (value) {
                is JSONObject -> value.toMap()
                is org.json.JSONArray -> {
                    val list = mutableListOf<Any>()
                    for (i in 0 until value.length()) {
                        val item = value[i]
                        list.add(
                            when (item) {
                                is JSONObject -> item.toMap()
                                else -> item
                            }
                        )
                    }
                    list
                }
                else -> value
            }
        }
        return map
    }

    private fun buildJson(): JSONObject {
        val root = JSONObject()

        // paciente
        val paciente = JSONObject()
        paciente.put("nome", findEditTextText("paciente_nome"))
        paciente.put("idade", findEditTextText("paciente_idade"))
        paciente.put("sexo", findSpinnerText("paciente_sexo"))
        paciente.put("irmaos_qtd", findEditTextText("paciente_qtd_irmaos").toIntOrNull() ?: 0)
        paciente.put("filhos_qtd", findEditTextText("paciente_qtd_filhos").toIntOrNull() ?: 0)
        paciente.put("info_saude", findEditTextText("paciente_info_saude"))
        root.put("paciente", paciente)

        // irmãos
        val irmaosArr = JSONArray()
        val qtdIrm = paciente.optInt("irmaos_qtd", 0)
        for (i in 1..qtdIrm) irmaosArr.put(personToJson("irmao", i))
        root.put("irmaos", irmaosArr)

        // filhos
        val filhosArr = JSONArray()
        val qtdFil = paciente.optInt("filhos_qtd", 0)
        for (i in 1..qtdFil) filhosArr.put(personToJson("filho", i))
        root.put("filhos", filhosArr)

        // pais
        val paisArr = JSONArray()
        // pai
        val paiObj = jsonFromParent("pai")
        paisArr.put(paiObj)
        // mãe
        val maeObj = jsonFromParent("mae")
        paisArr.put(maeObj)
        root.put("pais", paisArr)

        // tios paternos & maternos
        val tiosP = JSONArray()
        val paiQtd = findEditTextText("pai_qtd_irmaos").toIntOrNull() ?: 0
        for (i in 1..paiQtd) tiosP.put(personToJson("tioP", i))
        root.put("tiosPaternos", tiosP)

        val tiosM = JSONArray()
        val maeQtd = findEditTextText("mae_qtd_irmaos").toIntOrNull() ?: 0
        for (i in 1..maeQtd) tiosM.put(personToJson("tioM", i))
        root.put("tiosMaternos", tiosM)

        // avós
        val avosArr = JSONArray()
        val avosPrefixes = listOf("avo_paterno", "avo_paterna", "avo_materno", "avo_materna")
        for (p in avosPrefixes) {
            val o = JSONObject()
            o.put("tipo", p)
            o.put("nome", findEditTextText("${p}_nome"))
            o.put("idade", findEditTextText("${p}_idade"))
            o.put("sexo", findTextViewText("${p}_sexo")) // fixo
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

    // transforma um bloco dinâmico em JSONObject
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
        o.put("sexo", findTextViewText("${base}_sexo")) // fixo
        o.put("status", findSpinnerText("${base}_status"))
        o.put("relacionamento", findSpinnerText("${base}_rel"))
        o.put("descricao", findEditTextText("${base}_rel_desc"))
        o.put("motivo_morte", findEditTextText("${base}_motivo_morte"))
        o.put("info_saude", findEditTextText("${base}_info_saude"))
        o.put("irmaos_qtd", findEditTextText("pai_qtd_irmaos").toIntOrNull() ?: 0)
        return o
    }

    // ---------- Funções utilitárias para buscar widgets por tag e texto ----------

    private fun estilizarCampo(et: EditText) {
        et.background = ContextCompat.getDrawable(this, R.drawable.edittext_background)
        et.setPadding(24, 20, 24, 20)
        et.setTextColor(Color.BLACK)
        et.setHintTextColor(Color.GRAY)
    }

    private fun findEditText(tag: String): EditText? {
        return mainLayout.findViewWithTag(tag) as? EditText ?: findViewRecursive(mainLayout, tag) as? EditText
    }

    private fun findEditTextText(tag: String): String {
        return findEditText(tag)?.text?.toString() ?: ""
    }

    private fun findSpinner(tag: String): Spinner? {
        return mainLayout.findViewWithTag(tag) as? Spinner ?: findViewRecursive(mainLayout, tag) as? Spinner
    }

    private fun findSpinnerText(tag: String): String {
        val sp = findSpinner(tag)
        return sp?.selectedItem?.toString() ?: ""
    }

    private fun findTextViewText(tag: String): String {
        val v = mainLayout.findViewWithTag<View>(tag) ?: findViewRecursive(mainLayout, tag)
        return if (v is TextView) v.text.toString() else ""
    }

    private fun findViewRecursive(parent: ViewGroup, tag: String): View? {
        for (i in 0 until parent.childCount) {
            val c = parent.getChildAt(i)
            if (c.tag == tag) return c
            if (c is ViewGroup) {
                val r = findViewRecursive(c, tag)
                if (r != null) return r
            }
        }
        return null
    }

    // ---------- Carregar JSON e reconstruir dinamicamente ----------
    // Cole esta única função dentro da class FormActivity (apenas 1 vez)
    private fun loadFromFile(filename: String) {
        val usuario = FirebaseAuth.getInstance().currentUser
        if (usuario == null) {
            Toast.makeText(this, "Erro: usuário não autenticado.", Toast.LENGTH_SHORT).show()
            return
        }

        val pastaUsuario = File(filesDir, usuario.uid)
        if (!pastaUsuario.exists()) {
            Toast.makeText(this, "Pasta do usuário não encontrada.", Toast.LENGTH_LONG).show()
            return
        }

        val file = File(pastaUsuario, filename)
        if (!file.exists()) {
            Toast.makeText(this, "Arquivo não encontrado: $filename", Toast.LENGTH_LONG).show()
            return
        }

        val content = file.readText()
        val root = JSONObject(content)

        // --- preencher campos do paciente ---
        val paciente = root.optJSONObject("paciente") ?: JSONObject()
        findEditText("paciente_nome")?.setText(paciente.optString("nome", ""))
        findEditText("paciente_idade")?.setText(paciente.optString("idade", ""))
        setSpinnerByValue(findSpinner("paciente_sexo"), paciente.optString("sexo", ""))
        findEditText("paciente_qtd_irmaos")?.setText(paciente.optInt("irmaos_qtd", 0).toString())
        findEditText("paciente_qtd_filhos")?.setText(paciente.optInt("filhos_qtd", 0).toString())
        findEditText("paciente_info_saude")?.setText(paciente.optString("info_saude", ""))

        // --- irmãos ---
        val irmaosArr = root.optJSONArray("irmaos") ?: JSONArray()
        generateSiblings(irmaosArr.length())
        for (i in 0 until irmaosArr.length()) {
            val obj = irmaosArr.getJSONObject(i)
            val idx = i + 1
            findEditText("irmao_${idx}_nome")?.setText(obj.optString("nome", ""))
            findEditText("irmao_${idx}_idade")?.setText(obj.optString("idade", ""))
            setSpinnerByValue(findSpinner("irmao_${idx}_sexo"), obj.optString("sexo", ""))
            setSpinnerByValue(findSpinner("irmao_${idx}_status"), obj.optString("status", ""))
            findEditText("irmao_${idx}_rel_desc")?.setText(obj.optString("descricao", ""))
            setSpinnerByValue(findSpinner("irmao_${idx}_rel"), obj.optString("relacionamento", ""))
            findEditText("irmao_${idx}_motivo_morte")?.setText(obj.optString("motivo_morte", ""))
            findEditText("irmao_${idx}_info_saude")?.setText(obj.optString("info_saude", ""))
        }

        // --- filhos ---
        val filhosArr = root.optJSONArray("filhos") ?: JSONArray()
        generateChildren(filhosArr.length())
        for (i in 0 until filhosArr.length()) {
            val obj = filhosArr.getJSONObject(i)
            val idx = i + 1
            findEditText("filho_${idx}_nome")?.setText(obj.optString("nome", ""))
            findEditText("filho_${idx}_idade")?.setText(obj.optString("idade", ""))
            setSpinnerByValue(findSpinner("filho_${idx}_sexo"), obj.optString("sexo", ""))
            setSpinnerByValue(findSpinner("filho_${idx}_status"), obj.optString("status", ""))
            findEditText("filho_${idx}_rel_desc")?.setText(obj.optString("descricao", ""))
            setSpinnerByValue(findSpinner("filho_${idx}_rel"), obj.optString("relacionamento", ""))
            findEditText("filho_${idx}_motivo_morte")?.setText(obj.optString("motivo_morte", ""))
            findEditText("filho_${idx}_info_saude")?.setText(obj.optString("info_saude", ""))
        }

        // --- pais ---
        val paisArr = root.optJSONArray("pais") ?: JSONArray()
        if (paisArr.length() >= 1) {
            val p = paisArr.getJSONObject(0)
            findEditText("pai_1_nome")?.setText(p.optString("nome", ""))
            findEditText("pai_1_idade")?.setText(p.optString("idade", ""))
            setSpinnerByValue(findSpinner("pai_1_status"), p.optString("status", ""))
            findEditText("pai_1_rel_desc")?.setText(p.optString("descricao", ""))
            setSpinnerByValue(findSpinner("pai_1_rel"), p.optString("relacionamento", ""))
            findEditText("pai_1_motivo_morte")?.setText(p.optString("motivo_morte", ""))
            findEditText("pai_1_info_saude")?.setText(p.optString("info_saude", ""))
            findEditText("pai_qtd_irmaos")?.setText(p.optInt("irmaos_qtd", 0).toString())
        }
        if (paisArr.length() >= 2) {
            val m = paisArr.getJSONObject(1)
            findEditText("mae_1_nome")?.setText(m.optString("nome", ""))
            findEditText("mae_1_idade")?.setText(m.optString("idade", ""))
            setSpinnerByValue(findSpinner("mae_1_status"), m.optString("status", ""))
            findEditText("mae_1_rel_desc")?.setText(m.optString("descricao", ""))
            setSpinnerByValue(findSpinner("mae_1_rel"), m.optString("relacionamento", ""))
            findEditText("mae_1_motivo_morte")?.setText(m.optString("motivo_morte", ""))
            findEditText("mae_1_info_saude")?.setText(m.optString("info_saude", ""))
            findEditText("mae_qtd_irmaos")?.setText(m.optInt("irmaos_qtd", 0).toString())
        }

        // --- tios paternos ---
        val tiosPArr = root.optJSONArray("tiosPaternos") ?: JSONArray()
        generateFatherUncles(tiosPArr.length())
        for (i in 0 until tiosPArr.length()) {
            val obj = tiosPArr.getJSONObject(i)
            val idx = i + 1
            findEditText("tioP_${idx}_nome")?.setText(obj.optString("nome", ""))
            findEditText("tioP_${idx}_idade")?.setText(obj.optString("idade", ""))
            setSpinnerByValue(findSpinner("tioP_${idx}_sexo"), obj.optString("sexo", ""))
            setSpinnerByValue(findSpinner("tioP_${idx}_status"), obj.optString("status", ""))
            findEditText("tioP_${idx}_rel_desc")?.setText(obj.optString("descricao", ""))
            setSpinnerByValue(findSpinner("tioP_${idx}_rel"), obj.optString("relacionamento", ""))
            findEditText("tioP_${idx}_motivo_morte")?.setText(obj.optString("motivo_morte", ""))
        }

        // --- tios maternos ---
        val tiosMArr = root.optJSONArray("tiosMaternos") ?: JSONArray()
        generateMotherUncles(tiosMArr.length())
        for (i in 0 until tiosMArr.length()) {
            val obj = tiosMArr.getJSONObject(i)
            val idx = i + 1
            findEditText("tioM_${idx}_nome")?.setText(obj.optString("nome", ""))
            findEditText("tioM_${idx}_idade")?.setText(obj.optString("idade", ""))
            setSpinnerByValue(findSpinner("tioM_${idx}_sexo"), obj.optString("sexo", ""))
            setSpinnerByValue(findSpinner("tioM_${idx}_status"), obj.optString("status", ""))
            findEditText("tioM_${idx}_rel_desc")?.setText(obj.optString("descricao", ""))
            setSpinnerByValue(findSpinner("tioM_${idx}_rel"), obj.optString("relacionamento", ""))
            findEditText("tioM_${idx}_motivo_morte")?.setText(obj.optString("motivo_morte", ""))
        }

        // --- avós ---
        val avosArr = root.optJSONArray("avos") ?: JSONArray()
        val avosPrefixes = listOf("avo_paterno", "avo_paterna", "avo_materno", "avo_materna")
        for (i in 0 until avosArr.length()) {
            val obj = avosArr.getJSONObject(i)
            val pfx = avosPrefixes.getOrNull(i) ?: continue
            findEditText("${pfx}_nome")?.setText(obj.optString("nome", ""))
            findEditText("${pfx}_idade")?.setText(obj.optString("idade", ""))
            setSpinnerByValue(findSpinner("${pfx}_status"), obj.optString("status", ""))
            findEditText("${pfx}_rel_desc")?.setText(obj.optString("descricao", ""))
            setSpinnerByValue(findSpinner("${pfx}_rel"), obj.optString("relacionamento", ""))
            findEditText("${pfx}_motivo_morte")?.setText(obj.optString("motivo_morte", ""))
            findEditText("${pfx}_info_saude")?.setText(obj.optString("info_saude", ""))
        }
    }


    // ---------- utilitários para setar spinner por valor ----------
    private fun setSpinnerByValue(spinner: Spinner?, value: String) {
        if (spinner == null) return
        val adapter = spinner.adapter ?: return
        for (i in 0 until adapter.count) {
            if ((adapter.getItem(i) as? String) == value) {
                spinner.setSelection(i)
                return
            }
        }
    }
}