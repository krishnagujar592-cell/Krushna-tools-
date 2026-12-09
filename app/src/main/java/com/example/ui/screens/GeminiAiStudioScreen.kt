package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AiChatMessage
import com.example.ai.PdfAiAnalysis
import com.example.data.ToolCatalog
import com.example.engine.PdfGraphicsHelpers
import com.example.model.PdfTool
import com.example.viewmodel.AiStudioMode
import com.example.viewmodel.AnalysisUiState
import com.example.viewmodel.AttachedInputFile
import com.example.viewmodel.StreamUiState
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiAiStudioScreen(
    mode: AiStudioMode,
    selectedPdf: AttachedInputFile?,
    analysisState: AnalysisUiState,
    chatMessages: List<AiChatMessage>,
    chatStreamState: StreamUiState,
    writerState: StreamUiState,
    translateState: StreamUiState,
    exportedPdf: File?,
    onSelectMode: (AiStudioMode) -> Unit,
    onAttachPdfUri: (android.net.Uri) -> Unit,
    onAttachSamplePdf: () -> Unit,
    onRunAnalysis: () -> Unit,
    onSendChat: (String) -> Unit,
    onClearChat: () -> Unit,
    onGenerateDraft: (String, String) -> Unit,
    onTranslatePdf: (String) -> Unit,
    onExportTextToPdf: (String, String) -> Unit,
    onOpenTool: (PdfTool) -> Unit,
    onPreviewPdf: (File) -> Unit,
    modifier: Modifier = Modifier
) {
    val pdfPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) onAttachPdfUri(uri) }

    var chatInput by remember { mutableStateOf("") }
    var draftTopic by remember { mutableStateOf("Write a crisp project proposal for launching a modern digital PDF tools service.") }
    var draftStyle by remember { mutableStateOf("Business Proposal") }
    var targetLanguage by remember { mutableStateOf("Marathi") }

    val languages = remember { listOf("Marathi", "Hindi", "English", "Spanish", "French", "German", "Japanese") }
    val draftStyles = remember { listOf("Business Proposal", "Formal Letter", "Study Guide", "Resume Summary", "Meeting Brief") }

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("gemini_ai_studio_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Editorial Gemini AI Masthead Card
            Card(
                shape = RoundedCornerShape(22.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF151822), Color(0xFF0E6B74), Color(0xFFC9312B))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0x33FFFFFF)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color(0xFFFFD580),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.ai_studio_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = stringResource(R.string.ai_studio_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = stringResource(R.string.ai_studio_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFEAE6DE)
                        )
                    }
                }
            }

            // Mode Switcher Pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(AiStudioMode.entries) { m ->
                    val selected = mode == m
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectMode(m) },
                        label = { Text(m.label) },
                        modifier = Modifier.testTag("ai_mode_${m.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.secondary,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // PDF Document Selector (shown for Analyze, Ask PDF, Translate)
            if (mode != AiStudioMode.WRITER) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_pick_pdf_btn")
                            ) {
                                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.action_pick_pdf))
                            }
                            OutlinedButton(
                                onClick = onAttachSamplePdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_sample_pdf_btn")
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(stringResource(R.string.action_use_demo_pdf))
                            }
                        }
                        if (selectedPdf != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        Icons.Filled.PictureAsPdf,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = selectedPdf.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${selectedPdf.pageCount} pages • ${PdfGraphicsHelpers.formatBytes(selectedPdf.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Select any PDF from your device, or run directly to analyze our built-in 4-page studio sample.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Active Mode Content
            when (mode) {
                AiStudioMode.ANALYZE -> {
                    val loading = analysisState is AnalysisUiState.Loading
                    Button(
                        onClick = onRunAnalysis,
                        enabled = !loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ai_analyze_run_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.AutoAwesome, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(if (loading) "Analyzing PDF Pages…" else "Analyze PDF with Gemini")
                    }

                    if (loading) {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                        )
                    }

                    when (analysisState) {
                        is AnalysisUiState.Error -> AiErrorBanner(analysisState.message)
                        is AnalysisUiState.Success -> AnalysisResultSection(
                            analysis = analysisState.analysis,
                            onOpenTool = onOpenTool
                        )
                        else -> Unit
                    }
                }

                AiStudioMode.CHAT -> {
                    val quickPrompts = remember {
                        listOf(
                            "Summarize this PDF in 5 bullets",
                            "Summarize in Marathi (मराठी)",
                            "Extract key numbers & dates",
                            "Which PDF Krushna tool should I use next?"
                        )
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(quickPrompts) { prompt ->
                            AssistChip(
                                onClick = { onSendChat(prompt) },
                                label = { Text(prompt, maxLines = 1) }
                            )
                        }
                    }

                    if (chatMessages.isNotEmpty()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Conversation", style = MaterialTheme.typography.titleMedium)
                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = "Clear chat")
                            }
                        }

                        chatMessages.forEach { msg ->
                            ChatBubble(message = msg)
                        }
                    }

                    when (chatStreamState) {
                        is StreamUiState.Loading -> {
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                        is StreamUiState.Streaming -> {
                            ChatBubble(message = AiChatMessage(isUser = false, text = chatStreamState.text))
                        }
                        is StreamUiState.Error -> AiErrorBanner(chatStreamState.message)
                        else -> Unit
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = chatInput,
                            onValueChange = { chatInput = it },
                            placeholder = { Text("Ask anything about your PDF…") },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("ai_chat_input"),
                            shape = RoundedCornerShape(16.dp),
                            maxLines = 3
                        )
                        val busy = chatStreamState is StreamUiState.Loading || chatStreamState is StreamUiState.Streaming
                        IconButton(
                            onClick = {
                                if (chatInput.isNotBlank()) {
                                    val q = chatInput
                                    chatInput = ""
                                    onSendChat(q)
                                }
                            },
                            enabled = !busy && chatInput.isNotBlank(),
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary)
                                .testTag("ai_chat_send_btn")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send prompt",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                AiStudioMode.WRITER -> {
                    Text("Document Style", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(draftStyles) { style ->
                            FilterChip(
                                selected = draftStyle == style,
                                onClick = { draftStyle = style },
                                label = { Text(style) }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = draftTopic,
                        onValueChange = { draftTopic = it },
                        label = { Text("What should Gemini write for your PDF?") },
                        minLines = 3,
                        maxLines = 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_writer_input"),
                        shape = RoundedCornerShape(16.dp)
                    )

                    val busy = writerState is StreamUiState.Loading || writerState is StreamUiState.Streaming
                    Button(
                        onClick = { onGenerateDraft(draftTopic, draftStyle) },
                        enabled = !busy && draftTopic.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ai_writer_run_btn"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Icon(Icons.Filled.Description, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(if (busy) "Writing Document…" else "Generate Draft with Gemini")
                    }

                    StreamOutputPanel(
                        state = writerState,
                        exportTitle = draftStyle,
                        exportedPdf = exportedPdf,
                        onExportPdf = onExportTextToPdf,
                        onPreviewPdf = onPreviewPdf
                    )
                }

                AiStudioMode.TRANSLATE -> {
                    Text("Target Language", style = MaterialTheme.typography.titleMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        languages.forEach { lang ->
                            FilterChip(
                                selected = targetLanguage == lang,
                                onClick = { targetLanguage = lang },
                                label = { Text(lang) }
                            )
                        }
                    }

                    val busy = translateState is StreamUiState.Loading || translateState is StreamUiState.Streaming
                    Button(
                        onClick = { onTranslatePdf(targetLanguage) },
                        enabled = !busy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("ai_translate_run_btn"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                    ) {
                        Icon(Icons.Filled.Translate, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(if (busy) "Translating PDF…" else "Translate PDF to $targetLanguage")
                    }

                    StreamOutputPanel(
                        state = translateState,
                        exportTitle = "Translated ($targetLanguage)",
                        exportedPdf = exportedPdf,
                        onExportPdf = onExportTextToPdf,
                        onPreviewPdf = onPreviewPdf
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnalysisResultSection(
    analysis: PdfAiAnalysis,
    onOpenTool: (PdfTool) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_analysis_result_card"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = analysis.documentTitle,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = analysis.documentType,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = analysis.executiveSummary,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (analysis.keyPoints.isNotEmpty()) {
                Text("Key Takeaways", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                analysis.keyPoints.forEach { pt ->
                    Text("• $pt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            if (analysis.actionItems.isNotEmpty()) {
                Text("Suggested Next Steps", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                analysis.actionItems.forEach { act ->
                    Text("→ $act", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                }
            }

            if (analysis.recommendedToolKeywords.isNotEmpty()) {
                val matchedTools = remember(analysis.recommendedToolKeywords) {
                    analysis.recommendedToolKeywords
                        .mapNotNull { kw -> ToolCatalog.search(kw).firstOrNull() }
                        .distinctBy { it.id }
                        .take(4)
                }
                if (matchedTools.isNotEmpty()) {
                    Text("Recommended Studio Tools", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        matchedTools.forEach { tool ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(tool.category.accentHex).copy(alpha = 0.14f),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onOpenTool(tool) }
                            ) {
                                Text(
                                    text = "${tool.name} →",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(tool.category.accentHex),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreamOutputPanel(
    state: StreamUiState,
    exportTitle: String,
    exportedPdf: File?,
    onExportPdf: (String, String) -> Unit,
    onPreviewPdf: (File) -> Unit
) {
    when (state) {
        is StreamUiState.Idle -> Unit
        is StreamUiState.Loading -> {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
            )
        }
        is StreamUiState.Error -> AiErrorBanner(state.message)
        is StreamUiState.Streaming, is StreamUiState.Success -> {
            val contentText = if (state is StreamUiState.Streaming) state.text else (state as StreamUiState.Success).text
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = contentText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (state is StreamUiState.Success) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = { onExportPdf(exportTitle, contentText) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_export_pdf_btn")
                            ) {
                                Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text("Save as PDF")
                            }
                            if (exportedPdf != null && exportedPdf.exists()) {
                                Button(
                                    onClick = { onPreviewPdf(exportedPdf) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.size(6.dp))
                                    Text("Preview PDF")
                                }
                            }
                        }
                        if (exportedPdf != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Saved to Output Vault: ${exportedPdf.name}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF059669)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatBubble(message: AiChatMessage) {
    val bg = if (message.isUser) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val fg = if (message.isUser) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = bg),
        border = if (message.isUser) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = if (message.isUser) "You" else "Gemini Assistant",
                style = MaterialTheme.typography.labelSmall,
                color = if (message.isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                fontWeight = FontWeight.Bold
            )
            Text(text = message.text, style = MaterialTheme.typography.bodyMedium, color = fg)
        }
    }
}

@Composable
private fun AiErrorBanner(message: String) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_error_banner"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
