package com.apwlabs.pyreide.saf

import android.content.ContentResolver
import android.content.Context
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import kotlin.io.closeWith

class SafProvider(private val context: Context, private val resolver: ContentResolver) {

    private val grantedUris = mutableMapOf<String, Uri>()

    fun registerUri(key: String, uri: Uri) {
        try {
            resolver.takePersistableUriPermission(
                uri,
                android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    android.content.Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: Exception) {
        }
        grantedUris[key] = uri
    }

    fun getUri(key: String): Uri? {
        return grantedUris[key]
    }

    fun listDirectory(uri: String): List<Map<String, Any?>> {
        val treeUri = Uri.parse(uri)
        val docId = DocumentsContract.getDocumentId(treeUri)
        val childUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)

        val projection = arrayOf(
            DocumentsContract.COLUMN_DOCUMENT_ID,
            DocumentsContract.COLUMN_DISPLAY_NAME,
            DocumentsContract.COLUMN_MIME_TYPE,
            DocumentsContract.COLUMN_SIZE
        )

        val entries = mutableListOf<Map<String, Any?>>()
        resolver.query(childUri, projection, null, null, null).use { cursor ->
            if (cursor != null) {
                while (cursor.moveToNext()) {
                    val docIdVal = cursor.getString(cursor.getColumnIndex(DocumentsContract.COLUMN_DOCUMENT_ID))
                    val name = cursor.getString(cursor.getColumnIndex(DocumentsContract.COLUMN_DISPLAY_NAME))
                    val mimeType = cursor.getString(cursor.getColumnIndex(DocumentsContract.COLUMN_MIME_TYPE))
                    val size = cursor.getLong(cursor.getColumnIndex(DocumentsContract.COLUMN_SIZE))

                    val isDir = mimeType == "vnd.android.document/directory"

                    entries.add(mapOf(
                        "name" to name,
                        "path" to docIdVal,
                        "is_dir" to isDir,
                        "size" to size,
                        "extension" to if (isDir) null else name.substringAfterLast(".").lowercase()
                    ))
                }
            }
        }

        entries.sortBy { it["is_dir"] as Boolean }.sortBy { it["name"] as String }
        return entries
    }

    fun readFile(uri: String): String {
        val fileUri = Uri.parse(uri)
        val pfd: ParcelFileDescriptor = resolver.openFileDescriptor(fileUri, "r") ?: throw Exception("Cannot open file: $uri")
        pfd.closeWith {
            val inputStream = ParcelFileDescriptor.AutoCloseInputStream(it)
            val reader = BufferedReader(InputStreamReader(inputStream))
            reader.readText()
        }
    }

    fun writeFile(uri: String, content: String) {
        val fileUri = Uri.parse(uri)
        val pfd: ParcelFileDescriptor = resolver.openFileDescriptor(fileUri, "w") ?: throw Exception("Cannot open file: $uri")
        pfd.closeWith {
            val outputStream = ParcelFileDescriptor.AutoCloseOutputStream(it)
            val writer = BufferedWriter(OutputStreamWriter(outputStream))
            writer.write(content)
        }
    }

    fun createFile(uri: String, name: String) {
        val parentUri = Uri.parse(uri)
        val resolver = context.contentResolver
        val mimeType = if (name.endsWith(".py")) "text/x-python" else "text/plain"
        resolver.createDocument(parentUri, mimeType, name)
    }

    fun createDirectory(uri: String, name: String) {
        val parentUri = Uri.parse(uri)
        val resolver = context.contentResolver
        resolver.createDocument(parentUri, "vnd.android.document/directory", name)
    }

    fun deletePath(uri: String) {
        val fileUri = Uri.parse(uri)
        resolver.deleteDocument(fileUri)
    }
}
