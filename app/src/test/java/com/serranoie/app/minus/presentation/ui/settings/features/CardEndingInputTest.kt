package com.serranoie.app.minus.presentation.ui.settings.features

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class CardEndingInputTest {

    @Test
    fun `keeps only digits and caps at four`() {
        assertThat(sanitizeCardEnding("*•2561")).isEqualTo("2561")
        assertThat(sanitizeCardEnding("123456")).isEqualTo("1234")
        assertThat(sanitizeCardEnding("ab 12 cd")).isEqualTo("12")
        assertThat(sanitizeCardEnding("")).isEqualTo("")
    }
}
