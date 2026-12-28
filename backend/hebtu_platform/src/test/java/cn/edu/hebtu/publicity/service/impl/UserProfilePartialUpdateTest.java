package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.UserProfileUpdateRequest;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.RegionMapper;
import cn.edu.hebtu.publicity.mapper.RoleMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.service.PermissionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class UserProfilePartialUpdateTest {
    private final UserMapper users = mock(UserMapper.class);
    private final UserServiceImpl service = new UserServiceImpl(
        users,
        mock(RoleMapper.class),
        mock(TeamMapper.class),
        mock(RegionMapper.class),
        mock(PermissionService.class),
        new BCryptPasswordEncoder()
    );

    @BeforeEach
    void setCurrentUser() {
        UserContext.set(CurrentUser.builder().userId(17L).build());
        when(users.updateCurrentProfile(org.mockito.ArgumentMatchers.eq(17L),
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean(),
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean())).thenReturn(1);
    }

    @AfterEach
    void clearCurrentUser() {
        UserContext.clear();
    }

    @Test
    void omittedFieldsAreLeftUntouched() throws Exception {
        UserProfileUpdateRequest request = new ObjectMapper().readValue("{\"phone\":\"123\"}", UserProfileUpdateRequest.class);

        service.updateCurrentProfile(request);

        verify(users).updateCurrentProfile(17L, null, false, "123", true);
    }

    @Test
    void explicitNullAndBlankValuesKeepTheirClearSemantics() throws Exception {
        UserProfileUpdateRequest request = new ObjectMapper()
            .readValue("{\"avatar_url\":\"\",\"phone\":null}", UserProfileUpdateRequest.class);

        service.updateCurrentProfile(request);

        verify(users).updateCurrentProfile(17L, null, true, null, true);
    }

    @Test
    void requestWithNoFieldsIsRejectedWithoutWriting() throws Exception {
        UserProfileUpdateRequest request = new ObjectMapper().readValue("{}", UserProfileUpdateRequest.class);

        assertThrows(BusinessException.class, () -> service.updateCurrentProfile(request));

        verify(users, never()).updateCurrentProfile(org.mockito.ArgumentMatchers.anyLong(),
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean(),
            org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.anyBoolean());
    }
}
