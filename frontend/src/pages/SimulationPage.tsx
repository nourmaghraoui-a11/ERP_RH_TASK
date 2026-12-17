import React, { useEffect, useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'
import {
  Activity,
  ArrowDownLeft,
  ArrowUpRight,
  Building2,
  CheckCircle2,
  FolderKanban,
  GraduationCap,
  Landmark,
  RefreshCw,
  ShieldAlert,
} from 'lucide-react'
import { useAuth } from '@/contexts/AuthContext'
import { simulationService } from '@/services/apiServices'
import type { ModuleSimule, StatutEchange } from '@/types/api'
import { STATUT_ECHANGE_META } from '@/lib/labels'
import { formatCurrency, formatDateTime } from '@/lib/format'
import { getErrorMessage } from '@/lib/utils'
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardDescription,
  CardHeader,
  CardTitle,
  Field,
  Input,
  ProgressBar,
  Select,
} from '@/components/ui/primitives'
import { Tabs } from '@/components/ui/overlays'
import {
  EmptyState,
  ErrorAlert,
  PageHeader,
  SearchInput,
  StatCard,
  StatusBadge,
  TableWrapper,
  Td,
  Th,
} from '@/components/ui/feedback'

type SimTab = 'journal' | 'budget' | 'projets'

const MODULE_META: Record<ModuleSimule, { label: string; icon: React.ReactNode }> = {
  COMPTABILITE: { label: 'Comptabilité', icon: <Building2 className="h-3.5 w-3.5" /> },
  GESTION_PROJET: { label: 'Gestion de projet', icon: <FolderKanban className="h-3.5 w-3.5" /> },
  BANQUE: { label: 'Banque', icon: <Landmark className="h-3.5 w-3.5" /> },
}

