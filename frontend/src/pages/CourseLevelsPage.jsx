import { ArrowRight, GraduationCap, LockKeyhole } from 'lucide-react'
import { Link } from 'react-router-dom'
import CourseBreadcrumbs from '../components/CourseBreadcrumbs'

export default function CourseLevelsPage() {
  return <div className="space-y-7"><CourseBreadcrumbs items={[{ label: 'Khóa học', to: '/courses' }, { label: 'TOPIK I' }]}/><header><p className="eyebrow">TOPIK I</p><h1 className="page-title">Chọn cấp độ</h1><p className="page-subtitle">Bắt đầu từ nền tảng và tiến lên theo từng chương.</p></header><section className="grid gap-5 lg:grid-cols-2">
    <Link to="/courses/topik-i/level-1" className="card-interactive p-6"><span className="grid h-12 w-12 place-items-center rounded-2xl bg-mint/20 text-emerald-700"><GraduationCap/></span><span className="badge mt-5 bg-emerald-50 text-emerald-700">Có thể học</span><h2 className="mt-3 text-xl font-black">Cấp 1</h2><p className="mt-2 text-sm leading-6 text-slate-600">Chào hỏi, giới thiệu bản thân và các chủ đề sinh hoạt cơ bản.</p><span className="mt-5 flex items-center gap-2 font-black text-brand-700">Xem các chương <ArrowRight size={18}/></span></Link>
    <div className="card border-dashed bg-slate-50 p-6 opacity-70"><span className="grid h-12 w-12 place-items-center rounded-2xl bg-slate-200 text-slate-500"><LockKeyhole/></span><span className="badge mt-5">Sắp ra mắt</span><h2 className="mt-3 text-xl font-black">Cấp 2</h2><p className="mt-2 text-sm leading-6 text-slate-600">Nội dung đọc và nghe nâng cao hơn đang được chuẩn bị.</p></div>
  </section></div>
}
