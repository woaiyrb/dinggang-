package cn.edu.hebtu.publicity.security;

import java.util.ArrayList;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.springframework.util.StringUtils;

public final class RichTextSafety {
   private static final String UNSAFE_ELEMENTS = String.join(",", "script", "noscript", "template", "iframe", "object", "embed", "form", "input", "textarea", "select", "option", "button", "link", "meta", "base");
   private static final Pattern INVISIBLE = Pattern.compile("[\\u00AD\\u180E\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF]");
   private static final Pattern UNSAFE_CSS = Pattern.compile("(?i)(?:expression\\s*\\(|url\\s*\\(\\s*['\"]?\\s*javascript:)");
   private static final Set<String> URL_ATTRIBUTES = Set.of("href", "src", "xlink:href", "action", "formaction", "poster");
   private static final Set<String> ANIMATION_TAGS = Set.of("animate", "set", "animatecolor", "animatetransform", "animatemotion");
   private static final Set<String> VISUAL_ATTRIBUTES = Set.of("x", "y", "x1", "y1", "x2", "y2", "dx", "dy", "cx", "cy", "r", "rx", "ry", "width", "height", "opacity", "fill-opacity", "stroke-opacity", "stroke-width", "stroke-dashoffset", "stroke-dasharray", "stroke-miterlimit", "font-size", "letter-spacing", "word-spacing", "transform", "d", "points", "viewbox", "color", "fill", "stroke");
   private static final Set<String> COLOR_ATTRIBUTES = Set.of("color", "fill", "stroke");
   private static final Pattern COLOR = Pattern.compile("(?i)(?:#[0-9a-f]{3,8}|[a-z][a-z-]{0,31}|(?:rgba?|hsla?|hwb|lab|lch|oklab|oklch)\\([0-9a-z.,%+\\-\\s/]*\\))");
   private static final Pattern LOCAL_PAINT = Pattern.compile("(?i)url\\(\\s*(['\"]?)#[\\p{L}\\p{N}_.:-]+\\1\\s*\\)");

   private RichTextSafety() {
   }

   public static String sanitize(String html) {
      if (!StringUtils.hasText(html)) {
         return "";
      } else {
         Document document = Jsoup.parseBodyFragment(html);
         document.outputSettings().prettyPrint(false);
         document.select(UNSAFE_ELEMENTS).remove();

         for(Element element : new ArrayList<>(document.getAllElements())) {
            if (ANIMATION_TAGS.contains(element.normalName()) && !isSafeVisualAnimation(element)) {
               element.remove();
            }
         }

         document.getAllElements().forEach(RichTextSafety::removeUnsafeAttributes);
         return document.body().html().trim();
      }
   }

   private static boolean isSafeVisualAnimation(Element element) {
      for(String reference : new String[]{"href", "xlink:href"}) {
         if (element.hasAttr(reference) && !isLocalFragment(element.attr(reference))) {
            return false;
         }
      }

      String target = element.attr("attributeName").trim().toLowerCase(Locale.ROOT);
      String tag = element.normalName();
      if ("animatemotion".equals(tag)) {
         if (!target.isEmpty() && !target.equals("transform")) {
            return false;
         } else {
            for(Element path : element.select("mpath")) {
               for(String reference : new String[]{"href", "xlink:href"}) {
                  if (path.hasAttr(reference) && !isLocalFragment(path.attr(reference))) {
                     return false;
                  }
               }
            }

            return true;
         }
      } else if (!VISUAL_ATTRIBUTES.contains(target)) {
         return false;
      } else if ("animatetransform".equals(tag) && !target.equals("transform")) {
         return false;
      } else if ("animatecolor".equals(tag) && !COLOR_ATTRIBUTES.contains(target)) {
         return false;
      } else {
         if (COLOR_ATTRIBUTES.contains(target)) {
            for(String attribute : new String[]{"values", "from", "to", "by"}) {
               if (element.hasAttr(attribute)) {
                  for(String value : element.attr(attribute).split(";", -1)) {
                     String color = value.trim();
                     if (!COLOR.matcher(color).matches() && !LOCAL_PAINT.matcher(color).matches()) {
                        return false;
                     }
                  }
               }
            }
         }

         return true;
      }
   }

   private static boolean isLocalFragment(String reference) {
      String value = reference.trim();
      return value.startsWith("#") && value.length() > 1 && value.substring(1).chars().noneMatch((c) -> Character.isWhitespace(c) || Character.isISOControl(c) || c == 35);
   }

   private static void removeUnsafeAttributes(Element element) {
      for(Attribute attribute : new ArrayList<>(element.attributes().asList())) {
         String key = attribute.getKey().toLowerCase(Locale.ROOT);
         String value = attribute.getValue();
         if (key.startsWith("on") || key.equals("srcdoc") || key.equals("style") && UNSAFE_CSS.matcher(value).find() || URL_ATTRIBUTES.contains(key) && isUnsafeUrl(value)) {
            element.removeAttr(attribute.getKey());
         }
      }

   }

   public static boolean isSafeNavigationUrl(String value) {
      String normalized = normalizeUrlForCheck(value);
      return !normalized.startsWith("javascript:") && !normalized.startsWith("vbscript:") && !normalized.startsWith("data:") && !normalized.startsWith("file:") && !normalized.startsWith("blob:");
   }

   private static String normalizeUrlForCheck(String value) {
      return INVISIBLE.matcher(value == null ? "" : value).replaceAll("").replaceAll("[\\p{Cc}\\p{Zs}\\s]+", "").toLowerCase(Locale.ROOT);
   }

   private static boolean isUnsafeUrl(String value) {
      String normalized = normalizeUrlForCheck(value);
      return normalized.startsWith("javascript:") || normalized.startsWith("vbscript:") || normalized.startsWith("data:text/html");
   }
}
