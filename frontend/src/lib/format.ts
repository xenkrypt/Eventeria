const currency = (fractionDigits: number) =>
  new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: fractionDigits,
    maximumFractionDigits: fractionDigits,
  })

const wholeRupees = currency(0)
const withPaise = currency(2)

export const formatPrice = (cents: number): string => {
  if (cents === 0) return 'Free'
  return (cents % 100 === 0 ? wholeRupees : withPaise).format(cents / 100)
}

export const formatDateTime = (iso: string): string =>
  new Intl.DateTimeFormat('en-IN', { dateStyle: 'medium', timeStyle: 'short' }).format(new Date(iso))

export const formatDay = (iso: string): { month: string; day: string } => {
  const date = new Date(iso)
  return {
    month: new Intl.DateTimeFormat('en-IN', { month: 'short' }).format(date),
    day: new Intl.DateTimeFormat('en-IN', { day: '2-digit' }).format(date),
  }
}

export const humanize = (value: string): string => {
  const text = value.toLowerCase().replaceAll('_', ' ')
  return text.charAt(0).toUpperCase() + text.slice(1)
}

const pad = (value: number): string => String(value).padStart(2, '0')

export const toDateTimeLocal = (iso: string): string => {
  const date = new Date(iso)
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}T${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export const centsToInput = (cents: number): string => String(cents / 100)

export const formatCountdown = (milliseconds: number): string => {
  const totalSeconds = Math.max(0, Math.ceil(milliseconds / 1000))
  return `${pad(Math.floor(totalSeconds / 60))}:${pad(totalSeconds % 60)}`
}
