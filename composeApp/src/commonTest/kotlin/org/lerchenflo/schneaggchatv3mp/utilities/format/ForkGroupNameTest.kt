package org.lerchenflo.schneaggchatv3mp.utilities.format

import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import kotlin.test.Test

/** The suggested name of a fork, which the server must accept whatever the parent is called. */
class ForkGroupNameTest {

    private fun assertForkName(parentName: String, expected: String) {
        assertThat(forkGroupName(parentName)).isEqualTo(expected)
        assertThat(validateName(expected)).isNull()
    }

    @Test
    fun `the parent's name gets the suffix`() = assertForkName("Hiking", "Hiking Fork")

    @Test
    fun `a long name is cut to 25 characters`() = assertForkName("x".repeat(25), "x".repeat(20) + " Fork")

    @Test
    fun `a cut at a space leaves only one space`() = assertForkName("x".repeat(19) + " party", "x".repeat(19) + " Fork")

    @Test
    fun `characters that are not allowed are dropped`() = assertForkName("🎉 Party (2026) & more!", "Party 2026 more Fork")

    @Test
    fun `a name without any allowed character becomes Fork`() = assertForkName("🎉🎉", "Fork")
}
