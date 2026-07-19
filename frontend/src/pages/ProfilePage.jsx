import { useEffect, useState } from 'react'
import { ArrowRight, CalendarDays, Clock3, Trophy } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { getMiniTestResult, getSevenDayRoadmap } from '../api/roadmapApi'

export default function ProfilePage() {
  const { user } = useAuth()
  const [roadmap, setRoadmap] = useState(null)
  const [miniTest, setMiniTest] = useState(null)

  useEffect(() => {
    let active = true
    getSevenDayRoadmap()
      .then(async (result) => {
        if (!active) return
        setRoadmap(result)
        if (result.plan?.status === 'COMPLETED') {
          try {
            const testResult = await getMiniTestResult()
            if (active) setMiniTest(testResult)
          } catch {
            // Hồ sơ vẫn hiển thị được nếu người học chưa có kết quả Mini Test.
          }
        }
      })
      .catch(() => {})
    return () => { active = false }
  }, [])

  const currentDay = roadmap?.days?.find((day) => day.dayNumber === roadmap.plan?.currentDay)
  return (
    <div className="space-y-6">
      <header><h1 className="page-title">Hồ sơ học viên</h1><p className="page-subtitle">Thông tin tài khoản đang đăng nhập.</p></header>
      <section className="card max-w-2xl overflow-hidden">
        <div className="bg-ink p-7 text-white">
          <div className="mb-4 grid h-16 w-16 place-items-center rounded-2xl bg-brand-500 text-xl font-bold">
            {(user?.fullName || 'U').split(' ').slice(-2).map((part) => part[0]).join('').toUpperCase()}
          </div>
          <h2 className="text-2xl font-bold">{user?.fullName}</h2><p className="mt-1 text-slate-300">{user?.email}</p>
        </div>
        <dl className="grid gap-px bg-slate-100 sm:grid-cols-2">
          <ProfileField label="Vai trò" value={user?.roles?.join(', ') || '—'} />
          <ProfileField label="Trạng thái" value={user?.status || '—'} />
          <ProfileField label="Tài khoản hoạt động" value={user?.enabled ? 'Có' : 'Không'} />
          <ProfileField label="Mã học viên" value={user?.userId || '—'} />
        </dl>
      </section>

      <section className="card max-w-4xl p-5 sm:p-7">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div><p className="eyebrow">Tiến độ học tập</p><h2 className="section-title">Lộ trình TOPIK I 7 ngày</h2></div>
          <Link className="btn-secondary" to={roadmap?.plan?.status === 'COMPLETED' ? '/roadmap' : currentDay ? `/roadmap/days/${currentDay.dayNumber}` : '/roadmap'}>Mở lộ trình <ArrowRight size={17} /></Link>
        </div>
        {roadmap?.plan ? <>
          <div className="mt-5 h-3 overflow-hidden rounded-full bg-slate-100"><div className="h-full rounded-full bg-gradient-to-r from-brand-500 to-violet-500" style={{ width: `${Math.min(100, roadmap.plan.progressPercent || 0)}%` }} /></div>
          <div className="mt-5 grid gap-3 sm:grid-cols-3">
            <ProgressMetric icon={CalendarDays} label="Ngày hoàn thành" value={`${roadmap.plan.completedDays}/${roadmap.plan.totalDays}`} />
            <ProgressMetric icon={Clock3} label="Thời gian đã học" value={`${roadmap.plan.totalStudiedMinutes} phút`} />
            <ProgressMetric icon={Trophy} label="Mini Test gần nhất" value={miniTest ? `${miniTest.totalCorrect}/${miniTest.totalQuestions} · ${Math.round(miniTest.accuracy)}%` : 'Chưa hoàn thành'} />
          </div>
        </> : <div className="empty-state mt-5">Bạn chưa bắt đầu lộ trình. Hãy dành khoảng 20 phút mỗi ngày để tạo nhịp học đều.</div>}
      </section>
    </div>
  )
}

function ProfileField({ label, value }) {
  return <div className="bg-white p-5"><dt className="text-xs font-bold uppercase tracking-wide text-slate-400">{label}</dt><dd className="mt-1 font-semibold text-ink">{value}</dd></div>
}

function ProgressMetric({ icon: Icon, label, value }) {
  return <div className="rounded-2xl bg-slate-50 p-4"><Icon className="text-brand-600" size={20} /><p className="mt-3 text-xs font-bold uppercase tracking-wide text-slate-400">{label}</p><p className="mt-1 text-lg font-black text-ink">{value}</p></div>
}
