package com.mna.urdupdfaudio.service;

import com.mna.urdupdfaudio.config.AppProperties;
import com.mna.urdupdfaudio.model.AudioFormat;
import com.mna.urdupdfaudio.model.ConversionResponse;
import com.mna.urdupdfaudio.model.PageStatus;
import com.mna.urdupdfaudio.service.pdf.UrduPdfTextExtractor;
import com.mna.urdupdfaudio.service.tts.MockUrduTtsProvider;
import com.mna.urdupdfaudio.service.tts.UrduTtsProviderRouter;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;

class PdfToAudioServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void convertsEachNonEmptyPageIntoIndividualAudioFile() throws IOException {
        AppProperties properties = new AppProperties(
                tempDir.toString(),
                new AppProperties.TtsProperties(
                        "mock", "ur-PK", "ur-PK-UzmaNeural", AudioFormat.WAV,
                        "+0%", "+0Hz", null, null
                )
        );
        UrduTtsProviderRouter router = new UrduTtsProviderRouter(List.of(new MockUrduTtsProvider()), properties);
        PdfToAudioService service = new PdfToAudioService(new UrduPdfTextExtractor(), router, properties);

        byte[] pdfBytes = createSamplePdf("First page", "", "Third page");
        MockMultipartFile upload = new MockMultipartFile("file", "sample-urdu.pdf", "application/pdf", pdfBytes);

        ConversionResponse response = service.convertPdf(upload, null, null, null, null, null);

        assertEquals(3, response.totalPdfPages());
        assertEquals(3, response.processedPages());
        assertEquals(2, response.convertedPages());
        assertEquals(1, response.skippedPages());
        assertEquals("mock", response.provider());
        assertEquals("ur-PK", response.locale());
        assertEquals("ur-PK-UzmaNeural", response.voice());

        assertEquals(PageStatus.CONVERTED, response.pages().get(0).status());
        assertEquals("page-001.wav", response.pages().get(0).audioFileName());
        assertTrue(Files.exists(Path.of(response.pages().get(0).audioFilePath())));
        assertTrue(response.pages().get(0).fileSizeBytes() > 44);

        assertEquals(PageStatus.SKIPPED_EMPTY, response.pages().get(1).status());
        assertNull(response.pages().get(1).audioFileName());

        assertEquals(PageStatus.CONVERTED, response.pages().get(2).status());
        assertEquals("page-003.wav", response.pages().get(2).audioFileName());
        assertTrue(Files.exists(Path.of(response.pages().get(2).audioFilePath())));

        byte[] zipBytes = service.buildZipArchive(response.jobId());
        Set<String> zipEntries = new HashSet<>();
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(zipBytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                zipEntries.add(entry.getName());
            }
        }
        assertEquals(Set.of("page-001.wav", "page-003.wav"), zipEntries);
    }

    private byte[] createSamplePdf(String... pageTexts) throws IOException {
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
