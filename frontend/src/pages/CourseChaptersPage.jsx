import { useEffect, useState } from 'react'
import { ArrowRight, BookOpen, CheckCircle2, Construction, Crown } from 'lucide-react'
import { Link } from 'react-router-dom'
import { getTopikOneLevelOneCourse } from '../api/learningApi'
import CourseBreadcrumbs from '../components/CourseBreadcrumbs'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import PremiumModal from '../components/PremiumModal'
import { getChapterPresentation } from '../ux/learningUx'

export default function CourseChaptersPage() {
  const [data, setData] = useState(null); const [error, setError] = useState(''); const [premium, setPremium] = useState(false)
  useEffect(() => { getTopikOneLevelOneCourse().then(setData).catch(err => setError(err.message)) }, [])
  if (error) return <ErrorMessage message={error}/>
  if (!data) return <Loading label="Đang tải khóa học..."/>
  return <div className="space-y-7"><CourseBreadcrumbs items={[{ label: 'Khóa học', to: '/courses' }, { label: 'TOPIK I', to: '/courses/topik-i' }, { label: 'Cấp 1' }]}/><header><p className="eyebrow">TOPIK I · Cấp 1</p><h1 className="page-title">Các chương học</h1><p className="page-subtitle">Chương 1 miễn phí hoàn toàn. Những chương chưa có nội dung được ghi rõ là đang phát triển.</p></header><section className="grid gap-5 lg:grid-cols-2">{data.chapters?.map((chapter) => {
    const presentation = getChapterPresentation(chapter)
    const premiumChapter = presentation.state === 'PREMIUM'
    const developingChapter = presentation.state === 'DEVELOPING'
    const Icon = developingChapter ? Construction : premiumChapter ? Crown : BookOpen
    const tone = developingChapter ? 'bg-slate-100 text-slate-600' : premiumChapter ? 'bg-amber-50 text-amber-700' : 'bg-brand-50 text-brand-700'
    const card = <><span className={`grid h-12 w-12 place-items-center rounded-2xl ${tone}`}><Icon/></span><span className={`badge mt-5 ${tone}`}>{presentation.label}</span><h2 className="mt-3 text-xl font-black text-ink">{chapter.title}</h2><p className="mt-2 text-sm leading-6 text-slate-600">{chapter.description}</p>{presentation.lessonCount != null && <p className="mt-5 flex items-center gap-2 text-sm font-bold text-slate-500"><CheckCircle2 size={17}/>{presentation.lessonCount} bài học</p>}<span className={`mt-4 flex items-center gap-2 font-black ${developingChapter ? 'text-slate-500' : 'text-brand-700'}`}>{presentation.actionLabel} {!developingChapter && <ArrowRight size={18}/>}</span></>
    if (developingChapter) return <article key={chapter.id} className="card p-6" aria-label={`${chapter.title}, đang phát triển`}>{card}</article>
    return premiumChapter ? <button key={chapter.id} onClick={() => setPremium(true)} className="card-interactive p-6 text-left">{card}</button> : <Link key={chapter.id} to={`/courses/topik-i/level-1/chapters/${chapter.orderIndex}`} className="card-interactive p-6">{card}</Link>
  })}</section><PremiumModal open={premium} onClose={() => setPremium(false)}/></div>
}
