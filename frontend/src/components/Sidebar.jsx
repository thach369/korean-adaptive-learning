import { BookOpen, CircleUserRound, GraduationCap, LayoutDashboard, Map, Sparkles } from 'lucide-react'
import { NavLink } from 'react-router-dom'

const menuItems = [
  { to: '/dashboard', label: 'Hôm nay', icon: LayoutDashboard },
  { to: '/roadmap', label: 'Lộ trình', icon: Map },
  { to: '/courses', label: 'Khóa học', icon: GraduationCap },
  { to: '/practice', label: 'Luyện tập', icon: BookOpen },
  { to: '/profile', label: 'Hồ sơ', icon: CircleUserRound },
]

export default function Sidebar() {
  return (
    <aside className="fixed inset-y-0 left-0 z-30 hidden w-64 flex-col border-r border-white/70 bg-white/90 px-4 backdrop-blur-xl lg:flex">
      <div className="flex h-24 items-center gap-3 px-2">
        <div className="grid h-12 w-12 place-items-center rounded-2xl bg-gradient-to-br from-brand-600 to-violet-600 text-lg font-black text-white shadow-lift">한</div>
        <div>
          <p className="font-black leading-tight text-ink">Haneul Learn</p>
          <p className="text-xs text-slate-500">Mỗi ngày một bước mới</p>
        </div>
      </div>
      <nav aria-label="Điều hướng chính" className="space-y-2">
        {menuItems.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }) => `flex min-h-12 items-center gap-3 rounded-2xl px-4 text-sm font-bold transition ${
              isActive ? 'bg-brand-600 text-white shadow-lg shadow-brand-200' : 'text-slate-600 hover:bg-brand-50 hover:text-brand-700'
            }`}
          >
            <item.icon size={20} />
            {item.label}
          </NavLink>
        ))}
      </nav>
      <div className="mb-5 mt-auto rounded-3xl bg-gradient-to-br from-brand-50 to-violet-50 p-4">
        <Sparkles className="text-brand-600" />
        <p className="mt-3 text-sm font-black text-ink">Giữ nhịp học nhé!</p>
        <p className="mt-1 text-xs leading-5 text-slate-500">15 phút tập trung mỗi ngày tạo nên thay đổi lớn.</p>
      </div>
    </aside>
  )
}
