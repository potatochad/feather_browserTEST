package com.example.browser

//It just an IDENTITY, like for acccount

import com.lazy.kotlin.utils.*
import com.lazy.kotlin.ui.*
import com.lazy.kotlin.utils.log.*
import com.lazy.kotlin.*
import com.lazy.kotlin.utils.string.*
import com.lazy.kotlin.utils.save.*



enum class FingerprintPreset(
    val displayName: Str,
    val description: Str,
    val userAgent: Str,
    val platform: Str,
    val vendor: Str,
    val hardwareConcurrency: Int,
    val deviceMemory: Int,
    val isMobile: Bool = no
) {
    DEFAULT(
        displayName = "Native Mobile (Android)",
        description = "Standard Android Chromium mobile browser identity",
        userAgent = "",
        platform = "Linux armv8l",
        vendor = "Google Inc.",
        hardwareConcurrency = 8,
        deviceMemory = 8,
        isMobile = true
    ),
    WINDOWS_DESKTOP(
        displayName = "Windows 11 Workstation (Chrome)",
        description = "High-spec Windows 11 desktop running Google Chrome",
        userAgent = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36",
        platform = "Win32",
        vendor = "Google Inc.",
        hardwareConcurrency = 16,
        deviceMemory = 16,
        isMobile = false
    ),

    //pretends to be X
    ANONYMOUS_STEALTH(
        displayName = "Google Pixel 9 Pro",
        description = "Pure Google Pixel Android 15 mobile Chrome identity",
        userAgent = "Mozilla/5.0 (Linux; Android 15; Pixel 9 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36",
        platform = "Linux aarch64",
        vendor = "Google Inc.",
        hardwareConcurrency = 8,
        deviceMemory = 16,
        isMobile = true
    );

    companion object {
        fun fromString(name: Str?): FingerprintPreset {
            if (name.isNullOrBlank()) return DEFAULT
            return try {
                valueOf(name)
            } catch (e: Exception) {
                DEFAULT
            }
        }
    }
}

