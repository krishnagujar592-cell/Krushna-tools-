package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.WarningAmber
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.components.LuxuryGlassCard
import com.example.ui.theme.LocalStudioStrings
import com.example.viewmodel.AiStudioMode
import com.example.viewmodel.AnalysisUiState
import com.example.viewmodel.AttachedInputFile
import com.example.viewmodel.StreamUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GeminiAiStudioScreen(
    mode: AiStudioMode,
    selectedPdf: AttachedInputFile?,
    scanOutputLanguage: String,
    analysisState: AnalysisUiState,
    chatMessages: List<AiChatMessage>,
    chatStreamState: StreamUiState,
    writerState: StreamUiState,
    translateState: StreamUiState,
    exportedPdf: File?,
    onSelectMode: (AiStudioMode) -> Unit,
    onSelectScanLanguage: (String) -> Unit,
    onAttachPdfUri: (android.net.Uri) -> Unit,
    onAttachSamplePdf: () -> Unit,
    onRunAnalysis: () -> Unit,
    onExportScanReport: (PdfAiAnalysis) -> Unit,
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

    val scanLangs = remember { listOf("English", "Marathi", "Hindi") }
    val languages = remember { listOf("Marathi", "Hindi", "English", "Spanish", "French", "German", "Japanese") }
    val draftStyles = remember { listOf("Business Proposal", "Formal Letter", "Study Guide", "Resume Summary", "Meeting Brief") }
    val strings = LocalStudioStrings.current

    var pageThumb by remember(selectedPdf?.localFile?.absolutePath) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(selectedPdf?.localFile?.absolutePath) {
        val file = selectedPdf?.localFile
        pageThumb = if (file != null && file.exists()) {
            withContext(Dispatchers.IO) {
                runCatching { PdfGraphicsHelpers.renderSinglePage(file, 0, 0.9f) }.getOrNull()
            }
        } else null
    }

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
                .padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Luxury AI Scanner Masthead
            Card(
                shape = RoundedCornerShape(24.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF121622), Color(0xFF0E6B74), Color(0xFFC9312B))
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
                                    imageVector = Icons.Filled.DocumentScanner,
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
                            text = strings.aiTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Text(
                            text = strings.aiSubtitle,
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

            // PDF Document Selector (shown for AI Scan, Ask Assistant, Translate)
            if (mode != AiStudioMode.WRITER) {
                LuxuryGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 20.dp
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
                                Text(strings.pickPdf)
                            }
                            OutlinedButton(
                                onClick = onAttachSamplePdf,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("ai_sample_pdf_btn")
                            ) {
                                Icon(Icons.Filled.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(strings.useSamplePdf)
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
                                    com.example.ui.components.CustomPdfLogoIcon(
                                        modifier = Modifier.size(24.dp)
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
                                text = "Select any PDF from your device, or tap Scan directly to inspect our built-in 4-page studio sample.",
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
                    // Output Language Selector for All-Details Report
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Explain in:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        scanLangs.forEach { lang ->
                            FilterChip(
                                selected = scanOutputLanguage == lang,
                                onClick = { onSelectScanLanguage(lang) },
                                label = {
                                    Text(
                                        when (lang) {
                                            "Marathi" -> "मराठी"
                                            "Hindi" -> "हिंदी"
                                            else -> "English"
                                        }
                                    )
                                },
                                modifier = Modifier.testTag("ai_scan_lang_${lang.lowercase()}")
                            )
                        }
                    }

                    val loading = analysisState is AnalysisUiState.Loading
                    Button(
                        onClick = onRunAnalysis,
                        enabled = !loading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("ai_analyze_run_btn"),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Filled.DocumentScanner, contentDescription = null)
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (loading) "Scanning All Pages with AI…" else strings.aiAnalyzeBtn,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }

                    if (loading) {
                        AnimatedLaserScanCard(previewBmp = pageThumb)
                    }

                    when (analysisState) {
                        is AnalysisUiState.Error -> AiErrorBanner(analysisState.message)
                        is AnalysisUiState.Success -> DeepScanAllDetailsSection(
                            analysis = analysisState.analysis,
                            exportedPdf = exportedPdf,
                            onAskFollowUp = {
                                onSelectMode(AiStudioMode.CHAT)
                            },
                            onExportReport = { onExportScanReport(analysisState.analysis) },
                            onPreviewPdf = onPreviewPdf,
                            onOpenTool = onOpenTool
                        )
                        else -> Unit
                    }
                }

                AiStudioMode.CHAT -> {
                    val quickPrompts = remember {
                        listOf(
                            "Explain every detail in Marathi (मराठी)",
                            "List all dates, names & amounts",
                            "Summarize each page clearly",
                            "Are there any important terms or deadlines?"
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
                            Text("AI Assistant Chat", style = MaterialTheme.typography.titleMedium)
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
                            placeholder = { Text("Ask AI Assistant about this PDF…") },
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
                        Text(if (busy) "Writing Document…" else strings.aiDraftBtn)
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
                        Text(if (busy) "Translating PDF…" else "${strings.aiTranslateBtn} ($targetLanguage)")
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

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

/**
 * Animated AI Laser Scanner visual overlay shown while Gemini reads the PDF pages.
 */
@Composable
private fun AnimatedLaserScanCard(previewBmp: Bitmap?) {
    val infinite = rememberInfiniteTransition(label = "laser_scan")
    val progress by infinite.animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "laser_y"
    )

    LuxuryGlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_laser_scan_card"),
        cornerRadius = 22.dp,
        accentTint = Color(0xFF0E6B74)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141824)),
                contentAlignment = Alignment.Center
            ) {
                if (previewBmp != null) {
                    Image(
                        bitmap = previewBmp.asImageBitmap(),
                        contentDescription = "Scanning PDF page",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.DocumentScanner,
                        contentDescription = null,
                        tint = Color(0xFF47D7E3),
                        modifier = Modifier.size(56.dp)
                    )
                }

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val y = size.height * progress
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color(0x5547D7E3), Color.Transparent),
                            startY = (y - 36f).coerceAtLeast(0f),
                            endY = (y + 36f).coerceAtMost(size.height)
                        )
                    )
                    drawLine(
                        color = Color(0xFF47D7E3),
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 4f
                    )
                }
            }

            Text(
                text = "AI Assistant is scanning text, tables, dates, figures & pages…",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeepScanAllDetailsSection(
    analysis: PdfAiAnalysis,
    exportedPdf: File?,
    onAskFollowUp: () -> Unit,
    onExportReport: () -> Unit,
    onPreviewPdf: (File) -> Unit,
    onOpenTool: (PdfTool) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_analysis_result_card"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Overview & Badges Glass Card
        LuxuryGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 22.dp,
            accentTint = Color(0xFF0E6B74)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.FactCheck, contentDescription = null, tint = Color(0xFF059669))
                    Text(
                        text = analysis.documentTitle,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f)
                    )
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DetailMetaPill(analysis.documentType, MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    DetailMetaPill("${analysis.pagesScanned} Pages Scanned", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    DetailMetaPill(analysis.languageDetected, MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                }

                Text(
                    text = analysis.executiveSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = onAskFollowUp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_scan_ask_followup_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Ask AI")
                    }
                    Button(
                        onClick = onExportReport,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_scan_export_pdf_btn")
                    ) {
                        com.example.ui.components.CustomPdfLogoIcon(modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text("Save PDF")
                    }
                }

                if (exportedPdf != null && exportedPdf.exists()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = Color(0xFF059669), modifier = Modifier.size(16.dp))
                            Text(
                                text = "Saved: ${exportedPdf.name}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF059669),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(onClick = { onPreviewPdf(exportedPdf) }) {
                            Icon(Icons.Filled.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.size(4.dp))
                            Text("Preview")
                        }
                    }
                }
            }
        }

        // 2. Extracted Key-Value Details Card
        if (analysis.extractedFields.isNotEmpty()) {
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Extracted Details & Entities (${analysis.extractedFields.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    analysis.extractedFields.forEach { field ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = field.label.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.secondary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = field.value,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Page-by-Page Full Breakdown Card
        if (analysis.pageByPageBreakdown.isNotEmpty()) {
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 20.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Page-by-Page Breakdown",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    analysis.pageByPageBreakdown.forEach { pageItem ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary
                                    ) {
                                        Text(
                                            text = "P${pageItem.pageNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                    Text(
                                        text = pageItem.heading,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Text(
                                    text = pageItem.details,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Key Takeaways, Alerts & Next Steps
        LuxuryGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 20.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (analysis.keyPoints.isNotEmpty()) {
                    Text("Key Highlights", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    analysis.keyPoints.forEach { pt ->
                        Text("• $pt", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                if (analysis.warningsOrDeadlines.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Filled.WarningAmber, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(18.dp))
                        Text("Important Alerts & Deadlines", style = MaterialTheme.typography.titleSmall, color = Color(0xFFD97706))
                    }
                    analysis.warningsOrDeadlines.forEach { w ->
                        Text("⚠ $w", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    }
                }

                if (analysis.actionItems.isNotEmpty()) {
                    Text("Recommended Next Steps", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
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
                        Text("Suggested Studio Tools", style = MaterialTheme.typography.titleSmall)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            matchedTools.forEach { tool ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(tool.category.accentHex).copy(alpha = 0.16f),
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
}

@Composable
private fun DetailMetaPill(text: String, bg: Color, fg: Color) {
    Surface(shape = RoundedCornerShape(50), color = bg) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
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
            LuxuryGlassCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 18.dp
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
                                com.example.ui.components.CustomPdfLogoIcon(modifier = Modifier.size(16.dp))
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
                text = if (message.isUser) "You" else "AI PDF Assistant",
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
