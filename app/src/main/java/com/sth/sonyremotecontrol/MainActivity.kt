package com.sth.sonyremotecontrol

import android.content.Context
import android.os.Bundle
import android.widget.*
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException

class MainActivity : AppCompatActivity() {

    private lateinit var ipEditText: EditText
    private lateinit var pskEditText: EditText
    private lateinit var connectButton: Button
    private lateinit var pairButton: Button
    private lateinit var statusText: TextView
    private lateinit var remoteLayout: LinearLayout

    private var tvIP: String = ""
    private var preSharedKey: String = ""
    private var authCookie: String = ""
    private val client = OkHttpClient()
    private val JSON = "application/json; charset=utf-8".toMediaType()

    companion object {
        private const val PREFS_NAME = "SonyRemotePrefs"
        private const val PREF_AUTH_COOKIE = "auth_cookie"
        private const val PREF_TV_IP = "tv_ip"
        private const val PREF_PSK = "psk"
    }

    // Sony Bravia Remote Control Codes
    private val remoteCodes = mapOf(
        "Power" to "AAAAAQAAAAEAAAAVAw==",
        "Input" to "AAAAAQAAAAEAAAAlAw==",
        "Home" to "AAAAAQAAAAEAAABgAw==",
        "Menu" to "AAAAAQAAAAEAAAAOAw==",
        "Up" to "AAAAAQAAAAEAAAB0Aw==",
        "Down" to "AAAAAQAAAAEAAAB1Aw==",
        "Left" to "AAAAAQAAAAEAAAA0Aw==",
        "Right" to "AAAAAQAAAAEAAAAzAw==",
        "Confirm" to "AAAAAQAAAAEAAABlAw==",
        "Back" to "AAAAAgAAAJcAAAAjAw==",
        "Volume Up" to "AAAAAQAAAAEAAAASAw==",
        "Volume Down" to "AAAAAQAAAAEAAAATAw==",
        "Mute" to "AAAAAQAAAAEAAAAUAw==",
        "Channel Up" to "AAAAAQAAAAEAAAAQAw==",
        "Channel Down" to "AAAAAQAAAAEAAAARAw==",
        "Audio Output" to "AAAAAgAAAJcAAABdAw==",
        "1" to "AAAAAQAAAAEAAAAAAw==",
        "2" to "AAAAAQAAAAEAAAABAw==",
        "3" to "AAAAAQAAAAEAAAACAw==",
        "4" to "AAAAAQAAAAEAAAADAw==",
        "5" to "AAAAAQAAAAEAAAAEAw==",
        "6" to "AAAAAQAAAAEAAAAFAw==",
        "7" to "AAAAAQAAAAEAAAAGAw==",
        "8" to "AAAAAQAAAAEAAAAHAw==",
        "9" to "AAAAAQAAAAEAAAAIAw==",
        "0" to "AAAAAQAAAAEAAAAJAw==",
        "Netflix" to "AAAAAgAAABoAAAB8Aw==",
        "YouTube" to "AAAAAgAAAMQAAABHAw=="
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Lade gespeicherte Authentifizierung
        loadSavedAuth()

        // Programmatisches Layout erstellen
        val scrollView = ScrollView(this).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setPadding(48, 48, 48, 48)
        }

