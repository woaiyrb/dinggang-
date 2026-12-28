package cn.edu.hebtu.publicity.utils;

import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Iterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.springframework.web.multipart.MultipartFile;

public final class UploadFileValidator {
   private static final long MAX_FILE_BYTES = 104857600L;
   private static final int MAX_SOURCE_EDGE = 65535;
   private static final long MAX_SOURCE_PIXELS = 200000000L;
   private static final int DECODE_EDGE = 1024;
   private static final Pattern PDF_END = Pattern.compile("startxref\\s+(\\d+)\\s+%%EOF\\s*$");

   private UploadFileValidator() {
   }

   public static Format validate(MultipartFile file) {
      if (file != null && !file.isEmpty() && file.getSize() > 0L && file.getSize() <= 104857600L) {
         long size = file.getSize();

         try {
            InputStream source = file.getInputStream();

            Format var18;
            try {
               ImageInputStream input = new MemoryCacheImageInputStream(source);

               try {
                  byte[] header = new byte[(int)Math.min(16L, size)];
                  input.readFully(header);
                  String imageType = ImageFileTypeDetector.detect(header);
                  Format format = null;

                  for(Format candidate : UploadFileValidator.Format.values()) {
                     if (candidate.mimeType().equals(imageType)) {
                        format = candidate;
                        break;
                     }
                  }

                  if (format == null && (new String(header, StandardCharsets.ISO_8859_1)).startsWith("%PDF-")) {
                     format = UploadFileValidator.Format.PDF;
                  }

                  if (format == null) {
                     throw invalidFile();
                  }

                  switch (format.ordinal()) {
                     case 0:
                        input.seek(size - 2L);
                        require(input.readUnsignedShort() == 65497);
                        validateRaster(input);
                        break;
                     case 1:
                        validatePng(input, size);
                        validateRaster(input);
                        break;
                     case 2:
                        input.seek(6L);
                        int screenWidth = input.readUnsignedByte() | input.readUnsignedByte() << 8;
                        int screenHeight = input.readUnsignedByte() | input.readUnsignedByte() << 8;
                        validateDimensions((long)screenWidth, (long)screenHeight);
                        input.seek(size - 1L);
                        require(input.readUnsignedByte() == 59);
                        validateRaster(input);
                        break;
                     case 3:
                        validateWebp(input, size);
                        break;
                     case 4:
                        validatePdf(input, size);
                  }

                  input.seek(size);
                  require(input.read() == -1);
                  var18 = format;
               } catch (Throwable var14) {
                  try {
                     input.close();
                  } catch (Throwable var13) {
                     var14.addSuppressed(var13);
                  }

                  throw var14;
               }

               input.close();
            } catch (Throwable var15) {
               if (source != null) {
                  try {
                     source.close();
                  } catch (Throwable var12) {
                     var15.addSuppressed(var12);
                  }
               }

               throw var15;
            }

            if (source != null) {
               source.close();
            }

            return var18;
         } catch (IllegalArgumentException | IOException exception) {
            throw new BusinessException(ResultCode.BAD_REQUEST, "Unsupported or damaged upload file", exception);
         }
      } else {
         throw invalidFile();
      }
   }

   public static String storedMimeType(String fileName) {
      for(Format format : UploadFileValidator.Format.values()) {
         if (fileName.endsWith(format.extension())) {
            return format.mimeType();
         }
      }

      throw invalidFile();
   }

   private static void validateRaster(ImageInputStream input) throws IOException {
      input.seek(0L);
      Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
      require(readers.hasNext());
      ImageReader reader = (ImageReader)readers.next();

      try {
         reader.setInput(input, false, true);
         int width = reader.getWidth(0);
         int height = reader.getHeight(0);
         validateDimensions((long)width, (long)height);
         ImageReadParam params = reader.getDefaultReadParam();
         int stepX = Math.max(1, (int)(((long)width + 1024L - 1L) / 1024L));
         int stepY = Math.max(1, (int)(((long)height + 1024L - 1L) / 1024L));
         params.setSourceSubsampling(stepX, stepY, 0, 0);
         BufferedImage decoded = reader.read(0, params);
         require(decoded != null);
         decoded.flush();
         require(reader.getNumImages(true) > 0);
      } finally {
         reader.dispose();
      }

   }

   private static void validatePng(ImageInputStream input, long size) throws IOException {
      long offset = 8L;
      boolean hasData = false;
      boolean first = true;

      while(offset + 12L <= size) {
         input.seek(offset);
         long length = Integer.toUnsignedLong(input.readInt());
         String type = ascii(input, 4);
         require(length <= size - offset - 12L);
         if (first) {
            require("IHDR".equals(type) && length == 13L);
            validateDimensions(Integer.toUnsignedLong(input.readInt()), Integer.toUnsignedLong(input.readInt()));
            first = false;
         }

         if ("IDAT".equals(type) && length > 0L) {
            hasData = true;
         }

         offset += length + 12L;
         if ("IEND".equals(type)) {
            require(length == 0L && hasData && offset == size);
            return;
         }
      }

      throw invalidFile();
   }

