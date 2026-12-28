export type RoleGroup = 'admin' | 'teacher' | 'student'

export const adminRoleCodes = ['ADMIN', 'SYSTEM_ADMIN']
export const teacherRoleCodes = ['TEACHER', 'INSTRUCTOR', 'REGION_DIRECTOR']
export const studentRoleCodes = [
  'STUDENT',
  'INTERN',
  'STUDENT_CAPTAIN',
  'STUDENT_ADMIN',
  'PROPAGANDA_ADMIN',
  'DEPARTMENT_ADMIN',
]

export const teamAuditRoleCodes = ['STUDENT_CAPTAIN', 'STUDENT_ADMIN', 'PROPAGANDA_ADMIN', 'DEPARTMENT_ADMIN']
export const auditRoleCodes = [...adminRoleCodes, ...teacherRoleCodes, ...studentRoleCodes]

export function canTeamAudit(roleCode?: string | null) {
  return Boolean(roleCode && teamAuditRoleCodes.includes(roleCode))
}

export function canAccessAudit(roleCode?: string | null) {
  return Boolean(roleCode && auditRoleCodes.includes(roleCode))
}

export function getRoleGroup(roleCode?: string | null): RoleGroup {
  if (roleCode && adminRoleCodes.includes(roleCode)) return 'admin'
  if (roleCode && teacherRoleCodes.includes(roleCode)) return 'teacher'
  if (roleCode && studentRoleCodes.includes(roleCode)) return 'student'
  return 'student'
}

export function getDefaultRouteByRole(roleCode?: string | null) {
  return getRoleGroup(roleCode) === 'admin' ? '/web/dashboard' : '/web/home'
}
