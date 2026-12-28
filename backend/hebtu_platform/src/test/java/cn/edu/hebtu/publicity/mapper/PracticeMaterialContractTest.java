package cn.edu.hebtu.publicity.mapper;

import static org.junit.jupiter.api.Assertions.*;

import cn.edu.hebtu.publicity.config.JacksonConfig;
import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialRequest;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialVO;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class PracticeMaterialContractTest {
    @Test
    void actualJacksonConfigurationUsesSnakeCaseAndOmitsPrivateSubmissionData() {
        JsonMapper.Builder builder = JsonMapper.builder();
        new JacksonConfig().jsonMapperBuilderCustomizer().customize(builder);
        JsonMapper json = builder.build();
        PracticeMaterialRequest request = json.readValue("""
            {"kind":"MICRO","event_time":"今天","event_location":"教室","event_people":"学生",
             "event_description":"试讲","team_id":3,"image_urls":[],"submission_key":"key-1"}
            """, PracticeMaterialRequest.class);
        assertEquals("今天", request.getEventTime());
        assertEquals("试讲", request.getEventDescription());
        assertEquals(3L, request.getTeamId());
        assertEquals("key-1", request.getSubmissionKey());
        PracticeMaterialVO response = new PracticeMaterialVO();
        response.setAuthorId(7L);
        response.setEventTime("今天");
        response.setImageUrls(List.of("/uploads/photo.jpg"));
        response.setVersion(0);
        var fields = json.readTree(json.writeValueAsString(response));
        assertEquals(7L, fields.path("author_id").asLong());
        assertEquals("今天", fields.path("event_time").asText());
        assertTrue(fields.path("image_urls").isArray());
        assertTrue(fields.path("version").isIntegralNumber());
        assertFalse(fields.has("submission_key"));
        assertFalse(fields.has("submission_hash"));
    }

    @Test
    void queryBindsOwnIdentityAndAllAdminFiltersWithoutInterpolatingKeyword() {
        Configuration config = configuration();
        Map<String, Object> params = params();
        params.put("authorId", 7L);
        params.put("kind", "MICRO");
        params.put("status", "PENDING");
        params.put("teamId", 3L);
        params.put("keyword", "' OR 1=1 --");
        String sql = config.getMappedStatement(PracticeMaterialMapper.class.getName() + ".selectPage")
            .getBoundSql(params).getSql().replaceAll("\\s+", " ");
        assertTrue(sql.contains("author_id = ?"));
        assertTrue(sql.contains("team_id = ?"));
        assertTrue(sql.contains("kind = ?"));
        assertTrue(sql.contains("status = ?"));
        assertFalse(sql.contains("' OR 1=1 --"));
        assertFalse(sql.contains("bus_article"));
        params.put("id", 21L);
        String detail = config.getMappedStatement(PracticeMaterialMapper.class.getName() + ".selectById")
            .getBoundSql(params).getSql();
        assertTrue(detail.contains("author_id = ?"));
    }

    @Test
    void imageReferencesRequireOwnerMimeAndSizeAndDecisionRequiresVersion() {
        Configuration config = configuration();
        String images = config.getMappedStatement(PracticeMaterialMapper.class.getName() + ".countOwnedImage")
            .getBoundSql(Map.of("userId", 7L, "url", "/uploads/photo.jpg")).getSql();
        assertTrue(images.contains("uploader_id = ?"));
        assertTrue(images.contains("file_type IN ('image/jpeg', 'image/png', 'image/gif', 'image/webp')"));
        assertTrue(images.contains("file_size > 0 AND file_size <= 10485760"));
        String decision = config.getMappedStatement(PracticeMaterialMapper.class.getName() + ".decide")
            .getBoundSql(Map.of("id", 21L, "status", "ADOPTED", "version", 0, "adminId", 1L)).getSql();
        assertTrue(decision.contains("WHERE id = ? AND version = ?"));
        assertTrue(decision.contains("version = version + 1"));
        assertFalse(decision.contains("team_id ="));
    }

    private Configuration configuration() {
        Configuration config = new Configuration();
        config.addMapper(PracticeMaterialMapper.class);
        return config;
    }

    private Map<String, Object> params() {
        Map<String, Object> params = new HashMap<>();
        params.put("authorId", null);
        params.put("kind", null);
        params.put("status", null);
        params.put("teamId", null);
        params.put("keyword", null);
        params.put("offset", 0);
        params.put("pageSize", 10);
        return params;
    }
}
