import { useEffect, useState } from 'react'
import { ArrowRight, CheckCircle2, Flame, Map, Sparkles } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { getDashboardSummary, getLearningStats, getTodayPlan } from '../api/dashboardApi'
import { getSevenDayRoadmap } from '../api/roadmapApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import StatCard from '../components/StatCard'
import { formatAdaptivePercent, recommendationLabel } from '../adaptive/adaptivePresentation'

const percent = formatAdaptivePercent
const progressWidth = (value) => `${Math.min(100, Math.max(0, value || 0))}%`

export default function DashboardPage() {
  const { user } = useAuth()
  const [data, setData] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')

  useEffect(() => {
    Promise.all([getDashboardSummary(), getLearningStats(), getTodayPlan(), getSevenDayRoadmap()])
      .then(([summary, stats, plan, roadmap]) => setData({ summary, stats, plan, roadmap }))
      .catch((err) => setError(err.message))
      .finally(() => setLoading(false))
  }, [])

  if (loading) return <Loading label="Đang tổng hợp tiến độ của bạn..." />
  if (error) return <ErrorMessage message={error} />

  const { summary, stats, plan, roadmap } = data
  const currentRoadmapDay = roadmap.days?.find((day) => day.dayNumber === roadmap.plan?.currentDay)
  return (
    <div className="space-y-7">
      <header className="relative overflow-hidden rounded-[2rem] bg-gradient-to-br from-ink via-brand-900 to-brand-700 p-6 text-white shadow-lift sm:p-9">
        <div className="absolute -right-10 -top-16 h-48 w-48 rounded-full bg-brand-400/20" />
        <Sparkles className="absolute right-8 top-7 animate-float text-sunny" size={34} />
        <p className="text-sm font-bold text-mint">오늘도 화이팅!</p>
        <h1 className="mt-2 max-w-xl text-3xl font-black tracking-tight sm:text-4xl">Chào {user?.fullName?.split(' ')[0] || 'bạn'}, hôm nay mình học gì?</h1>
        <p className="mt-3 max-w-xl text-sm leading-6 text-white/70">Tiếp tục lộ trình, sửa một lỗi nhỏ và giữ nhịp tiến bộ của bạn.</p>
        <div className="mt-6 flex flex-wrap gap-3">
          <Link to="/roadmap" className="inline-flex min-h-12 items-center gap-2 rounded-2xl bg-white px-5 font-black text-brand-700 hover:bg-brand-50">Vào lộ trình <ArrowRight size={18} /></Link>
          <Link to="/practice" className="inline-flex min-h-12 items-center gap-2 rounded-2xl bg-white/10 px-5 font-bold text-white ring-1 ring-white/20 hover:bg-white/15"><Flame size={18} className="text-coral" />Luyện tập nhanh</Link>
        </div>
      </header>

      <section className="card overflow-hidden">
        <div className="grid gap-5 p-5 sm:p-6 lg:grid-cols-[auto_1fr_auto] lg:items-center">
          <span className="grid h-14 w-14 place-items-center rounded-2xl bg-brand-50 text-brand-700"><Map size={26} /></span>
          <div>
            <div className="flex flex-wrap items-center gap-2">
              <h2 className="section-title">Lộ trình TOPIK I trong 7 ngày</h2>
              {roadmap.plan?.status === 'COMPLETED' && <span className="badge bg-emerald-50 text-emerald-700"><CheckCircle2 size={14} /> Hoàn thành</span>}
            </div>
            {roadmap.plan ? <>
              <div className="mt-3 h-2.5 overflow-hidden rounded-full bg-slate-100"><div className="h-full rounded-full bg-gradient-to-r from-brand-500 to-violet-500" style={{ width: progressWidth(roadmap.plan.progressPercent) }} /></div>
              <p className="mt-2 text-sm text-slate-500">Đã hoàn thành {roadmap.plan.completedDays}/{roadmap.plan.totalDays} ngày · {roadmap.plan.totalStudiedMinutes} phút học</p>
            </> : <p className="mt-2 text-sm text-slate-500">Bắt đầu miễn phí để ôn nghe, đọc và làm Mini Test tổng kết.</p>}
          </div>
          <Link className="btn-primary justify-center" to={roadmap.plan?.status === 'COMPLETED' ? '/profile' : currentRoadmapDay ? `/roadmap/days/${currentRoadmapDay.dayNumber}` : '/roadmap'}>
            {roadmap.plan && roadmap.plan.status !== 'COMPLETED' ? `Tiếp tục ngày ${roadmap.plan.currentDay}` : roadmap.plan ? 'Xem kết quả' : 'Bắt đầu'} <ArrowRight size={18} />
          </Link>
        </div>
      </section>

      <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-5">
        <StatCard label="Mức độ thành thạo" value={percent(summary.averageMasteryScore)} hint={`${summary.totalSkillsTracked || 0} kỹ năng được theo dõi`} />
        <StatCard label="Độ tin cậy" value={percent(summary.averageConfidenceScore)} hint="Mức độ tin cậy của dữ liệu" tone="blue" />
        <StatCard label="Độ chính xác" value={stats.totalAttempts ? percent(stats.accuracyRate) : 'Chưa có dữ liệu'} hint={`${stats.totalCorrect || 0}/${stats.totalAttempts || 0} lượt đúng`} tone="violet" />
        <StatCard label="Cần xử lý" value={summary.pendingErrorCount || 0} hint={`${summary.highSeverityErrorCount || 0} lỗi mức cao`} tone="amber" />
        <StatCard label="Đề xuất" value={summary.pendingRecommendationCount || 0} hint="Hoạt động đang chờ" tone="blue" />
      </section>

      <section className="grid gap-6 xl:grid-cols-[1.25fr_0.75fr]">
        <div className="card p-5 sm:p-6">
          <div className="mb-5 flex items-center justify-between">
            <div><h2 className="section-title">Kỹ năng cần ưu tiên</h2><p className="text-sm text-slate-500">Mức độ thành thạo thấp nhất hiện tại</p></div>
            <Link className="text-sm font-semibold text-brand-700" to="/practice/session?source=smart-review">Ôn ngay →</Link>
          </div>
          {summary.weakestSkills?.length ? (
            <div className="space-y-4">
              {summary.weakestSkills.map((skill) => (
                <div key={skill.skillId}>
                  <div className="mb-1.5 flex justify-between text-sm"><span className="font-semibold">{skill.skillNameVi || skill.skillCode}</span><span>{percent(skill.masteryScore)}</span></div>
                  <div className="h-2 overflow-hidden rounded-full bg-slate-100"><div className="h-full rounded-full bg-brand-500" style={{ width: progressWidth(skill.masteryScore) }} /></div>
                </div>
              ))}
            </div>
          ) : <div className="empty-state">Làm quiz để hệ thống bắt đầu đánh giá kỹ năng.</div>}
        </div>

        <div className="card p-5 sm:p-6">
          <h2 className="section-title">Kế hoạch hôm nay</h2>
          <p className="mb-4 text-sm text-slate-500">{plan.message || 'Các hoạt động được ưu tiên cho bạn'}</p>
          {plan.items?.length ? <div className="space-y-3">{plan.items.map((item) => (
            <div className="rounded-xl border border-slate-100 bg-slate-50 p-3" key={item.recommendationId}>
              <div className="flex items-start justify-between gap-3"><span className="badge">{item.skillNameVi || recommendationLabel(item.type)}</span><span className="text-xs font-bold text-brand-700">{percent(item.priorityScore)}</span></div>
              <p className="mt-2 text-sm leading-6 text-slate-700">{item.reasonText}</p>
              <Link className="mt-3 inline-flex items-center gap-1 text-sm font-bold text-brand-700" to={item.actionPath || `/practice/session?source=recommendation&recommendationId=${item.recommendationId}`}>{item.actionLabel || 'Luyện ngay'} <ArrowRight size={15}/></Link>
            </div>
          ))}</div> : <div className="empty-state"><p>Chưa có kế hoạch phù hợp với dữ liệu hiện tại.</p><Link className="btn-primary mt-4" to="/recommendations">Tạo kế hoạch hôm nay</Link></div>}
          {plan.items?.length ? <Link className="btn-secondary mt-4 w-full" to="/recommendations">Xem tất cả đề xuất</Link> : null}
        </div>
      </section>

      <section className="card p-5 sm:p-6">
        <div className="mb-5 flex items-center justify-between"><div><h2 className="section-title">Lỗi gần đây</h2><p className="text-sm text-slate-500">Các điểm cần chú ý trong lần học tiếp theo</p></div><Link className="text-sm font-semibold text-brand-700" to="/errors">Xem tất cả →</Link></div>
        {summary.recentErrors?.length ? <div className="grid gap-3 md:grid-cols-2">{summary.recentErrors.map((item) => (
          <article className="rounded-xl border border-slate-200 p-4" key={item.errorId}>
            <div className="flex flex-wrap gap-2"><span className="badge">{item.errorType}</span><span className="badge">Lặp {item.repeatedCount} lần</span></div>
            <p className="mt-3 text-sm"><span className="text-rose-600 line-through">{item.originalText}</span><span className="mx-2">→</span><span className="font-semibold text-emerald-700">{item.correctedText}</span></p>
            <p className="mt-2 text-sm leading-6 text-slate-500">{item.explanationVi}</p>
          </article>
        ))}</div> : <div className="empty-state">Chưa có lỗi nào được ghi nhận.</div>}
      </section>
    </div>
  )
}
