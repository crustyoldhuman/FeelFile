// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.data

data class AppUpdateInfo(
    val latestVersion: String,
    val releaseUrl: String
)

interface UpdateChecker {
    suspend fun checkForUpdate(currentVersionName: String): AppUpdateInfo?
}