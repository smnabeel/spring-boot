package com.mna.urdupdfaudio.service;

import com.mna.urdupdfaudio.config.AppProperties;
import com.mna.urdupdfaudio.exception.PdfConversionException;
import com.mna.urdupdfaudio.exception.ResourceNotFoundException;
import com.mna.urdupdfaudio.model.AudioFormat;
import com.mna.urdupdfaudio.model.ConversionResponse;
import com.mna.urdupdfaudio.model.PageAudioResult;
import com.mna.urdupdfaudio.model.PageStatus;
import com.mna.urdupdfaudio.service.pdf.PdfPageText;
import com.mna.urdupdfaudio.service.pdf.UrduPdfTextExtractor;
import com.mna.urdupdfaudio.service.tts.TtsRequest;
import com.mna.urdupdfaudio.service.tts.UrduTtsProvider;
import com.mna.urdupdfaudio.service.tts.UrduTtsProviderRouter;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

@Service
public class PdfToAudioService {

    private final UrduPdfTextExtractor pdfTextExtractor;
    private final UrduTtsProviderRouter ttsProviderRouter;
    private final AppProperties appProperties;
    private final Map<String, ConversionResponse> jobs = new ConcurrentHashMap<>();

    public PdfToAudioService(
            UrduPdfTextExtractor pdfTextExtractor,
            UrduTtsProviderRouter ttsProviderRouter,
            AppProperties appProperties
    ) {
        this.pdfTextExtractor = pdfTextExtractor;
        this.ttsProviderRouter = ttsProviderRouter;
        this.appProperties = appProperties;
    }

