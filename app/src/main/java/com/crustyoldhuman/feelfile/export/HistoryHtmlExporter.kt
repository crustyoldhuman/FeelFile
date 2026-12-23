// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.export

import com.crustyoldhuman.feelfile.model.CustomEmotion
import com.crustyoldhuman.feelfile.model.Emotion
import com.crustyoldhuman.feelfile.model.EmotionCatalog
import com.crustyoldhuman.feelfile.model.EmotionCategory
import com.crustyoldhuman.feelfile.model.FeelEntry
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class ExportRangeUnit(
    val pluralLabel: String,
    val singularLabel: String
) {
    WEEKS("Weeks", "week"),
    MONTHS("Months", "month")
}

enum class ExportFileFormat(
    val label: String,
    val extension: String,
    val mimeType: String
) {
    HTML("HTML", ".html", "text/html"),
    PDF("PDF", ".pdf", "application/pdf")
}

object HistoryHtmlExporter {

    internal const val BACKUP_SCRIPT_ID = "feelfile-backup"
    internal const val BACKUP_SCHEMA_VERSION = 3
    internal const val BACKUP_APP_NAME = "FeelFile"

    private const val FILE_DATE_PATTERN = "yyyy-MM-dd"
    private const val ENTRY_DATE_TIME_PATTERN = "MMM d, yyyy • h:mm a"
    private const val SPAN_DATE_PATTERN = "MMM d, yyyy"
    private const val MONTH_HEADER_PATTERN = "MMMM yyyy"
    private const val MAX_FILE_NAME_LENGTH = 120
    private val INVALID_FILE_NAME_CHARS = Regex("[\\\\/:*?\"<>|\\p{Cntrl}]")
    private val EXPORT_EXTENSION_REGEX = Regex("\\.(html?|pdf)$", RegexOption.IGNORE_CASE)

    private data class EmotionFrequency(
        val emotion: Emotion,
        val count: Int,
        val entryPercentage: Double
    )

    fun filterEntries(
        entries: List<FeelEntry>,
        amount: Int,
        unit: ExportRangeUnit,
        now: ZonedDateTime = ZonedDateTime.now()
    ): List<FeelEntry> {
        val safeAmount = amount.coerceAtLeast(1).toLong()
        val cutoffMillis = when (unit) {
            ExportRangeUnit.WEEKS -> now.minusWeeks(safeAmount)
            ExportRangeUnit.MONTHS -> now.minusMonths(safeAmount)
        }.toInstant().toEpochMilli()

        return entries
            .filter { it.timestampMillis >= cutoffMillis }
            .sortedWith(
                compareByDescending<FeelEntry> { it.timestampMillis }
                    .thenByDescending { it.id }
            )
    }

    fun suggestedBaseFileName(
        now: ZonedDateTime = ZonedDateTime.now(),
        locale: Locale = Locale.US
    ): String {
        val datePart = DateTimeFormatter.ofPattern(FILE_DATE_PATTERN, locale).format(now)
        return "FeelFile_History_$datePart"
    }

    fun sanitizeFileNameInput(rawName: String): String {
        return rawName
            .replace(INVALID_FILE_NAME_CHARS, "")
            .take(MAX_FILE_NAME_LENGTH)
    }

    fun resolveFileName(
        rawBaseName: String,
        format: ExportFileFormat = ExportFileFormat.HTML,
        now: ZonedDateTime = ZonedDateTime.now(),
        locale: Locale = Locale.US
    ): String {
        val cleaned = sanitizeFileNameInput(rawBaseName)
            .trim()
            .replace(EXPORT_EXTENSION_REGEX, "")
            .trim { it == '.' || it.isWhitespace() }
        val baseName = cleaned.ifBlank { suggestedBaseFileName(now, locale) }
        return "$baseName${format.extension}"
    }