        val mainLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }

        // Titel
        val titleText = TextView(this).apply {
            text = "Sony KD-40 Fernbedienung"
            textSize = 24f
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 60
            }
        }
        mainLayout.addView(titleText)

        // IP Label
        val ipLabel = TextView(this).apply {
            text = "TV IP-Adresse:"
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 24
            }
        }
        mainLayout.addView(ipLabel)

        // IP Input
        ipEditText = EditText(this).apply {
            hint = "z.B. 192.168.178.34"
            setText(if (tvIP.isNotEmpty()) tvIP else "192.168.178.34")
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 24
            }
            setPadding(32, 32, 32, 32)
        }
        mainLayout.addView(ipEditText)

        // PSK Label
        val pskLabel = TextView(this).apply {
            text = "Pre-Shared Key (optional):"
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 24
            }
        }
        mainLayout.addView(pskLabel)

        // PSK Input
        pskEditText = EditText(this).apply {
            hint = "z.B. 0000 oder leer lassen"
            setText(preSharedKey)
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 36
            }
            setPadding(32, 32, 32, 32)
        }
        mainLayout.addView(pskEditText)

        // Button Container für Pair und Connect
        val buttonContainer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 48
            }
        }

        // Pair Button
        pairButton = Button(this).apply {
            text = "Koppeln"
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            ).apply {
                rightMargin = 16
            }
            setBackgroundColor(android.graphics.Color.parseColor("#FF9800"))
        }
        buttonContainer.addView(pairButton)

        // Connect Button
        connectButton = Button(this).apply {
            text = "Verbinden"
            layoutParams = LinearLayout.LayoutParams(
                0,
                LinearLayout.LayoutParams.WRAP_CONTENT,
                1f
            )
        }
        buttonContainer.addView(connectButton)
        mainLayout.addView(buttonContainer)

        // Status Text
        statusText = TextView(this).apply {
            text = if (authCookie.isNotEmpty()) "Gekoppelt (nicht verbunden)" else "Nicht gekoppelt"
            textSize = 14f
            gravity = android.view.Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                bottomMargin = 60
            }
        }
        mainLayout.addView(statusText)

        // Divider
        val divider = View(this).apply {
            setBackgroundColor(android.graphics.Color.parseColor("#CCCCCC"))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                3
            ).apply {
                bottomMargin = 60
            }
        }
        mainLayout.addView(divider)

        // Remote Layout Container
        remoteLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
        mainLayout.addView(remoteLayout)

        scrollView.addView(mainLayout)
        setContentView(scrollView)

        setupClickListeners()
        createRemoteButtons()
    }

    private fun loadSavedAuth() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        authCookie = prefs.getString(PREF_AUTH_COOKIE, "") ?: ""
        tvIP = prefs.getString(PREF_TV_IP, "") ?: ""
        preSharedKey = prefs.getString(PREF_PSK, "") ?: ""
    }

    private fun saveAuth() {
        val prefs = getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString(PREF_AUTH_COOKIE, authCookie)
            putString(PREF_TV_IP, tvIP)
            putString(PREF_PSK, preSharedKey)
            apply()
        }
    }

    private fun setupClickListeners() {
        pairButton.setOnClickListener {
            tvIP = ipEditText.text.toString().trim()
            preSharedKey = pskEditText.text.toString().trim()
            if (tvIP.isNotEmpty()) {
                // Zuerst Registrierungsanfrage ohne PIN senden
                sendInitialPairingRequest()
            } else {
                Toast.makeText(this, "Bitte IP-Adresse eingeben", Toast.LENGTH_SHORT).show()
            }
        }

        connectButton.setOnClickListener {
            tvIP = ipEditText.text.toString().trim()
            preSharedKey = pskEditText.text.toString().trim()
            if (tvIP.isNotEmpty()) {
                testConnection()
            } else {
                Toast.makeText(this, "Bitte IP-Adresse eingeben", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun sendInitialPairingRequest() {
        lifecycleScope.launch {
            try {
                statusText.text = "Sende Kopplungsanfrage..."

                // Vereinfachte Registrierung
                val json = JSONObject().apply {
                    put("method", "actRegister")
                    put("version", "1.0")
                    put("id", 8)
                    put("params", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("clientid", "AndroidRemote:${android.os.Build.MODEL}")
                            put("nickname", "Android Remote (${android.os.Build.MODEL})")
                        })
                        put(org.json.JSONArray())
                    })
                }

                val requestBody = json.toString().toRequestBody(JSON)
                val requestBuilder = Request.Builder()
                    .url("http://$tvIP/sony/accessControl")
                    .post(requestBody)

                // PSK hinzufügen falls vorhanden
                if (preSharedKey.isNotEmpty()) {
                    requestBuilder.addHeader("X-Auth-PSK", preSharedKey)
                }

                val request = requestBuilder.build()

                android.util.Log.d("SonyRemote", "Sending: ${json.toString()}")

                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            statusText.text = "Verbindung fehlgeschlagen: ${e.message}"
                            android.util.Log.e("SonyRemote", "Connection failed", e)
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val responseBody = response.body?.string()
                        runOnUiThread {
                            android.util.Log.d("SonyRemote", "Response Code: ${response.code}")
                            android.util.Log.d("SonyRemote", "Response Body: $responseBody")

                            when (response.code) {
                                200 -> {
                                    // Erfolgreich ohne PIN
                                    statusText.text = "Kopplung erfolgreich! Jetzt 'Verbinden' drücken."
                                    authCookie = "paired=true"
                                    saveAuth()
                                    Toast.makeText(this@MainActivity,
                                        "Erfolgreich gekoppelt!",
                                        Toast.LENGTH_LONG).show()
                                }
                                401 -> {
                                    // PIN erforderlich - TV zeigt jetzt PIN an
                                    statusText.text = "PIN-Code wird auf dem TV angezeigt"
                                    Toast.makeText(this@MainActivity,
                                        "Bitte geben Sie den 4-stelligen PIN-Code vom TV ein",
                                        Toast.LENGTH_LONG).show()

                                    // PIN-Dialog sofort anzeigen
                                    showPinDialog()
                                }
                                else -> {
                                    statusText.text = "Fehler: ${response.code}"
                                    Toast.makeText(this@MainActivity,
                                        "Fehler ${response.code}. Prüfen Sie:\n1. IP-Steuerung aktiviert?\n2. PSK korrekt?",
                                        Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                })

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Fehler: ${e.message}", Toast.LENGTH_SHORT).show()
                android.util.Log.e("SonyRemote", "Exception", e)
            }
        }
    }

    private fun showPinDialog() {
        runOnUiThread {
            val builder = AlertDialog.Builder(this)
            builder.setTitle("PIN-Code eingeben")
            builder.setMessage("Geben Sie den 4-stelligen PIN-Code ein, der auf dem TV-Bildschirm angezeigt wird:")

            val input = EditText(this).apply {
                inputType = android.text.InputType.TYPE_CLASS_NUMBER
                hint = "z.B. 1234"
                setPadding(50, 30, 50, 30)
                filters = arrayOf(android.text.InputFilter.LengthFilter(4))
            }
            builder.setView(input)

            builder.setPositiveButton("Bestätigen") { dialog, _ ->
                val pin = input.text.toString()
                if (pin.length == 4) {
                    completePairingWithPin(pin)
                } else {
                    Toast.makeText(this, "Bitte 4-stelligen PIN eingeben", Toast.LENGTH_SHORT).show()
                    // Dialog erneut anzeigen
                    showPinDialog()
                }
                dialog.dismiss()
            }

            builder.setNegativeButton("Abbrechen") { dialog, _ ->
                statusText.text = "Kopplung abgebrochen"
                dialog.dismiss()
            }

            builder.setCancelable(false)
            builder.show()
        }
    }

    private fun completePairingWithPin(pin: String) {
        lifecycleScope.launch {
            try {
                statusText.text = "Verifiziere PIN..."

                // Sende Registrierungsanfrage mit PIN als Basic Auth
                val credentials = ":$pin"
                val authHeader = "Basic " + android.util.Base64.encodeToString(
                    credentials.toByteArray(),
                    android.util.Base64.NO_WRAP
                )

                val json = JSONObject().apply {
                    put("method", "actRegister")
                    put("version", "1.0")
                    put("id", 8)
                    put("params", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("clientid", "AndroidRemote:${android.os.Build.MODEL}")
                            put("nickname", "Android Remote")
                        })
                        put(org.json.JSONArray())
                    })
                }

                val requestBody = json.toString().toRequestBody(JSON)
                val requestBuilder = Request.Builder()
                    .url("http://$tvIP/sony/accessControl")
                    .addHeader("Authorization", authHeader)
                    .post(requestBody)

                // PSK auch hinzufügen falls vorhanden
                if (preSharedKey.isNotEmpty()) {
                    requestBuilder.addHeader("X-Auth-PSK", preSharedKey)
                }

                val request = requestBuilder.build()

                android.util.Log.d("SonyRemote", "Sending with PIN Auth")

                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            statusText.text = "Verifizierung fehlgeschlagen"
                            Toast.makeText(this@MainActivity,
                                "Fehler: ${e.message}",
                                Toast.LENGTH_SHORT).show()
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val responseBody = response.body?.string()
                        runOnUiThread {
                            android.util.Log.d("SonyRemote", "PIN Response Code: ${response.code}")
                            android.util.Log.d("SonyRemote", "PIN Response: $responseBody")

                            when (response.code) {
                                200 -> {
                                    // Erfolgreich - Cookie extrahieren
                                    val cookies = response.headers("Set-Cookie")
                                    for (cookie in cookies) {
                                        if (cookie.contains("auth=")) {
                                            authCookie = cookie.split(";")[0]
                                            android.util.Log.d("SonyRemote", "Auth Cookie: $authCookie")
                                            break
                                        }
                                    }

                                    if (authCookie.isEmpty()) {
                                        authCookie = "paired=true"
                                    }

                                    statusText.text = "✓ Erfolgreich gekoppelt! Jetzt 'Verbinden' drücken."
                                    saveAuth()
                                    Toast.makeText(this@MainActivity,
                                        "Kopplung erfolgreich! Sie können jetzt die Fernbedienung nutzen.",
                                        Toast.LENGTH_LONG).show()
                                }
                                401 -> {
                                    statusText.text = "Falscher PIN-Code"
                                    Toast.makeText(this@MainActivity,
                                        "PIN ungültig. Bitte erneut versuchen.",
                                        Toast.LENGTH_LONG).show()
                                    // Dialog erneut anzeigen
                                    showPinDialog()
                                }
                                403 -> {
                                    statusText.text = "Kopplung wurde abgelehnt"
                                    Toast.makeText(this@MainActivity,
                                        "Bitte bestätigen Sie die Anfrage auf dem TV",
                                        Toast.LENGTH_LONG).show()
                                }
                                else -> {
                                    statusText.text = "Fehler: ${response.code}"
                                    Toast.makeText(this@MainActivity,
                                        "Fehler ${response.code}: $responseBody",
                                        Toast.LENGTH_LONG).show()
                                }
                            }
                        }
                    }
                })

            } catch (e: Exception) {
                runOnUiThread {
                    statusText.text = "Fehler: ${e.message}"
                    Toast.makeText(this@MainActivity, "Fehler: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }



    private fun createRemoteButtons() {
        val buttonGroups = listOf(
            listOf("Power"),
            listOf("Input", "Home", "Menu"),
            listOf("Up"),
            listOf("Left", "Confirm", "Right"),
            listOf("Down"),
            listOf("Back"),
            listOf("Volume Up", "Volume Down", "Mute"),
            listOf("Audio Output"),
            listOf("Channel Up", "Channel Down"),
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf("0"),
            listOf("Netflix", "YouTube")
        )

        buttonGroups.forEach { group ->
            val rowLayout = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(0, 12, 0, 12)
                }
            }

            group.forEach { buttonName ->
                val button = Button(this).apply {
                    text = buttonName
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    ).apply {
                        setMargins(8, 0, 8, 0)
                    }

                    setPadding(24, 40, 24, 40)
                    textSize = 15f
                    setTypeface(null, android.graphics.Typeface.BOLD)

                    setBackgroundColor(android.graphics.Color.parseColor("#CCCCCC"))
                    setTextColor(android.graphics.Color.parseColor("#888888"))

                    setOnClickListener {
                        sendCommand(buttonName)
                    }
                    isEnabled = false
                    tag = buttonName
                }
                rowLayout.addView(button)
            }

            remoteLayout.addView(rowLayout)
        }
    }

    private fun testConnection() {
        lifecycleScope.launch {
            try {
                statusText.text = "Verbindung wird getestet..."

                val json = JSONObject().apply {
                    put("method", "getSystemInformation")
                    put("version", "1.0")
                    put("id", 1)
                    put("params", JSONObject())
                }

                val requestBody = json.toString().toRequestBody(JSON)
                val requestBuilder = Request.Builder()
                    .url("http://$tvIP/sony/system")
                    .post(requestBody)

                // Pre-Shared Key hinzufügen falls vorhanden
                if (preSharedKey.isNotEmpty()) {
                    requestBuilder.addHeader("X-Auth-PSK", preSharedKey)
                }

                // Auth-Cookie hinzufügen falls vorhanden
                if (authCookie.isNotEmpty()) {
                    requestBuilder.addHeader("Cookie", authCookie)
                }

                val request = requestBuilder.build()

                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            statusText.text = "Verbindung fehlgeschlagen: ${e.message}"
                            enableButtons(false)
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        runOnUiThread {
                            if (response.isSuccessful) {
                                statusText.text = "Verbunden mit Sony KD-49X8305C ($tvIP)"
                                enableButtons(true)
                                saveAuth()
                            } else if (response.code == 401) {
                                statusText.text = "Nicht autorisiert - Prüfen Sie den PSK oder koppeln Sie"
                                enableButtons(false)
                            } else {
                                statusText.text = "Verbindungsfehler: ${response.code}"
                                enableButtons(false)
                            }
                        }
                    }
                })

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Fehler: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun sendCommand(command: String) {
        val code = remoteCodes[command]
        if (code == null) {
            Toast.makeText(this@MainActivity, "Unbekannter Befehl: $command", Toast.LENGTH_SHORT).show()
            return
        }

        lifecycleScope.launch {
            try {
                // SOAP/XML Request für ältere Sony TVs
                val soapBody = """<?xml version="1.0"?>
<s:Envelope xmlns:s="http://schemas.xmlsoap.org/soap/envelope/" s:encodingStyle="http://schemas.xmlsoap.org/soap/encoding/">
  <s:Body>
    <u:X_SendIRCC xmlns:u="urn:schemas-sony-com:service:IRCC:1">
      <IRCCCode>$code</IRCCCode>
    </u:X_SendIRCC>
  </s:Body>
</s:Envelope>"""

                val mediaType = "text/xml; charset=utf-8".toMediaType()
                val requestBody = soapBody.toRequestBody(mediaType)

                val requestBuilder = Request.Builder()
                    .url("http://$tvIP/sony/IRCC")
                    .post(requestBody)
                    .addHeader("SOAPACTION", "\"urn:schemas-sony-com:service:IRCC:1#X_SendIRCC\"")
                    .addHeader("Content-Type", "text/xml; charset=utf-8")

                // Pre-Shared Key hinzufügen falls vorhanden
                if (preSharedKey.isNotEmpty()) {
                    requestBuilder.addHeader("X-Auth-PSK", preSharedKey)
                }

                // Auth-Cookie hinzufügen falls vorhanden
                if (authCookie.isNotEmpty()) {
                    requestBuilder.addHeader("Cookie", authCookie)
                }

                val request = requestBuilder.build()

                android.util.Log.d("SonyRemote", "Sending SOAP command: $command")
                android.util.Log.d("SonyRemote", "SOAP Body: $soapBody")

                client.newCall(request).enqueue(object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        runOnUiThread {
                            Toast.makeText(this@MainActivity,
                                "Befehl fehlgeschlagen: ${e.message}",
                                Toast.LENGTH_SHORT).show()
                            android.util.Log.e("SonyRemote", "Command failed", e)
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        val responseBody = response.body?.string()
                        runOnUiThread {
                            android.util.Log.d("SonyRemote", "SOAP Response Code: ${response.code}")
                            android.util.Log.d("SonyRemote", "SOAP Response: $responseBody")

                            when (response.code) {
                                200 -> {
                                    // Erfolgreich
                                    android.util.Log.d("SonyRemote", "$command sent successfully via SOAP")
                                }
                                401 -> {
                                    Toast.makeText(this@MainActivity,
                                        "Nicht autorisiert - Prüfen Sie PSK",
                                        Toast.LENGTH_SHORT).show()
                                }
                                500 -> {
                                    // Prüfe ob es ein Fehler ist oder Erfolg
                                    if (responseBody?.contains("errorCode") == true) {
                                        if (responseBody.contains("errorCode>401<")) {
                                            Toast.makeText(this@MainActivity,
                                                "Nicht autorisiert - Bitte PSK eingeben oder neu koppeln",
                                                Toast.LENGTH_LONG).show()
                                        } else {
                                            android.util.Log.e("SonyRemote", "SOAP Error: $responseBody")
                                        }
                                    } else {
                                        // Manchmal ist 500 trotzdem erfolgreich
                                        android.util.Log.d("SonyRemote", "Command possibly successful despite 500")
                                    }
                                }
                                else -> {
                                    Toast.makeText(this@MainActivity,
                                        "Fehler: ${response.code}",
                                        Toast.LENGTH_SHORT).show()
                                }
                            }
                        }
                    }
                })

            } catch (e: Exception) {
                Toast.makeText(this@MainActivity, "Fehler: ${e.message}", Toast.LENGTH_SHORT).show()
                android.util.Log.e("SonyRemote", "Exception in sendCommand", e)
            }
        }
    }
    private fun enableButtons(enabled: Boolean) {
        for (i in 0 until remoteLayout.childCount) {
            val rowLayout = remoteLayout.getChildAt(i) as LinearLayout
            for (j in 0 until rowLayout.childCount) {
                val button = rowLayout.getChildAt(j) as Button
                button.isEnabled = enabled

                if (enabled) {
                    when (button.tag as? String) {
                        "Power" -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#E53935"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                        "Up", "Down", "Left", "Right" -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#00897B"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                        "Confirm" -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#1E88E5"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                        "Volume Up", "Volume Down", "Mute" -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#FB8C00"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                        "Audio Output" -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#43A047"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                        "1", "2", "3", "4", "5", "6", "7", "8", "9", "0" -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#8E24AA"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                        "Netflix" -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#E50914"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                        "YouTube" -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#FF0000"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                        else -> {
                            button.setBackgroundColor(android.graphics.Color.parseColor("#424242"))
                            button.setTextColor(android.graphics.Color.WHITE)
                        }
                    }
                } else {
                    button.setBackgroundColor(android.graphics.Color.parseColor("#CCCCCC"))
                    button.setTextColor(android.graphics.Color.parseColor("#888888"))
                }
            }
        }
    }
}