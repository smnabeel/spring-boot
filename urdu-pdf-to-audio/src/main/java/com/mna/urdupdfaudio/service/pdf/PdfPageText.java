package com.mna.urdupdfaudio.service.pdf;

import java.util.List;

public record PdfPageText(
        int pageNumber,
        String text
) {
    public boolean isBlank() {
        return text == null || text.isBlank();
    }

    public record ExtractionResult(
            int totalPdfPages,
            List<PdfPageText> pages
    ) {
    }
}
