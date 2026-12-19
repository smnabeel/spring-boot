package com.mna.urdupdfaudio.service.pdf;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

class UrduPdfTextExtractorTest {

    private final UrduPdfTextExtractor extractor = new UrduPdfTextExtractor();

    @Test
    void extractsEachPageSeparatelyAndPreservesBlankPage() throws IOException {
        byte[] pdfBytes = createPdf("Page one text", "", "Page three text");

        PdfPageText.ExtractionResult result = extractor.extractPages(pdfBytes, null, null);

        assertEquals(3, result.totalPdfPages());
        assertEquals(3, result.pages().size());
        assertTrue(result.pages().get(0).text().contains("Page one text"));
        assertTrue(result.pages().get(1).isBlank());
        assertTrue(result.pages().get(2).text().contains("Page three text"));
    }

    @Test
    void supportsStartAndEndPageRange() throws IOException {
        byte[] pdfBytes = createPdf("One", "Two", "Three");

        PdfPageText.ExtractionResult result = extractor.extractPages(pdfBytes, 2, 2);

        assertEquals(3, result.totalPdfPages());
        assertEquals(1, result.pages().size());
        assertEquals(2, result.pages().get(0).pageNumber());
        assertTrue(result.pages().get(0).text().contains("Two"));
    }

    @Test
    void normalizesUrduTextAndPreservesZwnj() {
        String raw = "  پاکستان\u0000   زندہ\u200Cباد  \n\n\n\n  اردو   زبان  ";
        String normalized = extractor.normalizeUrduText(raw);

        assertEquals("پاکستان زندہ\u200Cباد\n\nاردو زبان", normalized);
    }

    @Test
    void rejectsInvalidPageRange() throws IOException {
        byte[] pdfBytes = createPdf("Only one");

        assertThrows(IllegalArgumentException.class, () -> extractor.extractPages(pdfBytes, 1, 2));
        assertThrows(IllegalArgumentException.class, () -> extractor.extractPages(pdfBytes, 0, 1));
    }

    static byte[] createPdf(String... pageTexts) throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String text : pageTexts) {
                PDPage page = new PDPage();
                doc.addPage(page);
                if (text != null && !text.isBlank()) {
                    try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                        stream.beginText();
                        stream.setFont(font, 12);
                        stream.newLineAtOffset(50, 700);
                        stream.showText(text);
                        stream.endText();
                    }
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
