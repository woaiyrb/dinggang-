package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.entity.dto.PdfManualRequest;
import cn.edu.hebtu.publicity.entity.dto.SortRequest;
import cn.edu.hebtu.publicity.entity.pojo.AuthUserPO;
import cn.edu.hebtu.publicity.entity.pojo.BusPdfManual;
import cn.edu.hebtu.publicity.entity.pojo.PdfAttachment;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualStatsVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualVO;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AttachmentMapper;
import cn.edu.hebtu.publicity.mapper.PdfManualMapper;
import cn.edu.hebtu.publicity.mapper.TeamMapper;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.FileStorageService;
import cn.edu.hebtu.publicity.service.IPdfManualService;
import cn.edu.hebtu.publicity.service.PdfAccessPolicy;
import cn.edu.hebtu.publicity.service.SafeUploadResourceService;
import cn.edu.hebtu.publicity.utils.UploadFileValidator;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import lombok.Generated;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PdfManualServiceImpl implements IPdfManualService {
   private static final int DEFAULT_PAGE_NO = 1;
   private static final int DEFAULT_PAGE_SIZE = 5;
   private static final int MAX_PAGE_SIZE = 100;
   private static final String BIZ_TYPE = "PDF_MANUAL";
   private static final String COVER_BIZ_TYPE = "PDF_MANUAL_COVER";
   private final PdfManualMapper pdfManualMapper;
   private final AttachmentMapper attachmentMapper;
   private final TeamMapper teamMapper;
   private final FileStorageService fileStorageService;
   private final PdfAccessPolicy accessPolicy;
   private final SafeUploadResourceService resources;

   public PageVO<PdfManualVO> pageManuals(Integer pageNo, Integer pageSize, String keyword, Long teamId, Integer status, String sort) {
      int safePageNo = this.normalizePageNo(pageNo);
      int safePageSize = this.normalizePageSize(pageSize);
      int offset = (safePageNo - 1) * safePageSize;
      String cleanKeyword = this.normalizeText(keyword);
      String safeSort = this.normalizeSort(sort);
      Long currentUserId = (Long)UserContext.getCurrentUserId().orElse(null);
      PdfAccessPolicy.ReadScope scope = this.accessPolicy.readScope();
      List<PdfManualVO> manuals = this.pdfManualMapper.selectPage(scope, cleanKeyword, teamId, status, safeSort, currentUserId, offset, safePageSize);
      this.fillListPreviewFields(manuals);
      return new PageVO<PdfManualVO>(manuals, safePageNo, safePageSize, this.pdfManualMapper.countPage(scope, cleanKeyword, teamId, status));
   }

   public PdfManualStatsVO stats() {
      this.accessPolicy.requireActor();
      return PdfManualStatsVO.builder().totalCount(this.pdfManualMapper.countAll()).publishedCount(this.pdfManualMapper.countPublished()).draftCount(this.pdfManualMapper.countDraft()).totalFileSize(this.pdfManualMapper.sumFileSize()).build();
   }

   public PageVO<PdfManualVO> pagePublishedByTeam(Long teamId, Integer pageNo, Integer pageSize, String keyword, String sort) {
      this.requireId(teamId);
      this.validateTeam(teamId);
      return this.pagePublished(teamId, pageNo, pageSize, keyword, sort);
   }

   public PageVO<PdfManualVO> pagePublished(Long teamId, Integer pageNo, Integer pageSize, String keyword, String sort) {
      int safePageNo = this.normalizePageNo(pageNo);
      int safePageSize = this.normalizePageSize(pageSize);
      int offset = (safePageNo - 1) * safePageSize;
      String cleanKeyword = this.normalizeText(keyword);
      String safeSort = this.normalizeSort(sort);
      Long currentUserId = (Long)UserContext.getCurrentUserId().orElse(null);
      List<PdfManualVO> manuals = teamId == null ? this.pdfManualMapper.selectPage(PdfAccessPolicy.ReadScope.publishedOnly(), cleanKeyword, (Long)null, 1, safeSort, currentUserId, offset, safePageSize) : this.pdfManualMapper.selectPublishedByTeam(teamId, cleanKeyword, safeSort, currentUserId, offset, safePageSize);
      this.fillListPreviewFields(manuals);
      return new PageVO<PdfManualVO>(manuals, safePageNo, safePageSize, teamId == null ? this.pdfManualMapper.countPage(PdfAccessPolicy.ReadScope.publishedOnly(), cleanKeyword, (Long)null, 1) : this.pdfManualMapper.countPublishedByTeam(teamId, cleanKeyword));
   }

   public PageVO<PdfManualVO> pageMine(Long userId, Integer pageNo, Integer pageSize, Integer status) {
      this.requireId(userId);
      if (!Objects.equals(userId, this.accessPolicy.requireActor().getId())) {
         throw new BusinessException(ResultCode.FORBIDDEN, "Only your own PDF list is available");
      } else {
         int safePageNo = this.normalizePageNo(pageNo);
         int safePageSize = this.normalizePageSize(pageSize);
         int offset = (safePageNo - 1) * safePageSize;
         List<PdfManualVO> manuals = this.pdfManualMapper.selectMine(userId, status, userId, offset, safePageSize);
         this.fillListPreviewFields(manuals);
         return new PageVO<PdfManualVO>(manuals, safePageNo, safePageSize, this.pdfManualMapper.countMine(userId, status));
      }
   }

   @Transactional
   public IdResponseVO create(PdfManualRequest request) {
      AuthUserPO actor = this.accessPolicy.requireActor();
      PdfManualRequest safeRequest = this.requireRequest(request);
      this.validateManualRequest(safeRequest);
      Integer status = safeRequest.getStatus() == null ? 0 : safeRequest.getStatus();
      if (this.isAuditStatus(status)) {
         this.accessPolicy.requireAudit(actor, safeRequest.getTeamId());
      }

      PdfAttachment attachment = this.requireOwnedAttachment(safeRequest.getFileUrl(), actor.getId(), (Long)null);
      BusPdfManual manual = new BusPdfManual();
      manual.setManualName(safeRequest.getManualName().trim());
      manual.setFileUrl(attachment.getFileUrl());
      manual.setCoverUrl(this.normalizeText(safeRequest.getCoverUrl()));
      manual.setTeamId(safeRequest.getTeamId());
      manual.setArticleId(safeRequest.getArticleId());
      manual.setSortOrder(safeRequest.getSortOrder() == null ? 0 : safeRequest.getSortOrder());
      manual.setStatus(status);
      manual.setRejectReason(status == 2 ? this.normalizeText(safeRequest.getRejectReason()) : null);
      manual.setIsDeleted(0);
      manual.setUploaderId(actor.getId());
      this.checkWritten(this.pdfManualMapper.insert(manual));
      this.bindAttachment(attachment, actor.getId(), manual.getId());
      return new IdResponseVO(manual.getId());
   }

   @Transactional
   public IdResponseVO createFromUpload(MultipartFile file, MultipartFile cover, PdfManualRequest request) {
      AuthUserPO actor = this.accessPolicy.requireActor();
      PdfManualRequest safeRequest = request == null ? new PdfManualRequest() : request;
      Long teamId = safeRequest.getTeamId() == null ? actor.getTeamId() : safeRequest.getTeamId();
      this.validateTeam(teamId);
      boolean hasCover = cover != null && !cover.isEmpty();
      if (hasCover) {
         this.validateCoverFile(cover);
      }

      FileStorageService.UploadResult uploadResult = this.fileStorageService.uploadPdf(file);
      FileStorageService.UploadResult coverUploadResult = null;
      if (hasCover) {
         coverUploadResult = this.fileStorageService.upload(cover, "PDF_MANUAL_COVER");
      }

      BusPdfManual manual = new BusPdfManual();
      manual.setManualName(this.resolveManualName(safeRequest.getManualName(), uploadResult.originalName()));
      manual.setFileUrl(uploadResult.fileUrl());
      manual.setCoverUrl(coverUploadResult == null ? null : coverUploadResult.fileUrl());
      manual.setTeamId(teamId);
      manual.setArticleId(safeRequest.getArticleId());
      manual.setSortOrder(safeRequest.getSortOrder() == null ? 0 : safeRequest.getSortOrder());
      manual.setStatus(0);
      manual.setRejectReason((String)null);
      manual.setIsDeleted(0);
      manual.setUploaderId(actor.getId());
      this.checkWritten(this.pdfManualMapper.insert(manual));
      this.checkWritten(this.attachmentMapper.insert(uploadResult.fileName(), uploadResult.originalName(), "application/pdf", uploadResult.fileUrl(), uploadResult.fileSize(), uploadResult.storageKey(), "PDF_MANUAL", manual.getId(), manual.getUploaderId()));
      if (coverUploadResult != null) {
         this.checkWritten(this.attachmentMapper.insert(coverUploadResult.fileName(), coverUploadResult.originalName(), UploadFileValidator.storedMimeType(coverUploadResult.fileName()), coverUploadResult.fileUrl(), coverUploadResult.fileSize(), coverUploadResult.storageKey(), "PDF_MANUAL_COVER", manual.getId(), manual.getUploaderId()));
      }

      return new IdResponseVO(manual.getId());
   }

   @Transactional
   public void update(Long id, PdfManualRequest request) {
      this.updateInternal(id, request, false);
   }

   @Transactional
   public void updateFromUser(Long id, PdfManualRequest request) {
      this.updateInternal(id, request, true);
   }

   private void updateInternal(Long id, PdfManualRequest request, boolean fromUser) {
      this.requireId(id);
      AuthUserPO actor = this.accessPolicy.requireActor();
      PdfManualRequest safeRequest = this.requireRequest(request);
      BusPdfManual existing = this.requireExisting(this.pdfManualMapper.selectByIdForUpdate(id));
      boolean manager = this.accessPolicy.canManage(actor, existing.getUploaderId());
      if (fromUser && !Objects.equals(actor.getId(), existing.getUploaderId())) {
         throw new BusinessException(ResultCode.FORBIDDEN, "Only your own PDF can be edited here");
      } else {
         if (fromUser && safeRequest.getTeamId() == null) {
            safeRequest.setTeamId(actor.getTeamId());
         }

         if (!manager) {
            this.accessPolicy.requireAudit(actor, existing.getTeamId());
            if (!this.onlyAuditFields(safeRequest, existing) || !this.isAuditStatus(safeRequest.getStatus())) {
               throw new BusinessException(ResultCode.FORBIDDEN, "Reviewer may only change audit status and reason");
            }
         }

         Integer requestedStatus = fromUser ? null : safeRequest.getStatus();
         if (this.isAuditStatusChange(requestedStatus, existing.getStatus())) {
            this.accessPolicy.requireAudit(actor, existing.getTeamId());
         }

         String newUrl = this.resolveUpdatedText(safeRequest.getFileUrl(), existing.getFileUrl());
         boolean fileChanged = !Objects.equals(newUrl, existing.getFileUrl());
         PdfAttachment replacement = fileChanged ? this.requireOwnedAttachment(newUrl, actor.getId(), id) : null;
         if (!fileChanged) {
            this.requireBoundAttachment(existing.getFileUrl(), id);
         }

         existing.setManualName(this.resolveUpdatedText(safeRequest.getManualName(), existing.getManualName()));
         existing.setFileUrl(newUrl);
         if (safeRequest.getCoverUrl() != null) {
            existing.setCoverUrl(this.normalizeText(safeRequest.getCoverUrl()));
         }

         if (safeRequest.getTeamId() != null) {
            existing.setTeamId(safeRequest.getTeamId());
         }

         if (safeRequest.getArticleId() != null) {
            existing.setArticleId(safeRequest.getArticleId());
         }

         if (safeRequest.getSortOrder() != null) {
            existing.setSortOrder(safeRequest.getSortOrder());
         }

         if (requestedStatus != null) {
            existing.setStatus(requestedStatus);
         }

         if (!fromUser && safeRequest.getRejectReason() != null) {
            existing.setRejectReason(this.normalizeText(safeRequest.getRejectReason()));
         }

         if (Integer.valueOf(1).equals(existing.getStatus())) {
            existing.setRejectReason((String)null);
         }

         this.validateManualRequest(existing);
         if (replacement != null) {
            this.bindAttachment(replacement, actor.getId(), id);
         }

         this.checkWritten(this.pdfManualMapper.update(existing));
      }
   }

   private boolean onlyAuditFields(PdfManualRequest request, BusPdfManual existing) {
      return (request.getManualName() == null || Objects.equals(this.normalizeText(request.getManualName()), existing.getManualName())) && (request.getFileUrl() == null || Objects.equals(this.normalizeText(request.getFileUrl()), existing.getFileUrl())) && (request.getCoverUrl() == null || Objects.equals(this.normalizeText(request.getCoverUrl()), existing.getCoverUrl())) && (request.getTeamId() == null || Objects.equals(request.getTeamId(), existing.getTeamId())) && (request.getArticleId() == null || Objects.equals(request.getArticleId(), existing.getArticleId())) && (request.getSortOrder() == null || Objects.equals(request.getSortOrder(), existing.getSortOrder()));
   }

   public PdfManualVO getManual(Long id) {
      this.requireId(id);
      PdfManualVO manual = this.pdfManualMapper.selectVoById(id, (Long)UserContext.getCurrentUserId().orElse(null));
      if (manual == null) {
         throw this.notFound();
      } else {
         this.accessPolicy.requireRead(manual.getStatus(), manual.getUploaderId(), manual.getTeamId());
         this.fillRegisteredFile(manual);
         return manual;
      }
   }

   public PdfManualVO getPublishedManual(Long id) {
      this.requireId(id);
      PdfManualVO manual = this.pdfManualMapper.selectVoById(id, (Long)UserContext.getCurrentUserId().orElse(null));
      if (manual != null && Integer.valueOf(1).equals(manual.getStatus())) {
         this.fillRegisteredFile(manual);
         return manual;
      } else {
         throw this.notFound();
      }
   }

   public IPdfManualService.PdfManualFile getManualFile(Long id) {
      PdfManualVO manual = this.getManual(id);
      PdfAttachment attachment = this.requireBoundAttachment(manual.getFileUrl(), id);
      return new IPdfManualService.PdfManualFile(this.resources.readPdf(attachment.getStorageKey()), this.resolvePdfFileName(attachment.getOriginalName(), manual.getManualName()));
   }

   public IPdfManualService.PdfManualFile getPublishedManualFileByStorageKey(String storageKey) {
      this.resources.canonicalUrl(storageKey);
      PdfAttachment attachment = this.uniqueAttachment(this.attachmentMapper.selectPdfRegistrationsByStorageKey(storageKey));
      if (Objects.equals(storageKey, attachment.getStorageKey()) && "PDF_MANUAL".equals(attachment.getBizType()) && attachment.getBizId() != null) {
         BusPdfManual manual = this.requireExisting(this.pdfManualMapper.selectById(attachment.getBizId()));
         if (Integer.valueOf(1).equals(manual.getStatus()) && Objects.equals(manual.getFileUrl(), attachment.getFileUrl())) {
            PdfAttachment byUrl = this.requireBoundAttachment(manual.getFileUrl(), manual.getId());
            if (!Objects.equals(byUrl.getId(), attachment.getId())) {
               throw this.notFound();
            } else {
               return new IPdfManualService.PdfManualFile(this.resources.readPdf(attachment.getStorageKey()), this.resolvePdfFileName(attachment.getOriginalName(), manual.getManualName()));
            }
         } else {
            throw this.notFound();
         }
      } else {
         throw this.notFound();
      }
   }

   private PdfAttachment requireOwnedAttachment(String fileUrl, Long userId, Long manualId) {
      PdfAttachment attachment = this.uniqueAttachment(this.attachmentMapper.selectPdfRegistrationsByUrlForUpdate(this.normalizeText(fileUrl)));
      this.validateRegistration(attachment);
      boolean unbound = attachment.getBizId() == null && (attachment.getBizType() == null || attachment.getBizType().isEmpty() || "PDF_MANUAL".equals(attachment.getBizType()) || "attachment".equals(attachment.getBizType()) || "user-attachment".equals(attachment.getBizType()));
      boolean current = manualId != null && manualId.equals(attachment.getBizId()) && "PDF_MANUAL".equals(attachment.getBizType());
      if (Objects.equals(userId, attachment.getUploaderId()) && (unbound || current)) {
         this.requireUniqueStorageKey(attachment);
         this.resources.readPdf(attachment.getStorageKey());
         return attachment;
      } else {
         throw new BusinessException(ResultCode.FORBIDDEN, "PDF attachment is not available to this uploader");
      }
   }

   private PdfAttachment requireBoundAttachment(String fileUrl, Long manualId) {
      if (!StringUtils.hasText(fileUrl)) {
         throw this.notFound();
      } else {
         PdfAttachment attachment = this.uniqueAttachment(this.attachmentMapper.selectPdfRegistrationsByUrl(fileUrl));
         this.validateRegistration(attachment);
         if ("PDF_MANUAL".equals(attachment.getBizType()) && Objects.equals(manualId, attachment.getBizId())) {
            this.requireUniqueStorageKey(attachment);
            return attachment;
         } else {
            throw this.notFound();
         }
      }
   }

   private void requireUniqueStorageKey(PdfAttachment attachment) {
      PdfAttachment byKey = this.uniqueAttachment(this.attachmentMapper.selectPdfRegistrationsByStorageKey(attachment.getStorageKey()));
      if (!Objects.equals(attachment.getId(), byKey.getId())) {
         throw this.notFound();
      }
   }

   private void validateRegistration(PdfAttachment attachment) {
      if (!"application/pdf".equals(attachment.getFileType()) || !Objects.equals(this.resources.canonicalUrl(attachment.getStorageKey()), attachment.getFileUrl())) {
         throw this.notFound();
      }
   }

   private PdfAttachment uniqueAttachment(List<PdfAttachment> registrations) {
      if (registrations != null && registrations.size() == 1 && ((PdfAttachment)registrations.get(0)).getId() != null) {
         return (PdfAttachment)registrations.get(0);
      } else {
         throw this.notFound();
      }
   }

   private void bindAttachment(PdfAttachment attachment, Long uploaderId, Long manualId) {
      if (manualId == null) {
         throw new BusinessException(ResultCode.CONFLICT, "PDF registration failed");
      } else {
         this.checkWritten(this.attachmentMapper.bindOwnedPdf(attachment, uploaderId, manualId));
      }
   }

   private void checkWritten(int rows) {
      if (rows != 1) {
         throw new BusinessException(ResultCode.CONFLICT, "PDF changed; retry the request");
      }
   }

   private BusPdfManual requireExisting(BusPdfManual manual) {
      if (manual != null && !Integer.valueOf(1).equals(manual.getIsDeleted())) {
         return manual;
      } else {
         throw this.notFound();
      }
   }

   private BusinessException notFound() {
      return new BusinessException(ResultCode.NOT_FOUND, "PDF not found");
   }

   public void recordView(Long id) {
      this.requirePublishedManual(id);
      this.pdfManualMapper.increaseViewCount(id);
   }

   @Transactional
   public void likeManual(Long id, Long userId) {
      this.requirePublishedManual(id);
      this.requireUserId(userId);
      if (this.pdfManualMapper.countManualLike(id, userId) > 0L) {
         throw new BusinessException(ResultCode.CONFLICT, "不能重复点赞");
      } else {
         this.pdfManualMapper.insertManualLike(id, userId);
         this.pdfManualMapper.increaseLikeCount(id);
      }
   }

   @Transactional
   public void unlikeManual(Long id, Long userId) {
      this.requirePublishedManual(id);
      this.requireUserId(userId);
      int deletedRows = this.pdfManualMapper.deleteManualLike(id, userId);
      if (deletedRows > 0) {
         this.pdfManualMapper.decreaseLikeCount(id);
      }

   }

   public void shareManual(Long id) {
      this.requirePublishedManual(id);
      this.pdfManualMapper.increaseShareCount(id);
   }

   @Transactional
   public void sort(SortRequest request) {
      AuthUserPO actor = this.accessPolicy.requireActor();
      if (request != null && request.getItems() != null) {
         List<BusPdfManual> changes = new ArrayList();

         for(SortRequest.Item item : request.getItems()) {
            if (item == null || item.getId() == null || item.getSortNo() == null) {
               throw new BusinessException(ResultCode.BAD_REQUEST, "Invalid sort item");
            }

            BusPdfManual manual = this.requireExisting(this.pdfManualMapper.selectByIdForUpdate(item.getId()));
            this.accessPolicy.requireManage(actor, manual.getUploaderId());
            manual.setSortOrder(item.getSortNo());
            changes.add(manual);
         }

         for(BusPdfManual manual : changes) {
            this.checkWritten(this.pdfManualMapper.update(manual));
         }

      } else {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Sort items required");
      }
   }

   @Transactional
   public void delete(Long id) {
      this.deleteInternal(id, false);
   }

   @Transactional
   public void deleteFromUser(Long id) {
      this.deleteInternal(id, true);
   }

   private void deleteInternal(Long id, boolean requireOwner) {
      this.requireId(id);
      AuthUserPO actor = this.accessPolicy.requireActor();
      BusPdfManual manual = this.requireExisting(this.pdfManualMapper.selectByIdForUpdate(id));
      this.accessPolicy.requireManage(actor, manual.getUploaderId());
      if (requireOwner && !Objects.equals(actor.getId(), manual.getUploaderId())) {
         throw new BusinessException(ResultCode.FORBIDDEN, "Only your own PDF can be deleted here");
      } else {
         this.checkWritten(this.pdfManualMapper.logicDeleteById(id));
      }
   }

   private boolean isAuditStatusChange(Integer requestedStatus, Integer currentStatus) {
      return requestedStatus != null && !requestedStatus.equals(currentStatus) ? this.isAuditStatus(requestedStatus) : false;
   }

   private boolean isAuditStatus(Integer status) {
      return status != null && (status == 1 || status == 2);
   }

   private void validateTeam(Long teamId) {
      if (teamId != null && this.teamMapper.selectById(teamId) == null) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Bound team not found");
      }
   }

   private PdfManualRequest requireRequest(PdfManualRequest request) {
      if (request == null) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "PDF params required");
      } else {
         return request;
      }
   }

   private void validateManualRequest(PdfManualRequest request) {
      if (!StringUtils.hasText(request.getManualName())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "manual_name required");
      } else if (!StringUtils.hasText(request.getFileUrl())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "file_url required");
      } else {
         this.validateTeam(request.getTeamId());
         Integer status = request.getStatus() == null ? 1 : request.getStatus();
         if (status != 0 && status != 1 && status != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "status must be 0, 1 or 2");
         } else if (status == 2 && !StringUtils.hasText(request.getRejectReason())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "reject_reason required");
         }
      }
   }

   private void validateManualRequest(BusPdfManual manual) {
      if (!StringUtils.hasText(manual.getManualName())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "manual_name required");
      } else if (!StringUtils.hasText(manual.getFileUrl())) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "file_url required");
      } else {
         this.validateTeam(manual.getTeamId());
         Integer status = manual.getStatus() == null ? 1 : manual.getStatus();
         if (status != 0 && status != 1 && status != 2) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "status must be 0, 1 or 2");
         } else if (status == 2 && !StringUtils.hasText(manual.getRejectReason())) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "reject_reason required");
         }
      }
   }

   private void validateCoverFile(MultipartFile cover) {
      if (UploadFileValidator.validate(cover) == UploadFileValidator.Format.PDF) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Only image cover files are supported");
      }
   }

   private String resolveManualName(String manualName, String fallback) {
      String value = this.normalizeText(manualName);
      return StringUtils.hasText(value) ? value : fallback.replaceFirst("(?i)\\.pdf$", "");
   }

   private String resolvePdfFileName(String originalName, String manualName) {
      String value = this.normalizeText(originalName);
      if (!StringUtils.hasText(value)) {
         value = this.normalizeText(manualName);
      }

      if (!StringUtils.hasText(value)) {
         value = "manual.pdf";
      }

      return value.toLowerCase().endsWith(".pdf") ? value : value + ".pdf";
   }

   private String resolveUpdatedText(String newValue, String existingValue) {
      String value = this.normalizeText(newValue);
      return StringUtils.hasText(value) ? value : existingValue;
   }

   private void requireId(Long id) {
      if (id == null || id <= 0L) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "ID required");
      }
   }

   private void requireUserId(Long userId) {
      if (userId == null || userId <= 0L) {
         throw new BusinessException(ResultCode.UNAUTHORIZED, "User required");
      }
   }

   private void requirePublishedManual(Long id) {
      this.requireId(id);
      if (this.pdfManualMapper.countPublishedManual(id) == 0L) {
         throw new BusinessException(ResultCode.NOT_FOUND, "PDF not found");
      }
   }

   private int normalizePageNo(Integer pageNo) {
      return pageNo != null && pageNo >= 1 ? pageNo : 1;
   }

   private int normalizePageSize(Integer pageSize) {
      return pageSize != null && pageSize >= 1 ? Math.min(pageSize, 100) : 5;
   }

   private void fillListPreviewFields(List<PdfManualVO> manuals) {
      if (manuals != null && !manuals.isEmpty()) {
         for(PdfManualVO manual : manuals) {
            try {
               this.fillRegisteredFile(manual);
            } catch (BusinessException var5) {
               manual.setFileUrl((String)null);
               manual.setOriginalName((String)null);
               manual.setFileSize((Long)null);
            }

            manual.setPreviewImages(Collections.emptyList());
            manual.setImageCount((Integer)null);
         }

      }
   }

   private void fillRegisteredFile(PdfManualVO manual) {
      PdfAttachment attachment = this.requireBoundAttachment(manual.getFileUrl(), manual.getId());
      manual.setFileUrl(this.resources.canonicalUrl(attachment.getStorageKey()));
      manual.setOriginalName(attachment.getOriginalName());
      manual.setFileSize(attachment.getFileSize());
   }

   private String normalizeText(String text) {
      return !StringUtils.hasText(text) ? null : text.trim();
   }

   private String normalizeSort(String sort) {
      String value = this.normalizeText(sort);
      if (!StringUtils.hasText(value)) {
         return "likes";
      } else {
         String var10000;
         switch (value.toLowerCase()) {
            case "latest":
            case "likes":
            case "comments":
               var10000 = value.toLowerCase();
               break;
            default:
               var10000 = "likes";
         }

         return var10000;
      }
   }

   @Generated
   public PdfManualServiceImpl(final PdfManualMapper pdfManualMapper, final AttachmentMapper attachmentMapper, final TeamMapper teamMapper, final FileStorageService fileStorageService, final PdfAccessPolicy accessPolicy, final SafeUploadResourceService resources) {
      this.pdfManualMapper = pdfManualMapper;
      this.attachmentMapper = attachmentMapper;
      this.teamMapper = teamMapper;
      this.fileStorageService = fileStorageService;
      this.accessPolicy = accessPolicy;
      this.resources = resources;
   }
}
