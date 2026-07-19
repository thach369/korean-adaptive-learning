import { get, post } from './apiClient'

const BASE = '/api/v1/roadmaps'
export const getSevenDayRoadmap = () => get(`${BASE}/topik-i-7-day`)
export const startSevenDayRoadmap = () => post(`${BASE}/topik-i-7-day/start`, {})
export const getCurrentRoadmap = () => get(`${BASE}/me/current`)
export const getRoadmapDay = (day) => get(`${BASE}/me/days/${day}`)
export const startRoadmapDay = (day) => post(`${BASE}/me/days/${day}/start`, {})
export const getRoadmapQuestions = (day) => get(`${BASE}/me/days/${day}/questions`)
export const submitRoadmapAnswer = (day, body) => post(`${BASE}/me/days/${day}/answers`, body)
export const completeRoadmapDay = (day, studiedMinutes) => post(`${BASE}/me/days/${day}/complete`, { studiedMinutes })
export const submitMiniTest = (answers, studiedMinutes) => post(`${BASE}/me/mini-test/submit`, { answers, studiedMinutes })
export const getMiniTestResult = () => get(`${BASE}/me/mini-test/result`)