   private static void validateWebp(ImageInputStream input, long size) throws IOException {
      input.seek(4L);
      require(littleInt(input) + 8L == size);
      require("WEBP".equals(ascii(input, 4)));
      validateWebpChunks(input, 12L, size, false);
   }

   private static void validateWebpChunks(ImageInputStream input, long start, long end, boolean frame) throws IOException {
      long offset = start;
      boolean image = false;
      boolean animation = false;

      boolean extendedAnimation;
      long length;
      long data;
      for(extendedAnimation = false; offset + 8L <= end; offset = data + length + (length & 1L)) {
         input.seek(offset);
         String type = ascii(input, 4);
         length = littleInt(input);
         data = offset + 8L;
         require(length <= end - data);
         if ("VP8 ".equals(type)) {
            require(length > 10L);
            long tag = little24(input);
            require((tag & 1L) == 0L && tag >>> 5 <= length - 3L);
            require(input.readUnsignedByte() == 157 && input.readUnsignedByte() == 1 && input.readUnsignedByte() == 42);
            int width = input.readUnsignedByte() | input.readUnsignedByte() << 8;
            int height = input.readUnsignedByte() | input.readUnsignedByte() << 8;
            require((width & 16383) > 0 && (height & 16383) > 0);
            image = true;
         } else if ("VP8L".equals(type)) {
            require(length > 5L && input.readUnsignedByte() == 47);
            require(littleInt(input) >>> 29 == 0L);
            image = true;
         } else if ("VP8X".equals(type)) {
            require(!frame && offset == start && length == 10L);
            extendedAnimation = (input.readUnsignedByte() & 2) != 0;
         } else if ("ANIM".equals(type)) {
            require(!frame && extendedAnimation && length == 6L);
            animation = true;
         } else if ("ANMF".equals(type)) {
            require(!frame && extendedAnimation && animation && length >= 24L);
            validateWebpChunks(input, data + 16L, data + length, true);
            image = true;
         }
      }

      require(offset == end && image && (!extendedAnimation || animation));
   }

   private static void validatePdf(ImageInputStream input, long size) throws IOException {
      input.seek(0L);
      require(ascii(input, (int)Math.min(12L, size)).matches("(?s)%PDF-[12]\\.[0-9][\\r\\n].*"));
      input.seek(Math.max(0L, size - 8192L));
      String tail = ascii(input, (int)Math.min(8192L, size));
      Matcher end = PDF_END.matcher(tail);
      require(end.find());
      long xref = Long.parseLong(end.group(1));
      require(xref > 0L && xref < size);
      input.seek(xref);
      String index = ascii(input, (int)Math.min(8192L, size - xref));
      boolean table = index.matches("(?s)xref\\s+\\d+\\s+\\d+\\s+\\d{10}\\s+\\d{5}\\s+[nf].*") && tail.contains("trailer") && (tail.contains("/Root") || tail.contains("/Prev"));
      boolean stream = index.matches("(?s)\\d+\\s+\\d+\\s+obj\\b.*") && Pattern.compile("/Type\\s*/XRef\\b").matcher(index).find() && index.contains("stream") && (index.contains("/Root") || index.contains("/Prev")) && tail.contains("endstream") && tail.contains("endobj");
      require(table || stream);
   }

   private static long littleInt(ImageInputStream input) throws IOException {
      return Integer.toUnsignedLong(Integer.reverseBytes(input.readInt()));
   }

   private static long little24(ImageInputStream input) throws IOException {
      return (long)input.readUnsignedByte() | (long)input.readUnsignedByte() << 8 | (long)input.readUnsignedByte() << 16;
   }

   private static String ascii(ImageInputStream input, int length) throws IOException {
      byte[] bytes = new byte[length];
      input.readFully(bytes);
      return new String(bytes, StandardCharsets.ISO_8859_1);
   }

   private static void require(boolean condition) {
      if (!condition) {
         throw invalidFile();
      }
   }

   private static void validateDimensions(long width, long height) {
      if (width <= 0L || height <= 0L || width > 65535L || height > 65535L || width * height > 200000000L) {
         throw new BusinessException(ResultCode.BAD_REQUEST, "Image dimensions are invalid or exceed upload limits (65535 per side, 200000000 pixels total)");
      }
   }

   private static BusinessException invalidFile() {
      return new BusinessException(ResultCode.BAD_REQUEST, "Unsupported or damaged upload file");
   }

   public static enum Format {
      JPEG(".jpg", "image/jpeg"),
      PNG(".png", "image/png"),
      GIF(".gif", "image/gif"),
      WEBP(".webp", "image/webp"),
      PDF(".pdf", "application/pdf");

      private final String extension;
      private final String mimeType;

      private Format(String extension, String mimeType) {
         this.extension = extension;
         this.mimeType = mimeType;
      }

      public String extension() {
         return this.extension;
      }

      public String mimeType() {
         return this.mimeType;
      }

      // $FF: synthetic method
      private static Format[] $values() {
         return new Format[]{JPEG, PNG, GIF, WEBP, PDF};
      }
   }
}
