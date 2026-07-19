import { useEffect, useState } from 'react'
import { ArrowRight, BookOpen, Check, Clock3, Crown, LockKeyhole, Play, Route, Sparkles } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import { getRoadmap } from '../api/learningApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import PremiumModal from '../components/PremiumModal'
import { useLearning } from '../learning/LearningContext'

const statusMeta = {
  COMPLETED: { label: 'Đã hoàn thành', Icon: Check, classes: 'bg-emerald-50 text-emerald-700' },
  IN_PROGRESS: { label: 'Đang học', Icon: Play, classes: 'bg-brand-50 text-brand-700' },
  AVAILABLE: { label: 'Sẵn sàng', Icon: BookOpen, classes: 'bg-sky-50 text-sky-700' },
  PREMIUM_LOCKED: { label: 'Premium', Icon: Crown, classes: 'bg-amber-50 text-amber-700' },
  PREREQUISITE_LOCKED: { label: 'Chưa mở', Icon: LockKeyhole, classes: 'bg-slate-100 text-slate-600' },
}

export default function RoadmapPage() {
  const { level, loading: levelLoading, chooseLevel } = useLearning()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(false)
  const [error, setError] = useState('')
  const [premiumOpen, setPremiumOpen] = useState(false)
  const navigate = useNavigate()

  useEffect(() => {
    if (!level?.selected) return
    setLoading(true); setError('')
    getRoadmap().then(setData).catch(err => setError(err.message)).finally(() => setLoading(false))
  }, [level?.selected, level?.selectedTopikLevel])

  if (levelLoading) return <Loading label="Đang chuẩn bị lộ trình..." />
  if (!level?.selected) return <div className="mx-auto max-w-3xl text-center"><div className="card bg-gradient-to-br from-brand-50 to-white p-8 sm:p-12"><span className="mx-auto grid h-16 w-16 place-items-center rounded-3xl bg-brand-600 text-white shadow-lift"><Route size={32}/></span><p className="eyebrow mt-6">Bắt đầu đúng hướng</p><h1 className="page-title">Tạo lộ trình đầu tiên</h1><p className="page-subtitle mx-auto">Chọn TOPIK I cấp 1 để hệ thống sắp xếp bài học phù hợp.</p><button onClick={() => chooseLevel('TOPIK_1')} className="btn-primary mt-7">Chọn TOPIK I · Cấp 1 <ArrowRight size={18}/></button></div></div>
  if (loading) return <Loading label="Đang tải lộ trình TOPIK của bạn..." />
  if (error) return <ErrorMessage message={error} />
  if (!data) return null

  const openLesson = (lesson) => {
    if (lesson.status === 'PREMIUM_LOCKED') return setPremiumOpen(true)
    if (lesson.status === 'PREREQUISITE_LOCKED') return
    navigate(`/lessons/${lesson.id}`)
  }

  return <div className="space-y-8">
    <section className="relative overflow-hidden rounded-[2rem] bg-gradient-to-br from-brand-700 via-brand-600 to-violet-600 p-6 text-white shadow-lift sm:p-9">
      <Sparkles className="absolute right-8 top-7 animate-float text-sunny/80" size={38}/><div className="absolute -bottom-20 -right-12 h-52 w-52 rounded-full bg-white/10"/>
      <p className="text-xs font-bold uppercase tracking-[.2em] text-brand-100">{data.selectedTopikLevel?.replace('_', ' ')} · Lộ trình của bạn</p><h1 className="mt-3 max-w-2xl text-3xl font-black tracking-tight sm:text-4xl">{data.courseTitle}</h1><p className="mt-3 max-w-2xl text-sm leading-6 text-white/80">{data.courseDescription}</p>
      <div className="mt-7 grid gap-5 sm:grid-cols-[1fr_auto] sm:items-end"><div><div className="mb-2 flex justify-between text-sm font-bold"><span>{data.completedLessons}/{data.totalLessons} bài hoàn thành</span><span>{Math.round(data.progressPercent)}%</span></div><div className="h-3 overflow-hidden rounded-full bg-white/20"><div className="h-full rounded-full bg-sunny transition-all" style={{ width: `${Math.min(100, data.progressPercent)}%` }}/></div></div>{data.continueLessonId && <button onClick={() => navigate(`/lessons/${data.continueLessonId}`)} className="inline-flex min-h-12 items-center justify-center gap-2 rounded-2xl bg-white px-5 font-black text-brand-700 shadow-sm hover:bg-brand-50">Tiếp tục học <ArrowRight size={18}/></button>}</div>
    </section>

    {data.chapters?.map((chapter, chapterIndex) => <section key={chapter.id}>
      <div className="mb-4 flex items-center gap-3"><span className="grid h-11 w-11 place-items-center rounded-2xl bg-ink font-black text-white">{chapterIndex + 1}</span><div><p className="text-xs font-bold uppercase tracking-widest text-brand-600">Chương {chapterIndex + 1}</p><h2 className="text-xl font-black text-ink">{chapter.title}</h2></div></div>
      <div className="grid gap-4 lg:grid-cols-2">{chapter.lessons?.map((lesson, index) => {
        const meta = statusMeta[lesson.status] || statusMeta.PREREQUISITE_LOCKED
        return <button type="button" key={lesson.id} onClick={() => openLesson(lesson)} disabled={lesson.status === 'PREREQUISITE_LOCKED'} className="card-interactive flex min-h-40 w-full items-start gap-4 p-5 text-left disabled:cursor-not-allowed disabled:opacity-65 disabled:hover:translate-y-0">
          <span className={`grid h-12 w-12 shrink-0 place-items-center rounded-2xl ${meta.classes}`}><meta.Icon size={22}/></span><span className="min-w-0 flex-1"><span className="flex flex-wrap items-center justify-between gap-2"><span className="text-xs font-bold uppercase tracking-widest text-slate-400">Bài {index + 1}</span><span className={`badge ${meta.classes}`}>{meta.label}</span></span><span className="mt-2 block text-lg font-black text-ink">{lesson.title}</span><span className="mt-1 block text-sm leading-6 text-slate-500">{lesson.description}</span><span className="mt-3 flex items-center gap-1 text-xs font-semibold text-slate-500"><Clock3 size={15}/>{lesson.estimatedMinutes} phút</span></span>
        </button>
      })}</div>
    </section>)}
    {!data.chapters?.length && <div className="empty-state">Lộ trình chưa có chương học.</div>}
    <PremiumModal open={premiumOpen} onClose={() => setPremiumOpen(false)}/>
  </div>
}
