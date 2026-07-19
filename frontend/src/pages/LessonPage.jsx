import { useEffect, useState } from 'react'
import { ArrowLeft, BookOpen, Clock3, Play } from 'lucide-react'
import { Link, useParams } from 'react-router-dom'
import { getLesson, startLesson } from '../api/learningApi'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import LessonPlayer from '../components/lesson/LessonPlayer'

export default function LessonPage() {
  const { lessonId } = useParams()
  const [lesson, setLesson] = useState(null)
  const [loading, setLoading] = useState(true)
  const [error, setError] = useState('')
  const [starting, setStarting] = useState(false)
  const [playing, setPlaying] = useState(false)

  useEffect(() => {
    getLesson(lessonId).then((result) => {
      setLesson(result)
      setPlaying(result.progress?.status === 'IN_PROGRESS')
    }).catch(err => setError(err.message)).finally(() => setLoading(false))
  }, [lessonId])

  const begin = async () => {
    setStarting(true)
    setError('')
    try {
      const progress = await startLesson(lessonId)
      setLesson(current => ({ ...current, progress }))
      setPlaying(true)
    } catch (err) {
      setError(err.message)
    } finally {
      setStarting(false)
    }
  }

  if (loading) return <Loading label="Đang mở bài học..." />
  if (error && !lesson) return <ErrorMessage message={error}/>
  if (playing) return <LessonPlayer lesson={lesson} onProgressChange={(progress) => setLesson((current) => ({ ...current, progress }))} />
  return <div className="mx-auto max-w-4xl space-y-6">
    <Link to="/courses/topik-i/level-1/chapters/1" className="inline-flex items-center gap-2 text-sm font-bold text-slate-600 hover:text-brand-700"><ArrowLeft size={18}/>Quay lại Chương 1</Link>
    <section className="card overflow-hidden">
      <div className="bg-gradient-to-br from-brand-600 to-violet-600 p-7 text-white sm:p-10"><span className="grid h-14 w-14 place-items-center rounded-2xl bg-white/15"><BookOpen/></span><p className="mt-6 text-xs font-bold uppercase tracking-widest text-brand-100">{lesson.lessonKind}</p><h1 className="mt-2 text-3xl font-black">{lesson.title}</h1><p className="mt-3 max-w-2xl text-white/80">{lesson.description}</p><p className="mt-5 flex items-center gap-2 text-sm font-semibold"><Clock3 size={17}/>{lesson.estimatedMinutes} phút</p></div>
      <div className="p-7 sm:p-10"><h2 className="text-xl font-black text-ink">{lesson.progress?.status === 'COMPLETED' ? 'Bạn đã hoàn thành bài học' : 'Sẵn sàng bắt đầu?'}</h2><p className="mt-2 leading-7 text-slate-600">Tiến độ của bài học được lưu riêng và không ảnh hưởng đến lộ trình ôn tập theo ngày.</p>{error && <div role="alert" className="mt-4 rounded-xl bg-rose-50 p-4 text-sm text-rose-700"><p>{error}</p><button type="button" onClick={begin} className="mt-2 font-bold underline">Thử lại</button></div>}<button onClick={begin} disabled={starting} className="btn-primary mt-6"><Play size={18}/>{starting ? 'Đang mở bài học...' : lesson.progress?.status === 'COMPLETED' ? 'Xem lại bài học' : lesson.progress ? 'Tiếp tục bài học' : 'Bắt đầu bài học'}</button></div>
    </section>
  </div>
}
