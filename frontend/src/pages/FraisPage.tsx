import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { toast } from 'sonner'
import {
  AlertTriangle,
  BadgeCheck,
  Ban,
  Calendar,
  CheckCircle2,
  CreditCard,
  FileText,
  FolderKanban,
  Plus,
  Receipt,
  Send,
  Trash2,
  XCircle,
} from 'lucide-react'
import { useAuth } from '@/contexts/AuthContext'
import { employeService, fraisService, simulationService } from '@/services/apiServices'
import type {
  CategorieFrais,
  EmployeResponse,
  NoteFraisResumeResponse,
  StatutNoteFrais,
} from '@/types/api'
import { CATEGORIE_FRAIS_META, STATUT_FRAIS_META } from '@/lib/labels'
import { formatCurrency, formatDate, toInputDate } from '@/lib/format'
import { getErrorMessage } from '@/lib/utils'
import {
  Badge,
  Button,
  Card,
  CardContent,
  CardHeader,
  CardTitle,
  Field,
  Input,
  Select,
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

const createNoteSchema = z.object({
  titre: z.string().trim().min(3, 'Titre requis (3 caractères minimum)').max(120),
})
type CreateNoteValues = z.infer<typeof createNoteSchema>

const addLineSchema = z.object({
  dateDepense: z.string().min(1, 'Date requise'),
  categorie: z.enum([
    'TRANSPORT',
    'HEBERGEMENT',
    'RESTAURATION',
    'FOURNITURES',
    'TELECOM',
    'AUTRE',
  ]),
  description: z.string().trim().min(2, 'Description requise').max(200),
  montant: z.coerce.number().positive('Le montant doit être positif'),
  codeProjet: z.string().optional(),
  justificatif: z.string().optional(),
})
type AddLineValues = z.infer<typeof addLineSchema>

type DecisionAction = 'approuver' | 'refuser' | 'valider'

const STEPS_ORDER: StatutNoteFrais[] = [
  'BROUILLON',
  'SOUMISE',
  'APPROUVEE',
  'VALIDEE',
  'REMBOURSEE',
]

export function FraisPage() {
  const { user, hasRole } = useAuth()
  const queryClient = useQueryClient()

  const canListEmployees = hasRole('RH', 'DIRECTION', 'MANAGER', 'COMPTABILITE')
  const canManagerApprove = hasRole('MANAGER', 'RH', 'DIRECTION')
  const canComptaValidate = hasRole('COMPTABILITE', 'DIRECTION')

  const [tabStatut, setTabStatut] = useState<'TOUS' | StatutNoteFrais>('TOUS')
  const [search, setSearch] = useState('')
  const [selectedId, setSelectedId] = useState<number | null>(null)
  const [createOpen, setCreateOpen] = useState(false)
  const [confirmCancelNote, setConfirmCancelNote] = useState<NoteFraisResumeResponse | null>(null)
  const [decisionState, setDecisionState] = useState<{
    note: NoteFraisResumeResponse
    action: DecisionAction
  } | null>(null)
  const [decisionComment, setDecisionComment] = useState('')

  const {
    data: notes = [],
    isLoading,
    error,
  } = useQuery({
    queryKey: ['frais'],
    queryFn: () => fraisService.list(),
  })

  const { data: employes = [] } = useQuery({
    queryKey: ['employes'],
    queryFn: () => employeService.list(),
    enabled: canListEmployees,
  })

  const { data: projets = [] } = useQuery({
    queryKey: ['simulation', 'projets'],
    queryFn: () => simulationService.projets(),
  })

  const { data: selectedDetail, isLoading: detailLoading } = useQuery({
    queryKey: ['frais', selectedId],
    queryFn: () => fraisService.get(selectedId!),
    enabled: selectedId !== null,
  })

  const employeMap = useMemo(() => {
    const map = new Map<number, EmployeResponse>()
    employes.forEach((e) => map.set(e.id, e))
    return map
  }, [employes])

  const getEmployeLabel = (employeId: number) => {
    if (user && employeId === user.employeId) {
      return `${user.prenom} ${user.nom}`
    }
    const found = employeMap.get(employeId)
    return found ? `${found.prenom} ${found.nom}` : `Employé #${employeId}`
  }

  const refreshFrais = async (id?: number) => {
    await queryClient.invalidateQueries({ queryKey: ['frais'] })
    if (id !== undefined) {
      await queryClient.invalidateQueries({ queryKey: ['frais', id] })
    }
  }

  const createMutation = useMutation({
    mutationFn: (values: CreateNoteValues) =>
      fraisService.create({ employeId: user!.employeId, titre: values.titre }),
    onSuccess: async (res) => {
      toast.success('Note de frais créée en brouillon')
      setCreateOpen(false)
      resetCreate()
      setSelectedId(res.note.id)
      await refreshFrais(res.note.id)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const addLineMutation = useMutation({
    mutationFn: ({ id, data }: { id: number; data: AddLineValues }) =>
      fraisService.addLine(id, {
        dateDepense: data.dateDepense,
        categorie: data.categorie,
        description: data.description,
        montant: data.montant,
        codeProjet: data.codeProjet?.trim() || null,
        justificatif: data.justificatif?.trim() || null,
      }),
    onSuccess: async (_, vars) => {
      toast.success('Ligne de dépense ajoutée')
      resetLine({
        dateDepense: toInputDate(),
        categorie: 'TRANSPORT',
        description: '',
        montant: 0,
        codeProjet: '',
        justificatif: '',
      })
      await refreshFrais(vars.id)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const removeLineMutation = useMutation({
    mutationFn: ({ id, ligneId }: { id: number; ligneId: number }) =>
      fraisService.removeLine(id, ligneId),
    onSuccess: async (_, vars) => {
      toast.success('Ligne supprimée')
      await refreshFrais(vars.id)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const submitMutation = useMutation({
    mutationFn: (id: number) => fraisService.submit(id),
    onSuccess: async (res) => {
      toast.success('Note de frais soumise pour approbation')
      await refreshFrais(res.note.id)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const cancelMutation = useMutation({
    mutationFn: (id: number) => fraisService.cancel(id),
    onSuccess: async (res) => {
      toast.success('Note de frais annulée')
      setConfirmCancelNote(null)
      await refreshFrais(res.note.id)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const decisionMutation = useMutation({
    mutationFn: async () => {
      if (!decisionState || !user) return
      const { note, action } = decisionState
      if (action === 'approuver') {
        return fraisService.approve(note.id, user.employeId, decisionComment.trim() || undefined)
      }
      if (action === 'valider') {
        return fraisService.validateAccounting(
          note.id,
          user.employeId,
          decisionComment.trim() || undefined
        )
      }
      return fraisService.refuse(note.id, user.employeId, decisionComment.trim())
    },
    onSuccess: async (res) => {
      if (!decisionState) return
      const labels: Record<DecisionAction, string> = {
        approuver: 'Note de frais approuvée',
        refuser: 'Note de frais refusée',
        valider: 'Note de frais validée et comptabilisée',
      }
      toast.success(labels[decisionState.action])
      const targetId = res?.note.id ?? decisionState.note.id
      setDecisionState(null)
      setDecisionComment('')
      await refreshFrais(targetId)
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const {
    register: registerCreate,
    handleSubmit: handleCreateSubmit,
    reset: resetCreate,
    formState: { errors: createErrors },
  } = useForm<CreateNoteValues>({
    resolver: zodResolver(createNoteSchema),
    defaultValues: { titre: '' },
  })

  const {
    register: registerLine,
    handleSubmit: handleLineSubmit,
    watch: watchLine,
    reset: resetLine,
    formState: { errors: lineErrors },
  } = useForm<AddLineValues>({
    resolver: zodResolver(addLineSchema) as never,
    defaultValues: {
      dateDepense: toInputDate(),
      categorie: 'TRANSPORT',
      description: '',
      montant: 0,
      codeProjet: '',
      justificatif: '',
    },
  })

  const watchedCategorie = watchLine('categorie')
  const watchedMontant = watchLine('montant')
  const activePlafond = CATEGORIE_FRAIS_META[watchedCategorie as CategorieFrais]?.plafond
  const exceedsPlafond =
    activePlafond !== null &&
    activePlafond !== undefined &&
    Number(watchedMontant) > activePlafond

  const counts = useMemo(() => {
    const map: Record<string, number> = { TOUS: notes.length }
    for (const st of Object.keys(STATUT_FRAIS_META)) map[st] = 0
    for (const n of notes) map[n.statut] = (map[n.statut] ?? 0) + 1
    return map
  }, [notes])

  const kpis = useMemo(() => {
    const totalEngage = notes
      .filter((n) => n.statut !== 'REFUSEE' && n.statut !== 'ANNULEE')
      .reduce((acc, n) => acc + n.montantTotal, 0)
    const aValider = notes.filter((n) => n.statut === 'SOUMISE' || n.statut === 'APPROUVEE').length
    const montantRembourse = notes
      .filter((n) => n.statut === 'REMBOURSEE')
      .reduce((acc, n) => acc + n.montantTotal, 0)
    return { totalEngage, aValider, montantRembourse }
  }, [notes])

  const filteredNotes = useMemo(() => {
    const q = search.trim().toLowerCase()
    return notes.filter((n) => {
      if (tabStatut !== 'TOUS' && n.statut !== tabStatut) return false
      if (!q) return true
      const empName = getEmployeLabel(n.employeId).toLowerCase()
      return (
        n.titre.toLowerCase().includes(q) ||
        empName.includes(q) ||
        (n.referenceComptable ?? '').toLowerCase().includes(q) ||
        String(n.id).includes(q)
      )
    })
  }, [notes, tabStatut, search, employeMap, user])

  const detailNote = selectedDetail?.note ?? null
  const detailLignes = selectedDetail?.lignes ?? []
  const isOwner = detailNote !== null && user !== null && detailNote.employeId === user.employeId

  return (
    <div className="space-y-6">
      <PageHeader
        title="Notes de frais"
        description="Saisie des dépenses, contrôle des plafonds et circuit de validation manager & comptabilité."
        actions={
          <Button onClick={() => setCreateOpen(true)} disabled={!user}>
            <Plus className="h-4 w-4" />
            Nouvelle note de frais
          </Button>
        }
      />

      {error && <ErrorAlert message={getErrorMessage(error)} />}

      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <StatCard
          label="Total des notes"
          value={notes.length}
          hint="Toutes périodes confondues"
          icon={<Receipt className="h-5 w-5" />}
          tone="indigo"
        />
        <StatCard
          label="Montant engagé"
          value={formatCurrency(kpis.totalEngage)}
          hint="Hors notes refusées ou annulées"
          icon={<FileText className="h-5 w-5" />}
          tone="violet"
        />
        <StatCard
          label="En attente de décision"
          value={kpis.aValider}
          hint={`${counts.SOUMISE ?? 0} manager · ${counts.APPROUVEE ?? 0} compta`}
          icon={<Send className="h-5 w-5" />}
          tone="amber"
        />
        <StatCard
          label="Montant remboursé"
          value={formatCurrency(kpis.montantRembourse)}
          hint={`${counts.REMBOURSEE ?? 0} note(s) remboursée(s)`}
          icon={<CreditCard className="h-5 w-5" />}
          tone="emerald"
        />
      </div>

      <div className="flex flex-col gap-3 lg:flex-row lg:items-center lg:justify-between">
        <Tabs
          value={tabStatut}
          onChange={setTabStatut}
          tabs={[
            { value: 'TOUS', label: 'Toutes', count: counts.TOUS },
            { value: 'BROUILLON', label: 'Brouillons', count: counts.BROUILLON },
            { value: 'SOUMISE', label: 'Soumises', count: counts.SOUMISE },
            { value: 'APPROUVEE', label: 'Approuvées', count: counts.APPROUVEE },
            { value: 'VALIDEE', label: 'Validées', count: counts.VALIDEE },
            { value: 'REMBOURSEE', label: 'Remboursées', count: counts.REMBOURSEE },
            { value: 'REFUSEE', label: 'Refusées', count: counts.REFUSEE },
          ]}
        />
        <SearchInput
          value={search}
          onChange={setSearch}
          placeholder="Rechercher par titre, employé, réf. comptable…"
          className="w-full lg:w-72"
        />
      </div>

      {isLoading ? (
        <Card className="p-8 text-center text-sm text-slate-500">
          Chargement des notes de frais…
        </Card>
      ) : filteredNotes.length === 0 ? (
        <EmptyState
          icon={<Receipt className="h-6 w-6" />}
          title="Aucune note de frais"
          description="Créez une note de frais pour commencer à enregistrer vos justificatifs de dépenses."
          action={
            <Button onClick={() => setCreateOpen(true)} disabled={!user}>
              <Plus className="h-4 w-4" />
              Nouvelle note de frais
            </Button>
          }
        />
      ) : (
        <TableWrapper>
          <thead>
            <tr>
              <Th>Note de frais</Th>
              <Th>Collaborateur</Th>
              <Th>Date création</Th>
              <Th>Montant</Th>
              <Th>Statut</Th>
              <Th>Suivi comptable</Th>
              <Th className="text-right">Actions</Th>
            </tr>
          </thead>
          <tbody>
            {filteredNotes.map((note) => {
              const rowIsOwner = user?.employeId === note.employeId
              return (
                <tr
                  key={note.id}
                  onClick={() => setSelectedId(note.id)}
                  className="cursor-pointer transition-colors hover:bg-slate-50/70"
                >
                  <Td>
                    <div className="font-medium text-slate-900">{note.titre}</div>
                    <div className="text-xs text-slate-400">Note #{note.id}</div>
                  </Td>
                  <Td>
                    <span className="text-sm font-medium text-slate-700">
                      {getEmployeLabel(note.employeId)}
                    </span>
                  </Td>
                  <Td className="text-slate-500 whitespace-nowrap">
                    {formatDate(note.dateCreation)}
                  </Td>
                  <Td className="font-semibold text-slate-900 tabular-nums whitespace-nowrap">
                    {formatCurrency(note.montantTotal)}
                  </Td>
                  <Td>
                    <StatusBadge meta={STATUT_FRAIS_META[note.statut]} />
                  </Td>
                  <Td>
                    {note.referenceComptable ? (
                      <div className="space-y-0.5">
                        <div className="font-mono text-xs text-indigo-700">
                          {note.referenceComptable}
                        </div>
                        {note.bulletinPaieId && (
                          <div className="text-[11px] text-slate-400">
                            Bulletin #{note.bulletinPaieId}
                          </div>
                        )}
                      </div>
                    ) : (
                      <span className="text-xs text-slate-400">—</span>
                    )}
                  </Td>
                  <Td className="text-right">
                    <div
                      className="inline-flex items-center gap-1.5"
                      onClick={(e) => e.stopPropagation()}
                    >
                      {rowIsOwner && note.statut === 'BROUILLON' && (
                        <Button
                          size="xs"
                          variant="secondary"
                          loading={submitMutation.isPending}
                          onClick={() => submitMutation.mutate(note.id)}
                        >
                          <Send className="h-3.5 w-3.5" />
                          Soumettre
                        </Button>
                      )}
                      {canManagerApprove && !rowIsOwner && note.statut === 'SOUMISE' && (
                        <>
                          <Button
                            size="xs"
                            variant="success"
                            onClick={() => {
                              setDecisionComment('')
                              setDecisionState({ note, action: 'approuver' })
                            }}
                          >
                            <CheckCircle2 className="h-3.5 w-3.5" />
                            Approuver
                          </Button>
                          <Button
                            size="xs"
                            variant="danger"
                            onClick={() => {
                              setDecisionComment('')
                              setDecisionState({ note, action: 'refuser' })
                            }}
                          >
                            <XCircle className="h-3.5 w-3.5" />
                          </Button>
                        </>
                      )}
                      {canComptaValidate && !rowIsOwner && note.statut === 'APPROUVEE' && (
                        <>
                          <Button
                            size="xs"
                            variant="primary"
                            onClick={() => {
                              setDecisionComment('')
                              setDecisionState({ note, action: 'valider' })
                            }}
                          >
                            <BadgeCheck className="h-3.5 w-3.5" />
                            Valider compta
                          </Button>
                          <Button
                            size="xs"
                            variant="danger"
                            onClick={() => {
                              setDecisionComment('')
                              setDecisionState({ note, action: 'refuser' })
                            }}
                          >
                            <XCircle className="h-3.5 w-3.5" />
                          </Button>
                        </>
                      )}
                      <Button size="xs" variant="outline" onClick={() => setSelectedId(note.id)}>
                        Détails
                      </Button>
                    </div>
                  </Td>
                </tr>
              )
            })}
          </tbody>
        </TableWrapper>
      )}

      {/* Side Sheet détail + lignes */}
      <Sheet
        open={selectedId !== null}
        onClose={() => setSelectedId(null)}
        title={detailNote ? `${detailNote.titre} (#${detailNote.id})` : 'Détail note de frais'}
        description={
          detailNote
            ? `Collaborateur : ${getEmployeLabel(detailNote.employeId)} · Créée le ${formatDate(detailNote.dateCreation)}`
            : undefined
        }
        size="xl"
        footer={
          detailNote && (
            <>
              {isOwner && (detailNote.statut === 'BROUILLON' || detailNote.statut === 'SOUMISE') && (
                <Button
                  variant="outline"
                  onClick={() => setConfirmCancelNote(detailNote)}
                >
                  <Ban className="h-4 w-4" />
                  Annuler la note
                </Button>
              )}
              {isOwner && detailNote.statut === 'BROUILLON' && (
                <Button
                  variant="primary"
                  loading={submitMutation.isPending}
                  disabled={detailLignes.length === 0}
                  onClick={() => submitMutation.mutate(detailNote.id)}
                >
                  <Send className="h-4 w-4" />
                  Soumettre pour validation
                </Button>
              )}
              {canManagerApprove && !isOwner && detailNote.statut === 'SOUMISE' && (
                <>
                  <Button
                    variant="danger"
                    onClick={() => {
                      setDecisionComment('')
                      setDecisionState({ note: detailNote, action: 'refuser' })
                    }}
                  >
                    <XCircle className="h-4 w-4" />
                    Refuser
                  </Button>
                  <Button
                    variant="success"
                    onClick={() => {
                      setDecisionComment('')
                      setDecisionState({ note: detailNote, action: 'approuver' })
                    }}
                  >
                    <CheckCircle2 className="h-4 w-4" />
                    Approuver
                  </Button>
                </>
              )}
              {canComptaValidate && !isOwner && detailNote.statut === 'APPROUVEE' && (
                <>
                  <Button
                    variant="danger"
                    onClick={() => {
                      setDecisionComment('')
                      setDecisionState({ note: detailNote, action: 'refuser' })
                    }}
                  >
                    <XCircle className="h-4 w-4" />
                    Refuser
                  </Button>
                  <Button
                    variant="primary"
                    onClick={() => {
                      setDecisionComment('')
                      setDecisionState({ note: detailNote, action: 'valider' })
                    }}
                  >
                    <BadgeCheck className="h-4 w-4" />
                    Valider en comptabilité
                  </Button>
                </>
              )}
            </>
          )
        }
      >
        {detailLoading || !detailNote ? (
          <div className="py-12 text-center text-sm text-slate-500">Chargement des détails…</div>
        ) : (
          <div className="space-y-6">
            {/* Stepper / Statut */}
            <div className="rounded-xl border border-slate-200/80 bg-slate-50/70 p-4">
              <div className="flex flex-wrap items-center justify-between gap-3">
                <div className="flex items-center gap-2.5">
                  <StatusBadge meta={STATUT_FRAIS_META[detailNote.statut]} />
                  <span className="text-lg font-bold text-slate-900 tabular-nums">
                    {formatCurrency(detailNote.montantTotal)}
                  </span>
                </div>
                {detailNote.referenceComptable && (
                  <Badge tone="indigo">Réf. {detailNote.referenceComptable}</Badge>
                )}
              </div>

              {detailNote.statut !== 'REFUSEE' && detailNote.statut !== 'ANNULEE' && (
                <div className="mt-4 grid grid-cols-5 gap-2">
                  {STEPS_ORDER.map((step, idx) => {
                    const currentIdx = STEPS_ORDER.indexOf(detailNote.statut)
                    const done = idx <= currentIdx
                    return (
                      <div key={step} className="flex flex-col gap-1">
                        <div
                          className={`h-1.5 rounded-full transition-colors ${
                            done ? 'bg-indigo-600' : 'bg-slate-200'
                          }`}
                        />
                        <span
                          className={`text-[10px] font-medium truncate ${
                            done ? 'text-indigo-700' : 'text-slate-400'
                          }`}
                        >
                          {STATUT_FRAIS_META[step].label}
                        </span>
                      </div>
                    )
                  })}
                </div>
              )}

              {detailNote.commentaireDecision && (
                <div className="mt-3 rounded-lg border border-slate-200 bg-white px-3 py-2 text-xs text-slate-600">
                  <span className="font-semibold text-slate-800">Commentaire décision :</span>{' '}
                  {detailNote.commentaireDecision}
                </div>
              )}
            </div>

            {/* Dates & suivi */}
            <div className="grid grid-cols-2 gap-3 sm:grid-cols-4">
              <div className="rounded-xl border border-slate-200/80 p-3">
                <div className="text-[11px] text-slate-400">Soumission</div>
                <div className="mt-0.5 text-xs font-semibold text-slate-800">
                  {formatDate(detailNote.dateSoumission)}
                </div>
              </div>
              <div className="rounded-xl border border-slate-200/80 p-3">
                <div className="text-[11px] text-slate-400">Décision manager</div>
                <div className="mt-0.5 text-xs font-semibold text-slate-800">
                  {formatDate(detailNote.dateDecision)}
                </div>
              </div>
              <div className="rounded-xl border border-slate-200/80 p-3">
                <div className="text-[11px] text-slate-400">Validation compta</div>
                <div className="mt-0.5 text-xs font-semibold text-slate-800">
                  {formatDate(detailNote.dateValidation)}
                </div>
              </div>
              <div className="rounded-xl border border-slate-200/80 p-3">
                <div className="text-[11px] text-slate-400">Remboursement</div>
                <div className="mt-0.5 text-xs font-semibold text-slate-800">
                  {detailNote.dateRemboursement
                    ? `${formatDate(detailNote.dateRemboursement)}${
                        detailNote.bulletinPaieId ? ` (Bull. #${detailNote.bulletinPaieId})` : ''
                      }`
                    : 'En attente paie'}
                </div>
              </div>
            </div>

            {/* Lignes de dépense */}
            <div>
              <div className="mb-3 flex items-center justify-between">
                <h3 className="text-sm font-semibold text-slate-900">
                  Lignes de dépense ({detailLignes.length})
                </h3>
                <span className="text-xs text-slate-500">
                  Plafonds : Hébergement 250 TND · Restauration 80 TND
                </span>
              </div>

              {detailLignes.length === 0 ? (
                <div className="rounded-xl border border-dashed border-slate-200 bg-slate-50/60 p-6 text-center text-xs text-slate-500">
                  Aucune ligne enregistrée. Ajoutez au moins une dépense avant de soumettre cette note.
                </div>
              ) : (
                <div className="space-y-2">
                  {detailLignes.map((ligne) => {
                    const catMeta = CATEGORIE_FRAIS_META[ligne.categorie]
                    return (
                      <div
                        key={ligne.id}
                        className="flex items-start justify-between gap-3 rounded-xl border border-slate-200/80 bg-white p-3.5"
                      >
                        <div className="min-w-0 space-y-1">
                          <div className="flex flex-wrap items-center gap-2">
                            <Badge tone="indigo">{catMeta.label}</Badge>
                            <span className="text-xs text-slate-500 inline-flex items-center gap-1">
                              <Calendar className="h-3 w-3" />
                              {formatDate(ligne.dateDepense)}
                            </span>
                            {ligne.codeProjet && (
                              <Badge tone="violet">
                                <FolderKanban className="h-3 w-3" />
                                {ligne.codeProjet}
                              </Badge>
                            )}
                          </div>
                          <p className="text-sm font-medium text-slate-900">{ligne.description}</p>
                          {ligne.justificatif && (
                            <p className="text-xs text-slate-400">
                              Justificatif : <span className="font-mono">{ligne.justificatif}</span>
                            </p>
                          )}
                        </div>
                        <div className="flex items-center gap-2 shrink-0">
                          <span className="text-sm font-bold text-slate-900 tabular-nums">
                            {formatCurrency(ligne.montant)}
                          </span>
                          {isOwner && detailNote.statut === 'BROUILLON' && (
                            <Button
                              size="xs"
                              variant="ghost"
                              loading={removeLineMutation.isPending}
                              onClick={() =>
                                removeLineMutation.mutate({ id: detailNote.id, ligneId: ligne.id })
                              }
                            >
                              <Trash2 className="h-3.5 w-3.5 text-rose-500" />
                            </Button>
                          )}
                        </div>
                      </div>
                    )
                  })}
                </div>
              )}
            </div>

            {/* Formulaire ajout ligne (uniquement propriétaire & BROUILLON) */}
            {isOwner && detailNote.statut === 'BROUILLON' && (
              <Card className="border-indigo-100 bg-indigo-50/30">
                <CardHeader className="pb-2">
                  <CardTitle className="text-sm">Ajouter une ligne de dépense</CardTitle>
                </CardHeader>
                <CardContent>
                  <form
                    onSubmit={handleLineSubmit((data) =>
                      addLineMutation.mutate({ id: detailNote.id, data })
                    )}
                    className="space-y-3"
                  >
                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
                      <Field label="Date dépense" required error={lineErrors.dateDepense?.message}>
                        <Input type="date" {...registerLine('dateDepense')} />
                      </Field>
                      <Field label="Catégorie" required error={lineErrors.categorie?.message}>
                        <Select {...registerLine('categorie')}>
                          {(Object.keys(CATEGORIE_FRAIS_META) as CategorieFrais[]).map((cat) => (
                            <option key={cat} value={cat}>
                              {CATEGORIE_FRAIS_META[cat].label}
                              {CATEGORIE_FRAIS_META[cat].plafond
                                ? ` (plaf. ${CATEGORIE_FRAIS_META[cat].plafond} TND)`
                                : ''}
                            </option>
                          ))}
                        </Select>
                      </Field>
                      <Field label="Montant (TND)" required error={lineErrors.montant?.message}>
                        <Input
                          type="number"
                          step="0.001"
                          min="0"
                          placeholder="0.000"
                          {...registerLine('montant')}
                        />
                      </Field>
                    </div>

                    {exceedsPlafond && (
                      <div className="flex items-center gap-2 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
                        <AlertTriangle className="h-4 w-4 shrink-0 text-amber-600" />
                        <span>
                          Attention : le montant saisi dépasse le plafond autorisé (
                          {activePlafond} TND). Le backend refusera cette dépense.
                        </span>
                      </div>
                    )}

                    <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
                      <Field label="Description" required error={lineErrors.description?.message}>
                        <Input
                          placeholder="Ex. Déjeuner client Tunis"
                          {...registerLine('description')}
                        />
                      </Field>
                      <Field label="Projet imputé (optionnel)">
                        <Select {...registerLine('codeProjet')}>
                          <option value="">— Aucun projet —</option>
                          {projets.map((p) => (
                            <option key={p.code} value={p.code} disabled={!p.actif}>
                              {p.code} — {p.nom} {!p.actif ? '(clôturé)' : ''}
                            </option>
                          ))}
                        </Select>
                      </Field>
                    </div>

                    <Field
                      label="Référence justificatif (optionnel)"
                      hint="Nom ou référence de facture / reçu numérisé"
                    >
                      <Input
                        placeholder="Ex. recu_hotel_2026_05.pdf"
                        {...registerLine('justificatif')}
                      />
                    </Field>

                    <div className="flex justify-end">
                      <Button type="submit" loading={addLineMutation.isPending} size="sm">
                        <Plus className="h-4 w-4" />
                        Ajouter la dépense
                      </Button>
                    </div>
                  </form>
                </CardContent>
              </Card>
            )}
          </div>
        )}
      </Sheet>

      {/* Dialog Création note */}
      <Dialog
        open={createOpen}
        onClose={() => setCreateOpen(false)}
        title="Nouvelle note de frais"
        description="Créez un brouillon pour regrouper vos justificatifs de dépenses."
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setCreateOpen(false)}>
              Annuler
            </Button>
            <Button
              type="submit"
              form="create-note-form"
              loading={createMutation.isPending}
            >
              Créer le brouillon
            </Button>
          </>
        }
      >
        <form
          id="create-note-form"
          onSubmit={handleCreateSubmit((v) => createMutation.mutate(v))}
          className="space-y-4"
        >
          <Field label="Titre de la note" required error={createErrors.titre?.message}>
            <Input
              placeholder="Ex. Déplacement client Sfax — Mai 2026"
              {...registerCreate('titre')}
            />
          </Field>
        </form>
      </Dialog>

      {/* Dialog Décision (approuver / refuser / valider compta) */}
      <Dialog
        open={decisionState !== null}
        onClose={() => setDecisionState(null)}
        title={
          decisionState?.action === 'approuver'
            ? 'Approuver la note de frais'
            : decisionState?.action === 'valider'
              ? 'Valider en comptabilité'
              : 'Refuser la note de frais'
        }
        description={
          decisionState
            ? `${decisionState.note.titre} · ${formatCurrency(decisionState.note.montantTotal)}`
            : undefined
        }
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setDecisionState(null)}>
              Annuler
            </Button>
            <Button
              variant={
                decisionState?.action === 'refuser'
                  ? 'danger'
                  : decisionState?.action === 'approuver'
                    ? 'success'
                    : 'primary'
              }
              loading={decisionMutation.isPending}
              disabled={decisionState?.action === 'refuser' && !decisionComment.trim()}
              onClick={() => decisionMutation.mutate()}
            >
              Confirmer
            </Button>
          </>
        }
      >
        <div className="space-y-3">
          <Field
            label={
              decisionState?.action === 'refuser'
                ? 'Motif du refus'
                : 'Commentaire (optionnel)'
            }
            required={decisionState?.action === 'refuser'}
          >
            <Input
              value={decisionComment}
              onChange={(e) => setDecisionComment(e.target.value)}
              placeholder={
                decisionState?.action === 'refuser'
                  ? 'Précisez la raison du refus…'
                  : 'Commentaire pour le suivi…'
              }
            />
          </Field>
        </div>
      </Dialog>

      {/* Confirm Annulation */}
      <ConfirmDialog
        open={confirmCancelNote !== null}
        onClose={() => setConfirmCancelNote(null)}
        onConfirm={() => confirmCancelNote && cancelMutation.mutate(confirmCancelNote.id)}
        title="Annuler cette note de frais ?"
        message={`La note "${confirmCancelNote?.titre ?? ''}" passera au statut Annulée et ne pourra plus être soumise.`}
        confirmLabel="Oui, annuler"
        loading={cancelMutation.isPending}
      />
    </div>
  )
}
