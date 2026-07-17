package com.example.ui

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PdfPage(
    uriString: String,
    pageIndex: Int,
    colorFilter: ColorFilter?,
    modifier: Modifier = Modifier,
    onPageLoaded: () -> Unit = {}
) {
    val context = LocalContext.current
    val uri = remember(uriString) { Uri.parse(uriString) }

    // State for the loaded bitmap
    val bitmapState = produceState<Bitmap?>(initialValue = null, uriString, pageIndex) {
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        if (pageIndex >= 0 && pageIndex < renderer.pageCount) {
                            val page = renderer.openPage(pageIndex)
                            try {
                                // Scale dimensions up slightly for higher resolution reading (crisp text)
                                val scaleFactor = 1.8f
                                val width = (page.width * scaleFactor).toInt()
                                val height = (page.height * scaleFactor).toInt()

                                val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                                
                                // Render on a white canvas background (helps transparent PDFs)
                                val canvas = android.graphics.Canvas(bitmap)
                                canvas.drawColor(android.graphics.Color.WHITE)

                                page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                value = bitmap
                                withContext(Dispatchers.Main) {
                                    onPageLoaded()
                                }
                            } catch (e: Exception) {
                                Log.e("PdfPage", "Failed to render page $pageIndex", e)
                                value = null
                            } finally {
                                try {
                                    page.close()
                                } catch (e: Exception) {
                                    Log.e("PdfPage", "Failed to close page", e)
                                }
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("PdfPage", "Failed to open PDF for page $pageIndex", e)
                value = null
            }
        }
    }

    val bitmap = bitmapState.value

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .shadow(4.dp, RoundedCornerShape(8.dp))
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            val aspectRatio = bitmap.width.toFloat() / bitmap.height.toFloat()
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "PDF Page ${pageIndex + 1}",
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspectRatio),
                contentScale = ContentScale.Fit,
                colorFilter = colorFilter
            )
        } else {
            // Display an elegant placeholder with standard paper aspect ratio (A4 is approx 1:1.414)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.707f)
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(36.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Rendering Page ${pageIndex + 1}...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
