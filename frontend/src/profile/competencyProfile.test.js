import assert from 'node:assert/strict'
import test from 'node:test'
import { calculateTopikReadiness, formatSkillScore } from './competencyProfile.js'

test('new learner score is displayed as not assessed instead of zero', () => {
  assert.equal(formatSkillScore(null), 'Chưa đánh giá')
  assert.equal(formatSkillScore(0), '0%')
})

test('TOPIK readiness needs listening, reading and mini test evidence', () => {
  assert.equal(calculateTopikReadiness([
    { skill: 'LISTENING', score: 80 },
    { skill: 'READING', score: null },
  ], { accuracy: 70 }), null)
  assert.equal(calculateTopikReadiness([
    { skill: 'LISTENING', score: 80 },
    { skill: 'READING', score: 70 },
  ], { accuracy: 60 }), 70)
})
