package cn.edu.hebtu.publicity.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import cn.edu.hebtu.publicity.context.CurrentUser;
import cn.edu.hebtu.publicity.context.UserContext;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.mapper.AttachmentMapper;
import cn.edu.hebtu.publicity.service.FileStorageService;
import cn.edu.hebtu.publicity.utils.ImageFileTypeDetector;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.HexFormat;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class FileUploadImageTypeTest {
    @AfterEach
    void clear() {
        UserContext.clear();
    }

    @Test
    void recognizesFourImageContainersWithoutTrustingExtension() {
        assertEquals("image/jpeg", ImageFileTypeDetector.detect(HexFormat.of().parseHex("ffd8ffe00010")));
        assertEquals("image/png", ImageFileTypeDetector.detect(HexFormat.of().parseHex("89504e470d0a1a0a")));
        assertEquals("image/gif", ImageFileTypeDetector.detect("GIF87a".getBytes(StandardCharsets.US_ASCII)));
        assertEquals("image/gif", ImageFileTypeDetector.detect("GIF89a".getBytes(StandardCharsets.US_ASCII)));
        assertEquals("image/webp", ImageFileTypeDetector.detect("RIFF1234WEBPVP8 ".getBytes(StandardCharsets.US_ASCII)));
        assertNull(ImageFileTypeDetector.detect("<svg>".getBytes(StandardCharsets.US_ASCII)));
        assertNull(ImageFileTypeDetector.detect("RIFF1234WAVE".getBytes(StandardCharsets.US_ASCII)));
        assertNull(ImageFileTypeDetector.detect(new byte[] {(byte) 0xff}));
        assertNull(ImageFileTypeDetector.detect(null));
    }

    @Test
    void miniOctetStreamIsStoredAndReturnedAsCanonicalImageMime() {
        FileStorageService storage = mock(FileStorageService.class);
        AttachmentMapper attachments = mock(AttachmentMapper.class);
        when(storage.upload(any(), eq("mini-attachment"))).thenReturn(
            new FileStorageService.UploadResult("id.png", "phone.png", "/uploads/id.png", 8L, "id.png"));
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("STUDENT").build());
        MultipartFile file = new MockMultipartFile("file", "phone.png", "application/octet-stream",
            HexFormat.of().parseHex("89504e470d0a1a0a"));
        var result = new FileUploadServiceImpl(storage, attachments).upload(file, "mini-attachment");
        assertEquals("image/png", result.getFileType());
        verify(attachments).insert("id.png", "phone.png", "image/png", "/uploads/id.png", 8L,
            "id.png", "mini-attachment", null, 7L);
    }

    @Test
    void rejectsSpoofedImageMetadataAndDamagedFiles(@TempDir Path uploadRoot) {
        AttachmentMapper attachments = mock(AttachmentMapper.class);
        var service = new FileUploadServiceImpl(new LocalFileStorageServiceImpl(uploadRoot.toString()), attachments);
        var spoof = new MockMultipartFile("file", "image.jpg", "image/jpeg",
            "<html>fake</html>".getBytes(StandardCharsets.UTF_8));
        var damagedPdf = new MockMultipartFile("file", "file.pdf", "application/pdf",
            "%PDF".getBytes(StandardCharsets.US_ASCII));
        var damagedPng = new MockMultipartFile("file", "file.png", "image/png",
            HexFormat.of().parseHex("89504e470d0a1a0a"));
        for (var file : java.util.List.of(spoof, damagedPdf, damagedPng)) {
            assertEquals(400, assertThrows(BusinessException.class,
                () -> service.upload(file, "user-attachment")).getCode());
        }
        verifyNoInteractions(attachments);
    }

    @Test
    void rejectsMissingOrEmptyFilesBeforeRegistration(@TempDir Path uploadRoot) {
        AttachmentMapper attachments = mock(AttachmentMapper.class);
        var service = new FileUploadServiceImpl(new LocalFileStorageServiceImpl(uploadRoot.toString()), attachments);
        assertEquals(400, assertThrows(BusinessException.class,
            () -> service.upload(null, "user-attachment")).getCode());
        assertEquals(400, assertThrows(BusinessException.class,
            () -> service.upload(new MockMultipartFile("file", new byte[0]), "user-attachment")).getCode());
        verifyNoInteractions(attachments);
    }

    @Test
    void localStoragePreservesCompleteImageAfterMimeDetection(@TempDir Path uploadRoot) throws Exception {
        byte[] png = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/l9sAAAAASUVORK5CYII=");
        AttachmentMapper attachments = mock(AttachmentMapper.class);
        FileStorageService storage = new LocalFileStorageServiceImpl(uploadRoot.toString());
        UserContext.set(CurrentUser.builder().userId(7L).roleCode("STUDENT").build());
        var file = new MockMultipartFile("file", "phone.png", "application/octet-stream", png);

        var result = new FileUploadServiceImpl(storage, attachments).upload(file, "mini-attachment");

        assertEquals("image/png", result.getFileType());
        assertEquals(Long.valueOf(png.length), result.getFileSize());
        assertTrue(result.getUrl().startsWith("/uploads/mini-attachment/"));
        String storageKey = result.getUrl().substring("/uploads/".length());
        Path storedFile = uploadRoot.resolve(storageKey).normalize();
        assertTrue(storedFile.startsWith(uploadRoot));
        assertArrayEquals(png, Files.readAllBytes(storedFile));
        verify(attachments).insert(result.getFileName(), "phone.png", "image/png", result.getUrl(),
            Long.valueOf(png.length), storageKey, "mini-attachment", null, 7L);
    }
}
