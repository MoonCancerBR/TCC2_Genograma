package com.example.myapplication

import android.os.Bundle
import android.text.InputType
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.setPadding

class QuestionarioActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_questionario)

        container = findViewById(R.id.containerPerguntas)

        criarSecaoPaciente()
    }

    private fun criarSecaoPaciente() {
        adicionarTitulo("Parte 1: Informações do Paciente")

        adicionarCampoTexto("Nome do Paciente:")
        adicionarOpcaoUnica("Gênero do Paciente", listOf("Homem", "Mulher"))
        adicionarCampoComDoisInputs("Idade", "Data de Nascimento (dd/mm/aaaa)")
        adicionarCampoNumerico("Possui irmãos? Se sim, quantos?", ::gerarSecaoIrmaos)
        adicionarCampoNumerico("Possui filhos? Se sim, quantos?", ::gerarSecaoFilhos)
        adicionarCampoLongo("Alguma informação relevante sobre saúde pessoal?")
    }

    private fun gerarSecaoIrmaos(qtd: Int) {
        for (i in 1..qtd) {
            adicionarTitulo("Irmão $i")
            criarBlocoPessoa()
        }
    }

    private fun gerarSecaoFilhos(qtd: Int) {
        for (i in 1..qtd) {
            adicionarTitulo("Filho $i")
            criarBlocoPessoa()
        }
    }

    private fun criarBlocoPessoa() {
        adicionarCampoTexto("Nome completo:")
        adicionarCampoNumerico("Idade:")
        adicionarCampoTexto("Data de nascimento (dd/mm/aaaa):")
        adicionarOpcaoCondicional(
            "Ainda está vivo?",
            "Sim", "Não",
            aoSelecionarSim = {
                adicionarListaSuspensa("Como você classificaria seu relacionamento com ele?",
                    listOf("Fraca", "Forte", "Conflituosa", "Outro"))
                adicionarCampoLongo("Descreva brevemente seu relacionamento:")
            },
            aoSelecionarNao = {
                adicionarCampoNumerico("Ano da morte:")
                adicionarCampoLongo("Motivo da morte:")
            }
        )
        adicionarCampoLongo("Alguma informação relevante sobre a saúde dele?")
    }

    /* ---------- Funções utilitárias ---------- */

    private fun adicionarTitulo(titulo: String) {
        val txt = TextView(this)
        txt.text = "\n$titulo"
        txt.textSize = 18f
        txt.setPadding(8)
        container.addView(txt)
    }

    private fun adicionarCampoTexto(rotulo: String) {
        val label = TextView(this)
        label.text = rotulo
        val input = EditText(this)
        input.hint = rotulo
        container.addView(label)
        container.addView(input)
    }

    private fun adicionarCampoLongo(rotulo: String) {
        val label = TextView(this)
        label.text = rotulo
        val input = EditText(this)
        input.hint = rotulo
        input.minLines = 3
        input.maxLines = 5
        container.addView(label)
        container.addView(input)
    }

    private fun adicionarCampoNumerico(rotulo: String, aoPreencher: ((Int) -> Unit)? = null) {
        val label = TextView(this)
        label.text = rotulo
        val input = EditText(this)
        input.inputType = InputType.TYPE_CLASS_NUMBER
        input.hint = "Digite um número"
        container.addView(label)
        container.addView(input)

        aoPreencher?.let { callback ->
            input.setOnFocusChangeListener { _, hasFocus ->
                if (!hasFocus) {
                    val valor = input.text.toString().toIntOrNull()
                    if (valor != null && valor > 0) callback(valor)
                }
            }
        }
    }

    private fun adicionarCampoComDoisInputs(rotulo1: String, rotulo2: String) {
        adicionarCampoNumerico(rotulo1)
        adicionarCampoTexto(rotulo2)
    }

    private fun adicionarOpcaoUnica(rotulo: String, opcoes: List<String>) {
        val label = TextView(this)
        label.text = rotulo
        val grupo = RadioGroup(this)
        opcoes.forEach { opcao ->
            val radio = RadioButton(this)
            radio.text = opcao
            grupo.addView(radio)
        }
        container.addView(label)
        container.addView(grupo)
    }

    private fun adicionarListaSuspensa(rotulo: String, opcoes: List<String>) {
        val label = TextView(this)
        label.text = rotulo
        val spinner = Spinner(this)
        val adapter = ArrayAdapter(this, android.R.layout.simple_spinner_item, opcoes)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        container.addView(label)
        container.addView(spinner)
    }

    private fun adicionarOpcaoCondicional(
        rotulo: String,
        sim: String,
        nao: String,
        aoSelecionarSim: () -> Unit,
        aoSelecionarNao: () -> Unit
    ) {
        val label = TextView(this)
        label.text = rotulo
        val grupo = RadioGroup(this)
        val radioSim = RadioButton(this)
        val radioNao = RadioButton(this)
        radioSim.text = sim
        radioNao.text = nao
        grupo.addView(radioSim)
        grupo.addView(radioNao)
        container.addView(label)
        container.addView(grupo)

        grupo.setOnCheckedChangeListener { _, checkedId ->
            val selecionado = findViewById<RadioButton>(checkedId)
            if (selecionado.text == sim) aoSelecionarSim()
            else aoSelecionarNao()
        }
    }
}
