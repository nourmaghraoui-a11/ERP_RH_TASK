import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  Ban,
  Calendar,
  Check,
  CheckCircle2,
  Clock,
  Edit3,
  GraduationCap,
  Plus,
  Send,
  Trash2,
  Wallet,
  X,
} from 'lucide-react'
import { toast } from 'sonner'
import { useAuth } from '@/contexts/AuthContext'
import { employeService, formationService, simulationService } from '@/services/apiServices'
import { STATUT_INSCRIPTION_META } from '@/lib/labels'
import { formatCurrency, formatDate, toInputDate } from '@/lib/format'
import { getErrorMessage } from '@/lib/utils'
import type { FormationResponse, InscriptionFormationResponse } from '@/types/api'
import {
  Badge,
  Button,
  Card,
  Field,
  Input,
  Select,
  Skeleton,
  Textarea,
} from '@/components/ui/primitives'
import { ConfirmDialog, Dialog, Tabs } from '@/components/ui/overlays'
import {
  EmptyState,
  ErrorAlert,
  PageHeader,
  SearchInput,
  StatusBadge,
  TableWrapper,
  Td,
  Th,
} from '@/components/ui/feedback'

type FormationTab = 'catalogue' | 'mes-demandes' | 'validations'

export function FormationsPage() {
  const { user, hasRole } = useAuth()
  const queryClient = useQueryClient()
  const isRhOrDir = hasRole('RH', 'DIRECTION')
  const isManagerOrAbove = hasRole('MANAGER', 'RH', 'DIRECTION')
  const canSeeBudget = hasRole('RH', 'COMPTABILITE', 'DIRECTION')
  const currentYear = new Date().getFullYear()

  const [tab, setTab] = useState<FormationTab>('catalogue')
  const [search, setSearch] = useState('')
  const [budgetYear, setBudgetYear] = useState(currentYear)

  // Modals Catalogue
  const [formationModalOpen, setFormationModalOpen] = useState(false)
  const [editingFormation, setEditingFormation] = useState<FormationResponse | null>(null)
  const [formationForm, setFormationForm] = useState({
    titre: '',
    description: '',
    dateDebut: toInputDate(),
    dateFin: toInputDate(),
    dureeHeures: '14',
    placesMax: '10',
    cout: '0',
  })
  const [deleteTarget, setDeleteTarget] = useState<FormationResponse | null>(null)

  // Modal demande employé
  const [requestFormation, setRequestFormation] = useState<FormationResponse | null>(null)
  const [requestMotif, setRequestMotif] = useState('')

  // Filtre validations
  const [selectedFormationId, setSelectedFormationId] = useState<string>('')
  const [selectedEmployeId, setSelectedEmployeId] = useState<string>('')
  const [decisionTarget, setDecisionTarget] = useState<{
    inscription: InscriptionFormationResponse
    action: 'VALIDER_MANAGER' | 'REFUSER'
  } | null>(null)
  const [decisionComment, setDecisionComment] = useState('')

  const formationsQuery = useQuery({
    queryKey: ['formations'],
    queryFn: formationService.list,
  })

  const formationMap = useMemo(() => {
    const map = new Map<number, FormationResponse>()
    for (const f of formationsQuery.data ?? []) map.set(f.id, f)
    return map
  }, [formationsQuery.data])

  const myInscriptionsQuery = useQuery({
    queryKey: ['formations', 'employe', user?.employeId],
    queryFn: () => formationService.listByEmploye(user!.employeId),
    enabled: !!user,
  })

  const employesQuery = useQuery({
    queryKey: ['employes', 'all'],
    queryFn: () => employeService.list(),
    enabled: isManagerOrAbove,
  })

  const employeMap = useMemo(() => {
    const map = new Map<number, string>()
    for (const e of employesQuery.data ?? []) map.set(e.id, `${e.prenom} ${e.nom}`)
    return map
  }, [employesQuery.data])

  const budgetQuery = useQuery({
    queryKey: ['simulation', 'budget-formation', budgetYear],
    queryFn: () => simulationService.getBudgetFormation(budgetYear),
    enabled: canSeeBudget,
    retry: false,
  })

  const activeFormationId =
    selectedFormationId || (formationsQuery.data?.[0]?.id ? String(formationsQuery.data[0].id) : '')

  const teamEmployes = useMemo(() => {
    const list = employesQuery.data ?? []
    if (isRhOrDir) return list
    return list.filter((e) => e.managerId === user?.employeId)
  }, [employesQuery.data, isRhOrDir, user?.employeId])

  const activeEmployeFilterId =
    selectedEmployeId || (teamEmployes[0]?.id ? String(teamEmployes[0].id) : '')

  const inscriptionsValidationQuery = useQuery({
    queryKey: [
      'formations',
      'validations',
      isRhOrDir ? 'formation' : 'employe',
      isRhOrDir ? activeFormationId : activeEmployeFilterId,
    ],
    queryFn: () =>
      isRhOrDir
        ? formationService.listInscriptions(Number(activeFormationId))
        : formationService.listByEmploye(Number(activeEmployeFilterId)),
    enabled:
      tab === 'validations' &&
      isManagerOrAbove &&
      (isRhOrDir ? !!activeFormationId : !!activeEmployeFilterId),
  })

  const filteredFormations = useMemo(() => {
    const q = search.trim().toLowerCase()
    const list = formationsQuery.data ?? []
    if (!q) return list
    return list.filter(
      (f) =>
        f.titre.toLowerCase().includes(q) ||
        (f.description ?? '').toLowerCase().includes(q)
    )
  }, [formationsQuery.data, search])

  const saveFormationMutation = useMutation({
    mutationFn: () => {
      const payload = {
        titre: formationForm.titre.trim(),
        description: formationForm.description.trim() || null,
        dateDebut: formationForm.dateDebut,
        dateFin: formationForm.dateFin,
        dureeHeures: Number(formationForm.dureeHeures),
        placesMax: Number(formationForm.placesMax),
        cout: formationForm.cout ? Number(formationForm.cout) : 0,
      }
      return editingFormation
        ? formationService.update(editingFormation.id, payload)
        : formationService.create(payload)
    },
    onSuccess: () => {
      toast.success(editingFormation ? 'Formation mise à jour.' : 'Formation ajoutée au catalogue.')
      setFormationModalOpen(false)
      queryClient.invalidateQueries({ queryKey: ['formations'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const deleteFormationMutation = useMutation({
    mutationFn: (id: number) => formationService.remove(id),
    onSuccess: () => {
      toast.success('Formation supprimée ou archivée.')
      setDeleteTarget(null)
      queryClient.invalidateQueries({ queryKey: ['formations'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const requestMutation = useMutation({
    mutationFn: () =>
      formationService.requestEnrollment(requestFormation!.id, requestMotif.trim() || undefined),
    onSuccess: () => {
      toast.success('Demande de formation soumise pour validation manager.')
      setRequestFormation(null)
      setRequestMotif('')
      queryClient.invalidateQueries({ queryKey: ['formations'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const decisionMutation = useMutation({
    mutationFn: () => {
      if (!decisionTarget) throw new Error('Aucune décision')
      return decisionTarget.action === 'VALIDER_MANAGER'
        ? formationService.validateManager(
            decisionTarget.inscription.id,
            decisionComment.trim() || undefined
          )
        : formationService.refuse(decisionTarget.inscription.id, decisionComment)
    },
    onSuccess: () => {
      toast.success('Décision enregistrée.')
      setDecisionTarget(null)
      setDecisionComment('')
      queryClient.invalidateQueries({ queryKey: ['formations'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const enrollMutation = useMutation({
    mutationFn: (id: number) => formationService.enrollFinal(id),
    onSuccess: (updated) => {
      if (updated.statut === 'INSCRIT') {
        toast.success(`Inscription confirmée (Réf. budget : ${updated.referenceBudget})`)
      } else if (updated.statut === 'REFUSEE') {
        toast.error(updated.commentaireDecision || 'Demande refusée (budget insuffisant).')
      }
      queryClient.invalidateQueries({ queryKey: ['formations'] })
      queryClient.invalidateQueries({ queryKey: ['simulation'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const finishMutation = useMutation({
    mutationFn: (id: number) => formationService.finish(id),
    onSuccess: () => {
      toast.success('Formation marquée comme terminée.')
      queryClient.invalidateQueries({ queryKey: ['formations'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const cancelMutation = useMutation({
    mutationFn: (id: number) => formationService.cancel(id),
    onSuccess: () => {
      toast.success('Demande annulée (et budget libéré si engagé).')
      queryClient.invalidateQueries({ queryKey: ['formations'] })
      queryClient.invalidateQueries({ queryKey: ['simulation'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const openCreateFormation = () => {
    setEditingFormation(null)
    setFormationForm({
      titre: '',
      description: '',
      dateDebut: toInputDate(),
      dateFin: toInputDate(),
      dureeHeures: '14',
      placesMax: '10',
      cout: '500',
    })
    setFormationModalOpen(true)
  }

  const openEditFormation = (f: FormationResponse) => {
    setEditingFormation(f)
    setFormationForm({
      titre: f.titre,
      description: f.description ?? '',
      dateDebut: f.dateDebut,
      dateFin: f.dateFin,
      dureeHeures: String(f.dureeHeures),
      placesMax: String(f.placesMax),
      cout: String(f.cout),
    })
    setFormationModalOpen(true)
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Formations & Compétences"
        description="Catalogue des formations, validation du manager, engagement budgétaire et suivi des inscriptions."
        actions={
          isRhOrDir && (
            <Button onClick={openCreateFormation}>
              <Plus className="h-4 w-4" />
              Nouvelle formation
            </Button>
          )
        }
      />

      {canSeeBudget && budgetQuery.data && (
        <Card className="p-4 bg-gradient-to-r from-indigo-50/70 via-white to-violet-50/60">
          <div className="flex flex-wrap items-center justify-between gap-4">
            <div className="flex items-center gap-3">
              <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-600 text-white">
                <Wallet className="h-5 w-5" />
              </div>
              <div>
                <p className="text-xs font-medium text-slate-500">
                  Budget formation {budgetYear} (Comptabilité simulée)
                </p>
                <p className="text-sm font-bold text-slate-900 tabular-nums">
                  Disponible : {formatCurrency(budgetQuery.data.montantDisponible)} • Engagé :{' '}
                  {formatCurrency(budgetQuery.data.montantEngage)} /{' '}
                  {formatCurrency(budgetQuery.data.montantAlloue)}
                </p>
              </div>
            </div>
            <Select
              value={String(budgetYear)}
              onChange={(e) => setBudgetYear(Number(e.target.value))}
              className="w-28"
            >
              {[currentYear - 1, currentYear, currentYear + 1].map((y) => (
                <option key={y} value={y}>
                  {y}
                </option>
              ))}
            </Select>
          </div>
        </Card>
      )}

      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <Tabs
          value={tab}
          onChange={setTab}
          tabs={[
            {
              value: 'catalogue',
              label: 'Catalogue',
              count: formationsQuery.data?.length,
              icon: <GraduationCap className="h-3.5 w-3.5" />,
            },
            {
              value: 'mes-demandes',
              label: 'Mes demandes',
              count: myInscriptionsQuery.data?.length,
              icon: <Send className="h-3.5 w-3.5" />,
            },
            ...(isManagerOrAbove
              ? [
                  {
                    value: 'validations' as const,
                    label: 'Validations & Inscriptions',
                    icon: <CheckCircle2 className="h-3.5 w-3.5" />,
                  },
                ]
              : []),
          ]}
        />
        {tab === 'catalogue' && (
          <SearchInput
            value={search}
            onChange={setSearch}
            placeholder="Rechercher une formation…"
            className="sm:w-72"
          />
        )}
      </div>

      {/* TAB 1 : CATALOGUE */}
      {tab === 'catalogue' && (
        <div>
          {formationsQuery.isError && <ErrorAlert message={getErrorMessage(formationsQuery.error)} />}
          {formationsQuery.isLoading ? (
            <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
              <Skeleton className="h-48 w-full" />
              <Skeleton className="h-48 w-full" />
            </div>
          ) : filteredFormations.length === 0 ? (
            <EmptyState
              icon={<GraduationCap className="h-6 w-6" />}
              title="Aucune formation disponible"
              description="Le catalogue ne contient aucune session active pour le moment."
            />
          ) : (
            <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
              {filteredFormations.map((f) => (
                <Card key={f.id} className="flex flex-col justify-between p-5 hover:border-indigo-200 transition-all">
                  <div className="space-y-3">
                    <div className="flex items-start justify-between gap-2">
                      <h3 className="text-base font-semibold text-slate-900">{f.titre}</h3>
                      <Badge tone="indigo">{formatCurrency(f.cout)}</Badge>
                    </div>
                    <p className="text-xs text-slate-600 line-clamp-3 leading-relaxed">
                      {f.description || 'Programme de montée en compétences PeopleFlow.'}
                    </p>
                    <div className="flex flex-wrap gap-3 text-[11px] text-slate-500">
                      <span className="inline-flex items-center gap-1">
                        <Calendar className="h-3.5 w-3.5 text-slate-400" />
                        {formatDate(f.dateDebut)} → {formatDate(f.dateFin)}
                      </span>
                      <span className="inline-flex items-center gap-1">
                        <Clock className="h-3.5 w-3.5 text-slate-400" />
                        {f.dureeHeures}h • {f.placesMax} places
                      </span>
                    </div>
                  </div>
                  <div className="mt-4 flex items-center justify-between gap-2 border-t border-slate-100 pt-3">
                    <Button
                      size="xs"
                      onClick={() => {
                        setRequestFormation(f)
                        setRequestMotif('')
                      }}
                    >
                      Demander l’inscription
                    </Button>
                    {isRhOrDir && (
                      <div className="flex gap-1">
                        <Button size="xs" variant="outline" onClick={() => openEditFormation(f)}>
                          <Edit3 className="h-3.5 w-3.5" />
                        </Button>
                        <Button size="xs" variant="outline" onClick={() => setDeleteTarget(f)}>
                          <Trash2 className="h-3.5 w-3.5 text-rose-500" />
                        </Button>
                      </div>
                    )}
                  </div>
                </Card>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 2 : MES DEMANDES */}
      {tab === 'mes-demandes' && (
        <div>
          {(myInscriptionsQuery.data?.length ?? 0) === 0 ? (
            <EmptyState
              icon={<GraduationCap className="h-6 w-6" />}
              title="Aucune demande de formation"
              description="Explorez le catalogue pour soumettre votre première demande."
              action={
                <Button onClick={() => setTab('catalogue')}>Voir le catalogue</Button>
              }
            />
          ) : (
            <TableWrapper>
              <thead>
                <tr>
                  <Th>Formation</Th>
                  <Th>Date demande</Th>
                  <Th>Motif & Décision</Th>
                  <Th>Réf. Budget</Th>
                  <Th>Statut</Th>
                  <Th className="text-right">Action</Th>
                </tr>
              </thead>
              <tbody>
                {myInscriptionsQuery.data!.map((i) => {
                  const f = formationMap.get(i.formationId)
                  const canCancel =
                    i.statut === 'DEMANDEE' ||
                    i.statut === 'VALIDEE_MANAGER' ||
                    i.statut === 'INSCRIT'
                  return (
                    <tr key={i.id}>
                      <Td>
                        <p className="font-semibold text-slate-900">
                          {f?.titre ?? `Formation #${i.formationId}`}
                        </p>
                        {f && (
                          <p className="text-[11px] text-slate-400">
                            {formatDate(f.dateDebut)} → {formatDate(f.dateFin)}
                          </p>
                        )}
                      </Td>
                      <Td className="text-xs text-slate-500">{formatDate(i.dateInscription)}</Td>
                      <Td className="max-w-xs text-xs">
                        <p className="text-slate-700 truncate">{i.motifDemande || '—'}</p>
                        {i.commentaireDecision && (
                          <p className="text-[11px] text-indigo-600 truncate">
                            {i.commentaireDecision}
                          </p>
                        )}
                      </Td>
                      <Td className="font-mono text-xs text-slate-600">
                        {i.referenceBudget || '—'}
                      </Td>
                      <Td>
                        <StatusBadge meta={STATUT_INSCRIPTION_META[i.statut]} />
                      </Td>
                      <Td className="text-right">
                        {canCancel && (
                          <Button
                            size="xs"
                            variant="outline"
                            onClick={() => cancelMutation.mutate(i.id)}
                          >
                            <Ban className="h-3.5 w-3.5" />
                            Annuler
                          </Button>
                        )}
                      </Td>
                    </tr>
                  )
                })}
              </tbody>
            </TableWrapper>
          )}
        </div>
      )}

      {/* TAB 3 : VALIDATIONS & INSCRIPTIONS */}
      {tab === 'validations' && isManagerOrAbove && (
        <div className="space-y-4">
          <Card className="p-4">
            <div className="flex flex-wrap items-center gap-3">
              {isRhOrDir ? (
                <Select
                  value={activeFormationId}
                  onChange={(e) => setSelectedFormationId(e.target.value)}
                  className="w-80"
                >
                  {(formationsQuery.data ?? []).map((f) => (
                    <option key={f.id} value={f.id}>
                      {f.titre} ({formatCurrency(f.cout)})
                    </option>
                  ))}
                </Select>
              ) : (
                <Select
                  value={activeEmployeFilterId}
                  onChange={(e) => setSelectedEmployeId(e.target.value)}
                  className="w-72"
                >
                  {teamEmployes.length === 0 ? (
                    <option value="">Aucun subordonné direct</option>
                  ) : (
                    teamEmployes.map((emp) => (
                      <option key={emp.id} value={emp.id}>
                        {emp.prenom} {emp.nom}
                      </option>
                    ))
                  )}
                </Select>
              )}
            </div>
          </Card>

          {inscriptionsValidationQuery.isLoading ? (
            <Skeleton className="h-44 w-full" />
          ) : (inscriptionsValidationQuery.data?.length ?? 0) === 0 ? (
            <EmptyState
              icon={<CheckCircle2 className="h-6 w-6" />}
              title="Aucune demande à afficher"
              description="Sélectionnez une autre formation ou un autre collaborateur."
            />
          ) : (
            <TableWrapper>
              <thead>
                <tr>
                  <Th>Collaborateur</Th>
                  <Th>Formation</Th>
                  <Th>Date</Th>
                  <Th>Commentaire / Budget</Th>
                  <Th>Statut</Th>
                  <Th className="text-right">Actions</Th>
                </tr>
              </thead>
              <tbody>
                {inscriptionsValidationQuery.data!.map((i) => {
                  const isOwn = i.employeId === user?.employeId
                  const f = formationMap.get(i.formationId)
                  return (
                    <tr key={i.id}>
                      <Td className="font-semibold text-slate-900">
                        {employeMap.get(i.employeId) ?? `Employé #${i.employeId}`}
                      </Td>
                      <Td className="text-xs text-slate-700">
                        {f?.titre ?? `Formation #${i.formationId}`}
                      </Td>
                      <Td className="text-xs text-slate-500">{formatDate(i.dateInscription)}</Td>
                      <Td className="max-w-xs text-xs">
                        <p className="truncate text-slate-600">{i.commentaireDecision || i.motifDemande || '—'}</p>
                        {i.referenceBudget && (
                          <p className="font-mono text-[11px] text-indigo-600">{i.referenceBudget}</p>
                        )}
                      </Td>
                      <Td>
                        <StatusBadge meta={STATUT_INSCRIPTION_META[i.statut]} />
                      </Td>
                      <Td className="text-right">
                        <div className="flex justify-end gap-1.5">
                          {i.statut === 'DEMANDEE' &&
                            !isOwn &&
                            hasRole('MANAGER', 'DIRECTION') && (
                              <Button
                                size="xs"
                                variant="success"
                                onClick={() => {
                                  setDecisionComment('')
                                  setDecisionTarget({
                                    inscription: i,
                                    action: 'VALIDER_MANAGER',
                                  })
                                }}
                              >
                                <Check className="h-3.5 w-3.5" />
                                Valider besoin
                              </Button>
                            )}
                          {(i.statut === 'DEMANDEE' || i.statut === 'VALIDEE_MANAGER') && !isOwn && (
                            <Button
                              size="xs"
                              variant="danger"
                              onClick={() => {
                                setDecisionComment('')
                                setDecisionTarget({ inscription: i, action: 'REFUSER' })
                              }}
                            >
                              <X className="h-3.5 w-3.5" />
                              Refuser
                            </Button>
                          )}
                          {i.statut === 'VALIDEE_MANAGER' && isRhOrDir && (
                            <Button
                              size="xs"
                              loading={enrollMutation.isPending}
                              onClick={() => enrollMutation.mutate(i.id)}
                            >
                              Inscrire (contrôle budget)
                            </Button>
                          )}
                          {i.statut === 'INSCRIT' && isRhOrDir && (
                            <Button
                              size="xs"
                              variant="secondary"
                              onClick={() => finishMutation.mutate(i.id)}
                            >
                              Terminer
                            </Button>
                          )}
                        </div>
                      </Td>
                    </tr>
                  )
                })}
              </tbody>
            </TableWrapper>
          )}
        </div>
      )}

      {/* Modal formation création/édition */}
      <Dialog
        open={formationModalOpen}
        onClose={() => setFormationModalOpen(false)}
        title={editingFormation ? 'Modifier la formation' : 'Nouvelle formation'}
        footer={
          <>
            <Button variant="outline" onClick={() => setFormationModalOpen(false)}>
              Annuler
            </Button>
            <Button
              loading={saveFormationMutation.isPending}
              disabled={!formationForm.titre.trim()}
              onClick={() => saveFormationMutation.mutate()}
            >
              Enregistrer
            </Button>
          </>
        }
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Titre" required className="sm:col-span-2">
            <Input
              value={formationForm.titre}
              onChange={(e) => setFormationForm((p) => ({ ...p, titre: e.target.value }))}
              placeholder="Architecture Spring Boot & React"
            />
          </Field>
          <Field label="Date début" required>
            <Input
              type="date"
              value={formationForm.dateDebut}
              onChange={(e) => setFormationForm((p) => ({ ...p, dateDebut: e.target.value }))}
            />
          </Field>
          <Field label="Date fin" required>
            <Input
              type="date"
              value={formationForm.dateFin}
              onChange={(e) => setFormationForm((p) => ({ ...p, dateFin: e.target.value }))}
            />
          </Field>
          <Field label="Durée (heures)" required>
            <Input
              type="number"
              min={1}
              value={formationForm.dureeHeures}
              onChange={(e) => setFormationForm((p) => ({ ...p, dureeHeures: e.target.value }))}
            />
          </Field>
          <Field label="Places max" required>
            <Input
              type="number"
              min={1}
              value={formationForm.placesMax}
              onChange={(e) => setFormationForm((p) => ({ ...p, placesMax: e.target.value }))}
            />
          </Field>
          <Field label="Coût par participant (TND)" className="sm:col-span-2">
            <Input
              type="number"
              min={0}
              step="0.001"
              value={formationForm.cout}
              onChange={(e) => setFormationForm((p) => ({ ...p, cout: e.target.value }))}
            />
          </Field>
          <Field label="Description" className="sm:col-span-2">
            <Textarea
              value={formationForm.description}
              onChange={(e) => setFormationForm((p) => ({ ...p, description: e.target.value }))}
            />
          </Field>
        </div>
      </Dialog>

      {/* Modal demande formation */}
      <Dialog
        open={!!requestFormation}
        onClose={() => setRequestFormation(null)}
        title="Demander une inscription"
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setRequestFormation(null)}>
              Annuler
            </Button>
            <Button loading={requestMutation.isPending} onClick={() => requestMutation.mutate()}>
              Soumettre
            </Button>
          </>
        }
      >
        {requestFormation && (
          <div className="space-y-4">
            <p className="text-xs text-slate-600">
              Formation : <strong>{requestFormation.titre}</strong> ({formatCurrency(requestFormation.cout)})
            </p>
            <Field label="Motif / objectif professionnel">
              <Textarea
                value={requestMotif}
                onChange={(e) => setRequestMotif(e.target.value)}
                placeholder="Ex : Nécessaire pour la migration technique du projet"
              />
            </Field>
          </div>
        )}
      </Dialog>

      {/* Modal décision validation/refus */}
      <Dialog
        open={!!decisionTarget}
        onClose={() => setDecisionTarget(null)}
        title={
          decisionTarget?.action === 'VALIDER_MANAGER'
            ? 'Valider le besoin de formation'
            : 'Refuser la demande de formation'
        }
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setDecisionTarget(null)}>
              Annuler
            </Button>
            <Button
              variant={decisionTarget?.action === 'VALIDER_MANAGER' ? 'success' : 'danger'}
              loading={decisionMutation.isPending}
              onClick={() => decisionMutation.mutate()}
            >
              Confirmer
            </Button>
          </>
        }
      >
        <Field
          label={
            decisionTarget?.action === 'REFUSER'
              ? 'Motif obligatoire'
              : 'Commentaire (facultatif)'
          }
          required={decisionTarget?.action === 'REFUSER'}
        >
          <Textarea value={decisionComment} onChange={(e) => setDecisionComment(e.target.value)} />
        </Field>
      </Dialog>

      <ConfirmDialog
        open={!!deleteTarget}
        onClose={() => setDeleteTarget(null)}
        onConfirm={() => deleteTarget && deleteFormationMutation.mutate(deleteTarget.id)}
        title="Supprimer ou archiver la formation ?"
        message={
          deleteTarget
            ? `S'il existe des inscriptions sur « ${deleteTarget.titre} », elle sera désactivée logiquement afin de préserver l'historique et le budget.`
            : ''
        }
        confirmLabel="Confirmer"
        loading={deleteFormationMutation.isPending}
      />
    </div>
  )
}
