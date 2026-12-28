package cn.edu.hebtu.publicity.service.impl;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import java.time.LocalDateTime;
import cn.edu.hebtu.publicity.mapper.FeedMapper;
import cn.edu.hebtu.publicity.exception.BusinessException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
class FeedTimeRangeTest {
 @Test void supportsSixMonthsAndYearWithSameCountBoundary() {
  for(String range:new String[]{"half_year","year"}) {
   FeedMapper m=mock(FeedMapper.class); var service=new FeedServiceImpl(m);
   var before=LocalDateTime.now().minusMonths(range.equals("half_year")?6:12);
   service.listFeed(1,10,null,null,null,"latest",range,7L);
   var after=LocalDateTime.now().minusMonths(range.equals("half_year")?6:12);
   var time=ArgumentCaptor.forClass(LocalDateTime.class);
   verify(m).selectPage(isNull(),isNull(),isNull(),time.capture(),eq(7L),eq("latest"),eq(0),eq(10));
   assertFalse(time.getValue().isBefore(before)); assertFalse(time.getValue().isAfter(after));
   verify(m).selectCount(null,null,null,time.getValue());
  }
 }
 @Test void invalidRangeDoesNotQuery() {
  FeedMapper m=mock(FeedMapper.class);
  assertThrows(BusinessException.class,()->new FeedServiceImpl(m).listFeed(1,10,null,null,null,"latest","invalid",7L));verifyNoInteractions(m);
 }
}
