package com.smilezevil.hotelbooking.report;

import org.apache.fontbox.ttf.CmapLookup;
import org.apache.fontbox.ttf.TTFParser;
import org.apache.fontbox.ttf.TrueTypeFont;
import org.apache.pdfbox.io.RandomAccessReadBuffer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.stream.Collectors;

@Component
public class ReportFonts {

    public static final String FAMILY = "DejaVu Sans";
    static final String UKRAINIAN_ALPHABET = "АаБбВвГгҐґДдЕеЄєЖжЗзИиІіЇїЙйКкЛлМмНнОоПпРрСсТтУуФфХхЦцЧчШшЩщЬьЮюЯя’№";

    private static final Logger log = LoggerFactory.getLogger(ReportFonts.class);

    private final byte[] regular;
    private final byte[] bold;

    public ReportFonts(DocumentProperties properties) {
        this.regular = load(properties.regularFont());
        this.bold = load(properties.boldFont());
        log.info("REPORT FONTS ready: {} and {} contain the Ukrainian alphabet",
                properties.regularFont(), properties.boldFont());
    }

    public InputStream regular() {
        return new ByteArrayInputStream(regular);
    }

    public InputStream bold() {
        return new ByteArrayInputStream(bold);
    }

    static byte[] load(String classpathLocation) {
        byte[] bytes = read(classpathLocation);
        requireUkrainianLetters(classpathLocation, bytes);
        return bytes;
    }

    private static byte[] read(String classpathLocation) {
        try (InputStream in = ReportFonts.class.getClassLoader().getResourceAsStream(classpathLocation)) {
            if (in == null) {
                throw new IllegalStateException("Шрифт для PDF не знайдено: classpath:" + classpathLocation
                        + ". Без вбудованого шрифту українські літери в PDF не відобразяться");
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Не вдалося прочитати шрифт classpath:" + classpathLocation, e);
        }
    }

    private static void requireUkrainianLetters(String classpathLocation, byte[] bytes) {
        try (TrueTypeFont font = new TTFParser().parse(new RandomAccessReadBuffer(bytes))) {
            CmapLookup cmap = font.getUnicodeCmapLookup();
            String missing = UKRAINIAN_ALPHABET.codePoints()
                    .filter(codePoint -> cmap.getGlyphId(codePoint) == 0)
                    .mapToObj(Character::toString)
                    .collect(Collectors.joining());
            if (!missing.isEmpty()) {
                throw new IllegalStateException("Шрифт classpath:" + classpathLocation
                        + " не містить українських літер: " + missing);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Файл classpath:" + classpathLocation + " не є шрифтом TrueType", e);
        }
    }
}