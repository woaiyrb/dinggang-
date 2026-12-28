import axios, { AxiosError } from 'axios'
import { toast } from '@/lib/toast'
import router from '@/router'
import { clearSession, getAccessToken } from '@/utils/session'

export interface ApiResult<T> {
  code: number
  message: string
  data: T
  timestamp: string
}

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '',
  timeout: 120000,
})

const HANDLED_API_ERROR_NAME = 'HandledApiError'

function createHandledApiError(message: string) {
  const error = new Error(message)
  error.name = HANDLED_API_ERROR_NAME
  return error
}

export function isHandledApiError(error: unknown) {
  return error instanceof Error && error.name === HANDLED_API_ERROR_NAME
}

function isLoginRequest(url?: string) {
  return Boolean(url && /\/auth\/login(?:\?|$)/.test(url))
}

function getResponseMessage(result?: ApiResult<unknown>) {
  return typeof result?.message === 'string' ? result.message.trim() : ''
}

function resolveLoginMessage(code: number, message = '') {
  if (code === 400) {
    return message || '请填写完整的登录信息'
  }
  if (code === 401) {
    return message && message !== '未认证或 Token 失效'
      ? message
      : '账号或密码不正确，请重新输入'
  }
  if (code === 403) {
    if (message.includes('禁用')) return '账号已被禁用，请联系管理员'
    if (message.includes('角色')) return '账号角色不可用，请联系管理员'
    return message || '当前账号不可用，请联系管理员'
  }
  if (code >= 500) {
    return '登录服务暂时不可用，请稍后重试'
  }
  return message || '登录失败，请稍后重试'
}

function resolveUnauthorizedMessage(message = '') {
  if (!message || message === '未认证或 Token 失效' || message === '请先登录') {
    return '请先登录后再继续操作'
  }
  if (message.includes('过期')) {
    return '登录已过期，请重新登录'
  }
  if (message.includes('无效') || message.includes('格式错误')) {
    return '登录信息异常，请重新登录'
  }
  if (message.includes('当前用户') || message.includes('不能为空')) {
    return '请先登录后再继续操作'
  }
  return message
}

function resolveForbiddenMessage(message = '') {
  if (message.includes('禁用')) return '账号已被禁用，请联系管理员'
  if (message.includes('角色不可用')) return '账号角色不可用，请联系管理员'
  return message || '当前账号无权限进行此操作'
}

function resolveRequestErrorMessage(error: AxiosError<ApiResult<unknown>>) {
  if (error.code === 'ECONNABORTED') {
    return '请求超时，请稍后重试'
  }
  if (!error.response) {
    return '无法连接服务器，请检查网络或稍后重试'
  }
  const message = getResponseMessage(error.response.data)
  if (error.response.status >= 500) {
    return message || '服务暂时不可用，请稍后重试'
  }
  return message || '请求失败，请稍后重试'
}

function resolveLoginRequestErrorMessage(error: AxiosError<ApiResult<unknown>>, code: number) {
  if (error.code === 'ECONNABORTED') {
    return '登录请求超时，请检查网络后重试'
  }
  if (!error.response) {
    return '无法连接服务器，请检查网络或服务是否已启动'
  }
  return resolveLoginMessage(code, getResponseMessage(error.response.data))
}

function redirectToLogin() {
  if (router.currentRoute.value.path !== '/login') {
    router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
  }
}

function handleUnauthorized(message = '') {
  const toastMessage = resolveUnauthorizedMessage(message)
  clearSession()
  toast.error(toastMessage)
  redirectToLogin()
  return toastMessage
}

request.interceptors.request.use((config) => {
  const token = getAccessToken()
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    const result = response.data as ApiResult<unknown>
    const resultCode = Number(result?.code)
    if (Number.isFinite(resultCode) && resultCode !== 200 && resultCode !== 0) {
      const message = getResponseMessage(result)
      if (isLoginRequest(response.config.url)) {
        const toastMessage = resolveLoginMessage(resultCode, message)
        toast.error(toastMessage)
        return Promise.reject(createHandledApiError(toastMessage))
      }
      if (resultCode === 401) {
        const toastMessage = handleUnauthorized(message)
        return Promise.reject(createHandledApiError(toastMessage))
      }
      if (resultCode === 403) {
        const toastMessage = resolveForbiddenMessage(message)
        toast.warning(toastMessage)
        return Promise.reject(createHandledApiError(toastMessage))
      }
      return Promise.reject(new Error(message || '请求失败'))
    }
    return response
  },
  (error: AxiosError<ApiResult<unknown>>) => {
    const errorCode = Number(error.response?.data?.code)
    const statusCode = error.response?.status
    const code = Number.isFinite(errorCode) ? errorCode : Number(statusCode)

    if (isLoginRequest(error.config?.url)) {
      toast.error(resolveLoginRequestErrorMessage(error, code))
      return Promise.reject(error)
    }

    if (statusCode === 401 || errorCode === 401) {
      handleUnauthorized(getResponseMessage(error.response?.data))
      return Promise.reject(error)
    }

    if (statusCode === 403 || errorCode === 403) {
      toast.warning(resolveForbiddenMessage(getResponseMessage(error.response?.data)))
      return Promise.reject(error)
    }

    toast.error(resolveRequestErrorMessage(error))
    return Promise.reject(error)
  },
)

export async function getData<T>(url: string, params?: object): Promise<T> {
  const response = await request.get<ApiResult<T>>(url, { params })
  return response.data.data
}

export async function postData<T, B = unknown>(url: string, data?: B): Promise<T> {
  const response = await request.post<ApiResult<T>>(url, data)
  return response.data.data
}

export async function patchData<T, B = unknown>(url: string, data?: B): Promise<T> {
  const response = await request.patch<ApiResult<T>>(url, data)
  return response.data.data
}

export async function putData<T, B = unknown>(url: string, data?: B): Promise<T> {
  const response = await request.put<ApiResult<T>>(url, data)
  return response.data.data
}

export async function deleteData<T>(url: string): Promise<T> {
  const response = await request.delete<ApiResult<T>>(url)
  return response.data.data
}

export default request
