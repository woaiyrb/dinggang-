package cn.edu.hebtu.publicity.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.controller.admin.AdminPlatformAnnouncementController;
import cn.edu.hebtu.publicity.controller.user.ArticleController;
import cn.edu.hebtu.publicity.controller.user.TeacherStudentController;
import cn.edu.hebtu.publicity.controller.user.UserNotificationController;
import cn.edu.hebtu.publicity.controller.user.UserPlatformAnnouncementController;
import cn.edu.hebtu.publicity.controller.user.UserProfileController;
import cn.edu.hebtu.publicity.entity.dto.ArticleSaveRequest;
import cn.edu.hebtu.publicity.entity.dto.PlatformAnnouncementRequest;
import cn.edu.hebtu.publicity.entity.dto.TeacherStudentRequest;
import cn.edu.hebtu.publicity.entity.dto.UserNotificationPreferenceRequest;
import cn.edu.hebtu.publicity.entity.dto.UserProfileUpdateRequest;
import cn.edu.hebtu.publicity.entity.vo.UserNotificationPreferenceVO;
import cn.edu.hebtu.publicity.service.ArticleService;
import cn.edu.hebtu.publicity.service.IArticleAuditService;
import cn.edu.hebtu.publicity.service.INotificationService;
import cn.edu.hebtu.publicity.service.IPlatformAnnouncementService;
import cn.edu.hebtu.publicity.service.ITeacherStudentService;
import cn.edu.hebtu.publicity.service.IUserNotificationPreferenceService;
import cn.edu.hebtu.publicity.service.IUserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PostCompatibilityControllerTest {
    private final ArticleService articles = mock(ArticleService.class);
    private final IArticleAuditService audits = mock(IArticleAuditService.class);
    private final ITeacherStudentService students = mock(ITeacherStudentService.class);
    private final IPlatformAnnouncementService announcements = mock(IPlatformAnnouncementService.class);
    private final INotificationService notifications = mock(INotificationService.class);
    private final IUserNotificationPreferenceService preferences = mock(IUserNotificationPreferenceService.class);
    private final IUserService users = mock(IUserService.class);

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(
        new ArticleController(articles, audits),
        new TeacherStudentController(students),
        new UserPlatformAnnouncementController(announcements),
        new UserNotificationController(notifications, preferences),
        new UserProfileController(users),
        new AdminPlatformAnnouncementController(announcements)
    ).build();

    @BeforeEach
    void setUser() {
        UserContext.set(CurrentUser.builder().userId(17L).build());
    }

    @AfterEach
    void clearUser() {
        UserContext.clear();
    }

    @Test
    void postArticleUpdateAndDeletesReuseExistingServices() throws Exception {
        mvc.perform(post("/user/articles/8/update").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"草稿\",\"is_submit\":false}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(articles).updateArticle(org.mockito.ArgumentMatchers.eq(8L), any(ArticleSaveRequest.class));

        mvc.perform(post("/user/articles/8/delete"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(articles).deleteMineArticle(8L);

        mvc.perform(post("/user/drafts/9/delete"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(articles).deleteDraft(9L);
    }

    @Test
    void postTeacherAndAdminUpdatesReuseExistingServices() throws Exception {
        mvc.perform(post("/user/teacher/students/3/update").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"student\",\"nickname\":\"测试学生\",\"teamId\":1}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(students).updateStudent(org.mockito.ArgumentMatchers.eq(3L), any(TeacherStudentRequest.class));

        mvc.perform(post("/admin/platform-announcements/3/update").contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\":\"测试公告\",\"content\":\"测试\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(announcements).updateAnnouncement(org.mockito.ArgumentMatchers.eq(3L), any(PlatformAnnouncementRequest.class));
    }

    @Test
    void postReadPreferenceAndProfileUpdatesReuseExistingServices() throws Exception {
        mvc.perform(post("/user/platform-announcements/3/read"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(announcements).markAnnouncementRead(3L, 17L);

        when(preferences.updatePreferences(org.mockito.ArgumentMatchers.eq(17L), any(UserNotificationPreferenceRequest.class)))
            .thenReturn(new UserNotificationPreferenceVO());
        mvc.perform(post("/user/notifications/preferences/update").contentType(MediaType.APPLICATION_JSON)
                .content("{\"settings\":{}}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(preferences).updatePreferences(org.mockito.ArgumentMatchers.eq(17L), any(UserNotificationPreferenceRequest.class));

        mvc.perform(post("/user/profile/update").contentType(MediaType.APPLICATION_JSON)
                .content("{\"phone\":\"123\"}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.code").value(200));
        verify(users).updateCurrentProfile(any(UserProfileUpdateRequest.class));
    }

    @Test
    void teacherStatusPasswordAndPinUseOriginalServices() throws Exception {
        mvc.perform(post("/user/teacher/students/3/status/update").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk());
        verify(students).updateStatus(org.mockito.ArgumentMatchers.eq(3L), any());
        mvc.perform(post("/user/teacher/students/3/password/update").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk());
        verify(students).resetPassword(org.mockito.ArgumentMatchers.eq(3L), any());
        mvc.perform(post("/user/articles/8/pin/update").contentType(MediaType.APPLICATION_JSON).content("{\"is_pinned\":true}"))
            .andExpect(status().isOk());
        verify(articles).pinMineArticle(8L, true);
    }

    @Test
    void existingPatchAndDeleteRoutesRemainAvailable() throws Exception {
        mvc.perform(patch("/user/articles/8").contentType(MediaType.APPLICATION_JSON).content("{}"))
            .andExpect(status().isOk());
        mvc.perform(delete("/user/drafts/9"))
            .andExpect(status().isOk());
    }
}
