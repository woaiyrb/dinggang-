package cn.edu.hebtu.publicity.config;

import static org.assertj.core.api.Assertions.assertThat;

import cn.edu.hebtu.publicity.entity.vo.LoginResponseVO;
import cn.edu.hebtu.publicity.entity.vo.LoginUserVO;
import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

/**
 * Jackson 对外字段命名测试。
 */
class JacksonConfigTest {

    @Test
    void shouldSerializeMemberAAuthResponseWithSnakeCaseFields() throws Exception {
        JsonMapper.Builder builder = JsonMapper.builder();
        new JacksonConfig().jsonMapperBuilderCustomizer().customize(builder);
        JsonMapper jsonMapper = builder.build();
        LoginUserVO user = LoginUserVO.builder()
            .id(1L)
            .username("admin")
            .roleCode("SYSTEM_ADMIN")
            .roleName("系统管理员")
            .defaultRoute("/admin/dashboard")
            .build();
        LoginResponseVO response = LoginResponseVO.builder()
            .token("token")
            .tokenType("Bearer")
            .expiresIn(7200L)
            .user(user)
            .build();

        String json = jsonMapper.writeValueAsString(response);

        assertThat(json)
            .contains("\"token_type\"")
            .contains("\"expires_in\"")
            .contains("\"role_code\"")
            .contains("\"default_route\"");
        assertThat(json)
            .doesNotContain("tokenType")
            .doesNotContain("defaultRoute");
    }
}
