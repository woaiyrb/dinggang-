import request, { getData, type ApiResult } from './request'
import type { PageResult } from './adminFoundation'

export interface AuditPermission {
  id?: number
  user_id: number
  audit_level: number
  target_team_id?: number | null
}

export interface AuditPermissionPageQuery {
  page_no?: number
  page_size?: number
  audit_level?: number
  user_id?: number
}

export const getAuditPermissions = (userId?: number) => {
  return request.get<ApiResult<AuditPermission[]>>('/admin/audit-permissions', { params: { user_id: userId } })
}

export const pageAuditPermissions = (params: AuditPermissionPageQuery) => {
  return getData<PageResult<AuditPermission>>('/admin/audit-permissions/page', params)
}

export const addAuditPermission = (data: AuditPermission) => {
  return request.post('/admin/audit-permissions', data)
}

export const deleteAuditPermission = (id: number) => {
  return request.post(`/admin/audit-permissions/${id}/delete`)
}
