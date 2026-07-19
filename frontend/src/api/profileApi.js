import { get } from './apiClient'

export const getCompetencyProfile = () => get('/api/v1/learner-profiles/me/competencies')
