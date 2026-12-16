// SPDX-License-Identifier: GPL-3.0-only
// Wboard: provjera, preuzimanje i instalacija nove verzije s GitHub Releases.
package helium314.keyboard.settings

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import helium314.keyboard.latin.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

object WboardUpdater {
    private const val REPO = "egredzija58-web/Wboard"

    fun number(version: String): Int = version.removePrefix("v").substringAfter(".", "").toIntOrNull() ?: 0
    fun installedNumber() = number(BuildConfig.VERSION_NAME)

    /** Oznaka najnovije verzije (npr. "v1.4"), ili null ako nema veze. */
    suspend fun latestTag(): String? = withContext(Dispatchers.IO) {
        val c = URL("https://github.com/$REPO/releases/latest").openConnection() as HttpURLConnection
        try {
            c.instanceFollowRedirects = false
            c.connectTimeout = 15000
            c.readTimeout = 15000
            c.connect()
            c.getHeaderField("Location")?.substringAfter("/tag/", "")?.takeIf { it.isNotEmpty() }
        } finally { c.disconnect() }
    }

    suspend fun download(ctx: Context, tag: String, onProgress: (Float) -> Unit): File = withContext(Dispatchers.IO) {
        val dir = File(ctx.cacheDir, "updates").apply { mkdirs() }
        val out = File(dir, "Wboard.apk")
        var url = URL("https://github.com/$REPO/releases/download/$tag/Wboard.apk")
        var c: HttpURLConnection
        var hops = 0
        while (true) { // GitHub preusmjerava na drugi poslužitelj
            c = url.openConnection() as HttpURLConnection
            c.instanceFollowRedirects = false
            c.connectTimeout = 20000
            c.readTimeout = 30000
            val code = c.responseCode
            if (code in 300..399 && hops++ < 5) {
                url = URL(url, c.getHeaderField("Location")); c.disconnect(); continue
            }
            if (code != 200) { c.disconnect(); throw Exception("Greška pri preuzimanju ($code)") }
            break
        }
        val total = c.contentLengthLong
        c.inputStream.use { input ->
            out.outputStream().use { o ->
                val buf = ByteArray(64 * 1024)
                var done = 0L
                while (true) {
                    val n = input.read(buf)
                    if (n < 0) break
                    o.write(buf, 0, n)
                    done += n
                    if (total > 0) onProgress(done.toFloat() / total)
                }
            }
        }
        c.disconnect()
        out
    }

    fun canInstall(ctx: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.O || ctx.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(ctx: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            ctx.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${ctx.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    @Suppress("DEPRECATION")
    private fun certs(info: PackageInfo?): Set<String> {
        if (info == null) return emptySet()
        val sigs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) info.signingInfo?.apkContentsSigners ?: emptyArray() else info.signatures ?: emptyArray()
        return sigs.map { MessageDigest.getInstance("SHA-256").digest(it.toByteArray()).joinToString("") { b -> "%02x".format(b) } }.toSet()
    }

    /** Je li preuzeti APK potpisan istim ključem kao instalirana aplikacija. */
    @Suppress("DEPRECATION")
    fun sameSignature(ctx: Context, apk: File): Boolean {
        val pm = ctx.packageManager
        val flag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES
        val installed = certs(pm.getPackageInfo(ctx.packageName, flag))
        val archive = pm.getPackageArchiveInfo(apk.absolutePath, flag)
        if (archive == null) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.applicationInfo?.sourceDir = apk.absolutePath
            archive.applicationInfo?.publicSourceDir = apk.absolutePath
        }
        val downloaded = certs(archive)
        return downloaded.isNotEmpty() && downloaded == installed
    }

    fun install(ctx: Context, apk: File) {
        val uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".updates", apk)
        val i = Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        ctx.startActivity(i)
    }
}
