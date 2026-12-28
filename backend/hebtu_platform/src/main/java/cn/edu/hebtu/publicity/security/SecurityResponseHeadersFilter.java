package cn.edu.hebtu.publicity.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.UrlPathHelper;

@Component
@Order(-2147483628)
public class SecurityResponseHeadersFilter extends OncePerRequestFilter {
   protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
      this.writeHeaders(request, response);
      filterChain.doFilter(request, response);
   }

   protected boolean shouldNotFilterErrorDispatch() {
      return false;
   }

   protected void doFilterNestedErrorDispatch(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
      this.writeHeaders(request, response);
      filterChain.doFilter(request, response);
   }

   private void writeHeaders(HttpServletRequest request, HttpServletResponse response) {
      response.setHeader("X-Content-Type-Options", "nosniff");
      String path = UrlPathHelper.defaultInstance.getPathWithinApplication(request);
      boolean api = path.equals("/admin") || path.startsWith("/admin/") || path.equals("/user") || path.startsWith("/user/") || path.equals("/mini") || path.startsWith("/mini/");
      if (api && (request.getHeader("Authorization") != null || path.contains("/auth/") || path.endsWith("/auth"))) {
         response.setHeader("Cache-Control", "no-store");
      }

   }
}
