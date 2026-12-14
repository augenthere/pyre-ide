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
        // Wrap everything in try-catch to never throw Java exceptions back to JS
        return try {
            val treeUri = Uri.parse(uri)
            val docId = DocumentsContract.getDocumentId(treeUri)
            val childUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, docId)

            val projection = arrayOf(
                "_id",
                "display_name",
                "mime_type",
                "size"
            )

            val entries = mutableListOf<Map<String, Any?>>()
            var cursor: android.database.Cursor? = null
            try {
                cursor = resolver.query(childUri, projection, null, null, null)
                if (cursor != null) {
                    while (cursor.moveToNext()) {
                        val nameIdx = cursor.getColumnIndex("display_name")
                        val mimeIdx = cursor.getColumnIndex("mime_type")
                        val sizeIdx = cursor.getColumnIndex("size")
                        val docIdIdx = cursor.getColumnIndex("_id")

                        val name = if (nameIdx >= 0) cursor.getString(nameIdx) else "unknown"
                        val mimeType = if (mimeIdx >= 0) cursor.getString(mimeIdx) else null
                        val size = if (sizeIdx >= 0) cursor.getLong(sizeIdx) else 0L
                        val docIdVal = if (docIdIdx >= 0) cursor.getString(docIdIdx) else ""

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
            } finally {
                cursor?.close()
            }

            entries.sortedWith(
                compareBy<Map<String, Any?>>({ it["is_dir"] as Boolean }, { it["name"] as String }).reversed()
            )
        } catch (e: Exception) {
            // Never throw back to JS - return empty list on any error
            emptyList()
        }
    }

    fun readFile(uri: String): String {
        val fileUri = Uri.parse(uri)
        val pfd: ParcelFileDescriptor = resolver.openFileDescriptor(fileUri, "r") ?: throw Exception("Cannot open file: $uri")
        var inputStream: java.io.InputStream? = null
        var reader: java.io.BufferedReader? = null
        try {
            inputStream = ParcelFileDescriptor.AutoCloseInputStream(pfd)
            reader = java.io.BufferedReader(java.io.InputStreamReader(inputStream!!))
            return reader!!.readText()
        } finally {
            reader?.close()
            inputStream?.close()
            pfd.close()
        }
    }

    fun writeFile(uri: String, content: String) {
        val fileUri = Uri.parse(uri)
        val pfd: ParcelFileDescriptor = resolver.openFileDescriptor(fileUri, "w") ?: throw Exception("Cannot open file: $uri")
        var outputStream: java.io.OutputStream? = null
        var writer: java.io.BufferedWriter? = null
        try {
            outputStream = ParcelFileDescriptor.AutoCloseOutputStream(pfd)
            writer = java.io.BufferedWriter(java.io.OutputStreamWriter(outputStream!!))
            writer!!.write(content)
        } finally {
            writer?.close()
            outputStream?.close()
            pfd.close()
        }
    }

    fun createFile(uri: String, name: String) {
        val parentUri = Uri.parse(uri)
        val mimeType = if (name.endsWith(".py")) "text/x-python" else "text/plain"
        DocumentsContract.createDocument(resolver, parentUri, mimeType, name)
    }

    fun createDirectory(uri: String, name: String) {
        val parentUri = Uri.parse(uri)
        DocumentsContract.createDocument(resolver, parentUri, "vnd.android.document/directory", name)
    }

    fun deletePath(uri: String) {
        val fileUri = Uri.parse(uri)
        DocumentsContract.deleteDocument(resolver, fileUri)
    }
}
