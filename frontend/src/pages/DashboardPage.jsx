import { useEffect, useState } from 'react'
import { ArrowRight, Clock3, Map, Sparkles } from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { getDashboardSummary, getLearningStats, getTodayPlan } from '../api/dashboardApi'
import { getSevenDayRoadmap } from '../api/roadmapApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import StatCard from '../components/StatCard'
import { formatAdaptivePercent } from '../adaptive/adaptivePresentation'
import { dashboardPrimaryAction, errorTypeLabel, recommendationTitle, severityLabel } from '../dashboard/dashboardPresentation'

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
  const primaryAction = dashboardPrimaryAction(plan, roadmap)
  const roadmapProgress = roadmap.plan?.progressPercent || 0

  return (
    <div className="space-y-7">
      <Hero user={user} action={primaryAction} />

      <section className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
        <StatCard
          to="/profile"
          label="Năng lực tổng quan"
          value={percent(summary.averageMasteryScore)}
          hint={stats.totalAttempts ? `Ước tính từ ${stats.totalAttempts} lượt luyện tập` : 'Chưa có lượt luyện để đánh giá'}
        />
        <StatCard
          label="Tiến độ lộ trình"
          value={roadmap.plan ? `${Math.round(roadmapProgress)}%` : 'Chưa bắt đầu'}
          hint={roadmap.plan ? `${roadmap.plan.completedDays}/${roadmap.plan.totalDays} ngày hoàn thành` : 'Lộ trình TOPIK I 7 ngày'}
          tone="blue"
        />
        <StatCard
          label="Độ chính xác"
          value={stats.totalAttempts ? percent(stats.accuracyRate) : 'Chưa có dữ liệu'}
          hint={stats.totalAttempts ? `${stats.totalCorrect}/${stats.totalAttempts} lượt trả lời đúng` : 'Hãy hoàn thành một bài luyện'}
          tone="violet"
        />
        <StatCard
          label="Nhiệm vụ hôm nay"
          value={plan.items?.length || 0}
          hint={plan.items?.length ? 'Tối đa 3 nhiệm vụ ưu tiên' : 'Bạn có thể tạo kế hoạch mới'}
          tone="amber"
        />
      </section>

      {roadmap.plan && <RoadmapProgress plan={roadmap.plan} progress={roadmapProgress} />}

      <section className="grid gap-6 xl:grid-cols-2">
        <WeakSkills items={summary.weakestSkills || []} />
        <TodayPlan items={(plan.items || []).slice(0, 3)} />
      </section>

      <RecentErrors items={summary.recentErrors || []} />
    </div>
  )
}

function Hero({ user, action }) {
  return (
    <header className="relative overflow-hidden rounded-[2rem] bg-gradient-to-br from-ink via-brand-900 to-brand-700 p-6 text-white shadow-lift sm:p-9">
      <div className="absolute -right-10 -top-16 h-48 w-48 rounded-full bg-brand-400/20" />
      <Sparkles className="absolute right-8 top-7 animate-float text-sunny" size={34} />
      <p className="text-sm font-bold text-mint">Việc nên làm tiếp theo</p>
      <h1 className="mt-2 max-w-2xl text-3xl font-black tracking-tight sm:text-4xl">
        Chào {user?.fullName?.split(' ')[0] || 'bạn'}, tiếp tục với {action.detail}
      </h1>
      <p className="mt-3 max-w-xl text-sm leading-6 text-white/70">Một hành động rõ ràng để bạn bắt đầu ngay, không cần tự tìm nội dung.</p>
      <Link to={action.path} className="mt-6 inline-flex min-h-12 items-center gap-2 rounded-2xl bg-white px-5 font-black text-brand-700 hover:bg-brand-50">
        {action.label} <ArrowRight size={18} />
      </Link>
    </header>
  )
}

function RoadmapProgress({ plan, progress }) {
  return (
    <section className="card p-5 sm:p-6" aria-label="Tiến độ lộ trình TOPIK I">
      <div className="flex items-center gap-3">
        <span className="grid h-11 w-11 place-items-center rounded-2xl bg-brand-50 text-brand-700"><Map size={22} /></span>
        <div><h2 className="font-black text-ink">Lộ trình TOPIK I</h2><p className="text-sm text-slate-500">Đã học {plan.totalStudiedMinutes} phút</p></div>
      </div>
      <div className="mt-4 progress-track"><div className="progress-fill" style={{ width: progressWidth(progress) }} /></div>
    </section>
  )
}

