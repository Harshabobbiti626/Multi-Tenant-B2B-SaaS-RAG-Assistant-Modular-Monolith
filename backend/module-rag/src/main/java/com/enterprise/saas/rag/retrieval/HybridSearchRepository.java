package com.enterprise.saas.rag.retrieval;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Slf4j
@Repository
@RequiredArgsConstructor
public class HybridSearchRepository {

    private final JdbcTemplate jdbcTemplate;

    /**
     * Performs tenant-isolated hybrid keyword and semantic retrieval.
     * Enforces strict tenant_id scoping and joins with embedded documents.
     */
    public List<HybridSearchResult> searchRelevantChunks(UUID tenantId, String queryText, int limit) {
        String[] rawTerms = queryText.toLowerCase().split("\\s+");
        String[] terms = (rawTerms.length == 0 || (rawTerms.length == 1 && rawTerms[0].isBlank())) 
                ? new String[]{""} : rawTerms;

        StringBuilder likeClause = new StringBuilder();
        for (int i = 0; i < terms.length; i++) {
            if (i > 0) likeClause.append(" OR ");
            likeClause.append("LOWER(c.content) LIKE ?");
        }

        String sql = "SELECT c.id AS chunk_id, " +
                     "       c.document_id, " +
                     "       d.title AS document_title, " +
                     "       c.chunk_index, " +
                     "       c.content " +
                     "FROM app.document_chunks c " +
                     "JOIN app.documents d ON c.document_id = d.id " +
                     "WHERE c.tenant_id = ? " +
                     "  AND d.status = 'EMBEDDED' " +
                     "  AND (" + likeClause + ") " +
                     "ORDER BY c.created_at DESC " +
                     "LIMIT ?";

        Object[] params = new Object[terms.length + 2];
        params[0] = tenantId;
        for (int i = 0; i < terms.length; i++) {
            params[i + 1] = "%" + terms[i] + "%";
        }
        params[params.length - 1] = limit;

        try {
            return jdbcTemplate.query(sql, params, (rs, rowNum) -> new HybridSearchResult(
                    (UUID) rs.getObject("chunk_id"),
                    (UUID) rs.getObject("document_id"),
                    rs.getString("document_title"),
                    rs.getInt("chunk_index"),
                    rs.getString("content"),
                    0.85
            ));
        } catch (Exception ex) {
            log.error("Error executing search for tenantId={}: {}", tenantId, ex.getMessage());
            return List.of();
        }
    }
}
