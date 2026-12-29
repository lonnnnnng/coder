package com.coder.app.share

import android.content.Intent
import android.provider.OpenableColumns
import androidx.core.content.IntentCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.coder.app.BuildConfig
import com.coder.app.model.EntryLocation
import com.coder.app.model.FileType
import com.coder.app.model.OpenDocument
import com.coder.app.model.TextEncoding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** 分享编辑中的文件时必须把当前草稿写入只读 content URI，不能退回磁盘旧文件。 @author long */
@RunWith(AndroidJUnit4::class)
class ReaderDocumentShareActionsInstrumentedTest {

    @Test
    fun currentDraftUsesReadOnlyFileProviderAttachment() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val source = File(context.filesDir, "projects/share-action-test/Main.kt").apply {
            parentFile?.mkdirs()
            writeText("旧内容")
        }
        val currentText = "fun main() { println(\"当前草稿\") }"
        try {
            val chooser = ReaderDocumentShareActions.createChooserIntent(
                context = context,
                document = OpenDocument(
                    name = source.name,
                    text = source.readText(),
                    fileType = FileType.KOTLIN,
                    canWrite = true,
                    location = EntryLocation.Local(source),
                    encoding = TextEncoding.UTF_8,
                ),
                currentText = currentText,
                includeCurrentText = true,
            )
            val sendIntent = requireNotNull(
                IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java),
            )
            val attachment = requireNotNull(
                IntentCompat.getParcelableExtra(sendIntent, Intent.EXTRA_STREAM, android.net.Uri::class.java),
            )
            assertEquals(Intent.ACTION_SEND, sendIntent.action)
            assertTrue(sendIntent.type.orEmpty().startsWith("text/"))
            assertEquals("${BuildConfig.APPLICATION_ID}.files", attachment.authority)
            assertTrue(sendIntent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
            val sharedName = context.contentResolver.query(
                attachment,
                arrayOf(OpenableColumns.DISPLAY_NAME),
                null,
                null,
                null,
            ).use { cursor ->
                requireNotNull(cursor)
                check(cursor.moveToFirst())
                cursor.getString(0)
            }
            assertEquals("Main.kt", sharedName)
            val sharedText = context.contentResolver.openInputStream(attachment).use { input ->
                requireNotNull(input).readBytes().toString(Charsets.UTF_8)
            }
            assertEquals(currentText, sharedText)
        } finally {
            File(context.cacheDir, "shared-files").deleteRecursively()
            source.delete()
        }
    }
}
