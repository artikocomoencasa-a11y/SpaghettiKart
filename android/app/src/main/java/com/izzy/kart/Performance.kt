package com.izzy.kart
import android.app.*
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.io.File
object Performance {
    fun install(a: Activity, overlay: View) {
        overlay.post {
            val p = overlay.parent as? ViewGroup ?: return@post
            val b = Button(a).apply { text = "Rendimiento" }
            b.setOnClickListener { show(a) }
            p.addView(b, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END))
        }
    }
    private fun apply(a: Activity, res: Double, msaa: Int, label: String) {
        try {
            val f = File(a.getExternalFilesDir(null), "spaghettify.cfg.json")
            val root = if (f.exists()) JSONObject(f.readText()) else JSONObject()
            val cvars = root.optJSONObject("CVars") ?: JSONObject().also { root.put("CVars", it) }
            cvars.put("gInternalResolution", res)
            cvars.put("gMSAAValue", msaa)
            f.writeText(root.toString(2))
            Toast.makeText(a, "$label aplicado. Cierra y abre el juego", Toast.LENGTH_LONG).show()
        } catch (e: Exception) {
            Toast.makeText(a, "Error: " + e.message, Toast.LENGTH_LONG).show()
        }
    }
    private fun show(a: Activity) {
        val modes = arrayOf(
            "Sin lag (celulares lentos)",
            "Normal",
            "Calidad alta (celulares potentes)")
        AlertDialog.Builder(a).setTitle("Rendimiento")
            .setItems(modes) { _, i ->
                when (i) {
                    0 -> apply(a, 0.5, 1, "Sin lag")
                    1 -> apply(a, 1.0, 2, "Normal")
                    else -> apply(a, 1.5, 4, "Calidad alta")
                }
            }.show()
    }
}
