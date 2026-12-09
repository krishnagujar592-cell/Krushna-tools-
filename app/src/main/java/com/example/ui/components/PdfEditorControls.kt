package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Approval
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FormatBold
import androidx.compose.material.icons.filled.FormatItalic
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.PanToolAlt
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.AppLanguage
import com.example.model.EditorFontFamily
import com.example.model.EditorStampPreset
import com.example.model.EditorToolMode
import com.example.model.PdfHighlightAnnotation
import com.example.model.PdfStampAnnotation
import com.example.model.PdfTextAnnotation
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalGlassTokens

private val editorTextColors = listOf(
    0xFF14171FL, // Charcoal Black
    0xFF1E3A8AL, // Royal Navy
    0xFFC9312BL, // Crimson Red
    0xFF047857L, // Emerald Green
    0xFFD97706L, // Amber Gold
    0xFF6D28D9L, // Deep Violet
    0xFFFFFFFFL  // Crisp White
)

private val editorHighlightColors = listOf(
    0xFFFFEB3BL, // Sunny Yellow
    0xFF6EE7B7L, // Mint
    0xFF7DD3FCL, // Sky Blue
    0xFFFDA4AFL  // Rose Pink
)

private val editorCoverBgOptions = listOf(
    null to "None",
    0xFFFFFFFFL to "Whiteout",
    0xFFFCFBF5L to "Cream",
    0xFFFEF9C3L to "Note"
)

