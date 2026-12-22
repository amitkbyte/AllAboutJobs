package com.amitkbyte.job_application_tracker.resume.controller;

import com.amitkbyte.job_application_tracker.auth.repository.AppUserRepository;
import com.amitkbyte.job_application_tracker.auth.service.AuthService;
import com.amitkbyte.job_application_tracker.resume.dto.ResumeResponse;
import com.amitkbyte.job_application_tracker.resume.entity.ResumeVersion;
import com.amitkbyte.job_application_tracker.resume.repository.ResumeVersionRepository;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.zip.ZipInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.w3c.dom.NodeList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {
    private static final Logger log = LoggerFactory.getLogger(ResumeController.class);
    private static final long MAX_BYTES = 10L * 1024 * 1024;
    private final AppUserRepository users;
    private final ResumeVersionRepository resumes;
    private final Path storageRoot;

    public ResumeController(AppUserRepository users, ResumeVersionRepository resumes,
            @Value("${app.resume.storage-dir:./src/main/resources/resumes}") String storageDir) {
        this.users = users; this.resumes = resumes; this.storageRoot = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    @GetMapping
    public List<ResumeResponse> history(Authentication authentication) {
        Long userId = currentUserId(authentication);
        List<ResumeResponse> result = resumes.findAllByUserIdOrderByUploadedAtDesc(userId).stream().map(ResumeResponse::from).toList();
        log.info("resume.history.completed userId={} versionCount={}", userId, result.size());
        return result;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @org.springframework.web.bind.annotation.ResponseStatus(HttpStatus.CREATED)
    public ResumeResponse upload(@RequestParam("file") MultipartFile file, Authentication authentication) {
        log.info("resume.upload.started filePresent={} sizeBytes={} suppliedContentType={}", !file.isEmpty(), file.getSize(), file.getContentType());
        if (file.isEmpty() || file.getSize() > MAX_BYTES) throw badRequest("Resume must be a non-empty file no larger than 10 MB");
        String name = Paths.get(file.getOriginalFilename() == null ? "resume" : file.getOriginalFilename()).getFileName().toString();
        String lower = name.toLowerCase(Locale.ROOT);
        boolean pdf = lower.endsWith(".pdf");
        boolean docx = lower.endsWith(".docx");
        if (!pdf && !docx) throw badRequest("Only PDF and DOCX resumes are supported");
        try {
            byte[] bytes = file.getBytes();
            if (pdf && !startsWith(bytes, "%PDF-".getBytes())) throw badRequest("The uploaded file is not a valid PDF");
            if (docx && !hasWordDocument(bytes)) throw badRequest("The uploaded file is not a valid DOCX document");
            Long userId = currentUserId(authentication);
            String storedName = UUID.randomUUID() + (pdf ? ".pdf" : ".docx");
            Path userDirectory = storageRoot.resolve(userId.toString()).normalize();
            if (!userDirectory.startsWith(storageRoot)) throw new IllegalStateException("Invalid storage path");
            Files.createDirectories(userDirectory);
            Path destination = userDirectory.resolve(storedName);
            Files.write(destination, bytes);
            String contentType = pdf ? MediaType.APPLICATION_PDF_VALUE : "application/vnd.openxmlformats-officedocument.wordprocessingml.document";
            ResumeVersion saved = resumes.save(new ResumeVersion(userId, name, contentType,
                userId + "/" + storedName, bytes.length));
            log.info("resume.upload.completed userId={} resumeVersionId={} format={} sizeBytes={}", userId, saved.getId(), pdf ? "PDF" : "DOCX", bytes.length);
            return ResumeResponse.from(saved);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not store resume", e);
        }
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<ByteArrayResource> file(@PathVariable Long id, Authentication authentication) {
        ResumeVersion resume = findOwned(id, authentication);
        try {
            byte[] bytes = Files.readAllBytes(resolveStoragePath(resume));
            boolean pdf = resume.getContentType().equals(MediaType.APPLICATION_PDF_VALUE);
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(resume.getContentType()));
            headers.setContentDisposition(ContentDisposition.inline().filename(resume.getOriginalName()).build());
            headers.setContentLength(bytes.length);
            log.info("resume.file_served userId={} resumeVersionId={} sizeBytes={}", resume.getUserId(), id, bytes.length);
            return ResponseEntity.ok().headers(headers).body(new ByteArrayResource(bytes));
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume file not found");
        }
    }

    @GetMapping(value = "/{id}/preview", produces = MediaType.TEXT_PLAIN_VALUE)
    public String preview(@PathVariable Long id, Authentication authentication) {
        ResumeVersion resume = findOwned(id, authentication);
        log.info("resume.preview.started userId={} resumeVersionId={} format={}", resume.getUserId(), id,
            resume.getContentType().equals(MediaType.APPLICATION_PDF_VALUE) ? "PDF" : "DOCX");
        if (resume.getContentType().equals(MediaType.APPLICATION_PDF_VALUE)) return "";
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(resolveStoragePath(resume)))) {
            java.util.zip.ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) if (entry.getName().equals("word/document.xml")) {
                var factory = DocumentBuilderFactory.newInstance();
                factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                factory.setXIncludeAware(false); factory.setExpandEntityReferences(false);
                NodeList texts = factory.newDocumentBuilder().parse(new ByteArrayInputStream(zip.readAllBytes())).getElementsByTagName("w:t");
                StringBuilder output = new StringBuilder();
                for (int i = 0; i < texts.getLength(); i++) { if (i > 0) output.append(' '); output.append(texts.item(i).getTextContent()); }
                String previewText = output.toString();
                log.info("resume.preview.completed userId={} resumeVersionId={} extractedCharacters={}", resume.getUserId(), id, previewText.length());
                return previewText;
            }
            throw badRequest("DOCX document content could not be read");
        } catch (IOException | org.xml.sax.SAXException | javax.xml.parsers.ParserConfigurationException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "DOCX preview could not be generated", e);
        }
    }

    private ResumeVersion findOwned(Long id, Authentication authentication) {
        return resumes.findByIdAndUserId(id, currentUserId(authentication))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume version not found"));
    }
    private Path resolveStoragePath(ResumeVersion resume) {
        Path path = storageRoot.resolve(resume.getStoragePath()).normalize();
        if (!path.startsWith(storageRoot)) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Resume file not found");
        return path;
    }
    private Long currentUserId(Authentication authentication) {
        return users.findByEmail(AuthService.normalizeEmail(authentication.getName()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "User no longer exists")).getId();
    }
    private static boolean startsWith(byte[] value, byte[] prefix) {
        if (value.length < prefix.length) return false;
        for (int i = 0; i < prefix.length; i++) if (value[i] != prefix[i]) return false;
        return true;
    }
    private static boolean hasWordDocument(byte[] bytes) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            java.util.zip.ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) if (entry.getName().equals("word/document.xml")) return true;
            return false;
        }
    }
    private static ResponseStatusException badRequest(String message) { return new ResponseStatusException(HttpStatus.BAD_REQUEST, message); }
}
