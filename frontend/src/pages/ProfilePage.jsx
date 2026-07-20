import { useEffect, useMemo, useState } from 'react'
import {
  ArrowRight, AudioLines, BookOpenText, BrainCircuit, CalendarDays,
  Clock3, Ear, LibraryBig, MessageCircle, PenLine, Sparkles, Target, Trophy,
} from 'lucide-react'
import { Link } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { getActiveGoal } from '../api/goalApi'
import { getCompetencyProfile } from '../api/profileApi'
import { getMiniTestResult, getSevenDayRoadmap } from '../api/roadmapApi'
import {
  assessedSkillCount, assessmentLabel, buildTopikReadiness, formatSkillScore,
} from '../profile/competencyProfile'

const skillMeta = {
  LISTENING: { icon: Ear, tone: 'bg-sky-50 text-sky-600', action: 'Luyện nghe', path: '/practice/session?source=skill&skill=LISTENING' },
  SPEAKING: { icon: MessageCircle, tone: 'bg-violet-50 text-violet-600', action: 'Tự luyện nói', path: '/courses/topik-i/level-1/chapters/1' },
  READING: { icon: BookOpenText, tone: 'bg-emerald-50 text-emerald-600', action: 'Luyện đọc', path: '/practice/session?source=skill&skill=READING' },
  WRITING: { icon: PenLine, tone: 'bg-amber-50 text-amber-600', action: 'Luyện viết', path: '/writing' },
  VOCABULARY: { icon: LibraryBig, tone: 'bg-rose-50 text-rose-600' },
  GRAMMAR: { icon: BrainCircuit, tone: 'bg-indigo-50 text-indigo-600' },
  PRONUNCIATION: { icon: AudioLines, tone: 'bg-cyan-50 text-cyan-600' },
}

const goalLabels = {
  COMMUNICATION: 'Giao tiếp', TOPIK: 'Thi TOPIK I', STUDY_ABROAD: 'Du học',
  WORK: 'Công việc', TRAVEL: 'Du lịch', GENERAL: 'Học tổng quát',
}
const focusLabels = {
  BALANCED: 'Cân bằng', VOCABULARY: 'Từ vựng', GRAMMAR: 'Ngữ pháp',
  READING: 'Đọc', WRITING: 'Viết', LISTENING: 'Nghe', SPEAKING: 'Nói',
}

