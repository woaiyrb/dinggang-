/**
 * 秀米图片修复工具。
 * 秀米 CDN 有 Referer 防盗链，需要给 <img> 加 referrerpolicy="no-referrer" 才能正常加载。
 * 该工具从 Submission.vue 提取，供详情页、审核页等所有 v-html 渲染场景复用。
 */

const XIUMI_IMAGE_SOURCE_ATTRIBUTES = [
  'data-src',
  'data-original',
  'data-original-src',
  'data-actualsrc',
  'data-lazy-src',
  'data-echo',
  'data-url',
  'data-croporisrc',
  '_src',
  'src',
] as const

const XIUMI_HTTPS_IMAGE_HOST_PATTERN = /(^|\.)(xiumi\.us|xiumi\.us\.com|qpic\.cn|gtimg\.cn)$/i

const firstSrcsetUrl = (value: string) => value.split(',')[0]?.trim().split(/\s+/)[0] || ''

const normalizeXiumiImageUrl = (value: string) => {
  const source = value.trim()
  if (!source || /^(?:javascript|blob|file):/i.test(source)) return ''
  if (/^data:image\//i.test(source)) return source

  try {
    const url = new URL(source, 'https://xiumi.us/')
    if (url.protocol === 'http:' && XIUMI_HTTPS_IMAGE_HOST_PATTERN.test(url.hostname)) {
      url.protocol = 'https:'
    }
    return /^https?:$/i.test(url.protocol) ? url.toString() : ''
  } catch {
    return ''
  }
}

const resolveXiumiImageSource = (image: HTMLImageElement) => {
  const candidates = XIUMI_IMAGE_SOURCE_ATTRIBUTES.map(attribute => image.getAttribute(attribute) || '')
  candidates.push(firstSrcsetUrl(image.getAttribute('data-srcset') || ''))
  candidates.push(firstSrcsetUrl(image.getAttribute('srcset') || ''))

  for (const candidate of candidates) {
    const normalized = normalizeXiumiImageUrl(candidate)
    if (normalized) return normalized
  }
  return ''
}

/**
 * 给 HTML 容器内所有 <img> 补充 referrerpolicy="no-referrer"，
 * 修复秀米 CDN 防盗链导致的图片 403 问题。
 */
export function fixXiumiImages(container: HTMLElement): void {
  container.querySelectorAll<HTMLImageElement>('img').forEach(image => {
    const source = resolveXiumiImageSource(image)
    if (!source) return

    image.setAttribute('src', source)
    image.setAttribute('data-src', source)
    image.setAttribute('referrerpolicy', 'no-referrer')
    image.removeAttribute('crossorigin')
    image.removeAttribute('srcset')
    image.removeAttribute('data-srcset')
  })
}

/**
 * 传入 HTML 字符串，返回修复了图片 referrerpolicy 的 HTML 字符串。
 * 供 computed 属性直接使用。
 */
export function fixXiumiImagesHtml(html: string): string {
  if (!html) return html
  const container = document.createElement('div')
  container.innerHTML = html
  fixXiumiImages(container)
  return container.innerHTML
}
