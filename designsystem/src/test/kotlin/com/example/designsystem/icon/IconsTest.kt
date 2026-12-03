package com.example.designsystem.icon

import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class IconsTest {
    private val all: List<IconAsset> = Icons::class.java.declaredFields
        .filter { it.type == IconAsset::class.java }
        .map { field ->
            field.isAccessible = true
            field.get(Icons) as IconAsset
        }

    @Test
    fun everyIconParsesInBothStyles() {
        assertEquals(68, all.size)
        all.forEach { icon ->
            assertTrue(icon.outline.root.size > 0)
            assertTrue(icon.filled.root.size > 0)
        }
    }

    @Test
    fun eachStyleIsBuiltOnlyOnce() {
        assertSame(Icons.Play.outline, Icons.Play.outline)
        assertSame(Icons.Play.filled, Icons.Play.filled)
    }
}
