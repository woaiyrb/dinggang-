import request, { getData, postData, type ApiResult } from './request'

export interface PageResult<T> {
  items: T[]
  page_no: number
  page_size: number
  total: number
}

export interface IdResponse {
  id: number
}

export interface ArticleInfo {
  action_time?: string | null
  actionTime?: string | null
  id: number
  author_id?: number
  authorId?: number
  author_name?: string
  authorName?: string
  avatar_url?: string | null
  avatarUrl?: string | null
  author_avatar_url?: string | null
  authorAvatarUrl?: string | null
  role_code?: string | null
  roleCode?: string | null
  role_name?: string | null
  roleName?: string | null
  team_id?: number | null
  teamId?: number | null
  team_name?: string | null
  teamName?: string | null
  team_avatar_url?: string | null
  teamAvatarUrl?: string | null
  category_id?: number | null
  categoryId?: number | null
  category_code?: string | null
  categoryCode?: string | null
  category_name?: string | null
  categoryName?: string | null
  writing_tip?: string | null
  title: string
  summary?: string | null
  content?: string | null
  type?: number
  video_url?: string | null
  cover_url?: string | null
  wechat_article_url?: string | null
  wechatArticleUrl?: string | null
  official_article_url?: string | null
  officialArticleUrl?: string | null
  external_url?: string | null
  externalUrl?: string | null
  source_url?: string | null
  sourceUrl?: string | null
  original_url?: string | null
  originalUrl?: string | null
  publish_url?: string | null
  publishUrl?: string | null
  mp_url?: string | null
  mpUrl?: string | null
  video_duration_seconds?: number | null
  status?: number
  status_text?: string
  view_count?: number
  like_count?: number
  comment_count?: number
  favorite_count?: number
  share_count?: number
  liked?: boolean
  favorited?: boolean
  assets?: ArticleAssetInfo[]
  submitted_time?: string | null
  publish_time?: string | null
  gmt_create?: string
  gmt_modified?: string
}

export interface ArticleAssetInfo {
  id: number
  article_id?: number
  asset_type?: number
  url: string
  file_name?: string | null
  file_size?: number | null
  duration_seconds?: number | null
  sort_no?: number | null
  gmt_create?: string
}

export interface HomeStatInfo {
  label: string
  value: string
  trend: number
  icon: string
  color: string
  bg: string
}

export interface HomeCarouselSlideInfo {
  title?: string
  subtitle?: string
  image_url?: string
  imageUrl?: string
  sort_no?: number
  sortNo?: number
  enabled?: boolean
}

export interface HomeTeamRankInfo {
  team_id?: number
  teamId?: number
  team_name?: string
  teamName?: string
  region?: string | null
  school_name?: string | null
  schoolName?: string | null
  article_count?: number
  articleCount?: number
  approved_count?: number
  approvedCount?: number
  like_count?: number
  likeCount?: number
  comment_count?: number
  commentCount?: number
  share_count?: number
  shareCount?: number
}

export interface UserHomeInfo {
  stats: HomeStatInfo[]
  carousel_slides?: HomeCarouselSlideInfo[]
  carouselSlides?: HomeCarouselSlideInfo[]
  latest_posts: ArticleInfo[]
  hot_posts: ArticleInfo[]
  hot_tags: string[]
  notices: Array<{
    id: number
    title: string
    date: string
    content?: string | null
    biz_type?: string | null
    biz_id?: number | null
  }>
  featured_teams?: Array<{
    id?: number
    team_id?: number
    teamId?: number
    name?: string
    region?: string
    period?: string
    description?: string
    image_url?: string
    imageUrl?: string
    article_count?: number
    articleCount?: number
    like_count?: number
    likeCount?: number
  }>
  team_ranking?: HomeTeamRankInfo[]
  teamRanking?: HomeTeamRankInfo[]
}

export interface ArticleSaveRequest {
  id?: number | null
  title: string
  summary?: string
  content: string
  category_id: number | null
  type: number
  video_url?: string
  cover_url?: string
  video_duration_seconds?: number
  is_submit: boolean
  assets?: ArticleAssetRequest[]
}

