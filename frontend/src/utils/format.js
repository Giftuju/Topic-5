/** Presentation helpers shared by multiple views. */

export function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleString(undefined, {
    year: 'numeric',
    month: 'short',
    day: '2-digit',
    hour: '2-digit',
    minute: '2-digit'
  })
}

export function formatFileSize(bytes) {
  if (bytes === null || bytes === undefined) return '—'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`
}

export const DOCUMENT_STATUS = {
  UPLOADED: { label: 'Uploaded', type: 'info' },
  PROCESSING: { label: 'Processing', type: 'warning' },
  READY: { label: 'Ready', type: 'success' },
  FAILED: { label: 'Failed', type: 'danger' }
}

export function statusMeta(status) {
  return DOCUMENT_STATUS[status] || { label: status || 'Unknown', type: 'info' }
}

/** Human-readable citation such as "Page 2 · Database Normalization". Never invents data. */
export function citationText(passage) {
  if (!passage) return ''
  const parts = []
  if (passage.pageStart !== null && passage.pageStart !== undefined) {
    if (passage.pageEnd !== null && passage.pageEnd !== undefined && passage.pageEnd !== passage.pageStart) {
      parts.push(`Pages ${passage.pageStart}–${passage.pageEnd}`)
    } else {
      parts.push(`Page ${passage.pageStart}`)
    }
  }
  if (passage.sectionTitle) parts.push(passage.sectionTitle)
  if (passage.chunkIndex !== null && passage.chunkIndex !== undefined) {
    parts.push(`Chunk ${passage.chunkIndex + 1}`)
  }
  return parts.join(' · ')
}

export function roleLabel(role) {
  return { STUDENT: 'Student', INSTRUCTOR: 'Instructor', ADMIN: 'Administrator' }[role] || role || ''
}

export function roleTagType(role) {
  return { STUDENT: 'success', INSTRUCTOR: 'warning', ADMIN: 'danger' }[role] || 'info'
}

/** Extracts the most useful message from a normalised API error object. */
export function errorMessage(err, fallback = 'Something went wrong. Please try again.') {
  if (!err) return fallback
  if (err.fieldErrors && typeof err.fieldErrors === 'object') {
    const first = Object.values(err.fieldErrors)[0]
    if (first) return first
  }
  if (typeof err === 'string' && err.trim()) return err
  return err.message || fallback
}
