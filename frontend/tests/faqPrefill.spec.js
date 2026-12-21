import { describe, expect, it } from 'vitest'
import { faqPrefillFromQuestion } from '../src/utils/faqPrefill'

describe('faqPrefillFromQuestion (CR-5A convert to FAQ)', () => {
  it('prefills question, keywords and course from a low-satisfaction item', () => {
    const prefill = faqPrefillFromQuestion({
      queryText: 'What is the capital of France?',
      suggestedKeywords: 'capital, France',
      courseId: 3
    })
    expect(prefill).toEqual({
      question: 'What is the capital of France?',
      answer: '',
      keywords: 'capital, France',
      priority: 10,
      active: true,
      courseId: 3,
      documentId: null
    })
  })

  it('trims and caps overlong question and keyword text at 500 characters', () => {
    const prefill = faqPrefillFromQuestion({
      queryText: '  ' + 'q'.repeat(600) + '  ',
      suggestedKeywords: 'k'.repeat(700),
      courseId: 1
    })
    expect(prefill.question).toHaveLength(500)
    expect(prefill.keywords).toHaveLength(500)
    expect(prefill.answer).toBe('')
  })

  it('handles a missing item and missing fields safely', () => {
    expect(faqPrefillFromQuestion(null)).toEqual({
      question: '',
      answer: '',
      keywords: '',
      priority: 10,
      active: true,
      courseId: null,
      documentId: null
    })
    expect(faqPrefillFromQuestion({ queryText: 'Question?' }).courseId).toBeNull()
  })
})
