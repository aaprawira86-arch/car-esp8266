package com.example.wificar

import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Button
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

class MainActivity : AppCompatActivity() {

    private val handler = Handler(Looper.getMainLooper())
    private val executor = Executors.newSingleThreadExecutor()
    private val busy = AtomicBoolean(false)

    @Volatile private var joyX = 0f
    @Volatile private var joyY = 0f
    private var speedPercent = 50

    private lateinit var etIp: EditText
    private lateinit var tvStatus: TextView
    private lateinit var tvSpeed: TextView
    private lateinit var pbSpeed: ProgressBar

    private var connectivity: ConnectivityManager? = null
    private var netCallback: ConnectivityManager.NetworkCallback? = null

    private val ticker = object : Runnable {
        override fun run() {
            sendCommand()
            handler.postDelayed(this, 100)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etIp = findViewById(R.id.etIp)
        tvStatus = findViewById(R.id.tvStatus)
        tvSpeed = findViewById(R.id.tvSpeed)
        pbSpeed = findViewById(R.id.pbSpeed)

        findViewById<JoystickView>(R.id.joystick).onMove = { x, y ->
            val dead = 0.08f
            joyX = if (abs(x) < dead) 0f else x
            joyY = if (abs(y) < dead) 0f else y
        }

        findViewById<Button>(R.id.btnBoost).setOnClickListener { changeSpeed(+10) }
        findViewById<Button>(R.id.btnSlow).setOnClickListener { changeSpeed(-10) }
        updateSpeedUi()
    }

    override fun onStart() {
        super.onStart()
        bindToWifi()
        handler.post(ticker)
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacks(ticker)
        joyX = 0f; joyY = 0f
        sendStopBlocking()
        unbindWifi()
    }

    private fun changeSpeed(delta: Int) {
        speedPercent = (speedPercent + delta).coerceIn(10, 100)
        updateSpeedUi()
    }

    private fun updateSpeedUi() {
        tvSpeed.text = "KECEPATAN $speedPercent%"
        pbSpeed.progress = speedPercent
    }

    /** Paksa trafik lewat WiFi walau WiFi mobil tidak punya internet. */
    private fun bindToWifi() {
        try {
            val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
            connectivity = cm
            val req = NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .build()
            val cb = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    cm.bindProcessToNetwork(network)
                }
            }
            netCallback = cb
            cm.requestNetwork(req, cb)
        } catch (_: Exception) {
        }
    }

    private fun unbindWifi() {
        try {
            netCallback?.let { connectivity?.unregisterNetworkCallback(it) }
            connectivity?.bindProcessToNetwork(null)
        } catch (_: Exception) {
        }
        netCallback = null
    }

    /** Hitung kecepatan roda kiri/kanan (-100..100) dari joystick + level kecepatan. */
    private fun computeMotors(): Pair<Int, Int> {
        val x = joyX
        val y = joyY
        val mag = min(1f, hypot(x, y))
        if (mag == 0f) return 0 to 0
        var l = y + x
        var r = y - x
        val m = max(abs(l), abs(r))
        if (m > 0f) { l /= m; r /= m }
        val scale = mag * speedPercent
        return (l * scale).roundToInt() to (r * scale).roundToInt()
    }

    private fun sendCommand() {
        val (l, r) = computeMotors()
        val ip = etIp.text.toString().trim()
        if (ip.isEmpty() || !busy.compareAndSet(false, true)) return
        executor.execute {
            val ok = request("http://$ip/m?l=$l&r=$r")
            busy.set(false)
            runOnUiThread { setStatus(ok) }
        }
    }

    private fun sendStopBlocking() {
        val ip = etIp.text.toString().trim()
        if (ip.isEmpty()) return
        executor.execute { request("http://$ip/m?l=0&r=0") }
    }

    private fun request(url: String): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(url).openConnection() as HttpURLConnection
            conn.connectTimeout = 400
            conn.readTimeout = 400
            conn.requestMethod = "GET"
            conn.responseCode == 200
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    private fun setStatus(connected: Boolean) {
        if (connected) {
            tvStatus.text = "● Terhubung"
            tvStatus.setTextColor(0xFF51CF66.toInt())
        } else {
            tvStatus.text = "● Terputus"
            tvStatus.setTextColor(0xFFE05A5A.toInt())
        }
    }
}
