export default function Loading({ label = 'Đang tải dữ liệu...', fullPage = false }) {
  return (
    <div className={fullPage ? 'flex min-h-screen items-center justify-center bg-canvas' : 'flex min-h-36 items-center justify-center'}>
      <div className="flex items-center gap-3 text-sm font-medium text-slate-500">
        <span className="h-5 w-5 animate-spin rounded-full border-2 border-brand-100 border-t-brand-600" />
        {label}
      </div>
    </div>
  )
}
