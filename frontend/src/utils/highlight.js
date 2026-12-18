/**
 * Splits a passage into plain and highlighted segments using the character ranges
 * computed by the backend. The Vue component renders each segment as plain text
 * (never v-html), so document text cannot inject HTML or scripts.
 *
 * @param {string} text
 * @param {Array<{start:number,end:number,term?:string}>} ranges
 * @returns {Array<{text:string,highlight:boolean,term?:string}>}
 */
export function buildSegments(text, ranges = []) {
  if (!text) return []
  const valid = (Array.isArray(ranges) ? ranges : [])
    .filter(
      (range) =>
        range &&
        Number.isInteger(range.start) &&
        Number.isInteger(range.end) &&
        range.start >= 0 &&
        range.end <= text.length &&
        range.start < range.end
    )
    .slice()
    .sort((a, b) => a.start - b.start || b.end - a.end)

  const segments = []
  let cursor = 0
  for (const range of valid) {
    const start = Math.max(range.start, cursor)
    if (start >= range.end) continue
    if (start > cursor) {
      segments.push({ text: text.slice(cursor, start), highlight: false })
    }
    segments.push({ text: text.slice(start, range.end), highlight: true, term: range.term })
    cursor = range.end
  }
  if (cursor < text.length) {
    segments.push({ text: text.slice(cursor), highlight: false })
  }
  return segments
}

/** Returns the plain text of all highlighted segments (used in tests and summaries). */
export function highlightedTerms(segments) {
  return segments.filter((segment) => segment.highlight).map((segment) => segment.text)
}
