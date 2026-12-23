// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.export

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.graphics.toColorInt
import androidx.core.graphics.withTranslation
import com.crustyoldhuman.feelfile.model.CustomEmotion
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.FeelEntry
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.ceil

object HistoryPdfExporter {

    private const val PAGE_WIDTH = 612
    private const val PAGE_HEIGHT = 792
    private const val MARGIN_X = 40f
    private const val MARGIN_TOP = 40f
    private const val MARGIN_BOTTOM = 44f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN_X * 2f
    private const val CONTENT_BOTTOM = PAGE_HEIGHT - MARGIN_BOTTOM
    private const val FOOTER_LINE_Y = CONTENT_BOTTOM + 8f
    private const val FOOTER_BASELINE_Y = PAGE_HEIGHT - 20f

    private const val ENTRY_DATE_TIME_PATTERN = "MMM d, yyyy • h:mm a"
    private const val SPAN_DATE_PATTERN = "MMM d, yyyy"
    private const val MONTH_HEADER_PATTERN = "MMMM yyyy"

    private const val COL_EMOTION_WIDTH = 148f
    private const val COL_CATEGORY_WIDTH = 76f
    private const val COL_BAR_WIDTH = 166f
    private const val COL_COUNT_WIDTH = 58f

    private const val TABLE_HEADER_HEIGHT = 22f
    private const val MONTH_HEADER_HEIGHT = 24f

    private const val ENTRY_CARD_PAD_X = 12f
    private const val ENTRY_CARD_PAD_Y = 9f
    private const val ENTRY_CARD_INNER_WIDTH = CONTENT_WIDTH - ENTRY_CARD_PAD_X * 2f
    private const val ENTRY_CHIP_HEIGHT = 16f
    private const val ENTRY_CHIP_GAP_X = 5f
    private const val ENTRY_CHIP_GAP_Y = 5f
    private const val ENTRY_NOTE_ICON_SIZE = 11f
    private const val ENTRY_NOTE_ICON_GAP = 5f

    private val COLOR_TEXT = "#1C2026".toColorInt()
    private val COLOR_MUTED = "#5D6675".toColorInt()
    private val COLOR_BORDER = "#E1E5EE".toColorInt()
    private val COLOR_META_BG = "#F6F7FB".toColorInt()
    private val COLOR_BAR_TRACK = "#EDF0F6".toColorInt()

    private val COLOR_POS_BG = "#E7F6EC".toColorInt()
    private val COLOR_POS_FG = "#1B6B3A".toColorInt()
    private val COLOR_NEU_BG = "#EBF1F8".toColorInt()
    private val COLOR_NEU_FG = "#345275".toColorInt()
    private val COLOR_NEG_BG = "#FDECEC".toColorInt()
    private val COLOR_NEG_FG = "#9C2B2B".toColorInt()

    private data class ResolvedEntry(
        val entry: FeelEntry,
        val zonedTime: ZonedDateTime,
        val emotions: List<Emotion>
    )

    private data class EmotionFrequency(
        val emotion: Emotion,
        val count: Int,
        val entryPercentage: Double
    )

    private data class CategoryColors(
        val background: Int,
        val foreground: Int
    )

    private data class ChipSpec(
        val label: String,
        val category: EmotionCategory,
        val width: Float
    )

    private data class EntryCardMeasurement(
        val formattedTime: String,
        val feelCountLabel: String,
        val noteLayout: StaticLayout?,
        val chipRows: List<List<ChipSpec>>,
        val headerHeight: Float,
        val noteBlockHeight: Float,
        val chipsBlockHeight: Float,
        val totalHeight: Float
    )

    private class PdfPageWriter(
        private val document: PdfDocument,
        private val footerTextPaint: Paint,
        private val dividerPaint: Paint
    ) {
        var pageNumber: Int = 0
            private set
        var cursorY: Float = MARGIN_TOP
        private var currentPage: PdfDocument.Page? = null

        lateinit var canvas: Canvas
            private set

        init {
            startNewPage()
        }

        fun startNewPage() {
            finishCurrentPage()
            pageNumber += 1
            val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create()
            val page = document.startPage(pageInfo)
            currentPage = page
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            cursorY = MARGIN_TOP
        }

        fun ensureSpace(requiredHeight: Float): Boolean {
            if (cursorY > MARGIN_TOP && cursorY + requiredHeight > CONTENT_BOTTOM) {
                startNewPage()
                return true
            }
            return false
        }

        fun finish() {
            finishCurrentPage()
        }

        private fun finishCurrentPage() {
            val page = currentPage ?: return
            val pageCanvas = page.canvas
            pageCanvas.drawLine(
                MARGIN_X,
                FOOTER_LINE_Y,
                PAGE_WIDTH - MARGIN_X,
                FOOTER_LINE_Y,
                dividerPaint
            )
            footerTextPaint.textAlign = Paint.Align.LEFT
            pageCanvas.drawText(
                "FeelFile Emotion History • Export-Only Report",
                MARGIN_X,
                FOOTER_BASELINE_Y,
                footerTextPaint
            )
            footerTextPaint.textAlign = Paint.Align.RIGHT
            pageCanvas.drawText(
                "Page $pageNumber",
                PAGE_WIDTH - MARGIN_X,
                FOOTER_BASELINE_Y,
                footerTextPaint
            )
            footerTextPaint.textAlign = Paint.Align.LEFT
            document.finishPage(page)
            currentPage = null
        }
    }

