package com.izzy.kart
import android.app.*
import android.os.*
import android.view.*
import android.widget.*
import java.io.*
import java.net.*
import kotlin.concurrent.thread
import kotlin.random.Random
object OnlineLobby {
    private val main = Handler(Looper.getMainLooper())
    private var room = ""; private var name = ""; private var ready = false
    private val players = mutableMapOf<String, Long>()
    private val readySet = mutableSetOf<String>()
    private var status: TextView? = null; private var connected = false
    fun install(a: Activity, overlay: View) {
        overlay.post {
            val p = overlay.parent as? ViewGroup ?: return@post
            val b = Button(a).apply { text = "Online" }
            b.setOnClickListener { show(a) }
            p.addView(b, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START))
        }
    }
    private fun topic() = "kart64-sala-" + room.lowercase()
    private fun publish(msg: String) = thread {
        try {
            val c = URL("https://ntfy.sh/" + topic()).openConnection() as HttpURLConnection
            c.requestMethod = "POST"; c.doOutput = true
            c.outputStream.write(msg.toByteArray()); c.inputStream.readBytes(); c.disconnect()
        } catch (e: Exception) {}
    }
    private fun refresh() {
        val now = System.currentTimeMillis()
        players.entries.removeAll { now - it.value > 15000 }
        val list = players.keys.sorted().joinToString("\n") {
            (if (readySet.contains(it)) "✅ " else "⏳ ") + it }
        status?.text = "Sala: $room\nJugadores:\n" + list.ifEmpty { "(conectando...)" }
    }
    private fun connect() {
        if (connected) return; connected = true
        thread { while (true) {
            publish("join|$name|"); if (ready) publish("ready|$name|")
            Thread.sleep(5000) } }
        thread { while (true) {
            try {
                val c = URL("https://ntfy.sh/" + topic() + "/json").openConnection() as HttpURLConnection
                val r = BufferedReader(InputStreamReader(c.inputStream))
                var line: String?
                while (r.readLine().also { line = it } != null) {
                    val m = Regex("\"message\":\"([^\"]*)\"").find(line ?: "") ?: continue
                    val parts = m.groupValues[1].split("|")
                    if (parts.size < 2) continue
                    main.post {
                        players[parts[1]] = System.currentTimeMillis()
                        if (parts[0] == "ready") readySet.add(parts[1])
                        refresh()
                    }
                }
            } catch (e: Exception) { Thread.sleep(3000) }
        } }
    }
    private fun show(a: Activity) {
        val layout = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL; setPadding(40, 20, 40, 20) }
        val nameIn = EditText(a).apply { hint = "Tu nombre"; setText(name) }
        val codeIn = EditText(a).apply { hint = "Código de sala"; setText(room) }
        val st = TextView(a).apply { text = "Crea una sala o únete con un código" }
        status = st
        fun enter(code: String) {
            name = nameIn.text.toString().ifBlank { "Jugador" }.replace("|", "")
            room = code.uppercase().filter { it.isLetterOrDigit() }
            codeIn.setText(room); players[name] = System.currentTimeMillis()
            connect(); refresh(); publish("join|$name|")
            Toast.makeText(a, "Sala $room, comparte el código", Toast.LENGTH_LONG).show()
        }
        val row = LinearLayout(a)
        row.addView(Button(a).apply { text = "Crear sala"; setOnClickListener {
            val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
            enter((1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")) } })
        row.addView(Button(a).apply { text = "Unirse"; setOnClickListener {
            if (codeIn.text.isNotBlank()) enter(codeIn.text.toString()) } })
        row.addView(Button(a).apply { text = "¡Listo!"; setOnClickListener {
            ready = !ready
            if (ready) { readySet.add(name); publish("ready|$name|") } else readySet.remove(name)
            refresh() } })
        layout.addView(nameIn); layout.addView(codeIn); layout.addView(row); layout.addView(st)
        AlertDialog.Builder(a).setTitle("Online").setView(layout)
            .setPositiveButton("Cerrar", null).show()
        if (room.isNotEmpty()) refresh()
    }
}
