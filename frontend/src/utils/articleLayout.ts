// Shared by TinyMCE and both sandboxed previews. Keep imported inline typography.
export const articleContentStyle = `
html { background: #fff; }
body { margin: 0; padding: 16px; box-sizing: border-box; }
.article-content { max-width: 760px; margin: 0 auto; color: #111827; font: 15px/1.75 'Microsoft YaHei', Arial, sans-serif; overflow-wrap: anywhere; }
body.article-content { max-width: 792px; }
.article-content, .article-content * { box-sizing: border-box; }
.article-content * { max-width: 100% !important; min-width: 0 !important; }
.article-content section, .article-content div, .article-content figure { flex-shrink: 1 !important; }
.article-content p { margin: 10px 0; }
.article-content h2 { margin: 18px 0 10px; font-size: 22px; line-height: 1.4; }
.article-content img, .article-content video { max-width: 100% !important; height: auto; }
.article-content svg { max-width: 100% !important; }
.article-content pre { white-space: pre-wrap; overflow-wrap: anywhere; }
.article-content table { width: 100%; table-layout: fixed; border-collapse: collapse; }
.article-content td, .article-content th { overflow-wrap: anywhere; }
.article-content blockquote { margin: 16px 0; padding: 10px 14px; border-left: 4px solid #9ca3af; background: #f9fafb; color: #4b5563; }
.article-content figcaption { min-height: 24px; color: #909399; font-size: 13px; text-align: center; }
.article-header { max-width: 760px; margin: 0 auto 24px; font: 15px/1.75 'Microsoft YaHei', Arial, sans-serif; overflow-wrap: anywhere; }
.article-header h1 { margin: 0 0 12px; font-size: 30px; line-height: 1.4; }
.article-header .summary { color: #64748b; }
.article-header .cover { display: block; width: 100%; max-height: 320px; object-fit: cover; margin-bottom: 24px; }
`

export const createArticleDocument = (content: string, header = '') =>
  `<!doctype html><html lang="zh-CN"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta http-equiv="Content-Security-Policy" content="default-src 'none'; img-src https: data:; style-src 'unsafe-inline'; font-src https: data:; base-uri 'none'; form-action 'none'"><style>${articleContentStyle}</style></head><body>${header ? `<header class="article-header">${header}</header>` : ''}<main class="article-content">${content}</main></body></html>`

// Sandboxed frames can have a different effective zoom from the parent page.
// Constrain the canvas to its measured host width as well as its own viewport.
export const fitArticleDocument = (document: string, width: number) =>
  width > 0 ? document.replace('</head>', `<style>body{width:${Math.floor(width)}px;max-width:100%}</style></head>`) : document
