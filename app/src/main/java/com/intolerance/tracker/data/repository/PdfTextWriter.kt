package com.intolerance.tracker.data.repository

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.pdf.PdfDocument

/** Lays out wrapped lines of text on A4 pages, starting a new page when one is full. */
internal class PdfTextWriter(private val document: PdfDocument) {
    val titlePaint = Paint().apply {
        textSize = 18f
        isFakeBoldText = true
    }
    val bodyPaint = Paint().apply { textSize = 11f }
    val smallPaint = Paint().apply {
        textSize = 9f
        color = 0xFF666666.toInt()
    }

    private var page: PdfDocument.Page = document.startPage(pageInfo(1))
    private var canvas: Canvas = page.canvas
    private var y = TOP_MARGIN

    fun space(height: Float) {
        y += height
    }

    fun newLine(text: String, paint: Paint = bodyPaint, lineHeight: Float = 16f) {
        var start = 0
        do {
            if (y > BOTTOM_LIMIT) startNextPage()
            var end = start + paint.breakText(text, start, text.length, true, TEXT_WIDTH, null)
            if (end <= start) end = text.length
            if (end < text.length) {
                val space = text.lastIndexOf(' ', end)
                if (space > start) end = space
            }
            canvas.drawText(text.substring(start, end), LEFT_MARGIN, y, paint)
            y += lineHeight
            start = end
            while (start < text.length && text[start] == ' ') start++
        } while (start < text.length)
    }

    fun finish() = document.finishPage(page)

    private fun startNextPage() {
        document.finishPage(page)
        page = document.startPage(pageInfo(document.pages.size + 1))
        canvas = page.canvas
        y = TOP_MARGIN
    }

    private fun pageInfo(number: Int) = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, number).create()

    private companion object {
        const val PAGE_WIDTH = 595
        const val PAGE_HEIGHT = 842
        const val LEFT_MARGIN = 40f
        const val TOP_MARGIN = 40f
        const val BOTTOM_LIMIT = 800f
        const val TEXT_WIDTH = 515f
    }
}
