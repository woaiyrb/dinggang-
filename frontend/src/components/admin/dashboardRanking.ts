import type { DashboardStats } from '@/api/content'

export type DashboardTeamSortKey =
  | 'team_name'
  | 'article_count'
  | 'published_count'
  | 'view_count'
  | 'like_count'
  | 'comment_count'
  | 'share_count'

export type DashboardSortOrder = 'asc' | 'desc'

export const dashboardTeamSortLabels: Record<DashboardTeamSortKey, string> = {
  team_name: '分队名称',
  article_count: '投稿数',
  published_count: '上稿数',
  view_count: '浏览量',
  like_count: '点赞数',
  comment_count: '评论数',
  share_count: '转发数',
}

const countValue = (value?: number) => {
  const count = Number(value ?? 0)
  return Number.isFinite(count) ? count : 0
}

export function sortDashboardTeams(
  items: DashboardStats['team_ranking'],
  sortKey: DashboardTeamSortKey = 'article_count',
  sortOrder: DashboardSortOrder = 'desc',
) {
  const direction = sortOrder === 'asc' ? 1 : -1
  return [...items].sort((left, right) => {
    const nameComparison = (left.team_name || '').localeCompare(right.team_name || '', 'zh-CN')
    const comparison = sortKey === 'team_name'
      ? nameComparison
      : countValue(left[sortKey]) - countValue(right[sortKey])
    return comparison * direction || nameComparison || left.team_id - right.team_id
  })
}
