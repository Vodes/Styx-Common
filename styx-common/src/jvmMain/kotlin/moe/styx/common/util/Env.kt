package moe.styx.common.util

fun getEnvString(env: String, default: String): String = runCatching { System.getenv(env) }.getOrNull()?.let { it.ifBlank { null } } ?: default

fun getEnvBool(env: String, default: Boolean): Boolean = runCatching {
    System.getenv(env)
}.getOrNull()?.let { it.ifBlank { null } }?.toBoolean() ?: default

fun getEnvDouble(env: String, default: Double): Double = runCatching {
    System.getenv(env)
}.getOrNull()?.let { it.ifBlank { null } }?.toDoubleOrNull() ?: default

fun getEnvInt(env: String, default: Int): Int = runCatching { System.getenv(env) }.getOrNull()?.let { it.ifBlank { null } }?.toIntOrNull() ?: default

fun getEnvFloat(env: String, default: Float): Float = runCatching {
    System.getenv(env)
}.getOrNull()?.let { it.ifBlank { null } }?.toFloatOrNull() ?: default
