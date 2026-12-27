package com.coder.app

import android.content.Context
import android.content.res.AssetManager
import com.coder.app.ui.ReaderViewModel
import java.io.File

/** 测试 APK 自己展开 Debug 资源，确保正式应用不携带示例复制器或示例入口。 @author long */
internal fun prepareTestProject(context: Context, assetPath: String = "samples"): File {
    val target = File(context.cacheDir, "test-project-${System.nanoTime()}").apply { mkdirs() }
    copyTestAssetTree(context.assets, assetPath, target)
    return target
}

/** 保留 Debug 样例目录结构，Markdown 附件与源码相对路径才能按实际项目方式验证。 @author long */
private fun copyTestAssetTree(assets: AssetManager, assetPath: String, target: File) {
    val children = assets.list(assetPath).orEmpty()
    if (children.isEmpty()) {
        target.parentFile?.mkdirs()
        assets.open(assetPath).use { input -> target.outputStream().use(input::copyTo) }
        return
    }
    target.mkdirs()
    children.forEach { child -> copyTestAssetTree(assets, "$assetPath/$child", File(target, child)) }
}

/** 由测试夹具走应用共用的本地项目打开路径，不把演示项目行为打进正式 APK。 @author long */
internal fun ReaderViewModel.openTestProject(directory: File) {
    openLocalDirectory(directory)
}
