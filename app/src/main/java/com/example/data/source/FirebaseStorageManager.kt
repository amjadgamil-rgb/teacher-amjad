package com.example.data.source

import android.content.Context
import android.net.Uri
import android.util.Log
import com.example.data.FirebaseInitializer
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.StorageReference
import kotlinx.coroutines.tasks.await
import java.util.UUID

/**
 * FirebaseStorageManager handles file uploads to Firebase Cloud Storage.
 * Supports progress tracking, folder categorization, and download URL resolution.
 */
object FirebaseStorageManager {

    private const val TAG = "FirebaseStorageManager"

    private val storage: FirebaseStorage by lazy {
        FirebaseStorage.getInstance()
    }

    /**
     * Uploads a file stream from a local [Uri] to Firebase Cloud Storage.
     *
     * @param context Application or activity context to resolve the content URI.
     * @param uri Local Uri of the file to upload.
     * @param folder Folder name in Firebase Storage (e.g. "assignments", "submissions", "attachments").
     * @param fileName The original file name (e.g. "homework.pdf").
     * @param onProgress Optional callback invoked with the current progress percentage (0.0f to 1.0f).
     * @return [Result] containing the downloadable HTTPS URL of the uploaded file on success, or exception on failure.
     */
    suspend fun uploadFile(
        context: Context,
        uri: Uri,
        folder: String = "assignments",
        fileName: String,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        return try {
            val cleanFolder = folder.trim().trim('/')
            val safeFileName = fileName.trim().ifBlank { "attachment" }
            val uniqueFileName = "${UUID.randomUUID()}_$safeFileName"
            val storagePath = if (cleanFolder.isNotEmpty()) "$cleanFolder/$uniqueFileName" else uniqueFileName
            
            val storageRef: StorageReference = storage.reference.child(storagePath)

            val mimeType = context.contentResolver.getType(uri) ?: "application/octet-stream"
            val metadata = StorageMetadata.Builder()
                .setContentType(mimeType)
                .setCustomMetadata("originalName", safeFileName)
                .build()

            // Open stream from content resolver
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return Result.failure(IllegalStateException("تعذر قراءة الملف من الجهاز (URI InputStream is null)"))

            val uploadTask = storageRef.putStream(inputStream, metadata)

            uploadTask.addOnProgressListener { taskSnapshot ->
                val totalBytes = taskSnapshot.totalByteCount
                if (totalBytes > 0) {
                    val progress = taskSnapshot.bytesTransferred.toFloat() / totalBytes.toFloat()
                    onProgress(progress.coerceIn(0f, 1f))
                }
            }

            // Wait for completion
            uploadTask.await()

            // Retrieve public download URL
            val downloadUrl = storageRef.downloadUrl.await().toString()
            onProgress(1.0f)
            Log.d(TAG, "File uploaded successfully: $downloadUrl")
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload file to Firebase Storage", e)
            Result.failure(e)
        }
    }

    /**
     * Uploads a byte array directly to Firebase Cloud Storage.
     */
    suspend fun uploadBytes(
        bytes: ByteArray,
        folder: String = "assignments",
        fileName: String,
        mimeType: String = "application/octet-stream",
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        return try {
            val cleanFolder = folder.trim().trim('/')
            val safeFileName = fileName.trim().ifBlank { "file_${System.currentTimeMillis()}" }
            val uniqueFileName = "${UUID.randomUUID()}_$safeFileName"
            val storagePath = if (cleanFolder.isNotEmpty()) "$cleanFolder/$uniqueFileName" else uniqueFileName

            val storageRef = storage.reference.child(storagePath)
            val metadata = StorageMetadata.Builder()
                .setContentType(mimeType)
                .setCustomMetadata("originalName", safeFileName)
                .build()

            val uploadTask = storageRef.putBytes(bytes, metadata)
            uploadTask.addOnProgressListener { taskSnapshot ->
                val total = taskSnapshot.totalByteCount
                if (total > 0) {
                    val progress = taskSnapshot.bytesTransferred.toFloat() / total.toFloat()
                    onProgress(progress.coerceIn(0f, 1f))
                }
            }
            uploadTask.await()
            val downloadUrl = storageRef.downloadUrl.await().toString()
            onProgress(1.0f)
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to upload bytes to Firebase Storage", e)
            Result.failure(e)
        }
    }
}
