import { toast as sonnerToast } from 'vue-sonner'

type ToastMessage = string | { message: string; type?: 'success' | 'error' | 'warning' | 'info' | string; [key: string]: any }

const typeMap = {
  success: sonnerToast.success,
  error: sonnerToast.error,
  warning: sonnerToast.warning,
  info: sonnerToast.info,
} as const

function showToast(msg: ToastMessage, options?: any) {
  if (typeof msg === 'string') {
    return sonnerToast(msg, options)
  }
  
  const { message, type, ...rest } = msg
  const mergedOptions = { ...rest, ...options }
  
  if (type && type in typeMap) {
    return typeMap[type as keyof typeof typeMap](message, mergedOptions)
  }
  
  return sonnerToast(message, mergedOptions)
}

export const toast = Object.assign(showToast, {
  success: (msg: ToastMessage, options?: any) => {
    if (typeof msg === 'string') {
      return sonnerToast.success(msg, options)
    }
    const { message, ...rest } = msg
    return sonnerToast.success(message, { ...rest, ...options })
  },
  error: (msg: ToastMessage, options?: any) => {
    if (typeof msg === 'string') {
      return sonnerToast.error(msg, options)
    }
    const { message, ...rest } = msg
    return sonnerToast.error(message, { ...rest, ...options })
  },
  warning: (msg: ToastMessage, options?: any) => {
    if (typeof msg === 'string') {
      return sonnerToast.warning(msg, options)
    }
    const { message, ...rest } = msg
    return sonnerToast.warning(message, { ...rest, ...options })
  },
  info: (msg: ToastMessage, options?: any) => {
    if (typeof msg === 'string') {
      return sonnerToast.info(msg, options)
    }
    const { message, ...rest } = msg
    return sonnerToast.info(message, { ...rest, ...options })
  },
  loading: (msg: ToastMessage, options?: any) => {
    if (typeof msg === 'string') {
      return sonnerToast.loading(msg, options)
    }
    const { message, ...rest } = msg
    return sonnerToast.loading(message, { ...rest, ...options })
  }
})