export interface ArticleAssetRequest {
  asset_type: number
  url: string
  file_name?: string
  file_size?: number
  duration_seconds?: number
  sort_no?: number
}

export interface ArticleAssetUploadInfo {
  asset_type: number
  url: string
  file_name: string
  original_name: string
  file_size: number
  storage_key: string
}

export interface CategoryInfo {
  id: number
  category_name: string
  description?: string | null
  writing_tip?: string | null
  sort_no?: number | null
  status?: number
}

export interface TeamOptionInfo {
  id: number
  team_name: string
  teamName?: string
  avatar_url?: string | null
  avatarUrl?: string | null
  region_id?: number | null
  regionId?: number | null
  region?: string | null
  school_name?: string | null
  schoolName?: string | null
  banner_url?: string | null
  bannerUrl?: string | null
  cover_url?: string | null
  coverUrl?: string | null
  intro?: string | null
  instructor_id?: number | null
  instructorId?: number | null
  instructor_name?: string | null
  instructorName?: string | null
  status?: number
}

export interface TeamImageInfo {
  id: number
  url: string
  file_name?: string | null
  fileName?: string | null
  file_type?: string | null
  fileType?: string | null
  file_size?: number | null
  fileSize?: number | null
  gmt_create?: string
  gmtCreate?: string
}

export interface TeamAvatarUploadInfo {
  url: string
  file_name: string
  file_type: string | null
  file_size: number
}

export interface UserProfileInfo {
  id: number
  username: string
  nickname?: string | null
  avatar_url?: string | null
  avatarUrl?: string | null
  phone?: string | null
  role_id?: number | null
  roleId?: number | null
  role_code?: string | null
  roleCode?: string | null
  role_name?: string | null
  roleName?: string | null
  team_id?: number | null
  teamId?: number | null
  team_name?: string | null
  teamName?: string | null
  region_id?: number | null
  regionId?: number | null
  region_name?: string | null
  regionName?: string | null
  status?: number
  role_ids?: number[]
}

export interface CommentInfo {
  id: number
  article_id: number
  article_title?: string
  user_id?: number
  user_name?: string
  avatar_url?: string | null
  parent_id?: number | null
  content: string
  status?: number
  status_text?: string
  like_count?: number
  gmt_create?: string
  gmt_modified?: string
}

export interface LatestCommentInfo {
  id: number
  article_id: number
  article_title?: string
  user_id?: number
  user_name?: string
  avatar_url?: string | null
  team_id?: number | null
  team_name?: string | null
  content: string
  like_count?: number
  gmt_create?: string
}

export interface NotificationInfo {
  id: number
  user_id: number
  title: string
  content: string
  biz_type?: string
  biz_id?: number | null
  team_id?: number | null
  team_name?: string | null
  is_read: number
  read_time?: string | null
  gmt_create?: string
}

export interface NotificationPreferenceSettings {
  site: boolean
  audit: boolean
  mention: boolean
  announcement: boolean
}

export interface NotificationPreferenceInfo {
  settings: NotificationPreferenceSettings
  subscriptions: string[]
  read_announcement_ids: number[]
}

export interface NotificationPreferencePayload {
  settings?: Partial<NotificationPreferenceSettings>
  subscriptions?: string[]
  read_announcement_ids?: number[]
}

export interface AuditRecordInfo {
  id: number
  article_id: number
  article_title?: string
  auditor_id?: number
  auditor_name?: string
  stage_code?: number
  stage_name?: string
  audit_step?: number
  action?: number
  action_text?: string
  from_status?: number
  from_status_text?: string
  to_status?: number
  to_status_text?: string
  comment?: string
  ai_review_result?: ContentCheckResult | null
  gmt_create?: string
}

export interface ContentCheckIssue {
  type?: string
  rule_id?: number
  rule?: string
  text?: string
  keyword?: string
  message?: string
  start_index?: number
  end_index?: number
  position?: number
  suggestion?: string
}

