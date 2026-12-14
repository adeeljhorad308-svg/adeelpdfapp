package com.adeelit.pdf.core.common

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FileNamesTest {

    @Test
    fun cleanDisplayName_removesToolAndTimestamp() {
        assertThat(cleanDisplayName("T_five_compress_20261211_1904.pdf")).isEqualTo("T_five.pdf")
        assertThat(cleanDisplayName("Report_rotate_20261211_2203.pdf")).isEqualTo("Report.pdf")
        assertThat(cleanDisplayName("Notes_merge_20261211_1200.pdf")).isEqualTo("Notes.pdf")
        assertThat(cleanDisplayName("Form_protect_20261211_1643.pdf")).isEqualTo("Form.pdf")
        assertThat(cleanDisplayName("Form_sign_20261211_1642.pdf")).isEqualTo("Form.pdf")
    }

    @Test
    fun cleanDisplayName_keepsCollisionSuffixRemovedAndOtherNamesUnchanged() {
        assertThat(cleanDisplayName("Report_compress_20261211_1904_2.pdf")).isEqualTo("Report.pdf")
        assertThat(cleanDisplayName("My holiday.pdf")).isEqualTo("My holiday.pdf")
        assertThat(cleanDisplayName("T_five.pdf")).isEqualTo("T_five.pdf")
    }

    @Test
    fun cleanDisplayName_stripsChainedSuffixes() {
        assertThat(cleanDisplayName("Scan_compress_20261209_1507_compress_20261209_1508_rotate_20261209_1509.pdf"))
            .isEqualTo("Scan.pdf")
    }

    @Test
    fun cleanDisplayName_stripsImagesToPdfAndPdfToWord() {
        assertThat(cleanDisplayName("images_document_images_to_pdf_20261212_0659.pdf"))
            .isEqualTo("images_document.pdf")
        assertThat(cleanDisplayName("images_document_images_to_pdf_20261212_0659_pdf_to_word_20261212_0708.docx"))
            .isEqualTo("images_document.docx")
    }

    @Test
    fun cleanDisplayName_neverReturnsEmpty() {
        assertThat(cleanDisplayName("_compress_20261211_1904.pdf")).isNotEmpty()
    }
}
