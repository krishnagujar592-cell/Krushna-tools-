package com.example.data

import com.example.model.PdfTool
import com.example.model.ToolCategory

object ToolCatalog {
    val allTools: List<PdfTool> = ToolCatalogPart1.tools + ToolCatalogPart2.tools

    val featuredTools: List<PdfTool> = allTools.filter { it.featured }

    fun findById(id: String): PdfTool? = allTools.firstOrNull { it.id == id }

    fun byCategory(category: ToolCategory): List<PdfTool> =
        allTools.filter { it.category == category }

    fun search(query: String, category: ToolCategory? = null): List<PdfTool> {
        val base = if (category == null) allTools else byCategory(category)
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) return base
        return base.filter { tool ->
            tool.name.lowercase().contains(trimmed) ||
                tool.shortDesc.lowercase().contains(trimmed) ||
                tool.category.title.lowercase().contains(trimmed) ||
                tool.number.toString() == trimmed ||
                (tool.badge?.lowercase()?.contains(trimmed) == true)
        }
    }
}
