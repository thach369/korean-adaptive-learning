import { LogOut, Sparkles } from 'lucide-react'
import { useAuth } from '../auth/AuthContext'

export default function Navbar() {
  const { user, logout } = useAuth()
  const initials = (user?.fullName || user?.email || 'U').split(' ').slice(-2).map((part) => part[0]).join('').toUpperCase()

  return (
    <header className="sticky top-0 z-20 flex min-h-16 items-center justify-between border-b border-white/70 bg-canvas/85 px-4 backdrop-blur-xl sm:px-7">
      <div className="flex items-center gap-2 lg:hidden">
        <span className="grid h-9 w-9 place-items-center rounded-xl bg-brand-600 font-black text-white">한</span><span className="font-black text-ink">Haneul</span>
      </div>
      <div className="hidden items-center gap-2 text-sm font-semibold text-slate-500 lg:flex">
        <Sparkles size={17} className="text-brand-500" /> Học đúng điều bạn cần
      </div>
      <div className="flex items-center gap-3">
        <div className="hidden text-right sm:block">
          <p className="text-sm font-semibold text-ink">{user?.fullName}</p>
          <p className="text-xs text-slate-400">{user?.email}</p>
        </div>
        <div className="grid h-10 w-10 place-items-center rounded-2xl bg-ink text-xs font-black text-white">{initials}</div>
        <button onClick={logout} aria-label="Đăng xuất" className="grid h-11 w-11 place-items-center rounded-2xl text-slate-500 hover:bg-rose-50 hover:text-rose-600"><LogOut size={19} /></button>
      </div>
    </header>
  )
}
