package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.entity.vo.OperationLogVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.OperationLogMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IAdminOperationService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.Resource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * 后台运营服务实现。
 */
@Service
@RequiredArgsConstructor
public class AdminOperationServiceImpl implements IAdminOperationService {

    private static final int DEFAULT_PAGE_NO = 1;
    private static final int DEFAULT_PAGE_SIZE = 10;
    private static final int MAX_PAGE_SIZE = 100;

    private final OperationLogMapper operationLogMapper;
    private final JdbcTemplate jdbcTemplate;
    private final PermissionService permissionService;

    @Override
    public PageVO<OperationLogVO> pageLogs(Integer pageNo, Integer pageSize, String keyword) {
        permissionService.requirePermission("operation_log:view");
        int safePageNo = pageNo == null || pageNo < 1 ? DEFAULT_PAGE_NO : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? DEFAULT_PAGE_SIZE : Math.min(pageSize, MAX_PAGE_SIZE);
        int offset = (safePageNo - 1) * safePageSize;
        String cleanKeyword = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return new PageVO<>(
            operationLogMapper.selectPage(cleanKeyword, offset, safePageSize),
            safePageNo,
            safePageSize,
            operationLogMapper.countPage(cleanKeyword)
        );
    }

    @Override
    public Resource exportArticles() {
        permissionService.requirePermission("export:articles");
        String sql = """
            SELECT a.id, a.title, a.status, a.view_count, a.like_count, a.comment_count,
                   a.favorite_count, COALESCE(u.nickname, u.username) AS author_name,
                   t.team_name, c.category_name, a.gmt_create, a.gmt_modified
            FROM bus_article a
            LEFT JOIN sys_user u ON a.author_id = u.id
            LEFT JOIN sys_team t ON a.team_id = t.id
            LEFT JOIN bus_category c ON a.category_id = c.id
            ORDER BY a.id DESC
            """;
        return csvResource("id,title,status,views,likes,comments,favorites,author,team,category,created,modified\n" + rowsToCsv(sql));
    }

    @Override
    public Resource exportAudits() {
        permissionService.requirePermission("export:audits");
        String sql = """
            SELECT r.id, r.article_id, a.title, r.auditor_id,
                   COALESCE(u.nickname, u.username) AS auditor_name,
                   r.action, r.from_status, r.to_status, r.comment, r.gmt_create
            FROM bus_audit_record r
            LEFT JOIN bus_article a ON r.article_id = a.id
            LEFT JOIN sys_user u ON r.auditor_id = u.id
            ORDER BY r.id DESC
            """;
        return csvResource("id,article_id,title,auditor_id,auditor,action,from_status,to_status,comment,created\n" + rowsToCsv(sql));
    }

    private String rowsToCsv(String sql) {
        try {
            StringBuilder builder = new StringBuilder();
            jdbcTemplate.query(sql, rs -> {
                int columnCount = rs.getMetaData().getColumnCount();
                for (int i = 1; i <= columnCount; i++) {
                    if (i > 1) {
                        builder.append(',');
                    }
                    builder.append(escape(rs.getObject(i)));
                }
                builder.append('\n');
            });
            return builder.toString();
        } catch (Exception ex) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "导出失败：" + ex.getMessage());
        }
    }

    private Resource csvResource(String csv) {
        byte[] bytes = csv.getBytes(StandardCharsets.UTF_8);
        return new InputStreamResource(new ByteArrayInputStream(bytes));
    }

    private String escape(Object value) {
        String text = value == null ? "" : String.valueOf(value);
        String escaped = text.replace("\"", "\"\"");
        if (escaped.contains(",") || escaped.contains("\"") || escaped.contains("\n") || escaped.contains("\r")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }
}
