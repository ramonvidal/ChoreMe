package com.choreme.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class MemberTest {
    @Test
    fun `the parents are picked out by role`() {
        val family = listOf(Member("mom", "Mom", Role.PARENT), Member("leo", "Leo", Role.KID), Member("dad", "Dad", Role.PARENT))
        assertEquals(setOf("mom", "dad"), family.parentIds())
        assertEquals(emptySet<String>(), listOf(Member("leo", "Leo", Role.KID)).parentIds())
    }
}
