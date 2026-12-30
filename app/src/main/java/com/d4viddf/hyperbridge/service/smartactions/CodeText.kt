package com.d4viddf.hyperbridge.service.smartactions

import com.d4viddf.hyperbridge.models.SmartActionType
import com.d4viddf.hyperbridge.models.SmartActionsConfig

/** What an island may print for a notification. [pill] is null when it carries no verification code. */
data class CodeText(val title: String, val content: String, val pill: String?) {
    companion object {
        /** [label] stands in for the code when it must not be seen; while locked it replaces all the text. */
        fun resolve(
            title: String,
            content: String,
            source: String,
            config: SmartActionsConfig,
            locked: Boolean,
            label: String
        ): CodeText {
            val code = SmartActionsExtractor.extract(source, config, 1).firstOrNull()
                ?.takeIf { it.type == SmartActionType.OTP }?.value
            return when {
                code == null -> CodeText(title, content, null)
                locked -> CodeText(label, "", label)
                else -> CodeText(title, content, if (config.hideOtpCode) label else code)
            }
        }
    }
}
