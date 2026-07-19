import { useEffect, useState } from 'react'
import { ArrowRight, BookOpen, CheckCircle2, Crown } from 'lucide-react'
import { Link } from 'react-router-dom'
import { getTopikOneLevelOneCourse } from '../api/learningApi'
import CourseBreadcrumbs from '../components/CourseBreadcrumbs'
import ErrorMessage from '../components/ErrorMessage'
import Loading from '../components/Loading'
import PremiumModal from '../components/PremiumModal'

export default function CourseChaptersPage() {
  const [data, setData] = useState(null); const [error, setError] = useState(''); const [premium, setPremium] = useState(false)
  useEffect(() => { getTopikOneLevelOneCourse().then(setData).catch(err => setError(err.message)) }, [])
  if (error) return <ErrorMessage message={error}/>
  if (!data) return <Loading label="Đang tải khóa học..."/>
  return <div className="space-y-7"><CourseBreadcrumbs items={[{ label: 'Khóa học', to: '/courses' }, { label: 'TOPIK I', to: '/courses/topik-i' }, { label: 'Cấp 1' }]}/><header><p className="eyebrow">TOPIK I · Cấp 1</p><h1 className="page-title">Các chương học</h1><p className="page-subtitle">Chương 1 miễn phí hoàn toàn. Các chương sau là nội dung Premium trong tương lai.</p></header><section className="grid gap-5 lg:grid-cols-2">{data.chapters?.map((chapter) => {
    const premiumChapter = chapter.accessType === 'PREMIUM'
    const card = <><span className={`grid h-12 w-12 place-items-center rounded-2xl ${premiumChapter ? 'bg-amber-50 text-amber-700' : 'bg-brand-50 text-brand-700'}`}>{premiumChapter ? <Crown/> : <BookOpen/>}</span><span className={`badge mt-5 ${premiumChapter ? 'bg-amber-50 text-amber-700' : 'bg-emerald-50 text-emerald-700'}`}>{premiumChapter ? 'Premium' : 'Miễn phí'}</span><h2 className="mt-3 text-xl font-black text-ink">{chapter.title}</h2><p className="mt-2 text-sm leading-6 text-slate-600">{chapter.description}</p><p className="mt-5 flex items-center gap-2 text-sm font-bold text-slate-500"><CheckCircle2 size={17}/>{chapter.lessons?.length || 0} bài học</p><span className="mt-4 flex items-center gap-2 font-black text-brand-700">{premiumChapter ? 'Xem thông tin' : 'Mở chương'} <ArrowRight size={18}/></span></>
    return premiumChapter ? <button key={chapter.id} onClick={() => setPremium(true)} className="card-interactive p-6 text-left">{card}</button> : <Link key={chapter.id} to={`/courses/topik-i/level-1/chapters/${chapter.orderIndex}`} className="card-interactive p-6">{card}</Link>
  })}</section><PremiumModal open={premium} onClose={() => setPremium(false)}/></div>
}
