package cn.edu.hebtu.publicity.service;

import cn.edu.hebtu.publicity.entity.vo.BackupRecordVO;
import cn.edu.hebtu.publicity.entity.vo.IdResponseVO;
import cn.edu.hebtu.publicity.entity.vo.PageVO;
import org.springframework.core.io.Resource;

public interface IBackupService {

    PageVO<BackupRecordVO> pageBackups(Integer pageNo, Integer pageSize);

    IdResponseVO exportBackup();

    Resource loadBackupFile(Long id);

    String resolveBackupFileName(Long id);

    void deleteBackup(Long id);
}
