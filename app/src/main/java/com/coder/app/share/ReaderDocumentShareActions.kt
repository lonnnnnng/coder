package com.coder.app.share

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import com.coder.app.BuildConfig
import com.coder.app.model.EntryLocation
import com.coder.app.model.OpenDocument
import java.io.File
import java.util.UUID

/** 文件查看页和编辑页共用的出站分享动作，始终给接收方只读内容授权。 @author long */
object ReaderDocumentShareActions {

    fun share(
        context: Context,
        document: OpenDocument,
        currentText: String,
        includeCurrentText: Boolean,
        onResult: (String) -> Unit,
    ) {
        var preparedFile: File? = null
        runCatching {
            val uri = if (includeCurrentText) {
                val file = createPreparedFile(context, document, currentText)
                preparedFile = file
                providerUri(context, file)
            } else {
                sourceUri(context, document.location)
            }
            context.startActivity(createChooserIntent(document.name, uri, document.name))
            onResult("已打开分享面板")
        }.onFailure { error ->
            // 只有系统分享面板启动失败时才删除中转文件，避免接收方打开面板后读不到附件。 @author long
            preparedFile?.delete()
            onResult("分享失败：${error.message ?: error.javaClass.simpleName}")
        }
    }

    internal fun createChooserIntent(
        context: Context,
        document: OpenDocument,
        currentText: String,
        includeCurrentText: Boolean,
    ): Intent {
        val uri = if (includeCurrentText) {
            providerUri(context, createPreparedFile(context, document, currentText))
        } else {
            sourceUri(context, document.location)
        }
        return createChooserIntent(document.name, uri, document.name)
    }

    private fun createChooserIntent(
        title: String,
        uri: Uri,
        displayName: String,
    ): Intent {
        val mimeType = MimeTypeMap.getSingleton()
            .getMimeTypeFromExtension(displayName.substringAfterLast('.', "").lowercase())
            ?: "text/plain"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(displayName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "分享文件").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    private fun createPreparedFile(
        context: Context,
        document: OpenDocument,
        text: String,
    ): File {
        val directory = File(context.cacheDir, SHARE_DIRECTORY).apply {
            mkdirs()
            // 分享目标何时读取 URI 不可预测，保留一天后再清理，避免刚打开面板附件就失效。 @author long
            val deadline = System.currentTimeMillis() - SHARE_CACHE_MAX_AGE_MS
            listFiles()?.filter { it.lastModified() < deadline }?.forEach(File::deleteRecursively)
        }
        val safeName = document.name
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), "_")
            .ifBlank { "shared-file.txt" }
            .takeLast(MAX_SAFE_NAME_LENGTH)
        val shareDirectory = File(directory, UUID.randomUUID().toString()).apply {
            check(mkdirs()) { "无法创建分享附件暂存目录" }
        }
        val target = File(shareDirectory, safeName)
        return runCatching {
            target.writeBytes(document.encoding.encode(text))
            target
        }.getOrElse { error ->
            shareDirectory.deleteRecursively()
            throw error
        }
    }

    private fun sourceUri(context: Context, location: EntryLocation): Uri = when (location) {
        is EntryLocation.Local -> providerUri(context, location.file)
        is EntryLocation.Saf -> when (location.uri.scheme) {
            "content" -> location.uri
            "file" -> providerUri(context, File(requireNotNull(location.uri.path)))
            else -> error("当前文件来源不能分享")
        }
    }

    private fun providerUri(context: Context, file: File): Uri {
        val target = file.canonicalFile
        // FileProvider 只开放应用文件和专用分享缓存目录，确保草稿附件可读且不会暴露其他缓存。 @author long
        val allowedRoots = listOf(
            context.filesDir.canonicalFile,
            File(context.cacheDir, SHARE_DIRECTORY).canonicalFile,
        )
        require(allowedRoots.any { target.path.startsWith(it.path + File.separator) }) {
            "只能分享 Coder 管理的文件或分享附件"
        }
        return FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.files", target)
    }

    private const val SHARE_DIRECTORY = "shared-files"
    private const val SHARE_CACHE_MAX_AGE_MS = 24L * 60L * 60L * 1_000L
    private const val MAX_SAFE_NAME_LENGTH = 80
}
