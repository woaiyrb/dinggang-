package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ReviewRegressionTest {
    private final AuthMapper auth = mock(AuthMapper.class);
    private final PermissionServiceImpl permission = new PermissionServiceImpl(auth, new AuthProperties(), mock(cn.edu.hebtu.publicity.mapper.PermissionMapper.class));
    private final SystemSettingMapper settings = mock(SystemSettingMapper.class);
    private final SystemSettingServiceImpl service = new SystemSettingServiceImpl(settings, permission, new ObjectMapper());

    private void asRole(String role) {
        AuthUserPO user = new AuthUserPO();
        user.setId(1L);
        user.setRoleCode(role);
        user.setUserStatus(1);
        user.setRoleStatus(1);
        when(auth.selectAuthUserById(1L)).thenReturn(user);
        UserContext.set(CurrentUser.builder().userId(1L).build());
    }

    @AfterEach void clear() { UserContext.clear(); }

    @ParameterizedTest @ValueSource(strings = {"STUDENT", "TEACHER"})
    void nonAdminsCannotModifyManagementData(String role) {
        asRole(role);
        var categories = new CategoryServiceImpl(mock(CategoryMapper.class), mock(ArticleMapper.class), permission);
        var regions = new RegionServiceImpl(mock(RegionMapper.class), permission);
        assertEquals(403, assertThrows(BusinessException.class, () -> categories.createCategory(null)).getCode());
        assertEquals(403, assertThrows(BusinessException.class, () -> regions.createRegion(null)).getCode());
        assertEquals(403, assertThrows(BusinessException.class, () -> service.updateSettings(Map.of())).getCode());
        verifyNoInteractions(settings);
    }

    @Test void invalidLastSettingDoesNotWriteEarlierValues() {
        asRole("ADMIN");
        var changes = new LinkedHashMap<String, Object>();
        changes.put("site.title", "");
        changes.put("site.carousel.slides", "[]");
        assertThrows(BusinessException.class, () -> service.updateSettings(changes));
        verifyNoInteractions(settings);
        service.updateSettings(Map.of("site.title", ""));
        verify(settings).upsert("site.title", "", null);
    }

    @Test void passwordUsesCharacterMinimumAndByteMaximum() {
        assertThrows(BusinessException.class, () -> PasswordPolicy.validate(" 字 "));
        assertThrows(BusinessException.class, () -> PasswordPolicy.validate("字".repeat(25)));
        assertEquals("字".repeat(24), PasswordPolicy.validate("字".repeat(24)));
    }
}
