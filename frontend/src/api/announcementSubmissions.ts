import { getData, postData } from './request'
import type { PageResult, PlatformAnnouncementInfo } from './content'

export interface AnnouncementSubmissionInfo {
  id: number
  announcement_id: number
  announcement_title: string
  student_id: number
  student_name: string
  team_id: number
  team_name: string
  title: string
  content: string
  is_read: boolean
  submitted_time: string
}

export interface AnnouncementSubmissionPayload {
  title: string
  content: string
  submission_key: string
}

export interface AnnouncementSubmissionQuery {
  announcement_id?: number
  keyword?: string
  is_read?: boolean
  page_no?: number
  page_size?: number
}

export const announcementSubmissionApi = {
  getAnnouncement: (id: number) => getData<PlatformAnnouncementInfo>(`/user/platform-announcements/${id}`),
  listMine: (id: number, params?: { page_no?: number; page_size?: number }) =>
    getData<PageResult<AnnouncementSubmissionInfo>>(`/user/platform-announcements/${id}/submissions`, params),
  submit: (id: number, data: AnnouncementSubmissionPayload) =>
    postData<AnnouncementSubmissionInfo, AnnouncementSubmissionPayload>(`/user/platform-announcements/${id}/submissions`, data),
  adminList: (params?: AnnouncementSubmissionQuery) =>
    getData<PageResult<AnnouncementSubmissionInfo>>('/admin/announcement-submissions', params),
  adminGet: (id: number) => getData<AnnouncementSubmissionInfo>(`/admin/announcement-submissions/${id}`),
  markRead: (id: number) => postData<null>(`/admin/announcement-submissions/${id}/read/update`),
}
