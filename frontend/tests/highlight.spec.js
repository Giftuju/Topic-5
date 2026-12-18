import { describe, it, expect } from 'vitest'
import { buildSegments, highlightedTerms } from '../src/utils/highlight'

describe('buildSegments', () => {
  it('returns a single plain segment when there are no highlights', () => {
    expect(buildSegments('database normalization', [])).toEqual([
      { text: 'database normalization', highlight: false }
    ])
  })

  it('splits text around highlighted ranges', () => {
    const segments = buildSegments('Database normalization removes redundancy', [
      { start: 0, end: 8, term: 'database' },
      { start: 9, end: 22, term: 'normalization' }
    ])
    expect(segments).toEqual([
      { text: 'Database', highlight: true, term: 'database' },
      { text: ' ', highlight: false },
      { text: 'normalization', highlight: true, term: 'normalization' },
      { text: ' removes redundancy', highlight: false }
    ])
    expect(highlightedTerms(segments)).toEqual(['Database', 'normalization'])
  })

  it('sorts unsorted ranges and merges overlapping ones without duplicating text', () => {
    const segments = buildSegments('abcdefghij', [
      { start: 5, end: 8, term: 'second' },
      { start: 2, end: 6, term: 'first' }
    ])
    expect(segments.map((s) => s.text).join('')).toBe('abcdefghij')
    expect(highlightedTerms(segments)).toEqual(['cdef', 'gh'])
  })

  it('ignores invalid or out-of-bounds ranges', () => {
    const segments = buildSegments('hello world', [
      { start: -1, end: 5, term: 'x' },
      { start: 6, end: 99, term: 'y' },
      { start: 7, end: 7, term: 'z' },
      { start: 0, end: 5, term: 'hello' }
    ])
    expect(segments.map((s) => s.text).join('')).toBe('hello world')
    expect(highlightedTerms(segments)).toEqual(['hello'])
  })

  it('returns an empty array for empty text', () => {
    expect(buildSegments('', [{ start: 0, end: 1 }])).toEqual([])
    expect(buildSegments(null, [])).toEqual([])
  })
})
