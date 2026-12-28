package cn.edu.hebtu.publicity.service.impl;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import cn.edu.hebtu.publicity.entity.pojo.PlatformAnnouncement;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.*;
import cn.edu.hebtu.publicity.service.PermissionService;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
class AnnouncementReadConsistencyTest {
 final PlatformAnnouncementMapper announcements = mock(PlatformAnnouncementMapper.class);
 final NotificationMapper notifications = mock(NotificationMapper.class);
 final PlatformAnnouncementServiceImpl service = new PlatformAnnouncementServiceImpl(announcements, notifications, mock(PermissionService.class), mock(ApplicationEventPublisher.class), mock(AnnouncementSubmissionMapper.class));
 @Test void allListRetainsUserForReadProjection() {
  service.listPublishedAnnouncements(1,10,null,false,7L);
  verify(announcements).selectPublishedPage(null,7L,false,0,10);
  verify(announcements).countPublished(null,7L,false);
 }
 @Test void missingNotificationIsRepairedBeforeMarkingRead() {
  var a = new PlatformAnnouncement(); a.setStatus(1);
  when(announcements.selectByIdForUpdate(3L)).thenReturn(a);
  service.markAnnouncementRead(3L,7L);
  var order = inOrder(announcements,notifications);
  order.verify(announcements).selectByIdForUpdate(3L);
  order.verify(notifications).insertMissingAnnouncementRead(7L,3L);
  order.verify(notifications).markReadByBiz(7L,"PLATFORM_ANNOUNCEMENT",3L);
  order.verify(notifications).markReadByBiz(7L,"PLATFORM_ANNOUNCEMENT_REMIND",3L);
 }
 @Test void unpublishedAnnouncementCannotBeMarked() {
  var a = new PlatformAnnouncement(); a.setStatus(0);
  when(announcements.selectByIdForUpdate(3L)).thenReturn(a);
  assertThrows(BusinessException.class,()->service.markAnnouncementRead(3L,7L)); verifyNoInteractions(notifications);
 }
 @Test void anonymousCannotWrite() {
  assertThrows(BusinessException.class,()->service.markAnnouncementRead(3L,null)); verifyNoInteractions(notifications,announcements);
 }
}
