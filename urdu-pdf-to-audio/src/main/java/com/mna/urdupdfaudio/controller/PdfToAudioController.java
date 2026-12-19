package com.mna.urdupdfaudio.controller;

import com.mna.urdupdfaudio.model.ConversionResponse;
import com.mna.urdupdfaudio.service.PdfToAudioService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/pdf-audio")
public class PdfToAudioController {

    private final PdfToAudioService service;

    public PdfToAudioController(PdfToAudioService service) {
        this.service = service;
    }

    @GetMapping("/providers")
    public Map<String, Object> listProviders() {
        return Map.of(
                "providers", service.availableProviders(),
                "recommendedVoices", List.of("ur-PK-UzmaNeural", "ur-PK-AsadNeural"),
                "locale", "ur-PK"
        );
    }

    @PostMapping(value = "/convert", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ConversionResponse> convert(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "voice", required = false) String voice,
            @RequestParam(value = "format", required = false) String format,
            @RequestParam(value = "provider", required = false) String provider,
            @RequestParam(value = "startPage", required = false) Integer startPage,
            @RequestParam(value = "endPage", required = false) Integer endPage
    ) {
        ConversionResponse response = service.convertPdf(file, voice, format, provider, startPage, endPage);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/jobs/{jobId}")
    public ConversionResponse getJob(@PathVariable String jobId) {
        return service.getJob(jobId);
    }

    @GetMapping("/jobs/{jobId}/pages/{pageNumber}")
    public ResponseEntity<Resource> downloadPageAudio(
            @PathVariable String jobId,
            @PathVariable int pageNumber
    ) {
        PdfToAudioService.PageAudioFile audioFile = service.loadPageAudio(jobId, pageNumber);
        FileSystemResource resource = new FileSystemResource(audioFile.path());

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(audioFile.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(audioFile.fileName(), StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .body(resource);
    }

    @GetMapping("/jobs/{jobId}/zip")
    public ResponseEntity<Resource> downloadAllAsZip(@PathVariable String jobId) {
        byte[] zipBytes = service.buildZipArchive(jobId);
        ByteArrayResource resource = new ByteArrayResource(zipBytes);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType("application/zip"))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("urdu-audio-" + jobId + ".zip", StandardCharsets.UTF_8)
                        .build()
                        .toString())
                .contentLength(zipBytes.length)
                .body(resource);
    }
}
