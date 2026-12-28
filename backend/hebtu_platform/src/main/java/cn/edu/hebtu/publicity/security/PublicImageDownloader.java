package cn.edu.hebtu.publicity.security;

import cn.edu.hebtu.publicity.config.WechatOfficialProperties;
import cn.edu.hebtu.publicity.exception.BusinessException;
import cn.edu.hebtu.publicity.result.ResultCode;
import cn.edu.hebtu.publicity.service.SafeUploadResourceService;
import cn.edu.hebtu.publicity.utils.ImageFileTypeDetector;
import cn.edu.hebtu.publicity.utils.UploadFileValidator;
import jakarta.annotation.PreDestroy;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.URI;
import java.net.UnknownHostException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.SynchronousQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;
import org.apache.http.HttpEntity;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.conn.DnsResolver;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.impl.conn.DefaultRoutePlanner;
import org.apache.http.impl.conn.DefaultSchemePortResolver;
import org.apache.http.impl.conn.SystemDefaultDnsResolver;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class PublicImageDownloader implements AutoCloseable {
   private static final long MAX_IMAGE_BYTES = 104857600L;
   private final SafeUploadResourceService uploads;
   private final WechatOfficialProperties properties;
   private final DnsResolver resolver;
   private final Supplier<Set<InetAddress>> localAddresses;
   private final ClientFactory clients;
   private final long maxImageBytes;
   private final Path temporaryDirectory;
   private final ThreadPoolExecutor workers;

   @Autowired
   public PublicImageDownloader(SafeUploadResourceService uploads, WechatOfficialProperties properties) {
      this(uploads, properties, SystemDefaultDnsResolver.INSTANCE, PublicImageDownloader::interfaceAddresses, PublicImageDownloader::newClient, 104857600L, (Path)null);
   }

   PublicImageDownloader(SafeUploadResourceService uploads, WechatOfficialProperties properties, DnsResolver resolver, Supplier<Set<InetAddress>> localAddresses, ClientFactory clients, long maxImageBytes, Path temporaryDirectory) {
      this.workers = new ThreadPoolExecutor(0, 8, 30L, TimeUnit.SECONDS, new SynchronousQueue(), (task) -> {
         Thread thread = new Thread(task, "public-image-download");
         thread.setDaemon(true);
         return thread;
      });
      if (uploads != null && properties != null && resolver != null && localAddresses != null && clients != null && maxImageBytes > 0L && maxImageBytes <= 104857600L) {
         this.uploads = uploads;
         this.properties = properties;
         this.resolver = resolver;
         this.localAddresses = localAddresses;
         this.clients = clients;
         this.maxImageBytes = maxImageBytes;
         this.temporaryDirectory = temporaryDirectory;
      } else {
         throw new IllegalArgumentException();
      }
   }

   public File download(String source) {
      URI target = this.resolve(source);
      String storageKey = this.localKey(target);
      int timeoutMillis = Math.max(1, Math.min(60, this.properties.getTimeoutSeconds())) * 1000;
      DownloadJob job = new DownloadJob();

      Future<File> future;
      try {
         future = this.workers.submit(() -> {
            File var5;
            try {
               job.checkActive();
               if (storageKey == null) {
                  this.validateRemote(target);
               }

               job.checkActive();
               var5 = storageKey == null ? this.downloadRemote(target, timeoutMillis, job) : this.downloadLocal(storageKey, job);
            } finally {
               if (job.abandoned.get()) {
                  job.deleteTemporaryFile();
               }

            }

            return var5;
         });
      } catch (RejectedExecutionException var10) {
         throw new BusinessException(429, "图片处理繁忙，请稍后重试");
      }

      try {
         return (File)future.get((long)timeoutMillis, TimeUnit.MILLISECONDS);
      } catch (InterruptedException var11) {
         job.abandon();
         future.cancel(true);
         Thread.currentThread().interrupt();
         throw unavailable();
      } catch (TimeoutException var12) {
         job.abandon();
         future.cancel(true);
         throw new BusinessException(ResultCode.BAD_REQUEST, "图片读取超时，请稍后重试");
      } catch (ExecutionException exception) {
         job.abandon();
         Throwable var9 = exception.getCause();
         if (var9 instanceof BusinessException business) {
            throw business;
         } else {
            throw unavailable();
         }
      }
   }

   private File downloadLocal(String storageKey, DownloadJob job) throws IOException {
      InputStream input = this.uploads.readImage(storageKey).getInputStream();

      File var4;
      try {
         var4 = this.copyImage(input, job);
      } catch (Throwable var7) {
         if (input != null) {
            try {
               input.close();
            } catch (Throwable var6) {
               var7.addSuppressed(var6);
            }
         }

         throw var7;
      }

      if (input != null) {
         input.close();
      }

      return var4;
   }

   private File downloadRemote(URI target, int timeoutMillis, DownloadJob job) throws IOException {
      HttpGet request = new HttpGet(target);
      request.setHeader("User-Agent", "Mozilla/5.0");
      request.setHeader("Accept-Encoding", "identity");
      job.request.set(request);
      job.checkActive();
      DnsResolver checkedResolver = (host) -> {
         job.checkResolvingActive();
         InetAddress[] addresses = this.resolvePublic(host);
         job.checkResolvingActive();
         return addresses;
      };
      CloseableHttpClient client = this.clients.create(checkedResolver, timeoutMillis);

      File var11;
      try {
         CloseableHttpResponse response = client.execute(request);

         try {
            label73: {
               int status = response.getStatusLine().getStatusCode();
               if (status >= 200 && status < 300) {
                  HttpEntity entity = response.getEntity();
                  if (entity != null && entity.getContentLength() <= this.maxImageBytes) {
                     InputStream input = entity.getContent();

                     try {
                        var11 = this.copyImage(input, job);
                     } catch (Throwable var16) {
                        if (input != null) {
                           try {
                              input.close();
                           } catch (Throwable var15) {
                              var16.addSuppressed(var15);
                           }
                        }

                        throw var16;
                     }

                     if (input != null) {
                        input.close();
                     }
                     break label73;
                  }

                  throw unavailable();
               }

               throw unavailable();
            }
         } catch (Throwable var17) {
            if (response != null) {
               try {
                  response.close();
               } catch (Throwable var14) {
                  var17.addSuppressed(var14);
               }
            }

            throw var17;
         }

         if (response != null) {
            response.close();
         }
      } catch (Throwable var18) {
         if (client != null) {
            try {
               client.close();
            } catch (Throwable var13) {
               var18.addSuppressed(var13);
            }
         }

         throw var18;
      }

      if (client != null) {
         client.close();
      }

      return var11;
   }

   private File copyImage(InputStream input, DownloadJob job) throws IOException {
      byte[] header = input.readNBytes(16);
      String detectedType = ImageFileTypeDetector.detect(header);
      if (detectedType == null) {
         throw unavailable();
      } else {
         String var10000;
         switch (detectedType) {
            case "image/jpeg" -> var10000 = ".jpg";
            case "image/png" -> var10000 = ".png";
            case "image/gif" -> var10000 = ".gif";
            case "image/webp" -> var10000 = ".webp";
            default -> throw unavailable();
         }

         String extension = var10000;
         job.checkActive();
         Path file = this.temporaryDirectory == null ? Files.createTempFile("wechat-upload-", extension) : Files.createTempFile(this.temporaryDirectory, "wechat-upload-", extension);
         job.temporary.set(file);
         boolean success = false;

         File var22;
         try {
            job.checkActive();
            long size = (long)header.length;
            if (size > this.maxImageBytes) {
               throw unavailable();
            }

            OutputStream output = Files.newOutputStream(file);

            try {
               output.write(header);
               byte[] buffer = new byte[8192];

               int length;
               while((length = input.read(buffer)) != -1) {
                  job.checkActive();
                  size += (long)length;
                  if (size > this.maxImageBytes) {
                     throw unavailable();
                  }

                  output.write(buffer, 0, length);
               }
            } catch (Throwable var18) {
               if (output != null) {
                  try {
                     output.close();
                  } catch (Throwable var17) {
                     var18.addSuppressed(var17);
                  }
               }

               throw var18;
            }

            if (output != null) {
               output.close();
            }

            job.checkActive();
            UploadFileValidator.Format format = UploadFileValidator.validate(new StoredImage(file, size));
            if (format == UploadFileValidator.Format.PDF) {
               throw unavailable();
            }

            job.checkActive();
            success = true;
            var22 = file.toFile();
         } finally {
            if (!success || job.abandoned.get()) {
               job.deleteTemporaryFile();
            }

         }

         return var22;
      }
   }

   private URI resolve(String source) {
      try {
         if (source == null) {
            throw unavailable();
         } else {
            source = source.trim();
            if (!source.isBlank() && !source.chars().anyMatch((character) -> character <= 32 || character == 127 || character == 92)) {
               URI value = URI.create(source);
               if (value.getRawFragment() != null) {
                  source = source.substring(0, source.indexOf(35));
                  value = URI.create(source);
               }

               if (value.getRawUserInfo() != null) {
                  throw unavailable();
               } else if (value.isAbsolute()) {
                  if (!"http".equalsIgnoreCase(value.getScheme()) && !"https".equalsIgnoreCase(value.getScheme())) {
                     throw unavailable();
                  } else {
                     return value;
                  }
               } else if (value.getRawAuthority() != null) {
                  throw unavailable();
               } else if (value.getRawPath() != null && value.getRawPath().startsWith("/uploads/")) {
                  return value;
               } else {
                  String base = this.properties.getPublicBaseUrl();
                  if (base != null && !base.isBlank()) {
                     String var10000 = base.replaceAll("/+$", "");
                     return URI.create(var10000 + (source.startsWith("/") ? "" : "/") + source);
                  } else {
                     throw unavailable();
                  }
               }
            } else {
               throw unavailable();
            }
         }
      } catch (IllegalArgumentException var4) {
         throw unavailable();
      }
   }

   private String localKey(URI target) {
      String path = target.getRawPath();
      if (path != null && path.startsWith("/uploads/") && target.getRawFragment() == null && target.getRawUserInfo() == null) {
         if (!target.isAbsolute() && target.getRawAuthority() == null) {
            return path.substring("/uploads/".length());
         } else {
            try {
               String base = this.properties.getPublicBaseUrl();
               if (base == null || base.isBlank()) {
                  return null;
               }

               URI origin = URI.create(base);
               if (origin.getRawUserInfo() != null || origin.getHost() == null) {
                  return null;
               }

               if (target.getScheme() != null && target.getHost() != null && target.getScheme().equalsIgnoreCase(origin.getScheme()) && target.getHost().equalsIgnoreCase(origin.getHost()) && effectivePort(target) == effectivePort(origin)) {
                  return path.substring("/uploads/".length());
               }
            } catch (IllegalArgumentException var5) {
            }

            return null;
         }
      } else {
         return null;
      }
   }

   private void validateRemote(URI target) {
      String scheme = target.getScheme();
      String host = target.getHost();
      if (scheme != null && (scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https")) && host != null && !host.isBlank() && target.getRawUserInfo() == null && target.getRawFragment() == null && host.indexOf(37) < 0 && effectivePort(target) >= 1 && effectivePort(target) <= 65535) {
         String name = stripBrackets(host).toLowerCase(Locale.ROOT);
         if (!name.equals("localhost") && !name.equals("localhost.") && !name.endsWith(".localhost") && !name.endsWith(".localhost.")) {
            if (name.indexOf(58) >= 0 || name.matches("[0-9.]+")) {
               try {
                  InetAddress address = InetAddress.getByName(name);
                  if (name.indexOf(58) >= 0 && address.getAddress().length != 16) {
                     throw unavailable();
                  }

                  requirePublic(address, (Set)this.localAddresses.get());
               } catch (UnknownHostException var6) {
                  throw unavailable();
               }
            }

         } else {
            throw unavailable();
         }
      } else {
         throw unavailable();
      }
   }

   InetAddress[] resolvePublic(String host) throws UnknownHostException {
      InetAddress[] addresses = this.resolver.resolve(stripBrackets(host));
      if (addresses != null && addresses.length != 0) {
         Set<InetAddress> local = (Set)this.localAddresses.get();

         for(InetAddress address : addresses) {
            requirePublic(address, local);
         }

         return addresses.clone();
      } else {
         throw new UnknownHostException("Image destination unavailable");
      }
   }

   private static void requirePublic(InetAddress address, Set<InetAddress> local) {
      if (address == null || local == null || local.contains(address) || !isPublicAddress(address)) {
         throw unavailable();
      }
   }

   static boolean isPublicAddress(InetAddress address) {
      byte[] bytes = address.getAddress();
      if (bytes.length == 4) {
         int a = Byte.toUnsignedInt(bytes[0]);
         int b = Byte.toUnsignedInt(bytes[1]);
         int c = Byte.toUnsignedInt(bytes[2]);
         return a != 0 && a != 10 && a != 127 && a < 224 && (a != 100 || b < 64 || b > 127) && (a != 169 || b != 254) && (a != 172 || b < 16 || b > 31) && (a != 192 || (b != 0 || c != 0 && c != 2) && (b != 31 || c != 196) && (b != 52 || c != 193) && (b != 88 || c != 99) && b != 168 && (b != 175 || c != 48)) && (a != 198 || b != 18 && b != 19 && (b != 51 || c != 100)) && (a != 203 || b != 0 || c != 113);
      } else if (bytes.length == 16 && (bytes[0] & 224) == 32) {
         int a = Byte.toUnsignedInt(bytes[0]);
         int b = Byte.toUnsignedInt(bytes[1]);
         int c = Byte.toUnsignedInt(bytes[2]);
         int d = Byte.toUnsignedInt(bytes[3]);
         return (a != 32 || b != 1 || (c & 254) != 0 && (c != 13 || d != 184)) && (a != 32 || b != 2) && (a != 63 || b != 254) && (a != 63 || b != 255 || (c & 240) != 0);
      } else {
         return false;
      }
   }

   static CloseableHttpClient newClient(DnsResolver checkedResolver, int timeoutMillis) {
      RequestConfig config = RequestConfig.custom().setConnectTimeout(timeoutMillis).setConnectionRequestTimeout(timeoutMillis).setSocketTimeout(timeoutMillis).build();
      return HttpClients.custom().setDnsResolver(checkedResolver).setDefaultRequestConfig(config).setRoutePlanner(new DefaultRoutePlanner(DefaultSchemePortResolver.INSTANCE)).disableRedirectHandling().disableAutomaticRetries().disableCookieManagement().disableAuthCaching().disableContentCompression().build();
   }

   private static Set<InetAddress> interfaceAddresses() {
      try {
         Set<InetAddress> result = new HashSet();
         Enumeration<NetworkInterface> interfaces = NetworkInterface.getNetworkInterfaces();
         if (interfaces != null) {
            for(NetworkInterface adapter : Collections.list(interfaces)) {
               result.addAll(Collections.list(adapter.getInetAddresses()));
            }
         }

         return result;
      } catch (IOException var4) {
         throw unavailable();
      }
   }

   private static int effectivePort(URI uri) {
      return uri.getPort() != -1 ? uri.getPort() : ("https".equalsIgnoreCase(uri.getScheme()) ? 443 : 80);
   }

   private static String stripBrackets(String host) {
      return host.startsWith("[") && host.endsWith("]") ? host.substring(1, host.length() - 1) : host;
   }

   private static BusinessException unavailable() {
      return new BusinessException(ResultCode.BAD_REQUEST, "图片地址无效或图片暂不可用");
   }

   @PreDestroy
   public void close() {
      this.workers.shutdownNow();
   }

   private static final class DownloadJob {
      private final AtomicBoolean abandoned = new AtomicBoolean();
      private final AtomicReference<HttpGet> request = new AtomicReference();
      private final AtomicReference<Path> temporary = new AtomicReference();

      private void checkActive() throws IOException {
         if (this.abandoned.get() || Thread.currentThread().isInterrupted()) {
            throw new IOException("Image download cancelled");
         }
      }

      private void checkResolvingActive() throws UnknownHostException {
         if (this.abandoned.get() || Thread.currentThread().isInterrupted()) {
            throw new UnknownHostException("Image download cancelled");
         }
      }

      private void abandon() {
         this.abandoned.set(true);
         HttpGet active = (HttpGet)this.request.get();
         if (active != null) {
            active.abort();
         }

         this.deleteTemporaryFile();
      }

      private void deleteTemporaryFile() {
         Path file = (Path)this.temporary.get();
         if (file != null) {
            try {
               Files.deleteIfExists(file);
            } catch (IOException var3) {
            }
         }

      }
   }

   private static record StoredImage(Path path, long size) implements MultipartFile {
      public String getName() {
         return "image";
      }

      public String getOriginalFilename() {
         return this.path.getFileName().toString();
      }

      public String getContentType() {
         return null;
      }

      public boolean isEmpty() {
         return this.size == 0L;
      }

      public long getSize() {
         return this.size;
      }

      public byte[] getBytes() throws IOException {
         return Files.readAllBytes(this.path);
      }

      public InputStream getInputStream() throws IOException {
         return Files.newInputStream(this.path);
      }

      public void transferTo(File target) throws IOException {
         Files.copy(this.path, target.toPath());
      }
   }

   @FunctionalInterface
   interface ClientFactory {
      CloseableHttpClient create(DnsResolver checkedResolver, int timeoutMillis);
   }
}
