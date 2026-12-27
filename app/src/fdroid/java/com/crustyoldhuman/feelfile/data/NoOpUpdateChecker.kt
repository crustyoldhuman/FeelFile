// Copyright (C) 2026 <Kevin Stanislawski>
// SPDX-License-Identifier: GPL-3.0-only
package com.crustyoldhuman.feelfile.data

class NoOpUpdateChecker : UpdateChecker {
    override suspend fun checkForUpdate(currentVersionName: String): AppUpdateInfo? = null
}

fun createUpdateChecker(): UpdateChecker = NoOpUpdateChecker()