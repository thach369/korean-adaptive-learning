import assert from 'node:assert/strict'
import test from 'node:test'
import {
  assessedSkillCount,
  buildTopikReadiness,
  calculateTopikReadiness,
  formatSkillScore,
} from './competencyProfile.js'

test('new learner score is displayed as not assessed instead of zero', () => {
  assert.equal(formatSkillScore(null), 'Chưa đánh giá')
  assert.equal(formatSkillScore(0), '0%')
})

test('competency map is available from two assessed skills', () => {
  assert.equal(assessedSkillCount([{ score: 70 }, { score: null }, { score: 60 }]), 2)
})

test('TOPIK readiness requires listening, reading and latest mini test', () => {
  assert.equal(calculateTopikReadiness([
    { skill: 'LISTENING', score: 80 },
    { skill: 'READING', score: null },
  ], { accuracy: 70 }), null)

  const readiness = buildTopikReadiness([
    { skill: 'LISTENING', score: 80, evidenceCount: 3 },
    { skill: 'READING', score: 70, evidenceCount: 3 },
    { skill: 'WRITING', score: 5, evidenceCount: 20 },
  ], {
    accuracy: 60,
    listeningCorrect: 3,
    listeningTotal: 5,
    readingCorrect: 4,
    readingTotal: 5,
    totalQuestions: 10,
  })

  assert.equal(readiness.score, 73)
  assert.equal(readiness.listeningScore, 70)
  assert.equal(readiness.readingScore, 75)
  assert.equal(readiness.improvement, 'Nghe')
  assert.equal(readiness.stability, 'Đủ dữ liệu')
})
