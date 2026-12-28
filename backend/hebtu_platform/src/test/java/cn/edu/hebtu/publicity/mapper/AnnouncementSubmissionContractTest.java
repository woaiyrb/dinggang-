package cn.edu.hebtu.publicity.mapper;

import static org.junit.jupiter.api.Assertions.*;

import cn.edu.hebtu.publicity.config.JacksonConfig;
import cn.edu.hebtu.publicity.entity.dto.AnnouncementSubmissionRequest;
import cn.edu.hebtu.publicity.entity.vo.AnnouncementSubmissionVO;
import java.util.HashMap;
import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class AnnouncementSubmissionContractTest {
    @Test
    void requestAndResponseUseSharedSnakeCaseContract() {
        JsonMapper.Builder builder = JsonMapper.builder();
        new JacksonConfig().jsonMapperBuilderCustomizer().customize(builder);
        JsonMapper json = builder.build();
        AnnouncementSubmissionRequest request = json.readValue(
            "{\"title\":\"标题\",\"content\":\"正文\",\"submission_key\":\"key-1\"}", AnnouncementSubmissionRequest.class);
        assertEquals("key-1", request.getSubmissionKey());
        AnnouncementSubmissionVO submission = new AnnouncementSubmissionVO();
        submission.setStudentId(7L);
        submission.setAnnouncementId(11L);
        submission.setIsRead(false);
        var serialized = json.readTree(json.writeValueAsString(submission));
        assertEquals(7L, serialized.path("student_id").asLong());
        assertEquals(11L, serialized.path("announcement_id").asLong());
        assertTrue(serialized.path("is_read").isBoolean());
        assertFalse(serialized.path("is_read").asBoolean());
        assertFalse(serialized.has("submission_key"));
    }

    @Test
    void myBatisBuildsStudentQueryWithBoundIdentityAndActivity() {
        Configuration config = configuration();
        Map<String, Object> params = params();
        params.put("announcementId", 11L);
        params.put("studentId", 7L);
        var query = config.getMappedStatement(AnnouncementSubmissionMapper.class.getName() + ".selectPage").getBoundSql(params);
        String sql = query.getSql().replaceAll("\\s+", " ");
        assertTrue(sql.contains("announcement_id = ?"));
        assertTrue(sql.contains("user_id = ?"));
        assertEquals("announcementId", query.getParameterMappings().get(0).getProperty());
        assertEquals("studentId", query.getParameterMappings().get(1).getProperty());
        assertEquals(7L, ((Map<?, ?>) query.getParameterObject()).get("studentId"));
    }

    @Test
    void adminKeywordIsBoundAcrossAllFourSearchableFields() {
        Configuration config = configuration();
        Map<String, Object> params = params();
        params.put("keyword", "' OR 1=1 --");
        params.put("isRead", false);
        var query = config.getMappedStatement(AnnouncementSubmissionMapper.class.getName() + ".selectPage").getBoundSql(params);
        String sql = query.getSql();
        assertFalse(sql.contains("' OR 1=1 --"));
        assertTrue(sql.contains("student_name LIKE"));
        assertTrue(sql.contains("team_name LIKE"));
        assertTrue(sql.contains("announcement_title LIKE"));
        assertTrue(sql.contains("is_read = ?"));
        assertEquals(4, query.getParameterMappings().stream().filter(p -> p.getProperty().equals("keyword")).count());
    }

    private Configuration configuration() {
        Configuration config = new Configuration();
        config.addMapper(AnnouncementSubmissionMapper.class);
        config.addMapper(PlatformAnnouncementMapper.class);
        return config;
    }

    private Map<String, Object> params() {
        Map<String, Object> params = new HashMap<>();
        params.put("announcementId", null);
        params.put("studentId", null);
        params.put("keyword", null);
        params.put("isRead", null);
        params.put("offset", 0);
        params.put("pageSize", 10);
        return params;
    }
}