    public ConversionResponse convertPdf(
            MultipartFile file,
            String voiceOverride,
            String formatOverride,
            String providerOverride,
            Integer startPage,
            Integer endPage
    ) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a non-empty PDF file.");
        }

        byte[] pdfBytes;
        try {
            pdfBytes = file.getBytes();
        } catch (IOException ex) {
            throw new PdfConversionException("Failed to read uploaded PDF bytes.", ex);
        }

        String sourceFileName = sanitizeFileName(file.getOriginalFilename());
        AppProperties.TtsProperties ttsConfig = appProperties.tts();
        String locale = ttsConfig.locale();
        String voice = (voiceOverride == null || voiceOverride.isBlank()) ? ttsConfig.voice() : voiceOverride.trim();
        AudioFormat format = (formatOverride == null || formatOverride.isBlank())
                ? ttsConfig.format()
                : AudioFormat.fromExtension(formatOverride);
        UrduTtsProvider provider = ttsProviderRouter.resolve(providerOverride);

        PdfPageText.ExtractionResult extraction = pdfTextExtractor.extractPages(pdfBytes, startPage, endPage);

        String jobId = UUID.randomUUID().toString();
        Path jobOutputDir = Path.of(appProperties.outputDir()).toAbsolutePath().normalize().resolve(jobId);

        try {
            Files.createDirectories(jobOutputDir);
        } catch (IOException ex) {
            throw new PdfConversionException("Failed to create output directory: " + jobOutputDir, ex);
        }

        int digits = Math.max(3, String.valueOf(extraction.totalPdfPages()).length());
        List<PageAudioResult> pageResults = new ArrayList<>(extraction.pages().size());
        int convertedCount = 0;
        int skippedCount = 0;

        for (PdfPageText page : extraction.pages()) {
            if (page.isBlank()) {
                skippedCount++;
                pageResults.add(new PageAudioResult(
                        page.pageNumber(),
                        PageStatus.SKIPPED_EMPTY,
                        0,
                        null,
                        null,
                        0L,
                        null,
                        "No extractable Urdu text found on this page (may be blank or scanned image)."
                ));
                continue;
            }

            String audioFileName = ("page-%0" + digits + "d.%s").formatted(page.pageNumber(), format.extension());
            Path audioFilePath = jobOutputDir.resolve(audioFileName);

            TtsRequest ttsRequest = new TtsRequest(
                    page.text(),
                    locale,
                    voice,
                    format,
                    ttsConfig.rate(),
                    ttsConfig.pitch()
            );

            provider.synthesizeToFile(ttsRequest, audioFilePath);
            long sizeBytes = getFileSize(audioFilePath);
            convertedCount++;

            pageResults.add(new PageAudioResult(
                    page.pageNumber(),
                    PageStatus.CONVERTED,
                    page.text().length(),
                    audioFileName,
                    audioFilePath.toString(),
                    sizeBytes,
                    "/api/pdf-audio/jobs/" + jobId + "/pages/" + page.pageNumber(),
                    "Converted successfully"
            ));
        }

        ConversionResponse response = new ConversionResponse(
                jobId,
                sourceFileName,
                extraction.totalPdfPages(),
                extraction.pages().size(),
                convertedCount,
                skippedCount,
                provider.name(),
                locale,
                voice,
                format,
                jobOutputDir.toString(),
                "/api/pdf-audio/jobs/" + jobId + "/zip",
                Instant.now(),
                pageResults
        );

        jobs.put(jobId, response);
        return response;
    }

    public ConversionResponse getJob(String jobId) {
        ConversionResponse job = jobs.get(jobId);
        if (job == null) {
            throw new ResourceNotFoundException("Conversion job not found: " + jobId);
        }
        return job;
    }

    public PageAudioFile loadPageAudio(String jobId, int pageNumber) {
        ConversionResponse job = getJob(jobId);
        PageAudioResult page = job.pages().stream()
                .filter(p -> p.pageNumber() == pageNumber)
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Page " + pageNumber + " not found in job " + jobId));

        if (page.status() != PageStatus.CONVERTED || page.audioFilePath() == null) {
            throw new ResourceNotFoundException(
                    "No audio file was generated for page " + pageNumber + " in job " + jobId);
        }

        Path filePath = Path.of(page.audioFilePath()).toAbsolutePath().normalize();
        Path jobDir = Path.of(job.outputDirectory()).toAbsolutePath().normalize();
        if (!filePath.startsWith(jobDir) || !Files.exists(filePath)) {
            throw new ResourceNotFoundException("Audio file not found on disk for page " + pageNumber);
        }

        return new PageAudioFile(page.audioFileName(), job.format().contentType(), filePath);
    }

    public byte[] buildZipArchive(String jobId) {
        ConversionResponse job = getJob(jobId);
        Path jobDir = Path.of(job.outputDirectory()).toAbsolutePath().normalize();

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream();
             ZipOutputStream zos = new ZipOutputStream(baos)) {

            for (PageAudioResult page : job.pages()) {
                if (page.status() != PageStatus.CONVERTED || page.audioFilePath() == null) {
                    continue;
                }
                Path filePath = Path.of(page.audioFilePath()).toAbsolutePath().normalize();
                if (!filePath.startsWith(jobDir) || !Files.exists(filePath)) {
                    continue;
                }
                ZipEntry entry = new ZipEntry(page.audioFileName());
                zos.putNextEntry(entry);
                Files.copy(filePath, zos);
                zos.closeEntry();
            }

            zos.finish();
            return baos.toByteArray();
        } catch (IOException ex) {
            throw new PdfConversionException("Failed to build ZIP archive for job " + jobId, ex);
        }
    }

    public List<String> availableProviders() {
        return ttsProviderRouter.availableProviders();
    }

    private long getFileSize(Path path) {
        try {
            return Files.size(path);
        } catch (IOException ex) {
            throw new PdfConversionException("Failed to read size of audio file: " + path, ex);
        }
    }

    private String sanitizeFileName(String originalName) {
        if (originalName == null || originalName.isBlank()) {
            return "document.pdf";
        }
        return Path.of(originalName).getFileName().toString();
    }

    public record PageAudioFile(String fileName, String contentType, Path path) {
    }
}
