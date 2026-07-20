import assert from 'node:assert/strict'
import test from 'node:test'
import { normalizeGoalPayload, supportedTopikTargets } from './goalForm.js'

test('MVP only exposes the supported TOPIK I target', () => {
  assert.deepEqual(supportedTopikTargets, [['TOPIK_1', 'TOPIK I · Cấp 1']])
})

test('general goal does not send an unsupported TOPIK target', () => {
  assert.equal(normalizeGoalPayload({ goalType: 'GENERAL', dailyStudyMinutes: '30', targetTopikLevel: 'TOPIK_6' }).targetTopikLevel, null)
})

test('TOPIK goal defaults to the supported TOPIK I target', () => {
  assert.equal(normalizeGoalPayload({ goalType: 'TOPIK', dailyStudyMinutes: '20', targetTopikLevel: '' }).targetTopikLevel, 'TOPIK_1')
  assert.equal(normalizeGoalPayload({ goalType: 'TOPIK', dailyStudyMinutes: '20', targetTopikLevel: 'TOPIK_6' }).targetTopikLevel, 'TOPIK_1')
})
