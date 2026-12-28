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

export interface UserInfo {
  id: number
  username: string
  nickname: string
  avatar_url: string | null
  phone: string | null
  role_id: number | null
  role_code: string | null
  role_name: string | null
  team_id: number | null
  team_name: string | null
  region_id: number | null
  region_name: string | null
  status: number
  last_login_time: string | null
  role_ids: number[]
}

export interface UserRequest {
  username: string
  password?: string
  nickname: string
  avatar_url?: string | null
  phone?: string | null
  role_id: number
  team_id?: number | null
  region_id?: number | null
  status?: number
}

export interface RoleInfo {
  id: number
  role_code: string
  role_name: string
  role_level: number
  description: string | null
  default_route: string | null
  sort_order: number | null
  status: number
}

export interface RoleRequest {
  role_code: string
  role_name: string
  role_level: number
  description?: string | null
  status?: number
}

export interface PermissionInfo {
  id: number
  permission_code: string
  permission_name: string
  permission_type: number
  parent_id: number | null
  path: string | null
  component: string | null
  icon: string | null
  sort_order: number | null
  status: number
  children?: PermissionInfo[]
}

export interface TeamInfo {
  id: number
  team_name: string
  avatar_url?: string | null
  region_id: number | null
  region: string | null
  school_name: string | null
  banner_url: string | null
  cover_url: string | null
  intro: string | null
  instructor_id: number | null
  instructor_name: string | null
  sort_order: number | null
  status: number
  is_featured: number | null
  featured_image_url?: string | null
}

export interface TeamRequest {
  team_name: string
  region_id?: number | null
  region?: string | null
  school_name?: string | null
  banner_url?: string | null
  cover_url?: string | null
  intro?: string | null
  instructor_id?: number | null
  status?: number
}

export interface CategoryInfo {
  id: number
  category_name: string
  description: string | null
  writing_tip: string | null
  sort_no: number | null
  status: number
}

export interface SensitiveWordInfo {
  id: number
  word: string
  replacement: string | null
  status: number
}

export interface SensitiveWordRequest {
  word: string
  replacement?: string | null
  status?: number
}

export interface SensitiveWordQuery {
  page_no?: number
  page_size?: number
  keyword?: string
  status?: number
}

export interface RegionInfo {
  id: number
  region_code: string
  region_name: string
  sort_no: number | null
  status: number
}

export interface DirectoryInfo {
  roles: RoleInfo[]
  teams: TeamInfo[]
  regions: RegionInfo[]
  categories: CategoryInfo[]
}

export interface AttachmentUploadInfo {
  url: string
  file_name: string
  file_type: string | null
  file_size: number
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

export interface UserQuery {
  page_no?: number
  page_size?: number
  keyword?: string
  team_id?: number
  role_code?: string
  status?: number
}

export interface TeamQuery {
  page_no?: number
  page_size?: number
  keyword?: string
}

export interface RoleQuery {
  page_no?: number
  page_size?: number
}

export interface TeamMemberQuery {
  page_no?: number
  page_size?: number
  keyword?: string
  role_code?: string
}

export const adminFoundationApi = {
  getUsers: (params: UserQuery) => getData<PageResult<UserInfo>>('/admin/users', params),
  createUser: (data: UserRequest) => postData<IdResponse, UserRequest>('/admin/users', data),
  getUser: (userId: number) => getData<UserInfo>(`/admin/users/${userId}`),
  updateUser: (userId: number, data: UserRequest) =>
    postData<null, UserRequest>(`/admin/users/${userId}/update`, data),
  updateUserStatus: (userId: number, status: number) =>
    postData<null, { status: number }>(`/admin/users/${userId}/status/update`, { status }),
  bindUserRoles: (userId: number, roleIds: number[]) =>
    postData<null, { role_ids: number[] }>(`/admin/users/${userId}/roles/update`, { role_ids: roleIds }),

  getRoles: (params: RoleQuery) => getData<PageResult<RoleInfo>>('/admin/roles', params),
  createRole: (data: RoleRequest) => postData<IdResponse, RoleRequest>('/admin/roles', data),
  updateRole: (roleId: number, data: RoleRequest) =>
    postData<null, RoleRequest>(`/admin/roles/${roleId}/update`, data),
  deleteRole: (roleId: number) => postData<null>(`/admin/roles/${roleId}/delete`),
  getRoleOptions: () => getData<RoleInfo[]>('/admin/roles'),
  getPermissions: () => getData<PermissionInfo[]>('/admin/permissions'),
  getRolePermissionIds: (roleId: number) => getData<number[]>(`/admin/roles/${roleId}/permissions`),
  bindRolePermissions: (roleId: number, permissionIds: number[]) =>
    postData<null, { permission_ids: number[] }>(`/admin/roles/${roleId}/permissions/update`, {
      permission_ids: permissionIds,
    }),

  getTeams: (params: TeamQuery) => getData<PageResult<TeamInfo>>('/admin/teams', params),
  createTeam: (data: TeamRequest) => postData<IdResponse, TeamRequest>('/admin/teams', data),
  getTeam: (teamId: number) => getData<TeamInfo>(`/admin/teams/${teamId}`),
  updateTeam: (teamId: number, data: TeamRequest) =>
    postData<null, TeamRequest>(`/admin/teams/${teamId}/update`, data),
  deleteTeam: (teamId: number) => postData<null>(`/admin/teams/${teamId}/delete`),
  assignTeamInstructor: (teamId: number, instructorId: number) =>
    postData<null, { instructor_id: number }>(`/admin/teams/${teamId}/instructor/update`, {
      instructor_id: instructorId,
    }),
  updateTeamFeatured: (teamId: number, isFeatured: number, featuredImageUrl?: string | null) =>
    postData<null, { status: number; featured_image_url?: string | null }>(`/admin/teams/${teamId}/featured/update`, {
      status: isFeatured,
      featured_image_url: featuredImageUrl,
    }),
  getTeamImages: (teamId: number) => getData<TeamImageInfo[]>(`/admin/teams/${teamId}/images`),
  getTeamMembers: (teamId: number, params: TeamMemberQuery) =>
    getData<PageResult<UserInfo>>(`/admin/teams/${teamId}/members`, params),

  getCategories: () => getData<CategoryInfo[]>('/admin/categories'),
  getSensitiveWords: (params: SensitiveWordQuery) =>
    getData<PageResult<SensitiveWordInfo>>('/admin/sensitive-words', params),
  createSensitiveWord: (data: SensitiveWordRequest) =>
    postData<IdResponse, SensitiveWordRequest>('/admin/sensitive-words', data),
  updateSensitiveWord: (wordId: number, data: SensitiveWordRequest) =>
    postData<null, SensitiveWordRequest>(`/admin/sensitive-words/${wordId}/update`, data),
  updateSensitiveWordStatus: (wordId: number, status: number) =>
    postData<null, { status: number }>(`/admin/sensitive-words/${wordId}/status/update`, { status }),
  updateAllSensitiveWordsStatus: (status: number) =>
    postData<null, { status: number }>('/admin/sensitive-words/status/update', { status }),
  deleteSensitiveWord: (wordId: number) => postData<null>(`/admin/sensitive-words/${wordId}/delete`),
  getRegions: () => getData<RegionInfo[]>('/admin/regions'),
  getDirectories: () => getData<DirectoryInfo>('/admin/directories'),
  uploadAttachment: async (form: FormData) => {
    const response = await request.post<ApiResult<AttachmentUploadInfo>>('/admin/attachments/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 120000,
    })
    return response.data.data
  },
}
