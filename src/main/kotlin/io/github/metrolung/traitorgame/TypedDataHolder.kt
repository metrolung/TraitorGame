package io.github.metrolung.traitorgame

import net.kyori.adventure.key.Key


class ClassKey<T>(
    val cls: Class<T>,
    val key: Key,
)

inline fun <reified T>ClassKey(key: Key) = ClassKey(T::class.java, key)

class TypedDataHolder {

    val backing = mutableMapOf<Key, Any?>()

    operator fun <T> set(classKey: ClassKey<T>, value: T) {
        backing[classKey.key] = value
    }

    operator fun <T> get(classKey: ClassKey<T>): T? {
        val value = backing[classKey.key]
        return classKey.cls.cast(value)
    }

    fun <T> remove(classKey: ClassKey<T>): T? {
        val value = backing.remove(classKey.key)
        return classKey.cls.cast(value)
    }


    fun <T> getOrPut(classKey: ClassKey<T>, default: () -> T): T {
        val value = backing[classKey.key]
        if (value == null) {
            val default = default()
            backing[classKey.key] = default
            return default
        } else {
            return classKey.cls.cast(value)
        }
    }

    fun <T> getOrPut(classKey: ClassKey<T>, default: T): T {
        val value = backing[classKey.key]
        if (value == null) {
            val default = default
            backing[classKey.key] = default
            return default
        } else {
            return classKey.cls.cast(value)
        }
    }

    fun hasFlag(classKey: ClassKey<Boolean>): Boolean {
        val value = backing[classKey.key]
        if (value == null) {
            return false
        } else {
            return classKey.cls.cast(value)
        }
    }

    fun addFlag(classKey: ClassKey<Boolean>) {
        backing[classKey.key] = true
    }

    fun <T> getOrDefault(classKey: ClassKey<T>, default: () -> T): T {
        val value = backing[classKey.key]
        if (value == null) {
            return default()
        } else {
            return classKey.cls.cast(value)
        }
    }

    fun <T> getOrDefault(classKey: ClassKey<T>, default: T): T {
        val value = backing[classKey.key]
        if (value == null) {
            return default
        } else {
            return classKey.cls.cast(value)
        }
    }

}