export default function ProfilePage() {
  const { user } = useAuth()
  const [activeSection, setActiveSection] = useState('overview')
  const [goal, setGoal] = useState(null)
  const [roadmap, setRoadmap] = useState(null)
  const [miniTest, setMiniTest] = useState(null)
  const [competencies, setCompetencies] = useState(null)
  const [loading, setLoading] = useState(true)
  const [profileError, setProfileError] = useState('')

  useEffect(() => {
    let active = true
    const load = async () => {
      const [competencyResult, goalResult] = await Promise.allSettled([
        getCompetencyProfile(), getActiveGoal(),
      ])
      if (!active) return

      if (competencyResult.status === 'fulfilled') setCompetencies(competencyResult.value)
      else setProfileError('Chưa thể tải dữ liệu năng lực. Hãy thử tải lại trang.')

      const currentGoal = goalResult.status === 'fulfilled' ? goalResult.value : null
      setGoal(currentGoal)
      if (currentGoal?.goalType === 'TOPIK') {
        try {
          const roadmapResult = await getSevenDayRoadmap()
          if (!active) return
          setRoadmap(roadmapResult)
          if (roadmapResult.plan?.status === 'COMPLETED') {
            try {
              const result = await getMiniTestResult()
              if (active) setMiniTest(result)
            } catch {
              // Chưa có kết quả Mini Test là trạng thái hợp lệ.
            }
          }
        } catch {
          // Lỗi lộ trình không làm hỏng các phần hồ sơ còn lại.
        }
      }
    }
    load().finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [])

  const primarySkills = competencies?.primarySkills || []
  const readiness = useMemo(() => buildTopikReadiness(primarySkills, miniTest), [primarySkills, miniTest])
  const currentDay = roadmap?.days?.find((day) => day.dayNumber === roadmap.plan?.currentDay)

  return <div className="space-y-6">
    <header className="flex flex-wrap items-end justify-between gap-4">
      <div><p className="eyebrow">Hồ sơ học tập</p><h1 className="page-title">Năng lực của {firstName(user?.fullName)}</h1><p className="page-subtitle">Theo dõi năng lực, mục tiêu và tiến độ từ các hoạt động đã được chấm.</p></div>
      <div className="badge bg-white px-4 py-2 text-slate-600"><Sparkles size={16} className="text-brand-600" />{user?.email}</div>
    </header>

    {profileError && <div role="alert" className="rounded-2xl bg-amber-50 p-4 text-sm text-amber-900">{profileError}</div>}

    <nav className="grid grid-cols-3 gap-2 rounded-2xl bg-white p-2 shadow-sm md:hidden" aria-label="Các phần hồ sơ">
      {[['overview', 'Tổng quan'], ['skills', 'Kỹ năng'], ['progress', 'Tiến độ']].map(([key, label]) => <button key={key} type="button" aria-pressed={activeSection === key} onClick={() => setActiveSection(key)} className={`min-h-11 rounded-xl px-2 text-sm font-bold ${activeSection === key ? 'bg-brand-600 text-white' : 'text-slate-600'}`}>{label}</button>)}
    </nav>

    <section className={sectionClass(activeSection, 'overview')} aria-label="Tổng quan hồ sơ">
      <GoalCard goal={goal} />
      <TopikReadinessCard goal={goal} readiness={readiness} miniTest={miniTest} />
    </section>

    <section className={sectionClass(activeSection, 'skills')} aria-labelledby="primary-skills-heading">
      <div className="mb-4"><p className="eyebrow">Năng lực tiếng Hàn tổng quát</p><h2 id="primary-skills-heading" className="section-title">Nghe · Nói · Đọc · Viết</h2></div>
      {loading ? <SkillCardsSkeleton /> : <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{primarySkills.map((skill) => <SkillCard key={skill.skill} skill={skill} />)}</div>}
      <div className="card mt-5 p-5 sm:p-7">
        <p className="eyebrow">Bản đồ năng lực</p><h2 className="section-title">Cân bằng bốn kỹ năng</h2>
        {competencies?.radarAvailable ? <CompetencyMap skills={primarySkills} /> : <div className="empty-state mt-5"><BrainCircuit className="mx-auto mb-3 text-brand-500" size={30} /><p className="font-bold text-ink">Cần dữ liệu của ít nhất hai kỹ năng</p><p className="mt-1">Hoàn thành bài Nghe, Đọc hoặc Viết có chấm điểm để mở bản đồ năng lực.</p></div>}
      </div>
      <div className="mt-5"><p className="eyebrow">Năng lực nền tảng</p><h2 className="section-title">Từ vựng · Ngữ pháp · Phát âm</h2></div>
      <div className="mt-4 grid gap-4 md:grid-cols-3">{(competencies?.foundationSkills || []).map((skill) => <SkillCard key={skill.skill} skill={skill} compact />)}</div>
    </section>

    <section className={sectionClass(activeSection, 'progress')} aria-label="Tiến độ học tập">
      <RoadmapProgress goal={goal} roadmap={roadmap} miniTest={miniTest} currentDay={currentDay} />
    </section>
  </div>
}

function GoalCard({ goal }) {
  return <article className="card p-5 sm:p-7">
    <div className="flex flex-wrap items-start justify-between gap-4"><div><p className="eyebrow">Mục tiêu học</p><h2 className="section-title">{goal ? goalLabels[goal.goalType] || 'Mục tiêu hiện tại' : 'Bạn chưa đặt mục tiêu'}</h2></div><Link className="btn-secondary" to="/goals">{goal ? 'Chỉnh sửa mục tiêu' : 'Đặt mục tiêu'} <ArrowRight size={17} /></Link></div>
    {goal ? <div className="mt-5 grid gap-3 sm:grid-cols-3"><ProgressMetric icon={Clock3} label="Thời gian mỗi ngày" value={`${goal.dailyStudyMinutes} phút`} /><ProgressMetric icon={CalendarDays} label={goal.goalType === 'TOPIK' ? 'Ngày thi dự kiến' : 'Ngày mục tiêu'} value={formatDate(goal.targetDate)} /><ProgressMetric icon={Target} label="Kỹ năng ưu tiên" value={focusLabels[goal.focusSkill] || 'Cân bằng'} /></div> : <p className="mt-4 text-sm leading-6 text-slate-600">Mục tiêu giúp hệ thống ưu tiên nội dung và thời lượng phù hợp với bạn.</p>}
  </article>
}

function TopikReadinessCard({ goal, readiness, miniTest }) {
  if (goal?.goalType !== 'TOPIK') return <article className="card p-5 sm:p-7"><p className="eyebrow">Định hướng TOPIK</p><h2 className="section-title">Chỉ bật khi bạn cần ôn thi</h2><p className="mt-3 text-sm leading-6 text-slate-600">Bạn đang học theo mục tiêu {goal ? `“${goalLabels[goal.goalType]}”` : 'chưa xác định'}. Phần này không ảnh hưởng đến năng lực tiếng Hàn tổng quát.</p><Link className="btn-secondary mt-5" to="/goals?goalType=TOPIK">Đặt mục tiêu TOPIK <ArrowRight size={17} /></Link></article>

  return <article className="card p-5 sm:p-7"><p className="eyebrow">Định hướng TOPIK I</p><h2 className="section-title">Mức sẵn sàng hiện tại</h2>
    {readiness ? <div className="mt-5 rounded-3xl bg-gradient-to-br from-brand-600 to-violet-500 p-6 text-white"><p className="text-sm font-bold text-white/75">Từ Nghe, Đọc và Mini Test gần nhất</p><p className="mt-2 text-4xl font-black">{readiness.score}%</p><p className="mt-3 font-bold">Nghe {readiness.listeningScore}% · Đọc {readiness.readingScore}%</p><p className="mt-2 text-sm text-white/80">Mức ổn định: {readiness.stability}. Bạn nên ưu tiên cải thiện phần {readiness.improvement}.</p></div> : <div className="empty-state mt-5"><p className="font-bold text-ink">Chưa đủ dữ liệu để ước tính</p><p className="mt-1">Cần kết quả Nghe, Đọc và Mini Test. Nói và Viết không được tính vào TOPIK I readiness.</p></div>}
    <Link className="btn-secondary mt-4 w-full" to={miniTest ? `/practice/session?source=skill&skill=${readiness?.improvement === 'Đọc' ? 'READING' : 'LISTENING'}` : '/roadmap'}>{miniTest ? `Luyện thêm phần ${readiness?.improvement || 'Nghe'}` : 'Làm bài kiểm tra ngắn'} <ArrowRight size={17} /></Link>
  </article>
}

function SkillCard({ skill, compact = false }) {
  const meta = skillMeta[skill.skill] || skillMeta.GRAMMAR
  const Icon = meta.icon
  const score = skill.score
  const speaking = skill.skill === 'SPEAKING'
  const statusLabel = assessmentLabel(skill.dataStatus || skill.status, skill.dataStatusLabel)
  const sufficientData = skill.dataStatus === 'SUFFICIENT_DATA' || skill.status === 'ASSESSED'
  return <article className="card-interactive p-5">
    <div className="flex items-start justify-between gap-3"><span className={`grid h-11 w-11 place-items-center rounded-2xl ${meta.tone}`}><Icon size={21} /></span><span className={`badge ${sufficientData ? 'bg-emerald-50 text-emerald-700' : 'bg-slate-100 text-slate-600'}`}>{statusLabel}</span></div>
    <h3 className="mt-4 text-lg font-black text-ink">{skill.displayName}</h3><p className={`${score == null ? 'text-xl' : 'text-3xl'} mt-1 font-black text-brand-700`}>{formatSkillScore(score)}</p>
    {score != null && <div className="mt-3 progress-track" aria-label={`${skill.displayName}: ${Math.round(score)} phần trăm`}><div className="progress-fill" style={{ width: `${score}%` }} /></div>}
    <p className="mt-3 text-xs leading-5 text-slate-500">{speaking ? 'Hoạt động nói hiện là tự luyện, chưa tạo điểm đánh giá.' : skill.evidenceCount ? `${skill.evidenceCount} lượt đã được dùng để đánh giá · ${statusLabel}` : 'Chưa có hoạt động được chấm điểm.'}</p>
    {!!skill.weakTopics?.length && <p className="mt-2 text-xs font-semibold text-amber-700">Cần ưu tiên: {skill.weakTopics.join(', ')}</p>}
    {!compact && <Link className="mt-4 inline-flex min-h-11 items-center gap-1 text-sm font-bold text-brand-700" to={meta.path}>{meta.action} <ArrowRight size={15} /></Link>}
  </article>
}

function CompetencyMap({ skills }) {
  const ordered = ['LISTENING', 'SPEAKING', 'READING', 'WRITING'].map((key) => skills.find((item) => item.skill === key)).filter(Boolean)
  const count = assessedSkillCount(ordered)
  const missing = ordered.filter((item) => item.score == null).map((item) => item.displayName)
  return <div className="mt-5"><div className="space-y-4">{ordered.map((skill) => <div key={skill.skill}><div className="mb-2 flex justify-between gap-4 text-sm"><span className="font-bold text-ink">{skill.displayName}</span><span className={skill.score == null ? 'text-slate-400' : 'font-black text-brand-700'}>{formatSkillScore(skill.score)}</span></div><div className="h-3 overflow-hidden rounded-full bg-slate-100">{skill.score != null && <div className="h-full rounded-full bg-gradient-to-r from-brand-500 to-violet-500" style={{ width: `${skill.score}%` }} />}</div></div>)}</div><p className="mt-5 text-sm leading-6 text-slate-500">Bản đồ được tạo từ {count}/4 kỹ năng.{missing.length ? ` ${missing.join(', ')} chưa có dữ liệu đánh giá.` : ''}</p></div>
}

function RoadmapProgress({ goal, roadmap, miniTest, currentDay }) {
  if (goal?.goalType !== 'TOPIK') return <article className="card p-5 sm:p-7"><p className="eyebrow">Tiến độ học tập</p><h2 className="section-title">Tiến độ theo mục tiêu của bạn</h2><div className="empty-state mt-5">Lộ trình TOPIK I chỉ xuất hiện khi bạn chọn mục tiêu thi TOPIK. <Link className="mt-3 inline-flex font-bold text-brand-700" to="/goals?goalType=TOPIK">Đặt mục tiêu TOPIK</Link></div></article>
  return <article className="card p-5 sm:p-7"><div className="flex flex-wrap items-start justify-between gap-4"><div><p className="eyebrow">Tiến độ học tập</p><h2 className="section-title">Lộ trình TOPIK I 7 ngày</h2></div><Link className="btn-secondary" to={roadmap?.plan?.status === 'COMPLETED' ? '/roadmap' : currentDay ? `/roadmap/days/${currentDay.dayNumber}` : '/roadmap'}>Mở lộ trình <ArrowRight size={17} /></Link></div>
    {roadmap?.plan ? <><div className="mt-5 progress-track"><div className="progress-fill" style={{ width: `${Math.min(100, roadmap.plan.progressPercent || 0)}%` }} /></div><div className="mt-5 grid gap-3 sm:grid-cols-3"><ProgressMetric icon={CalendarDays} label="Ngày hoàn thành" value={`${roadmap.plan.completedDays}/${roadmap.plan.totalDays}`} /><ProgressMetric icon={Clock3} label="Thời gian đã học" value={`${roadmap.plan.totalStudiedMinutes} phút`} /><ProgressMetric icon={Trophy} label="Mini Test gần nhất" value={miniTest ? `${miniTest.totalCorrect}/${miniTest.totalQuestions} · ${Math.round(miniTest.accuracy)}%` : 'Chưa hoàn thành'} /></div></> : <div className="empty-state mt-5">Bạn chưa bắt đầu lộ trình. Hãy dành khoảng 20 phút mỗi ngày để tạo nhịp học đều.</div>}
  </article>
}

function SkillCardsSkeleton() { return <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">{[1, 2, 3, 4].map((item) => <div key={item} className="card h-48 animate-pulse bg-slate-100" />)}</div> }
function ProgressMetric({ icon: Icon, label, value }) { return <div className="rounded-2xl bg-slate-50 p-4"><Icon className="text-brand-600" size={20} /><p className="mt-3 text-xs font-bold uppercase tracking-wide text-slate-400">{label}</p><p className="mt-1 text-lg font-black text-ink">{value}</p></div> }
function firstName(fullName) { return fullName?.trim().split(/\s+/).at(-1) || 'bạn' }
function formatDate(value) { return value ? new Intl.DateTimeFormat('vi-VN').format(new Date(`${value}T00:00:00`)) : 'Chưa đặt' }
function sectionClass(active, key) { return `${active === key ? 'grid' : 'hidden'} gap-5 md:grid md:grid-cols-1 ${key === 'overview' ? 'xl:grid-cols-2' : ''}` }
