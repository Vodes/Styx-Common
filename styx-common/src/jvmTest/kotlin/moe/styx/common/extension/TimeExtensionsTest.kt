package moe.styx.common.extension

import kotlin.test.Test
import kotlin.test.assertTrue

class TimeExtensionsTest {
    @Test
    fun formatsDateWithKtorRuntimeDependencies() {
        assertTrue(0L.toDateString().isNotBlank())
    }
}
