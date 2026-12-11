package com.adeelit.pdf.core.files

import com.adeelit.pdf.domain.model.ToolType
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class FileNameGeneratorTest {

    @Test
    fun generateName_containsOriginalNameAndToolCode() {
        val generated = FileNameGenerator.generateName("my_report.pdf", ToolType.ROTATE)
        assertThat(generated).startsWith("my_report_rotate_")
        assertThat(generated).endsWith(".pdf")
    }

    @Test
    fun generateName_pdfToWord_usesDocxExtension() {
        val generated = FileNameGenerator.generateName("my_report.pdf", ToolType.PDF_TO_WORD)
        assertThat(generated).startsWith("my_report_pdf_to_word_")
        assertThat(generated).endsWith(".docx")
    }

    @Test
    fun addCollisionSuffix_noCollision_returnsSameName() {
        val name = "document_rotate_20250228_1200.pdf"
        val existing = listOf("other.pdf")
        val result = FileNameGenerator.addCollisionSuffix(name, existing)
        assertThat(result).isEqualTo(name)
    }

    @Test
    fun addCollisionSuffix_withCollision_appendsIndex() {
        val name = "document_rotate_20250228_1200.pdf"
        val existing = listOf(name, "document_rotate_20250228_1200_(1).pdf")
        val result = FileNameGenerator.addCollisionSuffix(name, existing)
        assertThat(result).isEqualTo("document_rotate_20250228_1200_(2).pdf")
    }
}