function WeakSkills({ items }) {
  return (
    <section className="card p-5 sm:p-6">
      <div className="mb-5 flex items-center justify-between gap-3">
        <div><h2 className="section-title">Kỹ năng cần ưu tiên</h2><p className="text-sm text-slate-500">Các kỹ năng có mức nắm vững thấp hơn</p></div>
        <Link className="min-h-11 py-3 text-sm font-semibold text-brand-700" to="/profile">Xem hồ sơ →</Link>
      </div>
      {items.length ? (
        <div className="space-y-4">
          {items.map((skill) => (
            <div key={skill.skillId}>
              <div className="mb-1.5 flex justify-between text-sm"><span className="font-semibold">{skill.skillNameVi || 'Kỹ năng đang theo dõi'}</span><span>{percent(skill.masteryScore)}</span></div>
              <div className="progress-track"><div className="progress-fill" style={{ width: progressWidth(skill.masteryScore) }} /></div>
            </div>
          ))}
        </div>
      ) : <div className="empty-state">Hoàn thành một bài luyện để hệ thống bắt đầu đánh giá kỹ năng.</div>}
    </section>
  )
}

function TodayPlan({ items }) {
  return (
    <section className="card p-5 sm:p-6">
      <h2 className="section-title">Kế hoạch hôm nay</h2>
      <p className="mb-4 text-sm text-slate-500">Tối đa 3 nhiệm vụ phù hợp nhất với dữ liệu hiện tại.</p>
      {items.length ? (
        <div className="space-y-3">
          {items.map((item) => (
            <article className="rounded-2xl border border-slate-100 bg-slate-50 p-4" key={item.recommendationId}>
              <h3 className="font-black text-ink">{item.skillNameVi || recommendationTitle(item.type)}</h3>
              <p className="mt-2 text-sm leading-6 text-slate-600">{item.reasonText}</p>
              <div className="mt-3 flex flex-wrap items-center justify-between gap-3">
                <span className="inline-flex items-center gap-1 text-xs font-bold text-slate-500"><Clock3 size={15} />{item.estimatedMinutes || 5} phút</span>
                <Link className="inline-flex min-h-11 items-center gap-1 font-bold text-brand-700" to={item.actionPath}>{item.actionLabel} <ArrowRight size={15} /></Link>
              </div>
            </article>
          ))}
        </div>
      ) : <div className="empty-state"><p>Chưa có nhiệm vụ phù hợp với dữ liệu hiện tại.</p><Link className="btn-primary mt-4" to="/recommendations">Tạo kế hoạch hôm nay</Link></div>}
      {items.length > 0 && <Link className="btn-secondary mt-4 w-full" to="/recommendations">Xem toàn bộ kế hoạch</Link>}
    </section>
  )
}

function RecentErrors({ items }) {
  return (
    <section className="card p-5 sm:p-6">
      <div className="mb-5 flex items-center justify-between gap-3">
        <div><h2 className="section-title">Lỗi gần đây</h2><p className="text-sm text-slate-500">Mỗi lỗi chỉ xuất hiện một lần, kể cả khi liên quan nhiều kỹ năng.</p></div>
        <Link className="min-h-11 py-3 text-sm font-semibold text-brand-700" to="/errors">Xem tất cả →</Link>
      </div>
      {items.length ? (
        <div className="grid gap-3 md:grid-cols-2">
          {items.map((item) => (
            <article className="rounded-2xl border border-slate-200 p-4" key={item.errorId}>
              <div className="flex flex-wrap gap-2"><span className="badge">{errorTypeLabel(item.errorType)}</span><span className="badge bg-amber-50 text-amber-800">{severityLabel(item.severity)}</span>{item.repeatedCount > 1 && <span className="badge">Đã gặp {item.repeatedCount} lần</span>}</div>
              <p className="mt-3 text-sm"><span className="text-rose-600 line-through">{item.originalText}</span><span className="mx-2">→</span><span className="font-semibold text-emerald-700">{item.correctedText}</span></p>
              <p className="mt-2 text-sm leading-6 text-slate-500">{item.explanationVi}</p>
              <Link className="mt-3 inline-flex min-h-11 items-center gap-1 font-bold text-brand-700" to={`/practice/session?source=error&errorEntryId=${item.errorId}`}>Luyện lỗi này <ArrowRight size={15} /></Link>
            </article>
          ))}
        </div>
      ) : <div className="empty-state">Chưa có lỗi nào được ghi nhận.</div>}
    </section>
  )
}
