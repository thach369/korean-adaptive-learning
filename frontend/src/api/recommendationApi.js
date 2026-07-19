import { get, post } from './apiClient'

export const getPendingRecommendations = () => get('/api/v1/recommendations/me/pending')
export const generateDailyPlan = (availableMinutes, limit) => post('/api/v1/recommendations/me/daily-plan', {
  availableMinutes: Number(availableMinutes),
  limit: Number(limit),
})
