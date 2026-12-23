package ru.orbita.app

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.*
import android.text.method.PasswordTransformationMethod
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.*

internal const val ink = 0xff191b38.toInt()
internal const val violet = 0xff6149e8.toInt()
internal const val muted = 0xff686e87.toInt()
internal const val red = 0xffb72344.toInt()

internal fun Context.dp(n: Int) = (n * resources.displayMetrics.density + .5f).toInt()
internal fun Context.box(fill: Int, radius: Int) = GradientDrawable().apply {
    cornerRadius = dp(radius).toFloat()
    setColor(fill)
}

internal fun Context.font(weight: Int): Typeface {
    val font = resources.getFont(R.font.manrope)
    return if (android.os.Build.VERSION.SDK_INT >= 28) Typeface.create(font, weight, false)
    else Typeface.create(font, if (weight >= 600) Typeface.BOLD else Typeface.NORMAL)
}

internal fun LinearLayout.label(value: String, size: Int, weight: Int = 500,
                                color: Int = ink, top: Int = 0) = TextView(context).also {
    it.text = value
    it.textSize = size.toFloat()
    it.typeface = context.font(weight)
    it.setTextColor(color)
    it.includeFontPadding = false
    it.setPadding(0, context.dp(top), 0, 0)
    addView(it, -1, -2)
}

internal fun LinearLayout.action(value: String, key: Int) = Button(context).also {
    it.id = key
    it.text = value
    it.isAllCaps = false
    it.textSize = 16f
    it.typeface = context.font(800)
    it.setTextColor(Color.WHITE)
    it.background = RippleDrawable(ColorStateList.valueOf(0x33ffffff),
        context.box(violet, 15), null)
    it.minHeight = context.dp(54)
    it.setPadding(0, context.dp(12), 0, context.dp(12))
    addView(it, LinearLayout.LayoutParams(-1,-2).apply { topMargin = context.dp(20) })
}

internal fun EditText.watch(change: (String) -> Unit) {
    addTextChangedListener(object : TextWatcher {
        override fun afterTextChanged(s: Editable) = change(s.toString())
        override fun beforeTextChanged(s: CharSequence, start: Int, count: Int, after: Int) {}
        override fun onTextChanged(s: CharSequence, start: Int, before: Int, count: Int) {}
    })
}

internal const val SECRET = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD

/** Подпись, поле ввода и сообщение всегда остаются рядом. */
internal class Field(
    parent: LinearLayout, key: Int, title: String, hintText: String, icon: Int,
    type: Int = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS,
    private val rule: (String) -> String? = { null }
) : LinearLayout(parent.context) {
    val input = EditText(context)
    private val control = LinearLayout(context)
    private val error: TextView
    val value get() = input.text.toString().let { if (typeIsPassword) it else it.trim() }
    private val typeIsPassword = type == SECRET

    init {
        orientation = VERTICAL
        parent.addView(this, LayoutParams(-1,-2))
        label(title, 14, 700, top = 13).labelFor = key
        control.gravity = Gravity.CENTER_VERTICAL
        addView(control, LayoutParams(-1,-2).apply { topMargin = context.dp(6) })
        input.apply {
            id = key
            hint = hintText
            inputType = type
            setSingleLine()
            imeOptions = EditorInfo.IME_ACTION_NEXT or EditorInfo.IME_FLAG_NO_EXTRACT_UI
            filters = arrayOf(InputFilter.LengthFilter(254))
            textSize = 15f
            typeface = context.font(500)
            setTextColor(ink)
            setHintTextColor(0xff7c8199.toInt())
            background = null
            setCompoundDrawablesRelativeWithIntrinsicBounds(icon,0,0,0)
            compoundDrawablePadding = context.dp(9)
            minHeight = context.dp(49)
            setPadding(context.dp(13), context.dp(10), context.dp(5), context.dp(10))
            // Пароль не попадает в сохранённое состояние Activity.
            isSaveEnabled = !typeIsPassword
        }
        control.addView(input, LayoutParams(0,-2,1f))
        if (typeIsPassword) addEye(key)
        error = label("", 13, 600, red, 4)
        error.visibility = GONE
        error.accessibilityLiveRegion = ACCESSIBILITY_LIVE_REGION_POLITE
        input.setOnFocusChangeListener { _, focused ->
            if (!focused && value.isNotEmpty() && error.visibility != VISIBLE) validate()
            outline()
        }
        input.watch { if (error.visibility == VISIBLE) validate() }
        outline()
    }

    private fun addEye(key: Int) {
        val eye = ImageButton(context)
        eye.id = if (key == R.id.password) R.id.toggle else View.generateViewId()
        eye.background = null
        fun show(visible: Boolean) {
            val cursor = input.selectionEnd.coerceAtLeast(0)
            input.transformationMethod = if (visible) null else PasswordTransformationMethod.getInstance()
            input.setSelection(cursor)
            eye.contentDescription = if (visible) "Скрыть пароль" else "Показать пароль"
            eye.setImageResource(if (visible) R.drawable.hide else R.drawable.eye)
        }
        show(false)
        eye.setOnClickListener { show(input.transformationMethod != null) }
        control.addView(eye, context.dp(48), context.dp(48))
    }

    private fun outline() {
        val color = when {
            error.visibility == VISIBLE -> red
            input.hasFocus() -> violet
            else -> 0xffdbdeec.toInt()
        }
        control.background = context.box(0xfffcfcff.toInt(), 13).apply {
            setStroke(context.dp(1),color)
        }
    }

    fun showError(message: String?) {
        error.text = message
        error.visibility = if (message == null) GONE else VISIBLE
        outline()
    }

    fun validate(): Boolean {
        val message = if (value.isBlank()) "Заполните поле" else rule(value)
        showError(message)
        return message == null
    }
}

internal fun LinearLayout.strengthMeter(password: Field) {
    val row = LinearLayout(context)
    row.gravity = Gravity.CENTER_VERTICAL
    addView(row, LinearLayout.LayoutParams(-1,-2).apply { topMargin = context.dp(7) })
    val bars = List(4) {
        View(context).also {
            row.addView(it, LinearLayout.LayoutParams(0,context.dp(5),1f).apply {
                marginEnd = context.dp(5)
            })
        }
    }
    val status = row.label("",12,600)
    status.layoutParams.width = -2
    status.setPadding(context.dp(5),0,0,0)
    val levels = listOf("Надёжность пароля","Слабый","Средний","Хороший","Надёжный")
    val colors = listOf(muted,red,0xffac6100.toInt(),0xff385bcc.toInt(),0xff08765a.toInt())
    fun update(value: String) {
        val score = Validation.strength(value)
        status.text = levels[score]
        status.setTextColor(colors[score])
        bars.forEachIndexed { index, bar ->
            bar.background = context.box(if (index < score) colors[score] else 0xffe6e7f2.toInt(), 4)
        }
    }
    update("")
    password.input.watch(::update)
}
