package com.phonetranscoder

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import java.net.Inet4Address
import java.net.NetworkInterface

class MainActivity : AppCompatActivity() {

    private lateinit var proxyServer: ProxyServer
    private lateinit var statusText: TextView
    private lateinit var ipText: TextView
    private lateinit var toggleButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        statusText = findViewById(R.id.statusText)
        ipText = findViewById(R.id.ipText)
        toggleButton = findViewById(R.id.toggleButton)

        proxyServer = ProxyServer(
            hfHost = "frannnnnnnnnnnnn-server-david-tancoding-stream-discord.hf.space",
            hfPort = 443,
            useHttps = true
        )

        // Mostra IP locale
        ipText.text = "IP: ${getLocalIpAddress()}:3000"

        toggleButton.setOnClickListener {
            if (proxyServer.isRunning) {
                stopServer()
            } else {
                startServer()
            }
        }
    }

    private fun startServer() {
        try {
            proxyServer.start()
            proxyServer.isRunning = true
            statusText.text = "STATUS: AVVIATO ✅"
            statusText.setTextColor(0xFF4CAF50.toInt())
            toggleButton.text = "🛑 FERMA SERVER"

            val ip = getLocalIpAddress()
            Toast.makeText(this, "Server su http://$ip:3000", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            statusText.text = "STATUS: ERRORE ❌"
            statusText.setTextColor(0xFFF44336.toInt())
            Toast.makeText(this, "Errore: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun stopServer() {
        try {
            proxyServer.stop()
            proxyServer.isRunning = false
            statusText.text = "STATUS: FERMO ⏹️"
            statusText.setTextColor(0xFF9E9E9E.toInt())
            toggleButton.text = "▶️ AVVIA SERVER"
        } catch (e: Exception) {
            Toast.makeText(this, "Errore: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun getLocalIpAddress(): String {
        try {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (iface.isLoopback || !iface.isUp) continue
                val addresses = iface.inetAddresses
                while (addresses.hasMoreElements()) {
                    val addr = addresses.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return addr.hostAddress ?: "127.0.0.1"
                    }
                }
            }
        } catch (_: Exception) {}
        return "127.0.0.1"
    }

    override fun onDestroy() {
        if (proxyServer.isRunning) {
            proxyServer.stop()
        }
        super.onDestroy()
    }
}
