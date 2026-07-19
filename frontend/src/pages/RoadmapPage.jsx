import { useEffect, useState } from 'react'
import { ArrowRight, BookOpenCheck, Check, Clock3, Headphones, LockKeyhole, Map, Play, Trophy } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { getSevenDayRoadmap, startSevenDayRoadmap } from '../api/roadmapApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'

const meta = {
  COMPLETED: [Check, 'Đã hoàn thành', 'bg-emerald-50 text-emerald-700 border-emerald-200'],
  IN_PROGRESS: [Play, 'Đang học', 'bg-brand-50 text-brand-700 border-brand-200'],
  AVAILABLE: [BookOpenCheck, 'Sẵn sàng', 'bg-sky-50 text-sky-700 border-sky-200'],
  LOCKED_PREREQUISITE: [LockKeyhole, 'Chưa mở', 'bg-slate-100 text-slate-500 border-slate-200'],
}

export default function RoadmapPage() {
  const [data, setData] = useState(null); const [loading, setLoading] = useState(true); const [error, setError] = useState(''); const [starting, setStarting] = useState(false)
  const navigate = useNavigate()
  useEffect(() => { getSevenDayRoadmap().then(setData).catch(err => setError(err.message)).finally(() => setLoading(false)) }, [])
  const start = async () => { setStarting(true); setError(''); try { setData(await startSevenDayRoadmap()) } catch (err) { setError(err.message) } finally { setStarting(false) } }
  if (loading) return <Loading label="Đang chuẩn bị lộ trình 7 ngày..."/>
  if (error && !data) return <ErrorMessage message={error}/>
  if (!data) return null

  if (!data.plan) return <div className="mx-auto max-w-4xl"><section className="relative overflow-hidden rounded-[2rem] bg-gradient-to-br from-ink via-brand-900 to-brand-700 p-7 text-white shadow-lift sm:p-12"><div className="absolute -right-16 -top-16 h-64 w-64 rounded-full bg-white/10"/><span className="grid h-16 w-16 place-items-center rounded-3xl bg-white/15"><Map size={32}/></span><p className="mt-7 text-xs font-bold uppercase tracking-[.2em] text-mint">Miễn phí · Không cần kiểm tra đầu vào</p><h1 className="mt-3 max-w-2xl text-3xl font-black sm:text-5xl">{data.title}</h1><p className="mt-4 max-w-2xl text-base leading-7 text-white/75">{data.description}</p><div className="mt-8 grid gap-3 sm:grid-cols-2"><p className="flex items-center gap-3 rounded-2xl bg-white/10 p-4"><Headphones className="text-mint"/>Luyện nghe hiểu và đọc hiểu</p><p className="flex items-center gap-3 rounded-2xl bg-white/10 p-4"><Clock3 className="text-sunny"/>{data.estimatedDailyMinutes} phút mỗi ngày</p><p className="flex items-center gap-3 rounded-2xl bg-white/10 p-4"><BookOpenCheck className="text-coral"/>Làm quen dạng câu hỏi cơ bản</p><p className="flex items-center gap-3 rounded-2xl bg-white/10 p-4"><Trophy className="text-sunny"/>Mini Test tổng kết</p></div>{error && <p role="alert" className="mt-5 rounded-xl bg-rose-500/20 p-3">{error}</p>}<button onClick={start} disabled={starting} className="mt-8 inline-flex min-h-14 items-center gap-2 rounded-2xl bg-white px-6 font-black text-brand-700 hover:bg-brand-50 disabled:opacity-60">{starting ? 'Đang tạo lộ trình...' : 'Bắt đầu lộ trình'} <ArrowRight size={19}/></button></section></div>

  const current = data.days.find(day => day.dayNumber === data.plan.currentDay) || data.days.find(day => day.status === 'AVAILABLE')
  return <div className="space-y-8"><section className="rounded-[2rem] bg-gradient-to-br from-brand-700 to-violet-600 p-7 text-white shadow-lift sm:p-9"><p className="text-xs font-bold uppercase tracking-[.2em] text-brand-100">Lộ trình hiện tại</p><h1 className="mt-2 text-3xl font-black">{data.title}</h1><div className="mt-6 grid gap-5 sm:grid-cols-[1fr_auto] sm:items-end"><div><div className="mb-2 flex justify-between text-sm font-bold"><span>{data.plan.completedDays}/{data.plan.totalDays} ngày hoàn thành</span><span>{Math.round(data.plan.progressPercent)}%</span></div><div className="h-3 overflow-hidden rounded-full bg-white/20"><div className="h-full rounded-full bg-sunny" style={{ width: `${data.plan.progressPercent}%` }}/></div><p className="mt-3 text-sm text-white/75">Đã học {data.plan.totalStudiedMinutes} phút · Ngày hiện tại: {data.plan.currentDay}</p></div>{current && data.plan.status !== 'COMPLETED' && <button onClick={() => navigate(`/roadmap/days/${current.dayNumber}`)} className="inline-flex min-h-12 items-center gap-2 rounded-2xl bg-white px-5 font-black text-brand-700">Tiếp tục học <ArrowRight size={18}/></button>}</div></section>
    <section><div className="mb-5"><p className="eyebrow">Kế hoạch của bạn</p><h2 className="text-2xl font-black text-ink">Timeline 7 ngày</h2></div><div className="relative space-y-4 before:absolute before:bottom-8 before:left-6 before:top-8 before:w-0.5 before:bg-brand-100">{data.days.map(day => { const [Icon,label,classes] = meta[day.status] || meta.LOCKED_PREREQUISITE; const locked = day.status === 'LOCKED_PREREQUISITE'; return <button key={day.id} type="button" disabled={locked} onClick={() => navigate(`/roadmap/days/${day.dayNumber}`)} className="card-interactive relative flex w-full items-start gap-4 p-5 text-left disabled:cursor-not-allowed disabled:opacity-65 disabled:hover:translate-y-0"><span className={`relative z-10 grid h-12 w-12 shrink-0 place-items-center rounded-2xl border ${classes}`}><Icon size={21}/></span><span className="min-w-0 flex-1"><span className="flex flex-wrap items-start justify-between gap-2"><span><span className="text-xs font-bold uppercase tracking-widest text-brand-600">Ngày {day.dayNumber}</span><span className="mt-1 block text-lg font-black text-ink">{day.title}</span></span><span className={`badge border ${classes}`}>{label}</span></span><span className="mt-2 block text-sm leading-6 text-slate-500">{day.description}</span><span className="mt-3 flex flex-wrap gap-3 text-xs font-bold text-slate-500"><span>{day.skill}</span><span>·</span><span>{day.estimatedMinutes} phút</span></span></span></button>})}</div></section>
  </div>
}
