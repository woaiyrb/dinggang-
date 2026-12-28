package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialDecisionRequest;
import cn.edu.hebtu.publicity.entity.dto.PracticeMaterialRequest;
import cn.edu.hebtu.publicity.entity.enums.RoleCode;
import cn.edu.hebtu.publicity.entity.pojo.PracticeMaterial;
import cn.edu.hebtu.publicity.entity.pojo.SysTeam;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialSummaryVO;
import cn.edu.hebtu.publicity.entity.vo.PracticeMaterialVO;
import cn.edu.hebtu.publicity.entity.vo.TeamVO;
import cn.edu.hebtu.publicity.entity.vo.UserVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.PracticeMaterialMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.mapper.TeacherStudentMapper;
import cn.edu.hebtu.publicity.mapper.UserMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.IPracticeMaterialService;
import cn.edu.hebtu.publicity.service.PermissionService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import lombok.RequiredArgsConstructor;
import org.jsoup.Jsoup;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
@RequiredArgsConstructor
public class PracticeMaterialServiceImpl implements IPracticeMaterialService {
    private static final Set<String> KINDS = Set.of("MICRO", "LIGHT");
    private static final Set<String> STATUSES = Set.of("PENDING", "ADOPTED", "REJECTED");
    private static final Pattern HTML_TAG = Pattern.compile("</?[a-z][^>]*(?:>|$)", Pattern.CASE_INSENSITIVE);
    private final PracticeMaterialMapper materialMapper;
    private final UserMapper userMapper;
    private final TeamMapper teamMapper;
    private final TeacherStudentMapper teacherStudentMapper;
    private final PermissionService permissionService;
    private final ObjectMapper objectMapper;

    @Override
    public List<TeamVO> listTeams() {
        UserVO author = requireAuthor(false);
        if (RoleCode.isTeacher(author.getRoleCode())) {
            return teacherStudentMapper.selectManagedTeams(author.getId(), author.getTeamId());
        }
        SysTeam team = author.getTeamId() == null ? null : teamMapper.selectById(author.getTeamId());
        if (team == null || !Integer.valueOf(1).equals(team.getStatus())) {
            return List.of();
        }
        TeamVO result = new TeamVO();
        result.setId(team.getId());
        result.setTeamName(team.getTeamName());
        result.setStatus(team.getStatus());
        return List.of(result);
    }

