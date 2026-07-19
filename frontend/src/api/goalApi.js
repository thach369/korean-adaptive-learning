import { get, post, put } from './apiClient'

export const getActiveGoal = () => get('/api/v1/goals/me')
export const createGoal = (payload) => post('/api/v1/goals/me', payload)
export const updateGoal = (goalId, payload) => put(`/api/v1/goals/me/${goalId}`, payload)
