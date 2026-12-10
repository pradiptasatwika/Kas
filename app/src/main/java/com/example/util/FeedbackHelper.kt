package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import com.example.BuildConfig
import java.net.URLEncoder

enum class FeedbackCategory(
    val key: String,
    val label: String,
    val subjectPrefix: String,
    val githubLabel: String
) {
    SUGGESTION(
        key = "suggestion",
        label = "Saran Fitur",
        subjectPrefix = "Saran Fitur",
        githubLabel = "enhancement"
    ),
    BUG(
        key = "bug",
        label = "Lapor Bug",
        subjectPrefix = "Lapor Bug",
        githubLabel = "bug"
    )
}

object FeedbackHelper {
    const val DEVELOPER_EMAIL = "pradiptasatwika@gmail.com"
    const val DEVELOPER_WHATSAPP = "6281210154549"
    const val GITHUB_REPO_SLUG = "pradiptasatwika/Kas"

    fun buildSubject(category: FeedbackCategory, title: String, versionName: String = BuildConfig.VERSION_NAME): String {
        val cleanTitle = title.trim()
        return if (cleanTitle.isNotEmpty()) {
            "[KasFlo v$versionName] ${category.subjectPrefix}: $cleanTitle"
        } else {
            "[KasFlo v$versionName] ${category.subjectPrefix}"
        }
    }

    fun buildBody(
        category: FeedbackCategory,
        message: String,
        includeDeviceInfo: Boolean,
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        deviceSummary: String = currentDeviceSummary()
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Jenis: ${category.label}")
        sb.appendLine()
        sb.appendLine(message.trim())
        if (includeDeviceInfo) {
            sb.appendLine()
            sb.appendLine("---")
            sb.appendLine("Info Teknis:")
            sb.appendLine("- Aplikasi: KasFlo v$versionName (build $versionCode)")
            sb.appendLine("- Perangkat: $deviceSummary")
        }
        return sb.toString().trimEnd()
    }

    fun buildMailtoUriString(
        category: FeedbackCategory,
        title: String,
        message: String,
        includeDeviceInfo: Boolean,
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        deviceSummary: String = currentDeviceSummary()
    ): String {
        val subject = encodeQueryComponent(buildSubject(category, title, versionName))
        val body = encodeQueryComponent(
            buildBody(category, message, includeDeviceInfo, versionName, versionCode, deviceSummary)
        )
        return "mailto:$DEVELOPER_EMAIL?subject=$subject&body=$body"
    }

    fun buildGitHubIssueUrl(
        category: FeedbackCategory,
        title: String,
        message: String,
        includeDeviceInfo: Boolean,
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        deviceSummary: String = currentDeviceSummary()
    ): String {
        val issueTitle = encodeQueryComponent(buildSubject(category, title, versionName))
        val issueBody = encodeQueryComponent(
            buildBody(category, message, includeDeviceInfo, versionName, versionCode, deviceSummary)
        )
        val label = encodeQueryComponent(category.githubLabel)
        return "https://github.com/$GITHUB_REPO_SLUG/issues/new?title=$issueTitle&labels=$label&body=$issueBody"
    }

    fun buildWhatsAppUrl(
        category: FeedbackCategory,
        title: String,
        message: String,
        includeDeviceInfo: Boolean,
        versionName: String = BuildConfig.VERSION_NAME,
        versionCode: Int = BuildConfig.VERSION_CODE,
        deviceSummary: String = currentDeviceSummary()
    ): String {
        val header = "*${buildSubject(category, title, versionName)}*"
        val body = buildBody(category, message, includeDeviceInfo, versionName, versionCode, deviceSummary)
        val encoded = encodeQueryComponent("$header\n\n$body")
        return "https://wa.me/$DEVELOPER_WHATSAPP?text=$encoded"
    }

    fun sendViaWhatsApp(
        context: Context,
        category: FeedbackCategory,
        title: String,
        message: String,
        includeDeviceInfo: Boolean
    ): String {
        val url = buildWhatsAppUrl(category, title, message, includeDeviceInfo)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        return try {
            context.startActivity(intent)
            "Membuka WhatsApp untuk mengirim masukan..."
        } catch (_: Exception) {
            copyFallbackToClipboard(context, category, title, message, includeDeviceInfo)
            "WhatsApp/browser tidak ditemukan. Pesan masukan disalin ke clipboard."
        }
    }

    fun sendViaEmail(
        context: Context,
        category: FeedbackCategory,
        title: String,
        message: String,
        includeDeviceInfo: Boolean
    ): String {
        val mailtoString = buildMailtoUriString(category, title, message, includeDeviceInfo)
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse(mailtoString)
        }
        return try {
            context.startActivity(Intent.createChooser(intent, "Kirim lewat aplikasi email"))
            "Membuka aplikasi email untuk mengirim masukan..."
        } catch (_: Exception) {
            copyFallbackToClipboard(context, category, title, message, includeDeviceInfo)
            "Aplikasi email tidak ditemukan. Pesan & alamat ($DEVELOPER_EMAIL) disalin ke clipboard."
        }
    }

    fun openGitHubIssue(
        context: Context,
        category: FeedbackCategory,
        title: String,
        message: String,
        includeDeviceInfo: Boolean
    ): String {
        val url = buildGitHubIssueUrl(category, title, message, includeDeviceInfo)
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        return try {
            context.startActivity(intent)
            "Membuka halaman GitHub Issues KasFlo..."
        } catch (_: Exception) {
            copyFallbackToClipboard(context, category, title, message, includeDeviceInfo)
            "Browser tidak ditemukan. Pesan masukan disalin ke clipboard."
        }
    }

    private fun copyFallbackToClipboard(
        context: Context,
        category: FeedbackCategory,
        title: String,
        message: String,
        includeDeviceInfo: Boolean
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val fullText = buildString {
            appendLine("Tujuan: $DEVELOPER_EMAIL")
            appendLine("Subjek: ${buildSubject(category, title)}")
            appendLine()
            append(buildBody(category, message, includeDeviceInfo))
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("Saran KasFlo", fullText))
    }

    private fun currentDeviceSummary(): String {
        val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
        val model = Build.MODEL?.trim().orEmpty()
        val device = if (model.startsWith(manufacturer, ignoreCase = true)) {
            model
        } else {
            "$manufacturer $model".trim()
        }.ifBlank { "Android" }
        val release = Build.VERSION.RELEASE?.ifBlank { "?" } ?: "?"
        return "$device (Android $release, API ${Build.VERSION.SDK_INT})"
    }

    private fun encodeQueryComponent(value: String): String {
        // URLEncoder encodes space as '+', whereas mailto: clients expect '%20'
        return URLEncoder.encode(value, Charsets.UTF_8.name()).replace("+", "%20")
    }
}
