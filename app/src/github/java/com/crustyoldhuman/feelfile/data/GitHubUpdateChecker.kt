// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.data

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

class GitHubUpdateChecker(
    private val owner: String = GITHUB_OWNER,
    private val repo: String = GITHUB_REPO
) : UpdateChecker {

    override suspend fun checkForUpdate(currentVersionName: String): AppUpdateInfo? {
        val currentVersion = SemanticVersion.parse(currentVersionName) ?: return null

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://api.github.com/repos/$owner/$repo/releases/latest")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    useCaches = false
                    connectTimeout = TIMEOUT_MS
                    readTimeout = TIMEOUT_MS
                    setRequestProperty("Accept", "application/vnd.github+json")
                    setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
                    setRequestProperty("User-Agent", "FeelFile/$currentVersionName")
                }

                if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                    return@withContext null
                }

                val responseBody = connection.inputStream
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }

                val json = JSONObject(responseBody)
                val tagName = json.optString("tag_name", "").trim()
                val releaseUrl = json.optString("html_url", "").trim()

                if (!releaseUrl.startsWith("https://github.com/")) {
                    return@withContext null
                }

                val latestVersion = SemanticVersion.parse(tagName) ?: return@withContext null
                if (latestVersion > currentVersion) {
                    AppUpdateInfo(
                        latestVersion = latestVersion.canonical,
                        releaseUrl = releaseUrl
                    )
                } else {
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            } finally {
                connection?.disconnect()
            }
        }
    }

    private data class SemanticVersion(
        val parts: List<Int>
    ) : Comparable<SemanticVersion> {
        val canonical: String
            get() {
                var end = parts.size
                while (end > 3 && parts[end - 1] == 0) {
                    end--
                }
                return parts.subList(0, end).joinToString(".")
            }

        override fun compareTo(other: SemanticVersion): Int {
            val maxLen = maxOf(parts.size, other.parts.size)
            for (i in 0 until maxLen) {
                val a = parts.getOrElse(i) { 0 }
                val b = other.parts.getOrElse(i) { 0 }
                if (a != b) return a.compareTo(b)
            }
            return 0
        }

        companion object {
            fun parse(raw: String): SemanticVersion? {
                val cleaned = raw.trim().removePrefix("v").removePrefix("V")
                val rawParts = cleaned.split('.')
                if (rawParts.size !in 3..4) return null
                val parsed = rawParts.map { segment ->
                    segment.toIntOrNull()?.takeIf { it >= 0 } ?: return null
                }
                return SemanticVersion(parsed)
            }
        }
    }

    companion object {
        private const val GITHUB_OWNER = "crustyoldhuman"
        private const val GITHUB_REPO = "FeelFile"
        private const val TIMEOUT_MS = 5_000
    }
}

fun createUpdateChecker(): UpdateChecker = GitHubUpdateChecker()