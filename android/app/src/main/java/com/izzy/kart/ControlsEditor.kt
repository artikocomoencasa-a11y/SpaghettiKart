package com.izzy.kart

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlin.math.hypot

object ControlsEditor {
    private var editing = false
    private var selected: View? = null

    fun install(activity: Activity, overlay: View) {
        val ids = listOf(
            R.id.buttonA, R.id.buttonB, R.id.buttonX, R.id.buttonY,
            R.id.buttonLB, R.id.buttonRB, R.id.buttonZ,
            R.id.buttonStart, R.id.buttonBack, R.id.buttonMenu, R.id.buttonMods,
            R.id.left_joystick, R.id.buttonDpadUp, R.id.buttonDpadDown,
            R.id.buttonDpadLeft, R.id.buttonDpadRight
        )
        val views = ids.mapNotNull { overlay.findViewById<View>(it) }
        val prefs = activity.getSharedPreferences("controls_layout", Context.MODE_PRIVATE)
        fun key(v: View) = activity.resources.getResourceEntryName(v.id)
        fun save(v: View) {
            prefs.edit()
                .putFloat(key(v) + "_x", v.translationX)
                .putFloat(key(v) + "_y", v.translationY)
                .putFloat(key(v) + "_s", v.scaleX)
                .putFloat(key(v) + "_a", v.alpha)
                .apply()
        }
        views.forEach { v ->
            v.translationX = prefs.getFloat(key(v) + "_x", 0f)
            v.translationY = prefs.getFloat(key(v) + "_y", 0f)
            val s = prefs.getFloat(key(v) + "_s", 1f)
            v.scaleX = s; v.scaleY = s
            v.alpha = prefs.getFloat(key(v) + "_a", 1f)
        }
        overlay.post {
            val parent = overlay.parent as? ViewGroup ?: return@post
            val layer = View(activity).apply {
                setBackgroundColor(Color.argb(70, 0, 0, 0))
                visibility = View.GONE
            }
            parent.addView(layer, FrameLayout.LayoutParams(-1, -1))
            var startX = 0f; var startY = 0f
            var origX = 0f; var origY = 0f
            layer.setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        selected = views.minByOrNull { v ->
                            val cx = v.x + v.width / 2; val cy = v.y + v.height / 2
                            hypot(e.x - cx, e.y - cy)
                        }
                        selected?.let {
                            startX = e.x; startY = e.y
                            origX = it.translationX; origY = it.translationY
                        }
                        true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        selected?.let {
                            it.translationX = origX + (e.x - startX)
                            it.translationY = origY + (e.y - startY)
                        }
                        true
                    }
                    MotionEvent.ACTION_UP -> { selected?.let { save(it) }; true }
                    else -> true
                }
            }
            val bar = LinearLayout(activity).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
                visibility = View.GONE
            }
            fun barButton(text: String, action: () -> Unit) =
                Button(activity).apply { this.text = text; setOnClickListener { action() } }
            val editBtn = Button(activity).apply { text = "Editar controles" }
            bar.addView(barButton("Guardar") {
                editing = false; layer.visibility = View.GONE; bar.visibility = View.GONE
                editBtn.visibility = View.VISIBLE
            })
            bar.addView(barButton("Tamaño +") {
                selected?.let { val s = (it.scaleX + 0.15f).coerceAtMost(2f)
                    it.scaleX = s; it.scaleY = s; save(it) }
            })
            bar.addView(barButton("Tamaño -") {
                selected?.let { val s = (it.scaleX - 0.15f).coerceAtLeast(0.5f)
                    it.scaleX = s; it.scaleY = s; save(it) }
            })
            bar.addView(barButton("Opacidad") {
                selected?.let { it.alpha = if (it.alpha > 0.4f) it.alpha - 0.2f else 1f; save(it) }
            })
            bar.addView(barButton("Restablecer") {
                views.forEach { it.translationX = 0f; it.translationY = 0f
                    it.scaleX = 1f; it.scaleY = 1f; it.alpha = 1f }
                prefs.edit().clear().apply()
            })
            editBtn.setOnClickListener {
                editing = true; layer.visibility = View.VISIBLE; bar.visibility = View.VISIBLE
                editBtn.visibility = View.GONE
            }
            parent.addView(bar, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
            parent.addView(editBtn, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.CENTER_HORIZONTAL))
        }
    }
}
