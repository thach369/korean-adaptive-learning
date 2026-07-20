import { get, post } from './apiClient'

export const startReview = (reviewType, limit, focus = {}) => post('/api/v1/reviews/me/start', {
  reviewType,
  limit: Number(limit),
  recommendationId: focus.recommendationId ? Number(focus.recommendationId) : null,
  errorEntryId: focus.errorEntryId ? Number(focus.errorEntryId) : null,
})
export const startPractice = (config) => post('/api/v1/reviews/me/start', {
  reviewType: config.source === 'error' ? 'ERROR_REVIEW' : config.source === 'skill' ? 'WEAK_SKILL' : 'MIXED',
  limit: config.limit || 5,
  recommendationId: config.recommendationId || null,
  errorEntryId: config.errorEntryId || null,
  source: String(config.source || 'smart-review').replace('-', '_').toUpperCase(),
  skillCode: config.skillCode || null,
  lessonId: config.lessonId || null,
  topic: config.topic || null,
})
export const getCurrentReview = () => get('/api/v1/reviews/me/current')
export const submitReviewAnswer = (sessionId, itemId, answer, responseTimeSeconds) => post(
  `/api/v1/reviews/me/sessions/${sessionId}/items/${itemId}/answer`,
  { answer, responseTimeSeconds },
)
export const completeReview = (sessionId) => post(`/api/v1/reviews/me/sessions/${sessionId}/complete`, {})
export const cancelReview = (sessionId) => post(`/api/v1/reviews/me/sessions/${sessionId}/cancel`, {})
export const skipReviewItem = (sessionId, itemId) => post(
  `/api/v1/reviews/me/sessions/${sessionId}/items/${itemId}/skip`,
  {},
)
