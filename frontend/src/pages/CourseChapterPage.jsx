import { BookOpen, Check, Clock3, Construction, LockKeyhole, Play } from 'lucide-react'
import { useEffect, useState } from 'react'
import { useNavigate, useParams } from 'react-router-dom'
import { getTopikOneLevelOneCourse } from '../api/learningApi'
import CourseBreadcrumbs from '../components/CourseBreadcrumbs'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import { isLessonDeveloping, lessonPath } from '../learning/lessonAvailability'

const statuses = {
  COMPLETED: ['Đã hoàn thành', Check, 'bg-emerald-50 text-emerald-700'],
  IN_PROGRESS: ['Đang học', Play, 'bg-brand-50 text-brand-700'],
  AVAILABLE: ['Sẵn sàng', BookOpen, 'bg-sky-50 text-sky-700'],
  DEVELOPING: ['Đang phát triển', Construction, 'bg-violet-50 text-violet-700'],
  LOCKED_PREREQUISITE: ['Hoàn thành bài trước', LockKeyhole, 'bg-slate-100 text-slate-600'],
  LOCKED_PREMIUM: ['Premium', LockKeyhole, 'bg-amber-50 text-amber-700'],
}

export default function CourseChapterPagePhaseOne() {
  const { chapterNumber } = useParams()
  const navigate = useNavigate()
  const [data, setData] = useState(null)
  const [error, setError] = useState('')

  useEffect(() => {
    getTopikOneLevelOneCourse().then((course) => {
      const chapter = course.chapters?.find((item) => String(item.orderIndex) === chapterNumber)
      if (!chapter) throw new Error('Không tìm thấy chương học.')
      setData({ course, chapter })
    }).catch((err) => setError(err.message))
  }, [chapterNumber])

  if (error) return <ErrorMessage message={error}/>
  if (!data) return <Loading label="Đang tải nội dung chương..."/>
  const { course, chapter } = data
  const readyCount = chapter.lessons?.filter((lesson) => !isLessonDeveloping(lesson)).length || 0

  return <div className="space-y-7">
    <CourseBreadcrumbs items={[{ label: 'Khóa học', to: '/courses' }, { label: 'TOPIK I', to: '/courses/topik-i' }, { label: 'Cấp 1', to: '/courses/topik-i/level-1' }, { label: `Chương ${chapter.orderIndex}` }]}/>
    <header className="rounded-[2rem] bg-gradient-to-br from-brand-700 to-violet-600 p-7 text-white shadow-lift sm:p-9">
      <p className="text-xs font-bold uppercase tracking-[.2em] text-brand-100">{course.courseTitle}</p>
      <h1 className="mt-3 text-3xl font-black">{chapter.title}</h1>
      <p className="mt-3 max-w-2xl text-white/80">{chapter.description}</p>
      <p className="mt-5 text-sm font-bold">Miễn phí · {readyCount} bài có nội dung · Mở tuần tự</p>
    </header>
    <section className="grid gap-4 lg:grid-cols-2">{chapter.lessons?.map((lesson, index) => {
      const developing = isLessonDeveloping(lesson)
      const status = developing ? 'DEVELOPING' : lesson.status
      const [label, Icon, classes] = statuses[status] || statuses.LOCKED_PREREQUISITE
      const locked = developing || status === 'LOCKED_PREREQUISITE' || status === 'LOCKED_PREMIUM'
      return <button key={lesson.id} type="button" disabled={locked} onClick={() => navigate(lessonPath(lesson))} className="card-interactive flex min-h-40 items-start gap-4 p-5 text-left disabled:cursor-not-allowed disabled:opacity-65 disabled:hover:translate-y-0">
        <span className={`grid h-12 w-12 shrink-0 place-items-center rounded-2xl ${classes}`}><Icon size={22}/></span>
        <span className="min-w-0 flex-1">
          <span className="flex flex-wrap justify-between gap-2"><span className="text-xs font-bold uppercase tracking-widest text-slate-400">{lesson.lessonKind === 'MINI_TEST' ? 'Mini Test' : `Bài ${index + 1}`}</span><span className={`badge ${classes}`}>{label}</span></span>
          <span className="mt-2 block text-lg font-black text-ink">{lesson.title}</span>
          <span className="mt-1 block text-sm leading-6 text-slate-500">{developing ? 'Nội dung bài học đang được hoàn thiện.' : lesson.description}</span>
          <span className="mt-3 flex items-center gap-1 text-xs font-semibold text-slate-500"><Clock3 size={15}/>{lesson.estimatedMinutes} phút</span>
        </span>
      </button>
    })}</section>
  </div>
}
