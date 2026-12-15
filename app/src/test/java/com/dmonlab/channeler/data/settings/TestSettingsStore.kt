package com.dmonlab.channeler.data.settings

/** In-memory [SettingsKeyValueStore] used by JVM unit tests to verify persistence logic. */
class InMemorySettingsKeyValueStore : SettingsKeyValueStore {

    val strings = mutableMapOf<String, String>()
    val booleans = mutableMapOf<String, Boolean>()
    val ints = mutableMapOf<String, Int>()
    val floats = mutableMapOf<String, Float>()
    val stringSets = mutableMapOf<String, Set<String>>()

    override fun getString(key: String): String? = strings[key]

    override fun getBoolean(key: String, defaultValue: Boolean): Boolean =
        booleans[key] ?: defaultValue

    override fun getInt(key: String, defaultValue: Int): Int = ints[key] ?: defaultValue

    override fun getFloat(key: String, defaultValue: Float): Float = floats[key] ?: defaultValue

    override fun getStringSet(key: String): Set<String>? = stringSets[key]

    override fun putString(key: String, value: String) {
        strings[key] = value
    }

    override fun putBoolean(key: String, value: Boolean) {
        booleans[key] = value
    }

    override fun putInt(key: String, value: Int) {
        ints[key] = value
    }

    override fun putFloat(key: String, value: Float) {
        floats[key] = value
    }

    override fun putStringSet(key: String, value: Set<String>) {
        stringSets[key] = value.toSet()
    }

    override fun remove(key: String) {
        strings.remove(key)
        booleans.remove(key)
        ints.remove(key)
        floats.remove(key)
        stringSets.remove(key)
    }
}
