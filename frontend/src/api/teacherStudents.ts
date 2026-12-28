import { getData, postData } from './request'
import type { IdResponse, PageResult, TeamInfo, UserInfo } from './adminFoundation'

export interface TeacherStudentQuery {
  page_no?: number
  page_size?: number
  keyword?: string
  team_id?: number
  status?: 0 | 1
}

export interface TeacherStudentRequest {
  username: string
  nickname: string
  phone?: string | null
  team_id: number
  status?: 0 | 1
}

export interface TeacherStudentCreateRequest extends TeacherStudentRequest {
  password: string
}

const studentsPath = '/user/teacher/students'

export const teacherStudentApi = {
  teams: () => getData<TeamInfo[]>('/user/teacher/teams'),
  list: (params: TeacherStudentQuery) => getData<PageResult<UserInfo>>(studentsPath, params),
  get: (id: number) => getData<UserInfo>(`${studentsPath}/${id}`),
  create: (data: TeacherStudentCreateRequest) => postData<IdResponse, TeacherStudentCreateRequest>(studentsPath, data),
  update: (id: number, data: TeacherStudentRequest) => postData<null, TeacherStudentRequest>(`${studentsPath}/${id}/update`, data),
  setStatus: (id: number, status: 0 | 1) => postData<null, { status: 0 | 1 }>(`${studentsPath}/${id}/status/update`, { status }),
  resetPassword: (id: number, password: string) => postData<null, { password: string }>(`${studentsPath}/${id}/password/update`, { password }),
}
