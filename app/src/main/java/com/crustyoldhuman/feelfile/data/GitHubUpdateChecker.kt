// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.data

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseUrl: String
)

class GitHubUpdateChecker(
    private val owner: String = GITHUB_OWNER,
    private val repo: String = GITHUB_REPO
) {

    suspend fun checkForUpdate(currentVersionName: String): AppUpdateInfo? {
        val currentVersion = SemanticVersion.parse(currentVersionName) ?: return null

        return withContext(Dispatchers.IO) {
            var connection: HttpURLConnection? = null
            try {
                val url = URL("https://api.github.com/repos/$owner/$repo/releases/latest")
                connection = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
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
        val major: Int,
        val minor: Int,
        val patch: Int
    ) : Comparable<SemanticVersion> {
        val canonical: String
            get() = "$major.$minor.$patch"

        override fun compareTo(other: SemanticVersion): Int {
            if (major != other.major) return major.compareTo(other.major)
            if (minor != other.minor) return minor.compareTo(other.minor)
            return patch.compareTo(other.patch)
        }

        companion object {
            fun parse(raw: String): SemanticVersion? {
                val cleaned = raw.trim().removePrefix("v").removePrefix("V")
                val parts = cleaned.split('.')
                if (parts.size != 3) return null
                val major = parts[0].toIntOrNull()?.takeIf { it >= 0 } ?: return null
                val minor = parts[1].toIntOrNull()?.takeIf { it >= 0 } ?: return null
                val patch = parts[2].toIntOrNull()?.takeIf { it >= 0 } ?: return null
                return SemanticVersion(major, minor, patch)
            }
        }
    }

    companion object {
        private const val GITHUB_OWNER = "crustyoldhuman"
        private const val GITHUB_REPO = "FeelFile"
        private const val TIMEOUT_MS = 5_000
    }
}