package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.entity.dto.PlatformAnnouncementRequest;
import cn.edu.hebtu.publicity.entity.pojo.PlatformAnnouncement;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AnnouncementSubmissionMapper;
import cn.edu.hebtu.publicity.mapper.NotificationMapper;
import cn.edu.hebtu.publicity.mapper.PlatformAnnouncementMapper;
import cn.edu.hebtu.publicity.service.PermissionService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

class PlatformAnnouncementSubmissionSettingsTest {
    private final PlatformAnnouncementMapper announcements = mock(PlatformAnnouncementMapper.class);
    private final AnnouncementSubmissionMapper submissions = mock(AnnouncementSubmissionMapper.class);
    private final NotificationMapper notifications = mock(NotificationMapper.class);
    private final ApplicationEventPublisher events = mock(ApplicationEventPublisher.class);
    private final PlatformAnnouncementServiceImpl service = new PlatformAnnouncementServiceImpl(
        announcements, notifications, mock(PermissionService.class), events, submissions);

    @Test
    void oldClientCreatesAnnouncementWithCollectionDisabled() {
        service.createAnnouncement(request());
        verify(announcements).insert(argThat(a -> Boolean.FALSE.equals(a.getSubmissionEnabled())));
        verifyNoInteractions(notifications, events);
    }

    @Test
    void oldClientUpdatePreservesExistingCollectionSettings() {
        existing();
        service.updateAnnouncement(11L, request());
        ArgumentCaptor<PlatformAnnouncement> saved = ArgumentCaptor.forClass(PlatformAnnouncement.class);
        verify(announcements).update(saved.capture());
        assertTrue(saved.getValue().getSubmissionEnabled());
        assertEquals("活动投稿要求", saved.getValue().getSubmissionRequirements());
    }

    @Test
    void explicitFalseClosesCollectionAndEmptyRequirementsClearText() {
        existing();
        PlatformAnnouncementRequest request = request();
        request.setSubmissionEnabled(false);
        request.setSubmissionRequirements("");
        service.updateAnnouncement(11L, request);
        verify(announcements).update(argThat(a -> Boolean.FALSE.equals(a.getSubmissionEnabled())
            && a.getSubmissionRequirements() == null));
    }

    @Test
    void deletionWithSubmissionsIsRejectedAfterLockingAnnouncement() {
        existing();
        when(submissions.countByAnnouncementId(11L)).thenReturn(1L);
        BusinessException error = assertThrows(BusinessException.class, () -> service.deleteAnnouncement(11L));
        assertEquals(409, error.getCode());
        assertTrue(error.getMessage().contains("关闭收稿"));
        verify(announcements, never()).deleteById(anyLong());
        var order = inOrder(announcements, submissions);
        order.verify(announcements).selectByIdForUpdate(11L);
        order.verify(submissions).countByAnnouncementId(11L);
    }

    @Test
    void emptyAnnouncementCanStillBeDeleted() {
        existing();
        when(announcements.deleteById(11L)).thenReturn(1);
        service.deleteAnnouncement(11L);
        verify(announcements).deleteById(11L);
    }

    @Test
    void rejectsOverlongSubmissionRequirements() {
        PlatformAnnouncementRequest request = request();
        request.setSubmissionRequirements("x".repeat(2001));
        assertEquals(400, assertThrows(BusinessException.class, () -> service.createAnnouncement(request)).getCode());
        verify(announcements, never()).insert(any());
    }

    @Test
    void unpublishedDetailsAreNotExposed() {
        assertEquals(404, assertThrows(BusinessException.class, () -> service.getPublishedAnnouncement(11L)).getCode());
        verify(announcements).selectPublishedById(11L);
    }

    private void existing() {
        PlatformAnnouncement existing = new PlatformAnnouncement();
        existing.setId(11L);
        existing.setStatus(0);
        existing.setSubmissionEnabled(true);
        existing.setSubmissionRequirements("活动投稿要求");
        when(announcements.selectByIdForUpdate(11L)).thenReturn(existing);
    }

    private PlatformAnnouncementRequest request() {
        PlatformAnnouncementRequest request = new PlatformAnnouncementRequest();
        request.setTitle("征稿活动");
        request.setContent("活动说明");
        request.setStatus(0);
        return request;
    }
}
