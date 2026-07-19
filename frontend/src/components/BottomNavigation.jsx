import { BookOpen, CircleUserRound, GraduationCap, LayoutDashboard, Map } from 'lucide-react'
import { NavLink } from 'react-router-dom'

const items = [
  ['/dashboard', 'Hôm nay', LayoutDashboard], ['/roadmap', 'Lộ trình', Map], ['/courses', 'Khóa học', GraduationCap],
  ['/practice', 'Luyện tập', BookOpen], ['/profile', 'Hồ sơ', CircleUserRound],
]

export default function BottomNavigation() {
  return <nav aria-label="Điều hướng chính trên điện thoại" className="fixed inset-x-0 bottom-0 z-40 grid grid-cols-5 border-t border-slate-200 bg-white/95 px-1 pb-[max(.35rem,env(safe-area-inset-bottom))] pt-1 backdrop-blur lg:hidden">
    {items.map(([to, label, Icon]) => <NavLink key={to} to={to} className={({ isActive }) => `flex min-h-14 flex-col items-center justify-center gap-1 rounded-xl text-[11px] font-bold ${isActive ? 'text-brand-700' : 'text-slate-500'}`}><Icon size={21} /><span>{label}</span></NavLink>)}
  </nav>
}
