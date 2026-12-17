import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { CalendarDays, Check, Plus, X, Ban } from 'lucide-react'
import { toast } from 'sonner'
import { useAuth } from '@/contexts/AuthContext'
import { congeService, employeService } from '@/services/apiServices'
import { STATUT_CONGE_META, TYPE_CONGE_LABEL } from '@/lib/labels'
import { countDaysInclusive, formatDate, toInputDate } from '@/lib/format'
import { getErrorMessage } from '@/lib/utils'
import type { DemandeCongeResponse, StatutConge, TypeConge } from '@/types/api'
import {
  Button,
  Card,
  Field,
  Input,
  ProgressBar,
  Select,
  Skeleton,
  Textarea,
} from '@/components/ui/primitives'
import { ConfirmDialog, Dialog } from '@/components/ui/overlays'
import {
  EmptyState,
  ErrorAlert,
  PageHeader,
  StatusBadge,
  TableWrapper,
  Td,
  Th,
} from '@/components/ui/feedback'

const congeSchema = z
  .object({
    employeId: z.string().min(1),
    typeConge: z.enum(['ANNUEL', 'MALADIE', 'SANS_SOLDE', 'MATERNITE']),
    dateDebut: z.string().min(1, 'Date de début requise'),
    dateFin: z.string().min(1, 'Date de fin requise'),
    motif: z.string().max(500).optional().or(z.literal('')),
  })
  .refine((data) => data.dateFin >= data.dateDebut, {
    message: 'La date de fin doit être postérieure ou égale au début',
    path: ['dateFin'],
  })

type CongeFormValues = z.infer<typeof congeSchema>

