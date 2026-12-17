import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { CheckCircle2, ClipboardCheck, Plus, Rocket, ShieldCheck, XCircle } from 'lucide-react'
import { toast } from 'sonner'
import { useAuth } from '@/contexts/AuthContext'
import { employeService, integrationService } from '@/services/apiServices'
import {
  CATEGORIE_TACHE_LABEL,
  STATUT_INTEGRATION_META,
  STATUT_TACHE_META,
} from '@/lib/labels'
import { formatDate, toInputDate } from '@/lib/format'
import { getErrorMessage } from '@/lib/utils'
import type {
  CategorieTache,
  DecisionPeriodeEssai,
  ParcoursIntegrationResponse,
  StatutIntegration,
  StatutTache,
} from '@/types/api'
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
  Skeleton,
  Textarea,
} from '@/components/ui/primitives'
import { Dialog } from '@/components/ui/overlays'
import { EmptyState, ErrorAlert, PageHeader, StatusBadge } from '@/components/ui/feedback'

export function IntegrationPage() {
  const { user, hasRole } = useAuth()
  const queryClient = useQueryClient()
  const isStaff = hasRole('RH', 'MANAGER', 'DIRECTION')
  const canStart = hasRole('RH', 'DIRECTION')

  const [filterStatut, setFilterStatut] = useState<StatutIntegration | ''>('')
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [startOpen, setStartOpen] = useState(false)
  const [startForm, setStartForm] = useState({
    employeId: '',
    tuteurId: '',
    dateDebut: toInputDate(),
    dateFinPrevue: toInputDate(new Date(Date.now() + 30 * 86400_000)),
    commentaire: '',
    genererTachesParDefaut: true,
  })

  const [taskOpen, setTaskOpen] = useState(false)
  const [taskForm, setTaskForm] = useState({
    titre: '',
    description: '',
    categorie: 'ADMINISTRATIF' as CategorieTache,
    responsableId: '',
    dateEcheance: toInputDate(),
    obligatoire: true,
  })

  const [evalOpen, setEvalOpen] = useState(false)
  const [evalDecision, setEvalDecision] = useState<DecisionPeriodeEssai>('VALIDEE')
  const [evalComment, setEvalComment] = useState('')

  const employesQuery = useQuery({
    queryKey: ['employes', 'all'],
    queryFn: () => employeService.list(),
    enabled: hasRole('RH', 'MANAGER', 'DIRECTION', 'COMPTABILITE'),
  })

  const employeMap = useMemo(() => {
    const map = new Map<number, string>()
    for (const e of employesQuery.data ?? []) map.set(e.id, `${e.prenom} ${e.nom}`)
    return map
  }, [employesQuery.data])

  const listQuery = useQuery({
    queryKey: ['integrations', filterStatut],
    queryFn: () => integrationService.list(filterStatut || undefined),
    enabled: isStaff,
  })

  const myParcoursQuery = useQuery({
    queryKey: ['integrations', 'employe', user?.employeId],
    queryFn: () => integrationService.getByEmploye(user!.employeId),
    enabled: !isStaff && !!user,
    retry: false,
  })

  const parcoursList: ParcoursIntegrationResponse[] = isStaff
    ? listQuery.data ?? []
    : myParcoursQuery.data
      ? [myParcoursQuery.data]
      : []

  const activeParcours = useMemo(
    () => parcoursList.find((p) => p.id === selectedId) ?? parcoursList[0] ?? null,
    [parcoursList, selectedId]
  )

  const progressQuery = useQuery({
    queryKey: ['integrations', 'progress', activeParcours?.id],
    queryFn: () => integrationService.progress(activeParcours!.id),
    enabled: !!activeParcours,
  })

  const tasksQuery = useQuery({
    queryKey: ['integrations', 'tasks', activeParcours?.id],
    queryFn: () => integrationService.listTasks(activeParcours!.id),
    enabled: !!activeParcours,
  })

  const startMutation = useMutation({
    mutationFn: () =>
      integrationService.start({
        employeId: Number(startForm.employeId),
        tuteurId: startForm.tuteurId ? Number(startForm.tuteurId) : null,
        dateDebut: startForm.dateDebut,
        dateFinPrevue: startForm.dateFinPrevue,
        commentaire: startForm.commentaire.trim() || null,
        genererTachesParDefaut: startForm.genererTachesParDefaut,
      }),
    onSuccess: (created) => {
      toast.success("Parcours d'intégration démarré.")
      setStartOpen(false)
      setSelectedId(created.id)
      queryClient.invalidateQueries({ queryKey: ['integrations'] })
      queryClient.invalidateQueries({ queryKey: ['employes'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const taskStatusMutation = useMutation({
    mutationFn: ({ tacheId, statut }: { tacheId: number; statut: StatutTache }) =>
      integrationService.changeTaskStatus(activeParcours!.id, tacheId, statut),
    onSuccess: () => {
      toast.success('Tâche mise à jour.')
      queryClient.invalidateQueries({ queryKey: ['integrations', 'tasks', activeParcours?.id] })
      queryClient.invalidateQueries({ queryKey: ['integrations', 'progress', activeParcours?.id] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const addTaskMutation = useMutation({
    mutationFn: () =>
      integrationService.addTask(activeParcours!.id, {
        titre: taskForm.titre,
        description: taskForm.description.trim() || null,
        categorie: taskForm.categorie,
        responsableId: taskForm.responsableId ? Number(taskForm.responsableId) : null,
        dateEcheance: taskForm.dateEcheance || null,
        obligatoire: taskForm.obligatoire,
      }),
    onSuccess: () => {
      toast.success('Tâche ajoutée au parcours.')
      setTaskOpen(false)
      setTaskForm({
        titre: '',
        description: '',
        categorie: 'ADMINISTRATIF',
        responsableId: '',
        dateEcheance: toInputDate(),
        obligatoire: true,
      })
      queryClient.invalidateQueries({ queryKey: ['integrations', 'tasks', activeParcours?.id] })
      queryClient.invalidateQueries({ queryKey: ['integrations', 'progress', activeParcours?.id] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const evaluateMutation = useMutation({
    mutationFn: () =>
      integrationService.evaluateProbation(activeParcours!.id, {
        decision: evalDecision,
        commentaire: evalComment.trim() || null,
      }),
    onSuccess: (updated) => {
      toast.success(
        updated.statut === 'TERMINE'
          ? 'Période d’essai validée : employé confirmé ACTIF.'
          : 'Période d’essai non validée : employé passé INACTIF.'
      )
      setEvalOpen(false)
      setEvalComment('')
      queryClient.invalidateQueries({ queryKey: ['integrations'] })
      queryClient.invalidateQueries({ queryKey: ['employes'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  return (
    <div className="space-y-6">
      <PageHeader
        title="Intégration & Période d'essai"
        description="Checklist d'accueil, suivi de progression et évaluation managériale de fin de période d'essai."
        actions={
          canStart && (
            <Button onClick={() => setStartOpen(true)}>
              <Plus className="h-4 w-4" />
              Démarrer une intégration
            </Button>
          )
        }
      />

      {isStaff && (
        <div className="flex items-center gap-3">
          <Select
            value={filterStatut}
            onChange={(e) => setFilterStatut(e.target.value as StatutIntegration | '')}
            className="w-48"
          >
            <option value="">Tous les statuts</option>
            {(Object.keys(STATUT_INTEGRATION_META) as StatutIntegration[]).map((s) => (
              <option key={s} value={s}>
                {STATUT_INTEGRATION_META[s].label}
              </option>
            ))}
          </Select>
        </div>
      )}

      {listQuery.isError && <ErrorAlert message={getErrorMessage(listQuery.error)} />}

      {(isStaff ? listQuery.isLoading : myParcoursQuery.isLoading) ? (
        <Skeleton className="h-64 w-full" />
      ) : parcoursList.length === 0 ? (
        <EmptyState
          icon={<Rocket className="h-6 w-6" />}
          title="Aucun parcours d'intégration"
          description={
            isStaff
              ? 'Démarrez un parcours pour un nouveau collaborateur ou embauchez un candidat.'
              : "Vous n'avez aucun parcours d'intégration associé."
          }
        />
      ) : (
        <div className="grid gap-6 lg:grid-cols-12">
          {/* Colonne liste */}
          <div className="space-y-3 lg:col-span-4">
            {parcoursList.map((p) => {
              const active = activeParcours?.id === p.id
              return (
                <Card
                  key={p.id}
                  onClick={() => setSelectedId(p.id)}
                  className={`cursor-pointer p-4 transition-all ${
                    active ? 'border-indigo-500 ring-2 ring-indigo-500/15' : 'hover:border-slate-300'
                  }`}
                >
                  <div className="flex items-start justify-between gap-2">
                    <div>
                      <p className="text-sm font-semibold text-slate-900">
                        {employeMap.get(p.employeId) ?? `Employé #${p.employeId}`}
                      </p>
                      <p className="mt-0.5 text-xs text-slate-500">
                        Du {formatDate(p.dateDebut)} au {formatDate(p.dateFinPrevue)}
                      </p>
                    </div>
                    <StatusBadge meta={STATUT_INTEGRATION_META[p.statut]} />
                  </div>
                  {p.tuteurId && (
                    <p className="mt-2 text-[11px] text-slate-400">
                      Tuteur : {employeMap.get(p.tuteurId) ?? `#${p.tuteurId}`}
                    </p>
                  )}
                </Card>
              )
            })}
          </div>

          {/* Colonne détail + tâches */}
          <div className="lg:col-span-8">
            {activeParcours && (
              <Card>
                <CardHeader className="border-b border-slate-100">
                  <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                    <div>
                      <div className="flex items-center gap-2">
                        <CardTitle className="text-base">
                          Parcours de {employeMap.get(activeParcours.employeId) ?? `Employé #${activeParcours.employeId}`}
                        </CardTitle>
                        <StatusBadge meta={STATUT_INTEGRATION_META[activeParcours.statut]} />
                      </div>
                      <CardDescription className="mt-1">
                        Période prévue : {formatDate(activeParcours.dateDebut)} →{' '}
                        {formatDate(activeParcours.dateFinPrevue)}
                        {activeParcours.dateFinReelle &&
                          ` • Clôturé le ${formatDate(activeParcours.dateFinReelle)}`}
                      </CardDescription>
                    </div>

                    {activeParcours.statut === 'EN_COURS' && (
                      <div className="flex flex-wrap gap-2">
                        {isStaff && (
                          <Button size="sm" variant="outline" onClick={() => setTaskOpen(true)}>
                            <Plus className="h-3.5 w-3.5" />
                            Ajouter tâche
                          </Button>
                        )}
                        {hasRole('MANAGER', 'DIRECTION') &&
                          activeParcours.employeId !== user?.employeId && (
                            <Button
                              size="sm"
                              onClick={() => {
                                setEvalDecision('VALIDEE')
                                setEvalComment('')
                                setEvalOpen(true)
                              }}
                            >
                              <ShieldCheck className="h-3.5 w-3.5" />
                              Évaluer période d’essai
                            </Button>
                          )}
                      </div>
                    )}
                  </div>

                  {progressQuery.data && (
                    <div className="mt-4 rounded-xl border border-slate-100 bg-slate-50/70 p-3.5">
                      <div className="mb-2 flex items-center justify-between text-xs">
                        <span className="font-medium text-slate-700">
                          Progression : {progressQuery.data.tachesTerminees} /{' '}
                          {progressQuery.data.totalTaches} tâche(s) terminée(s)
                        </span>
                        <span className="font-bold text-indigo-700 tabular-nums">
                          {progressQuery.data.pourcentage}%
                        </span>
                      </div>
                      <ProgressBar
                        value={progressQuery.data.pourcentage}
                        color={progressQuery.data.pourcentage === 100 ? 'emerald' : 'indigo'}
                      />
                      {progressQuery.data.tachesObligatoiresRestantes > 0 && (
                        <p className="mt-2 text-[11px] text-amber-700">
                          {progressQuery.data.tachesObligatoiresRestantes} tâche(s) obligatoire(s)
                          restante(s) avant confirmation.
                        </p>
                      )}
                    </div>
                  )}
                </CardHeader>

                <CardContent className="pt-4 space-y-3">
                  {activeParcours.decisionPeriodeEssai && (
                    <div
                      className={`flex items-start gap-2.5 rounded-xl border p-3.5 text-xs ${
                        activeParcours.decisionPeriodeEssai === 'VALIDEE'
                          ? 'border-emerald-200 bg-emerald-50 text-emerald-900'
                          : 'border-rose-200 bg-rose-50 text-rose-900'
                      }`}
                    >
                      {activeParcours.decisionPeriodeEssai === 'VALIDEE' ? (
                        <CheckCircle2 className="h-4 w-4 shrink-0 text-emerald-600" />
                      ) : (
                        <XCircle className="h-4 w-4 shrink-0 text-rose-600" />
                      )}
                      <div>
                        <p className="font-semibold">
                          Évaluation période d’essai :{' '}
                          {activeParcours.decisionPeriodeEssai === 'VALIDEE'
                            ? 'Validée'
                            : 'Non validée'}{' '}
                          ({formatDate(activeParcours.dateEvaluationEssai)})
                        </p>
                        {activeParcours.commentaireEvaluation && (
                          <p className="mt-0.5">{activeParcours.commentaireEvaluation}</p>
                        )}
                      </div>
                    </div>
                  )}

                  <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                    Checklist d'intégration
                  </h4>

                  {tasksQuery.isLoading ? (
                    <Skeleton className="h-32 w-full" />
                  ) : (tasksQuery.data?.length ?? 0) === 0 ? (
                    <p className="py-6 text-center text-xs text-slate-400">Aucune tâche définie.</p>
                  ) : (
                    <div className="space-y-2.5">
                      {tasksQuery.data!.map((t) => (
                        <div
                          key={t.id}
                          className="flex flex-col gap-3 rounded-xl border border-slate-100 bg-white p-3.5 sm:flex-row sm:items-center sm:justify-between"
                        >
                          <div className="min-w-0 space-y-1">
                            <div className="flex flex-wrap items-center gap-2">
                              <span className="text-xs font-semibold text-slate-900">{t.titre}</span>
                              <Badge tone="indigo">{CATEGORIE_TACHE_LABEL[t.categorie]}</Badge>
                              {t.obligatoire && <Badge tone="amber">Obligatoire</Badge>}
                            </div>
                            {t.description && (
                              <p className="text-xs text-slate-500">{t.description}</p>
                            )}
                            <p className="text-[11px] text-slate-400">
                              Échéance : {formatDate(t.dateEcheance)}
                              {t.dateCompletion && ` • Terminée le ${formatDate(t.dateCompletion)}`}
                            </p>
                          </div>

                          <div className="flex items-center gap-2 shrink-0">
                            <StatusBadge meta={STATUT_TACHE_META[t.statut]} />
                            {activeParcours.statut === 'EN_COURS' && (
                              <Select
                                value={t.statut}
                                onChange={(e) =>
                                  taskStatusMutation.mutate({
                                    tacheId: t.id,
                                    statut: e.target.value as StatutTache,
                                  })
                                }
                                className="h-8 w-32 text-xs"
                              >
                                {(Object.keys(STATUT_TACHE_META) as StatutTache[]).map((st) => (
                                  <option key={st} value={st}>
                                    {STATUT_TACHE_META[st].label}
                                  </option>
                                ))}
                              </Select>
                            )}
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </CardContent>
              </Card>
            )}
          </div>
        </div>
      )}

      {/* Modal démarrer parcours */}
      <Dialog
        open={startOpen}
        onClose={() => setStartOpen(false)}
        title="Démarrer un parcours d'intégration"
        footer={
          <>
            <Button variant="outline" onClick={() => setStartOpen(false)}>
              Annuler
            </Button>
            <Button
              loading={startMutation.isPending}
              disabled={!startForm.employeId}
              onClick={() => startMutation.mutate()}
            >
              Démarrer
            </Button>
          </>
        }
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Nouvel employé" required className="sm:col-span-2">
            <Select
              value={startForm.employeId}
              onChange={(e) => setStartForm((p) => ({ ...p, employeId: e.target.value }))}
            >
              <option value="">Sélectionner…</option>
              {(employesQuery.data ?? []).map((emp) => (
                <option key={emp.id} value={emp.id}>
                  {emp.prenom} {emp.nom} ({emp.matricule})
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Tuteur d'intégration" className="sm:col-span-2">
            <Select
              value={startForm.tuteurId}
              onChange={(e) => setStartForm((p) => ({ ...p, tuteurId: e.target.value }))}
            >
              <option value="">Aucun tuteur</option>
              {(employesQuery.data ?? []).map((emp) => (
                <option key={emp.id} value={emp.id}>
                  {emp.prenom} {emp.nom}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Date de début" required>
            <Input
              type="date"
              value={startForm.dateDebut}
              onChange={(e) => setStartForm((p) => ({ ...p, dateDebut: e.target.value }))}
            />
          </Field>
          <Field label="Fin prévue" required>
            <Input
              type="date"
              value={startForm.dateFinPrevue}
              onChange={(e) => setStartForm((p) => ({ ...p, dateFinPrevue: e.target.value }))}
            />
          </Field>
          <div className="sm:col-span-2 flex items-center gap-2">
            <input
              id="gen-tasks"
              type="checkbox"
              checked={startForm.genererTachesParDefaut}
              onChange={(e) =>
                setStartForm((p) => ({ ...p, genererTachesParDefaut: e.target.checked }))
              }
              className="h-4 w-4 accent-indigo-600"
            />
            <label htmlFor="gen-tasks" className="text-xs font-medium text-slate-700">
              Générer les 5 tâches d'accueil standard
            </label>
          </div>
          <Field label="Commentaire" className="sm:col-span-2">
            <Textarea
              value={startForm.commentaire}
              onChange={(e) => setStartForm((p) => ({ ...p, commentaire: e.target.value }))}
            />
          </Field>
        </div>
      </Dialog>

      {/* Modal ajout tâche */}
      <Dialog
        open={taskOpen}
        onClose={() => setTaskOpen(false)}
        title="Ajouter une tâche d'intégration"
        footer={
          <>
            <Button variant="outline" onClick={() => setTaskOpen(false)}>
              Annuler
            </Button>
            <Button
              loading={addTaskMutation.isPending}
              disabled={!taskForm.titre.trim()}
              onClick={() => addTaskMutation.mutate()}
            >
              Ajouter
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <Field label="Titre" required>
            <Input
              value={taskForm.titre}
              onChange={(e) => setTaskForm((p) => ({ ...p, titre: e.target.value }))}
              placeholder="Ex : Configurer les accès GitLab"
            />
          </Field>
          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Catégorie" required>
              <Select
                value={taskForm.categorie}
                onChange={(e) =>
                  setTaskForm((p) => ({ ...p, categorie: e.target.value as CategorieTache }))
                }
              >
                {(Object.keys(CATEGORIE_TACHE_LABEL) as CategorieTache[]).map((c) => (
                  <option key={c} value={c}>
                    {CATEGORIE_TACHE_LABEL[c]}
                  </option>
                ))}
              </Select>
            </Field>
            <Field label="Échéance">
              <Input
                type="date"
                value={taskForm.dateEcheance}
                onChange={(e) => setTaskForm((p) => ({ ...p, dateEcheance: e.target.value }))}
              />
            </Field>
          </div>
          <Field label="Description">
            <Textarea
              value={taskForm.description}
              onChange={(e) => setTaskForm((p) => ({ ...p, description: e.target.value }))}
            />
          </Field>
          <div className="flex items-center gap-2">
            <input
              id="task-obligatoire"
              type="checkbox"
              checked={taskForm.obligatoire}
              onChange={(e) => setTaskForm((p) => ({ ...p, obligatoire: e.target.checked }))}
              className="h-4 w-4 accent-indigo-600"
            />
            <label htmlFor="task-obligatoire" className="text-xs font-medium text-slate-700">
              Tâche obligatoire pour valider la période d’essai
            </label>
          </div>
        </div>
      </Dialog>

      {/* Modal évaluation période d'essai */}
      <Dialog
        open={evalOpen}
        onClose={() => setEvalOpen(false)}
        title="Évaluation de la période d'essai"
        description="La validation confirme le collaborateur (ACTIF). La non-validation passe l'employé en INACTIF."
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setEvalOpen(false)}>
              Annuler
            </Button>
            <Button
              variant={evalDecision === 'VALIDEE' ? 'success' : 'danger'}
              loading={evaluateMutation.isPending}
              onClick={() => evaluateMutation.mutate()}
            >
              <ClipboardCheck className="h-4 w-4" />
              Enregistrer l'évaluation
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <Field label="Décision" required>
            <Select
              value={evalDecision}
              onChange={(e) => setEvalDecision(e.target.value as DecisionPeriodeEssai)}
            >
              <option value="VALIDEE">Période d’essai validée (confirmer l’employé)</option>
              <option value="NON_VALIDEE">Non validée (fin de collaboration)</option>
            </Select>
          </Field>
          <Field
            label={
              evalDecision === 'NON_VALIDEE'
                ? 'Commentaire justificatif (obligatoire)'
                : 'Commentaire (facultatif)'
            }
            required={evalDecision === 'NON_VALIDEE'}
          >
            <Textarea
              value={evalComment}
              onChange={(e) => setEvalComment(e.target.value)}
              placeholder="Bilan de la période d'essai…"
            />
          </Field>
        </div>
      </Dialog>
    </div>
  )
}
