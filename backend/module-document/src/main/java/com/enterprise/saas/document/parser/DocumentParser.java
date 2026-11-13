package com.enterprise.saas.document.parser;

import lombok.extern.slf4j.Slf4j;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.stereotype.Component;

import java.io.InputStream;

@Slf4j
@Component
public class DocumentParser {

    private final AutoDetectParser parser = new AutoDetectParser();

    /**
     * Extracts plain text from document input streams (PDF, DOCX, TXT, HTML, etc.).
     * Uses write limit of 10MB text to prevent OOM on runaway files.
     */
    public String extractText(InputStream inputStream) {
        try {
            BodyContentHandler handler = new BodyContentHandler(10 * 1024 * 1024);
            Metadata metadata = new Metadata();
            ParseContext context = new ParseContext();

            parser.parse(inputStream, handler, metadata, context);
            String rawText = handler.toString();
            return sanitizeText(rawText);
        } catch (Exception e) {
            log.error("Failed to parse document content with Tika", e);
            throw new RuntimeException("Document parsing error: " + e.getMessage(), e);
        }
    }

    private String sanitizeText(String text) {
        if (text == null) {
            return "";
        }
        // Normalize whitespace and remove non-printable control characters
        return text.replaceAll("[\\p{Cntrl}&&[^\r\n\t]]", "")
                   .replaceAll("[ \t]+", " ")
                   .replaceAll("\n{3,}", "\n\n")
                   .trim();
    }
}

