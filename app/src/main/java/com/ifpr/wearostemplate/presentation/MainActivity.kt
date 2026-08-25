package com.ifpr.wearostemplate.presentation

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.TextView
import android.widget.Toast

import androidx.activity.ComponentActivity
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

import com.google.firebase.database.FirebaseDatabase
import com.ifpr.wearostemplate.R
import com.ifpr.wearostemplate.presentation.baseclasses.Corrida

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {

    // Dados atuais da corrida
    private var distanciaAtualKm = 0.0
    private var tempoAtualSegundos = 0L

    // Estado da corrida
    private var corridaRodando = false

    // Handler para atualizar a corrida a cada segundo
    private val handler = Handler(Looper.getMainLooper())

    // Componentes da tela
    private lateinit var txtKm: TextView
    private lateinit var txtRitmo: TextView
    private lateinit var txtBpm: TextView
    private lateinit var txtKcal: TextView
    private lateinit var txtTempo: TextView

    private lateinit var btnPlay: Button
    private lateinit var btnParar: Button

    // Executado a cada 1 segundo
    private val simulacaoCorrida = object : Runnable {
        override fun run() {

            if (!corridaRodando) {
                return
            }

            // Aumenta o tempo em 1 segundo
            tempoAtualSegundos++

            // Simula aproximadamente 6 km/h
            // 6 km/h = 0,001666 km por segundo
            distanciaAtualKm += 0.00167

            // Atualiza os dados da tela
            atualizarTela()

            // Executa novamente daqui a 1 segundo
            handler.postDelayed(this, 1000)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()

        super.onCreate(savedInstanceState)

        setTheme(android.R.style.Theme_DeviceDefault)

        setContentView(R.layout.activity_main)

        // Referências dos componentes
        txtKm = findViewById(R.id.txtKm)
        txtRitmo = findViewById(R.id.txtRitmo)
        txtBpm = findViewById(R.id.txtBpm)
        txtKcal = findViewById(R.id.txtKcal)
        txtTempo = findViewById(R.id.txtTempo)

        btnPlay = findViewById(R.id.btnPlay)
        btnParar = findViewById(R.id.btnParar)

        val buttonPerfil = findViewById<Button>(R.id.btnPerfil)

        // Botão Perfil
        buttonPerfil.setOnClickListener {
            val intent = Intent(
                baseContext,
                PerfilActivity::class.java
            )

            startActivity(intent)
        }

        // Botão Play
        btnPlay.setOnClickListener {
            iniciarCorrida()
        }

        // Botão Parar
        btnParar.setOnClickListener {
            pararCorrida()
        }

        // Estado inicial da tela
        atualizarTela()
    }

    private fun iniciarCorrida() {

        // Se já estiver correndo, não inicia outra
        if (corridaRodando) {
            return
        }

        // Se a corrida anterior terminou, começa uma nova
        if (tempoAtualSegundos > 0) {
            distanciaAtualKm = 0.0
            tempoAtualSegundos = 0L
        }

        corridaRodando = true

        Toast.makeText(
            this,
            "Corrida iniciada!",
            Toast.LENGTH_SHORT
        ).show()

        // Começa a simulação
        handler.post(simulacaoCorrida)
    }

    private fun pararCorrida() {

        if (!corridaRodando) {
            Toast.makeText(
                this,
                "Nenhuma corrida em andamento.",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        // Para a simulação
        corridaRodando = false

        handler.removeCallbacks(simulacaoCorrida)

        // Salva a corrida
        salvarCorrida(
            distanciaAtualKm,
            tempoAtualSegundos
        )

        Toast.makeText(
            this,
            "Corrida salva!",
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun atualizarTela() {

        // Distância
        txtKm.text = String.format(
            Locale.getDefault(),
            "%.2f",
            distanciaAtualKm
        )

        // Tempo
        txtTempo.text = formatarTempo(
            tempoAtualSegundos
        )

        // Ritmo
        txtRitmo.text = calcularRitmo(
            distanciaAtualKm,
            tempoAtualSegundos
        )

        // BPM simulado
        val bpm = calcularBpm()

        txtBpm.text = bpm.toString()

        // Calorias simuladas
        val kcal = calcularKcal()

        txtKcal.text = kcal.toString()
    }

    private fun formatarTempo(segundos: Long): String {

        val horas = segundos / 3600
        val minutos = (segundos % 3600) / 60
        val segundosRestantes = segundos % 60

        return String.format(
            Locale.getDefault(),
            "%02d:%02d:%02d",
            horas,
            minutos,
            segundosRestantes
        )
    }

    private fun calcularRitmo(
        distanciaKm: Double,
        tempoSegundos: Long
    ): String {

        if (distanciaKm <= 0.0) {
            return "--:--"
        }

        val segundosPorKm =
            (tempoSegundos / distanciaKm).roundToInt()

        val minutos = segundosPorKm / 60
        val segundos = segundosPorKm % 60

        return String.format(
            Locale.getDefault(),
            "%d:%02d",
            minutos,
            segundos
        )
    }

    private fun calcularBpm(): Int {

        if (!corridaRodando) {
            return 0
        }

        // Simula uma frequência cardíaca
        // aumentando lentamente durante a corrida
        val aumento = (tempoAtualSegundos / 30).toInt()

        return (120 + aumento).coerceAtMost(175)
    }

    private fun calcularKcal(): Int {

        // Aproximadamente 60 kcal por km
        return (distanciaAtualKm * 60).toInt()
    }

    private fun salvarCorrida(
        distanciaKm: Double,
        tempoSegundos: Long
    ) {

        val database = FirebaseDatabase.getInstance()

        val referencia =
            database.getReference("corridas")

        val id = referencia.push().key ?: return

        val data = SimpleDateFormat(
            "dd/MM/yyyy HH:mm",
            Locale.getDefault()
        ).format(Date())

        val ritmo = calcularRitmo(
            distanciaKm,
            tempoSegundos
        )

        val corrida = Corrida(
            distanciaKm,
            tempoSegundos,
            ritmo,
            data
        )

        referencia
            .child(id)
            .setValue(corrida)
    }

    override fun onDestroy() {

        // Evita que a simulação continue
        // quando a Activity for destruída
        handler.removeCallbacks(simulacaoCorrida)

        super.onDestroy()
    }
}