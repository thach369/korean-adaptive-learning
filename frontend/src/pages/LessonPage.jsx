import { ArrowLeft, BookOpen, Clock3, Construction, Play } from 'lucide-react'
import { useEffect, useState } from 'react'
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom'
import { getLesson, getTopikOneLevelOneCourse, startLesson } from '../api/learningApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import LessonPlayer from '../components/lesson/LessonPlayer'
import { findAvailableLesson, lessonPath } from '../learning/lessonAvailability'

const chapterPath = '/courses/topik-i/level-1/chapters/1'

export default function LessonPagePhaseOne() {
  const { lessonId } = useParams()
  const navigate = useNavigate()
  const [searchParams] = useSearchParams()
  const [lesson, setLesson] = useState(null)
  const [fallback, setFallback] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [starting, setStarting] = useState(false)
  const [playing, setPlaying] = useState(false)
  const requestedReview = searchParams.get('mode') === 'review'

  useEffect(() => {
    let active = true
    setLoading(true); setError('')
    getLesson(lessonId).then(async (result) => {
      if (!active) return
      setLesson(result)
      const reviewing = requestedReview && result.progress?.status === 'COMPLETED'
      setPlaying(result.progress?.status === 'IN_PROGRESS' || reviewing)
      if (!result.steps?.length) {
        const course = await getTopikOneLevelOneCourse()
        if (active) setFallback(findAvailableLesson(course.chapters, lessonId))
      }
    }).catch((err) => { if (active) setError(err.message) }).finally(() => { if (active) setLoading(false) })
    return () => { active = false }
  }, [lessonId, requestedReview])

  const begin = async () => {
    if (lesson.progress?.status === 'COMPLETED') {
      navigate(`/lessons/${lessonId}?mode=review&step=1`, { replace: true })
      setPlaying(true)
      return
    }
    setStarting(true); setError('')
    try {
      const progress = await startLesson(lessonId)
      setLesson((current) => ({ ...current, progress }))
      setPlaying(true)
    } catch (err) { setError(err.message) } finally { setStarting(false) }
  }

  if (loading) return <Loading label="Đang mở bài học..." />
  if (error && !lesson) return <ErrorMessage message={error}/>
  if (!lesson?.steps?.length) return <DevelopingLesson lesson={lesson} fallback={fallback}/>
  if (playing) {
    const requestedStepId = Number(searchParams.get('stepId'))
    const requestedStepIndex = requestedStepId
      ? lesson.steps.findIndex((step) => step.id === requestedStepId)
      : Number(searchParams.get('step') || 1) - 1
    return <LessonPlayer lesson={lesson} mode={requestedReview ? 'review' : 'learn'} initialStep={Math.max(0, requestedStepIndex)} onReviewStepChange={(index) => navigate(`/lessons/${lessonId}?mode=review&step=${index + 1}`, { replace: true })} onProgressChange={(progress) => setLesson((current) => ({ ...current, progress }))} />
  }

  const completed = lesson.progress?.status === 'COMPLETED'
  return <div className="mx-auto max-w-4xl space-y-6">
    <Link to={chapterPath} className="inline-flex items-center gap-2 text-sm font-bold text-slate-600 hover:text-brand-700"><ArrowLeft size={18}/>Quay lại Chương 1</Link>
    <section className="card overflow-hidden">
      <div className="bg-gradient-to-br from-brand-600 to-violet-600 p-7 text-white sm:p-10"><span className="grid h-14 w-14 place-items-center rounded-2xl bg-white/15"><BookOpen/></span><p className="mt-6 text-xs font-bold uppercase tracking-widest text-brand-100">{lesson.lessonKind}</p><h1 className="mt-2 text-3xl font-black">{lesson.title}</h1><p className="mt-3 max-w-2xl text-white/80">{lesson.description}</p><p className="mt-5 flex items-center gap-2 text-sm font-semibold"><Clock3 size={17}/>{lesson.estimatedMinutes} phút</p></div>
      <div className="p-7 sm:p-10">
        <h2 className="text-xl font-black text-ink">{completed ? 'Bạn đã hoàn thành bài học' : 'Sẵn sàng bắt đầu?'}</h2>
        <p className="mt-2 leading-7 text-slate-600">{completed ? 'Xem lại nội dung hoặc làm một phiên luyện ngắn để củng cố kiến thức.' : 'Tiến độ được lưu để bạn có thể tiếp tục từ bước gần nhất.'}</p>
        {error && <div role="alert" className="mt-4 rounded-xl bg-rose-50 p-4 text-sm text-rose-700"><p>{error}</p><button type="button" onClick={begin} className="mt-2 font-bold underline">Thử lại</button></div>}
        <div className="mt-6 flex flex-wrap gap-3">
          <button onClick={begin} disabled={starting} className="btn-primary"><Play size={18}/>{starting ? 'Đang mở bài học...' : completed ? 'Xem lại bài học' : lesson.progress ? 'Tiếp tục bài học' : 'Bắt đầu bài học'}</button>
          {completed && <Link className="btn-secondary" to={`/practice/session?source=lesson&lessonId=${lessonId}&title=${encodeURIComponent(`Luyện bài ${lesson.title}`)}`}><BookOpen size={18}/>Luyện kiến thức bài này</Link>}
        </div>
      </div>
    </section>
  </div>
}

function DevelopingLesson({ lesson, fallback }) {
  return <div className="mx-auto max-w-3xl space-y-6"><Link to={chapterPath} className="inline-flex items-center gap-2 text-sm font-bold text-slate-600 hover:text-brand-700"><ArrowLeft size={18}/>Quay lại Chương 1</Link><section className="card p-8 text-center sm:p-12"><span className="mx-auto grid h-16 w-16 place-items-center rounded-2xl bg-violet-50 text-violet-700"><Construction size={30}/></span><h1 className="mt-6 text-2xl font-black text-ink">Nội dung đang được phát triển</h1><p className="mx-auto mt-3 max-w-xl leading-7 text-slate-600">{lesson?.title ? `“${lesson.title}”` : 'Bài học này'} chưa có đủ hoạt động học. Hệ thống sẽ không tạo tiến độ cho đến khi nội dung hoàn thiện.</p><div className="mt-7 flex flex-wrap justify-center gap-3"><Link className="btn-secondary" to={chapterPath}>Quay lại Chương 1</Link>{fallback && <Link className="btn-primary" to={lessonPath(fallback)}>Học bài đang khả dụng</Link>}</div></section></div>
}
