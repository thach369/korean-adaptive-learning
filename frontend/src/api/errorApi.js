import { get } from './apiClient'

export const getErrors = (status = 'ALL') => status === 'ALL'
  ? get('/api/v1/errors/me')
  : get(`/api/v1/errors/me/status/${status}`)
