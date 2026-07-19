import { get } from './apiClient'

export const getDashboardSummary = () => get('/api/v1/dashboard/me/summary')
export const getLearningStats = () => get('/api/v1/dashboard/me/stats')
export const getTodayPlan = () => get('/api/v1/dashboard/me/today-plan')