export function CongesPage() {
  const { user, hasRole } = useAuth()
  const queryClient = useQueryClient()
  const isStaff = hasRole('MANAGER', 'RH', 'DIRECTION')
  const isRh = hasRole('RH')
  const currentYear = new Date().getFullYear()

  const [filterStatut, setFilterStatut] = useState<StatutConge | ''>('')
  const [filterEmployeId, setFilterEmployeId] = useState<string>('')
  const [soldeYear, setSoldeYear] = useState<number>(currentYear)
  const [createOpen, setCreateOpen] = useState(false)
  const [decisionTarget, setDecisionTarget] = useState<{
    conge: DemandeCongeResponse
    action: 'APPROUVE' | 'REFUSE'
  } | null>(null)
  const [decisionComment, setDecisionComment] = useState('')
  const [cancelTarget, setCancelTarget] = useState<DemandeCongeResponse | null>(null)

  const employesQuery = useQuery({
    queryKey: ['employes', 'all'],
    queryFn: () => employeService.list(),
    enabled: hasRole('RH', 'DIRECTION', 'MANAGER', 'COMPTABILITE'),
  })

  const employeMap = useMemo(() => {
    const map = new Map<number, string>()
    for (const e of employesQuery.data ?? []) {
      map.set(e.id, `${e.prenom} ${e.nom}`)
    }
    return map
  }, [employesQuery.data])

  const congesQuery = useQuery({
    queryKey: ['conges', filterEmployeId, filterStatut],
    queryFn: () =>
      congeService.list({
        employeId: filterEmployeId ? Number(filterEmployeId) : undefined,
        statut: filterStatut || undefined,
      }),
  })

  const soldeEmployeId = filterEmployeId ? Number(filterEmployeId) : user!.employeId
  const soldeQuery = useQuery({
    queryKey: ['conges', 'solde', soldeEmployeId, soldeYear],
    queryFn: () => congeService.solde(soldeEmployeId, soldeYear),
    enabled: !!user,
    retry: false,
  })

  const {
    register,
    handleSubmit,
    watch,
    reset,
    formState: { errors },
  } = useForm<CongeFormValues>({
    resolver: zodResolver(congeSchema),
    defaultValues: {
      employeId: String(user?.employeId ?? ''),
      typeConge: 'ANNUEL',
      dateDebut: toInputDate(),
      dateFin: toInputDate(),
      motif: '',
    },
  })

  const previewDays = countDaysInclusive(watch('dateDebut'), watch('dateFin'))

  const openCreate = () => {
    reset({
      employeId: String(user?.employeId ?? ''),
      typeConge: 'ANNUEL',
      dateDebut: toInputDate(),
      dateFin: toInputDate(),
      motif: '',
    })
    setCreateOpen(true)
  }

  const createMutation = useMutation({
    mutationFn: (values: CongeFormValues) =>
      congeService.create({
        employeId: Number(values.employeId),
        typeConge: values.typeConge as TypeConge,
        dateDebut: values.dateDebut,
        dateFin: values.dateFin,
        motif: values.motif?.trim() || null,
      }),
    onSuccess: () => {
      toast.success('Demande de congé soumise.')
      setCreateOpen(false)
      queryClient.invalidateQueries({ queryKey: ['conges'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const decisionMutation = useMutation({
    mutationFn: ({
      id,
      action,
      commentaire,
    }: {
      id: number
      action: 'APPROUVE' | 'REFUSE'
      commentaire?: string
    }) =>
      action === 'APPROUVE'
        ? congeService.approve(id, commentaire)
        : congeService.refuse(id, commentaire),
    onSuccess: (_, vars) => {
      toast.success(vars.action === 'APPROUVE' ? 'Congé approuvé.' : 'Congé refusé.')
      setDecisionTarget(null)
      setDecisionComment('')
      queryClient.invalidateQueries({ queryKey: ['conges'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
      queryClient.invalidateQueries({ queryKey: ['notif'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const cancelMutation = useMutation({
    mutationFn: (id: number) => congeService.cancel(id),
    onSuccess: () => {
      toast.success('Demande de congé annulée.')
      setCancelTarget(null)
      queryClient.invalidateQueries({ queryKey: ['conges'] })
      queryClient.invalidateQueries({ queryKey: ['dashboard'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  return (
    <div className="space-y-6">
      <PageHeader
        title="Gestion des congés"
        description="Solde annuel calculé par année civile, détection automatique des chevauchements et circuit d'approbation."
        actions={
          <Button onClick={openCreate}>
            <Plus className="h-4 w-4" />
            Nouvelle demande
          </Button>
        }
      />

      {/* Solde de congés */}
      <Card className="p-5">
        <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
          <div className="space-y-1">
            <div className="flex items-center gap-2">
              <CalendarDays className="h-4 w-4 text-indigo-600" />
              <h2 className="text-sm font-semibold text-slate-900">
                Solde de congés annuels —{' '}
                {soldeEmployeId === user?.employeId
                  ? 'Mon compteur'
                  : employeMap.get(soldeEmployeId) ?? `Employé #${soldeEmployeId}`}
              </h2>
            </div>
            {soldeQuery.data && (
              <p className="text-xs text-slate-500">
                <strong className="text-slate-900 tabular-nums">{soldeQuery.data.joursRestants}</strong>{' '}
                jour(s) restant(s) sur{' '}
                <strong className="tabular-nums">{soldeQuery.data.joursAcquis}</strong> acquis (
                <span className="tabular-nums">{soldeQuery.data.joursPris}</span> pris en {soldeYear})
              </p>
            )}
          </div>

          <div className="flex items-center gap-2">
            <Select
              value={String(soldeYear)}
              onChange={(e) => setSoldeYear(Number(e.target.value))}
              className="w-28"
            >
              {[currentYear - 1, currentYear, currentYear + 1].map((y) => (
                <option key={y} value={y}>
                  {y}
                </option>
              ))}
            </Select>
          </div>
        </div>
        {soldeQuery.data && (
          <ProgressBar
            className="mt-4"
            value={
              soldeQuery.data.joursAcquis > 0
                ? (soldeQuery.data.joursPris / soldeQuery.data.joursAcquis) * 100
                : 0
            }
          />
        )}
      </Card>

      {/* Filtres */}
      <Card className="p-4">
        <div className="flex flex-wrap items-center gap-3">
          <Select
            value={filterStatut}
            onChange={(e) => setFilterStatut(e.target.value as StatutConge | '')}
            className="w-44"
          >
            <option value="">Tous les statuts</option>
            {(Object.keys(STATUT_CONGE_META) as StatutConge[]).map((s) => (
              <option key={s} value={s}>
                {STATUT_CONGE_META[s].label}
              </option>
            ))}
          </Select>

          {isStaff && (
            <Select
              value={filterEmployeId}
              onChange={(e) => setFilterEmployeId(e.target.value)}
              className="w-64"
            >
              <option value="">Tous les collaborateurs accessibles</option>
              {(employesQuery.data ?? []).map((emp) => (
                <option key={emp.id} value={emp.id}>
                  {emp.prenom} {emp.nom} ({emp.matricule})
                </option>
              ))}
            </Select>
          )}
        </div>
      </Card>

      {congesQuery.isError && <ErrorAlert message={getErrorMessage(congesQuery.error)} />}

      {congesQuery.isLoading ? (
        <Card className="p-6 space-y-3">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-12 w-full" />
        </Card>
      ) : (congesQuery.data?.length ?? 0) === 0 ? (
        <EmptyState
          icon={<CalendarDays className="h-6 w-6" />}
          title="Aucune demande de congé"
          description="Soumettez une demande de congé ou ajustez vos filtres."
          action={
            <Button onClick={openCreate}>
              <Plus className="h-4 w-4" />
              Demander un congé
            </Button>
          }
        />
      ) : (
        <TableWrapper>
          <thead>
            <tr>
              <Th>Employé</Th>
              <Th>Type</Th>
              <Th>Période</Th>
              <Th>Durée</Th>
              <Th>Motif / Commentaire</Th>
              <Th>Statut</Th>
              <Th className="text-right">Actions</Th>
            </tr>
          </thead>
          <tbody>
            {congesQuery.data!.map((c) => {
              const isOwn = c.employeId === user?.employeId
              const canDecide =
                c.statut === 'EN_ATTENTE' &&
                !isOwn &&
                hasRole('MANAGER', 'RH', 'DIRECTION')
              const canCancel =
                (c.statut === 'EN_ATTENTE' || c.statut === 'APPROUVE') &&
                (isOwn || hasRole('RH', 'DIRECTION'))

              return (
                <tr key={c.id} className="hover:bg-slate-50/70">
                  <Td>
                    <p className="font-semibold text-slate-900">
                      {employeMap.get(c.employeId) ?? `Employé #${c.employeId}`}
                    </p>
                    <p className="text-[11px] text-slate-400">Demandé le {formatDate(c.dateDemande)}</p>
                  </Td>
                  <Td className="font-medium text-slate-800">{TYPE_CONGE_LABEL[c.typeConge]}</Td>
                  <Td className="text-xs text-slate-700 whitespace-nowrap">
                    {formatDate(c.dateDebut)} → {formatDate(c.dateFin)}
                  </Td>
                  <Td className="tabular-nums text-xs font-semibold text-slate-900">
                    {countDaysInclusive(c.dateDebut, c.dateFin)} j
                  </Td>
                  <Td className="max-w-xs">
                    <p className="text-xs text-slate-700 truncate">{c.motif || '—'}</p>
                    {c.commentaireManager && (
                      <p className="mt-0.5 text-[11px] text-indigo-600 truncate">
                        Décision : {c.commentaireManager}
                      </p>
                    )}
                  </Td>
                  <Td>
                    <StatusBadge meta={STATUT_CONGE_META[c.statut]} />
                  </Td>
                  <Td className="text-right">
                    <div className="flex justify-end gap-1.5">
                      {canDecide && (
                        <>
                          <Button
                            size="xs"
                            variant="success"
                            onClick={() => {
                              setDecisionComment('')
                              setDecisionTarget({ conge: c, action: 'APPROUVE' })
                            }}
                          >
                            <Check className="h-3.5 w-3.5" />
                            Approuver
                          </Button>
                          <Button
                            size="xs"
                            variant="danger"
                            onClick={() => {
                              setDecisionComment('')
                              setDecisionTarget({ conge: c, action: 'REFUSE' })
                            }}
                          >
                            <X className="h-3.5 w-3.5" />
                            Refuser
                          </Button>
                        </>
                      )}
                      {canCancel && (
                        <Button
                          size="xs"
                          variant="outline"
                          onClick={() => setCancelTarget(c)}
                        >
                          <Ban className="h-3.5 w-3.5 text-slate-500" />
                          Annuler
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

      {/* Modal nouvelle demande */}
      <Dialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Nouvelle demande de congé"
        description="Vérification automatique du solde annuel et des chevauchements."
        footer={
          <>
            <Button variant="outline" onClick={() => setCreateOpen(false)}>
              Annuler
            </Button>
            <Button type="submit" form="conge-form" loading={createMutation.isPending}>
              Soumettre la demande
            </Button>
          </>
        }
      >
        <form
          id="conge-form"
          onSubmit={handleSubmit((v) => createMutation.mutate(v))}
          className="space-y-4"
        >
          {isRh && (
            <Field label="Collaborateur" required error={errors.employeId?.message}>
              <Select {...register('employeId')}>
                {(employesQuery.data ?? []).map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.prenom} {emp.nom} ({emp.matricule})
                  </option>
                ))}
              </Select>
            </Field>
          )}

          <Field label="Type de congé" required error={errors.typeConge?.message}>
            <Select {...register('typeConge')}>
              {(Object.keys(TYPE_CONGE_LABEL) as TypeConge[]).map((t) => (
                <option key={t} value={t}>
                  {TYPE_CONGE_LABEL[t]}
                </option>
              ))}
            </Select>
          </Field>

          <div className="grid gap-4 sm:grid-cols-2">
            <Field label="Date de début" required error={errors.dateDebut?.message}>
              <Input type="date" min={toInputDate()} {...register('dateDebut')} />
            </Field>
            <Field label="Date de fin" required error={errors.dateFin?.message}>
              <Input type="date" min={toInputDate()} {...register('dateFin')} />
            </Field>
          </div>

          <div className="rounded-xl border border-indigo-100 bg-indigo-50/50 px-3.5 py-2.5 text-xs text-indigo-900">
            Durée calculée : <strong className="tabular-nums">{previewDays} jour(s)</strong>
          </div>

          <Field label="Motif (facultatif)" error={errors.motif?.message}>
            <Textarea {...register('motif')} placeholder="Précisez la raison de votre absence…" />
          </Field>
        </form>
      </Dialog>

      {/* Modal Approbation / Refus */}
      <Dialog
        open={!!decisionTarget}
        onClose={() => setDecisionTarget(null)}
        title={
          decisionTarget?.action === 'APPROUVE'
            ? 'Approuver la demande de congé'
            : 'Refuser la demande de congé'
        }
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setDecisionTarget(null)}>
              Fermer
            </Button>
            <Button
              variant={decisionTarget?.action === 'APPROUVE' ? 'success' : 'danger'}
              loading={decisionMutation.isPending}
              onClick={() => {
                if (decisionTarget) {
                  decisionMutation.mutate({
                    id: decisionTarget.conge.id,
                    action: decisionTarget.action,
                    commentaire: decisionComment.trim() || undefined,
                  })
                }
              }}
            >
              Confirmer
            </Button>
          </>
        }
      >
        {decisionTarget && (
          <div className="space-y-4">
            <p className="text-xs text-slate-600">
              Période :{' '}
              <strong>
                {formatDate(decisionTarget.conge.dateDebut)} →{' '}
                {formatDate(decisionTarget.conge.dateFin)}
              </strong>{' '}
              ({countDaysInclusive(decisionTarget.conge.dateDebut, decisionTarget.conge.dateFin)} j)
            </p>
            <Field label="Commentaire du manager (facultatif)">
              <Textarea
                value={decisionComment}
                onChange={(e) => setDecisionComment(e.target.value)}
                placeholder="Ex : Validé avec l'équipe…"
              />
            </Field>
          </div>
        )}
      </Dialog>

      {/* Confirmation annulation */}
      <ConfirmDialog
        open={!!cancelTarget}
        onClose={() => setCancelTarget(null)}
        onConfirm={() => cancelTarget && cancelMutation.mutate(cancelTarget.id)}
        title="Annuler cette demande de congé ?"
        message={
          cancelTarget
            ? `La demande du ${formatDate(cancelTarget.dateDebut)} au ${formatDate(cancelTarget.dateFin)} passera au statut Annulé.`
            : ''
        }
        confirmLabel="Annuler la demande"
        loading={cancelMutation.isPending}
      />
    </div>
  )
}
