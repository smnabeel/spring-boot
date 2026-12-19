package com.mna.urdupdfaudio.controller;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@TestPropertySource(properties = {
        "app.tts.provider=mock",
        "app.tts.format=wav",
        "app.output-dir=${java.io.tmpdir}/urdu-pdf-to-audio-test"
})
class PdfToAudioControllerTest {

    @Autowired
    private WebApplicationContext context;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void listsAvailableProviders() throws Exception {
        mockMvc.perform(get("/api/pdf-audio/providers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.locale").value("ur-PK"))
                .andExpect(jsonPath("$.providers", containsInAnyOrder("azure", "edge-cli", "mock")));
    }

    @Test
    void convertsPdfAndServesPerPageAudioAndZip() throws Exception {
        byte[] pdf = buildTwoPagePdf();
        MockMultipartFile file = new MockMultipartFile("file", "book.pdf", "application/pdf", pdf);

        MvcResult result = mockMvc.perform(multipart("/api/pdf-audio/convert")
                        .file(file)
                        .param("provider", "mock")
                        .param("format", "wav"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalPdfPages").value(2))
                .andExpect(jsonPath("$.convertedPages").value(2))
                .andExpect(jsonPath("$.pages[0].audioFileName").value("page-001.wav"))
                .andExpect(jsonPath("$.pages[1].audioFileName").value("page-002.wav"))
                .andReturn();

        String body = result.getResponse().getContentAsString();
        Matcher matcher = Pattern.compile("\"jobId\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
        if (!matcher.find()) {
            throw new AssertionError("jobId missing from response: " + body);
        }
        String jobId = matcher.group(1);

        mockMvc.perform(get("/api/pdf-audio/jobs/{jobId}/pages/1", jobId))
                .andExpect(status().isOk())
                .andExpect(content().contentType("audio/wav"));

        mockMvc.perform(get("/api/pdf-audio/jobs/{jobId}/zip", jobId))
                .andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"));
    }

    private byte[] buildTwoPagePdf() throws IOException {
        try (PDDocument doc = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDType1Font font = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
            for (String text : new String[]{"Page 1", "Page 2"}) {
                PDPage page = new PDPage();
                doc.addPage(page);
                try (PDPageContentStream stream = new PDPageContentStream(doc, page)) {
                    stream.beginText();
                    stream.setFont(font, 12);
                    stream.newLineAtOffset(50, 700);
                    stream.showText(text);
                    stream.endText();
                }
            }
            doc.save(out);
            return out.toByteArray();
        }
    }
}
