package cn.edu.hebtu.publicity.mapper;

import static org.junit.jupiter.api.Assertions.*;

import java.util.HashMap;
import java.util.Map;
import org.apache.ibatis.session.Configuration;
import org.junit.jupiter.api.Test;

class TeacherStudentMapperTest {
    @Test
    void studentQueriesAlwaysBindTeacherScopeAndExcludePrivilegedAccounts() {
        Configuration config = new Configuration();
        config.addMapper(TeacherStudentMapper.class);
        Map<String, Object> params = new HashMap<>();
        params.put("teacherId", 8L);
        params.put("boundTeamId", null);
        params.put("teamId", null);
        params.put("keyword", "' OR 1=1 --");
        params.put("status", null);
        params.put("offset", 0);
        params.put("pageSize", 10);
        String sql = config.getMappedStatement(TeacherStudentMapper.class.getName() + ".selectStudents")
            .getBoundSql(params).getSql().replaceAll("\\s+", " ");
        assertTrue(sql.contains("t.instructor_id = ? OR t.id = ?"));
        assertTrue(sql.contains("r.role_code IN ('STUDENT', 'INTERN', 'STUDENT_CAPTAIN')"));
        assertTrue(sql.contains("extra_role.role_code NOT IN ('STUDENT', 'INTERN', 'STUDENT_CAPTAIN')"));
        assertTrue(sql.contains("ap.audit_level >= 2"));
        assertTrue(sql.contains("ap.target_team_id IS NULL OR ap.target_team_id != u.team_id"));
        assertFalse(sql.contains("' OR 1=1 --"));
        String projection = sql.substring(0, sql.indexOf(" FROM sys_user"));
        assertFalse(projection.contains("password"));
        assertFalse(projection.contains("role_id"));
    }
}
