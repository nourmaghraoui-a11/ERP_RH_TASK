import { useEffect, useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import {
  Bar,
  BarChart,
  CartesianGrid,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import {
  AlertCircle,
  BadgeCheck,
  Banknote,
  Building2,
  Calculator,
  CheckCircle2,
  FileSpreadsheet,
  Layers,
  Plus,
  RefreshCw,
  RotateCcw,
  Trash2,
  UserCheck,
  Wallet,
} from 'lucide-react'
import { useAuth } from '@/contexts/AuthContext'
import { employeService, paieService } from '@/services/apiServices'
import type { BulletinPaieResponse, EmployeResponse, StatutBulletin } from '@/types/api'
import { STATUT_BULLETIN_META } from '@/lib/labels'
import { formatCurrency, formatDate, formatMonthYear } from '@/lib/format'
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
  Select,
  Separator,
} from '@/components/ui/primitives'
import { ConfirmDialog, Dialog, Sheet, Tabs } from '@/components/ui/overlays'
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

type PaieTab = 'bulletins' | 'profils' | 'synthese'

const MOIS_LIST = [
  { value: 1, label: 'Janvier' },
  { value: 2, label: 'Février' },
  { value: 3, label: 'Mars' },
  { value: 4, label: 'Avril' },
  { value: 5, label: 'Mai' },
  { value: 6, label: 'Juin' },
  { value: 7, label: 'Juillet' },
  { value: 8, label: 'Août' },
  { value: 9, label: 'Septembre' },
  { value: 10, label: 'Octobre' },
  { value: 11, label: 'Novembre' },
  { value: 12, label: 'Décembre' },
]

const generateSchema = z.object({
  employeId: z.coerce.number().int().positive('Sélectionnez un collaborateur'),
  annee: z.coerce.number().int().min(2020).max(2100),
  mois: z.coerce.number().int().min(1).max(12),
  primeExceptionnelle: z.coerce.number().min(0).optional(),
})
type GenerateValues = z.infer<typeof generateSchema>

const lotSchema = z.object({
  annee: z.coerce.number().int().min(2020).max(2100),
  mois: z.coerce.number().int().min(1).max(12),
})
type LotValues = z.infer<typeof lotSchema>

const profilSchema = z.object({
  salaireBrutBase: z.coerce.number().positive('Le salaire de base doit être positif'),
  primesFixes: z.coerce.number().min(0, 'Montant invalide'),
  chefDeFamille: z.boolean(),
  nombreEnfants: z.coerce.number().int().min(0).max(20),
})
type ProfilValues = z.infer<typeof profilSchema>

export function PaiePage() {
  const { user, hasRole } = useAuth()
  const queryClient = useQueryClient()

  const canManagePaie = hasRole('RH', 'COMPTABILITE', 'DIRECTION')
  const canControlCompta = hasRole('COMPTABILITE', 'DIRECTION')
  const canCorrectRh = hasRole('RH', 'DIRECTION')

  const now = new Date()
  const [activeTab, setActiveTab] = useState<PaieTab>('bulletins')
  const [filterAnnee, setFilterAnnee] = useState<string>('')
  const [filterMois, setFilterMois] = useState<string>('')
  const [filterStatut, setFilterStatut] = useState<string>('TOUS')
  const [search, setSearch] = useState('')

  const [selectedBulletin, setSelectedBulletin] = useState<BulletinPaieResponse | null>(null)
  const [genOpen, setGenOpen] = useState(false)
  const [lotOpen, setLotOpen] = useState(false)
  const [lotResult, setLotResult] = useState<{ bulletinsGeneres: number; ignores: string[] } | null>(
    null
  )

  const [returnBulletin, setReturnBulletin] = useState<BulletinPaieResponse | null>(null)
  const [returnComment, setReturnComment] = useState('')

  const [correctBulletin, setCorrectBulletin] = useState<BulletinPaieResponse | null>(null)
  const [correctPrime, setCorrectPrime] = useState('')

  const [confirmDelete, setConfirmDelete] = useState<BulletinPaieResponse | null>(null)

  const [selectedProfilEmployeId, setSelectedProfilEmployeId] = useState<number>(
    user?.employeId ?? 0
  )

  const [syntheseAnnee, setSyntheseAnnee] = useState<number>(now.getFullYear())
  const [syntheseMois, setSyntheseMois] = useState<number>(now.getMonth() + 1)

  const {
    data: bulletins = [],
    isLoading,
    error,
  } = useQuery({
    queryKey: ['paie', 'bulletins', filterAnnee, filterMois, filterStatut],
    queryFn: () =>
      paieService.listBulletins({
        annee: filterAnnee ? Number(filterAnnee) : undefined,
        mois: filterMois ? Number(filterMois) : undefined,
        statut: filterStatut !== 'TOUS' ? (filterStatut as StatutBulletin) : undefined,
      }),
  })

  const { data: employes = [] } = useQuery({
    queryKey: ['employes'],
    queryFn: () => employeService.list(),
    enabled: canManagePaie,
  })

  const {
    data: profilData,
    isLoading: profilLoading,
    error: profilError,
  } = useQuery({
    queryKey: ['paie', 'profil', selectedProfilEmployeId],
    queryFn: () => paieService.getProfil(selectedProfilEmployeId),
    enabled: selectedProfilEmployeId > 0,
    retry: false,
  })

  const {
    data: syntheseData,
    isLoading: syntheseLoading,
    error: syntheseError,
  } = useQuery({
    queryKey: ['paie', 'synthese', syntheseAnnee, syntheseMois],
    queryFn: () => paieService.synthese(syntheseAnnee, syntheseMois),
    enabled: canManagePaie && activeTab === 'synthese',
  })

  const employeMap = useMemo(() => {
    const map = new Map<number, EmployeResponse>()
    employes.forEach((e) => map.set(e.id, e))
    return map
  }, [employes])

  const getEmployeLabel = (employeId: number) => {
    if (user && employeId === user.employeId) return `${user.prenom} ${user.nom}`
    const emp = employeMap.get(employeId)
    return emp ? `${emp.prenom} ${emp.nom}` : `Employé #${employeId}`
  }

  const refreshPaie = async (updated?: BulletinPaieResponse) => {
    await queryClient.invalidateQueries({ queryKey: ['paie'] })
    if (updated && selectedBulletin?.id === updated.id) {
      setSelectedBulletin(updated)
    }
  }

  const genForm = useForm<GenerateValues>({
    resolver: zodResolver(generateSchema) as never,
    defaultValues: {
      employeId: 0,
      annee: now.getFullYear(),
      mois: now.getMonth() + 1,
      primeExceptionnelle: 0,
    },
  })

  const lotForm = useForm<LotValues>({
    resolver: zodResolver(lotSchema) as never,
    defaultValues: {
      annee: now.getFullYear(),
      mois: now.getMonth() + 1,
    },
  })

  const profilForm = useForm<ProfilValues>({
    resolver: zodResolver(profilSchema) as never,
    defaultValues: {
      salaireBrutBase: 0,
      primesFixes: 0,
      chefDeFamille: false,
      nombreEnfants: 0,
    },
  })

  useEffect(() => {
    if (profilData) {
      profilForm.reset({
        salaireBrutBase: profilData.salaireBrutBase,
        primesFixes: profilData.primesFixes,
        chefDeFamille: profilData.chefDeFamille,
        nombreEnfants: profilData.nombreEnfants,
      })
    } else if (profilError) {
      profilForm.reset({
        salaireBrutBase: 0,
        primesFixes: 0,
        chefDeFamille: false,
        nombreEnfants: 0,
      })
    }
  }, [profilData, profilError])

  const generateMutation = useMutation({
    mutationFn: (v: GenerateValues) =>
      paieService.generate({
        employeId: v.employeId,
        annee: v.annee,
        mois: v.mois,
        primeExceptionnelle: v.primeExceptionnelle ?? 0,
      }),
    onSuccess: async (res) => {
      toast.success(`Bulletin généré pour ${formatMonthYear(res.annee, res.mois)}`)
      setGenOpen(false)
      setSelectedBulletin(res)
      await refreshPaie(res)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const lotMutation = useMutation({
    mutationFn: (v: LotValues) => paieService.generateLot(v),
    onSuccess: async (res) => {
      toast.success(`${res.bulletinsGeneres} bulletin(s) généré(s) en lot`)
      setLotResult({ bulletinsGeneres: res.bulletinsGeneres, ignores: res.ignores })
      await refreshPaie()
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const validateMutation = useMutation({
    mutationFn: (id: number) => paieService.validate(id),
    onSuccess: async (res) => {
      toast.success('Bulletin validé et comptabilisé')
      await refreshPaie(res)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const payMutation = useMutation({
    mutationFn: (id: number) => paieService.pay(id),
    onSuccess: async (res) => {
      toast.success('Paiement effectué (virement enregistré)')
      await refreshPaie(res)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const returnMutation = useMutation({
    mutationFn: ({ id, commentaire }: { id: number; commentaire: string }) =>
      paieService.sendToCorrection(id, commentaire),
    onSuccess: async (res) => {
      toast.success('Bulletin renvoyé aux RH pour correction')
      setReturnBulletin(null)
      setReturnComment('')
      await refreshPaie(res)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const correctMutation = useMutation({
    mutationFn: ({ id, prime }: { id: number; prime?: number }) =>
      paieService.correctAndRegenerate(id, prime),
    onSuccess: async (res) => {
      toast.success('Bulletin recalculé et remis en brouillon')
      setCorrectBulletin(null)
      setCorrectPrime('')
      await refreshPaie(res)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const deleteMutation = useMutation({
    mutationFn: (id: number) => paieService.remove(id),
    onSuccess: async (_, deletedId) => {
      toast.success('Bulletin supprimé')
      setConfirmDelete(null)
      if (selectedBulletin?.id === deletedId) setSelectedBulletin(null)
      await refreshPaie()
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const saveProfilMutation = useMutation({
    mutationFn: (values: ProfilValues) =>
      paieService.saveProfil({
        employeId: selectedProfilEmployeId,
        salaireBrutBase: values.salaireBrutBase,
        primesFixes: values.primesFixes,
        chefDeFamille: values.chefDeFamille,
        nombreEnfants: values.nombreEnfants,
      }),
    onSuccess: async () => {
      toast.success('Profil salarial enregistré')
      await queryClient.invalidateQueries({
        queryKey: ['paie', 'profil', selectedProfilEmployeId],
      })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const filteredBulletins = useMemo(() => {
    const q = search.trim().toLowerCase()
    if (!q) return bulletins
    return bulletins.filter((b) => {
      const emp = getEmployeLabel(b.employeId).toLowerCase()
      const per = formatMonthYear(b.annee, b.mois).toLowerCase()
      return (
        emp.includes(q) ||
        per.includes(q) ||
        (b.referenceComptable ?? '').toLowerCase().includes(q) ||
        (b.referenceVirement ?? '').toLowerCase().includes(q)
      )
    })
  }, [bulletins, search, employeMap, user])

  const kpis = useMemo(() => {
    const totalNet = bulletins.reduce((acc, b) => acc + b.netAPayer, 0)
    const aCorriger = bulletins.filter((b) => b.statut === 'A_CORRIGER').length
    const aPayer = bulletins.filter((b) => b.statut === 'VALIDE').length
    const payes = bulletins.filter((b) => b.statut === 'PAYE').length
    return { totalNet, aCorriger, aPayer, payes }
  }, [bulletins])

  const chartData = useMemo(() => {
    if (!syntheseData) return []
    return [
      { name: 'Brut total', montant: syntheseData.masseSalarialeBrute },
      { name: 'Net à payer', montant: syntheseData.totalNetAPayer },
      { name: 'CNSS salarié', montant: syntheseData.totalCnssSalarie },
      { name: 'IRPP', montant: syntheseData.totalIrpp },
      { name: 'Charges pat.', montant: syntheseData.totalChargesPatronales },
      { name: 'Coût employeur', montant: syntheseData.coutTotalEmployeur },
    ]
  }, [syntheseData])

  return (
    <div className="space-y-6">
      <PageHeader
        title="Paie & Rémunération"
        description="Calcul tunisien CNSS / IRPP / CSS, circuit de correction RH ↔ Comptabilité et virements."
        actions={
          canManagePaie && (
            <>
              <Button variant="outline" onClick={() => { setLotResult(null); setLotOpen(true) }}>
                <Layers className="h-4 w-4" />
                Générer un lot mensuel
              </Button>
              <Button onClick={() => setGenOpen(true)}>
                <Plus className="h-4 w-4" />
                Générer un bulletin
              </Button>
            </>
          )
        }
      />

      <Tabs
        value={activeTab}
        onChange={setActiveTab}
        tabs={[
          {
            value: 'bulletins',
            label: 'Bulletins de paie',
            count: bulletins.length,
            icon: <FileSpreadsheet className="h-3.5 w-3.5" />,
          },
          {
            value: 'profils',
            label: canManagePaie ? 'Profils salariaux' : 'Mon profil salarial',
            icon: <UserCheck className="h-3.5 w-3.5" />,
          },
          ...(canManagePaie
            ? [
                {
                  value: 'synthese' as PaieTab,
                  label: 'Synthèse mensuelle',
                  icon: <Calculator className="h-3.5 w-3.5" />,
                },
              ]
            : []),
        ]}
      />

      {activeTab === 'bulletins' && (
        <div className="space-y-6">
          {error && <ErrorAlert message={getErrorMessage(error)} />}

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
            <StatCard
              label="Bulletins affichés"
              value={bulletins.length}
              hint={`${kpis.payes} bulletin(s) payé(s)`}
              icon={<FileSpreadsheet className="h-5 w-5" />}
              tone="indigo"
            />
            <StatCard
              label="Total Net à payer"
              value={formatCurrency(kpis.totalNet)}
              hint="Cumul de la sélection"
              icon={<Wallet className="h-5 w-5" />}
              tone="emerald"
            />
            <StatCard
              label="À corriger (RH)"
              value={kpis.aCorriger}
              hint="Renvoyés par la comptabilité"
              icon={<RotateCcw className="h-5 w-5" />}
              tone="rose"
            />
            <StatCard
              label="Validés prêts au paiement"
              value={kpis.aPayer}
              hint="En attente de virement bancaire"
              icon={<Banknote className="h-5 w-5" />}
              tone="violet"
            />
          </div>

          <Card className="p-4">
            <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
              <SearchInput
                value={search}
                onChange={setSearch}
                placeholder="Collaborateur, période, réf…"
              />
              <Select value={filterAnnee} onChange={(e) => setFilterAnnee(e.target.value)}>
                <option value="">Toutes les années</option>
                {[now.getFullYear() + 1, now.getFullYear(), now.getFullYear() - 1, now.getFullYear() - 2].map(
                  (y) => (
                    <option key={y} value={y}>
                      {y}
                    </option>
                  )
                )}
              </Select>
              <Select value={filterMois} onChange={(e) => setFilterMois(e.target.value)}>
                <option value="">Tous les mois</option>
                {MOIS_LIST.map((m) => (
                  <option key={m.value} value={m.value}>
                    {m.label}
                  </option>
                ))}
              </Select>
              <Select value={filterStatut} onChange={(e) => setFilterStatut(e.target.value)}>
                <option value="TOUS">Tous les statuts</option>
                {(Object.keys(STATUT_BULLETIN_META) as StatutBulletin[]).map((s) => (
                  <option key={s} value={s}>
                    {STATUT_BULLETIN_META[s].label}
                  </option>
                ))}
              </Select>
            </div>
          </Card>

          {isLoading ? (
            <Card className="p-8 text-center text-sm text-slate-500">
              Chargement des bulletins de paie…
            </Card>
          ) : filteredBulletins.length === 0 ? (
            <EmptyState
              icon={<Wallet className="h-6 w-6" />}
              title="Aucun bulletin trouvé"
              description="Aucun bulletin de paie ne correspond aux filtres sélectionnés."
              action={
                canManagePaie ? (
                  <Button onClick={() => setGenOpen(true)}>
                    <Plus className="h-4 w-4" />
                    Générer un bulletin
                  </Button>
                ) : undefined
              }
            />
          ) : (
            <TableWrapper>
              <thead>
                <tr>
                  <Th>Période</Th>
                  <Th>Collaborateur</Th>
                  <Th>Salaire brut</Th>
                  <Th>Frais remb.</Th>
                  <Th>Net à payer</Th>
                  <Th>Statut</Th>
                  <Th className="text-right">Actions</Th>
                </tr>
              </thead>
              <tbody>
                {filteredBulletins.map((b) => (
                  <tr
                    key={b.id}
                    onClick={() => setSelectedBulletin(b)}
                    className="cursor-pointer transition-colors hover:bg-slate-50/70"
                  >
                    <Td>
                      <div className="font-medium capitalize text-slate-900">
                        {formatMonthYear(b.annee, b.mois)}
                      </div>
                      <div className="text-xs text-slate-400">Bulletin #{b.id}</div>
                    </Td>
                    <Td className="font-medium text-slate-800">{getEmployeLabel(b.employeId)}</Td>
                    <Td className="tabular-nums text-slate-700 whitespace-nowrap">
                      {formatCurrency(b.salaireBrut)}
                    </Td>
                    <Td className="tabular-nums text-slate-600 whitespace-nowrap">
                      {b.remboursementFrais > 0 ? (
                        <span className="text-indigo-700 font-medium">
                          +{formatCurrency(b.remboursementFrais)}
                        </span>
                      ) : (
                        '—'
                      )}
                    </Td>
                    <Td className="font-bold text-slate-900 tabular-nums whitespace-nowrap">
                      {formatCurrency(b.netAPayer)}
                    </Td>
                    <Td>
                      <StatusBadge meta={STATUT_BULLETIN_META[b.statut]} />
                    </Td>
                    <Td className="text-right">
                      <div
                        className="inline-flex items-center gap-1.5"
                        onClick={(e) => e.stopPropagation()}
                      >
                        {canControlCompta && b.statut === 'BROUILLON' && (
                          <>
                            <Button
                              size="xs"
                              variant="outline"
                              onClick={() => {
                                setReturnComment('')
                                setReturnBulletin(b)
                              }}
                            >
                              <RotateCcw className="h-3.5 w-3.5" />
                              À corriger
                            </Button>
                            <Button
                              size="xs"
                              variant="primary"
                              loading={validateMutation.isPending}
                              onClick={() => validateMutation.mutate(b.id)}
                            >
                              <BadgeCheck className="h-3.5 w-3.5" />
                              Valider
                            </Button>
                          </>
                        )}
                        {canCorrectRh && b.statut === 'A_CORRIGER' && (
                          <Button
                            size="xs"
                            variant="secondary"
                            onClick={() => {
                              setCorrectPrime(String(b.primeExceptionnelle ?? 0))
                              setCorrectBulletin(b)
                            }}
                          >
                            <RefreshCw className="h-3.5 w-3.5" />
                            Corriger
                          </Button>
                        )}
                        {canControlCompta && b.statut === 'VALIDE' && (
                          <Button
                            size="xs"
                            variant="success"
                            loading={payMutation.isPending}
                            onClick={() => payMutation.mutate(b.id)}
                          >
                            <Banknote className="h-3.5 w-3.5" />
                            Payer
                          </Button>
                        )}
                        <Button size="xs" variant="outline" onClick={() => setSelectedBulletin(b)}>
                          Détail
                        </Button>
                      </div>
                    </Td>
                  </tr>
                ))}
              </tbody>
            </TableWrapper>
          )}
        </div>
      )}

      {activeTab === 'profils' && (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
          {canManagePaie && (
            <Card className="lg:col-span-1">
              <CardHeader>
                <CardTitle>Sélection du collaborateur</CardTitle>
                <CardDescription>
                  Consultez ou paramétrez la structure salariale d&apos;un employé.
                </CardDescription>
              </CardHeader>
              <CardContent className="space-y-3">
                <Field label="Employé">
                  <Select
                    value={selectedProfilEmployeId}
                    onChange={(e) => setSelectedProfilEmployeId(Number(e.target.value))}
                  >
                    <option value={0}>Choisir un collaborateur…</option>
                    {employes.map((e) => (
                      <option key={e.id} value={e.id}>
                        {e.prenom} {e.nom} ({e.matricule})
                      </option>
                    ))}
                  </Select>
                </Field>
                {selectedProfilEmployeId > 0 && employeMap.get(selectedProfilEmployeId) && (
                  <div className="rounded-xl border border-slate-200/80 bg-slate-50/70 p-3 text-xs space-y-1">
                    <div className="font-semibold text-slate-800">
                      {employeMap.get(selectedProfilEmployeId)!.poste}
                    </div>
                    <div className="text-slate-500">
                      Département : {employeMap.get(selectedProfilEmployeId)!.departement}
                    </div>
                  </div>
                )}
              </CardContent>
            </Card>
          )}

          <Card className={canManagePaie ? 'lg:col-span-2' : 'lg:col-span-3'}>
            <CardHeader>
              <CardTitle>
                Profil salarial —{' '}
                {selectedProfilEmployeId > 0
                  ? getEmployeLabel(selectedProfilEmployeId)
                  : 'Non sélectionné'}
              </CardTitle>
              <CardDescription>
                Données utilisées pour le calcul du salaire brut, CNSS et abattements IRPP.
              </CardDescription>
            </CardHeader>
            <CardContent>
              {profilLoading ? (
                <div className="py-8 text-center text-sm text-slate-500">Chargement du profil…</div>
              ) : profilError && !canManagePaie ? (
                <ErrorAlert message="Aucun profil salarial n'est encore configuré pour votre compte." />
              ) : (
                <form
                  onSubmit={profilForm.handleSubmit((v) => saveProfilMutation.mutate(v))}
                  className="space-y-4"
                >
                  {profilError && canManagePaie && (
                    <div className="rounded-xl border border-amber-200 bg-amber-50 px-3.5 py-2.5 text-xs text-amber-800">
                      Ce collaborateur ne possède pas encore de profil salarial. Complétez le formulaire
                      ci-dessous pour le créer.
                    </div>
                  )}

                  <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                    <Field
                      label="Salaire brut de base (TND)"
                      required
                      error={profilForm.formState.errors.salaireBrutBase?.message}
                    >
                      <Input
                        type="number"
                        step="0.001"
                        disabled={!canManagePaie}
                        {...profilForm.register('salaireBrutBase')}
                      />
                    </Field>
                    <Field
                      label="Primes fixes mensuelles (TND)"
                      error={profilForm.formState.errors.primesFixes?.message}
                    >
                      <Input
                        type="number"
                        step="0.001"
                        disabled={!canManagePaie}
                        {...profilForm.register('primesFixes')}
                      />
                    </Field>
                  </div>

                  <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
                    <Field
                      label="Nombre d'enfants à charge"
                      error={profilForm.formState.errors.nombreEnfants?.message}
                    >
                      <Input
                        type="number"
                        min={0}
                        max={20}
                        disabled={!canManagePaie}
                        {...profilForm.register('nombreEnfants')}
                      />
                    </Field>
                    <div className="flex items-end pb-1">
                      <label className="inline-flex items-center gap-2.5 text-sm font-medium text-slate-700 cursor-pointer">
                        <input
                          type="checkbox"
                          disabled={!canManagePaie}
                          className="h-4 w-4 rounded border-slate-300 text-indigo-600 focus:ring-indigo-500"
                          {...profilForm.register('chefDeFamille')}
                        />
                        Chef de famille (abattement IRPP)
                      </label>
                    </div>
                  </div>

                  {canManagePaie && (
                    <div className="flex justify-end pt-2">
                      <Button type="submit" loading={saveProfilMutation.isPending}>
                        <CheckCircle2 className="h-4 w-4" />
                        Enregistrer le profil
                      </Button>
                    </div>
                  )}
                </form>
              )}
            </CardContent>
          </Card>
        </div>
      )}

      {activeTab === 'synthese' && canManagePaie && (
        <div className="space-y-6">
          <Card className="p-4">
            <div className="flex flex-wrap items-end gap-4">
              <Field label="Année" className="w-36">
                <Input
                  type="number"
                  value={syntheseAnnee}
                  onChange={(e) => setSyntheseAnnee(Number(e.target.value) || now.getFullYear())}
                />
              </Field>
              <Field label="Mois" className="w-48">
                <Select
                  value={syntheseMois}
                  onChange={(e) => setSyntheseMois(Number(e.target.value))}
                >
                  {MOIS_LIST.map((m) => (
                    <option key={m.value} value={m.value}>
                      {m.label}
                    </option>
                  ))}
                </Select>
              </Field>
            </div>
          </Card>

          {syntheseError && <ErrorAlert message={getErrorMessage(syntheseError)} />}

          {syntheseLoading ? (
            <Card className="p-8 text-center text-sm text-slate-500">
              Calcul de la synthèse mensuelle…
            </Card>
          ) : syntheseData ? (
            <>
              <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
                <StatCard
                  label="Masse salariale brute"
                  value={formatCurrency(syntheseData.masseSalarialeBrute)}
                  hint={`${syntheseData.nombreBulletins} bulletin(s) sur la période`}
                  icon={<Wallet className="h-5 w-5" />}
                  tone="indigo"
                />
                <StatCard
                  label="Total Net à payer"
                  value={formatCurrency(syntheseData.totalNetAPayer)}
                  hint={`Inclut ${formatCurrency(syntheseData.totalRemboursementsFrais)} de frais`}
                  icon={<Banknote className="h-5 w-5" />}
                  tone="emerald"
                />
                <StatCard
                  label="Charges patronales"
                  value={formatCurrency(syntheseData.totalChargesPatronales)}
                  hint={`IRPP ${formatCurrency(syntheseData.totalIrpp)} · CSS ${formatCurrency(syntheseData.totalCss)}`}
                  icon={<Building2 className="h-5 w-5" />}
                  tone="amber"
                />
                <StatCard
                  label="Coût total employeur"
                  value={formatCurrency(syntheseData.coutTotalEmployeur)}
                  hint={`CNSS sal. ${formatCurrency(syntheseData.totalCnssSalarie)}`}
                  icon={<Calculator className="h-5 w-5" />}
                  tone="violet"
                />
              </div>

              <Card>
                <CardHeader>
                  <CardTitle className="capitalize">
                    Décomposition de la paie — {formatMonthYear(syntheseData.annee, syntheseData.mois)}
                  </CardTitle>
                  <CardDescription>
                    Comparatif des masses salariales, retenues légales et coût global employeur (TND)
                  </CardDescription>
                </CardHeader>
                <CardContent>
                  <div className="h-72 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                      <BarChart data={chartData} margin={{ top: 10, right: 16, left: 10, bottom: 8 }}>
                        <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={false} />
                        <XAxis dataKey="name" tick={{ fontSize: 12, fill: '#64748B' }} />
                        <YAxis tick={{ fontSize: 12, fill: '#64748B' }} />
                        <Tooltip
                          formatter={(val: unknown) => formatCurrency(Number(val))}
                          contentStyle={{
                            borderRadius: '12px',
                            border: '1px solid #E2E8F0',
                            fontSize: '12px',
                          }}
                        />
                        <Bar dataKey="montant" fill="#4F46E5" radius={[8, 8, 0, 0]} />
                      </BarChart>
                    </ResponsiveContainer>
                  </div>
                </CardContent>
              </Card>
            </>
          ) : null}
        </div>
      )}

      {/* Side Sheet Détail Bulletin */}
      <Sheet
        open={selectedBulletin !== null}
        onClose={() => setSelectedBulletin(null)}
        title={
          selectedBulletin
            ? `Bulletin de paie — ${formatMonthYear(selectedBulletin.annee, selectedBulletin.mois)}`
            : 'Bulletin de paie'
        }
        description={
          selectedBulletin
            ? `${getEmployeLabel(selectedBulletin.employeId)} · Généré le ${formatDate(selectedBulletin.dateGeneration)}`
            : undefined
        }
        size="lg"
        footer={
          selectedBulletin && (
            <>
              {canManagePaie &&
                (selectedBulletin.statut === 'BROUILLON' ||
                  selectedBulletin.statut === 'A_CORRIGER') && (
                  <Button
                    variant="outline"
                    onClick={() => setConfirmDelete(selectedBulletin)}
                  >
                    <Trash2 className="h-4 w-4 text-rose-600" />
                    Supprimer
                  </Button>
                )}
              {canControlCompta && selectedBulletin.statut === 'BROUILLON' && (
                <>
                  <Button
                    variant="outline"
                    onClick={() => {
                      setReturnComment('')
                      setReturnBulletin(selectedBulletin)
                    }}
                  >
                    <RotateCcw className="h-4 w-4" />
                    Renvoyer à corriger
                  </Button>
                  <Button
                    variant="primary"
                    loading={validateMutation.isPending}
                    onClick={() => validateMutation.mutate(selectedBulletin.id)}
                  >
                    <BadgeCheck className="h-4 w-4" />
                    Valider le bulletin
                  </Button>
                </>
              )}
              {canCorrectRh && selectedBulletin.statut === 'A_CORRIGER' && (
                <Button
                  variant="primary"
                  onClick={() => {
                    setCorrectPrime(String(selectedBulletin.primeExceptionnelle ?? 0))
                    setCorrectBulletin(selectedBulletin)
                  }}
                >
                  <RefreshCw className="h-4 w-4" />
                  Corriger & régénérer
                </Button>
              )}
              {canControlCompta && selectedBulletin.statut === 'VALIDE' && (
                <Button
                  variant="success"
                  loading={payMutation.isPending}
                  onClick={() => payMutation.mutate(selectedBulletin.id)}
                >
                  <Banknote className="h-4 w-4" />
                  Exécuter le paiement
                </Button>
              )}
            </>
          )
        }
      >
        {selectedBulletin && (
          <div className="space-y-5">
            <div className="flex flex-wrap items-center justify-between gap-3">
              <StatusBadge meta={STATUT_BULLETIN_META[selectedBulletin.statut]} />
              <div className="flex flex-wrap gap-2">
                {selectedBulletin.referenceComptable && (
                  <Badge tone="indigo">Compta : {selectedBulletin.referenceComptable}</Badge>
                )}
                {selectedBulletin.referenceVirement && (
                  <Badge tone="emerald">Virement : {selectedBulletin.referenceVirement}</Badge>
                )}
              </div>
            </div>

            {selectedBulletin.commentaireCorrection && (
              <div className="flex items-start gap-2.5 rounded-xl border border-rose-200 bg-rose-50 p-3.5 text-xs text-rose-800">
                <AlertCircle className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />
                <div>
                  <div className="font-semibold">Motif de retour à corriger</div>
                  <p className="mt-0.5">{selectedBulletin.commentaireCorrection}</p>
                </div>
              </div>
            )}

            <div className="rounded-2xl bg-gradient-to-br from-indigo-600 to-violet-600 p-5 text-white shadow-lg shadow-indigo-500/20">
              <div className="text-xs font-medium text-indigo-100">Net à payer</div>
              <div className="mt-1 text-3xl font-bold tracking-tight tabular-nums">
                {formatCurrency(selectedBulletin.netAPayer)}
              </div>
              {selectedBulletin.datePaiement && (
                <div className="mt-2 text-xs text-indigo-100">
                  Payé le {formatDate(selectedBulletin.datePaiement)}
                </div>
              )}
            </div>

            <Card className="p-4 space-y-2.5 text-sm">
              <div className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                Éléments de rémunération brute
              </div>
              <div className="flex justify-between">
                <span className="text-slate-600">Salaire de base</span>
                <span className="font-medium tabular-nums">
                  {formatCurrency(selectedBulletin.salaireBase)}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-600">Primes fixes</span>
                <span className="font-medium tabular-nums">
                  {formatCurrency(selectedBulletin.primesFixes)}
                </span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-600">Prime exceptionnelle</span>
                <span className="font-medium tabular-nums">
                  {formatCurrency(selectedBulletin.primeExceptionnelle)}
                </span>
              </div>
              {selectedBulletin.joursAbsenceNonPayee > 0 && (
                <div className="flex justify-between text-rose-600">
                  <span>
                    Absences non rémunérées ({selectedBulletin.joursAbsenceNonPayee} j)
                  </span>
                  <span className="font-medium tabular-nums">
                    -{formatCurrency(selectedBulletin.retenueAbsence)}
                  </span>
                </div>
              )}
              <Separator />
              <div className="flex justify-between font-semibold text-slate-900">
                <span>Salaire Brut imposable</span>
                <span className="tabular-nums">{formatCurrency(selectedBulletin.salaireBrut)}</span>
              </div>
            </Card>

            <Card className="p-4 space-y-2.5 text-sm">
              <div className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                Cotisations sociales, impôts & frais
              </div>
              <div className="flex justify-between text-slate-600">
                <span>CNSS salarié (9,18 %)</span>
                <span className="tabular-nums text-rose-600">
                  -{formatCurrency(selectedBulletin.cnssSalarie)}
                </span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>IRPP mensuel</span>
                <span className="tabular-nums text-rose-600">
                  -{formatCurrency(selectedBulletin.irpp)}
                </span>
              </div>
              <div className="flex justify-between text-slate-600">
                <span>Contribution sociale solidaire (CSS)</span>
                <span className="tabular-nums text-rose-600">
                  -{formatCurrency(selectedBulletin.css)}
                </span>
              </div>
              <div className="flex justify-between text-emerald-700 font-medium">
                <span>Remboursement notes de frais</span>
                <span className="tabular-nums">
                  +{formatCurrency(selectedBulletin.remboursementFrais)}
                </span>
              </div>
              <Separator />
              <div className="flex justify-between text-xs text-slate-500">
                <span>Charges patronales (16,57 %)</span>
                <span className="tabular-nums">
                  {formatCurrency(selectedBulletin.chargesPatronales)}
                </span>
              </div>
              <div className="flex justify-between text-xs font-semibold text-slate-700">
                <span>Coût total employeur</span>
                <span className="tabular-nums">{formatCurrency(selectedBulletin.coutEmployeur)}</span>
              </div>
            </Card>
          </div>
        )}
      </Sheet>

      {/* Dialog Générer un bulletin */}
      <Dialog
        open={genOpen}
        onClose={() => setGenOpen(false)}
        title="Générer un bulletin individuel"
        description="Calcul automatique à partir du profil salarial, des absences non payées et des frais validés."
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setGenOpen(false)}>
              Annuler
            </Button>
            <Button type="submit" form="gen-bulletin-form" loading={generateMutation.isPending}>
              Générer
            </Button>
          </>
        }
      >
        <form
          id="gen-bulletin-form"
          onSubmit={genForm.handleSubmit((v) => generateMutation.mutate(v))}
          className="space-y-4"
        >
          <Field
            label="Collaborateur"
            required
            error={genForm.formState.errors.employeId?.message}
          >
            <Select {...genForm.register('employeId')}>
              <option value={0}>Sélectionner…</option>
              {employes.map((e) => (
                <option key={e.id} value={e.id}>
                  {e.prenom} {e.nom} ({e.matricule})
                </option>
              ))}
            </Select>
          </Field>
          <div className="grid grid-cols-2 gap-3">
            <Field label="Année" required error={genForm.formState.errors.annee?.message}>
              <Input type="number" {...genForm.register('annee')} />
            </Field>
            <Field label="Mois" required error={genForm.formState.errors.mois?.message}>
              <Select {...genForm.register('mois')}>
                {MOIS_LIST.map((m) => (
                  <option key={m.value} value={m.value}>
                    {m.label}
                  </option>
                ))}
              </Select>
            </Field>
          </div>
          <Field
            label="Prime exceptionnelle (TND)"
            error={genForm.formState.errors.primeExceptionnelle?.message}
          >
            <Input type="number" step="0.001" min="0" {...genForm.register('primeExceptionnelle')} />
          </Field>
        </form>
      </Dialog>

      {/* Dialog Lot mensuel */}
      <Dialog
        open={lotOpen}
        onClose={() => setLotOpen(false)}
        title="Générer le lot de paie mensuel"
        description="Génère un bulletin brouillon pour tous les employés actifs disposant d'un profil salarial."
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setLotOpen(false)}>
              Fermer
            </Button>
            <Button type="submit" form="lot-paie-form" loading={lotMutation.isPending}>
              Lancer la génération
            </Button>
          </>
        }
      >
        <form
          id="lot-paie-form"
          onSubmit={lotForm.handleSubmit((v) => lotMutation.mutate(v))}
          className="space-y-4"
        >
          <div className="grid grid-cols-2 gap-3">
            <Field label="Année" required>
              <Input type="number" {...lotForm.register('annee')} />
            </Field>
            <Field label="Mois" required>
              <Select {...lotForm.register('mois')}>
                {MOIS_LIST.map((m) => (
                  <option key={m.value} value={m.value}>
                    {m.label}
                  </option>
                ))}
              </Select>
            </Field>
          </div>
          {lotResult && (
            <div className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs space-y-1.5">
              <div className="font-semibold text-emerald-700">
                {lotResult.bulletinsGeneres} bulletin(s) généré(s)
              </div>
              {lotResult.ignores.length > 0 && (
                <div>
                  <div className="font-medium text-slate-600">
                    Ignorés ({lotResult.ignores.length}) :
                  </div>
                  <ul className="mt-1 max-h-32 overflow-y-auto space-y-0.5 text-slate-500">
                    {lotResult.ignores.map((msg, i) => (
                      <li key={i}>• {msg}</li>
                    ))}
                  </ul>
                </div>
              )}
            </div>
          )}
        </form>
      </Dialog>

      {/* Dialog Renvoyer à corriger */}
      <Dialog
        open={returnBulletin !== null}
        onClose={() => setReturnBulletin(null)}
        title="Renvoyer le bulletin aux RH pour correction"
        description={
          returnBulletin
            ? `${getEmployeLabel(returnBulletin.employeId)} · ${formatMonthYear(returnBulletin.annee, returnBulletin.mois)}`
            : undefined
        }
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setReturnBulletin(null)}>
              Annuler
            </Button>
            <Button
              variant="danger"
              loading={returnMutation.isPending}
              disabled={!returnComment.trim()}
              onClick={() =>
                returnBulletin &&
                returnMutation.mutate({ id: returnBulletin.id, commentaire: returnComment.trim() })
              }
            >
              Renvoyer à corriger
            </Button>
          </>
        }
      >
        <Field label="Commentaire / anomalie détectée" required>
          <Input
            value={returnComment}
            onChange={(e) => setReturnComment(e.target.value)}
            placeholder="Ex. Prime trimestrielle manquante ou jours d'absence erronés…"
          />
        </Field>
      </Dialog>

      {/* Dialog Corriger & régénérer */}
      <Dialog
        open={correctBulletin !== null}
        onClose={() => setCorrectBulletin(null)}
        title="Corriger et régénérer le bulletin"
        description="Le bulletin est recalculé depuis le profil salarial actualisé et repasse en Brouillon."
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setCorrectBulletin(null)}>
              Annuler
            </Button>
            <Button
              variant="primary"
              loading={correctMutation.isPending}
              onClick={() => {
                if (!correctBulletin) return
                const parsed = correctPrime.trim() === '' ? undefined : Number(correctPrime)
                correctMutation.mutate({
                  id: correctBulletin.id,
                  prime: Number.isFinite(parsed) ? parsed : undefined,
                })
              }}
            >
              Recalculer le bulletin
            </Button>
          </>
        }
      >
        <div className="space-y-3">
          {correctBulletin?.commentaireCorrection && (
            <div className="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-900">
              Note comptabilité : {correctBulletin.commentaireCorrection}
            </div>
          )}
          <Field
            label="Prime exceptionnelle (TND, optionnel)"
            hint="Laissez la valeur actuelle ou ajustez le montant."
          >
            <Input
              type="number"
              step="0.001"
              min="0"
              value={correctPrime}
              onChange={(e) => setCorrectPrime(e.target.value)}
            />
          </Field>
        </div>
      </Dialog>

      {/* Confirm suppression bulletin */}
      <ConfirmDialog
        open={confirmDelete !== null}
        onClose={() => setConfirmDelete(null)}
        onConfirm={() => confirmDelete && deleteMutation.mutate(confirmDelete.id)}
        title="Supprimer ce bulletin ?"
        message={`Le bulletin #${confirmDelete?.id ?? ''} sera définitivement supprimé.`}
        confirmLabel="Supprimer"
        loading={deleteMutation.isPending}
      />
    </div>
  )
}
