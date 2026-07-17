package com.example.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.util.Log
import java.io.File
import java.io.FileOutputStream

object SamplePdfGenerator {

    private const val TAG = "SamplePdfGenerator"

    /**
     * Generates beautiful local sample PDF files in the app's files directory
     * so that the application has default documents to render out of the box.
     */
    fun generateSamplesIfNeeded(context: Context): List<File> {
        val createdFiles = mutableListOf<File>()
        
        try {
            val file1 = File(context.filesDir, "Welcome_to_PDF_Reader.pdf")
            if (!file1.exists()) {
                generateWelcomePdf(file1)
                createdFiles.add(file1)
            } else {
                createdFiles.add(file1)
            }

            val file2 = File(context.filesDir, "Jetpack_Compose_Quick_Guide.pdf")
            if (!file2.exists()) {
                generateComposeGuidePdf(file2)
                createdFiles.add(file2)
            } else {
                createdFiles.add(file2)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error generating sample PDFs", e)
        }

        return createdFiles
    }

    private fun generateWelcomePdf(outputFile: File) {
        val pdfDocument = PdfDocument()
        val paint = Paint()

        // Page 1: Beautiful Welcome Cover
        val pageInfo1 = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page1 = pdfDocument.startPage(pageInfo1)
        val canvas1 = page1.canvas

        // Dark Purple/Crimson header bar
        paint.color = Color.parseColor("#21005D")
        canvas1.drawRect(0f, 0f, 595f, 180f, paint)

        // White Title text
        paint.color = Color.WHITE
        paint.textSize = 28f
        paint.isFakeBoldText = true
        canvas1.drawText("PDF READER FREE", 50f, 90f, paint)

        paint.textSize = 14f
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#E8DEF8")
        canvas1.drawText("Your Fast, Secure, and Feature-Rich Document Companion", 50f, 130f, paint)

        // Page Body content
        paint.color = Color.parseColor("#1C1B1F")
        paint.textSize = 16f
        paint.isFakeBoldText = true
        canvas1.drawText("Welcome to your local document library!", 50f, 240f, paint)

        paint.textSize = 12f
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#49454F")
        
        var y = 280f
        val linesPage1 = listOf(
            "This application uses the native Android File API and PdfRenderer to open and",
            "render high-resolution pages offline with maximum speed and zero lag.",
            "",
            "Core Features of PDF Reader Free:",
            "  •  Beautiful Bento-Grid Dashboard interface for quick file navigation.",
            "  •  Multi-page smooth scrollable reader with crisp rendering engine.",
            "  •  Interactive zoom: Pinch-to-zoom and double-tap zoom for perfect reading size.",
            "  •  Comfort Modes: Toggle between Day Light, Soft Sepia, and high-contrast Night Dark.",
            "  •  Reading Persistence: Automatically saves your last read page and resumes instantly.",
            "  •  Library History: Add, star, search, and delete documents with ease."
        )
        for (line in linesPage1) {
            canvas1.drawText(line, 50f, y, paint)
            y += 24f
        }

        // Footer block on Cover page
        paint.color = Color.parseColor("#E8DEF8")
        canvas1.drawRect(50f, 720f, 545f, 780f, paint)

        paint.color = Color.parseColor("#21005D")
        paint.textSize = 11f
        paint.isFakeBoldText = true
        canvas1.drawText("DESIGN TIP:", 70f, 745f, paint)
        paint.isFakeBoldText = false
        canvas1.drawText("You can click \"Open PDF File\" to pick any other local file.", 70f, 762f, paint)

        pdfDocument.finishPage(page1)

        // Page 2: Advanced Reader Controls Guide
        val pageInfo2 = PdfDocument.PageInfo.Builder(595, 842, 2).create()
        val page2 = pdfDocument.startPage(pageInfo2)
        val canvas2 = page2.canvas

        // Header
        paint.color = Color.parseColor("#EADDFF")
        canvas2.drawRect(0f, 0f, 595f, 80f, paint)
        paint.color = Color.parseColor("#21005D")
        paint.textSize = 18f
        paint.isFakeBoldText = true
        canvas2.drawText("Advanced Controls & Gestures", 50f, 48f, paint)

        // Subtext
        paint.color = Color.parseColor("#1C1B1F")
        paint.textSize = 13f
        paint.isFakeBoldText = true
        canvas2.drawText("1. Comfort Modes Explained", 50f, 130f, paint)

        paint.textSize = 11f
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#49454F")
        y = 160f
        val linesPage2 = listOf(
            "Our reader is designed to protect your eyes during long document review sessions:",
            "  - Day Light: Clean white paper mode, matching traditional print layouts.",
            "  - Soft Sepia: Warm paper tone, reduces blue-light strain for warm cozy lighting.",
            "  - Night Dark: Inverted high-contrast black background, perfect for reading in bed.",
            "Simply tap the book/sun/moon icon in the reader top-bar to cycle through them instantly."
        )
        for (line in linesPage2) {
            canvas2.drawText(line, 50f, y, paint)
            y += 20f
        }

        y += 20f
        paint.color = Color.parseColor("#1C1B1F")
        paint.textSize = 13f
        paint.isFakeBoldText = true
        canvas2.drawText("2. Page Navigation & Search", 50f, y, paint)
        y += 30f
        paint.textSize = 11f
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#49454F")

        val navigationLines = listOf(
            "  - Bottom Slider: Drag or tap along the horizontal bar to jump across large books.",
            "  - Nav Arrows: Tap left or right arrows for single page step increments.",
            "  - Jump to Page: Tap on the center page counter label (e.g. 'Page 3 of 10') to open",
            "    a typing prompt. Type any page number to teleport there immediately.",
            "  - Filter Search: Use the top bar search in the home screen to find files instantly."
        )
        for (line in navigationLines) {
            canvas2.drawText(line, 50f, y, paint)
            y += 20f
        }

        pdfDocument.finishPage(page2)

        // Save PDF to output file
        FileOutputStream(outputFile).use { fos ->
            pdfDocument.writeTo(fos)
        }
        pdfDocument.close()
    }

    private fun generateComposeGuidePdf(outputFile: File) {
        val pdfDocument = PdfDocument()
        val paint = Paint()

        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        // Header Accent banner
        paint.color = Color.parseColor("#6750A4")
        canvas.drawRect(0f, 0f, 595f, 100f, paint)

        paint.color = Color.WHITE
        paint.textSize = 22f
        paint.isFakeBoldText = true
        canvas.drawText("Jetpack Compose Quick Guide", 50f, 58f, paint)

        paint.textSize = 12f
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#E8DEF8")
        canvas.drawText("Kotlin Declarative UI Development Essentials", 50f, 82f, paint)

        // Sections
        paint.color = Color.parseColor("#1C1B1F")
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas.drawText("1. State & Recomposition", 50f, 150f, paint)

        paint.textSize = 11f
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#49454F")
        var y = 180f
        val block1 = listOf(
            "State is the single source of truth for dynamic UI updates in Jetpack Compose.",
            "Using 'remember { mutableStateOf(value) }' preserves local state across recompositions.",
            "For background flow collections, use 'collectAsStateWithLifecycle()' in production to",
            "prevent CPU and memory leaks when the UI is hidden or backgrounded."
        )
        for (line in block1) {
            canvas.drawText(line, 50f, y, paint)
            y += 22f
        }

        y += 15f
        paint.color = Color.parseColor("#1C1B1F")
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas.drawText("2. Column, Row, Box", 50f, y, paint)
        y += 30f
        paint.textSize = 11f
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#49454F")
        val block2 = listOf(
            "  •  Column: Places items sequentially vertically. Equivalent to vertical LinearLayout.",
            "  •  Row: Places items horizontally. Equivalent to horizontal LinearLayout.",
            "  •  Box: Stack children on top of each other. Perfect for overlays or relative positioning."
        )
        for (line in block2) {
            canvas.drawText(line, 50f, y, paint)
            y += 22f
        }

        y += 15f
        paint.color = Color.parseColor("#1C1B1F")
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas.drawText("3. Material Design 3 Components", 50f, y, paint)
        y += 30f
        paint.textSize = 11f
        paint.isFakeBoldText = false
        paint.color = Color.parseColor("#49454F")
        val block3 = listOf(
            "Material 3 (M3) brings enhanced accessibility, spacious padding, rounded styling,",
            "and dynamic color capabilities to Android apps.",
            "Key components used in this PDF Reader:",
            "  - Scaffold: Implements edge-to-edge layout spacing automatically.",
            "  - OutlinedTextField: Accessible form inputs with floating label animations.",
            "  - Card & CardDefaults: Beautiful containers featuring standard borders and shadows."
        )
        for (line in block3) {
            canvas.drawText(line, 50f, y, paint)
            y += 22f
        }

        pdfDocument.finishPage(page)

        FileOutputStream(outputFile).use { fos ->
            pdfDocument.writeTo(fos)
        }
        pdfDocument.close()
    }
}