export interface ContentCheckResult {
  passed: boolean
  cleaned_content?: string
  issues: ContentCheckIssue[]
}

export interface PlatformAnnouncementInfo {
  is_read?: boolean
  id: number
  title: string
  content: string
  status: number
  submission_enabled?: boolean
  submission_requirements?: string | null
  sort_no?: number
  publisher_id?: number | null
  publisher_name?: string | null
  read_count?: number
  unread_count?: number
  publish_time?: string
  gmt_create?: string
  gmt_modified?: string
}

export interface ArticleAnnotationInfo {
  id: number
  article_id?: number
  articleId?: number
  user_id?: number
  userId?: number
  user_name?: string
  userName?: string
  avatar_url?: string | null
  avatarUrl?: string | null
  quote_text?: string
  quoteText?: string
  content: string
  anchor_key?: string | null
  anchorKey?: string | null
  start_offset?: number | null
  startOffset?: number | null
  end_offset?: number | null
  endOffset?: number | null
  gmt_create?: string
  gmtCreate?: string
}

export interface PlatformAnnouncementReadStatInfo {
  team_id?: number | null
  team_name?: string | null
  region?: string | null
  total_count: number
  read_count: number
  unread_count: number
}

export interface SyncTaskInfo {
  id: number
  biz_type?: string
  biz_id?: number
  target_platform?: string
  status?: number
  status_text?: string
  retry_count?: number
  error_message?: string
  operator_id?: number
  operator_name?: string
  request_payload?: string
  response_body?: string
  external_id?: string
  last_retry_time?: string
  finished_time?: string
  gmt_create?: string
  gmt_modified?: string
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
  article_total_change?: number
  audit_pass_rate_change?: number
  view_total_change?: number
  interaction_total_change?: number
  article_trend: Array<{ label: string; value: number }>
  status_distribution: Array<{ status: number; label: string; value: number }>
  team_ranking: Array<{
    team_id: number
    team_name: string
    region?: string | null
    school_name?: string | null
    article_count: number
    approved_count?: number
    published_count?: number
    view_count?: number
    like_count?: number
    comment_count?: number
    share_count?: number
  }>
  hot_articles: Array<{
    article_id: number
    title: string
    team_id?: number | null
    team_name: string
    view_count: number
    interaction_count: number
  }>
}

export interface BackupRecordInfo {
  id: number
  backup_name: string
  file_url?: string
  file_size: number
  backup_type: number
  status: number
  remark?: string
  gmt_create?: string
}

export interface OperationLogInfo {
  id: number
  user_id?: number | null
  module?: string | null
  operation?: string | null
  request_method?: string | null
  request_uri?: string | null
  ip_address?: string | null
  status?: number | null
  error_message?: string | null
  gmt_create?: string
}

export interface XiumiBindUrlInfo {
  bind_url: string
  partner_user_id: string
}

export interface XiumiSessionInfo {
  article_id: number
  session_key: string
}

export interface PlatformAnnouncementPayload {
  title: string
  content: string
  status: number
  sort_no?: number
  submission_enabled?: boolean
  submission_requirements?: string | null
}

export interface PlatformAnnouncementQuery {
  page_no?: number
  page_size?: number
  keyword?: string
}

export interface SystemSettingInfo {
  id: number
  setting_key: string
  settingKey?: string
  setting_value?: string | null
  settingValue?: string | null
  description?: string | null
  gmt_modified?: string
  gmtModified?: string
}

