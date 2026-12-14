/**
 * Shared presentation helpers: the backend stores enum names, the UI shows labels.
 */

export const STATUS_LABELS = {
  PENDING_REP: 'Pending class review',
  RETURNED: 'Returned for revision',
  REP_APPROVED: 'Awaiting advisor',
  REP_REJECTED: 'Rejected by class rep',
  ADVISOR_APPROVED: 'Approved (final)',
  ADVISOR_REJECTED: 'Rejected by advisor',
}

export const STATUS_TAG_TYPES = {
  PENDING_REP: 'warning',
  RETURNED: 'info',
  REP_APPROVED: 'primary',
  REP_REJECTED: 'danger',
  ADVISOR_APPROVED: 'success',
  ADVISOR_REJECTED: 'danger',
}

export function statusLabel(status) {
  return STATUS_LABELS[status] || status || '—'
}

export function statusTagType(status) {
  return STATUS_TAG_TYPES[status] || 'info'
}

export function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value).replace('T', ' ')
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

export function formatPoints(value) {
  if (value === null || value === undefined || value === '') return '0'
  const number = Number(value)
  return Number.isInteger(number) ? String(number) : number.toFixed(2)
}
