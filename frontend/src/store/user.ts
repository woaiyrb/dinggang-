import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import type { AuthUserInfo } from '@/api/auth'
import { getDefaultRouteByRole, getRoleGroup, type RoleGroup } from '@/utils/roles'

import { getStoredUser, setStoredUser } from '@/utils/session'

export const useUserStore = defineStore('user', () => {
  const identity = ref<AuthUserInfo | null>(getStoredUser())

  const roleCode = computed(() => identity.value?.role_code ?? '')
  const roleName = computed(() => identity.value?.role_name ?? '')
  const defaultRoute = computed(() => identity.value?.default_route ?? '/web/home')
  const isLoggedIn = computed(() => Boolean(identity.value))
  const roleGroup = computed<RoleGroup>(() => getRoleGroup(roleCode.value))
  const isAdmin = computed(() => roleGroup.value === 'admin')
  const isTeacher = computed(() => roleGroup.value === 'teacher')
  const isStudent = computed(() => roleGroup.value === 'student')
  const defaultEntryRoute = computed(() => getDefaultRouteByRole(roleCode.value))

  const setIdentity = (user: AuthUserInfo) => {
    identity.value = user
    setStoredUser(user)
  }

  const clearIdentity = () => {
    identity.value = null
    for (const storage of [localStorage, sessionStorage]) storage.removeItem('user_info')
  }

  const hasRole = (requiredRoleCode: string) => {
    return roleCode.value === requiredRoleCode
  }

  return {
    identity,
    roleCode,
    roleName,
    defaultRoute,
    isLoggedIn,
    roleGroup,
    isAdmin,
    isTeacher,
    isStudent,
    defaultEntryRoute,
    setIdentity,
    clearIdentity,
    hasRole,
  }
})
