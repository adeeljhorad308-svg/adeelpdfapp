package com.adeelit.pdf.core.common

import java.util.concurrent.ConcurrentHashMap

object PasswordVault {
    private val passwordMap = ConcurrentHashMap<String, CharArray>()

    fun setPassword(key: String, password: String) {
        val old = passwordMap.put(key, password.toCharArray())
        old?.fill('0')
    }

    fun getPassword(key: String): String? {
        val chars = passwordMap[key] ?: return null
        return String(chars)
    }

    fun clearPassword(key: String) {
        val chars = passwordMap.remove(key)
        chars?.fill('0')
    }

    fun clearAll() {
        passwordMap.values.forEach { it.fill('0') }
        passwordMap.clear()
    }
}