@Composable
fun PdfEditorContextualInspector(
    activeMode: EditorToolMode,
    selectedText: PdfTextAnnotation?,
    selectedHighlight: PdfHighlightAnnotation?,
    selectedStamp: PdfStampAnnotation?,
    penColorHex: Long,
    penWidthPt: Float,
    highlightColorHex: Long,
    onUpdateText: ((PdfTextAnnotation) -> PdfTextAnnotation) -> Unit,
    onUpdateTextCommitted: ((PdfTextAnnotation) -> PdfTextAnnotation) -> Unit,
    onUpdateHighlight: ((PdfHighlightAnnotation) -> PdfHighlightAnnotation) -> Unit,
    onUpdateStamp: ((PdfStampAnnotation) -> PdfStampAnnotation) -> Unit,
    onAddStamp: (EditorStampPreset) -> Unit,
    onSetPenColor: (Long) -> Unit,
    onSetPenWidth: (Float) -> Unit,
    onSetHighlightColor: (Long) -> Unit,
    onDeleteSelected: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val glass = LocalGlassTokens.current

    val showInspector = selectedText != null ||
        selectedHighlight != null ||
        selectedStamp != null ||
        activeMode == EditorToolMode.DRAW ||
        activeMode == EditorToolMode.STAMP ||
        activeMode == EditorToolMode.HIGHLIGHT

    if (!showInspector) return

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        color = glass.glassDockFill,
        border = BorderStroke(0.85.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when {
                selectedText != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = selectedText.text,
                            onValueChange = { txt -> onUpdateText { it.copy(text = txt) } },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("editor_text_input"),
                            label = {
                                Text(if (lang == AppLanguage.MARATHI) "मजकूर बदला (Edit Text)" else "Edit PDF Text")
                            },
                            maxLines = 3,
                            shape = RoundedCornerShape(14.dp)
                        )
                        IconButton(
                            onClick = onDeleteSelected,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("editor_delete_selected")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete text box",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }

                    // Formatting Row: Bold, Italic, Font Families, Whiteout Cover Patch
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = selectedText.bold,
                            onClick = { onUpdateTextCommitted { it.copy(bold = !it.bold) } },
                            label = { Icon(Icons.Filled.FormatBold, contentDescription = "Bold", modifier = Modifier.size(18.dp)) }
                        )
                        FilterChip(
                            selected = selectedText.italic,
                            onClick = { onUpdateTextCommitted { it.copy(italic = !it.italic) } },
                            label = { Icon(Icons.Filled.FormatItalic, contentDescription = "Italic", modifier = Modifier.size(18.dp)) }
                        )

                        EditorFontFamily.entries.forEach { family ->
                            FilterChip(
                                selected = selectedText.fontFamily == family,
                                onClick = { onUpdateTextCommitted { it.copy(fontFamily = family) } },
                                label = {
                                    Text(if (lang == AppLanguage.MARATHI) family.labelMr else family.labelEn)
                                }
                            )
                        }

                        editorCoverBgOptions.forEach { (bgHex, label) ->
                            FilterChip(
                                selected = selectedText.backgroundColorHex == bgHex,
                                onClick = { onUpdateTextCommitted { it.copy(backgroundColorHex = bgHex) } },
                                label = { Text(label) }
                            )
                        }
                    }

                    // Text Colors & Font Size + Box Width Sliders
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        editorTextColors.forEach { hex ->
                            ColorSwatchDot(
                                color = Color(hex),
                                selected = selectedText.colorHex == hex,
                                onClick = { onUpdateTextCommitted { it.copy(colorHex = hex) } }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "${selectedText.fontSizeSp.toInt()}pt",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = selectedText.fontSizeSp,
                            onValueChange = { sz -> onUpdateText { it.copy(fontSizeSp = sz) } },
                            valueRange = 9f..42f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "W ${(selectedText.widthNorm * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Slider(
                            value = selectedText.widthNorm,
                            onValueChange = { w -> onUpdateText { it.copy(widthNorm = w) } },
                            valueRange = 0.16f..0.92f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                selectedHighlight != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (lang == AppLanguage.MARATHI) "हायलाइट रंग:" else "Highlight:",
                                style = MaterialTheme.typography.labelMedium
                            )
                            editorHighlightColors.forEach { hex ->
                                ColorSwatchDot(
                                    color = Color(hex),
                                    selected = selectedHighlight.colorHex == hex,
                                    onClick = { onSetHighlightColor(hex) }
                                )
                            }
                        }
                        IconButton(onClick = onDeleteSelected, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete highlight", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "Width", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = selectedHighlight.widthNorm,
                            onValueChange = { w -> onUpdateHighlight { it.copy(widthNorm = w) } },
                            valueRange = 0.12f..0.92f,
                            modifier = Modifier.weight(1f)
                        )
                        Text(text = "Height", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = selectedHighlight.heightNorm,
                            onValueChange = { h -> onUpdateHighlight { it.copy(heightNorm = h) } },
                            valueRange = 0.018f..0.12f,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                }

                selectedStamp != null -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = selectedStamp.text,
                            onValueChange = { txt -> onUpdateStamp { it.copy(text = txt.uppercase()) } },
                            label = { Text(if (lang == AppLanguage.MARATHI) "स्टॅम्प मजकूर" else "Stamp Text") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        IconButton(onClick = onDeleteSelected, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete stamp", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(text = "Size", style = MaterialTheme.typography.labelSmall)
                        Slider(
                            value = selectedStamp.scale,
                            onValueChange = { sc -> onUpdateStamp { it.copy(scale = sc) } },
                            valueRange = 0.65f..1.8f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                activeMode == EditorToolMode.DRAW -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "सही / पेन:" else "Pen Ink:",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        editorTextColors.take(5).forEach { hex ->
                            ColorSwatchDot(
                                color = Color(hex),
                                selected = penColorHex == hex,
                                onClick = { onSetPenColor(hex) }
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Slider(
                            value = penWidthPt,
                            onValueChange = onSetPenWidth,
                            valueRange = 1.5f..9f,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                activeMode == EditorToolMode.STAMP -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EditorStampPreset.entries.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(preset.colorHex).copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color(preset.colorHex).copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .clickable { onAddStamp(preset) }
                                    .testTag("stamp_preset_${preset.name.lowercase()}")
                            ) {
                                Text(
                                    text = "+ ${preset.label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(preset.colorHex),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                activeMode == EditorToolMode.HIGHLIGHT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (lang == AppLanguage.MARATHI) "पानावर टॅप करून हायलाइट टाका:" else "Tap page to place highlight:",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        editorHighlightColors.forEach { hex ->
                            ColorSwatchDot(
                                color = Color(hex),
                                selected = highlightColorHex == hex,
                                onClick = { onSetHighlightColor(hex) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PdfEditorBottomToolbar(
    activeMode: EditorToolMode,
    onSelectMode: (EditorToolMode) -> Unit,
    onAddBlankPage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val glass = LocalGlassTokens.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = glass.glassDockFill,
        tonalElevation = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EditorModePill(
                icon = Icons.Filled.TextFields,
                label = if (lang == AppLanguage.MARATHI) "मजकूर" else "Add Text",
                selected = activeMode == EditorToolMode.TEXT,
                testTag = "editor_mode_text",
                onClick = { onSelectMode(EditorToolMode.TEXT) }
            )
            EditorModePill(
                icon = Icons.Filled.AutoFixHigh,
                label = if (lang == AppLanguage.MARATHI) "बदला" else "Replace",
                selected = activeMode == EditorToolMode.REPLACE_COVER,
                testTag = "editor_mode_replace",
                onClick = { onSelectMode(EditorToolMode.REPLACE_COVER) }
            )
            EditorModePill(
                icon = Icons.Filled.BorderColor,
                label = if (lang == AppLanguage.MARATHI) "हायलाइट" else "Highlight",
                selected = activeMode == EditorToolMode.HIGHLIGHT,
                testTag = "editor_mode_highlight",
                onClick = { onSelectMode(EditorToolMode.HIGHLIGHT) }
            )
            EditorModePill(
                icon = Icons.Filled.Draw,
                label = if (lang == AppLanguage.MARATHI) "सही / पेन" else "Sign / Draw",
                selected = activeMode == EditorToolMode.DRAW,
                testTag = "editor_mode_draw",
                onClick = { onSelectMode(EditorToolMode.DRAW) }
            )
            EditorModePill(
                icon = Icons.Filled.Approval,
                label = if (lang == AppLanguage.MARATHI) "स्टॅम्प" else "Stamp",
                selected = activeMode == EditorToolMode.STAMP,
                testTag = "editor_mode_stamp",
                onClick = { onSelectMode(EditorToolMode.STAMP) }
            )
            EditorModePill(
                icon = Icons.Filled.PanToolAlt,
                label = if (lang == AppLanguage.MARATHI) "निवडा" else "Move",
                selected = activeMode == EditorToolMode.SELECT,
                testTag = "editor_mode_select",
                onClick = { onSelectMode(EditorToolMode.SELECT) }
            )
            EditorModePill(
                icon = Icons.Filled.NoteAdd,
                label = if (lang == AppLanguage.MARATHI) "+ पान" else "+ Page",
                selected = false,
                testTag = "editor_add_blank_page",
                onClick = onAddBlankPage
            )
        }
    }
}

@Composable
private fun EditorModePill(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    val container = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    val content = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = container,
        modifier = Modifier
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = content, modifier = Modifier.size(19.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = content,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun ColorSwatchDot(
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                width = if (selected) 2.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = CircleShape
            )
            .clickable(onClick = onClick)
    )
}
