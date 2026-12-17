import { useMemo } from 'react'
import { useNavigate } from 'react-router-dom'
import { useQuery } from '@tanstack/react-query'
import {
  ArrowUpRight,
  Briefcase,
  CalendarDays,
  FolderKanban,
  GraduationCap,
  Receipt,
  Rocket,
  Users,
  Wallet,
} from 'lucide-react'
import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { useAuth } from '@/contexts/AuthContext'
import {
  congeService,
  dashboardService,
  employeService,
  formationService,
  fraisService,
  integrationService,
  paieService,
  recrutementService,
} from '@/services/apiServices'
import {
  ROLE_META,
  STATUT_BULLETIN_META,
  STATUT_CONGE_META,
  STATUT_FRAIS_META,
  STATUT_INSCRIPTION_META,
  TYPE_CONGE_LABEL,
} from '@/lib/labels'
import { formatCurrency, formatDate } from '@/lib/format'
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  ProgressBar,
  Skeleton,
} from '@/components/ui/primitives'
import { PageHeader, StatCard, StatusBadge } from '@/components/ui/feedback'

const CHART_COLORS = ['#6366f1', '#10b981', '#f59e0b', '#8b5cf6', '#ef4444', '#64748b']

export function DashboardPage() {
  const { user, hasRole } = useAuth()
  const navigate = useNavigate()
  const isStaff = hasRole('RH', 'DIRECTION', 'MANAGER', 'COMPTABILITE')
  const isFinanceOrRh = hasRole('RH', 'DIRECTION', 'COMPTABILITE')
  const currentYear = new Date().getFullYear()
  const currentMonth = new Date().getMonth() + 1

  const statsQuery = useQuery({
    queryKey: ['dashboard'],
    queryFn: dashboardService.getStats,
    enabled: isStaff,
    retry: false,
  })

  const employesQuery = useQuery({
    queryKey: ['employes', 'all'],
    queryFn: () => employeService.list(),
    enabled: isStaff,
    retry: false,
  })

  const offresQuery = useQuery({
    queryKey: ['recrutement', 'offres'],
    queryFn: () => recrutementService.listOffres(),
    retry: false,
  })

  const congesQuery = useQuery({
    queryKey: ['conges', 'dashboard', user?.employeId],
    queryFn: () =>
      congeService.list(user?.role === 'EMPLOYE' ? { employeId: user.employeId } : undefined),
    enabled: !!user,
    retry: false,
  })

  const soldeQuery = useQuery({
    queryKey: ['conges', 'solde', user?.employeId, currentYear],
    queryFn: () => congeService.solde(user!.employeId, currentYear),
    enabled: !!user,
    retry: false,
  })

  const fraisQuery = useQuery({
    queryKey: ['frais', 'dashboard', user?.employeId],
    queryFn: () =>
      fraisService.list(user?.role === 'EMPLOYE' ? { employeId: user.employeId } : undefined),
    enabled: !!user,
    retry: false,
  })

  const myInscriptionsQuery = useQuery({
    queryKey: ['formations', 'employe', user?.employeId],
    queryFn: () => formationService.listByEmploye(user!.employeId),
    enabled: !!user,
    retry: false,
  })

  const integrationsQuery = useQuery({
    queryKey: ['integrations', 'EN_COURS'],
    queryFn: () => integrationService.list('EN_COURS'),
    enabled: hasRole('RH', 'MANAGER', 'DIRECTION'),
    retry: false,
  })

  const myBulletinsQuery = useQuery({
    queryKey: ['paie', 'bulletins', 'me', user?.employeId],
    queryFn: () => paieService.listBulletins({ employeId: user!.employeId }),
    enabled: !!user,
    retry: false,
  })

  const paieSyntheseQuery = useQuery({
    queryKey: ['paie', 'synthese', currentYear, currentMonth],
    queryFn: () => paieService.synthese(currentYear, currentMonth),
    enabled: isFinanceOrRh,
    retry: false,
  })

  const congesChartData = useMemo(() => {
    const map = statsQuery.data?.congesParStatut
    if (!map) return []
    return (Object.keys(STATUT_CONGE_META) as (keyof typeof STATUT_CONGE_META)[]).map((statut) => ({
      name: STATUT_CONGE_META[statut].label,
      valeur: map[statut] ?? 0,
    }))
  }, [statsQuery.data])

  const inscriptionsChartData = useMemo(() => {
    const map = statsQuery.data?.inscriptionsParStatut
    if (!map) return []
    return (Object.keys(STATUT_INSCRIPTION_META) as (keyof typeof STATUT_INSCRIPTION_META)[])
      .map((statut) => ({
        name: STATUT_INSCRIPTION_META[statut].label,
        value: map[statut] ?? 0,
      }))
      .filter((item) => item.value > 0)
  }, [statsQuery.data])

  const offresPubliees = offresQuery.data?.filter((o) => o.statut === 'PUBLIEE').length ?? 0
  const congesEnAttente = congesQuery.data?.filter((c) => c.statut === 'EN_ATTENTE').length ?? 0
  const fraisATraiter =
    fraisQuery.data?.filter((f) =>
      user?.role === 'COMPTABILITE' ? f.statut === 'APPROUVEE' : f.statut === 'SOUMISE'
    ).length ?? 0

  return (
    <div className="space-y-6">
      <PageHeader
        title={`Bonjour, ${user?.prenom ?? ''} 👋`}
        description="Voici l’activité en temps réel de votre espace PeopleFlow."
        badge={user && <StatusBadge meta={ROLE_META[user.role]} />}
        actions={
          <div className="flex flex-wrap gap-2">
            <Button variant="outline" size="sm" onClick={() => navigate('/conges')}>
              <CalendarDays className="h-3.5 w-3.5 text-indigo-600" />
              Demander un congé
            </Button>
            <Button size="sm" onClick={() => navigate('/frais')}>
              <Receipt className="h-3.5 w-3.5" />
              Nouvelle note de frais
            </Button>
          </div>
        }
      />

      {/* KPIs principaux adaptés au rôle */}
      {isStaff ? (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard
            label="Collaborateurs"
            value={employesQuery.isLoading ? '…' : employesQuery.data?.length ?? 0}
            hint={`${
              employesQuery.data?.filter((e) => e.statut === 'ACTIF').length ?? 0
            } actif(s) • ${
              employesQuery.data?.filter((e) => e.statut === 'EN_INTEGRATION').length ?? 0
            } en intégration`}
            icon={<Users className="h-5 w-5" />}
            tone="indigo"
            onClick={() => navigate('/employes')}
          />
          <StatCard
            label="Congés en attente"
            value={statsQuery.isLoading ? '…' : statsQuery.data?.congesParStatut.EN_ATTENTE ?? congesEnAttente}
            hint={`Mon solde : ${soldeQuery.data?.joursRestants ?? '—'} j restants`}
            icon={<CalendarDays className="h-5 w-5" />}
            tone="amber"
            onClick={() => navigate('/conges')}
          />
          <StatCard
            label="Offres publiées"
            value={offresQuery.isLoading ? '…' : offresPubliees}
            hint={`${offresQuery.data?.length ?? 0} offre(s) au total`}
            icon={<Briefcase className="h-5 w-5" />}
            tone="violet"
            onClick={() => navigate('/recrutement')}
          />
          <StatCard
            label={isFinanceOrRh ? 'Dossiers & Formations' : 'Notes de frais à traiter'}
            value={
              isFinanceOrRh
                ? statsQuery.data?.totalDossiers ?? '…'
                : fraisATraiter
            }
            hint={
              isFinanceOrRh
                ? `${statsQuery.data?.totalFormations ?? 0} formation(s) active(s)`
                : 'Notes soumises par votre équipe'
            }
            icon={isFinanceOrRh ? <FolderKanban className="h-5 w-5" /> : <Receipt className="h-5 w-5" />}
            tone="emerald"
            onClick={() => navigate(isFinanceOrRh ? '/dossiers' : '/frais')}
          />
        </div>
      ) : (
        <div className="grid gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <StatCard
            label={`Solde de congés ${currentYear}`}
            value={soldeQuery.data ? `${soldeQuery.data.joursRestants} j` : '…'}
            hint={
              soldeQuery.data
                ? `${soldeQuery.data.joursPris} pris sur ${soldeQuery.data.joursAcquis} acquis`
                : undefined
            }
            icon={<CalendarDays className="h-5 w-5" />}
            tone="indigo"
            onClick={() => navigate('/conges')}
          />
          <StatCard
            label="Mes formations"
            value={myInscriptionsQuery.data?.length ?? 0}
            hint={`${
              myInscriptionsQuery.data?.filter((i) => i.statut === 'INSCRIT').length ?? 0
            } inscription(s) validée(s)`}
            icon={<GraduationCap className="h-5 w-5" />}
            tone="violet"
            onClick={() => navigate('/formations')}
          />
          <StatCard
            label="Mes notes de frais"
            value={fraisQuery.data?.length ?? 0}
            hint={`${
              fraisQuery.data?.filter((f) => f.statut === 'REMBOURSEE').length ?? 0
            } remboursée(s)`}
            icon={<Receipt className="h-5 w-5" />}
            tone="amber"
            onClick={() => navigate('/frais')}
          />
          <StatCard
            label="Mes bulletins de paie"
            value={myBulletinsQuery.data?.length ?? 0}
            hint={
              myBulletinsQuery.data?.[0]
                ? `Dernier net : ${formatCurrency(myBulletinsQuery.data[0].netAPayer)}`
                : 'Aucun bulletin émis'
            }
            icon={<Wallet className="h-5 w-5" />}
            tone="emerald"
            onClick={() => navigate('/paie')}
          />
        </div>
      )}

      {/* Graphiques analytiques (Staff) ou Vue personnelle (Employé) */}
      {isStaff ? (
        <div className="grid gap-6 lg:grid-cols-12">
          <Card className="lg:col-span-7">
            <CardHeader className="flex flex-row items-center justify-between">
              <div>
                <CardTitle>Répartition des demandes de congés</CardTitle>
                <CardDescription>Volume par statut sur l’ensemble du périmètre</CardDescription>
              </div>
              <Button variant="ghost" size="xs" onClick={() => navigate('/conges')}>
                Voir tout <ArrowUpRight className="h-3.5 w-3.5" />
              </Button>
            </CardHeader>
            <CardContent>
              {statsQuery.isLoading ? (
                <Skeleton className="h-64 w-full" />
              ) : (
                <div className="h-64 w-full">
                  <ResponsiveContainer width="100%" height="100%">
                    <BarChart data={congesChartData} margin={{ top: 10, right: 12, left: -16, bottom: 0 }}>
                      <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f1f5f9" />
                      <XAxis dataKey="name" tick={{ fontSize: 12, fill: '#64748b' }} axisLine={false} tickLine={false} />
                      <YAxis allowDecimals={false} tick={{ fontSize: 12, fill: '#64748b' }} axisLine={false} tickLine={false} />
                      <Tooltip
                        cursor={{ fill: '#f8fafc' }}
                        contentStyle={{
                          borderRadius: '12px',
                          border: '1px solid #e2e8f0',
                          boxShadow: '0 8px 24px rgba(15,23,42,0.08)',
                          fontSize: '12px',
                        }}
                      />
                      <Bar dataKey="valeur" name="Demandes" radius={[8, 8, 0, 0]} maxBarSize={48}>
                        {congesChartData.map((_, idx) => (
                          <Cell key={idx} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                        ))}
                      </Bar>
                    </BarChart>
                  </ResponsiveContainer>
                </div>
              )}
            </CardContent>
          </Card>

          <Card className="lg:col-span-5">
            <CardHeader className="flex flex-row items-center justify-between">
              <div>
                <CardTitle>Statut des formations</CardTitle>
                <CardDescription>Demandes et inscriptions actives</CardDescription>
              </div>
              <Button variant="ghost" size="xs" onClick={() => navigate('/formations')}>
                Catalogue <ArrowUpRight className="h-3.5 w-3.5" />
              </Button>
            </CardHeader>
            <CardContent>
              {statsQuery.isLoading ? (
                <Skeleton className="h-64 w-full" />
              ) : inscriptionsChartData.length === 0 ? (
                <div className="flex h-64 flex-col items-center justify-center text-center text-xs text-slate-400">
                  <GraduationCap className="mb-2 h-8 w-8 text-slate-300" />
                  Aucune inscription enregistrée pour le moment.
                </div>
              ) : (
                <div className="flex h-64 flex-col items-center">
                  <ResponsiveContainer width="100%" height="75%">
                    <PieChart>
                      <Pie
                        data={inscriptionsChartData}
                        dataKey="value"
                        nameKey="name"
                        innerRadius={50}
                        outerRadius={78}
                        paddingAngle={3}
                      >
                        {inscriptionsChartData.map((_, idx) => (
                          <Cell key={idx} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                        ))}
                      </Pie>
                      <Tooltip
                        contentStyle={{
                          borderRadius: '12px',
                          border: '1px solid #e2e8f0',
                          fontSize: '12px',
                        }}
                      />
                    </PieChart>
                  </ResponsiveContainer>
                  <div className="flex flex-wrap justify-center gap-3 pt-1">
                    {inscriptionsChartData.map((entry, idx) => (
                      <div key={entry.name} className="flex items-center gap-1.5 text-[11px] text-slate-600">
                        <span
                          className="h-2.5 w-2.5 rounded-full"
                          style={{ backgroundColor: CHART_COLORS[idx % CHART_COLORS.length] }}
                        />
                        <span>{entry.name}</span>
                        <span className="font-semibold text-slate-900 tabular-nums">({entry.value})</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </CardContent>
          </Card>
        </div>
      ) : null}

      {/* Activités récentes & Synthèse financière */}
      <div className="grid gap-6 lg:grid-cols-12">
        {/* Demandes de congés récentes */}
        <Card className="lg:col-span-6">
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle>Dernières demandes de congés</CardTitle>
              <CardDescription>Suivi en temps réel des absences</CardDescription>
            </div>
            <Button variant="ghost" size="xs" onClick={() => navigate('/conges')}>
              Ouvrir <ArrowUpRight className="h-3.5 w-3.5" />
            </Button>
          </CardHeader>
          <CardContent className="space-y-3">
            {congesQuery.isLoading ? (
              <Skeleton className="h-36 w-full" />
            ) : (congesQuery.data?.length ?? 0) === 0 ? (
              <p className="py-8 text-center text-xs text-slate-400">Aucune demande de congé enregistrée.</p>
            ) : (
              congesQuery.data!.slice(0, 5).map((c) => (
                <div
                  key={c.id}
                  className="flex items-center justify-between gap-3 rounded-xl border border-slate-100 bg-slate-50/50 px-3.5 py-2.5"
                >
                  <div className="min-w-0">
                    <p className="text-xs font-semibold text-slate-900 truncate">
                      {TYPE_CONGE_LABEL[c.typeConge]} • Employé #{c.employeId}
                    </p>
                    <p className="text-[11px] text-slate-500">
                      Du {formatDate(c.dateDebut)} au {formatDate(c.dateFin)}
                    </p>
                  </div>
                  <StatusBadge meta={STATUT_CONGE_META[c.statut]} />
                </div>
              ))
            )}
          </CardContent>
        </Card>

        {/* Bloc droit adaptatif selon le rôle */}
        <Card className="lg:col-span-6">
          <CardHeader className="flex flex-row items-center justify-between">
            <div>
              <CardTitle>
                {isFinanceOrRh
                  ? `Synthèse paie ${currentMonth.toString().padStart(2, '0')}/${currentYear}`
                  : 'Mes notes de frais & bulletins récents'}
              </CardTitle>
              <CardDescription>
                {isFinanceOrRh
                  ? 'Indicateurs financiers et intégrations en cours'
                  : 'Vos dernières opérations financières'}
              </CardDescription>
            </div>
            <Button
              variant="ghost"
              size="xs"
              onClick={() => navigate(isFinanceOrRh ? '/paie' : '/frais')}
            >
              Détails <ArrowUpRight className="h-3.5 w-3.5" />
            </Button>
          </CardHeader>
          <CardContent className="space-y-4">
            {isFinanceOrRh && paieSyntheseQuery.data ? (
              <div className="space-y-3">
                <div className="grid grid-cols-2 gap-3">
                  <div className="rounded-xl border border-slate-100 bg-slate-50/60 p-3">
                    <p className="text-[11px] text-slate-500">Net à payer total</p>
                    <p className="mt-1 text-base font-bold text-slate-900 tabular-nums">
                      {formatCurrency(paieSyntheseQuery.data.totalNetAPayer)}
                    </p>
                  </div>
                  <div className="rounded-xl border border-slate-100 bg-slate-50/60 p-3">
                    <p className="text-[11px] text-slate-500">Coût employeur</p>
                    <p className="mt-1 text-base font-bold text-indigo-700 tabular-nums">
                      {formatCurrency(paieSyntheseQuery.data.coutTotalEmployeur)}
                    </p>
                  </div>
                </div>
                <div className="flex items-center justify-between rounded-xl border border-indigo-100 bg-indigo-50/50 px-3.5 py-2.5 text-xs">
                  <span className="flex items-center gap-2 font-medium text-indigo-900">
                    <Rocket className="h-4 w-4 text-indigo-600" />
                    Parcours d’intégration actifs
                  </span>
                  <Badge tone="indigo">{integrationsQuery.data?.length ?? 0}</Badge>
                </div>
              </div>
            ) : (
              <div className="space-y-2.5">
                {(fraisQuery.data?.slice(0, 3) ?? []).map((f) => (
                  <div
                    key={f.id}
                    className="flex items-center justify-between rounded-xl border border-slate-100 bg-slate-50/50 px-3.5 py-2.5"
                  >
                    <div className="min-w-0">
                      <p className="text-xs font-semibold text-slate-900 truncate">{f.titre}</p>
                      <p className="text-[11px] text-slate-500 tabular-nums">
                        {formatCurrency(f.montantTotal)}
                      </p>
                    </div>
                    <StatusBadge meta={STATUT_FRAIS_META[f.statut]} />
                  </div>
                ))}
                {(myBulletinsQuery.data?.slice(0, 2) ?? []).map((b) => (
                  <div
                    key={b.id}
                    className="flex items-center justify-between rounded-xl border border-slate-100 bg-slate-50/50 px-3.5 py-2.5"
                  >
                    <div>
                      <p className="text-xs font-semibold text-slate-900">
                        Bulletin {b.mois.toString().padStart(2, '0')}/{b.annee}
                      </p>
                      <p className="text-[11px] text-slate-500 tabular-nums">
                        Net : {formatCurrency(b.netAPayer)}
                      </p>
                    </div>
                    <StatusBadge meta={STATUT_BULLETIN_META[b.statut]} />
                  </div>
                ))}
                {!fraisQuery.data?.length && !myBulletinsQuery.data?.length && (
                  <p className="py-6 text-center text-xs text-slate-400">
                    Aucune note de frais ni bulletin disponible.
                  </p>
                )}
              </div>
            )}

            {soldeQuery.data && (
              <div className="rounded-xl border border-slate-100 bg-white p-3.5">
                <div className="mb-2 flex items-center justify-between text-xs">
                  <span className="font-medium text-slate-700">
                    Consommation de vos congés annuels ({currentYear})
                  </span>
                  <span className="font-semibold text-indigo-700 tabular-nums">
                    {soldeQuery.data.joursRestants} / {soldeQuery.data.joursAcquis} j
                  </span>
                </div>
                <ProgressBar
                  value={
                    soldeQuery.data.joursAcquis > 0
                      ? (soldeQuery.data.joursPris / soldeQuery.data.joursAcquis) * 100
                      : 0
                  }
                />
              </div>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
