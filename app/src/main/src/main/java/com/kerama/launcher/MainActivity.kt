package com.kerama.launcher

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.*

class MainActivity : Activity() {

    private val colors = listOf("#4F8CFF", "#FF6B6B", "#2EC27E", "#FFB020", "#A56BFF", "#FF5FA2", "#16C1C8", "#1B1F2A")
    private val walls = listOf(
        intArrayOf(Color.parseColor("#5B7CFA"), Color.parseColor("#9B5DE5")),
        intArrayOf(Color.parseColor("#0F2027"), Color.parseColor("#2C5364")),
        intArrayOf(Color.parseColor("#FF9966"), Color.parseColor("#FF5E62")),
        intArrayOf(Color.parseColor("#134E5E"), Color.parseColor("#71B280"))
    )
    private val prefs by lazy { getSharedPreferences("style", Context.MODE_PRIVATE) }
    private lateinit var root: FrameLayout
    private lateinit var content: LinearLayout

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = FrameLayout(this)
        setContentView(root)
        build()
    }

    override fun onResume() {
        super.onResume()
        build()
    }

    private fun build() {
        val w = walls[prefs.getInt("wall", 0)]
        root.background = GradientDrawable(GradientDrawable.Orientation.TL_BR, w)
        root.removeAllViews()

        val scroll = ScrollView(this)
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(40), dp(16), dp(90))
        }
        scroll.addView(content)
        root.addView(scroll)

        addPlan()
        addApps()

        val fab = Button(this).apply {
            text = "Настроить"
            setOnClickListener { showSettings() }
        }
        root.addView(fab, FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(16), dp(24)) })
    }

    private fun glass(): GradientDrawable = GradientDrawable().apply {
        setColor(Color.parseColor("#33FFFFFF"))
        cornerRadius = dp(22).toFloat()
    }

    private fun addPlan() {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = glass()
            setPadding(dp(16), dp(12), dp(16), dp(12))
        }
        card.addView(TextView(this).apply {
            text = "План на сегодня"
            setTextColor(Color.WHITE)
            setTypeface(null, Typeface.BOLD)
        })
        val saved = prefs.getString("plan", "Зарядка\nСозвон\nОбед\nТренировка") ?: ""
        saved.split("\n").filter { it.isNotBlank() }.forEach { line ->
            card.addView(CheckBox(this).apply {
                text = line
                setTextColor(Color.WHITE)
            })
        }
        card.addView(Button(this).apply {
            text = "Изменить план"
            setOnClickListener { editPlan() }
        })
        content.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(16) })
    }

    private fun editPlan() {
        val input = EditText(this).apply {
            setText(prefs.getString("plan", "Зарядка\nСозвон\nОбед\nТренировка"))
            minLines = 5
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Каждое дело с новой строки")
            .setView(input)
            .setPositiveButton("Сохранить") { _, _ ->
                prefs.edit().putString("plan", input.text.toString()).apply()
                build()
            }.show()
    }

    private fun shapeFor(color: Int): GradientDrawable {
        val size = prefs.getInt("size", 56)
        return GradientDrawable().apply {
            setColor(color)
            when (prefs.getString("shape", "squircle")) {
                "circle" -> shape = GradientDrawable.OVAL
                "square" -> cornerRadius = dp(size / 8).toFloat()
                else -> cornerRadius = dp(size / 3).toFloat()
            }
        }
    }

    private fun addApps() {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(intent, 0)
            .filter { it.activityInfo.packageName != packageName }
            .sortedBy { it.loadLabel(pm).toString().lowercase() }
        val cols = prefs.getInt("cols", 4)
        val grid = GridLayout(this).apply { columnCount = cols }
        val color = Color.parseColor(prefs.getString("color", colors[0]))
        val size = dp(prefs.getInt("size", 56))
        val cellW = resources.displayMetrics.widthPixels / cols - dp(8)

        apps.forEach { ri ->
            val cell = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                setPadding(0, dp(8), 0, dp(8))
            }
            val iconBox = FrameLayout(this).apply {
                background = shapeFor(color)
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }
            val icon = ImageView(this).apply { setImageDrawable(ri.loadIcon(pm)) }
            iconBox.addView(icon, FrameLayout.LayoutParams(size - dp(16), size - dp(16)))
            cell.addView(iconBox, LinearLayout.LayoutParams(size, size))
            cell.addView(TextView(this).apply {
                text = ri.loadLabel(pm)
                setTextColor(Color.WHITE)
                textSize = 11f
                maxLines = 1
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(cellW, -2))
            cell.setOnClickListener {
                val launch = pm.getLaunchIntentForPackage(ri.activityInfo.packageName)
                if (launch != null) startActivity(launch)
            }
            grid.addView(cell, GridLayout.LayoutParams().apply { width = cellW + dp(8) })
        }
        content.addView(grid)
    }

    private fun showSettings() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(10), dp(20), dp(10))
        }
        fun row(title: String, options: List<Pair<String, () -> Unit>>) {
            box.addView(TextView(this).apply { text = title; setPadding(0, dp(12), 0, dp(4)) })
            val r = LinearLayout(this)
            options.forEach { (label, action) ->
                r.addView(Button(this).apply {
                    text = label
                    setOnClickListener { action(); build() }
                })
            }
            val hs = HorizontalScrollView(this)
            hs.addView(r)
            box.addView(hs)
        }
        row("Форма иконок", listOf(
            "Круг" to { prefs.edit().putString("shape", "circle").apply() },
            "Мягкий" to { prefs.edit().putString("shape", "squircle").apply() },
            "Квадрат" to { prefs.edit().putString("shape", "square").apply() }))
        row("Цвет иконок", colors.map { c ->
            "●" to { prefs.edit().putString("color", c).apply() }
        })
        row("Колонок", listOf(3, 4, 5).map { n ->
            "$n" to { prefs.edit().putInt("cols", n).apply() }
        })
        row("Размер иконок", listOf(48, 56, 64, 72).map { n ->
            "$n" to { prefs.edit().putInt("size", n).apply() }
        })
        row("Обои", walls.indices.map { i ->
            "${i + 1}" to { prefs.edit().putInt("wall", i).apply() }
        })
        val sv = ScrollView(this)
        sv.addView(box)
        android.app.AlertDialog.Builder(this)
            .setTitle("Оформление")
            .setView(sv)
            .setPositiveButton("Готово", null)
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { }
}
