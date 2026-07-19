import { useEffect, useState } from 'react'
import { createGoal, getActiveGoal, updateGoal } from '../api/goalApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'

const initial = { goalType: 'GENERAL', currentLevel: 'BEGINNER', targetLevel: 'ELEMENTARY', targetTopikLevel: '', dailyStudyMinutes: 30, targetDate: '', focusSkill: 'BALANCED' }
const options = {
  goalType: [['COMMUNICATION', 'Giao tiếp'], ['TOPIK', 'Thi TOPIK'], ['STUDY_ABROAD', 'Du học'], ['WORK', 'Công việc'], ['TRAVEL', 'Du lịch'], ['GENERAL', 'Học tổng quát']],
  level: [['BEGINNER', 'Mới bắt đầu'], ['ELEMENTARY', 'Sơ cấp'], ['INTERMEDIATE', 'Trung cấp'], ['ADVANCED', 'Nâng cao']],
  focus: [['BALANCED', 'Cân bằng'], ['VOCABULARY', 'Từ vựng'], ['GRAMMAR', 'Ngữ pháp'], ['READING', 'Đọc'], ['WRITING', 'Viết'], ['LISTENING', 'Nghe'], ['SPEAKING', 'Nói']],
}

export default function LearningGoalPage() {
  const [goal, setGoal] = useState(null)
  const [form, setForm] = useState(initial)
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')
  const [success, setSuccess] = useState('')

  useEffect(() => {
    getActiveGoal().then((data) => { setGoal(data); setForm({ ...data, targetTopikLevel: data.targetTopikLevel || '', targetDate: data.targetDate || '' }) })
      .catch((err) => { if (err.status !== 404) setError(err.message) })
      .finally(() => setLoading(false))
  }, [])

  const change = (key) => (e) => setForm({ ...form, [key]: e.target.value })
  const submit = async (event) => {
    event.preventDefault(); setError(''); setSuccess(''); setSubmitting(true)
    const payload = { ...form, dailyStudyMinutes: Number(form.dailyStudyMinutes), targetTopikLevel: form.targetTopikLevel || null, targetDate: form.targetDate || null }
    try {
      const saved = goal ? await updateGoal(goal.id, payload) : await createGoal(payload)
      setGoal(saved); setSuccess(goal ? 'Đã cập nhật mục tiêu.' : 'Đã tạo mục tiêu học tập.')
    } catch (err) { setError(err.message) } finally { setSubmitting(false) }
  }

  if (loading) return <Loading label="Đang tải mục tiêu..." />
  return <div className="mx-auto max-w-4xl space-y-6">
    <header><h1 className="page-title">Mục tiêu học tập</h1><p className="page-subtitle">Thông tin này giúp hệ thống ưu tiên đúng kỹ năng và thời lượng học.</p></header>
    <ErrorMessage message={error} />
    {success && <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-700">{success}</div>}
    <form className="card grid gap-5 p-5 sm:grid-cols-2 sm:p-7" onSubmit={submit}>
      <Select id="goal-type" label="Mục tiêu chính" value={form.goalType} onChange={change('goalType')} items={options.goalType} />
      <Select id="focus-skill" label="Kỹ năng ưu tiên" value={form.focusSkill} onChange={change('focusSkill')} items={options.focus} />
      <Select id="current-level" label="Trình độ hiện tại" value={form.currentLevel} onChange={change('currentLevel')} items={options.level} />
      <Select id="target-level" label="Trình độ mong muốn" value={form.targetLevel} onChange={change('targetLevel')} items={options.level} />
      <div><label className="label" htmlFor="target-topik-level">Mục tiêu TOPIK (không bắt buộc)</label><select id="target-topik-level" className="field" value={form.targetTopikLevel} onChange={change('targetTopikLevel')}><option value="">Không chọn</option>{[1,2,3,4,5,6].map(n => <option key={n} value={`TOPIK_${n}`}>TOPIK {n}</option>)}</select></div>
      <div><label className="label" htmlFor="daily-study-minutes">Phút học mỗi ngày</label><input id="daily-study-minutes" className="field" type="number" min="5" max="240" required value={form.dailyStudyMinutes} onChange={change('dailyStudyMinutes')} /></div>
      <div className="sm:col-span-2"><label className="label" htmlFor="target-date">Ngày mục tiêu (không bắt buộc)</label><input id="target-date" className="field" type="date" value={form.targetDate} onChange={change('targetDate')} /></div>
      <div className="sm:col-span-2 flex justify-end"><button className="btn-primary min-w-36" disabled={submitting}>{submitting ? 'Đang lưu...' : goal ? 'Cập nhật mục tiêu' : 'Tạo mục tiêu'}</button></div>
    </form>
  </div>
}

function Select({ id, label, value, onChange, items }) {
  return <div><label className="label" htmlFor={id}>{label}</label><select id={id} className="field" value={value} onChange={onChange}>{items.map(([key, text]) => <option key={key} value={key}>{text}</option>)}</select></div>
}
