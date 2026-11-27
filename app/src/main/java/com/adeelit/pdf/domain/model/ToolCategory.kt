package com.adeelit.pdf.domain.model

import com.adeelit.pdf.R

enum class ToolCategory(val titleResId: Int) {
    POPULAR(R.string.category_popular),
    ORGANIZE(R.string.category_organize),
    OPTIMIZE(R.string.category_optimize),
    CONVERT(R.string.category_convert),
    EDIT(R.string.category_edit),
    SECURITY(R.string.category_security)
}
