package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import android.widget.Toast
import androidx.core.content.FileProvider
import com.example.data.PdfDocument
import java.io.File

object ShareUtils {
    fun sharePdf(context: Context, pdf: PdfDocument) {
        try {
            val uri = if (pdf.uri.startsWith("content://")) {
                Uri.parse(pdf.uri)
            } else {
                val cleanPath = if (pdf.uri.startsWith("file://")) {
                    Uri.parse(pdf.uri).path ?: ""
                } else {
                    pdf.uri
                }
                val file = File(cleanPath)
                if (file.exists()) {
                    FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        file
                    )
                } else {
                    Uri.parse(pdf.uri)
                }
            }

            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, pdf.title)
                putExtra(Intent.EXTRA_TEXT, "Sharing PDF: ${pdf.title}")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, "Share PDF via")
            chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
        } catch (e: Exception) {
            Toast.makeText(context, "Error sharing PDF: ${e.message}", Toast.LENGTH_SHORT).show()
            Log.e("ShareUtils", "Error sharing PDF: ${pdf.uri}", e)
        }
    }
}
