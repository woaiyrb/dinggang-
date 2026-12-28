package cn.edu.hebtu.publicity.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 认证联调开关配置。
 *
 * <p>当 enabled=false 时，开发环境可不携带 JWT 直接访问接口，
 * 用于联调其他业务模块；当 enabled=true 时，恢复认证上下文和权限校验。</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.auth")
public class AuthProperties {

    /**
     * 是否启用认证与权限控制。
     */
    private boolean enabled = true;

    /**
     * 关闭认证时注入到请求上下文的默认用户。
     */
    private DefaultUser defaultUser = new DefaultUser();

    @Data
    public static class DefaultUser {

        /**
         * 默认用户 ID，对应 dev 种子数据中的系统管理员。
         */
        private Long userId = 1L;

        /**
         * 默认用户名。
         */
        private String username = "admin";

        /**
         * 默认角色编码。
         */
        private String roleCode = "SYSTEM_ADMIN";

        /**
         * 默认分队 ID，系统管理员默认不限制分队。
         */
        private Long teamId;

        /**
         * 默认区域 ID，系统管理员默认不限制区域。
         */
        private Long regionId;
    }
}
