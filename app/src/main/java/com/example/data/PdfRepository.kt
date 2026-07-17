package com.example.data

import kotlinx.coroutines.flow.Flow

class PdfRepository(private val pdfDocumentDao: PdfDocumentDao) {
    val allPdfs: Flow<List<PdfDocument>> = pdfDocumentDao.getAllPdfs()
    val bookmarkedPdfs: Flow<List<PdfDocument>> = pdfDocumentDao.getBookmarkedPdfs()

    suspend fun getPdfByUri(uri: String): PdfDocument? {
        return pdfDocumentDao.getPdfByUri(uri)
    }

    suspend fun getPdfById(id: Int): PdfDocument? {
        return pdfDocumentDao.getPdfById(id)
    }

    suspend fun insertPdf(pdf: PdfDocument): Long {
        return pdfDocumentDao.insertPdf(pdf)
    }

    suspend fun updatePdf(pdf: PdfDocument) {
        pdfDocumentDao.updatePdf(pdf)
    }

    suspend fun deletePdf(pdf: PdfDocument) {
        pdfDocumentDao.deletePdf(pdf)
    }

    suspend fun deletePdfById(id: Int) {
        pdfDocumentDao.deletePdfById(id)
    }
}
