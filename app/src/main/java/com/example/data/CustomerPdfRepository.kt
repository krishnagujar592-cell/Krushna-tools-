package com.example.data

import android.content.Context
import android.util.Base64
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File

@Keep
@IgnoreExtraProperties
data class CustomerProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CustomerPdfDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fileName: String = "",
    val mimeType: String = "application/pdf",
    val toolName: String = "PDF Studio",
    val sizeBytes: Long = 0L,
    val pageCount: Int = 0,
    val summary: String = "",
    val contentBase64: String? = null,
    val cloudBackedUp: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class CustomerPdfRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Customer must be signed in with Google before accessing cloud PDFs.")
        }
        return uid
    }

    /**
     * Private on-device directory isolated per customer UID so accounts never see each other's files.
     */
    fun customerLocalDir(context: Context, userId: String): File {
        val safeUid = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return File(File(context.filesDir, "customer_pdf_vault"), safeUid).apply { mkdirs() }
    }

    /**
     * Creates or updates the signed-in customer's profile document under /users/{uid}.
     */
    suspend fun ensureCustomerProfile(user: FirebaseUser): Result<Unit> {
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val signedInUid = requireUserId()
            check(signedInUid == uid) { "Signed-in customer mismatch." }

            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = (user.displayName?.takeIf { it.isNotBlank() }
                ?: user.phoneNumber?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")?.takeIf { it.isNotBlank() }
                ?: "PDF Customer").take(100)
            val safeEmail = user.email?.takeIf { it.isNotBlank() }?.take(160)
            val safePhoto = user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.take(500)

            if (existing.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeEmail != null) updateMap["email"] = safeEmail
                if (safePhoto != null) updateMap["photoUrl"] = safePhoto
                docRef.update(updateMap).await()
            } else {
                val createMap = linkedMapOf<String, Any?>(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "photoUrl" to safePhoto,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Real-time stream of the signed-in customer's saved PDFs under /users/{userId}/pdfs.
     */
    fun observeCustomerPdfs(userId: String): Flow<List<CustomerPdfDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Refusing to observe another customer's vault." }
        val path = "users/$uid/pdfs"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("pdfs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomerPdfDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    /**
     * Saves a generated or uploaded PDF privately inside the customer's Firestore account
     * AND caches a copy inside their UID-isolated local directory.
     */
    suspend fun savePdfToCustomerAccount(
        context: Context,
        userId: String,
        sourceFile: File,
        mimeType: String,
        toolName: String,
        pageCount: Int,
        summary: String
    ): Result<CustomerPdfDoc> {
        var docPath = "users/$userId/pdfs"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in customer changed; refusing cross-user save." }
            require(sourceFile.exists() && sourceFile.isFile) { "Source file does not exist." }

            val docRef = db.collection("users").document(uid).collection("pdfs").document()
            val pdfId = docRef.id
            docPath = docRef.path

            val safeFileName = sourceFile.name.trim().ifBlank { "document.pdf" }.take(200)
            val safeMime = mimeType.trim().ifBlank { "application/pdf" }.take(100)
            val safeTool = toolName.trim().ifBlank { "PDF Studio" }.take(120)
            val safeSummary = summary.trim().take(2000)
            val sizeBytes = sourceFile.length().coerceIn(0L, 50_000_000L)
            val safePages = pageCount.coerceIn(0, 10_000)

            // Copy file to customer's private local folder & base64-encode for cross-device cloud backup if <= 550 KB
            val encodedBase64: String? = withContext(Dispatchers.IO) {
                val destDir = customerLocalDir(context, uid)
                val destFile = File(destDir, "${pdfId}_$safeFileName")
                if (sourceFile.absolutePath != destFile.absolutePath) {
                    sourceFile.copyTo(destFile, overwrite = true)
                }
                if (sizeBytes in 1L..MAX_CLOUD_BINARY_BYTES) {
                    val rawBytes = destFile.readBytes()
                    val b64 = Base64.encodeToString(rawBytes, Base64.NO_WRAP)
                    if (b64.length <= MAX_BASE64_CHARS) b64 else null
                } else {
                    null
                }
            }

            val cloudBackedUp = encodedBase64 != null
            val payload = linkedMapOf<String, Any?>(
                "userId" to uid,
                "fileName" to safeFileName,
                "mimeType" to safeMime,
                "toolName" to safeTool,
                "sizeBytes" to sizeBytes,
                "pageCount" to safePages,
                "summary" to safeSummary,
                "contentBase64" to encodedBase64,
                "cloudBackedUp" to cloudBackedUp,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            docRef.set(payload).await()

            Result.success(
                CustomerPdfDoc(
                    id = pdfId,
                    userId = uid,
                    fileName = safeFileName,
                    mimeType = safeMime,
                    toolName = safeTool,
                    sizeBytes = sizeBytes,
                    pageCount = safePages,
                    summary = safeSummary,
                    contentBase64 = encodedBase64,
                    cloudBackedUp = cloudBackedUp,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    /**
     * Resolves a local readable File for a customer's saved PDF. If it was synced from another device
     * via cloud backup, decodes contentBase64 into the customer's private directory automatically.
     */
    suspend fun materializePdfFile(
        context: Context,
        userId: String,
        doc: CustomerPdfDoc
    ): File? = withContext(Dispatchers.IO) {
        val dir = customerLocalDir(context, userId)
        val expected = File(dir, "${doc.id}_${doc.fileName}")
        if (expected.exists() && expected.length() > 0L) {
            return@withContext expected
        }
        val b64 = doc.contentBase64
        if (!b64.isNullOrBlank()) {
            return@withContext runCatching {
                val bytes = Base64.decode(b64, Base64.DEFAULT)
                expected.writeBytes(bytes)
                expected
            }.getOrNull()
        }
        null
    }

    /**
     * Deletes a PDF from the customer's Firestore account and removes any private local cached file.
     */
    suspend fun deleteCustomerPdf(
        context: Context,
        userId: String,
        doc: CustomerPdfDoc
    ): Result<Unit> {
        val docPath = "users/$userId/pdfs/${doc.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in customer mismatch on delete." }
            require(doc.id.isNotBlank()) { "PDF document ID cannot be blank." }

            db.collection("users").document(uid).collection("pdfs").document(doc.id).delete().await()

            withContext(Dispatchers.IO) {
                val localFile = File(customerLocalDir(context, uid), "${doc.id}_${doc.fileName}")
                if (localFile.exists()) localFile.delete()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private companion object {
        const val MAX_CLOUD_BINARY_BYTES = 550_000L
        const val MAX_BASE64_CHARS = 750_000
    }
}