    fun buildPdfBytes(
        entries: List<FeelEntry>,
        amount: Int,
        unit: ExportRangeUnit,
        customEmotions: List<CustomEmotion> = emptyList(),
        now: ZonedDateTime = ZonedDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): ByteArray {
        val entryFormatter = DateTimeFormatter.ofPattern(ENTRY_DATE_TIME_PATTERN, locale)
        val spanFormatter = DateTimeFormatter.ofPattern(SPAN_DATE_PATTERN, locale)
        val monthFormatter = DateTimeFormatter.ofPattern(MONTH_HEADER_PATTERN, locale)

        val customEmotionModels = customEmotions.map(CustomEmotion::toEmotion)
        val customById = customEmotionModels.associateBy { it.id }
        val catalogOrder = EmotionCatalog.allEmotionsWith(customEmotionModels)
            .mapIndexed { index, emotion -> emotion.id to index }
            .toMap()

        val resolvedEntries = entries.map { entry ->
            val zonedTime = Instant.ofEpochMilli(entry.timestampMillis).atZone(zoneId)
            val emotions = entry.emotionIds.mapNotNull { id ->
                EmotionCatalog.resolveById(id, customById)
            }
            ResolvedEntry(entry, zonedTime, emotions)
        }

        val totalEntries = resolvedEntries.size
        val emotionCounts = mutableMapOf<Emotion, Int>()
        val categoryCounts = EmotionCategory.entries.associateWith { 0 }.toMutableMap()
        var totalSelections = 0

        resolvedEntries.forEach { resolved ->
            resolved.emotions.forEach { emotion ->
                emotionCounts[emotion] = (emotionCounts[emotion] ?: 0) + 1
                categoryCounts[emotion.category] = (categoryCounts[emotion.category] ?: 0) + 1
                totalSelections++
            }
        }

        val frequencies = emotionCounts.entries
            .map { (emotion, count) ->
                val pct = if (totalEntries > 0) (count * 100.0) / totalEntries else 0.0
                EmotionFrequency(
                    emotion = emotion,
                    count = count,
                    entryPercentage = pct
                )
            }
            .sortedWith(
                compareByDescending<EmotionFrequency> { it.count }
                    .thenBy { catalogOrder[it.emotion.id] ?: Int.MAX_VALUE }
            )

        val maxFrequency = frequencies.maxOfOrNull { it.count }?.coerceAtLeast(1) ?: 1

        val entriesByMonth = linkedMapOf<YearMonth, MutableList<ResolvedEntry>>()
        resolvedEntries.forEach { item ->
            val yearMonth = YearMonth.from(item.zonedTime)
            entriesByMonth.getOrPut(yearMonth) { mutableListOf() }.add(item)
        }

        val rangeText = formatRangeLabel(amount, unit)
        val exportedAtText = entryFormatter.format(now)
        val actualSpanText = if (resolvedEntries.isNotEmpty()) {
            val oldest = spanFormatter.format(resolvedEntries.last().zonedTime)
            val newest = spanFormatter.format(resolvedEntries.first().zonedTime)
            if (oldest == newest) oldest else "$oldest –$newest"
        } else {
            "None"
        }

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 18f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 13f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaLabelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 7.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val metaValuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val tableCellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 9.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val tableNumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val badgeTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 8.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val monthTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val monthCountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val entryDatePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_TEXT
            textSize = 10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val entryCountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val entryNotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 9f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val noteIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 0.85f
        }
        val monthDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 1.4f
        }
        val thinDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_BORDER
            style = Paint.Style.STROKE
            strokeWidth = 0.6f
        }
        val footerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_MUTED
            textSize = 8f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        val document = PdfDocument()
        try {
            val writer = PdfPageWriter(
                document = document,
                footerTextPaint = footerTextPaint,
                dividerPaint = thinDividerPaint
            )

            // 1. Document Header & Summary Metadata
            drawHeaderAndSummary(
                writer = writer,
                exportedAtText = exportedAtText,
                rangeText = rangeText,
                actualSpanText = actualSpanText,
                totalEntries = totalEntries,
                totalSelections = totalSelections,
                titlePaint = titlePaint,
                subtitlePaint = subtitlePaint,
                metaLabelPaint = metaLabelPaint,
                metaValuePaint = metaValuePaint,
                fillPaint = fillPaint,
                strokePaint = strokePaint
            )

            // 2. Emotion Frequency Section
            writer.cursorY += 18f
            drawEmotionFrequencySection(
                writer = writer,
                categoryCounts = categoryCounts,
                totalSelections = totalSelections,
                frequencies = frequencies,
                maxFrequency = maxFrequency,
                locale = locale,
                sectionTitlePaint = sectionTitlePaint,
                subtitlePaint = subtitlePaint,
                tableHeaderPaint = tableHeaderPaint,
                tableCellPaint = tableCellPaint,
                tableNumPaint = tableNumPaint,
                badgeTextPaint = badgeTextPaint,
                fillPaint = fillPaint,
                thinDividerPaint = thinDividerPaint
            )

            // 3. History Entries Section
            writer.cursorY += 20f
            drawHistoryEntriesSection(
                writer = writer,
                entriesByMonth = entriesByMonth,
                entryFormatter = entryFormatter,
                monthFormatter = monthFormatter,
                sectionTitlePaint = sectionTitlePaint,
                monthTitlePaint = monthTitlePaint,
                monthCountPaint = monthCountPaint,
                monthDividerPaint = monthDividerPaint,
                entryDatePaint = entryDatePaint,
                entryCountPaint = entryCountPaint,
                entryNotePaint = entryNotePaint,
                noteIconPaint = noteIconPaint,
                badgeTextPaint = badgeTextPaint,
                fillPaint = fillPaint,
                strokePaint = strokePaint
            )

            writer.finish()

            val outputStream = ByteArrayOutputStream()
            document.writeTo(outputStream)
            return outputStream.toByteArray()
        } finally {
            document.close()
        }
    }

    private fun drawHeaderAndSummary(
        writer: PdfPageWriter,
        exportedAtText: String,
        rangeText: String,
        actualSpanText: String,
        totalEntries: Int,
        totalSelections: Int,
        titlePaint: TextPaint,
        subtitlePaint: TextPaint,
        metaLabelPaint: TextPaint,
        metaValuePaint: TextPaint,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        val titleLayout = buildStaticLayout("FeelFile Emotion History", titlePaint, CONTENT_WIDTH)
        drawStaticLayout(writer.canvas, titleLayout, MARGIN_X, writer.cursorY)
        writer.cursorY += titleLayout.height + 3f

        val subtitleLayout = buildStaticLayout("Exported on $exportedAtText", subtitlePaint, CONTENT_WIDTH)
        drawStaticLayout(writer.canvas, subtitleLayout, MARGIN_X, writer.cursorY)
        writer.cursorY += subtitleLayout.height + 12f

        val metaItems = listOf(
            "REQUESTED RANGE" to rangeText,
            "INCLUDED DATES" to actualSpanText,
            "ENTRIES" to totalEntries.toString(),
            "TOTAL FEELS LOGGED" to totalSelections.toString()
        )
        val boxGap = 8f
        val boxWidth = (CONTENT_WIDTH - boxGap * (metaItems.size - 1)) / metaItems.size.toFloat()
        val boxPadX = 8f
        val boxPadY = 7f
        val innerWidth = (boxWidth - boxPadX * 2f).coerceAtLeast(16f)

        val measuredBoxes = metaItems.map { (label, value) ->
            val labelLayout = buildStaticLayout(label, metaLabelPaint, innerWidth)
            val valueLayout = buildStaticLayout(value, metaValuePaint, innerWidth)
            Triple(labelLayout, valueLayout, labelLayout.height + 3f + valueLayout.height + boxPadY * 2f)
        }
        val boxHeight = measuredBoxes.maxOf { it.third }.coerceAtLeast(42f)

        val rect = RectF()
        measuredBoxes.forEachIndexed { index, (labelLayout, valueLayout, _) ->
            val left = MARGIN_X + index * (boxWidth + boxGap)
            rect.set(left, writer.cursorY, left + boxWidth, writer.cursorY + boxHeight)
            fillPaint.color = COLOR_META_BG
            writer.canvas.drawRoundRect(rect, 6f, 6f, fillPaint)
            writer.canvas.drawRoundRect(rect, 6f, 6f, strokePaint)

            drawStaticLayout(writer.canvas, labelLayout, left + boxPadX, writer.cursorY + boxPadY)
            drawStaticLayout(
                writer.canvas,
                valueLayout,
                left + boxPadX,
                writer.cursorY + boxPadY + labelLayout.height + 3f
            )
        }
        writer.cursorY += boxHeight
    }

    private fun drawEmotionFrequencySection(
        writer: PdfPageWriter,
        categoryCounts: Map<EmotionCategory, Int>,
        totalSelections: Int,
        frequencies: List<EmotionFrequency>,
        maxFrequency: Int,
        locale: Locale,
        sectionTitlePaint: TextPaint,
        subtitlePaint: TextPaint,
        tableHeaderPaint: Paint,
        tableCellPaint: TextPaint,
        tableNumPaint: Paint,
        badgeTextPaint: TextPaint,
        fillPaint: Paint,
        thinDividerPaint: Paint
    ) {
        writer.ensureSpace(74f)

        val headingLayout = buildStaticLayout("Emotion Frequency", sectionTitlePaint, CONTENT_WIDTH)
        drawStaticLayout(writer.canvas, headingLayout, MARGIN_X, writer.cursorY)
        writer.cursorY += headingLayout.height + 8f

        // Category summary badges
        val pillHeight = 18f
        val pillPadX = 8f
        val pillGapX = 6f
        val pillGapY = 5f
        var chipX = MARGIN_X
        var rowStarted = false

        EmotionCategory.entries.forEach { category ->
            val count = categoryCounts[category] ?: 0
            val pct = if (totalSelections > 0) (count * 100.0) / totalSelections else 0.0
            val label = "${category.displayName}: $count (${String.format(locale, "%.1f%%", pct)})"
            val chipWidth = (badgeTextPaint.measureText(label) + pillPadX * 2f).coerceAtMost(CONTENT_WIDTH)
            if (rowStarted && chipX + chipWidth > MARGIN_X + CONTENT_WIDTH) {
                writer.cursorY += pillHeight + pillGapY
                chipX = MARGIN_X
                writer.ensureSpace(pillHeight)
            }
            drawPillBadge(
                canvas = writer.canvas,
                text = label,
                left = chipX,
                top = writer.cursorY,
                width = chipWidth,
                height = pillHeight,
                colors = categoryColors(category),
                fillPaint = fillPaint,
                textPaint = badgeTextPaint
            )
            chipX += chipWidth + pillGapX
            rowStarted = true
        }
        if (rowStarted) {
            writer.cursorY += pillHeight + 10f
        }

        if (frequencies.isEmpty()) {
            val emptyLayout = buildStaticLayout(
                "No emotions recorded in this range.",
                subtitlePaint,
                CONTENT_WIDTH
            )
            drawStaticLayout(writer.canvas, emptyLayout, MARGIN_X, writer.cursorY)
            writer.cursorY += emptyLayout.height
            return
        }

        writer.ensureSpace(TABLE_HEADER_HEIGHT + 24f)
        drawFrequencyTableHeader(writer, tableHeaderPaint, thinDividerPaint)

        val emotionColX = MARGIN_X
        val categoryColX = emotionColX + COL_EMOTION_WIDTH
        val barColX = categoryColX + COL_CATEGORY_WIDTH
        val countRightX = barColX + COL_BAR_WIDTH + COL_COUNT_WIDTH - 4f
        val pctRightX = MARGIN_X + CONTENT_WIDTH
        val barTrackLeft = barColX + 4f
        val barTrackWidth = (COL_BAR_WIDTH - 12f).coerceAtLeast(24f)
        val barHeight = 6f
        val badgeHeight = 15f
        val barRect = RectF()

        frequencies.forEach { freq ->
            val labelLayout = buildStaticLayout(
                text = freq.emotion.label,
                paint = tableCellPaint,
                width = (COL_EMOTION_WIDTH - 8f).coerceAtLeast(32f)
            )
            val rowHeight = maxOf(labelLayout.height + 10f, 23f)
            if (writer.ensureSpace(rowHeight)) {
                drawFrequencyTableHeader(writer, tableHeaderPaint, thinDividerPaint)
            }

            val rowTop = writer.cursorY
            val rowBottom = rowTop + rowHeight
            val rowCenterY = (rowTop + rowBottom) / 2f

            // Emotion label
            drawStaticLayout(
                canvas = writer.canvas,
                layout = labelLayout,
                x = emotionColX,
                y = rowCenterY - labelLayout.height / 2f
            )

            // Category pill
            val catLabel = freq.emotion.category.displayName
            val catBadgeWidth = (badgeTextPaint.measureText(catLabel) + 12f)
                .coerceAtMost(COL_CATEGORY_WIDTH - 6f)
            drawPillBadge(
                canvas = writer.canvas,
                text = catLabel,
                left = categoryColX,
                top = rowCenterY - badgeHeight / 2f,
                width = catBadgeWidth,
                height = badgeHeight,
                colors = categoryColors(freq.emotion.category),
                fillPaint = fillPaint,
                textPaint = badgeTextPaint
            )

            // Distribution bar
            val barTop = rowCenterY - barHeight / 2f
            barRect.set(barTrackLeft, barTop, barTrackLeft + barTrackWidth, barTop + barHeight)
            fillPaint.color = COLOR_BAR_TRACK
            writer.canvas.drawRoundRect(barRect, barHeight / 2f, barHeight / 2f, fillPaint)

            val fillWidth = (barTrackWidth * (freq.count.toFloat() / maxFrequency.toFloat()))
                .coerceIn(0f, barTrackWidth)
            if (fillWidth > 0f) {
                barRect.set(barTrackLeft, barTop, barTrackLeft + fillWidth, barTop + barHeight)
                fillPaint.color = categoryColors(freq.emotion.category).foreground
                writer.canvas.drawRoundRect(barRect, barHeight / 2f, barHeight / 2f, fillPaint)
            }

            // Count & % of Entries
            val textBaseline = centeredBaseline(rowTop, rowBottom, tableNumPaint)
            writer.canvas.drawText(freq.count.toString(), countRightX, textBaseline, tableNumPaint)
            writer.canvas.drawText(
                String.format(locale, "%.1f%%", freq.entryPercentage),
                pctRightX,
                textBaseline,
                tableNumPaint
            )

            writer.canvas.drawLine(MARGIN_X, rowBottom, MARGIN_X + CONTENT_WIDTH, rowBottom, thinDividerPaint)
            writer.cursorY = rowBottom
        }
    }

    private fun drawFrequencyTableHeader(
        writer: PdfPageWriter,
        tableHeaderPaint: Paint,
        thinDividerPaint: Paint
    ) {
        val top = writer.cursorY
        val bottom = top + TABLE_HEADER_HEIGHT
        val baseline = centeredBaseline(top, bottom - 2f, tableHeaderPaint)

        val emotionColX = MARGIN_X
        val categoryColX = emotionColX + COL_EMOTION_WIDTH
        val barColX = categoryColX + COL_CATEGORY_WIDTH
        val countRightX = barColX + COL_BAR_WIDTH + COL_COUNT_WIDTH - 4f
        val pctRightX = MARGIN_X + CONTENT_WIDTH

        tableHeaderPaint.textAlign = Paint.Align.LEFT
        writer.canvas.drawText("Emotion", emotionColX, baseline, tableHeaderPaint)
        writer.canvas.drawText("Category", categoryColX, baseline, tableHeaderPaint)
        writer.canvas.drawText("Distribution", barColX + 4f, baseline, tableHeaderPaint)

        tableHeaderPaint.textAlign = Paint.Align.RIGHT
        writer.canvas.drawText("Count", countRightX, baseline, tableHeaderPaint)
        writer.canvas.drawText("% of Entries", pctRightX, baseline, tableHeaderPaint)
        tableHeaderPaint.textAlign = Paint.Align.LEFT

        writer.canvas.drawLine(MARGIN_X, bottom, MARGIN_X + CONTENT_WIDTH, bottom, thinDividerPaint)
        writer.cursorY = bottom
    }

    private fun drawHistoryEntriesSection(
        writer: PdfPageWriter,
        entriesByMonth: Map<YearMonth, List<ResolvedEntry>>,
        entryFormatter: DateTimeFormatter,
        monthFormatter: DateTimeFormatter,
        sectionTitlePaint: TextPaint,
        monthTitlePaint: Paint,
        monthCountPaint: Paint,
        monthDividerPaint: Paint,
        entryDatePaint: Paint,
        entryCountPaint: Paint,
        entryNotePaint: TextPaint,
        noteIconPaint: Paint,
        badgeTextPaint: TextPaint,
        fillPaint: Paint,
        strokePaint: Paint
    ) {
        writer.ensureSpace(76f)
        val headingLayout = buildStaticLayout("History Entries", sectionTitlePaint, CONTENT_WIDTH)
        drawStaticLayout(writer.canvas, headingLayout, MARGIN_X, writer.cursorY)
        writer.cursorY += headingLayout.height + 6f

        val maxPageBodyHeight = CONTENT_BOTTOM - MARGIN_TOP
        val cardRect = RectF()

        var isFirstMonth = true
        entriesByMonth.forEach { (yearMonth, monthEntries) ->
            if (!isFirstMonth) {
                writer.cursorY += 8f
            }
            isFirstMonth = false

            val measuredEntries = monthEntries.map { resolved ->
                measureEntryCard(
                    resolved = resolved,
                    entryFormatter = entryFormatter,
                    entryNotePaint = entryNotePaint,
                    badgeTextPaint = badgeTextPaint
                )
            }

            val firstEntryLookahead = measuredEntries.firstOrNull()?.totalHeight?.coerceAtMost(120f) ?: 0f
            writer.ensureSpace(MONTH_HEADER_HEIGHT + 8f + firstEntryLookahead)

            val monthTitle = monthFormatter.format(yearMonth.atDay(1))
            val monthCountLabel = if (monthEntries.size == 1) "1 entry" else "${monthEntries.size} entries"
            val headerTop = writer.cursorY
            val headerBottom = headerTop + MONTH_HEADER_HEIGHT
            val titleBaseline = centeredBaseline(headerTop, headerBottom - 3f, monthTitlePaint)

            writer.canvas.drawText(monthTitle, MARGIN_X, titleBaseline, monthTitlePaint)
            writer.canvas.drawText(monthCountLabel, MARGIN_X + CONTENT_WIDTH, titleBaseline, monthCountPaint)
            writer.canvas.drawLine(
                MARGIN_X,
                headerBottom,
                MARGIN_X + CONTENT_WIDTH,
                headerBottom,
                monthDividerPaint
            )
            writer.cursorY = headerBottom + 8f

            measuredEntries.forEach { card ->
                if (card.totalHeight <= maxPageBodyHeight) {
                    writer.ensureSpace(card.totalHeight)
                    val cardTop = writer.cursorY
                    val cardBottom = cardTop + card.totalHeight
                    cardRect.set(MARGIN_X, cardTop, MARGIN_X + CONTENT_WIDTH, cardBottom)
                    fillPaint.color = Color.WHITE
                    writer.canvas.drawRoundRect(cardRect, 8f, 8f, fillPaint)
                    writer.canvas.drawRoundRect(cardRect, 8f, 8f, strokePaint)

                    var innerY = cardTop + ENTRY_CARD_PAD_Y
                    val innerLeft = MARGIN_X + ENTRY_CARD_PAD_X
                    val innerRight = MARGIN_X + CONTENT_WIDTH - ENTRY_CARD_PAD_X

                    val headerBaseline = centeredBaseline(innerY, innerY + card.headerHeight, entryDatePaint)
                    writer.canvas.drawText(card.formattedTime, innerLeft, headerBaseline, entryDatePaint)
                    writer.canvas.drawText(card.feelCountLabel, innerRight, headerBaseline, entryCountPaint)
                    innerY += card.headerHeight

                    if (card.noteLayout != null) {
                        innerY += 6f
                        drawPencilPaperIcon(
                            canvas = writer.canvas,
                            top = innerY + 1f,
                            paint = noteIconPaint
                        )
                        drawStaticLayout(
                            canvas = writer.canvas,
                            layout = card.noteLayout,
                            x = innerLeft + ENTRY_NOTE_ICON_SIZE + ENTRY_NOTE_ICON_GAP,
                            y = innerY
                        )
                        innerY += maxOf(card.noteLayout.height.toFloat(), ENTRY_NOTE_ICON_SIZE)
                    }

                    if (card.chipRows.isNotEmpty()) {
                        innerY += 7f
                        card.chipRows.forEachIndexed { rowIndex, rowChips ->
                            var chipX = innerLeft
                            rowChips.forEach { chip ->
                                drawPillBadge(
                                    canvas = writer.canvas,
                                    text = chip.label,
                                    left = chipX,
                                    top = innerY,
                                    width = chip.width,
                                    height = ENTRY_CHIP_HEIGHT,
                                    colors = categoryColors(chip.category),
                                    fillPaint = fillPaint,
                                    textPaint = badgeTextPaint
                                )
                                chipX += chip.width + ENTRY_CHIP_GAP_X
                            }
                            innerY += ENTRY_CHIP_HEIGHT
                            if (rowIndex < card.chipRows.lastIndex) {
                                innerY += ENTRY_CHIP_GAP_Y
                            }
                        }
                    }

                    writer.cursorY = cardBottom + 8f
                } else {
                    // Fallback for unusually tall single entry exceeding one full page
                    val innerLeft = MARGIN_X + ENTRY_CARD_PAD_X
                    val innerRight = MARGIN_X + CONTENT_WIDTH - ENTRY_CARD_PAD_X
                    val headerAndNoteHeight = ENTRY_CARD_PAD_Y + card.headerHeight + card.noteBlockHeight
                    writer.ensureSpace(headerAndNoteHeight.coerceAtMost(maxPageBodyHeight))

                    val headerBaseline = centeredBaseline(
                        writer.cursorY,
                        writer.cursorY + card.headerHeight,
                        entryDatePaint
                    )
                    writer.canvas.drawText(card.formattedTime, innerLeft, headerBaseline, entryDatePaint)
                    writer.canvas.drawText(card.feelCountLabel, innerRight, headerBaseline, entryCountPaint)
                    writer.cursorY += card.headerHeight

                    if (card.noteLayout != null) {
                        writer.cursorY += 6f
                        drawPencilPaperIcon(
                            canvas = writer.canvas,
                            top = writer.cursorY + 1f,
                            paint = noteIconPaint
                        )
                        drawStaticLayout(
                            canvas = writer.canvas,
                            layout = card.noteLayout,
                            x = innerLeft + ENTRY_NOTE_ICON_SIZE + ENTRY_NOTE_ICON_GAP,
                            y = writer.cursorY
                        )
                        writer.cursorY += maxOf(card.noteLayout.height.toFloat(), ENTRY_NOTE_ICON_SIZE)
                    }

                    if (card.chipRows.isNotEmpty()) {
                        writer.cursorY += 7f
                        card.chipRows.forEach { rowChips ->
                            writer.ensureSpace(ENTRY_CHIP_HEIGHT + ENTRY_CHIP_GAP_Y)
                            var chipX = innerLeft
                            rowChips.forEach { chip ->
                                drawPillBadge(
                                    canvas = writer.canvas,
                                    text = chip.label,
                                    left = chipX,
                                    top = writer.cursorY,
                                    width = chip.width,
                                    height = ENTRY_CHIP_HEIGHT,
                                    colors = categoryColors(chip.category),
                                    fillPaint = fillPaint,
                                    textPaint = badgeTextPaint
                                )
                                chipX += chip.width + ENTRY_CHIP_GAP_X
                            }
                            writer.cursorY += ENTRY_CHIP_HEIGHT + ENTRY_CHIP_GAP_Y
                        }
                    }
                    writer.canvas.drawLine(
                        MARGIN_X,
                        writer.cursorY + 2f,
                        MARGIN_X + CONTENT_WIDTH,
                        writer.cursorY + 2f,
                        strokePaint
                    )
                    writer.cursorY += 10f
                }
            }
        }
    }

    private fun measureEntryCard(
        resolved: ResolvedEntry,
        entryFormatter: DateTimeFormatter,
        entryNotePaint: TextPaint,
        badgeTextPaint: TextPaint
    ): EntryCardMeasurement {
        val formattedTime = entryFormatter.format(resolved.zonedTime)
        val feelCountLabel = if (resolved.emotions.size == 1) "1 feel" else "${resolved.emotions.size} feels"
        val headerHeight = 14f

        val trimmedNote = resolved.entry.note?.trim()?.takeIf { it.isNotEmpty() }
        val noteLayout = trimmedNote?.let { noteText ->
            buildStaticLayout(
                text = noteText,
                paint = entryNotePaint,
                width = (ENTRY_CARD_INNER_WIDTH - ENTRY_NOTE_ICON_SIZE - ENTRY_NOTE_ICON_GAP).coerceAtLeast(48f)
            )
        }
        val noteBlockHeight = if (noteLayout != null) {
            6f + maxOf(noteLayout.height.toFloat(), ENTRY_NOTE_ICON_SIZE)
        } else {
            0f
        }

        val chipPadX = 7f
        val maxChipTextWidth = (ENTRY_CARD_INNER_WIDTH - chipPadX * 2f).coerceAtLeast(24f)
        val chipRows = mutableListOf<List<ChipSpec>>()
        var currentRow = mutableListOf<ChipSpec>()
        var currentRowWidth = 0f

        resolved.emotions.forEach { emotion ->
            val displayLabel = TextUtils.ellipsize(
                emotion.label,
                badgeTextPaint,
                maxChipTextWidth,
                TextUtils.TruncateAt.END
            ).toString()
            val chipWidth = (badgeTextPaint.measureText(displayLabel) + chipPadX * 2f)
                .coerceAtMost(ENTRY_CARD_INNER_WIDTH)

            if (currentRow.isNotEmpty() && currentRowWidth + ENTRY_CHIP_GAP_X + chipWidth > ENTRY_CARD_INNER_WIDTH) {
                chipRows.add(currentRow)
                currentRow = mutableListOf()
                currentRowWidth = 0f
            }
            if (currentRow.isNotEmpty()) {
                currentRowWidth += ENTRY_CHIP_GAP_X
            }
            currentRow.add(
                ChipSpec(
                    label = displayLabel,
                    category = emotion.category,
                    width = chipWidth
                )
            )
            currentRowWidth += chipWidth
        }
        if (currentRow.isNotEmpty()) {
            chipRows.add(currentRow)
        }

        val chipsBlockHeight = if (chipRows.isNotEmpty()) {
            7f + chipRows.size * ENTRY_CHIP_HEIGHT + (chipRows.size - 1) * ENTRY_CHIP_GAP_Y
        } else {
            0f
        }

        val totalHeight = ENTRY_CARD_PAD_Y * 2f + headerHeight + noteBlockHeight + chipsBlockHeight
        return EntryCardMeasurement(
            formattedTime = formattedTime,
            feelCountLabel = feelCountLabel,
            noteLayout = noteLayout,
            chipRows = chipRows,
            headerHeight = headerHeight,
            noteBlockHeight = noteBlockHeight,
            chipsBlockHeight = chipsBlockHeight,
            totalHeight = totalHeight
        )
    }

    private fun drawPillBadge(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        colors: CategoryColors,
        fillPaint: Paint,
        textPaint: TextPaint
    ) {
        val rect = RectF(left, top, left + width, top + height)
        val radius = height / 2f
        fillPaint.color = colors.background
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        textPaint.color = colors.foreground
        textPaint.textAlign = Paint.Align.CENTER
        val baseline = centeredBaseline(top, top + height, textPaint)
        canvas.drawText(text, left + width / 2f, baseline, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawPencilPaperIcon(
        canvas: Canvas,
        top: Float,
        paint: Paint
    ) {
        val scale = ENTRY_NOTE_ICON_SIZE / 24f
        paint.strokeWidth = 1.8f * scale
        canvas.withTranslation(MARGIN_X + ENTRY_CARD_PAD_X, top) {
            scale(scale, scale)

            val paperPath = Path().apply {
                moveTo(14f, 4.5f)
                lineTo(3.5f, 4.5f)
                lineTo(3.5f, 20.5f)
                lineTo(18f, 20.5f)
                lineTo(18f, 12f)
            }
            drawPath(paperPath, paint)

            drawLine(6.5f, 9f, 10f, 9f, paint)
            drawLine(6.5f, 13.5f, 9f, 13.5f, paint)
            drawLine(6.5f, 17f, 15f, 17f, paint)

            val pencilPath = Path().apply {
                moveTo(10.5f, 13.5f)
                lineTo(11.6f, 9.8f)
                lineTo(18.3f, 3.1f)
                lineTo(20.9f, 5.7f)
                lineTo(14.2f, 12.4f)
                close()
            }
            drawPath(pencilPath, paint)
        }
    }

    private fun buildStaticLayout(
        text: CharSequence,
        paint: TextPaint,
        width: Float
    ): StaticLayout {
        val widthPx = ceil(width).toInt().coerceAtLeast(1)
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paint, widthPx)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(0f, 1.15f)
            .setIncludePad(false)
            .build()
    }

    private fun drawStaticLayout(
        canvas: Canvas,
        layout: StaticLayout,
        x: Float,
        y: Float
    ) {
        canvas.withTranslation(x, y) {
            layout.draw(this)
        }
    }

    private fun centeredBaseline(top: Float, bottom: Float, paint: Paint): Float {
        val fm = paint.fontMetrics
        return (top + bottom) / 2f - (fm.ascent + fm.descent) / 2f
    }

    private fun formatRangeLabel(amount: Int, unit: ExportRangeUnit): String {
        val unitWord = if (amount == 1) unit.singularLabel else unit.pluralLabel.lowercase(Locale.US)
        return "Last $amount$unitWord"
    }

    private fun categoryColors(category: EmotionCategory): CategoryColors {
        return when (category) {
            EmotionCategory.POSITIVE -> CategoryColors(COLOR_POS_BG, COLOR_POS_FG)
            EmotionCategory.NEUTRAL -> CategoryColors(COLOR_NEU_BG, COLOR_NEU_FG)
            EmotionCategory.NEGATIVE -> CategoryColors(COLOR_NEG_BG, COLOR_NEG_FG)
        }
    }
}