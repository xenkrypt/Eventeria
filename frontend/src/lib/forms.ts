import type { FieldValues, Path, UseFormSetError } from 'react-hook-form'
import { ApiError } from '@/api/client'

export function applyApiErrors<T extends FieldValues>(
  error: unknown,
  setError: UseFormSetError<T>,
  fieldNames: readonly Path<T>[],
  aliases: Record<string, Path<T>> = {},
): string | null {
  if (!(error instanceof ApiError)) return 'Something went wrong. Please try again.'

  let matched = 0
  Object.entries(error.fieldErrors).forEach(([field, message]) => {
    const target = aliases[field] ?? fieldNames.find((name) => name === field)
    if (target) {
      setError(target, { type: 'server', message })
      matched += 1
    }
  })
  return matched > 0 ? null : error.message
}
