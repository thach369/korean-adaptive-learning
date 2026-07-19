import { NavLink } from 'react-router-dom'

const menuItems = [
  { to: '/dashboard', label: 'Dashboard', icon: 'DB' },
  { to: '/goals', label: 'Mục tiêu học', icon: 'MT' },
  { to: '/writing', label: 'Sửa câu viết', icon: 'CV' },
  { to: '/errors', label: 'Sổ tay lỗi sai', icon: 'LS' },
  { to: '/recommendations', label: 'Gợi ý học tập', icon: 'GY' },
  { to: '/reviews', label: 'Ôn tập thông minh', icon: 'OT' },
  { to: '/profile', label: 'Hồ sơ', icon: 'HS' },
]

export default function Sidebar() {
  return (
    <aside className="border-b border-slate-200 bg-white lg:fixed lg:inset-y-0 lg:left-0 lg:w-64 lg:border-b-0 lg:border-r">
      <div className="flex h-16 items-center gap-3 px-5 lg:h-20">
        <div className="grid h-10 w-10 place-items-center rounded-xl bg-ink text-sm font-black text-white">한</div>
        <div>
          <p className="font-bold leading-tight text-ink">Haneul Learn</p>
          <p className="text-xs text-slate-400">Học đúng điều bạn cần</p>
        </div>
      </div>
      <nav className="flex gap-2 overflow-x-auto px-4 pb-3 lg:block lg:space-y-1 lg:overflow-visible lg:pb-0 lg:pt-5">
        {menuItems.map((item) => (
          <NavLink
            key={item.to}
            to={item.to}
            className={({ isActive }) => `flex shrink-0 items-center gap-3 rounded-xl px-3 py-2.5 text-sm font-medium transition ${
              isActive ? 'bg-brand-50 text-brand-700' : 'text-slate-600 hover:bg-slate-50 hover:text-ink'
            }`}
          >
            <span className="grid h-7 w-7 place-items-center rounded-lg bg-white text-[10px] font-bold shadow-sm">{item.icon}</span>
            {item.label}
          </NavLink>
        ))}
      </nav>
    </aside>
  )
}
