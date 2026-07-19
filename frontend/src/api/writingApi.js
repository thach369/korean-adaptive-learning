import { get, post } from './apiClient'

export const correctWriting = (text) => post('/api/v1/writing/me/corrections', { text })
export const getWritingSubmissions = () => get('/api/v1/writing/me/submissions')
