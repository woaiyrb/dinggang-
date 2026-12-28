package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.dto.PdfManualRequest;
import cn.edu.hebtu.publicity.entity.dto.SortRequest;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualStatsVO;
import cn.edu.hebtu.publicity.entity.vo.PdfManualVO;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

public interface IPdfManualService {
   PageVO<PdfManualVO> pageManuals(Integer pageNo, Integer pageSize, String keyword, Long teamId, Integer status, String sort);

   PageVO<PdfManualVO> pagePublishedByTeam(Long teamId, Integer pageNo, Integer pageSize, String keyword, String sort);

   PageVO<PdfManualVO> pagePublished(Long teamId, Integer pageNo, Integer pageSize, String keyword, String sort);

   PageVO<PdfManualVO> pageMine(Long userId, Integer pageNo, Integer pageSize, Integer status);

   PdfManualStatsVO stats();

   IdResponseVO create(PdfManualRequest request);

   IdResponseVO createFromUpload(MultipartFile file, MultipartFile cover, PdfManualRequest request);

   void update(Long id, PdfManualRequest request);

   void updateFromUser(Long id, PdfManualRequest request);

   PdfManualVO getManual(Long id);

   PdfManualVO getPublishedManual(Long id);

   PdfManualFile getManualFile(Long id);

   PdfManualFile getPublishedManualFileByStorageKey(String storageKey);

   void recordView(Long id);

   void likeManual(Long id, Long userId);

   void unlikeManual(Long id, Long userId);

   void shareManual(Long id);

   void sort(SortRequest request);

   void delete(Long id);

   void deleteFromUser(Long id);

   public static record PdfManualFile(Resource resource, String fileName) {
   }
}
