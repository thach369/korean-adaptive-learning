import { get, post } from './apiClient'

export const loginApi = (email, password) => post('/api/v1/auth/login', { email, password })
export const registerApi = (email, password, fullName) => post('/api/v1/auth/register', { email, password, fullName })
export const getCurrentUserApi = () => get('/api/v1/auth/me')
