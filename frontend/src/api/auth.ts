import request, { getData, postData, type ApiResult } from './request'

export interface LoginRequest {
  username: string
  password: string
}

export interface AuthUserInfo {
  id: number
  username: string
  nickname: string
  avatar_url: string | null
  role_code: string
  role_name: string
  team_id: number | null
  team_name: string | null
  phone?: string | null
  default_route: string
  wechat_bound?: boolean
  notification_channel?: string
}

export interface LoginResponse {
  token: string
  token_type: string
  expires_in: number
  user: AuthUserInfo
}

export const adminAuthApi = {
  login(data: LoginRequest) {
    return postData<LoginResponse, LoginRequest>('/admin/auth/login', data)
  },
  me() {
    return getData<AuthUserInfo>('/admin/auth/me')
  },
  logout() {
    return postData<null>('/admin/auth/logout')
  },
}

export interface UpdateProfileRequest {
  avatar_url?: string | null
  phone?: string | null
}

export interface UserAttachmentUploadInfo {
  url: string
  file_name: string
  file_type: string | null
  file_size: number
}

export const userAuthApi = {
  login(data: LoginRequest) {
    return postData<LoginResponse, LoginRequest>('/user/auth/login', data)
  },
  me() {
    return getData<AuthUserInfo>('/user/auth/me')
  },
  logout() {
    return postData<null>('/user/auth/logout')
  },
  updateProfile(data: UpdateProfileRequest) {
    return postData<null, UpdateProfileRequest>('/user/profile/update', data)
  },
  async uploadAttachment(form: FormData) {
    const response = await request.post<ApiResult<UserAttachmentUploadInfo>>('/user/attachments/upload', form, {
      headers: { 'Content-Type': 'multipart/form-data' },
      timeout: 120000,
    })
    return response.data.data
  },
  getBindQrCode() {
    return getData<{ sceneId: string, qrUrl: string, qrCode?: string }>('/user/wechat/bind-qrcode')
  },
  getMiniBindQrCode() {
    return getData<{ sceneId: string, qrUrl: string, qrCode?: string }>('/user/mini/bind-qrcode')
  }
}
