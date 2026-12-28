package cn.edu.hebtu.publicity.job;

import cn.edu.hebtu.publicity.mapper.RevokedSessionMapper;
import lombok.Generated;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class RevokedSessionCleanupJob {
   @Generated
   private static final Logger log = LoggerFactory.getLogger(RevokedSessionCleanupJob.class);
   private final RevokedSessionMapper revokedSessionMapper;

   @Scheduled(
      fixedDelay = 600000L,
      initialDelay = 600000L
   )
   public void cleanup() {
      try {
         this.revokedSessionMapper.deleteExpired(System.currentTimeMillis());
      } catch (DataAccessException var2) {
         log.warn("会话撤销记录清理失败，将于下次执行时重试");
      }

   }

   @Generated
   public RevokedSessionCleanupJob(final RevokedSessionMapper revokedSessionMapper) {
      this.revokedSessionMapper = revokedSessionMapper;
   }
}
