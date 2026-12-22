package com.amitkbyte.job_application_tracker.resume.service;

import com.amitkbyte.job_application_tracker.resume.entity.ResumeVersion;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.zip.ZipInputStream;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.w3c.dom.NodeList;

@Service
public class ResumeTextExtractor {
    private final Path storageRoot;
    public ResumeTextExtractor(@Value("${app.resume.storage-dir:./src/main/resources/resumes}") String storageDir) {
        storageRoot = Paths.get(storageDir).toAbsolutePath().normalize();
    }

    public String extract(ResumeVersion resume) throws IOException {
        Path file = storageRoot.resolve(resume.getStoragePath()).normalize();
        if (!file.startsWith(storageRoot) || !Files.isRegularFile(file)) throw new IOException("Resume file is not available");
        byte[] bytes = Files.readAllBytes(file);
        if (resume.getContentType().equals("application/pdf")) {
            try (var document = Loader.loadPDF(bytes)) { return new PDFTextStripper().getText(document); }
        }
        if (resume.getContentType().equals("application/vnd.openxmlformats-officedocument.wordprocessingml.document")) {
            return extractDocx(bytes);
        }
        throw new IOException("Unsupported resume file type");
    }

    private static String extractDocx(byte[] bytes) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            java.util.zip.ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (!entry.getName().equals("word/document.xml")) continue;
                var factory = DocumentBuilderFactory.newInstance();
                factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
                factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
                factory.setXIncludeAware(false);
                factory.setExpandEntityReferences(false);
                NodeList texts = factory.newDocumentBuilder().parse(new ByteArrayInputStream(zip.readAllBytes())).getElementsByTagName("w:t");
                StringBuilder output = new StringBuilder();
                for (int i = 0; i < texts.getLength(); i++) output.append(texts.item(i).getTextContent()).append(' ');
                return output.toString();
            }
            throw new IOException("DOCX document content could not be read");
        } catch (org.xml.sax.SAXException | javax.xml.parsers.ParserConfigurationException e) {
            throw new IOException("DOCX document content could not be read", e);
        }
    }
}
