package cn.edu.hebtu.publicity.interceptor;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.mapper.OperationLogMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 后台写操作日志拦截器。
 */
@Component
@RequiredArgsConstructor
public class OperationLogInterceptor implements HandlerInterceptor {

    private final OperationLogMapper operationLogMapper;

    @Override
    public void afterCompletion(HttpServletRequest request,
                                HttpServletResponse response,
                                Object handler,
                                Exception ex) {
        String uri = request.getRequestURI().substring(request.getContextPath().length());
        boolean teacherWrite = uri.equals("/user/teacher/students") || uri.startsWith("/user/teacher/students/");
        if ((!teacherWrite && !uri.startsWith("/admin/")) || uri.startsWith("/admin/logs")) {
            return;
        }
        String method = request.getMethod();
        if (!("GET".equals(method) && uri.startsWith("/admin/export"))
                && !java.util.Set.of("POST", "PUT", "PATCH", "DELETE").contains(method)) {
            return;
        }
        operationLogMapper.insert(
            UserContext.getCurrentUserId().orElse(null),
            teacherWrite ? "students" : resolveModule(uri),
            method + " " + uri,
            method,
            uri,
            request.getRemoteAddr(),
            ex != null || response.getStatus() >= 400 ? 0 : 1,
            ex == null ? null : ex.getClass().getSimpleName()
        );
    }

    private String resolveModule(String uri) {
        String[] parts = uri.split("/");
        return parts.length > 2 ? parts[2] : "admin";
    }
}
