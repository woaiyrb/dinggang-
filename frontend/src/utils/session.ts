import type { AuthUserInfo } from '@/api/auth'

function activeStorage() {
  return sessionStorage.getItem('access_token') ? sessionStorage : localStorage
}

export function getAccessToken() {
  return activeStorage().getItem('access_token')
}

export function getStoredUser(): AuthUserInfo | null {
  const raw = activeStorage().getItem('user_info')
  if (!raw) return null
  try {
    return JSON.parse(raw) as AuthUserInfo
  } catch {
    return null
  }
}

export function setStoredUser(user: AuthUserInfo) {
  activeStorage().setItem('user_info', JSON.stringify(user))
}

export function getCurrentTeamId() {
  return getStoredUser()?.team_id ?? null
}

export function getCurrentTeamName() {
  return getStoredUser()?.team_name || '未绑定分队'
}

export function clearSession() {
  for (const storage of [localStorage, sessionStorage]) {
    for (const key of ['access_token', 'token_type', 'expires_in', 'user_info', 'remember_login']) storage.removeItem(key)
  }
}
