package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.config.AuthProperties;
import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.AuditPermission;
import cn.edu.hebtu.publicity.entity.dto.AuditProcessRequest;
import cn.edu.hebtu.publicity.entity.dto.AuditArticleEditRequest;
import cn.edu.hebtu.publicity.entity.enums.ArticleStatus;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.Article;
import cn.edu.hebtu.publicity.entity.pojo.AuditRecord;
import cn.edu.hebtu.publicity.entity.pojo.SysUser;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.pojo.BusCategory;
import cn.edu.hebtu.publicity.entity.vo.AuditArticleVO;
import cn.edu.hebtu.publicity.entity.vo.AuditRecordVO;
import cn.edu.hebtu.publicity.entity.vo.ContentCheckResult;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.ArticleAuditMapper;
import cn.edu.hebtu.publicity.mapper.ArticleMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.CategoryMapper;
import cn.edu.hebtu.publicity.mapper.NotificationMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IArticleAuditService;
import cn.edu.hebtu.publicity.service.IAuditPermissionService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

/**
 * 稿件审核服务实现。
 */
@Service
@RequiredArgsConstructor
public class ArticleAuditServiceImpl implements IArticleAuditService {

    private static final int ACTION_PASS = 1;

    private static final int ACTION_RETURN = 2;

    private static final int ACTION_REJECT = 3;

    private static final int RETURNED_STATUS = 8;

    private static final int REJECTED_STATUS = 9;

    private static final int APPROVED_STATUS = 6;

    private static final int MIN_AUDIT_STATUS = 1;

    private static final int MAX_AUDIT_STATUS = 5;

    private static final int TEAM_PROMOTER_AUDIT_STATUS = 1;

    private static final int TEACHER_AUDIT_STATUS = 2;

    private static final int CENTER_PROMOTER_AUDIT_STATUS = 3;

    private static final int NEWS_LEADER_AUDIT_STATUS = 4;

    private static final int CENTER_LEADER_AUDIT_STATUS = 5;

    private static final String LEGACY_SYSTEM_ADMIN_ROLE = "SYSTEM_ADMIN";

    private static final String LEGACY_INSTRUCTOR_ROLE = "INSTRUCTOR";

    private final ArticleAuditMapper articleAuditMapper;

    private final cn.edu.hebtu.publicity.service.INotificationService notificationService;

    private final AuthProperties authProperties;

    private final IAuditPermissionService auditPermissionService;

    private final cn.edu.hebtu.publicity.mapper.AuditPermissionMapper auditPermissionMapper;

    private final ArticleMapper articleMapper;

    private final UserMapper userMapper;

    private final TeamMapper teamMapper;

    private final CategoryMapper categoryMapper;

    private final ApplicationEventPublisher applicationEventPublisher;

    private final ObjectMapper objectMapper;

    @Override
    public PageVO<AuditArticleVO> listTodos(Integer pageNo, Integer pageSize, Integer status, Long requestedTeamId, Long categoryId) {
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        CurrentUser currentUser = authProperties.isEnabled() ? requireActiveUser() : null;
        if (currentUser == null || currentUser.getUserId() == null) {
            return new PageVO<>(java.util.Collections.emptyList(), safePageNo, safePageSize, 0L);
        }
        List<AuditPermission> perms = resolveEffectiveAuditPermissions(currentUser);

        if (perms.isEmpty()) {
            return new PageVO<>(java.util.Collections.emptyList(), safePageNo, safePageSize, 0L);
        }

        int offset = pageOffset(safePageNo, safePageSize);

        List<cn.edu.hebtu.publicity.entity.vo.ArticleVO> articlePage = articleMapper.selectAuditTodos(perms, status, requestedTeamId, categoryId, offset, safePageSize);
        long total = articleMapper.countAuditTodos(perms, status, requestedTeamId, categoryId);

        List<AuditArticleVO> voList = articlePage.stream().map(article -> {
            AuditArticleVO vo = new AuditArticleVO();
            vo.setId(article.getId());
            vo.setAuthorId(article.getAuthorId());
            vo.setAuthorName(article.getAuthorName());
            vo.setTeamId(article.getTeamId());
            vo.setTeamName(article.getTeamName());
            vo.setCategoryId(article.getCategoryId());
            vo.setCategoryName(article.getCategoryName());
            vo.setTitle(article.getTitle());
            vo.setSummary(article.getSummary());
            vo.setContent(article.getContent());
            vo.setType(article.getType());
            vo.setVideoUrl(article.getVideoUrl());
            vo.setCoverUrl(article.getCoverUrl());
            vo.setExternalUrl(article.getExternalUrl());
            vo.setStatus(article.getStatus());
            vo.setStatusText(ArticleStatus.statusText(article.getStatus()));
            vo.setViewCount(article.getViewCount());
            vo.setLikeCount(article.getLikeCount());
            vo.setCommentCount(article.getCommentCount());
            vo.setFavoriteCount(article.getFavoriteCount());
            vo.setShareCount(article.getShareCount());
            vo.setPublishTime(article.getPublishTime());
            vo.setGmtCreate(article.getGmtCreate());
            vo.setGmtModified(article.getGmtModified());
            return vo;
        }).toList();

        return new PageVO<>(voList, safePageNo, safePageSize, total);
    }

