import { describe, it, expect } from 'vitest'
import { citationText, errorMessage, formatFileSize, statusMeta } from '../src/utils/format'

describe('format helpers', () => {
  it('formats file sizes', () => {
    expect(formatFileSize(512)).toBe('512 B')
    expect(formatFileSize(2048)).toBe('2.0 KB')
    expect(formatFileSize(5 * 1024 * 1024)).toBe('5.00 MB')
    expect(formatFileSize(null)).toBe('—')
  })

  it('builds citations only from real location data', () => {
    expect(citationText({ pageStart: 2, pageEnd: 2, sectionTitle: null, chunkIndex: 3 })).toBe('Page 2 · Chunk 4')
    expect(citationText({ pageStart: 2, pageEnd: 4, sectionTitle: 'Normalization', chunkIndex: 1 }))
      .toBe('Pages 2–4 · Normalization · Chunk 2')
    expect(citationText({ pageStart: null, pageEnd: null, sectionTitle: 'Hash Functions', chunkIndex: 0 }))
      .toBe('Hash Functions · Chunk 1')
    expect(citationText({ pageStart: null, pageEnd: null, sectionTitle: null, chunkIndex: null })).toBe('')
  })

  it('maps document statuses to labels and Element Plus tag types', () => {
    expect(statusMeta('READY')).toEqual({ label: 'Ready', type: 'success' })
    expect(statusMeta('FAILED')).toEqual({ label: 'Failed', type: 'danger' })
    expect(statusMeta('UNKNOWN_STATE')).toEqual({ label: 'UNKNOWN_STATE', type: 'info' })
  })

  it('extracts a readable message from API errors', () => {
    expect(errorMessage({ message: 'Course not found' })).toBe('Course not found')
    expect(errorMessage({ message: 'Validation failed', fieldErrors: { query: 'Query must not be empty' } }))
      .toBe('Query must not be empty')
    expect(errorMessage(null, 'fallback')).toBe('fallback')
  })
})
