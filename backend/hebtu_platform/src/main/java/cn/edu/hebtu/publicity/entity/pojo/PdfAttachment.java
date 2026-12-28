package cn.edu.hebtu.publicity.entity.pojo;

import lombok.Data;

@Data
public class PdfAttachment {
   private Long id;
   private String fileName;
   private String originalName;
   private String fileType;
   private String fileUrl;
   private Long fileSize;
   private String storageKey;
   private String bizType;
   private Long bizId;
   private Long uploaderId;
}
