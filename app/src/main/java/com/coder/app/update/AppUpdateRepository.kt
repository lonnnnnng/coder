package com.coder.app.update

import com.coder.app.BuildConfig
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.net.URL
import javax.net.ssl.HttpsURLConnection

/** 只从固定 GitHub 仓库读取正式版信息，设置页拿到新版后直接交给浏览器下载。 @author long */
class AppUpdateRepository {
    suspend fun fetchLatestRelease(): AppRelease = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val connection = openConnection(LATEST_RELEASE_URL, "application/vnd.github+json")
        try {
            requireSuccessful(connection, "检查更新")
            GitHubUrlPolicy.requireTrusted(connection.url.toString())
            AppReleaseParser.parse(readTextLimited(connection.inputStream, MAX_RELEASE_JSON_BYTES))
        } finally {
            connection.disconnect()
        }
    }

    private fun openConnection(url: String, accept: String): HttpsURLConnection {
        GitHubUrlPolicy.requireTrusted(url)
        return (URL(url).openConnection() as HttpsURLConnection).apply {
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            instanceFollowRedirects = true
            setRequestProperty("Accept", accept)
            setRequestProperty("User-Agent", "Coder/${BuildConfig.VERSION_NAME}")
            setRequestProperty("X-GitHub-Api-Version", GITHUB_API_VERSION)
        }
    }

    private fun requireSuccessful(connection: HttpsURLConnection, operation: String) {
        val status = connection.responseCode
        require(status == HttpsURLConnection.HTTP_OK) { "$operation 失败（HTTP $status）" }
    }

    private fun readTextLimited(input: InputStream, maxBytes: Int): String {
        val output = ByteArrayOutputStream()
        input.use { source ->
            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var total = 0
            while (true) {
                val count = source.read(buffer)
                if (count < 0) break
                total += count
                require(total <= maxBytes) { "Release 响应内容过大" }
                output.write(buffer, 0, count)
            }
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/lonnnnnng/coder/releases/latest"
        const val GITHUB_API_VERSION = "2026-03-10"
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        const val MAX_RELEASE_JSON_BYTES = 512 * 1024
    }
}
