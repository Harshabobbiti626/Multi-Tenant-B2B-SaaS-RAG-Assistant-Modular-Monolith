package com.enterprise.saas.document.parser;

import lombok.Builder;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DocumentChunker {

    private static final int DEFAULT_CHUNK_SIZE_CHARS = 1000;
    private static final int DEFAULT_OVERLAP_CHARS = 150;

    public record ChunkResult(int index, String content, int tokenEstimate) {}

    public List<ChunkResult> chunkText(String fullText) {
        return chunkText(fullText, DEFAULT_CHUNK_SIZE_CHARS, DEFAULT_OVERLAP_CHARS);
    }

    public List<ChunkResult> chunkText(String fullText, int chunkSize, int overlap) {
        List<ChunkResult> chunks = new ArrayList<>();
        if (fullText == null || fullText.isBlank()) {
            return chunks;
        }

        int textLength = fullText.length();
        int start = 0;
        int chunkIndex = 0;

        while (start < textLength) {
            int end = Math.min(start + chunkSize, textLength);

            // Attempt to break at a paragraph or sentence boundary if not at end
            if (end < textLength) {
                int boundary = findNaturalBoundary(fullText, start, end);
                if (boundary > start + (chunkSize / 2)) {
                    end = boundary;
                }
            }

            String chunkContent = fullText.substring(start, end).trim();
            if (!chunkContent.isBlank()) {
                int estimatedTokens = Math.max(1, chunkContent.length() / 4);
                chunks.add(new ChunkResult(chunkIndex++, chunkContent, estimatedTokens));
            }

            if (end >= textLength) {
                break;
            }

            // Move start forward taking overlap into account
            start = Math.max(start + 1, end - overlap);
        }

        return chunks;
    }

    private int findNaturalBoundary(String text, int start, int end) {
        // Try paragraph break
        int pBreak = text.lastIndexOf("\n\n", end);
        if (pBreak != -1 && pBreak >= start) {
            return pBreak + 2;
        }
        // Try single line break
        int lBreak = text.lastIndexOf('\n', end);
        if (lBreak != -1 && lBreak >= start) {
            return lBreak + 1;
        }
        // Try period or punctuation
        int period = text.lastIndexOf(". ", end);
        if (period != -1 && period >= start) {
            return period + 2;
        }
        return end;
    }
}

