import { get, post } from './apiClient'

export const correctWriting = (text) => post('/api/v1/writing/me/corrections', { text })
export const getWritingSubmissions = () => get('/api/v1/writing/me/submissions')
export const getWritingPrompts = () => get('/api/v1/writing/me/prompts')
export const getSuggestedWritingPrompt = (topic) => get(
  `/api/v1/writing/me/prompts/suggested${topic ? `?topic=${encodeURIComponent(topic)}` : ''}`,
)
