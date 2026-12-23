package ru.orbita.app

import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.*
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val db by lazy { Accounts(applicationContext) }
    private lateinit var panel: LinearLayout
    private var registration = true

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        form(state?.getBoolean("registration") ?: true)
    }

    override fun onSaveInstanceState(state: Bundle) {
        state.putBoolean("registration", registration)
        super.onSaveInstanceState(state)
    }

    private fun page(large: Boolean) {
        currentFocus?.let {
            getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(it.windowToken,0)
        }
        // Панели Android остаются снаружи прокручиваемой области.
        val root = FrameLayout(this).apply {
            fitsSystemWindows = true
            setBackgroundColor(0xff141441.toInt())
        }
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            isSmoothScrollingEnabled = false
            isVerticalScrollBarEnabled = false
        }
        val column = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.WHITE)
            isFocusableInTouchMode = true
        }
        scroll.addView(column)
        val header = FrameLayout(this)
        header.addView(OrbitSky(this))
        val brand = TextView(this).apply {
            text = "Орбита"
            textSize = 23f
            typeface = font(800)
            setTextColor(Color.WHITE)
            setCompoundDrawablesWithIntrinsicBounds(R.drawable.brand,0,0,0)
            compoundDrawablePadding = dp(8)
            gravity = Gravity.CENTER_VERTICAL
        }
        header.addView(brand, FrameLayout.LayoutParams(-2,-2,Gravity.CENTER_VERTICAL).apply {
            leftMargin = dp(22)
            bottomMargin = dp(12)
        })
        column.addView(header, -1, dp(if (large) 205 else 136))
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(19), dp(22), dp(24))
        }
        val width = if (resources.configuration.screenWidthDp >= 560) dp(560) else -1
        column.addView(panel, width, -2)
        root.addView(scroll)
        setContentView(root)
        column.requestFocus()
    }

    private fun form(register: Boolean) {
        registration = register
        page(!register)
        panel.label(if (register) "Создать аккаунт" else "Войти в аккаунт", 28, 800)
        val row = LinearLayout(this)
        val pair = register && resources.configuration.screenWidthDp >= 365 &&
            resources.configuration.fontScale <= 1.1f
        if (pair) panel.addView(row,-1,-2)
        val parent = if (pair) row else panel
        val name = if (register) Field(parent,R.id.name,"Имя","Анна",R.drawable.person,
            InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_WORDS) {
            if (Validation.name(it)) null else "Введите имя буквами"
        } else null
        val login = Field(parent,R.id.login,if (register) "Логин" else "Логин или почта",
            if (register) "anna_21" else "anna_21 или anna@example.ru",R.drawable.at) {
            if (!register || Validation.login(it)) null else "3–24 знака, латиница, цифры или _"
        }
        if (pair) {
            name?.layoutParams = LinearLayout.LayoutParams(0,-2,1f).apply { marginEnd = dp(12) }
            login.layoutParams = LinearLayout.LayoutParams(0,-2,1f)
        }
        val email = if (register) Field(panel,R.id.email,"Электронная почта","anna@example.ru",
            R.drawable.mail,InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS) {
            if (Validation.email(it)) null else "Пример адреса — anna@example.ru"
        } else null
        val phone = if (register) Field(panel,R.id.phone,"Телефон","+7 (900) 123-45-67",
            R.drawable.phone,InputType.TYPE_CLASS_PHONE) {
            if (Validation.phone(it)) null else "Введите 11 цифр с +7, 7 или 8"
        } else null
        val password = Field(panel,R.id.password,"Пароль",
            if (register) "Минимум 8 символов" else "Введите пароль",R.drawable.lock,SECRET) {
            if (register && it.length < 8) "Нужно минимум 8 символов" else null
        }
        if (register) panel.strengthMeter(password)
        val repeat = if (register) Field(panel,R.id.repeat_password,"Повторите пароль",
            "Введите пароль ещё раз",R.drawable.lock,SECRET) {
            if (it == password.value) null else "Пароли не совпадают"
        } else null
        password.input.watch { if (repeat != null && repeat.value.isNotEmpty()) repeat.validate() }

        val fields = listOfNotNull(name, login, email, phone, password, repeat)
        val notice = panel.label("",14,600,red,12).apply {
            visibility = View.GONE
            accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        }
        fields.forEach { field -> field.input.watch { notice.visibility = View.GONE } }
        val submit = panel.action(if (register) "Зарегистрироваться" else "Войти", R.id.submit)
        val switch = panel.label(if (register) "Уже есть аккаунт?  Войти" else
            "Нет аккаунта?  Зарегистрироваться",15,700,violet).apply {
            id = R.id.switch_mode
            gravity = Gravity.CENTER
            minHeight = dp(54)
            setOnClickListener { form(!register) }
        }
        fields.zipWithNext { field, next -> field.input.nextFocusForwardId = next.input.id }
        fields.last().input.apply {
            imeOptions = EditorInfo.IME_ACTION_DONE
            setOnEditorActionListener { _, action, _ ->
                action == EditorInfo.IME_ACTION_DONE && submit.isEnabled && submit.performClick()
            }
        }

        fun busy(active: Boolean) {
            fields.forEach { it.input.isEnabled = !active }
            submit.isEnabled = !active
            submit.text = when {
                active -> "Проверка…"
                register -> "Зарегистрироваться"
                else -> "Войти"
            }
            switch.isEnabled = !active
        }

        submit.setOnClickListener {
            val errors = fields.filterNot { it.validate() }
            if (errors.isNotEmpty()) {
                val first = errors.first()
                first.input.requestFocus()
                first.post {
                    first.requestRectangleOnScreen(android.graphics.Rect(0,0,first.width,first.height),true)
                }
                return@setOnClickListener
            }
            // Читаем поля в главном потоке. Запросы к базе и PBKDF2 выполняем в фоне.
            val user = login.value
            val pass = password.value
            val person = name?.value.orEmpty()
            val mail = email?.value.orEmpty()
            val number = phone?.value.orEmpty()
            busy(true)
            worker.execute {
                var found: String? = person
                val failure = try {
                    if (register) db.register(person, user, mail, number, pass)
                    else {
                        found = db.signIn(user, pass)
                        if (found == null) "Проверьте логин или почту и пароль" else null
                    }
                } catch (_: Exception) {
                    "Не удалось открыть данные аккаунта. Повторите попытку."
                }
                runOnUiThread {
                    if (isDestroyed || isFinishing) return@runOnUiThread
                    busy(false)
                    when (failure) {
                        null -> success(found.orEmpty(), register)
                        "Логин уже занят" -> {
                            login.showError(failure)
                            login.input.requestFocus()
                        }
                        "Почта уже используется" -> {
                            email?.showError(failure)
                            email?.input?.requestFocus()
                        }
                        else -> {
                            notice.text = failure
                            notice.visibility = View.VISIBLE
                        }
                    }
                }
            }
        }
    }

    private fun success(name: String, created: Boolean) {
        registration = false
        page(true)
        val mark = ImageView(this).apply {
            setImageResource(R.drawable.check)
            setColorFilter(0xff08765a.toInt())
            background = box(0xffdef8ed.toInt(),36)
            setPadding(dp(14),dp(14),dp(14),dp(14))
        }
        panel.addView(mark,LinearLayout.LayoutParams(dp(68),dp(68)).apply {
            gravity = Gravity.CENTER_HORIZONTAL
            topMargin = dp(26)
        })
        panel.label(if (created) "Регистрация прошла успешно!" else "Здравствуйте, $name!",
            26,800,ink,18).gravity = Gravity.CENTER
        panel.label(if (created) "$name, ваш аккаунт создан на этом устройстве."
            else "Вы вошли в аккаунт на этом устройстве.",16,500,muted,10).gravity = Gravity.CENTER
        panel.action("Выйти",R.id.submit).setOnClickListener { form(false) }
    }

    override fun onDestroy() {
        worker.execute { db.close() }
        worker.shutdown()
        super.onDestroy()
    }
}
