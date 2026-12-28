export type DateRange = [string, string]

const padDatePart = (value: number) => String(value).padStart(2, '0')

export const formatDateInput = (date: Date) => {
  const year = date.getFullYear()
  const month = padDatePart(date.getMonth() + 1)
  const day = padDatePart(date.getDate())
  return `${year}-${month}-${day}`
}

export const createRecentDateRange = (days: number, endDate = new Date()): DateRange => {
  const safeDays = Math.max(1, Math.floor(days))
  const startDate = new Date(endDate)
  startDate.setDate(startDate.getDate() - safeDays + 1)
  return [formatDateInput(startDate), formatDateInput(endDate)]
}

export const formatDateTime = (value?: string | null) => {
  if (!value) return '-'
  const match = value.trim().match(/^(\d{4}-\d{2}-\d{2})[T ](\d{2}:\d{2}(?::\d{2})?)/)
  return match ? `${match[1]} ${match[2]}` : value.replace('T', ' ')
}
