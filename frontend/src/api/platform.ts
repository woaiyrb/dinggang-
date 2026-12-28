import { getData, postData } from './request'

export interface PageVO<T> {
  items: T[]
  page_no: number
  page_size: number
  total: number
}

export interface IdResponse {
  id: number
}

export interface TeamOption {
  id: number
  team_name?: string
  teamName?: string
  region?: string
  school_name?: string | null
}

export interface BackupRecord {
  id: number
  backup_name: string
  file_url?: string
  file_size: number
  backup_type: number
  status: number
  remark?: string
  gmt_create?: string
}

export interface DashboardStats {
  article_total: number
  team_total: number
  user_total: number
  approved_article_total?: number
  covered_school_total?: number
  view_total: number
  like_total: number
  comment_total: number
  favorite_total: number
  share_total?: number
  audit_pass_rate: number
  article_trend: Array<{ label: string; value: number }>
  status_distribution: Array<{ status: number; label: string; value: number }>
  team_ranking: Array<{
    team_id: number
    team_name: string
    region?: string | null
    school_name?: string | null
    article_count: number
    approved_count?: number
    like_count?: number
    comment_count?: number
    share_count?: number
  }>
  hot_articles: Array<{ article_id: number; title: string; team_name: string; view_count: number; interaction_count: number }>
}

export function listTeams() {
  return getData<PageVO<TeamOption>>('/admin/teams', { page_no: 1, page_size: 100 })
}

export function getDashboardStats(days: number) {
  return getData<DashboardStats>('/admin/dashboard/overview', { days })
}

export function listBackups(params: Record<string, unknown>) {
  return getData<PageVO<BackupRecord>>('/admin/backups', params)
}

export function exportBackup() {
  return postData<IdResponse>('/admin/backups')
}

export function deleteBackup(id: number) {
  return postData<null>(`/admin/backups/${id}/delete`)
}

export function backupDownloadUrl(id: number) {
  return `/admin/backups/${id}/download`
}

export function getUnreadNotificationCount() {
  return getData<{ count: number }>('/user/notifications/unread-count')
}
