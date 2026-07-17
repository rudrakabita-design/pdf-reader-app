package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import com.example.data.AppDatabase
import com.example.data.PdfRepository
import com.example.data.PdfViewModel
import com.example.data.PdfViewModelFactory
import com.example.ui.DashboardScreen
import com.example.ui.ReaderScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val database by lazy { AppDatabase.getDatabase(this) }
    private val repository by lazy { PdfRepository(database.pdfDocumentDao()) }
    
    private val viewModel: PdfViewModel by viewModels {
        PdfViewModelFactory(application, repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val currentPdf by viewModel.currentPdf.collectAsState()

                    Crossfade(
                        targetState = currentPdf?.id,
                        label = "ScreenTransition"
                    ) { pdfId ->
                        if (pdfId == null) {
                            DashboardScreen(
                                viewModel = viewModel,
                                onPdfSelected = { viewModel.selectPdf(it) }
                            )
                        } else {
                            // Resolve the PDF document to render.
                            // If currentPdf is null (e.g., during a transition out), we gracefully
                            // fall back to the remembered last known state to ensure a smooth, flicker-free fade out.
                            val latestPdf = currentPdf
                            val pdfToShow = if (latestPdf != null && latestPdf.id == pdfId) {
                                latestPdf
                            } else {
                                remember(pdfId) { latestPdf }
                            }

                            if (pdfToShow != null) {
                                ReaderScreen(
                                    pdf = pdfToShow,
                                    viewModel = viewModel,
                                    onBack = { viewModel.closeActivePdf() }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent == null) return
        val action = intent.action
        val data = intent.data
        val type = intent.type

        val isPdfType = type == "application/pdf"
        val isPdfExtension = data?.path?.lowercase()?.endsWith(".pdf") == true

        if (Intent.ACTION_VIEW == action && (isPdfType || isPdfExtension)) {
            data?.let { uri ->
                viewModel.importPdf(uri)
            }
        } else if (Intent.ACTION_SEND == action && isPdfType) {
            val uri = intent.getParcelableExtra<android.os.Parcelable>(Intent.EXTRA_STREAM) as? Uri
            uri?.let { viewModel.importPdf(it) }
        }
    }
}

