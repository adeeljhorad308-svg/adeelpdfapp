package com.adeelit.pdf.feature.auth

object UserMessageMapper {
    fun map(throwable: Throwable): String {
        return com.adeelit.pdf.core.common.UserMessageMapper.getFriendlyMessage(throwable)
    }
}
