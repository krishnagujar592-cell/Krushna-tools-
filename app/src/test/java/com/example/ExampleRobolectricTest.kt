package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.ToolCatalog
import com.example.model.ToolCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `app name matches PDF Krushna Tools`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("PDF Krushna Tools", appName)
    }

    @Test
    fun `catalog contains exactly 200 unique tools across 10 categories`() {
        val all = ToolCatalog.allTools
        assertEquals(200, all.size)
        assertEquals(200, all.map { it.id }.distinct().size)
        assertEquals((1..200).toList(), all.map { it.number })
        assertEquals(10, ToolCategory.entries.size)
        ToolCategory.entries.forEach { cat ->
            assertEquals(20, ToolCatalog.byCategory(cat).size)
        }
    }

    @Test
    fun `catalog search finds tools by keyword and number`() {
        assertTrue(ToolCatalog.search("merge").any { it.id == "org_merge" })
        assertTrue(ToolCatalog.search("dark mode").any { it.id == "flt_dark_mode" })
        assertTrue(ToolCatalog.search("200").any { it.number == 200 })
    }
}
