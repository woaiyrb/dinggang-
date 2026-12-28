package cn.edu.hebtu.publicity.service.impl;

import cn.edu.hebtu.publicity.security.RichTextSafety;
import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;
import org.jsoup.select.NodeTraversor;
import org.jsoup.select.NodeVisitor;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class HtmlReviewTextCleaner {
   private static final Pattern HIDDEN_STYLE = Pattern.compile("(?:^|;)(?:display:none|visibility:(?:hidden|collapse)|content-visibility:hidden|opacity:0(?:\\.0+)?)(?:!important)?(?:;|$)");
   private static final Pattern INVISIBLE_CHARACTER = Pattern.compile("[\\u00AD\\u180E\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u206F\\uFEFF]");
   private static final Pattern CONTROL_CHARACTER = Pattern.compile("[\\p{Cc}&&[^\\n\\t]]");
   private static final Pattern HORIZONTAL_WHITESPACE = Pattern.compile("[\\p{Zs}\\t\\x0B\\f]+");
   private static final Pattern SPACE_AROUND_LINE_BREAK = Pattern.compile(" *\\n *");
   private static final Pattern REPEATED_LINE_BREAK = Pattern.compile("\\n{2,}");
   private static final String REMOVED_ELEMENTS = String.join(",", "script", "style", "noscript", "template", "iframe", "object", "embed", "svg", "math", "canvas", "form", "input", "textarea", "select", "option", "button", "link", "meta", "base", "head", "picture", "source", "video", "audio", "track");
   private static final Set<String> BLOCK_TAGS = Set.of("address", "article", "aside", "blockquote", "dd", "details", "dialog", "div", "dl", "dt", "fieldset", "figcaption", "figure", "footer", "h1", "h2", "h3", "h4", "h5", "h6", "header", "hr", "li", "main", "nav", "ol", "p", "pre", "section", "summary", "table", "tbody", "td", "tfoot", "th", "thead", "tr", "ul");

   public String sanitizeStoredHtml(String html) {
      return RichTextSafety.sanitize(html);
   }

   public String toReviewText(String html) {
      if (!StringUtils.hasText(html)) {
         return "";
      } else {
         Document document = Jsoup.parseBodyFragment(html);
         document.select(REMOVED_ELEMENTS).remove();
         document.select("[hidden]").remove();
         document.select("[aria-hidden]").stream().filter((element) -> "true".equalsIgnoreCase(element.attr("aria-hidden").trim())).toList().forEach(Node::remove);
         document.select("[style]").stream().filter(this::isHiddenByInlineStyle).toList().forEach(Node::remove);
         final StringBuilder output = new StringBuilder();
         NodeTraversor.traverse(new NodeVisitor() {
            public void head(Node node, int depth) {
               if (node instanceof TextNode textNode) {
                  output.append(textNode.getWholeText());
               } else {
                  if (node instanceof Element element) {
                     String tag = element.normalName();
                     if ("br".equals(tag) || HtmlReviewTextCleaner.BLOCK_TAGS.contains(tag)) {
                        HtmlReviewTextCleaner.appendLineBreak(output);
                     }
                  }

               }
            }

            public void tail(Node node, int depth) {
               if (node instanceof Element element) {
                  if (HtmlReviewTextCleaner.BLOCK_TAGS.contains(element.normalName())) {
                     HtmlReviewTextCleaner.appendLineBreak(output);
                  }
               }

            }
         }, document.body());
         return this.normalizeVisibleText(output.toString());
      }
   }

   public String normalizeVisibleText(String text) {
      if (!StringUtils.hasText(text)) {
         return "";
      } else {
         String normalized = Normalizer.normalize(text, Form.NFC).replace("\r\n", "\n").replace('\r', '\n');
         normalized = INVISIBLE_CHARACTER.matcher(normalized).replaceAll("");
         normalized = CONTROL_CHARACTER.matcher(normalized).replaceAll("");
         normalized = HORIZONTAL_WHITESPACE.matcher(normalized).replaceAll(" ");
         normalized = SPACE_AROUND_LINE_BREAK.matcher(normalized).replaceAll("\n");
         normalized = REPEATED_LINE_BREAK.matcher(normalized).replaceAll("\n");
         return normalized.trim();
      }
   }

   private boolean isHiddenByInlineStyle(Element element) {
      String compactStyle = element.attr("style").toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
      return HIDDEN_STYLE.matcher(compactStyle).find();
   }

   private static void appendLineBreak(StringBuilder output) {
      if (output.length() > 0 && output.charAt(output.length() - 1) != '\n') {
         output.append('\n');
      }

   }
}
