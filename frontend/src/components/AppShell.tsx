import { NavLink, Outlet } from 'react-router-dom'
import { LayoutDashboard, MessagesSquare, Map as MapIcon, FileText, ShieldCheck, Waves, LogOut, BarChart3 } from 'lucide-react'
import { useAuth } from '@/context/AuthContext'
import { useLanguage } from '@/context/LanguageContext'
import ThemeToggle from './ThemeToggle'
import LanguageToggle from './LanguageToggle'

const NAV_ITEMS = [
  { to: '/dashboard', label: 'dashboard', icon: LayoutDashboard },
  { to: '/chat', label: 'chat', icon: MessagesSquare },
  { to: '/explorer', label: 'explorer', icon: BarChart3 },
  { to: '/map', label: 'map', icon: MapIcon },
  { to: '/reports', label: 'reports', icon: FileText },
]

export default function AppShell() {
  const { user, logout } = useAuth()
  const { labels } = useLanguage()

  return (
    <div className="min-h-screen flex">
      {/* ---------------- Sidebar ---------------- */}
      <aside className="hidden md:flex md:flex-col w-64 shrink-0 border-r border-ink/10 px-4 py-6 gap-8">
        <div className="flex items-center gap-2.5 px-2">
          <div className="rounded-lg bg-surge-500/15 p-2 text-surge-400">
            <Waves size={20} />
          </div>
          <div>
            <p className="font-display font-semibold leading-tight">FloatChat</p>
            <p className="text-[11px] text-foam-500 leading-tight">ARGO Ocean Intelligence</p>
          </div>
        </div>

        <nav className="flex flex-col gap-1">
          {NAV_ITEMS.map(({ to, label, icon: Icon }) => (
            <NavLink
              key={to}
              to={to}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm transition-colors ${
                  isActive
                    ? 'bg-surge-500/15 text-surge-400 font-medium'
                    : 'text-foam-300 hover:bg-ink/5 hover:text-foam-100'
                }`
              }
            >
              <Icon size={18} />
              {labels[label] ?? label}
            </NavLink>
          ))}

          {user?.role === 'ADMIN' && (
            <NavLink
              to="/admin"
              className={({ isActive }) =>
                `flex items-center gap-3 px-3 py-2.5 rounded-xl text-sm transition-colors ${
                  isActive
                    ? 'bg-surge-500/15 text-surge-400 font-medium'
                    : 'text-foam-300 hover:bg-ink/5 hover:text-foam-100'
                }`
              }
            >
              <ShieldCheck size={18} />
              {labels['admin'] ?? 'Admin'}
            </NavLink>
          )}
        </nav>

        <div className="mt-auto flex flex-col gap-3">
          <div className="glass-panel !rounded-xl p-3">
            <p className="text-sm font-medium truncate">{user?.fullName}</p>
            <p className="text-xs text-foam-500 truncate">{user?.email}</p>
            <span className="inline-block mt-1.5 text-[10px] uppercase tracking-wide px-2 py-0.5 rounded-full bg-surge-500/15 text-surge-400">
              {user?.role}
            </span>
          </div>
          <button onClick={logout} className="btn-ghost w-full text-sm">
            <LogOut size={16} />
            {labels['logout'] ?? 'Log out'}
          </button>
        </div>
      </aside>

      {/* ---------------- Main content ---------------- */}
      <div className="flex-1 flex flex-col min-w-0">
        <header className="flex items-center justify-between gap-4 px-5 md:px-8 py-4 border-b border-ink/10">
          <div className="md:hidden flex items-center gap-2 text-surge-400">
            <Waves size={20} />
            <span className="font-display font-semibold">FloatChat</span>
          </div>
          <div className="flex-1" />
          <div className="flex items-center gap-2">
            <LanguageToggle />
            <ThemeToggle />
          </div>
        </header>

        <main className="flex-1 p-5 md:p-8 pb-24 md:pb-8 overflow-y-auto">
          <Outlet />
        </main>
      </div>

      {/* ---------------- Mobile bottom nav ---------------- */}
      <nav className="md:hidden fixed bottom-0 inset-x-0 z-30 glass-panel !rounded-none border-t border-ink/10 flex justify-around py-2">
        {NAV_ITEMS.map(({ to, label, icon: Icon }) => (
          <NavLink
            key={to}
            to={to}
            className={({ isActive }) =>
              `flex flex-col items-center gap-0.5 px-3 py-1.5 rounded-lg text-[11px] ${
                isActive ? 'text-surge-400' : 'text-foam-500'
              }`
            }
          >
            <Icon size={20} />
            {labels[label] ?? label}
          </NavLink>
        ))}
      </nav>
    </div>
  )
}
