package ru.orbita.app

import org.junit.Assert.*
import org.junit.Test

class ValidationTest {
    @Test fun names() {
        listOf("Ольга", "Анна-Мария", "O'Neil", "Мария Анна").forEach { assertTrue(Validation.name(it)) }
        listOf("", "Маша2", "-Анна", "Анна--Мария").forEach { assertFalse(Validation.name(it)) }
    }

    @Test fun logins() {
        listOf("a_2", "A".repeat(24)).forEach { assertTrue(Validation.login(it)) }
        listOf("ab", "A".repeat(25), "макс", "a b", "a@b").forEach { assertFalse(Validation.login(it)) }
    }

    @Test fun emails() {
        assertTrue(Validation.email("a.b+test@sub.example.org"))
        listOf("a@b", "a..b@mail.ru", "a@b..ru", "a@-b.ru", "@mail.ru", "a b@c.ru")
            .forEach { assertFalse(Validation.email(it)) }
    }

    @Test fun phones() {
        listOf("+7 (900) 123-45-67", "89001234567", "79001234567").forEach { assertTrue(Validation.phone(it)) }
        listOf("123", "8900abc4567", "+7(9001234567", "+19001234567").forEach { assertFalse(Validation.phone(it)) }
    }

    @Test fun strength() {
        assertEquals(listOf(0,1,1,2,3,4), listOf("", "Ab1!", "aaaaaaaa",
            "orbit123", "Orbit123", "Orbit123!").map(Validation::strength))
    }
}
