import { useEffect, useMemo, useState } from 'react'
import {
  ArrowRight, AudioLines, BookOpenText, BrainCircuit, CalendarDays,
  Clock3, Ear, LibraryBig, MessageCircle, PenLine, Sparkles, Trophy,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { getCompetencyProfile } from '../api/profileApi'
import { getMiniTestResult, getSevenDayRoadmap } from '../api/roadmapApi'
import { assessmentLabel, calculateTopikReadiness, formatSkillScore } from '../profile/competencyProfile'

const skillMeta = {
  LISTENING: { icon: Ear, tone: 'bg-sky-50 text-sky-600', action: 'Luyện nghe' },
  SPEAKING: { icon: MessageCircle, tone: 'bg-violet-50 text-violet-600', action: 'Luyện nói' },
  READING: { icon: BookOpenText, tone: 'bg-emerald-50 text-emerald-600', action: 'Luyện đọc' },
  WRITING: { icon: PenLine, tone: 'bg-amber-50 text-amber-600', action: 'Luyện viết' },
  VOCABULARY: { icon: LibraryBig, tone: 'bg-rose-50 text-rose-600', action: 'Ôn từ vựng' },
  GRAMMAR: { icon: BrainCircuit, tone: 'bg-indigo-50 text-indigo-600', action: 'Ôn ngữ pháp' },
  PRONUNCIATION: { icon: AudioLines, tone: 'bg-cyan-50 text-cyan-600', action: 'Luyện phát âm' },
}

export default function ProfilePage() {
  const { user } = useAuth()
  const [roadmap, setRoadmap] = useState(null)
  const [miniTest, setMiniTest] = useState(null)
  const [competencies, setCompetencies] = useState(null)
  const [loading, setLoading] = useState(true)
  const [profileError, setProfileError] = useState('')

  useEffect(() => {
    let active = true
    Promise.allSettled([getCompetencyProfile(), getSevenDayRoadmap()])
      .then(async ([competencyResult, roadmapResult]) => {
        if (!active) return
        if (competencyResult.status === 'fulfilled') setCompetencies(competencyResult.value)
        else setProfileError('Chưa thể tải dữ liệu năng lực. Hãy thử lại sau.')
        if (roadmapResult.status === 'fulfilled') {
          const result = roadmapResult.value
          setRoadmap(result)
          if (result.plan?.status === 'COMPLETED') {
            try {
              const testResult = await getMiniTestResult()
              if (active) setMiniTest(testResult)
            } catch {
              // Mini Test chưa có kết quả không làm hỏng phần hồ sơ còn lại.
            }
          }
        }
      })
      .finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  const primarySkills = competencies?.primarySkills || []
  const readiness = useMemo(() => calculateTopikReadiness(primarySkills, miniTest), [primarySkills, miniTest])
  const currentDay = roadmap?.days?.find((day) => day.dayNumber === roadmap.plan?.currentDay)

  return <div className="space-y-6">
    <header className="flex flex-wrap items-end justify-between gap-4">
      <div><p className="eyebrow">Hồ sơ học tập</p><h1 className="page-title">Năng lực của {firstName(user?.fullName)}</h1><p className="page-subtitle">Điểm số chỉ xuất hiện khi bạn đã hoàn thành hoạt động có chấm điểm.</p></div>
      <div className="badge bg-white px-4 py-2 text-slate-600"><Sparkles size={16} className="text-brand-600" />{user?.email}</div>
    </header>

    {profileError && <div role="alert" className="rounded-2xl bg-amber-50 p-4 text-sm text-amber-900">{profileError}</div>}

    <section aria-labelledby="primary-skills-heading">
      <div className="mb-4 flex items-end justify-between gap-4"><div><p className="eyebrow">4 kỹ năng chính</p><h2 id="primary-skills-heading" className="section-title">Nghe · Nói · Đọc · Viết</h2></div></div>
      {loading ? <SkillCardsSkeleton /> : <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{primarySkills.map((skill) => <SkillCard key={skill.skill} skill={skill} />)}</div>}
    </section>

    <section className="grid gap-5 xl:grid-cols-[1.15fr_.85fr]">
      <div className="card p-5 sm:p-7">
        <div><p className="eyebrow">Bản đồ năng lực</p><h2 className="section-title">Cân bằng bốn kỹ năng</h2></div>
        {competencies?.radarAvailable ? <CompetencyRadar skills={primarySkills} /> : <div className="empty-state mt-5"><BrainCircuit className="mx-auto mb-3 text-brand-500" size={30} /><p className="font-bold text-ink">Hoàn thành thêm hoạt động để mở biểu đồ năng lực</p><p className="mt-1">Bạn cần có dữ liệu ở cả Nghe, Nói, Đọc và Viết.</p></div>}
      </div>
      <div className="card p-5 sm:p-7">
        <p className="eyebrow">Định hướng TOPIK</p><h2 className="section-title">Mức sẵn sàng hiện tại</h2>
        <div className="mt-5 rounded-3xl bg-gradient-to-br from-brand-600 to-violet-500 p-6 text-white"><p className="text-sm font-bold text-white/75">Nghe + Đọc + Mini Test</p><p className="mt-2 text-4xl font-black">{readiness == null ? 'Chưa đủ dữ liệu' : `${readiness}%`}</p><p className="mt-3 text-sm leading-6 text-white/80">Luyện nói không được dùng để tính mức sẵn sàng TOPIK I.</p></div>
        <Link className="btn-secondary mt-4 w-full" to="/roadmap">Mở lộ trình TOPIK <ArrowRight size={17} /></Link>
      </div>
    </section>

    <section aria-labelledby="foundation-skills-heading">
      <div className="mb-4"><p className="eyebrow">Năng lực nền tảng</p><h2 id="foundation-skills-heading" className="section-title">Từ vựng · Ngữ pháp · Phát âm</h2></div>
      <div className="grid gap-4 md:grid-cols-3">{(competencies?.foundationSkills || []).map((skill) => <SkillCard key={skill.skill} skill={skill} compact />)}</div>
    </section>

    <section className="card p-5 sm:p-7">
      <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="eyebrow">Tiến độ học tập</p><h2 className="section-title">Lộ trình TOPIK I 7 ngày</h2></div><Link className="btn-secondary" to={roadmap?.plan?.status === 'COMPLETED' ? '/roadmap' : currentDay ? `/roadmap/days/${currentDay.dayNumber}` : '/roadmap'}>Mở lộ trình <ArrowRight size={17} /></Link></div>
      {roadmap?.plan ? <><div className="mt-5 progress-track"><div className="progress-fill" style={{ width: `${Math.min(100, roadmap.plan.progressPercent || 0)}%` }} /></div><div className="mt-5 grid gap-3 sm:grid-cols-3"><ProgressMetric icon={CalendarDays} label="Ngày hoàn thành" value={`${roadmap.plan.completedDays}/${roadmap.plan.totalDays}`} /><ProgressMetric icon={Clock3} label="Thời gian đã học" value={`${roadmap.plan.totalStudiedMinutes} phút`} /><ProgressMetric icon={Trophy} label="Mini Test gần nhất" value={miniTest ? `${miniTest.totalCorrect}/${miniTest.totalQuestions} · ${Math.round(miniTest.accuracy)}%` : 'Chưa hoàn thành'} /></div></> : <div className="empty-state mt-5">Bạn chưa bắt đầu lộ trình. Hãy dành khoảng 20 phút mỗi ngày để tạo nhịp học đều.</div>}
    </section>
  </div>
}

function SkillCard({ skill, compact = false }) {
  const meta = skillMeta[skill.skill] || skillMeta.GRAMMAR
  const Icon = meta.icon
  const score = skill.score
  return <article className="card-interactive p-5">
    <div className="flex items-start justify-between gap-3"><span className={`grid h-11 w-11 place-items-center rounded-2xl ${meta.tone}`}><Icon size={21} /></span><span className={`badge ${skill.status === 'ASSESSED' ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'}`}>{assessmentLabel(skill.status)}</span></div>
    <h3 className="mt-4 text-lg font-black text-ink">{skill.displayName}</h3><p className={`${score == null ? 'text-xl' : 'text-3xl'} mt-1 font-black text-brand-700`}>{formatSkillScore(score)}</p>
    {score != null && <div className="mt-3 progress-track" aria-label={`${skill.displayName}: ${Math.round(score)} phần trăm`}><div className="progress-fill" style={{ width: `${score}%` }} /></div>}
    <p className="mt-3 text-xs leading-5 text-slate-500">{skill.evidenceCount ? `${skill.evidenceCount} bằng chứng · độ tin cậy ${Math.round(skill.confidenceScore || 0)}%` : 'Chưa có hoạt động được chấm điểm.'}</p>
    {!compact && <Link className="mt-4 inline-flex items-center gap-1 text-sm font-bold text-brand-700" to="/courses/topik-i/level-1/chapters/1">{meta.action} <ArrowRight size={15} /></Link>}
  </article>
}

function CompetencyRadar({ skills }) {
  const ordered = ['LISTENING', 'SPEAKING', 'READING', 'WRITING'].map((key) => skills.find((item) => item.skill === key))
  const coordinates = [[120, 25], [215, 120], [120, 215], [25, 120]]
  const points = ordered.map((skill, index) => { const ratio = (skill?.score || 0) / 100; const [x, y] = coordinates[index]; return `${120 + (x - 120) * ratio},${120 + (y - 120) * ratio}` }).join(' ')
  return <div className="mt-4 grid items-center gap-4 md:grid-cols-[260px_1fr]"><svg viewBox="0 0 240 240" role="img" aria-label="Biểu đồ năng lực Nghe, Nói, Đọc, Viết" className="mx-auto w-full max-w-64"><polygon points="120,25 215,120 120,215 25,120" fill="#f1efff" stroke="#cdc4ff" /><polygon points="120,72.5 167.5,120 120,167.5 72.5,120" fill="none" stroke="#ddd8ff" /><line x1="120" y1="25" x2="120" y2="215" stroke="#ddd8ff"/><line x1="25" y1="120" x2="215" y2="120" stroke="#ddd8ff"/><polygon points={points} fill="rgba(109,85,247,.28)" stroke="#6d55f7" strokeWidth="3" />{points.split(' ').map((point) => { const [cx, cy] = point.split(','); return <circle key={point} cx={cx} cy={cy} r="4" fill="#5840dc"/> })}</svg><ul className="grid grid-cols-2 gap-3">{ordered.map((skill) => <li key={skill.skill} className="rounded-2xl bg-slate-50 p-3"><p className="text-xs font-bold text-slate-500">{skill.displayName}</p><p className="mt-1 text-xl font-black text-ink">{Math.round(skill.score)}%</p></li>)}</ul></div>
}

function SkillCardsSkeleton() { return <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{[1, 2, 3, 4].map((item) => <div key={item} className="card h-48 animate-pulse bg-slate-100" />)}</div> }
function ProgressMetric({ icon: Icon, label, value }) { return <div className="rounded-2xl bg-slate-50 p-4"><Icon className="text-brand-600" size={20} /><p className="mt-3 text-xs font-bold uppercase tracking-wide text-slate-400">{label}</p><p className="mt-1 text-lg font-black text-ink">{value}</p></div> }
function firstName(fullName) { return fullName?.trim().split(/\s+/).at(-1) || 'bạn' }
