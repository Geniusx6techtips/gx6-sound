// Tune GX6 — F-Droid flavour updater stub (v1.3.1).
//
// The F-Droid build contains NO self-updater and NO network code:
// updates come from F-Droid itself. This stub keeps the same API as
// the GitHub flavour's Updater so shared code compiles unchanged,
// but every entry point is a no-op that can never touch the network,
// download an APK, or prompt an install. The fdroid manifest also
// removes INTERNET and REQUEST_INSTALL_PACKAGES, so the capability
// is absent at the permission level too.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.update

import java.io.File

sealed class UpdateCheck {
    data class Ok(val release: ReleaseInfo) : UpdateCheck()
    data class Err(val message: String, val rateLimited: Boolean = false) : UpdateCheck()
}

object Updater {
    const val LATEST_API = ""
    const val RELEASES_PAGE = ""

    fun checkLatest(currentVersion: String): UpdateCheck =
        UpdateCheck.Err("Updates come from F-Droid.")

    fun downloadApk(
        asset: ReleaseAsset,
        dest: File,
        isCancelled: () -> Boolean,
        onProgress: (Int) -> Unit
    ): File? = null
}
