package cn.edu.hebtu.publicity.controller.user;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.edu.hebtu.publicity.service.ITeamService;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class UserTeamAvatarPermissionControllerTest {
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void frontendPermissionUrlReturnsTheBooleanServiceDecision(boolean allowed) throws Exception {
        ITeamService service = mock(ITeamService.class);
        when(service.canManageMyTeamAvatar()).thenReturn(allowed);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(new UserTeamController(service)).build();

        mvc.perform(get("/user/teams/my/avatar-permission"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.code").value(200))
            .andExpect(jsonPath("$.data").value(allowed));

        verify(service).canManageMyTeamAvatar();
    }
}
