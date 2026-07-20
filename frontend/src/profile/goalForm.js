export const supportedTopikTargets = [
  ['TOPIK_1', 'TOPIK I · Cấp 1'],
]

export function normalizeGoalPayload(form) {
  return {
    ...form,
    dailyStudyMinutes: Number(form.dailyStudyMinutes),
    targetTopikLevel: form.goalType === 'TOPIK' ? 'TOPIK_1' : null,
    targetDate: form.targetDate || null,
  }
}