    @Override
    public PageVO<AuditRecordVO> listRecords(Integer pageNo, Integer pageSize, Long articleId) {
        CurrentUser currentUser = requireActiveUser();
        requireRecordsReadable(currentUser, articleId);
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        int offset = pageOffset(safePageNo, safePageSize);

        List<AuditRecordVO> items = articleAuditMapper.selectRecords(articleId, null, offset, safePageSize);
        items.forEach(this::fillAiReviewResult);
        Long total = articleAuditMapper.selectRecordCount(articleId, null);

        return new PageVO<>(items, safePageNo, safePageSize, total);
    }

    private void requireRecordsReadable(CurrentUser currentUser, Long articleId) {
        if (articleId == null) {
            if (!isCenterAuditAdmin(currentUser.getRoleCode())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "仅管理员可查看全部审核记录，请指定稿件");
            }
            return;
        }
        if (articleId <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "稿件 ID 无效");
        }
        Article article = articleMapper.selectById(articleId);
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
        }
        if (currentUser.getUserId().equals(article.getAuthorId())
                || isCenterAuditAdmin(currentUser.getRoleCode())) {
            return;
        }
        // Published content is public, but review comments and AI results remain private.
        boolean authorizedReviewer = resolveEffectiveAuditPermissions(currentUser).stream()
                .anyMatch(permission -> permission.getTargetTeamId() == null
                        || permission.getTargetTeamId().equals(article.getTeamId()));
        if (!authorizedReviewer) {
            throw new BusinessException(ResultCode.FORBIDDEN, "您没有查看该稿件审核记录的权限");
        }
    }

    private CurrentUser requireActiveUser() {
        CurrentUser tokenUser = UserContext.requireCurrentUser();
        UserVO user = userMapper.selectUserVoById(tokenUser.getUserId());
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号已停用，请联系管理员");
        }
        return CurrentUser.builder()
                .userId(user.getId())
                .username(user.getUsername())
                .roleCode(user.getRoleCode())
                .teamId(user.getTeamId())
                .regionId(user.getRegionId())
                .token(tokenUser.getToken())
                .build();
    }

    private int pageOffset(int pageNo, int pageSize) {
        long offset = (long) (pageNo - 1) * pageSize;
        if (offset > Integer.MAX_VALUE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "页码超出范围");
        }
        return (int) offset;
    }

    private void fillAiReviewResult(AuditRecordVO record) {
        if (record == null || !StringUtils.hasText(record.getResultJson())) {
            return;
        }
        try {
            record.setAiReviewResult(objectMapper.readValue(record.getResultJson(), ContentCheckResult.class));
        } catch (Exception ignored) {
            record.setAiReviewResult(null);
        }
    }

    @Override
    @Transactional
    public void processAudit(AuditProcessRequest request) {
        CurrentUser currentUser = requireActiveUser();
        Long auditorId = currentUser.getUserId();
        if (auditorId == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "审核人不能为空");
        }
        if (request == null || request.getArticleId() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "稿件 ID 不能为空");
        }
        if (request.getAction() == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核动作不能为空");
        }
        validateAction(request.getAction());
        if (request.getEditedArticle() != null && request.getAction() != ACTION_PASS) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "只有审核通过时可以同时修改稿件");
        }

        Article article = articleMapper.selectById(request.getArticleId());
        if (article == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "稿件不存在");
        }
        Integer fromStatus = article.getStatus();
        if (!ArticleStatus.isManualReviewing(fromStatus)) {
            throw new BusinessException(ResultCode.CONFLICT, "当前稿件状态不能审核");
        }

        List<AuditPermission> perms = resolveEffectiveAuditPermissions(currentUser);

        Integer currentStatus = article.getStatus();
        Long teamId = article.getTeamId();

        boolean hasPerm = isCenterAuditAdmin(currentUser.getRoleCode()) || perms.stream().anyMatch(p -> 
            p.getAuditLevel().equals(currentStatus) && 
            (p.getTargetTeamId() == null || p.getTargetTeamId().equals(teamId))
        );

        if (!hasPerm) {
            throw new BusinessException(ResultCode.FORBIDDEN, "您没有当前层级或该分队的审核权限");
        }

        int toStatus;
        boolean approved = request.getAction().equals(ACTION_PASS);
        if (approved) {
            if (request.getReturnLevel() != null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "审核通过时不能指定退回层级");
            }
            if (request.getEditedArticle() != null) {
                validateAuditEdit(request.getEditedArticle());
                int editedRows = articleMapper.updateDuringAudit(
                        request.getArticleId(), currentStatus, request.getEditedArticle());
                if (editedRows == 0) {
                    throw new BusinessException(ResultCode.CONFLICT, "稿件状态已变化，请刷新后重试");
                }
            }
            int nextStatus = currentStatus + 1;
            if (nextStatus > 5) nextStatus = 6; 
            toStatus = nextStatus;
        } else if (request.getAction().equals(ACTION_RETURN)) {
            toStatus = resolveReturnStatus(request.getReturnLevel(), currentStatus);
        } else {
            if (request.getReturnLevel() != null) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "驳回时不能指定退回层级");
            }
            toStatus = REJECTED_STATUS;
        }

        int updatedRows = articleAuditMapper.updateArticleStatus(request.getArticleId(), currentStatus, toStatus);
        if (updatedRows == 0) {
            throw new BusinessException(ResultCode.CONFLICT, "稿件状态已变化，请刷新后重试");
        }

        AuditRecord record = new AuditRecord();
        record.setArticleId(request.getArticleId());
        record.setAuditorId(auditorId);
        record.setAuditStep(fromStatus);
        record.setAction(request.getAction());
        record.setFromStatus(fromStatus);
        record.setToStatus(toStatus);
        record.setComment(request.getComment());
        articleAuditMapper.insertAuditRecord(record);

        sendAuditNotification(
                request.getArticleId(),
                request.getAction(),
                toStatus,
                auditorId,
                !Boolean.FALSE.equals(request.getNotifyRelatedAuditors())
        );
    }

    private void validateAction(Integer action) {
        if (action != ACTION_PASS && action != ACTION_RETURN && action != ACTION_REJECT) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "审核动作只能是 1、2 或 3");
        }
    }

    static int resolveReturnStatus(Integer returnLevel, Integer currentStatus) {
        int target = returnLevel == null ? 0 : returnLevel;
        if (target < 0 || target > currentStatus) {
            throw new BusinessException(ResultCode.BAD_REQUEST,
                    "退回层级只能是 0（投稿人）或不高于当前审核级别的层级");
        }
        return target == 0 ? RETURNED_STATUS : target;
    }

    private void validateAuditEdit(AuditArticleEditRequest edit) {
        if (edit.getTitle() != null && !StringUtils.hasText(edit.getTitle())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "标题不能为空");
        }
        if (edit.getContent() != null && !StringUtils.hasText(edit.getContent())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "正文不能为空");
        }
        if (edit.getCategoryId() != null) {
            BusCategory category = categoryMapper.selectById(edit.getCategoryId());
            if (category == null || !Integer.valueOf(1).equals(category.getStatus())) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "分类不存在或已停用");
            }
        }
        if (edit.getType() != null && edit.getType() != 1 && edit.getType() != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "稿件类型只能为图文或视频");
        }
    }

    private void checkAuditRole(CurrentUser currentUser, Integer fromStatus) {
        String roleCode = currentUser.getRoleCode();
        if (!authProperties.isEnabled() && !StringUtils.hasText(roleCode)) {
            return;
        }
        if (isTeamPromoter(roleCode) && fromStatus == TEAM_PROMOTER_AUDIT_STATUS) {
            return;
        }
        if (isCenterAuditAdmin(roleCode)) {
            if (fromStatus >= CENTER_PROMOTER_AUDIT_STATUS && fromStatus <= CENTER_LEADER_AUDIT_STATUS) {
                return;
            }
            throw new BusinessException(ResultCode.FORBIDDEN, "中心管理员只能处理中心审核阶段的任务");
        }
        if (isTeacher(roleCode)) {
            if (fromStatus == TEACHER_AUDIT_STATUS) {
                return;
            }
            throw new BusinessException(ResultCode.FORBIDDEN, "教师只能处理驻县教师审核阶段的任务");
        }
        throw new BusinessException(ResultCode.FORBIDDEN, "当前账号不能处理该审核阶段");
    }

    private Integer resolveTodoStatus(Integer status, CurrentUser currentUser) {
        if (!authProperties.isEnabled()) {
            return status;
        }
        String roleCode = currentUser.getRoleCode();
        if (isTeamPromoter(roleCode)) {
            if (status == null || status == TEAM_PROMOTER_AUDIT_STATUS) {
                return TEAM_PROMOTER_AUDIT_STATUS;
            }
            return -1;
        }
        if (isCenterAuditAdmin(roleCode)) {
            return status;
        }
        if (isTeacher(roleCode)) {
            if (status == null || status == TEACHER_AUDIT_STATUS) {
                return TEACHER_AUDIT_STATUS;
            }
            return -1;
        }
        return -1;
    }

    private Long resolveTodoTeamId(CurrentUser currentUser, Long requestedTeamId) {
        if (!authProperties.isEnabled() || currentUser == null) {
            return requestedTeamId;
        }
        if (isCenterAuditAdmin(currentUser.getRoleCode())) {
            return requestedTeamId;
        }
        if (isTeacher(currentUser.getRoleCode())) {
            Long teamId = requireTeacherTeamId(currentUser);
            if (requestedTeamId != null && !teamId.equals(requestedTeamId)) {
                throw new BusinessException(ResultCode.FORBIDDEN, "教师只能查看所属分队的待审核稿件");
            }
            return teamId;
        }
        if (isTeamPromoter(currentUser.getRoleCode())) {
            Long teamId = requireAuditTeamId(currentUser);
            if (requestedTeamId != null && !teamId.equals(requestedTeamId)) {
                throw new BusinessException(ResultCode.FORBIDDEN, "分队宣传员只能查看所属分队的待审核稿件");
            }
            return teamId;
        }
        return -1L;
    }



    private void checkAuditTeamScope(CurrentUser currentUser, Long articleId) {
        if (!authProperties.isEnabled() || currentUser == null || isCenterAuditAdmin(currentUser.getRoleCode())) {
            return;
        }
        if (!isTeacher(currentUser.getRoleCode()) && !isTeamPromoter(currentUser.getRoleCode())) {
            return;
        }
        Long teacherTeamId = requireAuditTeamId(currentUser);
        Long articleTeamId = articleAuditMapper.selectArticleTeamId(articleId);
        if (articleTeamId == null || !teacherTeamId.equals(articleTeamId)) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前账号只能审核所属分队的稿件");
        }
    }

    private Long requireTeacherTeamId(CurrentUser currentUser) {
        return requireAuditTeamId(currentUser);
    }

    /**
     * System and center administrators are the escalation path for every
     * manual review stage. Other reviewers remain bound to explicit records.
     */
    private List<AuditPermission> resolveEffectiveAuditPermissions(CurrentUser currentUser) {
        if (!isCenterAuditAdmin(currentUser.getRoleCode())) {
            List<AuditPermission> permissions = auditPermissionService.getPermissionsByUserId(currentUser.getUserId());
            if (permissions == null) {
                return List.of();
            }
            return permissions.stream()
                    .filter(permission -> permission != null && permission.getAuditLevel() != null
                            && permission.getAuditLevel() >= MIN_AUDIT_STATUS
                            && permission.getAuditLevel() <= MAX_AUDIT_STATUS)
                    .toList();
        }

        List<AuditPermission> permissions = new ArrayList<>(MAX_AUDIT_STATUS);
        for (int level = MIN_AUDIT_STATUS; level <= MAX_AUDIT_STATUS; level++) {
            AuditPermission permission = new AuditPermission();
            permission.setUserId(currentUser.getUserId());
            permission.setAuditLevel(level);
            permission.setTargetTeamId(null);
            permissions.add(permission);
        }
        return permissions;
    }

    private Long requireAuditTeamId(CurrentUser currentUser) {
        Long teamId = currentUser.getTeamId();
        if (teamId == null) {
            throw new BusinessException(ResultCode.FORBIDDEN, "当前账号未绑定分队，无法审核稿件");
        }
        return teamId;
    }

    private boolean isCenterAuditAdmin(String roleCode) {
        return RoleCode.ADMIN.getCode().equals(roleCode)
            || RoleCode.SYSTEM_ADMIN.getCode().equals(roleCode)
            || LEGACY_SYSTEM_ADMIN_ROLE.equals(roleCode);
    }

    private boolean isTeacher(String roleCode) {
        return RoleCode.isTeacher(roleCode) || LEGACY_INSTRUCTOR_ROLE.equals(roleCode);
    }

    private boolean isTeamPromoter(String roleCode) {
        return RoleCode.PROPAGANDA_ADMIN.getCode().equals(roleCode)
            || RoleCode.STUDENT_ADMIN.getCode().equals(roleCode)
            || RoleCode.STUDENT_CAPTAIN.getCode().equals(roleCode)
            || RoleCode.DEPARTMENT_ADMIN.getCode().equals(roleCode);
    }

    private int nextStatus(Integer fromStatus, Integer action) {
        if (action == ACTION_PASS) {
            return fromStatus >= MAX_AUDIT_STATUS ? APPROVED_STATUS : fromStatus + 1;
        }
        if (action == ACTION_RETURN) {
            return RETURNED_STATUS;
        }
        if (action == ACTION_REJECT) {
            return REJECTED_STATUS;
        }
        throw new BusinessException(ResultCode.BAD_REQUEST, "审核动作只能是 1、2 或 3");
    }

    private void sendAuditNotification(Long articleId, Integer action, Integer toStatus, Long auditorId, boolean notifyRelatedAuditors) {
        if (!notifyRelatedAuditors) {
            return;
        }
        Long authorId = articleAuditMapper.selectArticleAuthorId(articleId);
        String articleTitle = articleAuditMapper.selectArticleTitle(articleId);
        if (articleId == null || !StringUtils.hasText(articleTitle)) {
            return;
        }

        UserVO auditorVo = userMapper.selectUserVoById(auditorId);
        String auditorIdentity = buildAuditorIdentity(auditorVo);

        Set<Long> receiverIds = new LinkedHashSet<>();
        if (authorId != null) {
            receiverIds.add(authorId);
        }
        articleAuditMapper.selectAuditParticipantIds(articleId).stream()
                .filter(id -> id != null && !id.equals(auditorId))
                .forEach(receiverIds::add);

        String title = auditNotificationTitle(action, toStatus, auditorIdentity);
        String content = auditNotificationContent(action, toStatus, articleTitle, auditorIdentity);

        receiverIds.forEach(receiverId -> notificationService.createNotification(
                receiverId,
                title,
                content,
                "ARTICLE_AUDIT",
                articleId
        ));

        java.util.Map<String, String> wechatParams = new java.util.HashMap<>();
        wechatParams.put("thing1", articleTitle.length() > 20 ? articleTitle.substring(0, 17) + "..." : articleTitle);
        wechatParams.put("phrase2", action == ACTION_PASS ? "审核通过" : (action == ACTION_RETURN ? "退回修改" : "审核驳回"));
        String wechatDetail = buildWechatDetail(action, toStatus, auditorIdentity);
        wechatParams.put("thing3", wechatDetail.length() > 20 ? wechatDetail.substring(0, 17) + "..." : wechatDetail);
        wechatParams.put("time3", java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

        applicationEventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatNotifyEvent(
                this,
                cn.edu.hebtu.publicity.entity.enums.WechatNotifyType.AUDIT_RESULT,
                receiverIds,
                wechatParams,
                "/pages/article/detail?id=" + articleId
        ));

        if ((action == ACTION_PASS && toStatus < APPROVED_STATUS)
                || (action == ACTION_RETURN && ArticleStatus.isManualReviewing(toStatus))) {
            Long articleTeamId = articleAuditMapper.selectArticleTeamId(articleId);
            List<Long> nextAuditorIds = auditPermissionMapper.selectUserIdsByLevelAndTeam(toStatus, articleTeamId);

            if (nextAuditorIds != null && !nextAuditorIds.isEmpty()) {
                String nextStageText = ArticleStatus.statusText(toStatus);
                String nextTitle = "有新的待审核稿件 (" + nextStageText + ")";
                String flowAction = action == ACTION_PASS ? "审核通过，已流转至" : "退回至";
                String nextContent = "稿件《" + articleTitle + "》已被" + auditorIdentity + flowAction
                        + nextStageText + "阶段，请及时登录系统进行处理。";

                nextAuditorIds.forEach(nextAuditorId -> notificationService.createNotification(
                        nextAuditorId,
                        nextTitle,
                        nextContent,
                        "ARTICLE_AUDIT_TODO",
                        articleId
                ));

                java.util.Map<String, String> nextWechatParams = new java.util.HashMap<>();
                nextWechatParams.put("thing1", articleTitle.length() > 20 ? articleTitle.substring(0, 17) + "..." : articleTitle);
                nextWechatParams.put("phrase2", "待审核");
                nextWechatParams.put("thing3", nextContent.length() > 20 ? nextContent.substring(0, 17) + "..." : nextContent);
                nextWechatParams.put("time3", java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));

                applicationEventPublisher.publishEvent(new cn.edu.hebtu.publicity.event.WechatNotifyEvent(
                        this,
                        cn.edu.hebtu.publicity.entity.enums.WechatNotifyType.AUDIT_RESULT,
                        new LinkedHashSet<>(nextAuditorIds),
                        nextWechatParams,
                        "/pages/article/detail?id=" + articleId
                ));
            }
        }
    }

    private String buildAuditorIdentity(UserVO auditorVo) {
        if (auditorVo == null) {
            return "系统";
        }
        String roleName = StringUtils.hasText(auditorVo.getRoleName()) ? auditorVo.getRoleName() : "";
        String nickname = StringUtils.hasText(auditorVo.getNickname()) ? auditorVo.getNickname() : auditorVo.getUsername();
        if (StringUtils.hasText(roleName) && StringUtils.hasText(nickname)) {
            return roleName + " " + nickname;
        }
        if (StringUtils.hasText(nickname)) {
            return nickname;
        }
        return "系统";
    }

    private String buildWechatDetail(Integer action, Integer toStatus, String auditorIdentity) {
        if (action == ACTION_PASS && toStatus == APPROVED_STATUS) {
            return auditorIdentity + "通过，三审三校已完成";
        }
        if (action == ACTION_PASS) {
            return auditorIdentity + "通过，流转至" + ArticleStatus.statusText(toStatus);
        }
        if (action == ACTION_RETURN) {
            return toStatus == RETURNED_STATUS
                    ? auditorIdentity + "退回投稿人修改"
                    : auditorIdentity + "退回至" + ArticleStatus.statusText(toStatus);
        }
        return auditorIdentity + "驳回";
    }

    private String auditNotificationTitle(Integer action, Integer toStatus, String auditorIdentity) {
        if (action == ACTION_PASS && toStatus == APPROVED_STATUS) {
            return auditorIdentity + " 审核通过，三审三校已完成";
        }
        if (action == ACTION_PASS) {
            return auditorIdentity + " 审核通过，流转至" + ArticleStatus.statusText(toStatus);
        }
        if (action == ACTION_RETURN) {
            return toStatus == RETURNED_STATUS
                    ? auditorIdentity + " 退回投稿人修改"
                    : auditorIdentity + " 退回至" + ArticleStatus.statusText(toStatus);
        }
        return auditorIdentity + " 审核驳回";
    }

    private String auditNotificationContent(Integer action, Integer toStatus, String articleTitle, String auditorIdentity) {
        if (action == ACTION_PASS && toStatus == APPROVED_STATUS) {
            return "你的稿件《" + articleTitle + "》已被" + auditorIdentity + "审核通过，已完成三审三校，可以发布。";
        }
        if (action == ACTION_PASS) {
            return "你的稿件《" + articleTitle + "》已被" + auditorIdentity + "审核通过，已流转至" + ArticleStatus.statusText(toStatus) + "阶段。";
        }
        if (action == ACTION_RETURN) {
            if (toStatus == RETURNED_STATUS) {
                return "你的稿件《" + articleTitle + "》被" + auditorIdentity
                        + "退回修改，请根据审核意见调整后重新提交；重新提交后将从第一审重新开始三审三校。";
            }
            return "你的稿件《" + articleTitle + "》被" + auditorIdentity + "退回至"
                    + ArticleStatus.statusText(toStatus) + "阶段，将从该层级继续审核。";
        }
        return "你的稿件《" + articleTitle + "》被" + auditorIdentity + "驳回，未通过审核。";
    }
}