export function SimulationPage() {
  const { hasRole } = useAuth()
  const queryClient = useQueryClient()
  const canEditBudget = hasRole('COMPTABILITE', 'DIRECTION')

  const now = new Date()
  const [tab, setTab] = useState<SimTab>('journal')
  const [moduleFilter, setModuleFilter] = useState<string>('TOUS')
  const [statutFilter, setStatutFilter] = useState<string>('TOUS')
  const [limite, setLimite] = useState<number>(50)
  const [search, setSearch] = useState('')
  const [budgetAnnee, setBudgetAnnee] = useState<number>(now.getFullYear())
  const [budgetInput, setBudgetInput] = useState<string>('')

  const {
    data: journal = [],
    isLoading: journalLoading,
    error: journalError,
    refetch: refetchJournal,
  } = useQuery({
    queryKey: ['simulation', 'journal', moduleFilter, statutFilter, limite],
    queryFn: () =>
      simulationService.journal({
        module: moduleFilter !== 'TOUS' ? (moduleFilter as ModuleSimule) : undefined,
        statut: statutFilter !== 'TOUS' ? (statutFilter as StatutEchange) : undefined,
        limite,
      }),
  })

  const { data: projets = [], isLoading: projetsLoading } = useQuery({
    queryKey: ['simulation', 'projets'],
    queryFn: () => simulationService.projets(),
  })

  const {
    data: budget,
    isLoading: budgetLoading,
    error: budgetError,
  } = useQuery({
    queryKey: ['simulation', 'budget', budgetAnnee],
    queryFn: () => simulationService.getBudgetFormation(budgetAnnee),
  })

  useEffect(() => {
    if (budget) {
      setBudgetInput(String(budget.montantAlloue))
    }
  }, [budget])

  const updateBudgetMutation = useMutation({
    mutationFn: (montantAlloue: number) =>
      simulationService.setBudgetFormation(budgetAnnee, montantAlloue),
    onSuccess: async (res) => {
      toast.success(`Budget formation ${res.annee} mis à jour`)
      await queryClient.invalidateQueries({ queryKey: ['simulation', 'budget', budgetAnnee] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const filteredJournal = useMemo(() => {
    const q = search.trim().toLowerCase()
    if (!q) return journal
    return journal.filter(
      (j) =>
        j.operation.toLowerCase().includes(q) ||
        (j.reference ?? '').toLowerCase().includes(q) ||
        (j.contenu ?? '').toLowerCase().includes(q) ||
        (j.messageErreur ?? '').toLowerCase().includes(q)
    )
  }, [journal, search])

  const stats = useMemo(() => {
    const echecs = journal.filter((j) => j.statut === 'ECHEC').length
    const succes = journal.filter((j) => j.statut === 'SUCCES').length
    const actifs = projets.filter((p) => p.actif).length
    return { echecs, succes, actifs }
  }, [journal, projets])

  const budgetPercent = useMemo(() => {
    if (!budget || budget.montantAlloue <= 0) return 0
    return Math.min(100, Math.round((budget.montantEngage / budget.montantAlloue) * 100))
  }, [budget])

  return (
    <div className="space-y-6">
      <PageHeader
        title="Simulation & Administration ERP"
        description="Journal des échanges inter-modules (Comptabilité, Banque, Projets) et pilotage du budget formation."
        actions={
          <Button variant="outline" onClick={() => refetchJournal()}>
            <RefreshCw className="h-4 w-4" />
            Actualiser le journal
          </Button>
        }
      />

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Échanges journalisés"
          value={journal.length}
          hint={`${stats.succes} succès · ${stats.echecs} échec(s)`}
          icon={<Activity className="h-5 w-5" />}
          tone="indigo"
        />
        <StatCard
          label="Taux de succès"
          value={
            journal.length > 0 ? `${Math.round((stats.succes / journal.length) * 100)} %` : '—'
          }
          hint={`Sur les ${limite} derniers flux`}
          icon={<CheckCircle2 className="h-5 w-5" />}
          tone="emerald"
        />
        <StatCard
          label="Projets actifs"
          value={stats.actifs}
          hint={`${projets.length} projet(s) référencé(s)`}
          icon={<FolderKanban className="h-5 w-5" />}
          tone="violet"
        />
        <StatCard
          label={`Budget disponible ${budgetAnnee}`}
          value={budget ? formatCurrency(budget.montantDisponible) : '—'}
          hint={budget ? `Alloué : ${formatCurrency(budget.montantAlloue)}` : 'Chargement…'}
          icon={<GraduationCap className="h-5 w-5" />}
          tone="amber"
        />
      </div>

      <Tabs
        value={tab}
        onChange={setTab}
        tabs={[
          {
            value: 'journal',
            label: 'Journal des échanges',
            count: journal.length,
            icon: <Activity className="h-3.5 w-3.5" />,
          },
          {
            value: 'budget',
            label: 'Budget Formation',
            icon: <GraduationCap className="h-3.5 w-3.5" />,
          },
          {
            value: 'projets',
            label: 'Projets simulés',
            count: projets.length,
            icon: <FolderKanban className="h-3.5 w-3.5" />,
          },
        ]}
      />

      {tab === 'journal' && (
        <div className="space-y-4">
          {journalError && <ErrorAlert message={getErrorMessage(journalError)} />}

          <Card className="p-4">
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
              <SearchInput
                value={search}
                onChange={setSearch}
                placeholder="Opération, référence, contenu…"
              />
              <Select value={moduleFilter} onChange={(e) => setModuleFilter(e.target.value)}>
                <option value="TOUS">Tous les modules</option>
                <option value="COMPTABILITE">Comptabilité</option>
                <option value="BANQUE">Banque</option>
                <option value="GESTION_PROJET">Gestion de projet</option>
              </Select>
              <Select value={statutFilter} onChange={(e) => setStatutFilter(e.target.value)}>
                <option value="TOUS">Tous les statuts</option>
                <option value="SUCCES">Succès</option>
                <option value="ECHEC">Échec</option>
              </Select>
              <Select value={limite} onChange={(e) => setLimite(Number(e.target.value))}>
                <option value={20}>20 derniers échanges</option>
                <option value={50}>50 derniers échanges</option>
                <option value={100}>100 derniers échanges</option>
                <option value={200}>200 derniers échanges</option>
              </Select>
            </div>
          </Card>

          {journalLoading ? (
            <Card className="p-8 text-center text-sm text-slate-500">
              Chargement du journal des échanges…
            </Card>
          ) : filteredJournal.length === 0 ? (
            <EmptyState
              icon={<Activity className="h-6 w-6" />}
              title="Aucun échange enregistré"
              description="Les interactions avec les modules externes simulés apparaîtront ici."
            />
          ) : (
            <TableWrapper>
              <thead>
                <tr>
                  <Th>Horodatage</Th>
                  <Th>Module</Th>
                  <Th>Sens</Th>
                  <Th>Opération</Th>
                  <Th>Référence</Th>
                  <Th>Détails / Payload</Th>
                  <Th>Statut</Th>
                </tr>
              </thead>
              <tbody>
                {filteredJournal.map((item) => {
                  const mod = MODULE_META[item.module]
                  return (
                    <tr key={item.id} className="hover:bg-slate-50/70">
                      <Td className="text-xs text-slate-500 whitespace-nowrap">
                        {formatDateTime(item.dateEchange)}
                      </Td>
                      <Td>
                        <Badge tone="indigo">
                          {mod.icon}
                          {mod.label}
                        </Badge>
                      </Td>
                      <Td>
                        <span className="inline-flex items-center gap-1 text-xs font-medium text-slate-600">
                          {item.sens === 'ENVOI' ? (
                            <ArrowUpRight className="h-3.5 w-3.5 text-indigo-600" />
                          ) : (
                            <ArrowDownLeft className="h-3.5 w-3.5 text-emerald-600" />
                          )}
                          {item.sens}
                        </span>
                      </Td>
                      <Td className="font-medium text-slate-900">{item.operation}</Td>
                      <Td className="font-mono text-xs text-slate-600 whitespace-nowrap">
                        {item.reference ?? '—'}
                      </Td>
                      <Td className="max-w-xs">
                        {item.contenu && (
                          <div className="truncate text-xs text-slate-600" title={item.contenu}>
                            {item.contenu}
                          </div>
                        )}
                        {item.messageErreur && (
                          <div className="mt-0.5 text-xs font-medium text-rose-600">
                            {item.messageErreur}
                          </div>
                        )}
                        {!item.contenu && !item.messageErreur && (
                          <span className="text-xs text-slate-400">—</span>
                        )}
                      </Td>
                      <Td>
                        <StatusBadge meta={STATUT_ECHANGE_META[item.statut]} />
                      </Td>
                    </tr>
                  )
                })}
              </tbody>
            </TableWrapper>
          )}
        </div>
      )}

      {tab === 'budget' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <Card>
            <CardHeader>
              <CardTitle>Enveloppe budgétaire Formation</CardTitle>
              <CardDescription>
                Suivi temps réel des engagements persistés par le module Comptabilité simulé.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-5">
              <Field label="Exercice budgétaire" className="w-40">
                <Input
                  type="number"
                  min={2020}
                  max={2100}
                  value={budgetAnnee}
                  onChange={(e) => setBudgetAnnee(Number(e.target.value) || now.getFullYear())}
                />
              </Field>

              {budgetError && <ErrorAlert message={getErrorMessage(budgetError)} />}

              {budgetLoading ? (
                <div className="py-6 text-sm text-slate-500">Chargement du budget…</div>
              ) : budget ? (
                <div className="space-y-4">
                  <div className="grid grid-cols-3 gap-3">
                    <div className="rounded-xl border border-slate-200/80 p-3">
                      <div className="text-[11px] text-slate-400">Alloué</div>
                      <div className="mt-1 text-sm font-bold text-slate-900 tabular-nums">
                        {formatCurrency(budget.montantAlloue)}
                      </div>
                    </div>
                    <div className="rounded-xl border border-slate-200/80 p-3">
                      <div className="text-[11px] text-slate-400">Engagé</div>
                      <div className="mt-1 text-sm font-bold text-amber-700 tabular-nums">
                        {formatCurrency(budget.montantEngage)}
                      </div>
                    </div>
                    <div className="rounded-xl border border-slate-200/80 p-3">
                      <div className="text-[11px] text-slate-400">Disponible</div>
                      <div className="mt-1 text-sm font-bold text-emerald-700 tabular-nums">
                        {formatCurrency(budget.montantDisponible)}
                      </div>
                    </div>
                  </div>

                  <div className="space-y-1.5">
                    <div className="flex justify-between text-xs text-slate-600">
                      <span>Taux d&apos;utilisation</span>
                      <span className="font-semibold tabular-nums">{budgetPercent} %</span>
                    </div>
                    <ProgressBar
                      value={budgetPercent}
                      color={budgetPercent > 85 ? 'rose' : budgetPercent > 65 ? 'amber' : 'indigo'}
                    />
                  </div>
                </div>
              ) : null}
            </CardContent>
          </Card>

          <Card>
            <CardHeader>
              <CardTitle>Paramétrer le plafond annuel</CardTitle>
              <CardDescription>
                Réservé aux rôles Comptabilité et Direction. Ne peut être inférieur au montant déjà
                engagé.
              </CardDescription>
            </CardHeader>
            <CardContent className="space-y-4">
              {!canEditBudget ? (
                <div className="flex items-start gap-2.5 rounded-xl border border-slate-200 bg-slate-50 p-4 text-xs text-slate-600">
                  <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0 text-slate-500" />
                  <span>
                    Votre rôle permet de consulter le budget de formation, mais seule la Comptabilité
                    ou la Direction peut modifier le montant alloué.
                  </span>
                </div>
              ) : (
                <form
                  onSubmit={(e) => {
                    e.preventDefault()
                    const val = Number(budgetInput)
                    if (!Number.isFinite(val) || val < 0) {
                      toast.error('Montant invalide')
                      return
                    }
                    updateBudgetMutation.mutate(val)
                  }}
                  className="space-y-4"
                >
                  <Field
                    label={`Nouveau montant alloué pour ${budgetAnnee} (TND)`}
                    required
                    hint={
                      budget
                        ? `Minimum autorisé (déjà engagé) : ${formatCurrency(budget.montantEngage)}`
                        : undefined
                    }
                  >
                    <Input
                      type="number"
                      step="0.001"
                      min="0"
                      value={budgetInput}
                      onChange={(e) => setBudgetInput(e.target.value)}
                    />
                  </Field>
                  <Button type="submit" loading={updateBudgetMutation.isPending}>
                    <CheckCircle2 className="h-4 w-4" />
                    Mettre à jour l&apos;enveloppe {budgetAnnee}
                  </Button>
                </form>
              )}
            </CardContent>
          </Card>
        </div>
      )}

      {tab === 'projets' && (
        <div>
          {projetsLoading ? (
            <Card className="p-8 text-center text-sm text-slate-500">
              Chargement des projets simulés…
            </Card>
          ) : projets.length === 0 ? (
            <EmptyState
              icon={<FolderKanban className="h-6 w-6" />}
              title="Aucun projet configuré"
              description="Les codes projets du module Gestion de projet apparaîtront ici."
            />
          ) : (
            <TableWrapper>
              <thead>
                <tr>
                  <Th>Code projet</Th>
                  <Th>Intitulé</Th>
                  <Th>Statut</Th>
                </tr>
              </thead>
              <tbody>
                {projets.map((p) => (
                  <tr key={p.code} className="hover:bg-slate-50/70">
                    <Td className="font-mono font-semibold text-indigo-700">{p.code}</Td>
                    <Td className="font-medium text-slate-900">{p.nom}</Td>
                    <Td>
                      <Badge tone={p.actif ? 'emerald' : 'slate'} dot>
                        {p.actif ? 'Actif (imputations autorisées)' : 'Clôturé'}
                      </Badge>
                    </Td>
                  </tr>
                ))}
              </tbody>
            </TableWrapper>
          )}
        </div>
      )}
    </div>
  )
}
