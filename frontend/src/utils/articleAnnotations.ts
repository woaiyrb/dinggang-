import type { ArticleAnnotationInfo } from '@/api/content'

export const annotationPalette = [
  '#0ea5e9',
  '#22c55e',
  '#f97316',
  '#a855f7',
  '#eab308',
  '#ef4444',
]

type ResolvedAnnotationRange = {
  id: number
  start: number
  end: number
  color: string
}

export const getAnnotationQuote = (item: ArticleAnnotationInfo) => item.quote_text || item.quoteText || ''

export const getAnnotationUserName = (item: ArticleAnnotationInfo) =>
  item.user_name || item.userName || '匿名用户'

const toNumber = (value: unknown) => {
  const next = Number(value)
  return Number.isFinite(next) ? next : null
}

const hexToRgba = (hex: string, alpha: number) => {
  const normalized = hex.replace('#', '')
  if (normalized.length !== 6) return `rgba(14, 165, 233, ${alpha})`
  const value = Number.parseInt(normalized, 16)
  const red = (value >> 16) & 255
  const green = (value >> 8) & 255
  const blue = value & 255
  return `rgba(${red}, ${green}, ${blue}, ${alpha})`
}

const buildBackgroundImage = (colors: string[]) => {
  if (colors.length === 1) {
    return `linear-gradient(180deg, ${hexToRgba(colors[0], 0.18)} 0%, ${hexToRgba(colors[0], 0.18)} 100%)`
  }
  const step = 100 / colors.length
  const stops = colors.flatMap((color, index) => {
    const start = (index * step).toFixed(2)
    const end = ((index + 1) * step).toFixed(2)
    const rgba = hexToRgba(color, 0.2)
    return [`${rgba} ${start}%`, `${rgba} ${end}%`]
  })
  return `linear-gradient(180deg, ${stops.join(', ')})`
}

const buildUnderlineShadow = (colors: string[]) => {
  return colors
    .slice(0, 4)
    .map((color, index) => `inset 0 -${(index + 1) * 2}px 0 ${color}`)
    .join(', ')
}

const resolveAnnotationRanges = (plainText: string, annotations: ArticleAnnotationInfo[]) => {
  const nextSearchStart = new Map<string, number>()
  return annotations
    .map((item, index) => {
      const quote = getAnnotationQuote(item)
      const explicitStart = toNumber(item.start_offset ?? item.startOffset)
      const explicitEnd = toNumber(item.end_offset ?? item.endOffset)
      let start = explicitStart
      let end = explicitEnd

      if (start == null || end == null || end <= start || end > plainText.length) {
        const searchQuote = quote.trim()
        if (!searchQuote) return null
        const cursor = nextSearchStart.get(searchQuote) ?? 0
        const foundAt = plainText.indexOf(searchQuote, cursor)
        const fallbackFoundAt = foundAt >= 0 ? foundAt : plainText.indexOf(searchQuote)
        if (fallbackFoundAt < 0) return null
        start = fallbackFoundAt
        end = fallbackFoundAt + searchQuote.length
        nextSearchStart.set(searchQuote, end)
      }

      if (start == null || end == null || start < 0 || end <= start || start >= plainText.length) {
        return null
      }

      return {
        id: item.id,
        start,
        end: Math.min(end, plainText.length),
        color: annotationPalette[index % annotationPalette.length],
      } satisfies ResolvedAnnotationRange
    })
    .filter((item): item is ResolvedAnnotationRange => Boolean(item))
}

const createHighlightSpan = (documentRef: Document, text: string, activeRanges: ResolvedAnnotationRange[]) => {
  const span = documentRef.createElement('span')
  const colors = activeRanges.map(item => item.color)
  span.className = 'inline-annotation-highlight'
  span.dataset.annotationIds = activeRanges.map(item => String(item.id)).join(',')
  span.style.backgroundImage = buildBackgroundImage(colors)
  span.style.boxShadow = buildUnderlineShadow(colors)
  span.style.setProperty('--annotation-accent', colors[0] || annotationPalette[0])
  span.textContent = text
  return span
}

export const buildAnnotatedHtml = (html: string, annotations: ArticleAnnotationInfo[]) => {
  if (!html || !annotations.length) return html

  const container = document.createElement('div')
  container.innerHTML = html

  const plainText = container.textContent || ''
  if (!plainText) return html

  const ranges = resolveAnnotationRanges(plainText, annotations)
  if (!ranges.length) return html

  const walker = document.createTreeWalker(container, NodeFilter.SHOW_TEXT)
  const textNodes: Array<{ node: Text; start: number; end: number }> = []
  let cursor = 0

  while (walker.nextNode()) {
    const node = walker.currentNode as Text
    const value = node.nodeValue || ''
    const length = value.length
    textNodes.push({ node, start: cursor, end: cursor + length })
    cursor += length
  }

  textNodes.forEach(({ node, start, end }) => {
    const relatedRanges = ranges.filter(item => item.start < end && item.end > start)
    if (!relatedRanges.length || !node.parentNode) return

    const boundaries = Array.from(new Set([
      start,
      end,
      ...relatedRanges.flatMap(item => [Math.max(item.start, start), Math.min(item.end, end)]),
    ])).sort((left, right) => left - right)

    if (boundaries.length <= 2) {
      const active = relatedRanges.filter(item => item.start <= start && item.end >= end)
      if (!active.length) return
      node.parentNode.replaceChild(createHighlightSpan(document, node.nodeValue || '', active), node)
      return
    }

    const fragment = document.createDocumentFragment()
    const value = node.nodeValue || ''
    for (let index = 0; index < boundaries.length - 1; index += 1) {
      const segmentStart = boundaries[index]
      const segmentEnd = boundaries[index + 1]
      if (segmentEnd <= segmentStart) continue
      const text = value.slice(segmentStart - start, segmentEnd - start)
      if (!text) continue
      const active = relatedRanges.filter(item => item.start < segmentEnd && item.end > segmentStart)
      fragment.appendChild(active.length ? createHighlightSpan(document, text, active) : document.createTextNode(text))
    }

    node.parentNode.replaceChild(fragment, node)
  })

  return container.innerHTML
}

export const resolveSelectionDraft = (root: HTMLElement, selection: Selection | null) => {
  if (!selection || selection.isCollapsed || selection.rangeCount === 0) return null
  const range = selection.getRangeAt(0)
  if (!root.contains(range.commonAncestorContainer)) return null

  const rawText = selection.toString()
  const quoteText = rawText.replace(/\s+/g, ' ').trim()
  if (quoteText.length < 2) return null

  const prefixRange = document.createRange()
  prefixRange.selectNodeContents(root)
  prefixRange.setEnd(range.startContainer, range.startOffset)
  let startOffset = prefixRange.toString().length

  const suffixRange = document.createRange()
  suffixRange.selectNodeContents(root)
  suffixRange.setEnd(range.endContainer, range.endOffset)
  let endOffset = suffixRange.toString().length

  const leadingWhitespace = rawText.match(/^\s*/)?.[0].length ?? 0
  const trailingWhitespace = rawText.match(/\s*$/)?.[0].length ?? 0
  startOffset += leadingWhitespace
  endOffset -= trailingWhitespace

  if (endOffset <= startOffset) return null

  return {
    quoteText: quoteText.slice(0, 500),
    startOffset,
    endOffset,
  }
}
