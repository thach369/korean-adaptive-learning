import assert from 'node:assert/strict'
import test from 'node:test'
import { dashboardPrimaryAction, errorTypeLabel, severityLabel } from './dashboardPresentation.js'

test('today plan is the single primary action when a concrete task exists', () => {
  const action = dashboardPrimaryAction({ items: [{ recommendationId: 12, actionPath: '/practice/session?source=recommendation&recommendationId=12', actionLabel: 'Luyện lỗi này', skillNameVi: 'Trợ từ 에/에서' }] }, {})

  assert.equal(action.path, '/practice/session?source=recommendation&recommendationId=12')
  assert.equal(action.label, 'Luyện lỗi này')
  assert.equal(action.detail, 'Trợ từ 에/에서')
})

test('roadmap day becomes the next action when today plan is empty', () => {
  const action = dashboardPrimaryAction({ items: [] }, { plan: { currentDay: 2, status: 'IN_PROGRESS' }, days: [{ dayNumber: 2, title: 'Nghe địa điểm' }] })

  assert.equal(action.path, '/roadmap/days/2')
  assert.equal(action.label, 'Tiếp tục Ngày 2')
})

test('technical error enums have learner-friendly labels', () => {
  assert.equal(errorTypeLabel('PARTICLE_ERROR'), 'Dùng trợ từ')
  assert.equal(severityLabel('MEDIUM'), 'Cần ôn')
})
