import { get, post, put } from './apiClient'

const BASE = '/api/v1/learning/me'

export const getLearningLevel = () => get(`${BASE}/level`)
export const selectLearningLevel = (topikLevel) => put(`${BASE}/level`, { topikLevel })
export const getRoadmap = () => get(`${BASE}/roadmap`)
export const getTopikOneLevelOneCourse = () => get(`${BASE}/courses/topik-i/level-1`)
export const getLesson = (lessonId) => get(`${BASE}/lessons/${lessonId}`)
export const startLesson = (lessonId) => post(`${BASE}/lessons/${lessonId}/start`, {})
export const updateLessonProgress = (lessonId, body) => put(`${BASE}/lessons/${lessonId}/progress`, body)
export const completeLesson = (lessonId, body) => post(`${BASE}/lessons/${lessonId}/complete`, body)
