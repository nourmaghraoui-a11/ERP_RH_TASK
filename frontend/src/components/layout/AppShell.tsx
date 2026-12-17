import { useEffect, useMemo, useRef, useState } from 'react'
import { NavLink, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  Bell,
  ChevronRight,
  Command,
  LogOut,
  Menu,
  Search,
  User as UserIcon,
  X,
} from 'lucide-react'
import { useAuth } from '@/contexts/AuthContext'
import { congeService, dossierService, fraisService, paieService } from '@/services/apiServices'
import { ROLE_META } from '@/lib/labels'
import { cn } from '@/lib/utils'
import { Avatar, Badge } from '@/components/ui/primitives'
import { PeopleFlowLogo } from './Logo'
import { getVisibleNavItems } from './navigation'

export function AppShell() {
  const { user, logout, hasRole } = useAuth()
  const location = useLocation()
  const navigate = useNavigate()
  const [mobileOpen, setMobileOpen] = useState(false)
  const [searchOpen, setSearchOpen] = useState(false)
  const [searchQuery, setSearchQuery] = useState('')
  const [notifOpen, setNotifOpen] = useState(false)
  const [profileOpen, setProfileOpen] = useState(false)
  const notifRef = useRef<HTMLDivElement>(null)
  const profileRef = useRef<HTMLDivElement>(null)

  const navItems = useMemo(() => getVisibleNavItems(user?.role), [user?.role])
  const sections = useMemo(() => {
    const map = new Map<string, typeof navItems>()
    for (const item of navItems) {
      const list = map.get(item.section) ?? []
      list.push(item)
      map.set(item.section, list)
    }
    return Array.from(map.entries())
  }, [navItems])

  const currentNav = navItems.find(
    (item) => (item.path === '/' ? location.pathname === '/' : location.pathname.startsWith(item.path))
  )

  // Raccourci clavier Ctrl+K / Cmd+K
  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if ((e.metaKey || e.ctrlKey) && e.key.toLowerCase() === 'k') {
        e.preventDefault()
        setSearchOpen((prev) => !prev)
      }
      if (e.key === 'Escape') {
        setSearchOpen(false)
        setNotifOpen(false)
        setProfileOpen(false)
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [])

  // Fermeture des menus au clic extérieur
  useEffect(() => {
    const onClick = (e: MouseEvent) => {
      if (notifRef.current && !notifRef.current.contains(e.target as Node)) {
        setNotifOpen(false)
      }
      if (profileRef.current && !profileRef.current.contains(e.target as Node)) {
        setProfileOpen(false)
      }
    }
    document.addEventListener('mousedown', onClick)
    return () => document.removeEventListener('mousedown', onClick)
  }, [])

  // Notifications réelles issues du backend selon le rôle
  const canSeePendingLeaves = hasRole('MANAGER', 'RH', 'DIRECTION')
  const canSeeDossierRequests = hasRole('RH', 'DIRECTION', 'EMPLOYE')
  const canSeeExpenses = hasRole('MANAGER', 'RH', 'DIRECTION', 'COMPTABILITE')
  const canSeePayrollCorrections = hasRole('RH', 'COMPTABILITE', 'DIRECTION')

  const pendingConges = useQuery({
    queryKey: ['notif', 'conges'],
    queryFn: () => congeService.list({ statut: 'EN_ATTENTE' }),
    enabled: !!user && canSeePendingLeaves,
    staleTime: 60_000,
    retry: false,
  })
  const pendingDossiers = useQuery({
    queryKey: ['notif', 'dossiers'],
    queryFn: () =>
      dossierService.listDemandes({
        employeId: user?.role === 'EMPLOYE' ? user.employeId : undefined,
        statut: user?.role === 'EMPLOYE' ? 'COMPLEMENT_DEMANDE' : 'EN_ATTENTE',
      }),
    enabled: !!user && canSeeDossierRequests,
    staleTime: 60_000,
    retry: false,
  })
  const pendingFrais = useQuery({
    queryKey: ['notif', 'frais'],
    queryFn: () =>
      fraisService.list({
        statut: user?.role === 'COMPTABILITE' ? 'APPROUVEE' : 'SOUMISE',
      }),
    enabled: !!user && canSeeExpenses,
    staleTime: 60_000,
    retry: false,
  })
  const bulletinsACorriger = useQuery({
    queryKey: ['notif', 'paie'],
    queryFn: () => paieService.listBulletins({ statut: 'A_CORRIGER' }),
    enabled: !!user && canSeePayrollCorrections,
    staleTime: 60_000,
    retry: false,
  })

  const notifications = useMemo(() => {
    const items: { id: string; title: string; subtitle: string; path: string; tone: string }[] = []
    if ((pendingConges.data?.length ?? 0) > 0) {
      items.push({
        id: 'conges',
        title: `${pendingConges.data!.length} demande(s) de congé en attente`,
        subtitle: 'À examiner et approuver',
        path: '/conges',
        tone: 'bg-amber-500',
      })
    }
    if ((pendingDossiers.data?.length ?? 0) > 0) {
      items.push({
        id: 'dossiers',
        title:
          user?.role === 'EMPLOYE'
            ? `${pendingDossiers.data!.length} complément(s) de dossier requis`
            : `${pendingDossiers.data!.length} demande(s) de dossier à valider`,
        subtitle: 'Workflow dossier employé',
        path: '/dossiers',
        tone: 'bg-violet-500',
      })
    }
    if ((pendingFrais.data?.length ?? 0) > 0) {
      items.push({
        id: 'frais',
        title: `${pendingFrais.data!.length} note(s) de frais à traiter`,
        subtitle: user?.role === 'COMPTABILITE' ? 'En attente de validation comptable' : 'En attente d’approbation',
        path: '/frais',
        tone: 'bg-indigo-500',
      })
    }
    if ((bulletinsACorriger.data?.length ?? 0) > 0) {
      items.push({
        id: 'paie',
        title: `${bulletinsACorriger.data!.length} bulletin(s) à corriger`,
        subtitle: 'Renvoyés par la comptabilité',
        path: '/paie',
        tone: 'bg-rose-500',
      })
    }
    return items
  }, [pendingConges.data, pendingDossiers.data, pendingFrais.data, bulletinsACorriger.data, user?.role])

  const filteredQuickJump = useMemo(() => {
    const q = searchQuery.trim().toLowerCase()
    if (!q) return navItems
    return navItems.filter(
      (item) =>
        item.label.toLowerCase().includes(q) ||
        item.description.toLowerCase().includes(q) ||
        item.section.toLowerCase().includes(q)
    )
  }, [navItems, searchQuery])

  const handleLogout = () => {
    logout()
    navigate('/login')
  }

  const sidebarContent = (
    <div className="flex h-full flex-col bg-white">
      <div className="flex h-16 items-center justify-between border-b border-slate-100 px-5">
        <PeopleFlowLogo />
        <button
          type="button"
          onClick={() => setMobileOpen(false)}
          className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 lg:hidden"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      <nav className="flex-1 overflow-y-auto px-3 py-4 space-y-5">
        {sections.map(([section, items]) => (
          <div key={section}>
            <p className="mb-1.5 px-2.5 text-[10px] font-semibold uppercase tracking-wider text-slate-400">
              {section}
            </p>
            <div className="space-y-0.5">
              {items.map((item) => {
                const Icon = item.icon
                return (
                  <NavLink
                    key={item.path}
                    to={item.path}
                    end={item.path === '/'}
                    onClick={() => setMobileOpen(false)}
                    className={({ isActive }) =>
                      cn(
                        'group relative flex items-center gap-2.5 rounded-xl px-3 py-2 text-[13px] font-medium transition-all duration-150',
                        isActive
                          ? 'bg-indigo-50/90 text-indigo-700'
                          : 'text-slate-600 hover:bg-slate-50 hover:text-slate-900'
                      )
                    }
                  >
                    {({ isActive }) => (
                      <>
                        {isActive && (
                          <span className="absolute left-0 top-1/2 h-5 w-1 -translate-y-1/2 rounded-r-full bg-indigo-600" />
                        )}
                        <Icon
                          className={cn(
                            'h-4 w-4 shrink-0 transition-colors',
                            isActive ? 'text-indigo-600' : 'text-slate-400 group-hover:text-slate-600'
                          )}
                        />
                        <span className="truncate">{item.label}</span>
                      </>
                    )}
                  </NavLink>
                )
              })}
            </div>
          </div>
        ))}
      </nav>

      {user && (
        <div className="border-t border-slate-100 p-3">
          <div className="flex items-center gap-2.5 rounded-xl bg-slate-50/80 p-2.5">
            <Avatar prenom={user.prenom} nom={user.nom} seed={user.employeId} size="sm" />
            <div className="min-w-0 flex-1">
              <p className="truncate text-xs font-semibold text-slate-900">
                {user.prenom} {user.nom}
              </p>
              <p className="truncate text-[11px] text-slate-500">{ROLE_META[user.role].label}</p>
            </div>
            <button
              type="button"
              onClick={handleLogout}
              title="Se déconnecter"
              className="rounded-lg p-1.5 text-slate-400 transition-colors hover:bg-white hover:text-rose-600 cursor-pointer"
            >
              <LogOut className="h-4 w-4" />
            </button>
          </div>
        </div>
      )}
    </div>
  )

  return (
    <div className="flex min-h-screen bg-[#F8F9FB]">
      {/* Sidebar Desktop */}
      <aside className="no-print hidden lg:fixed lg:inset-y-0 lg:flex lg:w-64 lg:flex-col border-r border-slate-200/80 bg-white z-30">
        {sidebarContent}
      </aside>

      {/* Sidebar Mobile / Tablet */}
      {mobileOpen && (
        <div className="no-print fixed inset-0 z-50 flex lg:hidden">
          <div
            className="absolute inset-0 bg-slate-900/40 backdrop-blur-[2px]"
            onClick={() => setMobileOpen(false)}
          />
          <aside className="relative z-10 flex w-72 max-w-[85vw] flex-col border-r border-slate-200 bg-white shadow-2xl">
            {sidebarContent}
          </aside>
        </div>
      )}

      {/* Main Content */}
      <div className="flex flex-1 flex-col lg:pl-64 min-w-0">
        {/* Topbar */}
        <header className="no-print sticky top-0 z-20 flex h-16 items-center justify-between gap-4 border-b border-slate-200/80 bg-white/85 px-4 backdrop-blur-md sm:px-6 lg:px-8">
          <div className="flex items-center gap-3 min-w-0">
            <button
              type="button"
              onClick={() => setMobileOpen(true)}
              className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 lg:hidden cursor-pointer"
            >
              <Menu className="h-5 w-5" />
            </button>
            <div className="hidden sm:flex items-center gap-2 text-xs text-slate-500 min-w-0">
              <span className="font-medium text-slate-400">PeopleFlow</span>
              <ChevronRight className="h-3.5 w-3.5 text-slate-300" />
              <span className="font-semibold text-slate-900 truncate">
                {currentNav?.label ?? 'Espace RH'}
              </span>
            </div>
          </div>

          <div className="flex items-center gap-2.5">
            {/* Search trigger */}
            <button
              type="button"
              onClick={() => {
                setSearchQuery('')
                setSearchOpen(true)
              }}
              className="flex h-9 items-center gap-2.5 rounded-xl border border-slate-200 bg-slate-50/70 px-3 text-xs text-slate-500 transition-colors hover:border-slate-300 hover:bg-white sm:w-64 cursor-pointer"
            >
              <Search className="h-3.5 w-3.5 text-slate-400 shrink-0" />
              <span className="hidden sm:inline flex-1 text-left">Aller vers un module…</span>
              <kbd className="hidden sm:inline-flex items-center gap-0.5 rounded border border-slate-200 bg-white px-1.5 py-0.5 text-[10px] font-medium text-slate-400">
                <Command className="h-2.5 w-2.5" />K
              </kbd>
            </button>

            {/* Notifications */}
            <div ref={notifRef} className="relative">
              <button
                type="button"
                onClick={() => setNotifOpen((prev) => !prev)}
                className="relative flex h-9 w-9 items-center justify-center rounded-xl border border-slate-200 bg-white text-slate-600 transition-colors hover:bg-slate-50 cursor-pointer"
                aria-label="Notifications"
              >
                <Bell className="h-4 w-4" />
                {notifications.length > 0 && (
                  <span className="absolute -right-0.5 -top-0.5 flex h-4 min-w-4 items-center justify-center rounded-full bg-indigo-600 px-1 text-[10px] font-bold text-white ring-2 ring-white">
                    {notifications.length}
                  </span>
                )}
              </button>

              {notifOpen && (
                <div className="absolute right-0 mt-2 w-80 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xl shadow-slate-900/10 animate-scale-in">
                  <div className="flex items-center justify-between border-b border-slate-100 px-4 py-3">
                    <span className="text-xs font-semibold text-slate-900">Actions en attente</span>
                    <Badge tone="indigo">{notifications.length}</Badge>
                  </div>
                  <div className="max-h-72 overflow-y-auto divide-y divide-slate-100">
                    {notifications.length === 0 ? (
                      <div className="px-4 py-8 text-center text-xs text-slate-400">
                        Tout est à jour — aucune action en attente.
                      </div>
                    ) : (
                      notifications.map((n) => (
                        <button
                          key={n.id}
                          type="button"
                          onClick={() => {
                            setNotifOpen(false)
                            navigate(n.path)
                          }}
                          className="flex w-full items-start gap-3 px-4 py-3 text-left transition-colors hover:bg-slate-50 cursor-pointer"
                        >
                          <span className={cn('mt-1.5 h-2 w-2 shrink-0 rounded-full', n.tone)} />
                          <div className="min-w-0">
                            <p className="text-xs font-medium text-slate-900">{n.title}</p>
                            <p className="mt-0.5 text-[11px] text-slate-500">{n.subtitle}</p>
                          </div>
                        </button>
                      ))
                    )}
                  </div>
                </div>
              )}
            </div>

            {/* Profile dropdown */}
            {user && (
              <div ref={profileRef} className="relative">
                <button
                  type="button"
                  onClick={() => setProfileOpen((prev) => !prev)}
                  className="flex items-center gap-2 rounded-xl border border-slate-200 bg-white p-1 pr-2.5 transition-colors hover:bg-slate-50 cursor-pointer"
                >
                  <Avatar prenom={user.prenom} nom={user.nom} seed={user.employeId} size="xs" />
                  <span className="hidden md:inline text-xs font-medium text-slate-700">
                    {user.prenom}
                  </span>
                </button>
                {profileOpen && (
                  <div className="absolute right-0 mt-2 w-60 overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-xl shadow-slate-900/10 animate-scale-in">
                    <div className="border-b border-slate-100 px-4 py-3">
                      <p className="text-xs font-semibold text-slate-900">
                        {user.prenom} {user.nom}
                      </p>
                      <p className="truncate text-[11px] text-slate-500">{user.email}</p>
                      <div className="mt-2">
                        <Badge tone={ROLE_META[user.role].tone}>{ROLE_META[user.role].label}</Badge>
                      </div>
                    </div>
                    <div className="p-1.5">
                      <button
                        type="button"
                        onClick={() => {
                          setProfileOpen(false)
                          navigate('/dossiers')
                        }}
                        className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-xs text-slate-700 hover:bg-slate-50 cursor-pointer"
                      >
                        <UserIcon className="h-3.5 w-3.5 text-slate-400" />
                        Mon dossier employé
                      </button>
                      <button
                        type="button"
                        onClick={handleLogout}
                        className="flex w-full items-center gap-2 rounded-lg px-3 py-2 text-xs text-rose-600 hover:bg-rose-50 cursor-pointer"
                      >
                        <LogOut className="h-3.5 w-3.5" />
                        Déconnexion
                      </button>
                    </div>
                  </div>
                )}
              </div>
            )}
          </div>
        </header>

        {/* Page body */}
        <main className="mx-auto w-full max-w-[1440px] flex-1 px-4 py-6 sm:px-6 lg:px-8 animate-fade-in">
          <Outlet />
        </main>
      </div>

      {/* Command Palette Search Modal */}
      {searchOpen && (
        <div className="fixed inset-0 z-50 flex items-start justify-center pt-[14vh] px-4">
          <div
            className="absolute inset-0 bg-slate-900/40 backdrop-blur-[2px]"
            onClick={() => setSearchOpen(false)}
          />
          <div className="relative z-10 w-full max-w-lg overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl animate-scale-in">
            <div className="flex items-center gap-2.5 border-b border-slate-100 px-4 py-3">
              <Search className="h-4 w-4 text-slate-400" />
              <input
                autoFocus
                value={searchQuery}
                onChange={(e) => setSearchQuery(e.target.value)}
                placeholder="Rechercher un module PeopleFlow…"
                className="flex-1 bg-transparent text-sm text-slate-900 placeholder:text-slate-400 focus:outline-none"
              />
              <button
                type="button"
                onClick={() => setSearchOpen(false)}
                className="rounded border border-slate-200 px-1.5 py-0.5 text-[10px] font-medium text-slate-400"
              >
                ESC
              </button>
            </div>
            <div className="max-h-72 overflow-y-auto p-2">
              {filteredQuickJump.length === 0 ? (
                <p className="py-8 text-center text-xs text-slate-400">Aucun module trouvé.</p>
              ) : (
                filteredQuickJump.map((item) => {
                  const Icon = item.icon
                  return (
                    <button
                      key={item.path}
                      type="button"
                      onClick={() => {
                        setSearchOpen(false)
                        navigate(item.path)
                      }}
                      className="flex w-full items-center gap-3 rounded-xl px-3 py-2.5 text-left transition-colors hover:bg-indigo-50 cursor-pointer"
                    >
                      <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-100 text-slate-600">
                        <Icon className="h-4 w-4" />
                      </div>
                      <div className="min-w-0 flex-1">
                        <p className="text-xs font-semibold text-slate-900">{item.label}</p>
                        <p className="truncate text-[11px] text-slate-500">{item.description}</p>
                      </div>
                      <span className="text-[10px] font-medium text-slate-400">{item.section}</span>
                    </button>
                  )
                })
              )}
            </div>
          </div>
        </div>
      )}
    </div>
  )
}