export const adminContentApi = {
  dashboard: (params?: { days?: number; start_date?: string; end_date?: string }) => {
    if (params?.start_date && params?.end_date) {
      return getData<DashboardStats>('/admin/dashboard/overview', {
        start_date: params.start_date,
        end_date: params.end_date,
      })
    }
    return getData<DashboardStats>('/admin/dashboard/stats', { days: params?.days })
  },
  articles: (params: Record<string, unknown>) =>
    getData<PageResult<ArticleInfo>>('/admin/articles', params),
  article: (id: number) => getData<ArticleInfo>(`/admin/articles/${id}`),
  publishArticle: (id: number, data: Record<string, unknown> = {}) =>
    postData<null, Record<string, unknown>>(`/admin/articles/${id}/publish`, data),
  deleteArticle: (id: number) => postData<null>(`/admin/articles/${id}/delete`),
  auditTodos: (params: Record<string, unknown>) =>
    getData<PageResult<ArticleInfo>>('/admin/audits/todos', params),
  auditRecords: (params: Record<string, unknown>) =>
    getData<PageResult<AuditRecordInfo>>('/admin/audits/records', params),
  processAudit: (data: {
    article_id: number
    action: number
    comment?: string
    notify_related_auditors?: boolean
    return_level?: number
    edited_article?: {
      title: string
      summary?: string
      content: string
      category_id?: number
      type?: number
      video_url?: string
      cover_url?: string
      video_duration_seconds?: number
    }
  }) =>
    postData<null, typeof data>('/admin/audits/process', data),
  exportArticles: () =>
    request.get<Blob>('/admin/export/articles', { responseType: 'blob' }),
  comments: (params: Record<string, unknown>) =>
    getData<PageResult<CommentInfo>>('/admin/comments', params),
  auditComment: (id: number, data: { status: number; audit_comment?: string }) =>
    postData<null, typeof data>(`/admin/comments/${id}/audit/update`, data),
  deleteComment: (id: number) => postData<null>(`/admin/comments/${id}/delete`),
  updateComment: (id: number, data: { content: string }) =>
    postData<null, typeof data>(`/admin/comments/${id}/update`, data),
  categories: () => getData<CategoryInfo[]>('/admin/categories'),
  createCategory: (data: Partial<CategoryInfo>) =>
    postData<IdResponse, Partial<CategoryInfo>>('/admin/categories', data),
  updateCategory: (id: number, data: Partial<CategoryInfo>) =>
    postData<null, Partial<CategoryInfo>>(`/admin/categories/${id}/update`, data),
  deleteCategory: (id: number) => postData<null>(`/admin/categories/${id}/delete`),
  platformAnnouncements: (params?: PlatformAnnouncementQuery) =>
    getData<PageResult<PlatformAnnouncementInfo>>('/admin/platform-announcements', params),
  platformAnnouncementReadStats: (id: number) =>
    getData<PlatformAnnouncementReadStatInfo[]>(`/admin/platform-announcements/${id}/read-stats`),
  createPlatformAnnouncement: (data: PlatformAnnouncementPayload) =>
    postData<IdResponse, PlatformAnnouncementPayload>('/admin/platform-announcements', data),
  updatePlatformAnnouncement: (id: number, data: PlatformAnnouncementPayload) =>
    postData<null, PlatformAnnouncementPayload>(`/admin/platform-announcements/${id}/update`, data),
  remindUnreadPlatformAnnouncement: (id: number) =>
    postData<number>(`/admin/platform-announcements/${id}/remind-unread`),
  deletePlatformAnnouncement: (id: number) =>
    postData<null>(`/admin/platform-announcements/${id}/delete`),
  sortPlatformAnnouncements: (items: Array<{ id: number; sort_no: number }>) =>
    postData<null, { items: Array<{ id: number; sort_no: number }> }>('/admin/platform-announcements/sort/update', { items }),
  syncTasks: (params: Record<string, unknown>) =>
    getData<PageResult<SyncTaskInfo>>('/admin/sync-tasks', params),
  syncTask: (id: number) => getData<SyncTaskInfo>(`/admin/sync-tasks/${id}`),
  retrySyncTask: (id: number) => postData<null>(`/admin/sync-tasks/${id}/retry`),
  backups: (params: Record<string, unknown>) =>
    getData<PageResult<BackupRecordInfo>>('/admin/backups', params),
  createBackup: () => postData<IdResponse>('/admin/backups'),
  deleteBackup: (id: number) => postData<null>(`/admin/backups/${id}/delete`),
  downloadBackup: (id: number) =>
    request.get<Blob>(`/admin/backups/${id}/download`, { responseType: 'blob' }),
  exportAuditRecords: () =>
    request.get<Blob>('/admin/export/audits', { responseType: 'blob' }),
  operationLogs: (params: Record<string, unknown>) =>
    getData<PageResult<OperationLogInfo>>('/admin/logs/operations', params),
  settings: () => getData<SystemSettingInfo[]>('/admin/settings'),
  updateSettings: (data: Record<string, unknown>) =>
    postData<null, Record<string, unknown>>('/admin/settings/update', data),
}

