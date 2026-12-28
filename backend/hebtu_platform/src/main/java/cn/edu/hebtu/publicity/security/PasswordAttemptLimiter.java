package cn.edu.hebtu.publicity.security;

import cn.edu.hebtu.publicity.exception.BusinessException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import org.springframework.stereotype.Component;

@Component
public class PasswordAttemptLimiter {
   private static final int FAILURE_LIMIT = 10;
   private static final long WINDOW_NANOS;
   private static final long COOLDOWN_NANOS;
   private static final long SWEEP_INTERVAL_NANOS;
   private static final String RETRY_MESSAGE = "登录尝试较多，请稍后重试";
   private final Map<Object, State> knownAccounts;
   private final Map<Object, State> unknownAccounts;
   private final LongSupplier ticker;
   private final int knownCapacity;
   private final int unknownCapacity;
   private final Semaphore globalSlots;
   private long lastSweep;

   public PasswordAttemptLimiter() {
      this(System::nanoTime, 4096, 256, 16);
   }

   PasswordAttemptLimiter(LongSupplier ticker, int knownCapacity, int unknownCapacity, int globalCapacity) {
      this.knownAccounts = new HashMap();
      this.unknownAccounts = new HashMap();
      if (ticker != null && knownCapacity > 0 && unknownCapacity > 0 && globalCapacity > 0) {
         this.ticker = ticker;
         this.knownCapacity = knownCapacity;
         this.unknownCapacity = unknownCapacity;
         this.globalSlots = new Semaphore(globalCapacity);
         this.lastSweep = ticker.getAsLong();
      } else {
         throw new IllegalArgumentException("Invalid password verification capacity");
      }
   }

   public Attempt acquire(Long accountId, String username) {
      Object key = accountId == null ? unknownKey(username) : accountId;
      synchronized(this) {
         if (!this.globalSlots.tryAcquire()) {
            throw rejected();
         } else {
            Attempt var10000;
            try {
               long now = this.ticker.getAsLong();
               if (elapsed(now, this.lastSweep, SWEEP_INTERVAL_NANOS)) {
                  this.sweep(this.knownAccounts, now);
                  this.sweep(this.unknownAccounts, now);
                  this.lastSweep = now;
               }

               Map<Object, State> pool = accountId == null ? this.unknownAccounts : this.knownAccounts;
               int capacity = accountId == null ? this.unknownCapacity : this.knownCapacity;
               State state = (State)pool.get(key);
               if (state == null) {
                  if (pool.size() >= capacity) {
                     this.sweep(pool, now);
                  }

                  if (pool.size() >= capacity) {
                     throw rejected();
                  }

                  state = new State(now);
                  pool.put(key, state);
               }

               this.refreshWindow(state, now);
               if (state.cooling || state.failures + state.inFlight >= 10) {
                  throw rejected();
               }

               ++state.inFlight;
               state.lastTouched = now;
               var10000 = new Attempt(pool, key, state, state.generation);
            } catch (Error | RuntimeException ex) {
               this.globalSlots.release();
               throw ex;
            }

            return var10000;
         }
      }
   }

   private void refreshWindow(State state, long now) {
      if (state.cooling) {
         if (elapsed(now, state.cooldownStarted, COOLDOWN_NANOS)) {
            this.resetWindow(state, now);
         }
      } else if (elapsed(now, state.windowStarted, WINDOW_NANOS)) {
         this.resetWindow(state, now);
      }

   }

   private void resetWindow(State state, long now) {
      state.failures = 0;
      state.cooling = false;
      state.windowStarted = now;
      ++state.generation;
   }

   private void sweep(Map<Object, State> pool, long now) {
      pool.entrySet().removeIf((entry) -> {
         State state = (State)entry.getValue();
         return state.inFlight == 0 && elapsed(now, state.lastTouched, WINDOW_NANOS);
      });
   }

   private static boolean elapsed(long now, long start, long duration) {
      return now - start >= duration;
   }

   private static String unknownKey(String username) {
      String normalized = username == null ? "" : username.trim().toLowerCase(Locale.ROOT);

      try {
         byte[] digest = MessageDigest.getInstance("SHA-256").digest(normalized.getBytes(StandardCharsets.UTF_8));
         return HexFormat.of().formatHex(digest);
      } catch (NoSuchAlgorithmException ex) {
         throw new IllegalStateException("Required digest is unavailable", ex);
      }
   }

   private static BusinessException rejected() {
      return new BusinessException(429, "登录尝试较多，请稍后重试");
   }

   static {
      WINDOW_NANOS = TimeUnit.MINUTES.toNanos(5L);
      COOLDOWN_NANOS = TimeUnit.SECONDS.toNanos(60L);
      SWEEP_INTERVAL_NANOS = TimeUnit.MINUTES.toNanos(1L);
   }

   private static final class State {
      private long windowStarted;
      private long lastTouched;
      private long cooldownStarted;
      private long generation;
      private int failures;
      private int inFlight;
      private boolean cooling;

      private State(long now) {
         this.windowStarted = now;
         this.lastTouched = now;
      }
   }

   public final class Attempt implements AutoCloseable {
      private final Map<Object, State> pool;
      private final Object key;
      private final State state;
      private final long generation;
      private boolean successful;
      private boolean closed;

      private Attempt(Map<Object, State> pool, Object key, State state, long generation) {
         this.pool = pool;
         this.key = key;
         this.state = state;
         this.generation = generation;
      }

      public void succeeded() {
         synchronized(PasswordAttemptLimiter.this) {
            if (!this.closed && !this.successful) {
               this.successful = true;
               long now = PasswordAttemptLimiter.this.ticker.getAsLong();
               PasswordAttemptLimiter.this.resetWindow(this.state, now);
               this.state.lastTouched = now;
            }
         }
      }

      public void close() {
         synchronized(PasswordAttemptLimiter.this) {
            if (!this.closed) {
               this.closed = true;

               try {
                  long now = PasswordAttemptLimiter.this.ticker.getAsLong();
                  PasswordAttemptLimiter.this.refreshWindow(this.state, now);
                  --this.state.inFlight;
                  if (!this.successful && this.generation == this.state.generation) {
                     ++this.state.failures;
                     if (this.state.failures >= 10) {
                        this.state.cooling = true;
                        this.state.cooldownStarted = now;
                     }
                  }

                  this.state.lastTouched = now;
                  if (this.state.inFlight == 0 && this.state.failures == 0 && !this.state.cooling) {
                     this.pool.remove(this.key, this.state);
                  }
               } finally {
                  PasswordAttemptLimiter.this.globalSlots.release();
               }

            }
         }
      }
   }
}
