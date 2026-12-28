export function passwordValidationError(password: string) {
  if (Array.from(password).length < 6) return '密码至少需要 6 个字符。'
  if (new TextEncoder().encode(password).length > 72) return '密码不能超过 72 字节，请适当减少字符。'
  return ''
}
