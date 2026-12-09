package com.example.viewmodel

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomerPdfDoc
import com.example.data.CustomerPdfRepository
import com.example.engine.PdfGraphicsHelpers
import com.example.engine.PdfToolEngine
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

sealed interface CustomerVaultUiState {
    data object Loading : CustomerVaultUiState
    data class Success(val pdfs: List<CustomerPdfDoc>) : CustomerVaultUiState
    data class Error(val message: String) : CustomerVaultUiState
}

class CustomerVaultViewModel(
    private val repository: CustomerPdfRepository,
    private val currentUserId: String
) : ViewModel() {

    val vaultState: StateFlow<CustomerVaultUiState> = repository.observeCustomerPdfs(currentUserId)
        .map<List<CustomerPdfDoc>, CustomerVaultUiState> { CustomerVaultUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing customer PDFs", rootError)
            emit(CustomerVaultUiState.Error(rootError.localizedMessage ?: "Failed to load saved PDFs"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = CustomerVaultUiState.Loading
        )

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun syncCustomerProfile(user: FirebaseUser) {
        viewModelScope.launch {
            repository.ensureCustomerProfile(user)
        }
    }

    fun saveGeneratedFile(
        context: Context,
        file: File,
        mimeType: String,
        toolName: String,
        pageCount: Int,
        summary: String
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.savePdfToCustomerAccount(
                context = appContext,
                userId = currentUserId,
                sourceFile = file,
                mimeType = mimeType,
                toolName = toolName,
                pageCount = pageCount,
                summary = summary
            )
            _isSaving.value = false
            result.onSuccess { doc ->
                _statusBanner.value = if (doc.cloudBackedUp) {
                    "Saved ${doc.fileName} to your account"
                } else {
                    "Saved ${doc.fileName} to your login vault"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not sync PDF to cloud account"
            }
        }
    }

    fun importPdfUriToAccount(context: Context, uri: Uri) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            _isSaving.value = true
            val saveResult = withContext(Dispatchers.IO) {
                runCatching {
                    val copied = PdfGraphicsHelpers.copyUriToTempFile(appContext, uri)
                    val displayName = resolveDisplayName(appContext, uri) ?: copied.name
                    val cleanName = if (displayName.endsWith(".pdf", ignoreCase = true)) displayName else "$displayName.pdf"
                    val renamed = File(copied.parentFile, cleanName)
                    if (copied.absolutePath != renamed.absolutePath) {
                        copied.copyTo(renamed, overwrite = true)
                    }
                    val pages = PdfGraphicsHelpers.getPdfPageCount(renamed)
                    Pair(renamed, pages)
                }
            }
            saveResult.onSuccess { (file, pages) ->
                val repoResult = repository.savePdfToCustomerAccount(
                    context = appContext,
                    userId = currentUserId,
                    sourceFile = file,
                    mimeType = PdfToolEngine.mimeForExtension(file.extension),
                    toolName = "Uploaded PDF",
                    pageCount = pages,
                    summary = "Uploaded to personal customer login ($pages pages)"
                )
                repoResult.onSuccess { doc ->
                    _statusBanner.value = "Saved ${doc.fileName} in your login"
                }.onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Failed to save PDF to account"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Could not read selected PDF"
            }
            _isSaving.value = false
        }
    }

    fun openMaterializedFile(
        context: Context,
        doc: CustomerPdfDoc,
        onReady: (File) -> Unit,
        onUnavailable: (String) -> Unit
    ) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val file = repository.materializePdfFile(appContext, currentUserId, doc)
            if (file != null && file.exists()) {
                onReady(file)
            } else {
                onUnavailable("This large PDF was created on another device and exceeds 550 KB cloud binary backup.")
            }
        }
    }

    fun deleteCustomerPdf(context: Context, doc: CustomerPdfDoc) {
        val appContext = context.applicationContext
        viewModelScope.launch {
            val result = repository.deleteCustomerPdf(appContext, currentUserId, doc)
            result.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to delete PDF"
            }
        }
    }

    private fun resolveDisplayName(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
    }

    private companion object {
        const val TAG = "CustomerVaultVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
