package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.AnnouncementSubmissionRequest;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.PlatformAnnouncement;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.vo.AnnouncementSubmissionVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AnnouncementSubmissionMapper;
import cn.edu.hebtu.publicity.mapper.PlatformAnnouncementMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IAnnouncementSubmissionService;
import cn.edu.hebtu.publicity.service.PermissionService;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class AnnouncementSubmissionServiceImpl implements IAnnouncementSubmissionService {
    private static final Pattern HTML_TAG = Pattern.compile("</?[a-z][^>]*(?:>|$)", Pattern.CASE_INSENSITIVE);
    private final AnnouncementSubmissionMapper submissionMapper;
    private final PlatformAnnouncementMapper announcementMapper;
    private final UserMapper userMapper;
    private final TeamMapper teamMapper;
    private final PermissionService permissionService;

    @Override
    @Transactional
    public AnnouncementSubmissionVO submit(Long announcementId, AnnouncementSubmissionRequest request) {
        requireId(announcementId);
        UserVO student = requireStudent();
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "投稿内容不能为空");
        }
        String title = requireText(request.getTitle(), 120, "投稿标题");
        String content = requireText(request.getContent(), 20000, "投稿正文");
        String submissionKey = requireText(request.getSubmissionKey(), 64, "提交标识");
        requirePlainText(title);
        requirePlainText(content);

        // A successful request remains retrievable after collection is closed.
        AnnouncementSubmissionVO previous = submissionMapper.selectByUserAndKey(student.getId(), submissionKey);
        if (previous != null) {
            return requireMatchingSubmission(previous, announcementId, title, content);
        }

        // Updates and deletes lock this same row, so collection cannot close or disappear mid-insert.
        PlatformAnnouncement announcement = announcementMapper.selectByIdForUpdate(announcementId);
        if (announcement == null || !Integer.valueOf(1).equals(announcement.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "活动公告不存在或已下线");
        }
        if (!Boolean.TRUE.equals(announcement.getSubmissionEnabled())) {
            throw new BusinessException(ResultCode.CONFLICT, "该活动当前未开放收稿");
        }
        SysTeam team = student.getTeamId() == null ? null : teamMapper.selectById(student.getTeamId());
        if (team == null || !Integer.valueOf(1).equals(team.getStatus())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "请先绑定有效分队后再投稿");
        }

        AnnouncementSubmissionVO submission = new AnnouncementSubmissionVO();
        submission.setAnnouncementId(announcementId);
        submission.setAnnouncementTitle(announcement.getTitle());
        submission.setStudentId(student.getId());
        submission.setStudentName(StringUtils.hasText(student.getNickname()) ? student.getNickname() : student.getUsername());
        submission.setTeamId(team.getId());
        submission.setTeamName(team.getTeamName());
        submission.setTitle(title);
        submission.setContent(content);
        submission.setIsRead(false);
        submission.setSubmittedTime(LocalDateTime.now());
        // The unique (user_id, submission_key) also handles concurrent requests across announcements.
        submissionMapper.insertIdempotent(submission, submissionKey);
        AnnouncementSubmissionVO stored = submissionMapper.selectByUserAndKeyForUpdate(student.getId(), submissionKey);
        if (stored == null) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "投稿保存失败，请重试");
        }
        return requireMatchingSubmission(stored, announcementId, title, content);
    }

    @Override
    public PageVO<AnnouncementSubmissionVO> listMine(Long announcementId, Integer pageNo, Integer pageSize) {
        requireId(announcementId);
        UserVO student = requireStudent();
        // Do not require the activity to remain published or open to read the student's own history.
        return page(announcementId, student.getId(), null, null, pageNo, pageSize);
    }

    @Override
    public PageVO<AnnouncementSubmissionVO> listAdmin(Long announcementId, String keyword, Boolean isRead,
            Integer pageNo, Integer pageSize) {
        permissionService.requireAdmin();
        if (announcementId != null) {
            requireId(announcementId);
        }
        String cleanKeyword = StringUtils.hasText(keyword) ? keyword.trim() : null;
        return page(announcementId, null, cleanKeyword, isRead, pageNo, pageSize);
    }

    @Override
    public AnnouncementSubmissionVO getAdminDetail(Long id) {
        permissionService.requireAdmin();
        requireId(id);
        AnnouncementSubmissionVO submission = submissionMapper.selectById(id);
        if (submission == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "投稿不存在");
        }
        return submission;
    }

    @Override
    @Transactional
    public void markRead(Long id) {
        permissionService.requireAdmin();
        requireId(id);
        if (submissionMapper.selectById(id) == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "投稿不存在");
        }
        submissionMapper.markRead(id);
    }

    private PageVO<AnnouncementSubmissionVO> page(Long announcementId, Long studentId, String keyword,
            Boolean isRead, Integer pageNo, Integer pageSize) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        long offset = (long) (safePageNo - 1) * safePageSize;
        if (offset > Integer.MAX_VALUE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "页码超出范围");
        }
        return new PageVO<>(submissionMapper.selectPage(announcementId, studentId, keyword, isRead,
            (int) offset, safePageSize), safePageNo, safePageSize,
            submissionMapper.countPage(announcementId, studentId, keyword, isRead));
    }

    private UserVO requireStudent() {
        Long userId = UserContext.requireCurrentUser().getUserId();
        UserVO student = userId == null ? null : userMapper.selectUserVoById(userId);
        if (student == null || !Integer.valueOf(1).equals(student.getStatus()) || !RoleCode.isStudent(student.getRoleCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅学生账号可以参与活动投稿");
        }
        return student;
    }

    private AnnouncementSubmissionVO requireMatchingSubmission(AnnouncementSubmissionVO previous,
            Long announcementId, String title, String content) {
        if (!Objects.equals(previous.getAnnouncementId(), announcementId)
                || !Objects.equals(previous.getTitle(), title) || !Objects.equals(previous.getContent(), content)) {
            throw new BusinessException(ResultCode.CONFLICT, "提交标识已用于其他投稿，请勿重复使用");
        }
        return previous;
    }

    private String requireText(String value, int maxLength, String label) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, label + "不能为空");
        }
        String text = value.trim().replace("\r\n", "\n").replace('\r', '\n');
        if (text.length() > maxLength || text.indexOf('\0') >= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, label + "不能超过 " + maxLength + " 字符或包含无效字符");
        }
        return text;
    }

    private void requirePlainText(String value) {
        if (HTML_TAG.matcher(value).find() || !Jsoup.parseBodyFragment(value).body().children().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "活动投稿仅支持纯文本，请移除 HTML 标签");
        }
    }

    private void requireId(Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "ID 不能为空");
        }
    }
}
