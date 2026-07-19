import { useAuth } from '../auth/AuthContext'

export default function ProfilePage() {
  const { user } = useAuth()
  return (
    <div className="space-y-6">
      <header><h1 className="page-title">Hồ sơ học viên</h1><p className="page-subtitle">Thông tin tài khoản đang đăng nhập.</p></header>
      <section className="card max-w-2xl overflow-hidden">
        <div className="bg-ink p-7 text-white">
          <div className="mb-4 grid h-16 w-16 place-items-center rounded-2xl bg-brand-500 text-xl font-bold">
            {(user?.fullName || 'U').split(' ').slice(-2).map((part) => part[0]).join('').toUpperCase()}
          </div>
          <h2 className="text-2xl font-bold">{user?.fullName}</h2><p className="mt-1 text-slate-300">{user?.email}</p>
        </div>
        <dl className="grid gap-px bg-slate-100 sm:grid-cols-2">
          <ProfileField label="Vai trò" value={user?.roles?.join(', ') || '—'} />
          <ProfileField label="Trạng thái" value={user?.status || '—'} />
          <ProfileField label="Tài khoản hoạt động" value={user?.enabled ? 'Có' : 'Không'} />
          <ProfileField label="Mã học viên" value={user?.userId || '—'} />
        </dl>
      </section>
    </div>
  )
}

function ProfileField({ label, value }) {
  return <div className="bg-white p-5"><dt className="text-xs font-bold uppercase tracking-wide text-slate-400">{label}</dt><dd className="mt-1 font-semibold text-ink">{value}</dd></div>
}
