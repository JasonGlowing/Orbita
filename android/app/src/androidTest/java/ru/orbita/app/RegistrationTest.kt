package ru.orbita.app

import android.graphics.Rect
import android.view.View
import android.os.SystemClock
import android.widget.EditText
import android.widget.ScrollView
import androidx.test.core.app.ActivityScenario
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.*
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.*
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import java.util.UUID

class RegistrationTest {
    private val login = "test_" + UUID.randomUUID().toString().take(8)
    private val email = "$login@example.org"
    private val secret = "Orbit123!"
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private lateinit var screen: ActivityScenario<MainActivity>

    // Сразу прокручиваем до нужного элемента, даже когда под полями появились ошибки.
    private fun reveal(id: Int) {
        screen.onActivity { activity ->
            val view = activity.findViewById<View>(id)
            val scroll = generateSequence(view.parent) { it.parent }.filterIsInstance<ScrollView>().first()
            val bounds = Rect(0,0,view.width,view.height)
            scroll.offsetDescendantRectToMyCoords(view, bounds)
            scroll.scrollTo(0, bounds.centerY() - scroll.height / 2)
        }
    }

    private fun fill(id: Int, text: String) {
        reveal(id)
        onView(withId(id)).perform(replaceText(text), closeSoftKeyboard())
    }

    private fun tap(id: Int) {
        reveal(id)
        onView(withId(id)).perform(click())
    }
    private fun expect(text: String) = onView(withText(text)).check(matches(isEnabled()))

    // Ждём результата фонового запроса, не привязываясь к скорости устройства.
    private fun submit() {
        tap(R.id.submit)
        val deadline = SystemClock.uptimeMillis() + 180000
        while (SystemClock.uptimeMillis() < deadline) {
            var ready = false
            screen.onActivity { ready = it.findViewById<android.view.View>(R.id.submit).isEnabled }
            if (ready) return
            SystemClock.sleep(100)
        }
        fail("Ожидание результата превысило 3 минуты")
    }

    @Test fun registrationAndLogin() {
        screen = ActivityScenario.launch(MainActivity::class.java)
        try {
            tap(R.id.submit)
            onView(withId(R.id.name)).check(matches(hasFocus()))
            fill(R.id.name,"Аня1")
            fill(R.id.login,"!")
            fill(R.id.email,"bad")
            fill(R.id.phone,"123")
            fill(R.id.password,"abc")
            fill(R.id.repeat_password,"xyz")
            tap(R.id.submit)
            listOf("Введите имя буквами","3–24 знака, латиница, цифры или _",
                "Пример адреса — anna@example.ru","Введите 11 цифр с +7, 7 или 8",
                "Нужно минимум 8 символов","Пароли не совпадают","Слабый").forEach { expect(it) }

            fill(R.id.name,"Анна")
            fill(R.id.login,login)
            fill(R.id.email,email)
            fill(R.id.phone,"89001234567")
            fill(R.id.password,secret)
            expect("Надёжный")
            for (hidden in listOf(false,true)) {
                tap(R.id.toggle)
                screen.onActivity {
                    val field = it.findViewById<EditText>(R.id.password)
                    assertEquals(hidden,field.transformationMethod != null)
                    assertEquals(secret,field.text.toString())
                }
            }
            fill(R.id.repeat_password,secret)
            submit()
            expect("Регистрация прошла успешно!")
            tap(R.id.submit)
            fill(R.id.login,login.uppercase())
            fill(R.id.password,"wrong123")
            submit()
            expect("Проверьте логин или почту и пароль")
            fill(R.id.password,secret)
            submit()
            expect("Здравствуйте, Анна!")
            tap(R.id.submit)
            fill(R.id.login,email.uppercase())
            fill(R.id.password,secret)
            submit()
            expect("Здравствуйте, Анна!")
            tap(R.id.submit)
            tap(R.id.switch_mode)
            fill(R.id.name,"Анна")
            fill(R.id.login,login.uppercase())
            fill(R.id.email,"second_$email")
            fill(R.id.phone,"79001234567")
            fill(R.id.password,secret)
            fill(R.id.repeat_password,secret)
            submit()
            expect("Логин уже занят")
            fill(R.id.login,"another_$login")
            fill(R.id.email,email.uppercase())
            submit()
            expect("Почта уже используется")
        } finally {
            screen.close()
            Accounts(context).use { db ->
                db.writableDatabase.delete("users","login = ?",arrayOf(login))
            }
        }
    }

    @Test fun sqliteAfterReopen() {
        val other = "b_$login"
        try {
            Accounts(context).use { db ->
                assertNull(db.register("Анна",login,email,"89001234567",secret))
                assertNull(db.register("Олег",other,"b_$email","89001234567",secret))
            }
            Accounts(context).use { db ->
                assertEquals("Анна",db.signIn(email,secret))
                val sql = "SELECT salt,digest FROM users WHERE login IN (?,?)"
                db.readableDatabase.rawQuery(sql,arrayOf(login,other)).use {
                    assertTrue(it.moveToFirst())
                    val salt = it.getBlob(0)
                    val digest = it.getBlob(1)
                    assertEquals(16,salt.size)
                    assertEquals(32,digest.size)
                    assertTrue(it.moveToNext())
                    assertFalse(salt.contentEquals(it.getBlob(0)))
                    assertFalse(digest.contentEquals(it.getBlob(1)))
                }
            }
        } finally {
            Accounts(context).use { db ->
                db.writableDatabase.delete("users","login IN (?,?)",arrayOf(login,other))
            }
        }
    }
}
