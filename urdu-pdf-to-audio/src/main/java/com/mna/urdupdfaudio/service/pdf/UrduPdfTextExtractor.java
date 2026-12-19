package com.mna.urdupdfaudio.service.pdf;

import com.mna.urdupdfaudio.exception.PdfConversionException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

@Component
public class UrduPdfTextExtractor {

    private static final Pattern CONTROL_CHARS = Pattern.compile("[\\p{Cc}&&[^\\r\\n\\t]]");
    private static final Pattern MULTI_SPACES = Pattern.compile("[ \\t\\x0B\\f\\u00A0]+");
    private static final Pattern MULTI_NEWLINES = Pattern.compile("\\R{3,}");

    public PdfPageText.ExtractionResult extractPages(byte[] pdfBytes, Integer startPage, Integer endPage) {
        if (pdfBytes == null || pdfBytes.length == 0) {
            throw new IllegalArgumentException("PDF file is empty.");
        }

        try (PDDocument document = Loader.loadPDF(pdfBytes)) {
            int totalPages = document.getNumberOfPages();
            if (totalPages == 0) {
                throw new IllegalArgumentException("PDF document contains no pages.");
            }

            int from = (startPage == null) ? 1 : startPage;
            int to = (endPage == null) ? totalPages : endPage;

            if (from < 1 || from > totalPages) {
                throw new IllegalArgumentException(
                        "startPage must be between 1 and " + totalPages + ", got: " + from);
            }
            if (to < from || to > totalPages) {
                throw new IllegalArgumentException(
                        "endPage must be between " + from + " and " + totalPages + ", got: " + to);
            }

            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setSortByPosition(true);
            stripper.setLineSeparator("\n");

            List<PdfPageText> pages = new ArrayList<>(to - from + 1);
            for (int pageNumber = from; pageNumber <= to; pageNumber++) {
                stripper.setStartPage(pageNumber);
                stripper.setEndPage(pageNumber);
                String rawText = stripper.getText(document);
                String cleaned = normalizeUrduText(rawText);
                pages.add(new PdfPageText(pageNumber, cleaned));
            }

            return new PdfPageText.ExtractionResult(totalPages, pages);
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new PdfConversionException("Failed to read PDF document: " + ex.getMessage(), ex);
        }
    }

    String normalizeUrduText(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return "";
        }

        String normalized = Normalizer.normalize(rawText, Normalizer.Form.NFC);
        normalized = CONTROL_CHARS.matcher(normalized).replaceAll("");
        normalized = normalized.replace("\r\n", "\n").replace('\r', '\n');

        String[] lines = normalized.split("\n");
        StringBuilder result = new StringBuilder();
        for (String line : lines) {
            String trimmedLine = MULTI_SPACES.matcher(line).replaceAll(" ").trim();
            if (!result.isEmpty()) {
                result.append('\n');
            }
            result.append(trimmedLine);
        }

        return MULTI_NEWLINES.matcher(result.toString()).replaceAll("\n\n").trim();
    }
}
