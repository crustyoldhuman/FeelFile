// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.export

import com.crustyoldhuman.feelfile.model.EmotionCatalog
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeFormatterBuilder
import java.util.Locale

data class ImportedFeelEntry(
    val timestampMillis: Long,
    val emotionIds: List<String>
)

enum class HtmlImportFormat {
    EMBEDDED_JSON,
    LEGACY_HTML
}

sealed interface HtmlImportParseResult {
    data class Success(
        val entries: List<ImportedFeelEntry>,
        val format: HtmlImportFormat,
        val skippedEntryCount: Int
    ) : HtmlImportParseResult

    data class Error(val message: String) : HtmlImportParseResult
}

object HistoryHtmlImporter {

    private const val LEGACY_DATE_TIME_PATTERN = "MMM d, yyyy '•' h:mm a"

    private val BACKUP_SCRIPT_REGEX = Regex(
        """<script\b[^>]*\bid\s*=\s*["']${HistoryHtmlExporter.BACKUP_SCRIPT_ID}["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val LEGACY_ARTICLE_REGEX = Regex(
        """<article\b[^>]*\bclass\s*=\s*["'][^"']*\bentry\b[^"']*["'][^>]*>(.*?)</article>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val LEGACY_DATE_REGEX = Regex(
        """<span\b[^>]*\bclass\s*=\s*["'][^"']*\bentry-date\b[^"']*["'][^>]*>(.*?)</span>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val LEGACY_CHIP_LIST_REGEX = Regex(
        """<div\b[^>]*\bclass\s*=\s*["'][^"']*\bchip-list\b[^"']*["'][^>]*>(.*?)</div>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val LEGACY_BADGE_REGEX = Regex(
        """<span\b[^>]*\bclass\s*=\s*["'][^"']*\bbadge\b[^"']*["'][^>]*>(.*?)</span>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val HTML_TAG_REGEX = Regex("<[^>]+>")
    private val WHITESPACE_REGEX = Regex("\\s+")
    private val NUMERIC_ENTITY_REGEX = Regex("&#(\\d+);")
    private val HEX_ENTITY_REGEX = Regex("&#x([0-9a-fA-F]+);", RegexOption.IGNORE_CASE)

    fun parse(
        html: String,
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.getDefault()
    ): HtmlImportParseResult {
        if (html.isBlank()) {
            return HtmlImportParseResult.Error("The selected file is empty.")
        }

        val backupMatch = BACKUP_SCRIPT_REGEX.find(html)
        if (backupMatch != null) {
            return parseEmbeddedJson(backupMatch.groupValues[1])
        }

        return parseLegacyHtml(html, zoneId, locale)
    }

    private fun parseEmbeddedJson(rawJson: String): HtmlImportParseResult {
        val root = runCatching { JSONObject(rawJson.trim()) }.getOrNull()
            ?: return HtmlImportParseResult.Error("The FeelFile backup data in this HTML file is corrupted.")

        val appName = root.optString("app", "")
        if (appName.isNotBlank() && !appName.equals(HistoryHtmlExporter.BACKUP_APP_NAME, ignoreCase = true)) {
            return HtmlImportParseResult.Error("This file is not a FeelFile backup.")
        }

        val entriesArray = root.optJSONArray("entries")
            ?: return HtmlImportParseResult.Error("No entries block found in this FeelFile backup.")

        val parsed = ArrayList<ImportedFeelEntry>(entriesArray.length())
        var skipped = 0

        for (i in 0 until entriesArray.length()) {
            val obj = entriesArray.optJSONObject(i)
            if (obj == null) {
                skipped++
                continue
            }

            val timestampMillis = obj.optLong("timestampMillis", -1L)
            val idsArray = obj.optJSONArray("emotionIds")
            if (timestampMillis <= 0L || idsArray == null) {
                skipped++
                continue
            }

            val validIds = LinkedHashSet<String>()
            for (j in 0 until idsArray.length()) {
                val rawId = idsArray.optString(j, "").trim()
                val canonicalId = EmotionCatalog.byId(rawId)?.id
                if (canonicalId != null) {
                    validIds.add(canonicalId)
                }
            }

            if (validIds.isEmpty()) {
                skipped++
                continue
            }

            parsed.add(
                ImportedFeelEntry(
                    timestampMillis = timestampMillis,
                    emotionIds = validIds.toList()
                )
            )
        }

        if (parsed.isEmpty()) {
            return HtmlImportParseResult.Error("No valid FeelFile entries were found in this backup.")
        }

        return HtmlImportParseResult.Success(
            entries = parsed,
            format = HtmlImportFormat.EMBEDDED_JSON,
            skippedEntryCount = skipped
        )
    }

    private fun parseLegacyHtml(
        html: String,
        zoneId: ZoneId,
        locale: Locale
    ): HtmlImportParseResult {
        val articleMatches = LEGACY_ARTICLE_REGEX.findAll(html).toList()
        if (articleMatches.isEmpty()) {
            return HtmlImportParseResult.Error("This file does not appear to be a FeelFile HTML export.")
        }

        val formatters = buildLegacyDateFormatters(locale)
        val parsed = ArrayList<ImportedFeelEntry>(articleMatches.size)
        var skipped = 0

        articleMatches.forEach { articleMatch ->
            val articleBody = articleMatch.groupValues[1]
            val dateText = LEGACY_DATE_REGEX.find(articleBody)
                ?.groupValues
                ?.get(1)
                ?.let(::cleanHtmlText)
            val timestampMillis = dateText?.let { parseLegacyTimestamp(it, formatters, zoneId) }

            val chipScope = LEGACY_CHIP_LIST_REGEX.find(articleBody)
                ?.groupValues
                ?.get(1)
                ?: articleBody

            val validIds = LinkedHashSet<String>()
            LEGACY_BADGE_REGEX.findAll(chipScope).forEach { badgeMatch ->
                val label = cleanHtmlText(badgeMatch.groupValues[1])
                val canonicalId = EmotionCatalog.byLabel(label)?.id
                if (canonicalId != null) {
                    validIds.add(canonicalId)
                }
            }

            if (timestampMillis == null || validIds.isEmpty()) {
                skipped++
            } else {
                parsed.add(
                    ImportedFeelEntry(
                        timestampMillis = timestampMillis,
                        emotionIds = validIds.toList()
                    )
                )
            }
        }

        if (parsed.isEmpty()) {
            return HtmlImportParseResult.Error("No valid FeelFile entries could be read from this HTML file.")
        }

        return HtmlImportParseResult.Success(
            entries = parsed,
            format = HtmlImportFormat.LEGACY_HTML,
            skippedEntryCount = skipped
        )
    }

    private fun buildLegacyDateFormatters(locale: Locale): List<DateTimeFormatter> {
        return listOf(locale, Locale.US, Locale.ENGLISH)
            .distinct()
            .map { candidateLocale ->
                DateTimeFormatterBuilder()
                    .parseCaseInsensitive()
                    .appendPattern(LEGACY_DATE_TIME_PATTERN)
                    .toFormatter(candidateLocale)
            }
    }

    private fun parseLegacyTimestamp(
        rawDateText: String,
        formatters: List<DateTimeFormatter>,
        zoneId: ZoneId
    ): Long? {
        val normalized = rawDateText
            .replace('\u00A0', ' ')
            .replace('\u202F', ' ')
            .replace(WHITESPACE_REGEX, " ")
            .trim()
        if (normalized.isEmpty()) return null

        for (formatter in formatters) {
            val parsed = runCatching {
                LocalDateTime.parse(normalized, formatter)
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    private fun cleanHtmlText(raw: String): String {
        val withoutTags = raw.replace(HTML_TAG_REGEX, "")
        return unescapeHtml(withoutTags).trim()
    }

    private fun unescapeHtml(text: String): String {
        var result = text
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&nbsp;", " ")
            .replace("&bull;", "•")

        result = NUMERIC_ENTITY_REGEX.replace(result) { match ->
            val codePoint = match.groupValues[1].toIntOrNull()
            if (codePoint != null && Character.isValidCodePoint(codePoint)) {
                String(Character.toChars(codePoint))
            } else {
                match.value
            }
        }
        result = HEX_ENTITY_REGEX.replace(result) { match ->
            val codePoint = match.groupValues[1].toIntOrNull(16)
            if (codePoint != null && Character.isValidCodePoint(codePoint)) {
                String(Character.toChars(codePoint))
            } else {
                match.value
            }
        }
        return result.replace("&amp;", "&")
    }
}