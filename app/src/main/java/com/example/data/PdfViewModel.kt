package com.example.data

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

class PdfViewModel(
    private val application: Application,
    private val repository: PdfRepository
) : AndroidViewModel(application) {

    private val sharedPrefs = application.getSharedPreferences("user_profile_prefs", Application.MODE_PRIVATE)

    private val _userName = MutableStateFlow(sharedPrefs.getString("user_name", "Rudra Kabita") ?: "Rudra Kabita")
    val userName: StateFlow<String> = _userName.asStateFlow()

    private val _userEmail = MutableStateFlow(sharedPrefs.getString("user_email", "rudrakabita@gmail.com") ?: "rudrakabita@gmail.com")
    val userEmail: StateFlow<String> = _userEmail.asStateFlow()

    fun updateProfile(name: String, email: String) {
        sharedPrefs.edit()
            .putString("user_name", name)
            .putString("user_email", email)
            .apply()
        _userName.value = name
        _userEmail.value = email
    }

    private val _localDirectoryFiles = MutableStateFlow<List<File>>(emptyList())
    val localDirectoryFiles: StateFlow<List<File>> = _localDirectoryFiles.asStateFlow()

    init {
        viewModelScope.launch {
            try {
                // Generate high quality sample PDFs in local internal app storage on startup
                val samples = SamplePdfGenerator.generateSamplesIfNeeded(application)
                refreshLocalDirectoryFiles()

                // If library history is empty, auto-import the local files
                val currentList = repository.allPdfs.first()
                if (currentList.isEmpty() && samples.isNotEmpty()) {
                    samples.forEach { file ->
                        importPdf(Uri.fromFile(file))
                    }
                }
            } catch (e: Exception) {
                Log.e("PdfViewModel", "Error initializing local sample PDFs", e)
            }
        }
    }

    fun refreshLocalDirectoryFiles() {
        viewModelScope.launch(Dispatchers.IO) {
            val files = application.filesDir.listFiles { _, name ->
                name.endsWith(".pdf", ignoreCase = true)
            }?.toList() ?: emptyList()
            _localDirectoryFiles.value = files
        }
    }

    fun openLocalFile(filePath: String, onComplete: (PdfDocument) -> Unit = {}) {
        val file = File(filePath)
        if (!file.exists() || !file.isFile) {
            _error.value = "File does not exist: $filePath"
            return
        }
        if (!file.name.endsWith(".pdf", ignoreCase = true)) {
            _error.value = "Selected file is not a PDF: ${file.name}"
            return
        }
        val uri = Uri.fromFile(file)
        importPdf(uri, onComplete)
    }

    val allPdfs: StateFlow<List<PdfDocument>> = repository.allPdfs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val bookmarkedPdfs: StateFlow<List<PdfDocument>> = repository.bookmarkedPdfs
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _currentPdf = MutableStateFlow<PdfDocument?>(null)
    val currentPdf: StateFlow<PdfDocument?> = _currentPdf.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    // Filter query for searching
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val filteredPdfs: StateFlow<List<PdfDocument>> = combine(allPdfs, _searchQuery) { pdfs, query ->
        if (query.isBlank()) {
            pdfs
        } else {
            pdfs.filter { it.title.contains(query, ignoreCase = true) }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    /**
     * Resolves metadata from a selected PDF URI, persists permissions,
     * and inserts/updates it in the Room database.
     */
    fun importPdf(uri: Uri, onComplete: (PdfDocument) -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                // Try persisting permissions if it's a content URI
                if (uri.scheme == "content") {
                    try {
                        application.contentResolver.takePersistableUriPermission(
                            uri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION
                        )
                    } catch (e: Exception) {
                        Log.w("PdfViewModel", "Could not persist permissions for URI: $uri", e)
                    }
                }

                val uriString = uri.toString()
                val existingPdf = repository.getPdfByUri(uriString)

                if (existingPdf != null) {
                    // Update last opened time and load it
                    val updated = existingPdf.copy(lastOpened = System.currentTimeMillis())
                    repository.updatePdf(updated)
                    _currentPdf.value = updated
                    onComplete(updated)
                } else {
                    // Fetch metadata
                    val metadata = resolvePdfMetadata(uri)
                    val newId = repository.insertPdf(metadata)
                    val insertedPdf = metadata.copy(id = newId.toInt())
                    _currentPdf.value = insertedPdf
                    onComplete(insertedPdf)
                }
                refreshLocalDirectoryFiles()
            } catch (e: Exception) {
                _error.value = "Failed to load PDF: ${e.localizedMessage ?: e.message}"
                Log.e("PdfViewModel", "Error loading PDF", e)
            } finally {
                _isLoading.value = false
            }
        }
    }

    /**
     * Helper to read name, size, and total page count of a PDF URI.
     */
    private suspend fun resolvePdfMetadata(uri: Uri): PdfDocument = withContext(Dispatchers.IO) {
        var fileName = "Unknown Document"
        var fileSize = 0L

        // 1. Get file name and size from ContentResolver
        if (uri.scheme == "content") {
            application.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIndex != -1) {
                        fileName = cursor.getString(nameIndex) ?: fileName
                    }
                    if (sizeIndex != -1) {
                        fileSize = cursor.getLong(sizeIndex)
                    }
                }
            }
        } else {
            val file = File(uri.path ?: "")
            if (file.exists()) {
                fileName = file.name
                fileSize = file.length()
            }
        }

        // Clean file name of extension
        val title = fileName.substringBeforeLast(".")

        // 2. Determine total pages using PdfRenderer
        var totalPages = 0
        try {
            application.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
                android.graphics.pdf.PdfRenderer(pfd).use { renderer ->
                    totalPages = renderer.pageCount
                }
            }
        } catch (e: Exception) {
            Log.e("PdfViewModel", "Error reading page count for $uri", e)
        }

        PdfDocument(
            uri = uri.toString(),
            title = title,
            totalPages = totalPages,
            fileSize = fileSize,
            lastOpened = System.currentTimeMillis()
        )
    }

    /**
     * Updates reading progress (current page index).
     */
    fun updateProgress(pdfId: Int, pageIndex: Int) {
        viewModelScope.launch {
            val pdf = repository.getPdfById(pdfId)
            if (pdf != null) {
                val updated = pdf.copy(currentPage = pageIndex, lastOpened = System.currentTimeMillis())
                repository.updatePdf(updated)
                // If it is the currently viewed PDF, update its state
                if (_currentPdf.value?.id == pdfId) {
                    _currentPdf.value = updated
                }
            }
        }
    }

    /**
     * Toggles bookmark/favorite status of a document.
     */
    fun toggleBookmark(pdf: PdfDocument) {
        viewModelScope.launch {
            val updated = pdf.copy(isBookmarked = !pdf.isBookmarked)
            repository.updatePdf(updated)
            if (_currentPdf.value?.id == pdf.id) {
                _currentPdf.value = updated
            }
        }
    }

    /**
     * Delete document from database list.
     */
    fun deletePdf(pdf: PdfDocument) {
        viewModelScope.launch {
            repository.deletePdf(pdf)
            if (_currentPdf.value?.id == pdf.id) {
                _currentPdf.value = null
            }
            refreshLocalDirectoryFiles()
        }
    }

    /**
     * Completely deletes a physical file from the app's files directory using standard File APIs
     */
    fun deleteLocalFilePhysical(file: File) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                if (file.exists()) {
                    file.delete()
                    val uriString = Uri.fromFile(file).toString()
                    val pdf = repository.getPdfByUri(uriString)
                    if (pdf != null) {
                        repository.deletePdf(pdf)
                    }
                    refreshLocalDirectoryFiles()
                }
            } catch (e: Exception) {
                Log.e("PdfViewModel", "Error physically deleting file", e)
            }
        }
    }

    fun closeActivePdf() {
        _currentPdf.value = null
    }

    fun selectPdf(pdf: PdfDocument) {
        viewModelScope.launch {
            val updated = pdf.copy(lastOpened = System.currentTimeMillis())
            repository.updatePdf(updated)
            _currentPdf.value = updated
        }
    }
}

class PdfViewModelFactory(
    private val application: Application,
    private val repository: PdfRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(PdfViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return PdfViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
