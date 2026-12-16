package dev.yimura.ember.apps

import org.junit.Assert.assertEquals
import org.junit.Test

class AlphaIndexTest {
    private val labels = listOf("4411", "Airbnb", "Amazon", "Brave", "Camera", "Zoom")

    @Test
    fun `letters outside A to Z file under the other bucket`() {
        assertEquals(AlphaIndex.OTHER, AlphaIndex.letterFor("4411"))
        assertEquals(AlphaIndex.OTHER, AlphaIndex.letterFor("  "))
        assertEquals('A', AlphaIndex.letterFor("airbnb"))
    }

    @Test
    fun `sections list each letter once with its first index`() {
        assertEquals(listOf('#' to 0, 'A' to 1, 'B' to 3, 'C' to 4, 'Z' to 5), AlphaIndex.sections(labels))
    }

    @Test
    fun `a present letter jumps to its own section`() {
        val sections = AlphaIndex.sections(labels)
        assertEquals(3, AlphaIndex.targetFor('B', sections, labels.lastIndex))
    }

    @Test
    fun `a missing letter jumps to the next letter that exists`() {
        val sections = AlphaIndex.sections(labels)
        assertEquals(5, AlphaIndex.targetFor('M', sections, labels.lastIndex))
    }

    @Test
    fun `a letter past the last section lands on the end`() {
        val sections = AlphaIndex.sections(listOf("Airbnb", "Brave"))
        assertEquals(1, AlphaIndex.targetFor('Y', sections, 1))
    }
}