export const userContentApi = {
  home: (params?: Record<string, unknown>) => getData<UserHomeInfo>('/user/home', params),
  categories: () => getData<CategoryInfo[]>('/user/categories'),
  teamOptions: () => getData<TeamOptionInfo[]>('/user/teams/options'),
  myTeam: () => getData<TeamOptionInfo | null>('/user/teams/my'),
  teamHome: (teamId: number) => getData<TeamOptionInfo>(`/user/teams/${teamId}/home`),
  teamImages: (teamId: number) => getData<TeamImageInfo[]>(`/user/teams/${teamId}/images`),
  teamMembers: (teamId: number, params: Record<string, unknown>) =>
    getData<PageResult<UserProfileInfo>>(`/user/teams/${teamId}/members`, params),
  myTeamImages: () => getData<TeamImageInfo[]>('/user/teams/my/images'),
  canManageMyTeamAvatar: () => getData<boolean>('/user/teams/my/avatar-permission'),
  uploadMyTeamAvatar: async (form: FormData) => {
    const response = await request.post<ApiResult<TeamAvatarUploadInfo>>('/user/teams/my/avatar', form, {
      timeout: 120000,
    })
    return response.data.data
  },
  deleteMyTeamImage: (imageId: number) => postData<null>(`/user/teams/my/images/${imageId}/delete`),
  profile: () => getData<UserProfileInfo>('/user/profile'),
  profileById: (userId: number) => getData<UserProfileInfo>(`/user/profile/${userId}`),
  saveArticle: (data: ArticleSaveRequest) => postData<IdResponse, ArticleSaveRequest>('/user/articles', data),
  updateArticle: (id: number, data: ArticleSaveRequest) =>
    postData<null, ArticleSaveRequest>(`/user/articles/${id}/update`, data),
  submitArticle: (id: number) => postData<null>(`/user/articles/${id}/submit`),
  withdrawArticle: (id: number) => postData<null>(`/user/articles/${id}/withdraw`),
  article: (id: number) => getData<ArticleInfo>(`/user/articles/${id}`),
  auditRecords: (id: number, params: Record<string, unknown> = {}) =>
    getData<PageResult<AuditRecordInfo>>(`/user/articles/${id}/audit-records`, params),
  mine: (params: Record<string, unknown>) => getData<PageResult<ArticleInfo>>('/user/articles/mine', params),
  drafts: (params: Record<string, unknown>) => getData<PageResult<ArticleInfo>>('/user/drafts', params),
  deleteDraft: (id: number) => postData<null>(`/user/drafts/${id}/delete`),
  deleteMineArticle: (id: number) => postData<null>(`/user/articles/${id}/delete`),
  feed: (params: Record<string, unknown>) => getData<PageResult<ArticleInfo>>('/user/articles/feed', params),
  favorites: (params: Record<string, unknown>) =>
    getData<PageResult<ArticleInfo>>('/user/articles/favorites', params),
  likes: (params: Record<string, unknown>) =>
    getData<PageResult<ArticleInfo>>('/user/articles/likes', params),
  history: (params: Record<string, unknown>) =>
    getData<PageResult<ArticleInfo>>('/user/articles/history', params),
  like: (id: number) => postData<null>(`/user/articles/${id}/like`),
  unlike: (id: number) => postData<null>(`/user/articles/${id}/like/delete`),
  favorite: (id: number) => postData<null>(`/user/articles/${id}/favorite`),
  unfavorite: (id: number) => postData<null>(`/user/articles/${id}/favorite/delete`),
  share: (id: number) => postData<null>(`/user/articles/${id}/share`),
  recordView: (id: number) => postData<null>(`/user/articles/${id}/view`),
  comments: (articleId: number, params: Record<string, unknown>) =>
    getData<PageResult<CommentInfo>>(`/user/articles/${articleId}/comments`, params),
  annotations: (articleId: number, params: Record<string, unknown>) =>
    getData<PageResult<ArticleAnnotationInfo>>(`/user/articles/${articleId}/annotations`, params),
  createAnnotation: (articleId: number, data: { quote_text: string; content: string; anchor_key?: string; start_offset?: number; end_offset?: number }) =>
    postData<IdResponse, typeof data>(`/user/articles/${articleId}/annotations`, data),
  deleteAnnotation: (articleId: number, annotationId: number) =>
    postData<null>(`/user/articles/${articleId}/annotations/${annotationId}/delete`),
  latestComments: (params: Record<string, unknown>) =>
    getData<PageResult<LatestCommentInfo>>('/user/comments/latest', params),
  createComment: (articleId: number, data: { content: string }) =>
    postData<IdResponse, { content: string }>(`/user/articles/${articleId}/comments`, data),
  notifications: (params: Record<string, unknown>) =>
    getData<PageResult<NotificationInfo>>('/user/notifications', params),
  platformAnnouncements: (params: Record<string, unknown>) =>
    getData<PageResult<PlatformAnnouncementInfo>>('/user/platform-announcements', params),
  markPlatformAnnouncementRead: (id: number) =>
    postData<null>(`/user/platform-announcements/${id}/read`),
  unreadCount: () => getData<{ count: number }>('/user/notifications/unread-count'),
  markNotificationRead: (id: number) => postData<null>(`/user/notifications/${id}/read/update`),
  deleteNotification: (id: number) => postData<null>(`/user/notifications/${id}/delete`),
  notificationPreferences: () => getData<NotificationPreferenceInfo>('/user/notifications/preferences'),
  updateNotificationPreferences: (data: NotificationPreferencePayload) =>
    postData<NotificationPreferenceInfo, NotificationPreferencePayload>('/user/notifications/preferences/update', data),
  getXiumiBindUrl: () => postData<XiumiBindUrlInfo>('/user/xiumi/bind-url'),
  createXiumiSession: (articleId: number) =>
    postData<XiumiSessionInfo>(`/user/xiumi/articles/${articleId}/session`),
  uploadArticleImage: async (form: FormData) => {
    const response = await request.post<ApiResult<ArticleAssetUploadInfo>>('/user/articles/assets/images', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 120000,
    })
    return response.data.data
  },
  uploadArticleCover: async (form: FormData) => {
    const response = await request.post<ApiResult<ArticleAssetUploadInfo>>('/user/articles/cover', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 120000,
    })
    return response.data.data
  },
  uploadMyTeamImage: async (form: FormData) => {
    const response = await request.post<ApiResult<TeamImageInfo>>('/user/teams/my/images', form, {
      timeout: 120000,
    })
    return response.data.data
  },
}

export const adminArticleAnnotationApi = {
  annotations: (articleId: number, params: Record<string, unknown>) =>
    getData<PageResult<ArticleAnnotationInfo>>(`/admin/articles/${articleId}/annotations`, params),
  createAnnotation: (articleId: number, data: { quote_text: string; content: string; anchor_key?: string; start_offset?: number; end_offset?: number }) =>
    postData<IdResponse, typeof data>(`/admin/articles/${articleId}/annotations`, data),
  deleteAnnotation: (articleId: number, annotationId: number) =>
    postData<null>(`/admin/articles/${articleId}/annotations/${annotationId}/delete`),
}
