package ru.orbita.app

object Validation {
    fun login(value: String) = value.matches(Regex("[a-zA-Z0-9_]{3,24}"))

    fun phone(value: String): Boolean {
        val compact = value.replace(Regex("[ -]"), "")
        return compact.matches(Regex("""(?:\+7|7|8)(?:\(\d{3}\)|\d{3})\d{7}"""))
    }

    fun name(value: String) = value.matches(Regex("""\p{L}+(?:[ ’'-]\p{L}+)*"""))

    fun email(value: String): Boolean {
        val parts = value.split('@')
        if (parts.size != 2 || value.length > 254) return false
        val (local, domain) = parts
        if (local.length !in 1..64 || !local.split('.').all {
                it.matches(Regex("[A-Za-z0-9_+%-]+"))
            }) return false
        val labels = domain.split('.')
        return labels.size >= 2 && labels.last().matches(Regex("[a-zA-Z]{2,63}")) &&
            labels.all { it.matches(Regex("[a-zA-Z0-9-]{1,63}")) &&
                !it.startsWith('-') && !it.endsWith('-') }
    }

    fun strength(password: String): Int {
        if (password.isEmpty()) return 0
        if (password.length < 8 || password.toSet().size < 4) return 1
        val criteria = listOf(
            password.any { it.isUpperCase() },
            password.any { it.isLowerCase() },
            password.any { it.isDigit() },
            password.any { !it.isLetterOrDigit() },
            password.length >= 12
        )
        return criteria.count { it }.coerceIn(1, 4)
    }
}
