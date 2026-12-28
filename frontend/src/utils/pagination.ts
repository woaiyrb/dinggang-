import type { PageResult } from '@/api/adminFoundation'

/** Load complete selector options even when the server caps each response page. */
export async function loadAllPages<T>(fetchPage: (pageNo: number) => Promise<PageResult<T>>): Promise<T[]> {
  const items: T[] = []
  let pageNo = 1
  while (true) {
    const page = await fetchPage(pageNo)
    items.push(...page.items)
    if (items.length >= page.total) return items
    if (!page.items.length) throw new Error('选项数据未加载完整，请重试')
    pageNo += 1
  }
}
