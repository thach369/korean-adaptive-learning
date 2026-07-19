import { get, post } from './apiClient'

export const startReview = (reviewType, limit) => post('/api/v1/reviews/me/start', {
  reviewType,
  limit: Number(limit),
})
export const getCurrentReview = () => get('/api/v1/reviews/me/current')
export const submitReviewAnswer = (sessionId, itemId, answer, responseTimeSeconds) => post(
  `/api/v1/reviews/me/sessions/${sessionId}/items/${itemId}/answer`,
  { answer, responseTimeSeconds },
)
export const completeReview = (sessionId) => post(`/api/v1/reviews/me/sessions/${sessionId}/complete`, {})
