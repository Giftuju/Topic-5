/**
 * CR-5A "Convert to FAQ": builds the prefilled FAQ form values from one Low-Satisfaction Question.
 *
 * The question, the course and the suggested keywords come from the backend item, so the
 * instructor can review them and then type the official answer. The answer is intentionally empty:
 * an FAQ must contain a reviewed standard answer before it is saved to the database.
 */
export function faqPrefillFromQuestion(item) {
  const question = String(item?.queryText || '').trim().slice(0, 500)
  const keywords = String(item?.suggestedKeywords || '').trim().slice(0, 500)
  return {
    question,
    answer: '',
    keywords,
    priority: 10,
    active: true,
    courseId: item?.courseId ?? null,
    documentId: null
  }
}