    fun buildHtml(
        entries: List<FeelEntry>,
        amount: Int,
        unit: ExportRangeUnit,
        customEmotions: List<CustomEmotion> = emptyList(),
        now: ZonedDateTime = ZonedDateTime.now(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): String {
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
            Triple(entry, zonedTime, emotions)
        }

        val totalEntries = resolvedEntries.size
        val emotionCounts = mutableMapOf<Emotion, Int>()
        val categoryCounts = EmotionCategory.entries.associateWith { 0 }.toMutableMap()
        var totalSelections = 0

        resolvedEntries.forEach { (_, _, emotions) ->
            emotions.forEach { emotion ->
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

        val entriesByMonth = linkedMapOf<YearMonth, MutableList<Triple<FeelEntry, ZonedDateTime, List<Emotion>>>>()
        resolvedEntries.forEach { item ->
            val yearMonth = YearMonth.from(item.second)
            entriesByMonth.getOrPut(yearMonth) { mutableListOf() }.add(item)
        }

        val rangeText = formatRangeLabel(amount, unit)
        val exportedAtText = entryFormatter.format(now)
        val actualSpanText = if (resolvedEntries.isNotEmpty()) {
            val oldest = spanFormatter.format(resolvedEntries.last().second)
            val newest = spanFormatter.format(resolvedEntries.first().second)
            if (oldest == newest) oldest else "$oldest –$newest"
        } else {
            "None"
        }

        return buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("<html lang=\"en\">")
            appendLine("<head>")
            appendLine("  <meta charset=\"UTF-8\">")
            appendLine("  <meta name=\"viewport\" content=\"width=device-width, initial-scale=1.0\">")
            appendLine("  <title>FeelFile History Export</title>")
            appendLine("  <style>")
            appendLine("    :root {")
            appendLine("      --bg: #f6f7fb;")
            appendLine("      --surface: #ffffff;")
            appendLine("      --text: #1c2026;")
            appendLine("      --muted: #5d6675;")
            appendLine("      --border: #e1e5ee;")
            appendLine("      --pos-bg: #e7f6ec;")
            appendLine("      --pos-fg: #1b6b3a;")
            appendLine("      --neu-bg: #ebf1f8;")
            appendLine("      --neu-fg: #345275;")
            appendLine("      --neg-bg: #fdecec;")
            appendLine("      --neg-fg: #9c2b2b;")
            appendLine("      --bar-track: #edf0f6;")
            appendLine("    }")
            appendLine("    * { box-sizing: border-box; }")
            appendLine("    body {")
            appendLine("      margin: 0;")
            appendLine("      padding: 24px 16px 48px;")
            appendLine("      font-family: -apple-system, BlinkMacSystemFont, \"Segoe UI\", Roboto, Helvetica, Arial, sans-serif;")
            appendLine("      background: var(--bg);")
            appendLine("      color: var(--text);")
            appendLine("      line-height: 1.5;")
            appendLine("    }")
            appendLine("    .container { max-width: 860px; margin: 0 auto; }")
            appendLine("    .card {")
            appendLine("      background: var(--surface);")
            appendLine("      border: 1px solid var(--border);")
            appendLine("      border-radius: 12px;")
            appendLine("      padding: 20px;")
            appendLine("      margin-bottom: 20px;")
            appendLine("    }")
            appendLine("    h1 { margin: 0 0 6px; font-size: 1.75rem; }")
            appendLine("    h2 { margin: 0 0 14px; font-size: 1.25rem; }")
            appendLine("    h3 { margin: 20px 0 10px; font-size: 1.05rem; color: var(--muted); }")
            appendLine("    .subtitle { color: var(--muted); font-size: 0.92rem; margin: 0 0 16px; }")
            appendLine("    .meta-grid {")
            appendLine("      display: grid;")
            appendLine("      grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));")
            appendLine("      gap: 10px;")
            appendLine("    }")
            appendLine("    .meta-box {")
            appendLine("      background: var(--bg);")
            appendLine("      border: 1px solid var(--border);")
            appendLine("      border-radius: 8px;")
            appendLine("      padding: 10px 12px;")
            appendLine("    }")
            appendLine("    .meta-label { font-size: 0.78rem; color: var(--muted); text-transform: uppercase; letter-spacing: 0.03em; }")
            appendLine("    .meta-value { font-size: 1.02rem; font-weight: 600; margin-top: 2px; }")
            appendLine("    .category-summary {")
            appendLine("      display: flex;")
            appendLine("      flex-wrap: wrap;")
            appendLine("      gap: 8px;")
            appendLine("      margin-bottom: 16px;")
            appendLine("    }")
            appendLine("    .badge {")
            appendLine("      display: inline-block;")
            appendLine("      padding: 3px 10px;")
            appendLine("      border-radius: 999px;")
            appendLine("      font-size: 0.82rem;")
            appendLine("      font-weight: 600;")
            appendLine("    }")
            appendLine("    .cat-positive { background: var(--pos-bg); color: var(--pos-fg); }")
            appendLine("    .cat-neutral { background: var(--neu-bg); color: var(--neu-fg); }")
            appendLine("    .cat-negative { background: var(--neg-bg); color: var(--neg-fg); }")
            appendLine("    table { width: 100%; border-collapse: collapse; }")
            appendLine("    th, td { text-align: left; padding: 8px 6px; border-bottom: 1px solid var(--border); vertical-align: middle; }")
            appendLine("    th { font-size: 0.82rem; color: var(--muted); font-weight: 600; }")
            appendLine("    td.num, th.num { text-align: right; white-space: nowrap; }")
            appendLine("    .bar-cell { width: 32%; min-width: 90px; }")
            appendLine("    .bar-track { background: var(--bar-track); border-radius: 999px; height: 8px; overflow: hidden; }")
            appendLine("    .bar-fill { height: 100%; border-radius: 999px; }")
            appendLine("    .bar-positive { background: var(--pos-fg); }")
            appendLine("    .bar-neutral { background: var(--neu-fg); }")
            appendLine("    .bar-negative { background: var(--neg-fg); }")
            appendLine("    .month-header {")
            appendLine("      display: flex;")
            appendLine("      justify-content: space-between;")
            appendLine("      align-items: baseline;")
            appendLine("      border-bottom: 2px solid var(--border);")
            appendLine("      padding-bottom: 6px;")
            appendLine("      margin: 22px 0 12px;")
            appendLine("    }")
            appendLine("    .month-header:first-of-type { margin-top: 4px; }")
            appendLine("    .month-title { font-size: 1.05rem; font-weight: 700; }")
            appendLine("    .month-count { font-size: 0.85rem; color: var(--muted); }")
            appendLine("    .entry {")
            appendLine("      border: 1px solid var(--border);")
            appendLine("      border-radius: 10px;")
            appendLine("      padding: 12px 14px;")
            appendLine("      margin-bottom: 10px;")
            appendLine("      break-inside: avoid;")
            appendLine("    }")
            appendLine("    .entry-header {")
            appendLine("      display: flex;")
            appendLine("      justify-content: space-between;")
            appendLine("      align-items: baseline;")
            appendLine("      gap: 12px;")
            appendLine("      margin-bottom: 8px;")
            appendLine("    }")
            appendLine("    .entry-date { font-weight: 600; font-size: 0.96rem; }")
            appendLine("    .entry-count { color: var(--muted); font-size: 0.84rem; white-space: nowrap; }")
            appendLine("    .entry-note {")
            appendLine("      display: flex;")
            appendLine("      align-items: flex-start;")
            appendLine("      gap: 6px;")
            appendLine("      font-size: 0.9rem;")
            appendLine("      color: var(--muted);")
            appendLine("      margin-bottom: 8px;")
            appendLine("    }")
            appendLine("    .entry-note-icon {")
            appendLine("      flex-shrink: 0;")
            appendLine("      width: 15px;")
            appendLine("      height: 15px;")
            appendLine("      margin-top: 3px;")
            appendLine("    }")
            appendLine("    .chip-list { display: flex; flex-wrap: wrap; gap: 6px; }")
            appendLine("    @media print {")
            appendLine("      body { background: #ffffff; padding: 0; }")
            appendLine("      .card { border: none; padding: 0 0 16px; }")
            appendLine("    }")
            appendLine("  </style>")
            appendLine("</head>")
            appendLine("<body>")
            appendLine("  <main class=\"container\">")
            appendLine("    <section class=\"card\">")
            appendLine("      <h1>FeelFile Emotion History</h1>")
            appendLine("      <p class=\"subtitle\">Exported on ${escapeHtml(exportedAtText)}</p>")
            appendLine("      <div class=\"meta-grid\">")
            appendLine("        <div class=\"meta-box\"><div class=\"meta-label\">Requested Range</div><div class=\"meta-value\">${escapeHtml(rangeText)}</div></div>")
            appendLine("        <div class=\"meta-box\"><div class=\"meta-label\">Included Dates</div><div class=\"meta-value\">${escapeHtml(actualSpanText)}</div></div>")
            appendLine("        <div class=\"meta-box\"><div class=\"meta-label\">Entries</div><div class=\"meta-value\">$totalEntries</div></div>")
            appendLine("        <div class=\"meta-box\"><div class=\"meta-label\">Total Feels Logged</div><div class=\"meta-value\">$totalSelections</div></div>")
            appendLine("      </div>")
            appendLine("    </section>")

            appendLine("    <section class=\"card\">")
            appendLine("      <h2>Emotion Frequency</h2>")
            appendLine("      <div class=\"category-summary\">")
            EmotionCategory.entries.forEach { category ->
                val count = categoryCounts[category] ?: 0
                val pct = if (totalSelections > 0) (count * 100.0) / totalSelections else 0.0
                val pctFormatted = String.format(locale, "%.1f%%", pct)
                appendLine("        <span class=\"badge ${categoryCssClass(category)}\">${escapeHtml(category.displayName)}: $count ($pctFormatted)</span>")
            }
            appendLine("      </div>")

            if (frequencies.isEmpty()) {
                appendLine("      <p class=\"subtitle\">No emotions recorded in this range.</p>")
            } else {
                appendLine("      <table>")
                appendLine("        <thead>")
                appendLine("          <tr>")
                appendLine("            <th>Emotion</th>")
                appendLine("            <th>Category</th>")
                appendLine("            <th class=\"bar-cell\">Distribution</th>")
                appendLine("            <th class=\"num\">Count</th>")
                appendLine("            <th class=\"num\">% of Entries</th>")
                appendLine("          </tr>")
                appendLine("        </thead>")
                appendLine("        <tbody>")
                frequencies.forEach { freq ->
                    val widthPct = (freq.count * 100.0) / maxFrequency
                    val widthFormatted = String.format(Locale.US, "%.1f", widthPct)
                    val entryPctFormatted = String.format(locale, "%.1f%%", freq.entryPercentage)
                    val catClass = categoryCssClass(freq.emotion.category)
                    val barClass = barCssClass(freq.emotion.category)
                    appendLine("          <tr>")
                    appendLine("            <td>${escapeHtml(freq.emotion.label)}</td>")
                    appendLine("            <td><span class=\"badge $catClass\">${escapeHtml(freq.emotion.category.displayName)}</span></td>")
                    appendLine("            <td class=\"bar-cell\"><div class=\"bar-track\"><div class=\"bar-fill $barClass\" style=\"width: ${widthFormatted}%\"></div></div></td>")
                    appendLine("            <td class=\"num\">${freq.count}</td>")
                    appendLine("            <td class=\"num\">$entryPctFormatted</td>")
                    appendLine("          </tr>")
                }
                appendLine("        </tbody>")
                appendLine("      </table>")
            }
            appendLine("    </section>")

            appendLine("    <section class=\"card\">")
            appendLine("      <h2>History Entries</h2>")
            entriesByMonth.forEach { (yearMonth, monthEntries) ->
                val monthTitle = monthFormatter.format(yearMonth.atDay(1))
                val monthCountLabel = if (monthEntries.size == 1) "1 entry" else "${monthEntries.size} entries"
                appendLine("      <div class=\"month-header\">")
                appendLine("        <span class=\"month-title\">${escapeHtml(monthTitle)}</span>")
                appendLine("        <span class=\"month-count\">$monthCountLabel</span>")
                appendLine("      </div>")

                monthEntries.forEach { (entry, zonedTime, emotions) ->
                    val formattedTime = entryFormatter.format(zonedTime)
                    val feelCountLabel = if (emotions.size == 1) "1 feel" else "${emotions.size} feels"
                    val note = entry.note?.trim()?.takeIf { it.isNotEmpty() }
                    appendLine("      <article class=\"entry\">")
                    appendLine("        <div class=\"entry-header\">")
                    appendLine("          <span class=\"entry-date\">${escapeHtml(formattedTime)}</span>")
                    appendLine("          <span class=\"entry-count\">$feelCountLabel</span>")
                    appendLine("        </div>")
                    if (note != null) {
                        appendLine("        <div class=\"entry-note\"><svg class=\"entry-note-icon\" viewBox=\"0 0 24 24\" fill=\"none\" stroke=\"currentColor\" stroke-width=\"1.8\" stroke-linecap=\"round\" stroke-linejoin=\"round\" aria-hidden=\"true\"><path d=\"M14 4.5H3.5v16h14.5v-8.5\"/><path d=\"M6.5 9h3.5M6.5 13.5h2.5M6.5 17h8.5\"/><path d=\"M10.5 13.5l1.1-3.7 6.7-6.7 2.6 2.6-6.7 6.7-3.7 1.1z\"/></svg><span>${escapeHtml(note)}</span></div>")
                    }
                    appendLine("        <div class=\"chip-list\">")
                    emotions.forEach { emotion ->
                        appendLine("          <span class=\"badge ${categoryCssClass(emotion.category)}\">${escapeHtml(emotion.label)}</span>")
                    }
                    appendLine("        </div>")
                    appendLine("      </article>")
                }
            }
            appendLine("    </section>")
            appendLine("  </main>")
            val backupJson = buildBackupJson(
                resolvedEntries = resolvedEntries,
                customEmotions = customEmotions,
                exportedAtMillis = now.toInstant().toEpochMilli()
            )
            appendLine("  <script type=\"application/json\" id=\"$BACKUP_SCRIPT_ID\">")
            appendLine(backupJson)
            appendLine("  </script>")
            appendLine("</body>")
            appendLine("</html>")
        }
    }

    private fun formatRangeLabel(amount: Int, unit: ExportRangeUnit): String {
        val unitWord = if (amount == 1) unit.singularLabel else unit.pluralLabel.lowercase(Locale.US)
        return "Last $amount$unitWord"
    }

    private fun categoryCssClass(category: EmotionCategory): String {
        return when (category) {
            EmotionCategory.POSITIVE -> "cat-positive"
            EmotionCategory.NEUTRAL -> "cat-neutral"
            EmotionCategory.NEGATIVE -> "cat-negative"
        }
    }

    private fun barCssClass(category: EmotionCategory): String {
        return when (category) {
            EmotionCategory.POSITIVE -> "bar-positive"
            EmotionCategory.NEUTRAL -> "bar-neutral"
            EmotionCategory.NEGATIVE -> "bar-negative"
        }
    }

    private fun buildBackupJson(
        resolvedEntries: List<Triple<FeelEntry, ZonedDateTime, List<Emotion>>>,
        customEmotions: List<CustomEmotion>,
        exportedAtMillis: Long
    ): String {
        val customEmotionsArray = JSONArray()
        customEmotions.forEach { custom ->
            val customObj = JSONObject().apply {
                put("id", custom.id)
                put("label", custom.label)
                put("iconDrawableName", custom.iconDrawableName)
                put("category", custom.category.name)
                put("createdAtMillis", custom.createdAtMillis)
            }
            customEmotionsArray.put(customObj)
        }

        val entriesArray = JSONArray()
        resolvedEntries.forEach { (entry, _, emotions) ->
            if (emotions.isEmpty()) return@forEach
            val idsArray = JSONArray()
            emotions.forEach { emotion -> idsArray.put(emotion.id) }
            val normalizedNote = entry.note?.trim()?.takeIf { it.isNotEmpty() }
            val entryObj = JSONObject().apply {
                put("timestampMillis", entry.timestampMillis)
                put("emotionIds", idsArray)
                if (normalizedNote != null) {
                    put("note", normalizedNote)
                }
            }
            entriesArray.put(entryObj)
        }

        val root = JSONObject().apply {
            put("app", BACKUP_APP_NAME)
            put("schemaVersion", BACKUP_SCHEMA_VERSION)
            put("exportedAtMillis", exportedAtMillis)
            put("customEmotions", customEmotionsArray)
            put("entries", entriesArray)
        }
        return root.toString().replace("</", "<\\/")
    }

    private fun escapeHtml(text: String): String {
        return buildString(text.length) {
            text.forEach { ch ->
                when (ch) {
                    '&' -> append("&amp;")
                    '<' -> append("&lt;")
                    '>' -> append("&gt;")
                    '"' -> append("&quot;")
                    '\'' -> append("&#39;")
                    else -> append(ch)
                }
            }
        }
    }
}