package cn.edu.hebtu.publicity.mapper;

import cn.edu.hebtu.publicity.entity.vo.AnnouncementSubmissionVO;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AnnouncementSubmissionMapper {
    String COLUMNS = "id, announcement_id AS announcementId, announcement_title AS announcementTitle, "
        + "user_id AS studentId, student_name AS studentName, team_id AS teamId, team_name AS teamName, "
        + "title, content, is_read AS isRead, submitted_time AS submittedTime";

    String FILTERS = """
        <where>
          <if test="announcementId != null">announcement_id = #{announcementId}</if>
          <if test="studentId != null">AND user_id = #{studentId}</if>
          <if test="isRead != null">AND is_read = #{isRead}</if>
          <if test="keyword != null">
            AND (title LIKE CONCAT('%', #{keyword}, '%')
              OR student_name LIKE CONCAT('%', #{keyword}, '%')
              OR team_name LIKE CONCAT('%', #{keyword}, '%')
              OR announcement_title LIKE CONCAT('%', #{keyword}, '%'))
          </if>
        </where>
        """;

    @Select("SELECT " + COLUMNS + " FROM bus_announcement_submission WHERE user_id = #{studentId} AND submission_key = #{submissionKey}")
    AnnouncementSubmissionVO selectByUserAndKey(@Param("studentId") Long studentId, @Param("submissionKey") String submissionKey);

    @Select("SELECT " + COLUMNS + " FROM bus_announcement_submission WHERE user_id = #{studentId} AND submission_key = #{submissionKey} FOR UPDATE")
    AnnouncementSubmissionVO selectByUserAndKeyForUpdate(@Param("studentId") Long studentId, @Param("submissionKey") String submissionKey);

    @Insert("""
        INSERT INTO bus_announcement_submission
          (announcement_id, announcement_title, user_id, student_name, team_id, team_name,
           title, content, submission_key, is_read, submitted_time)
        VALUES
          (#{submission.announcementId}, #{submission.announcementTitle}, #{submission.studentId},
           #{submission.studentName}, #{submission.teamId}, #{submission.teamName},
           #{submission.title}, #{submission.content}, #{submissionKey}, 0, #{submission.submittedTime})
        ON DUPLICATE KEY UPDATE id = id
        """)
    int insertIdempotent(@Param("submission") AnnouncementSubmissionVO submission, @Param("submissionKey") String submissionKey);

    @Select("<script>SELECT " + COLUMNS + " FROM bus_announcement_submission " + FILTERS
        + " ORDER BY submitted_time DESC, id DESC LIMIT #{offset}, #{pageSize}</script>")
    List<AnnouncementSubmissionVO> selectPage(@Param("announcementId") Long announcementId,
        @Param("studentId") Long studentId, @Param("keyword") String keyword, @Param("isRead") Boolean isRead,
        @Param("offset") int offset, @Param("pageSize") int pageSize);

    @Select("<script>SELECT COUNT(1) FROM bus_announcement_submission " + FILTERS + "</script>")
    long countPage(@Param("announcementId") Long announcementId, @Param("studentId") Long studentId,
        @Param("keyword") String keyword, @Param("isRead") Boolean isRead);

    @Select("SELECT " + COLUMNS + " FROM bus_announcement_submission WHERE id = #{id}")
    AnnouncementSubmissionVO selectById(@Param("id") Long id);

    @Update("UPDATE bus_announcement_submission SET is_read = 1 WHERE id = #{id}")
    int markRead(@Param("id") Long id);

    @Select("SELECT COUNT(1) FROM bus_announcement_submission WHERE announcement_id = #{announcementId}")
    long countByAnnouncementId(@Param("announcementId") Long announcementId);
}
