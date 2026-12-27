package com.coder.app.ui

import com.coder.app.update.AppRelease

/** @author long */
enum class AppUpdatePhase { IDLE, CHECKING, UP_TO_DATE, AVAILABLE, FAILED }

/** 更新页只需要呈现检查结果和新版本链接，下载交给系统浏览器完成。 @author long */
data class AppUpdateUiState(
    val phase: AppUpdatePhase = AppUpdatePhase.IDLE,
    val release: AppRelease? = null,
    val errorMessage: String? = null,
)
