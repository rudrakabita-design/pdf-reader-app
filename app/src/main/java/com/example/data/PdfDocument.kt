package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "pdf_documents")
data class PdfDocument(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val uri: String,
    val title: String,
    val addedTime: Long = System.currentTimeMillis(),
    val lastOpened: Long = System.currentTimeMillis(),
    val currentPage: Int = 0,
    val totalPages: Int = 0,
    val isBookmarked: Boolean = false,
    val fileSize: Long = 0L
)
