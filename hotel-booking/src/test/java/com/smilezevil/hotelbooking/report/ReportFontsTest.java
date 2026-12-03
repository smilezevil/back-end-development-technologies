package com.smilezevil.hotelbooking.report;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReportFontsTest {

    @Test
    void bundledDejaVuFonts_loadAndContainUkrainianAlphabet() throws IOException {
        ReportFonts fonts = new ReportFonts(ReportFixtures.properties());

        try (InputStream regular = fonts.regular(); InputStream bold = fonts.bold()) {
            assertThat(regular.readAllBytes()).hasSize(757_076);
            assertThat(bold.readAllBytes()).hasSize(705_684);
        }
    }

    @Test
    void missingFont_stopsStartupWithExplanation() {
        assertThatThrownBy(() -> ReportFonts.load("reports/fonts/Missing.ttf"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Шрифт для PDF не знайдено: classpath:reports/fonts/Missing.ttf");
    }

    @Test
    void fileThatIsNotAFont_stopsStartupWithExplanation() {
        assertThatThrownBy(() -> ReportFonts.load("reports/test/not-a-font.ttf"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("не є шрифтом TrueType");
    }
}