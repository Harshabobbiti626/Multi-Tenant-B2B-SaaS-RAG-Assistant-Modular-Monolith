package com.enterprise.saas.document;

import com.enterprise.saas.document.parser.DocumentChunker;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentChunkerTest {

    private final DocumentChunker chunker = new DocumentChunker();

    @Test
    @DisplayName("Should return empty list for null or blank input")
    void shouldHandleEmptyInput() {
        assertThat(chunker.chunkText(null)).isEmpty();
        assertThat(chunker.chunkText("   ")).isEmpty();
    }

    @Test
    @DisplayName("Should split long text into overlapping chunks with estimated tokens")
    void shouldSplitIntoOverlappingChunks() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            sb.append("This is sentence ").append(i).append(" discussing corporate enterprise policies in depth. ");
        }
        String text = sb.toString();

        List<DocumentChunker.ChunkResult> chunks = chunker.chunkText(text, 200, 40);

        assertThat(chunks).isNotEmpty();
        assertThat(chunks.size()).isGreaterThan(1);
        assertThat(chunks.get(0).content()).isNotEmpty();
        assertThat(chunks.get(0).tokenEstimate()).isGreaterThan(0);
        assertThat(chunks.get(0).index()).isEqualTo(0);
        assertThat(chunks.get(1).index()).isEqualTo(1);
    }
}

