package ru.home.air

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.InputType
import android.view.*
import android.widget.*
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

class Setup : Activity() {
    private lateinit var body: LinearLayout
    private lateinit var feedback: TextView
    private val store by lazy { Store(this) }
    private val ink get() = getColor(R.color.ink)
    private fun dp(value: Int) = (value*resources.displayMetrics.density).toInt()
    private var busy = false
    private val controls = mutableListOf<View>()

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        window.setDecorFitsSystemWindows(false)
        val scroll = ScrollView(this)
        scroll.setOnApplyWindowInsetsListener { v, insets ->
            val bars = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
            v.setPadding(bars.left,bars.top,bars.right,bars.bottom)
            insets
        }
        body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24),dp(32),dp(24),dp(36))
        }
        scroll.addView(body)
        setContentView(scroll)
        screen()
    }
    private fun add(view: View, top: Int) {
        body.addView(view,LinearLayout.LayoutParams(-1,-2).apply { topMargin=dp(top) })
    }
    private fun label(value: String, size: Int=16, top: Int=12) =
        TextView(this).apply {
            text=value
            textSize=size.toFloat()
            setTextColor(ink)
            setLineSpacing(0f,1.08f)
            add(this,top)
        }
    private fun field(title: String) = EditText(this).apply {
        hint=title
        isSingleLine=true
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        isSaveEnabled=false
        importantForAutofill=View.IMPORTANT_FOR_AUTOFILL_NO
        setTextColor(ink)
        setHintTextColor(ink)
        setPadding(dp(12),dp(14),dp(12),dp(14))
        controls.add(this)
        add(this,12)
    }
    private fun button(title: String, primary: Boolean=false, action: ()->Unit) {
        val b = Button(this).apply {
            isAllCaps=false
            text=title
            textSize=16f
            minHeight=dp(52)
            background=GradientDrawable().apply {
                cornerRadius=dp(27).toFloat()
                setColor(if(primary) ink else getColor(R.color.line))
            }
            backgroundTintList=null
            setTextColor(if(primary) getColor(R.color.panel) else ink)
            setOnClickListener { if(!busy) action() }
        }
        controls.add(b)
        add(b,14)
    }
    private fun lock(value: Boolean) {
        busy=value
        controls.forEach { it.isEnabled=!value; it.alpha=if(value) 0.6f else 1f }
    }
    private fun <T> task(block: ()->T, done: (T)->Unit) {
        lock(true)
        feedback.text="Подождите…"
        io.execute {
            val result=runCatching(block)
            runOnUiThread {
                if (!isDestroyed && !isFinishing) {
                    lock(false)
                    feedback.text=""
                    result.onSuccess(done).onFailure {
                        feedback.text=if(it is Exception) message(it) else "Ошибка подключения"
                    }
                }
            }
        }
    }
    private fun keep(auth: JSONObject, selected: Reading) {
        task({
            store.save(auth,selected)
            ClimateWidget.draw(this)
            ClimateWidget.schedule(this)
        }) { screen() }
    }
    private fun screen(change: Boolean=false) {
        body.removeAllViews()
        controls.clear()
        label("Микроклимат дома",28,0)
        val r=store.current
        if (!change && r != null && store.connected) {
            label(r.name,20,20)
            label("${r.temp}    ${r.rh}    ${r.co2 ?: "—"} ppm",24)
            label(store.error ?: r.air().title)
            val date=if(r.observed>0) DateTimeFormatter.ofPattern("dd.MM · HH:mm")
                .withZone(ZoneId.systemDefault()).format(Instant.ofEpochSecond(r.observed)) else "—"
            label("Измерение $date   ·   Заряд ${r.charge}",14)
            val manager=AppWidgetManager.getInstance(this)
            val component=ComponentName(this,ClimateWidget::class.java)
            button("Добавить виджет",true) {
                if (!manager.isRequestPinAppWidgetSupported || !manager.requestPinAppWidget(component,null,null))
                    feedback.text="Удерживай рабочий стол → Виджеты → Микроклимат."
            }
            button("Обновить показания") {
                task({
                    try { store.refresh() }
                    catch(e: Exception) { store.fail(message(e)) }
                    ClimateWidget.draw(this)
                }) { screen() }
            }
            button("Сменить подключение") { screen(true) }
            button("Удалить данные с телефона") {
                AlertDialog.Builder(this).setMessage("Удалить ключи и показания с телефона? Датчик останется в Qingping.")
                    .setNegativeButton("Отмена",null).setPositiveButton("Удалить") { _,_ ->
                        task({
                            ClimateWidget.cancel(this)
                            store.clear()
                            ClimateWidget.draw(this)
                        }) { screen() }
                    }.show()
            }
            feedback=label("")
            label("Индикатор CO₂",18)
            label("До 800 ppm — зелёный\n800–1199 ppm — жёлтый\nОт 1200 ppm — красный\nСерый — нет свежих данных",14)
        } else {
            label("Подключение Qingping",20,22)
            label("Введи ключи из раздела Permission Management на developer.qingping.co. Они хранятся на телефоне в зашифрованном виде.",15)
            val key=field("App Key")
            val secret=field("App Secret")
            button("Подключить датчик",true) {
                val k=key.text.toString().trim()
                val s=secret.text.toString().trim()
                if(k.isBlank() || s.isBlank()) {
                    feedback.text="Заполни оба поля"
                } else {
                    val auth=JSONObject().put("key",k).put("secret",s)
                    task({ Qingping.fetch(auth) }) { list ->
                        if (list.size==1) keep(auth,list.first())
                        else AlertDialog.Builder(this).setTitle("Выбери датчик")
                            .setItems(list.map { "${it.name} · ${it.id.takeLast(4)}" }.toTypedArray())
                            { _,i -> keep(auth,list[i]) }.show()
                    }
                }
            }
            feedback=label("")
            if(change) button("Отмена") { screen() }
        }
    }
}