    @Override
    @Transactional
    public PracticeMaterialVO submit(PracticeMaterialRequest request) {
        // Locks the same user row used by teacher account edits: identity and team cannot change mid-submit.
        UserVO author = requireAuthor(true);
        PracticeMaterial material = normalize(request);
        material.setSubmissionHash(fingerprint(material, request.getTeamId()));
        PracticeMaterial previous = materialMapper.selectByAuthorAndKey(author.getId(), material.getSubmissionKey());
        if (previous != null) {
            return matching(previous, material.getSubmissionHash());
        }

        SysTeam team = resolveTeam(author, request.getTeamId());
        for (String url : readImages(material.getImageUrls())) {
            if (materialMapper.countOwnedImage(author.getId(), url) == 0) {
                throw new BusinessException(ResultCode.FORBIDDEN, "请使用本人上传且单张不超过 10MB 的 JPG、PNG、GIF 或 WebP 图片");
            }
        }
        material.setAuthorId(author.getId());
        material.setAuthorName(StringUtils.hasText(author.getNickname()) ? author.getNickname() : author.getUsername());
        material.setTeamId(team.getId());
        material.setTeamName(team.getTeamName());
        material.setStatus("PENDING");
        material.setVersion(0);
        material.setSubmittedTime(LocalDateTime.now());
        materialMapper.insertIdempotent(material);
        // The unique key and current locking read cover duplicate requests from concurrent connections.
        PracticeMaterial stored = materialMapper.selectByAuthorAndKeyForUpdate(author.getId(), material.getSubmissionKey());
        if (stored == null) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "素材保存失败，请重试");
        }
        return matching(stored, material.getSubmissionHash());
    }

    @Override
    public PageVO<PracticeMaterialVO> listMine(Integer pageNo, Integer pageSize, String kind, String status) {
        UserVO author = requireAuthor(false);
        return page(author.getId(), pageNo, pageSize, kind, status, null, null);
    }

    @Override
    public PracticeMaterialVO getMine(Long id) {
        UserVO author = requireAuthor(false);
        return toVO(requireMaterial(id, author.getId()));
    }

    @Override
    public PageVO<PracticeMaterialVO> listAdmin(Integer pageNo, Integer pageSize, String kind, String status,
            Long teamId, String keyword) {
        requireAdmin(false);
        return page(null, pageNo, pageSize, kind, status, teamId, keyword);
    }

    @Override
    public PracticeMaterialVO getAdmin(Long id) {
        requireAdmin(false);
        return toVO(requireMaterial(id, null));
    }

    @Override
    public PracticeMaterialSummaryVO summarize(String kind, Long teamId, String keyword) {
        requireAdmin(false);
        if (teamId != null) {
            requireId(teamId);
        }
        return materialMapper.summarize(null, filterValue(kind, KINDS, "素材类型"), null, teamId, cleanKeyword(keyword));
    }

    @Override
    @Transactional
    public PracticeMaterialVO decide(Long id, PracticeMaterialDecisionRequest request) {
        UserVO admin = requireAdmin(true);
        if (request == null || request.getVersion() == null || request.getVersion() < 0
                || !("ADOPTED".equals(request.getStatus()) || "REJECTED".equals(request.getStatus()))) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "请选择录用或不采编，并提供当前素材版本");
        }
        PracticeMaterial material = requireMaterial(id, null);
        if (Objects.equals(material.getStatus(), request.getStatus())) {
            return toVO(material);
        }
        if (!Objects.equals(material.getVersion(), request.getVersion())) {
            throw decisionConflict();
        }
        LocalDateTime decidedTime = LocalDateTime.now();
        if (materialMapper.decide(id, request.getStatus(), request.getVersion(), admin.getId(), decidedTime) != 1) {
            throw decisionConflict();
        }
        // Return the exact successful transition without a repeatable-read snapshot requery.
        material.setStatus(request.getStatus());
        material.setVersion(material.getVersion() + 1);
        material.setDecidedBy(admin.getId());
        material.setDecidedTime(decidedTime);
        return toVO(material);
    }

    private PageVO<PracticeMaterialVO> page(Long authorId, Integer pageNo, Integer pageSize,
            String kind, String status, Long teamId, String keyword) {
        String cleanKind = filterValue(kind, KINDS, "素材类型");
        String cleanStatus = filterValue(status, STATUSES, "素材状态");
        String cleanKeyword = cleanKeyword(keyword);
        if (teamId != null) {
            requireId(teamId);
        }
        int safePageNo = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int safePageSize = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 100);
        long offset = (long) (safePageNo - 1) * safePageSize;
        if (offset > Integer.MAX_VALUE) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "页码超出范围");
        }
        List<PracticeMaterialVO> items = materialMapper.selectPage(authorId, cleanKind, cleanStatus, teamId,
            cleanKeyword, (int) offset, safePageSize).stream().map(this::toVO).toList();
        return new PageVO<>(items, safePageNo, safePageSize,
            materialMapper.countPage(authorId, cleanKind, cleanStatus, teamId, cleanKeyword));
    }

    private UserVO requireAuthor(boolean lock) {
        UserVO author = currentUser(lock);
        if (!RoleCode.isStudent(author.getRoleCode()) && !RoleCode.isTeacher(author.getRoleCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅教师和学生账号可以提交或查看自己的实习素材");
        }
        return author;
    }

    private UserVO requireAdmin(boolean lock) {
        UserVO admin = currentUser(lock);
        // Legacy departmental/student admin aliases must not gain access to the entire material inbox.
        if (!"ADMIN".equals(admin.getRoleCode()) && !"SYSTEM_ADMIN".equals(admin.getRoleCode())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "仅系统管理员可以查看和处理素材收件箱");
        }
        permissionService.requireAdmin();
        return admin;
    }

    private UserVO currentUser(boolean lock) {
        Long userId = UserContext.requireCurrentUser().getUserId();
        UserVO user = userId == null ? null : lock
            ? materialMapper.selectAuthorForUpdate(userId) : userMapper.selectUserVoById(userId);
        if (user == null || !Integer.valueOf(1).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "账号不存在或已停用");
        }
        return user;
    }

    private SysTeam resolveTeam(UserVO author, Long requestedTeamId) {
        if (requestedTeamId != null) {
            requireId(requestedTeamId);
        }
        if (RoleCode.isStudent(author.getRoleCode())) {
            if (requestedTeamId != null && !Objects.equals(requestedTeamId, author.getTeamId())) {
                throw new BusinessException(ResultCode.FORBIDDEN, "学生只能向自己当前所属分队提交素材");
            }
            SysTeam team = author.getTeamId() == null ? null : materialMapper.selectTeamForUpdate(author.getTeamId());
            return requireEnabledTeam(team);
        }
        Long teamId = requestedTeamId != null ? requestedTeamId : author.getTeamId();
        if (teamId == null) {
            List<TeamVO> managed = teacherStudentMapper.selectManagedTeams(author.getId(), author.getTeamId());
            if (managed.size() == 1) {
                teamId = managed.get(0).getId();
            } else {
                throw new BusinessException(ResultCode.BAD_REQUEST, "请选择自己负责的分队后再提交");
            }
        }
        return requireEnabledTeam(teacherStudentMapper.selectManagedTeamForUpdate(author.getId(), author.getTeamId(), teamId));
    }

    private SysTeam requireEnabledTeam(SysTeam team) {
        if (team == null || !Integer.valueOf(1).equals(team.getStatus())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "请先绑定有效分队，或选择自己负责的分队后再提交");
        }
        return team;
    }

    private PracticeMaterial normalize(PracticeMaterialRequest request) {
        if (request == null) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "素材内容不能为空");
        }
        PracticeMaterial material = new PracticeMaterial();
        material.setKind(requireText(request.getKind(), 10, "素材类型"));
        filterValue(material.getKind(), KINDS, "素材类型");
        material.setTitle(requireText(request.getTitle(), 120, "素材标题"));
        material.setContent(requireText(request.getContent(), 20000, "素材正文"));
        material.setEventTime(requireText(request.getEventTime(), 100, "事件时间"));
        material.setEventLocation(requireText(request.getEventLocation(), 200, "事件地点"));
        material.setEventPeople(requireText(request.getEventPeople(), 300, "事件人物"));
        material.setEventDescription(requireText(request.getEventDescription(), 2000, "具体事件"));
        material.setSubmissionKey(requireText(request.getSubmissionKey(), 64, "提交标识"));
        List<String> images = normalizeImages(request.getImageUrls());
        if ("LIGHT".equals(material.getKind()) && images.isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "光影实习至少需要上传一张图片");
        }
        try {
            material.setImageUrls(objectMapper.writeValueAsString(images));
        } catch (Exception exception) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "素材图片保存失败");
        }
        return material;
    }

    private List<String> normalizeImages(List<String> urls) {
        if (urls == null) {
            return List.of();
        }
        if (urls.size() > 9) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "每份素材最多上传 9 张图片");
        }
        List<String> images = new ArrayList<>();
        for (String raw : urls) {
            String url = requireText(raw, 1000, "图片地址");
            try {
                URI uri = URI.create(url);
                boolean remote = ("https".equalsIgnoreCase(uri.getScheme()) || "http".equalsIgnoreCase(uri.getScheme()))
                    && StringUtils.hasText(uri.getHost());
                boolean local = uri.getScheme() == null && uri.getRawAuthority() == null && url.startsWith("/uploads/");
                String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);
                boolean imageExtension = List.of(".jpg", ".jpeg", ".png", ".gif", ".webp").stream().anyMatch(path::endsWith);
                if ((!remote && !local) || !imageExtension || uri.getUserInfo() != null || uri.getFragment() != null) {
                    throw new IllegalArgumentException();
                }
            } catch (IllegalArgumentException exception) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "图片地址无效，请重新上传");
            }
            if (images.contains(url)) {
                throw new BusinessException(ResultCode.BAD_REQUEST, "请勿重复选择同一张图片");
            }
            images.add(url);
        }
        return images;
    }

    private String fingerprint(PracticeMaterial material, Long requestedTeamId) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("kind", material.getKind());
        data.put("title", material.getTitle());
        data.put("content", material.getContent());
        data.put("event_time", material.getEventTime());
        data.put("event_location", material.getEventLocation());
        data.put("event_people", material.getEventPeople());
        data.put("event_description", material.getEventDescription());
        data.put("team_id", requestedTeamId);
        data.put("image_urls", material.getImageUrls());
        try {
            byte[] bytes = objectMapper.writeValueAsString(data).getBytes(StandardCharsets.UTF_8);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (Exception exception) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "素材提交校验失败");
        }
    }

    private PracticeMaterialVO matching(PracticeMaterial previous, String hash) {
        if (!Objects.equals(previous.getSubmissionHash(), hash)) {
            throw new BusinessException(ResultCode.CONFLICT, "提交标识已用于不同内容，请勿重复使用");
        }
        return toVO(previous);
    }

    private PracticeMaterial requireMaterial(Long id, Long authorId) {
        requireId(id);
        PracticeMaterial material = materialMapper.selectById(id, authorId);
        if (material == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "素材不存在或无权查看");
        }
        return material;
    }

    private PracticeMaterialVO toVO(PracticeMaterial material) {
        PracticeMaterialVO result = new PracticeMaterialVO();
        BeanUtils.copyProperties(material, result, "imageUrls");
        result.setImageUrls(readImages(material.getImageUrls()));
        return result;
    }

    private List<String> readImages(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception exception) {
            throw new BusinessException(ResultCode.INTERNAL_ERROR, "素材图片数据读取失败");
        }
    }

    private String requireText(String value, int maxLength, String label) {
        if (!StringUtils.hasText(value)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, label + "不能为空");
        }
        String text = value.trim().replace("\r\n", "\n").replace('\r', '\n');
        if (text.length() > maxLength || text.indexOf('\0') >= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, label + "不能超过 " + maxLength + " 字符或包含无效字符");
        }
        if (HTML_TAG.matcher(text).find() || !Jsoup.parseBodyFragment(text).body().children().isEmpty()) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "素材仅支持纯文本，请移除 HTML 标签");
        }
        return text;
    }

    private String filterValue(String value, Set<String> allowed, String label) {
        if (!StringUtils.hasText(value)) {
            return null;
        }
        String clean = value.trim();
        if (!allowed.contains(clean)) {
            throw new BusinessException(ResultCode.BAD_REQUEST, label + "无效");
        }
        return clean;
    }

    private String cleanKeyword(String keyword) {
        return StringUtils.hasText(keyword) ? requireText(keyword, 100, "关键词") : null;
    }

    private void requireId(Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "ID 必须为正整数");
        }
    }

    private BusinessException decisionConflict() {
        return new BusinessException(ResultCode.CONFLICT, "该素材已被其他管理员处理，请刷新后再操作");
    }
}
