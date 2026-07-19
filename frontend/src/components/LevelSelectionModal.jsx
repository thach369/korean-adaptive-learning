import { useState } from 'react'
import { ArrowRight, Check, GraduationCap, Sparkles } from 'lucide-react'
import { useLearning } from '../learning/LearningContext'
import Modal from './Modal'

export default function LevelSelectionModal() {
  const { level, loading, chooseLevel } = useLearning()
  const [postponed, setPostponed] = useState(false)
  const [saving, setSaving] = useState(false)
  const [error, setError] = useState('')
  const open = !loading && !level?.selected && !postponed

  const selectTopikOne = async () => {
    setSaving(true); setError('')
    try { await chooseLevel('TOPIK_1') }
    catch (err) { setError(err.message) }
    finally { setSaving(false) }
  }

  return (
    <Modal open={open} onClose={() => setPostponed(true)} title="Bạn đang hướng đến cấp độ nào?" size="max-w-2xl">
      <p className="text-slate-600">Chọn mục tiêu để Haneul xây lộ trình vừa sức với bạn. Bạn có thể thay đổi sau.</p>
      <div className="mt-6 grid gap-4 sm:grid-cols-2">
        <button type="button" onClick={selectTopikOne} disabled={saving} className="group rounded-3xl border-2 border-brand-200 bg-gradient-to-br from-brand-50 to-white p-5 text-left transition hover:-translate-y-1 hover:border-brand-500 hover:shadow-lift disabled:opacity-60">
          <span className="grid h-12 w-12 place-items-center rounded-2xl bg-brand-600 text-white"><GraduationCap /></span>
          <span className="mt-5 block text-xs font-bold uppercase tracking-widest text-brand-600">Sẵn sàng học</span>
          <span className="mt-1 block text-xl font-black text-ink">TOPIK I · Cấp 1</span>
          <span className="mt-2 block text-sm leading-6 text-slate-600">Xây nền từ bảng chữ cái, từ vựng và ngữ pháp cơ bản.</span>
          <span className="mt-4 flex items-center gap-2 text-sm font-bold text-brand-700">{saving ? 'Đang lưu...' : 'Chọn lộ trình này'} <ArrowRight size={17} /></span>
        </button>
        <div className="rounded-3xl border border-dashed border-slate-300 bg-slate-50 p-5 opacity-75">
          <span className="grid h-12 w-12 place-items-center rounded-2xl bg-slate-200 text-slate-500"><Sparkles /></span>
          <span className="mt-5 block text-xs font-bold uppercase tracking-widest text-slate-500">Sắp ra mắt</span>
          <span className="mt-1 block text-xl font-black text-ink">TOPIK I · Cấp 2</span>
          <span className="mt-2 block text-sm leading-6 text-slate-600">Mở rộng kỹ năng đọc và nghe ở trình độ sơ cấp.</span>
        </div>
      </div>
      {error && <p role="alert" className="mt-4 rounded-xl bg-rose-50 p-3 text-sm text-rose-700">{error}</p>}
      <div className="mt-5 flex flex-col-reverse gap-3 sm:flex-row sm:items-center sm:justify-between">
        <button type="button" onClick={() => setPostponed(true)} className="text-sm font-semibold text-slate-500 hover:text-ink">Để sau, tôi muốn khám phá trước</button>
        <button type="button" disabled className="inline-flex items-center justify-center gap-2 text-sm font-semibold text-slate-400"><Check size={17} /> Kiểm tra trình độ · Sắp ra mắt</button>
      </div>
    </Modal>
  )
}
