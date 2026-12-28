import { getData, postData } from './request'
import type { PageResult, TeamInfo } from './adminFoundation'

export type PracticeMaterialKind = 'MICRO' | 'LIGHT'
export type PracticeMaterialStatus = 'PENDING' | 'ADOPTED' | 'REJECTED'

export interface PracticeMaterialPayload {
  kind: PracticeMaterialKind
  title: string
  content: string
  event_time: string
  event_location: string
  event_people: string
  event_description: string
  team_id?: number
  image_urls: string[]
  submission_key: string
}

export interface PracticeMaterialInfo extends Omit<PracticeMaterialPayload, 'submission_key' | 'team_id'> {
  id: number
  author_id: number
  author_name: string
  team_id: number
  team_name: string
  status: PracticeMaterialStatus
  version: number
  decided_by?: number | null
  decided_time?: string | null
  submitted_time: string
}

export interface PracticeMaterialQuery {
  kind?: PracticeMaterialKind
  status?: PracticeMaterialStatus
  team_id?: number
  keyword?: string
  page_no?: number
  page_size?: number
}

export interface PracticeMaterialSummary {
  pending_count: number
  adopted_count: number
  rejected_count: number
  total_count: number
}

export const materialKindLabels: Record<PracticeMaterialKind, string> = { MICRO: '微言实习', LIGHT: '光影实习' }
export const materialStatusLabels: Record<PracticeMaterialStatus, string> = { PENDING: '待处理', ADOPTED: '录用', REJECTED: '不采编' }
export const materialSubmitRoles = ['STUDENT', 'INTERN', 'STUDENT_CAPTAIN', 'TEACHER', 'INSTRUCTOR']

export const practiceMaterialApi = {
  teams: () => getData<TeamInfo[]>('/user/practice-materials/teams'),
  submit: (data: PracticeMaterialPayload) => postData<PracticeMaterialInfo, PracticeMaterialPayload>('/user/practice-materials', data),
  mine: (params?: Pick<PracticeMaterialQuery, 'kind' | 'status' | 'page_no' | 'page_size'>) =>
    getData<PageResult<PracticeMaterialInfo>>('/user/practice-materials/mine', params),
  getMine: (id: number) => getData<PracticeMaterialInfo>(`/user/practice-materials/${id}`),
  adminList: (params?: PracticeMaterialQuery) => getData<PageResult<PracticeMaterialInfo>>('/admin/practice-materials', params),
  adminGet: (id: number) => getData<PracticeMaterialInfo>(`/admin/practice-materials/${id}`),
  summary: (params?: Pick<PracticeMaterialQuery, 'kind' | 'team_id' | 'keyword'>) =>
    getData<PracticeMaterialSummary>('/admin/practice-materials/summary', params),
  decide: (id: number, status: Exclude<PracticeMaterialStatus, 'PENDING'>, version: number) =>
    postData<PracticeMaterialInfo>(`/admin/practice-materials/${id}/decision/update`, { status, version }),
}
