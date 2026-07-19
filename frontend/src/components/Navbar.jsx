import { useAuth } from '../auth/AuthContext'

export default function Navbar() {
  const { user, logout } = useAuth()
  const initials = (user?.fullName || user?.email || 'U').split(' ').slice(-2).map((part) => part[0]).join('').toUpperCase()

  return (
    <header className="flex h-16 items-center justify-between border-b border-slate-200 bg-white/90 px-4 backdrop-blur sm:px-7">
      <div>
        <p className="text-xs font-semibold uppercase tracking-[0.16em] text-brand-600">Korean Adaptive Learning</p>
        <p className="hidden text-sm text-slate-500 sm:block">Mỗi lỗi sai là một bước tiến mới.</p>
      </div>
      <div className="flex items-center gap-3">
        <div className="hidden text-right sm:block">
          <p className="text-sm font-semibold text-ink">{user?.fullName}</p>
          <p className="text-xs text-slate-400">{user?.email}</p>
        </div>
        <div className="grid h-9 w-9 place-items-center rounded-full bg-ink text-xs font-bold text-white">{initials}</div>
        <button onClick={logout} className="btn-secondary px-3 py-2 text-xs">Đăng xuất</button>
      </div>
    </header>
  )
}
