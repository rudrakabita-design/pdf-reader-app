package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PdfDocumentDao {
    @Query("SELECT * FROM pdf_documents ORDER BY lastOpened DESC")
    fun getAllPdfs(): Flow<List<PdfDocument>>

    @Query("SELECT * FROM pdf_documents WHERE isBookmarked = 1 ORDER BY lastOpened DESC")
    fun getBookmarkedPdfs(): Flow<List<PdfDocument>>

    @Query("SELECT * FROM pdf_documents WHERE uri = :uri LIMIT 1")
    suspend fun getPdfByUri(uri: String): PdfDocument?

    @Query("SELECT * FROM pdf_documents WHERE id = :id LIMIT 1")
    suspend fun getPdfById(id: Int): PdfDocument?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPdf(pdf: PdfDocument): Long

    @Update
    suspend fun updatePdf(pdf: PdfDocument)

    @Delete
    suspend fun deletePdf(pdf: PdfDocument)

    @Query("DELETE FROM pdf_documents WHERE id = :id")
    suspend fun deletePdfById(id: Int)
}
