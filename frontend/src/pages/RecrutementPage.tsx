import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Briefcase,
  CalendarClock,
  Check,
  CheckCircle2,
  Edit3,
  ExternalLink,
  Plus,
  Send,
  Sparkles,
  UserPlus,
  Users,
  X,
} from 'lucide-react'
import { toast } from 'sonner'
import { useAuth } from '@/contexts/AuthContext'
import { employeService, recrutementService } from '@/services/apiServices'
import {
  DEPARTEMENTS_SUGGESTIONS,
  ROLE_META,
  STATUT_CANDIDATURE_META,
  STATUT_ENTRETIEN_META,
  STATUT_OFFRE_META,
  TYPE_CONTRAT_LABEL,
  TYPE_ENTRETIEN_LABEL,
} from '@/lib/labels'
import { formatDate, formatDateTime, toInputDate } from '@/lib/format'
import { getErrorMessage } from '@/lib/utils'
import type {
  CandidatResponse,
  CandidatureResponse,
  EmbaucheResponse,
  OffreEmploiResponse,
  RoleEmploye,
  StatutCandidature,
  StatutOffre,
  TypeContrat,
  TypeEntretien,
} from '@/types/api'
import {
  Avatar,
  Badge,
  Button,
  Card,
  Field,
  Input,
  Select,
  Skeleton,
  Textarea,
} from '@/components/ui/primitives'
import { Dialog, Sheet, Tabs } from '@/components/ui/overlays'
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

type RecrutementTab = 'offres' | 'candidats' | 'candidatures'

const TRANSITIONS_CANDIDATURE: Partial<Record<StatutCandidature, StatutCandidature[]>> = {
  RECUE: ['PRESELECTIONNEE', 'REFUSEE', 'RETIREE'],
  PRESELECTIONNEE: ['ENTRETIEN', 'OFFRE_ENVOYEE', 'REFUSEE', 'RETIREE'],
  ENTRETIEN: ['OFFRE_ENVOYEE', 'REFUSEE', 'RETIREE'],
  OFFRE_ENVOYEE: ['OFFRE_ACCEPTEE', 'OFFRE_REFUSEE', 'RETIREE'],
  OFFRE_ACCEPTEE: ['CONTRAT_SIGNE', 'RETIREE'],
}

const offreSchema = z.object({
  titre: z.string().trim().min(1, 'Titre requis').max(150),
  description: z.string().trim().min(1, 'Description requise').max(2000),
  poste: z.string().trim().min(1, 'Poste requis').max(100),
  departement: z.string().trim().min(1, 'Département requis').max(100),
  typeContrat: z.enum(['CDI', 'CDD', 'STAGE', 'FREELANCE']),
  lieu: z.string().max(150).optional().or(z.literal('')),
  salaireMin: z.string().optional().or(z.literal('')),
  salaireMax: z.string().optional().or(z.literal('')),
  nombrePostes: z.coerce.number().min(1, 'Min. 1 poste'),
  responsableId: z.string().optional().or(z.literal('')),
  dateCloture: z.string().optional().or(z.literal('')),
})

const candidatSchema = z.object({
  prenom: z.string().trim().min(1, 'Prénom requis').max(100),
  nom: z.string().trim().min(1, 'Nom requis').max(100),
  email: z.string().trim().email('Email invalide').max(150),
  telephone: z.string().max(30).optional().or(z.literal('')),
  cvUrl: z.string().max(500).optional().or(z.literal('')),
  linkedinUrl: z.string().max(300).optional().or(z.literal('')),
  competences: z.string().max(1000).optional().or(z.literal('')),
})

export function RecrutementPage() {
  const { hasRole } = useAuth()
  const queryClient = useQueryClient()
  const canSeePipeline = hasRole('RH', 'MANAGER', 'DIRECTION')
  const canManageOffers = hasRole('MANAGER', 'RH', 'DIRECTION')
  const isDirection = hasRole('DIRECTION')
  const isRh = hasRole('RH')

  const [tab, setTab] = useState<RecrutementTab>('offres')
  const [search, setSearch] = useState('')
  const [filterOffreStatut, setFilterOffreStatut] = useState<StatutOffre | ''>('')
  const [selectedOffre, setSelectedOffre] = useState<OffreEmploiResponse | null>(null)
  const [pipelineOffreId, setPipelineOffreId] = useState<number | ''>('')
  const [filterCandStatut, setFilterCandStatut] = useState<StatutCandidature | ''>('')

  // Modals
  const [offreModalOpen, setOffreModalOpen] = useState(false)
  const [editingOffre, setEditingOffre] = useState<OffreEmploiResponse | null>(null)
  const [decisionOffre, setDecisionOffre] = useState<{
    offre: OffreEmploiResponse
    action: 'APPROUVER' | 'REJETER'
  } | null>(null)
  const [decisionComment, setDecisionComment] = useState('')

  const [candidatModalOpen, setCandidatModalOpen] = useState(false)
  const [applyModalOpen, setApplyModalOpen] = useState(false)
  const [applyCandidatId, setApplyCandidatId] = useState('')
  const [applyLettre, setApplyLettre] = useState('')

  const [selectedCandidature, setSelectedCandidature] = useState<CandidatureResponse | null>(null)
  const [entretienForm, setEntretienForm] = useState<{
    dateHeure: string
    typeEntretien: TypeEntretien
    evaluateurId: string
    lieuOuLien: string
  }>({
    dateHeure: `${toInputDate()}T10:00`,
    typeEntretien: 'TECHNIQUE',
    evaluateurId: '',
    lieuOuLien: '',
  })
  const [evalTargetId, setEvalTargetId] = useState<number | null>(null)
  const [evalNote, setEvalNote] = useState('15')
  const [evalCR, setEvalCR] = useState('')

  const [hireTarget, setHireTarget] = useState<CandidatureResponse | null>(null)
  const [hireForm, setHireForm] = useState({
    dateEmbauche: toInputDate(),
    emailProfessionnel: '',
    managerId: '',
    role: 'EMPLOYE' as RoleEmploye,
    demarrerIntegration: true,
    tuteurIntegrationId: '',
    dureeIntegrationJours: '30',
  })
  const [hireResult, setHireResult] = useState<EmbaucheResponse | null>(null)

  const offresQuery = useQuery({
    queryKey: ['recrutement', 'offres', filterOffreStatut],
    queryFn: () =>
      recrutementService.listOffres({
        statut: filterOffreStatut || undefined,
      }),
  })

  const candidatsQuery = useQuery({
    queryKey: ['recrutement', 'candidats'],
    queryFn: recrutementService.listCandidats,
    enabled: canSeePipeline,
  })

  const employesQuery = useQuery({
    queryKey: ['employes', 'all'],
    queryFn: () => employeService.list(),
    enabled: canSeePipeline,
  })

  const activePipelineOffreId =
    pipelineOffreId || offresQuery.data?.find((o) => o.statut === 'PUBLIEE')?.id || offresQuery.data?.[0]?.id || ''

  const candidaturesQuery = useQuery({
    queryKey: ['recrutement', 'candidatures', activePipelineOffreId, filterCandStatut],
    queryFn: () =>
      recrutementService.listCandidaturesOffre(
        Number(activePipelineOffreId),
        filterCandStatut || undefined
      ),
    enabled: canSeePipeline && !!activePipelineOffreId,
  })

  const entretiensQuery = useQuery({
    queryKey: ['recrutement', 'entretiens', selectedCandidature?.id],
    queryFn: () => recrutementService.listEntretiens(selectedCandidature!.id),
    enabled: !!selectedCandidature,
  })

  const candidatMap = useMemo(() => {
    const map = new Map<number, CandidatResponse>()
    for (const c of candidatsQuery.data ?? []) map.set(c.id, c)
    return map
  }, [candidatsQuery.data])

  const offreMap = useMemo(() => {
    const map = new Map<number, OffreEmploiResponse>()
    for (const o of offresQuery.data ?? []) map.set(o.id, o)
    return map
  }, [offresQuery.data])

  const filteredOffres = useMemo(() => {
    const q = search.trim().toLowerCase()
    const list = offresQuery.data ?? []
    if (!q) return list
    return list.filter(
      (o) =>
        o.titre.toLowerCase().includes(q) ||
        o.poste.toLowerCase().includes(q) ||
        o.departement.toLowerCase().includes(q)
    )
  }, [offresQuery.data, search])

  const filteredCandidats = useMemo(() => {
    const q = search.trim().toLowerCase()
    const list = candidatsQuery.data ?? []
    if (!q) return list
    return list.filter(
      (c) =>
        `${c.prenom} ${c.nom}`.toLowerCase().includes(q) ||
        c.email.toLowerCase().includes(q) ||
        (c.competences ?? '').toLowerCase().includes(q)
    )
  }, [candidatsQuery.data, search])

  const offreHookForm = useForm({
    resolver: zodResolver(offreSchema),
  })

  const candidatHookForm = useForm({
    resolver: zodResolver(candidatSchema),
  })

  const openCreateOffre = () => {
    setEditingOffre(null)
    offreHookForm.reset({
      titre: '',
      description: '',
      poste: '',
      departement: 'Ingénierie',
      typeContrat: 'CDI',
      lieu: 'Tunis / Hybride',
      salaireMin: '',
      salaireMax: '',
      nombrePostes: 1,
      responsableId: '',
      dateCloture: '',
    })
    setOffreModalOpen(true)
  }

  const openEditOffre = (o: OffreEmploiResponse) => {
    setEditingOffre(o)
    offreHookForm.reset({
      titre: o.titre,
      description: o.description,
      poste: o.poste,
      departement: o.departement,
      typeContrat: o.typeContrat,
      lieu: o.lieu ?? '',
      salaireMin: o.salaireMin != null ? String(o.salaireMin) : '',
      salaireMax: o.salaireMax != null ? String(o.salaireMax) : '',
      nombrePostes: o.nombrePostes,
      responsableId: o.responsableId ? String(o.responsableId) : '',
      dateCloture: o.dateCloture ?? '',
    })
    setOffreModalOpen(true)
  }

  const saveOffreMutation = useMutation({
    mutationFn: (values: z.infer<typeof offreSchema>) => {
      const payload = {
        titre: values.titre,
        description: values.description,
        poste: values.poste,
        departement: values.departement,
        typeContrat: values.typeContrat as TypeContrat,
        lieu: values.lieu?.trim() || null,
        salaireMin: values.salaireMin ? Number(values.salaireMin) : null,
        salaireMax: values.salaireMax ? Number(values.salaireMax) : null,
        nombrePostes: values.nombrePostes,
        responsableId: values.responsableId ? Number(values.responsableId) : null,
        dateCloture: values.dateCloture || null,
      }
      return editingOffre
        ? recrutementService.updateOffre(editingOffre.id, payload)
        : recrutementService.createOffre(payload)
    },
    onSuccess: (saved) => {
      toast.success(editingOffre ? 'Offre mise à jour.' : 'Demande de recrutement créée.')
      setOffreModalOpen(false)
      if (selectedOffre?.id === saved.id) setSelectedOffre(saved)
      queryClient.invalidateQueries({ queryKey: ['recrutement', 'offres'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const offerActionMutation = useMutation({
    mutationFn: async ({
      id,
      type,
      commentaire,
    }: {
      id: number
      type: 'SOUMETTRE' | 'APPROUVER' | 'REJETER' | 'PUBLIER' | 'FERMER'
      commentaire?: string
    }) => {
      switch (type) {
        case 'SOUMETTRE':
          return recrutementService.submitOffre(id)
        case 'APPROUVER':
          return recrutementService.approveOffre(id, commentaire)
        case 'REJETER':
          return recrutementService.rejectOffre(id, commentaire || '')
        case 'PUBLIER':
          return recrutementService.publishOffre(id)
        case 'FERMER':
          return recrutementService.closeOffre(id)
      }
    },
    onSuccess: (updated) => {
      toast.success(`Offre passée au statut ${STATUT_OFFRE_META[updated.statut].label}`)
      setDecisionOffre(null)
      setDecisionComment('')
      if (selectedOffre?.id === updated.id) setSelectedOffre(updated)
      queryClient.invalidateQueries({ queryKey: ['recrutement', 'offres'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const saveCandidatMutation = useMutation({
    mutationFn: (values: z.infer<typeof candidatSchema>) =>
      recrutementService.createCandidat({
        prenom: values.prenom,
        nom: values.nom,
        email: values.email,
        telephone: values.telephone?.trim() || null,
        cvUrl: values.cvUrl?.trim() || null,
        linkedinUrl: values.linkedinUrl?.trim() || null,
        competences: values.competences?.trim() || null,
      }),
    onSuccess: () => {
      toast.success('Candidat ajouté au vivier.')
      setCandidatModalOpen(false)
      candidatHookForm.reset()
      queryClient.invalidateQueries({ queryKey: ['recrutement', 'candidats'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const applyMutation = useMutation({
    mutationFn: () =>
      recrutementService.apply(Number(activePipelineOffreId), {
        candidatId: Number(applyCandidatId),
        lettreMotivation: applyLettre.trim() || null,
      }),
    onSuccess: () => {
      toast.success('Candidature enregistrée.')
      setApplyModalOpen(false)
      setApplyCandidatId('')
      setApplyLettre('')
      queryClient.invalidateQueries({ queryKey: ['recrutement', 'candidatures'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const candidatureStatusMutation = useMutation({
    mutationFn: ({ id, statut }: { id: number; statut: StatutCandidature }) =>
      recrutementService.changeCandidatureStatus(id, statut),
    onSuccess: (updated) => {
      toast.success(`Statut : ${STATUT_CANDIDATURE_META[updated.statut].label}`)
      if (selectedCandidature?.id === updated.id) setSelectedCandidature(updated)
      queryClient.invalidateQueries({ queryKey: ['recrutement', 'candidatures'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const scheduleEntretienMutation = useMutation({
    mutationFn: () =>
      recrutementService.scheduleEntretien(selectedCandidature!.id, {
        dateHeure: entretienForm.dateHeure,
        typeEntretien: entretienForm.typeEntretien,
        evaluateurId: entretienForm.evaluateurId ? Number(entretienForm.evaluateurId) : null,
        lieuOuLien: entretienForm.lieuOuLien.trim() || null,
      }),
    onSuccess: () => {
      toast.success('Entretien planifié.')
      queryClient.invalidateQueries({ queryKey: ['recrutement', 'entretiens', selectedCandidature?.id] })
      queryClient.invalidateQueries({ queryKey: ['recrutement', 'candidatures'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const evaluateEntretienMutation = useMutation({
    mutationFn: (id: number) =>
      recrutementService.evaluateEntretien(id, {
        note: evalNote ? Number(evalNote) : null,
        compteRendu: evalCR.trim() || null,
      }),
    onSuccess: () => {
      toast.success('Évaluation enregistrée.')
      setEvalTargetId(null)
      setEvalCR('')
      queryClient.invalidateQueries({ queryKey: ['recrutement', 'entretiens', selectedCandidature?.id] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const hireMutation = useMutation({
    mutationFn: () =>
      recrutementService.hire(hireTarget!.id, {
        dateEmbauche: hireForm.dateEmbauche,
        emailProfessionnel: hireForm.emailProfessionnel.trim() || null,
        managerId: hireForm.managerId ? Number(hireForm.managerId) : null,
        role: hireForm.role,
        demarrerIntegration: hireForm.demarrerIntegration,
        tuteurIntegrationId: hireForm.tuteurIntegrationId
          ? Number(hireForm.tuteurIntegrationId)
          : null,
        dureeIntegrationJours: hireForm.dureeIntegrationJours
          ? Number(hireForm.dureeIntegrationJours)
          : 30,
      }),
    onSuccess: (res) => {
      toast.success('Embauche finalisée : Employé, Dossier et Intégration créés !')
      setHireTarget(null)
      setHireResult(res)
      queryClient.invalidateQueries({ queryKey: ['recrutement'] })
      queryClient.invalidateQueries({ queryKey: ['employes'] })
      queryClient.invalidateQueries({ queryKey: ['dossiers'] })
      queryClient.invalidateQueries({ queryKey: ['integrations'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  return (
    <div className="space-y-6">
      <PageHeader
        title="Recrutement"
        description="Workflow complet : demande manager, approbation Direction, publication RH, entretiens et embauche."
        actions={
          <div className="flex flex-wrap gap-2">
            {isRh && (
              <Button variant="outline" onClick={() => setCandidatModalOpen(true)}>
                <UserPlus className="h-4 w-4" />
                Nouveau candidat
              </Button>
            )}
            {canManageOffers && (
              <Button onClick={openCreateOffre}>
                <Plus className="h-4 w-4" />
                Nouvelle offre
              </Button>
            )}
          </div>
        }
      />

      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <Tabs
          value={tab}
          onChange={setTab}
          tabs={[
            {
              value: 'offres',
              label: "Offres d'emploi",
              count: offresQuery.data?.length,
              icon: <Briefcase className="h-3.5 w-3.5" />,
            },
            ...(canSeePipeline
              ? [
                  {
                    value: 'candidatures' as const,
                    label: 'Candidatures & Pipeline',
                    count: candidaturesQuery.data?.length,
                    icon: <Sparkles className="h-3.5 w-3.5" />,
                  },
                  {
                    value: 'candidats' as const,
                    label: 'Vivier candidats',
                    count: candidatsQuery.data?.length,
                    icon: <Users className="h-3.5 w-3.5" />,
                  },
                ]
              : []),
          ]}
        />

        {tab !== 'candidatures' && (
          <SearchInput
            value={search}
            onChange={setSearch}
            placeholder={tab === 'offres' ? 'Rechercher une offre…' : 'Rechercher un candidat…'}
            className="sm:w-72"
          />
        )}
      </div>

      {/* TAB 1 : OFFRES */}
      {tab === 'offres' && (
        <div className="space-y-4">
          <div className="flex flex-wrap items-center gap-2.5">
            <Select
              value={filterOffreStatut}
              onChange={(e) => setFilterOffreStatut(e.target.value as StatutOffre | '')}
              className="w-48"
            >
              <option value="">Tous les statuts</option>
              {(Object.keys(STATUT_OFFRE_META) as StatutOffre[]).map((s) => (
                <option key={s} value={s}>
                  {STATUT_OFFRE_META[s].label}
                </option>
              ))}
            </Select>
          </div>

          {offresQuery.isError && <ErrorAlert message={getErrorMessage(offresQuery.error)} />}

          {offresQuery.isLoading ? (
            <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
              <Skeleton className="h-52 w-full" />
              <Skeleton className="h-52 w-full" />
              <Skeleton className="h-52 w-full" />
            </div>
          ) : filteredOffres.length === 0 ? (
            <EmptyState
              icon={<Briefcase className="h-6 w-6" />}
              title="Aucune offre d'emploi"
              description="Créez une demande de recrutement pour démarrer le workflow d'approbation."
            />
          ) : (
            <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-3">
              {filteredOffres.map((o) => (
                <Card
                  key={o.id}
                  className="flex flex-col justify-between p-5 transition-all hover:border-indigo-200 hover:shadow-md"
                >
                  <div className="space-y-3">
                    <div className="flex items-start justify-between gap-2">
                      <div className="min-w-0">
                        <Badge tone="indigo">{TYPE_CONTRAT_LABEL[o.typeContrat]}</Badge>
                        <h3
                          onClick={() => setSelectedOffre(o)}
                          className="mt-2 cursor-pointer text-base font-semibold text-slate-900 hover:text-indigo-600 line-clamp-1"
                        >
                          {o.titre}
                        </h3>
                        <p className="text-xs text-slate-500">
                          {o.poste} • {o.departement}
                        </p>
                      </div>
                      <StatusBadge meta={STATUT_OFFRE_META[o.statut]} />
                    </div>

                    <p className="text-xs text-slate-600 line-clamp-2 leading-relaxed">
                      {o.description}
                    </p>

                    <div className="flex flex-wrap gap-x-4 gap-y-1 text-[11px] text-slate-500">
                      <span>{o.nombrePostes} poste(s)</span>
                      {o.lieu && <span>{o.lieu}</span>}
                      {(o.salaireMin != null || o.salaireMax != null) && (
                        <span className="tabular-nums">
                          {o.salaireMin ?? '—'} - {o.salaireMax ?? '—'} TND
                        </span>
                      )}
                    </div>

                    {o.commentaireDirection && (
                      <div className="rounded-lg bg-slate-50 px-3 py-2 text-[11px] text-slate-600">
                        <span className="font-semibold">Direction :</span> {o.commentaireDirection}
                      </div>
                    )}
                  </div>

                  <div className="mt-4 flex flex-wrap items-center justify-between gap-2 border-t border-slate-100 pt-3">
                    <Button variant="ghost" size="xs" onClick={() => setSelectedOffre(o)}>
                      Détails
                    </Button>
                    <div className="flex flex-wrap gap-1.5">
                      {(o.statut === 'BROUILLON' || o.statut === 'REJETEE') && canManageOffers && (
                        <Button size="xs" variant="outline" onClick={() => openEditOffre(o)}>
                          <Edit3 className="h-3 w-3" />
                        </Button>
                      )}
                      {o.statut === 'BROUILLON' && hasRole('MANAGER', 'RH') && (
                        <Button
                          size="xs"
                          onClick={() => offerActionMutation.mutate({ id: o.id, type: 'SOUMETTRE' })}
                        >
                          <Send className="h-3 w-3" />
                          Soumettre
                        </Button>
                      )}
                      {o.statut === 'SOUMISE' && isDirection && (
                        <>
                          <Button
                            size="xs"
                            variant="success"
                            onClick={() => {
                              setDecisionComment('')
                              setDecisionOffre({ offre: o, action: 'APPROUVER' })
                            }}
                          >
                            <Check className="h-3 w-3" />
                            Approuver
                          </Button>
                          <Button
                            size="xs"
                            variant="danger"
                            onClick={() => {
                              setDecisionComment('')
                              setDecisionOffre({ offre: o, action: 'REJETER' })
                            }}
                          >
                            <X className="h-3 w-3" />
                            Rejeter
                          </Button>
                        </>
                      )}
                      {(o.statut === 'APPROUVEE' || o.statut === 'SUSPENDUE') && isRh && (
                        <Button
                          size="xs"
                          onClick={() => offerActionMutation.mutate({ id: o.id, type: 'PUBLIER' })}
                        >
                          Publier
                        </Button>
                      )}
                      {canSeePipeline && o.statut === 'PUBLIEE' && (
                        <Button
                          size="xs"
                          variant="secondary"
                          onClick={() => {
                            setPipelineOffreId(o.id)
                            setTab('candidatures')
                          }}
                        >
                          Candidatures
                        </Button>
                      )}
                    </div>
                  </div>
                </Card>
              ))}
            </div>
          )}
        </div>
      )}

      {/* TAB 2 : CANDIDATURES & PIPELINE */}
      {tab === 'candidatures' && canSeePipeline && (
        <div className="space-y-4">
          <Card className="p-4">
            <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
              <div className="flex flex-wrap items-center gap-3">
                <Select
                  value={String(activePipelineOffreId)}
                  onChange={(e) => setPipelineOffreId(e.target.value ? Number(e.target.value) : '')}
                  className="w-72"
                >
                  {(offresQuery.data ?? []).map((o) => (
                    <option key={o.id} value={o.id}>
                      {o.titre} ({STATUT_OFFRE_META[o.statut].label})
                    </option>
                  ))}
                </Select>
                <Select
                  value={filterCandStatut}
                  onChange={(e) => setFilterCandStatut(e.target.value as StatutCandidature | '')}
                  className="w-48"
                >
                  <option value="">Tous les statuts</option>
                  {(Object.keys(STATUT_CANDIDATURE_META) as StatutCandidature[]).map((s) => (
                    <option key={s} value={s}>
                      {STATUT_CANDIDATURE_META[s].label}
                    </option>
                  ))}
                </Select>
              </div>
              {hasRole('RH', 'DIRECTION') &&
                activePipelineOffreId &&
                offreMap.get(Number(activePipelineOffreId))?.statut === 'PUBLIEE' && (
                  <Button size="sm" onClick={() => setApplyModalOpen(true)}>
                    <Plus className="h-3.5 w-3.5" />
                    Ajouter une candidature
                  </Button>
                )}
            </div>
          </Card>

          {candidaturesQuery.isLoading ? (
            <Card className="p-6">
              <Skeleton className="h-32 w-full" />
            </Card>
          ) : (candidaturesQuery.data?.length ?? 0) === 0 ? (
            <EmptyState
              icon={<Sparkles className="h-6 w-6" />}
              title="Aucune candidature pour cette offre"
              description="Ajoutez un candidat sur une offre publiée pour démarrer le processus d'entretiens."
            />
          ) : (
            <TableWrapper>
              <thead>
                <tr>
                  <Th>Candidat</Th>
                  <Th>Date</Th>
                  <Th>Statut</Th>
                  <Th>Transition suivante</Th>
                  <Th className="text-right">Actions</Th>
                </tr>
              </thead>
              <tbody>
                {candidaturesQuery.data!.map((c) => {
                  const cand = candidatMap.get(c.candidatId)
                  const nextStatuses = TRANSITIONS_CANDIDATURE[c.statut] ?? []
                  const offre = offreMap.get(c.offreId)
                  const canHire = isRh && c.statut === 'CONTRAT_SIGNE' && offre?.statut === 'PUBLIEE'
                  return (
                    <tr key={c.id} className="hover:bg-slate-50/70">
                      <Td>
                        <div className="flex items-center gap-3">
                          <Avatar
                            prenom={cand?.prenom ?? 'C'}
                            nom={cand?.nom ?? String(c.candidatId)}
                            seed={c.candidatId}
                            size="sm"
                          />
                          <div>
                            <p className="font-semibold text-slate-900">
                              {cand ? `${cand.prenom} ${cand.nom}` : `Candidat #${c.candidatId}`}
                            </p>
                            <p className="text-xs text-slate-500">{cand?.email ?? '—'}</p>
                          </div>
                        </div>
                      </Td>
                      <Td className="text-xs text-slate-500">{formatDate(c.dateCandidature)}</Td>
                      <Td>
                        <StatusBadge meta={STATUT_CANDIDATURE_META[c.statut]} />
                      </Td>
                      <Td>
                        {nextStatuses.length > 0 ? (
                          <div className="flex flex-wrap gap-1">
                            {nextStatuses.map((ns) => (
                              <Button
                                key={ns}
                                size="xs"
                                variant={
                                  ns === 'REFUSEE' || ns === 'OFFRE_REFUSEE' || ns === 'RETIREE'
                                    ? 'outline'
                                    : 'secondary'
                                }
                                onClick={() =>
                                  candidatureStatusMutation.mutate({ id: c.id, statut: ns })
                                }
                              >
                                {STATUT_CANDIDATURE_META[ns].label}
                              </Button>
                            ))}
                          </div>
                        ) : (
                          <span className="text-xs text-slate-400">Statut terminal</span>
                        )}
                      </Td>
                      <Td className="text-right">
                        <div className="flex justify-end gap-1.5">
                          <Button
                            size="xs"
                            variant="outline"
                            onClick={() => setSelectedCandidature(c)}
                          >
                            <CalendarClock className="h-3.5 w-3.5" />
                            Entretiens
                          </Button>
                          {canHire && (
                            <Button
                              size="xs"
                              variant="success"
                              onClick={() => {
                                setHireForm({
                                  dateEmbauche: toInputDate(),
                                  emailProfessionnel: '',
                                  managerId: offre?.responsableId ? String(offre.responsableId) : '',
                                  role: 'EMPLOYE',
                                  demarrerIntegration: true,
                                  tuteurIntegrationId: '',
                                  dureeIntegrationJours: '30',
                                })
                                setHireTarget(c)
                              }}
                            >
                              <CheckCircle2 className="h-3.5 w-3.5" />
                              Embaucher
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

      {/* TAB 3 : CANDIDATS */}
      {tab === 'candidats' && canSeePipeline && (
        <div>
          {filteredCandidats.length === 0 ? (
            <EmptyState
              icon={<Users className="h-6 w-6" />}
              title="Aucun candidat dans le vivier"
              description="Ajoutez un profil candidat pour l'associer aux offres publiées."
            />
          ) : (
            <TableWrapper>
              <thead>
                <tr>
                  <Th>Candidat</Th>
                  <Th>Téléphone</Th>
                  <Th>Compétences</Th>
                  <Th>Liens</Th>
                  <Th>Ajouté le</Th>
                </tr>
              </thead>
              <tbody>
                {filteredCandidats.map((c) => (
                  <tr key={c.id} className="hover:bg-slate-50/70">
                    <Td>
                      <div className="flex items-center gap-3">
                        <Avatar prenom={c.prenom} nom={c.nom} seed={c.id} size="sm" />
                        <div>
                          <p className="font-semibold text-slate-900">
                            {c.prenom} {c.nom}
                          </p>
                          <p className="text-xs text-slate-500">{c.email}</p>
                        </div>
                      </div>
                    </Td>
                    <Td className="text-xs text-slate-600">{c.telephone || '—'}</Td>
                    <Td className="max-w-sm text-xs text-slate-600 truncate">
                      {c.competences || '—'}
                    </Td>
                    <Td>
                      <div className="flex gap-2">
                        {c.cvUrl && (
                          <a
                            href={c.cvUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:underline"
                          >
                            CV <ExternalLink className="h-3 w-3" />
                          </a>
                        )}
                        {c.linkedinUrl && (
                          <a
                            href={c.linkedinUrl}
                            target="_blank"
                            rel="noreferrer"
                            className="inline-flex items-center gap-1 text-xs font-medium text-indigo-600 hover:underline"
                          >
                            LinkedIn <ExternalLink className="h-3 w-3" />
                          </a>
                        )}
                      </div>
                    </Td>
                    <Td className="text-xs text-slate-500">{formatDate(c.dateCreation)}</Td>
                  </tr>
                ))}
              </tbody>
            </TableWrapper>
          )}
        </div>
      )}

      {/* Drawer détail offre */}
      <Sheet
        open={!!selectedOffre}
        onClose={() => setSelectedOffre(null)}
        title={selectedOffre?.titre ?? ''}
        description={selectedOffre ? `${selectedOffre.poste} • ${selectedOffre.departement}` : undefined}
      >
        {selectedOffre && (
          <div className="space-y-5">
            <div className="flex flex-wrap items-center gap-2">
              <StatusBadge meta={STATUT_OFFRE_META[selectedOffre.statut]} />
              <Badge tone="indigo">{TYPE_CONTRAT_LABEL[selectedOffre.typeContrat]}</Badge>
              <Badge tone="slate">{selectedOffre.nombrePostes} poste(s)</Badge>
            </div>
            <div className="rounded-xl border border-slate-100 bg-slate-50/70 p-4 text-sm text-slate-700 leading-relaxed whitespace-pre-wrap">
              {selectedOffre.description}
            </div>
            <div className="grid grid-cols-2 gap-3 text-xs">
              <div className="rounded-xl border border-slate-100 p-3">
                <p className="text-slate-400">Fourchette salariale</p>
                <p className="mt-1 font-semibold text-slate-900">
                  {selectedOffre.salaireMin ?? '—'} à {selectedOffre.salaireMax ?? '—'} TND
                </p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3">
                <p className="text-slate-400">Lieu</p>
                <p className="mt-1 font-semibold text-slate-900">{selectedOffre.lieu || '—'}</p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3">
                <p className="text-slate-400">Publication</p>
                <p className="mt-1 font-semibold text-slate-900">
                  {formatDate(selectedOffre.datePublication)}
                </p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3">
                <p className="text-slate-400">Clôture</p>
                <p className="mt-1 font-semibold text-slate-900">
                  {formatDate(selectedOffre.dateCloture)}
                </p>
              </div>
            </div>
            {hasRole('RH', 'DIRECTION') && selectedOffre.statut !== 'FERMEE' && (
              <div className="flex justify-end pt-2">
                <Button
                  variant="outline"
                  size="sm"
                  onClick={() => offerActionMutation.mutate({ id: selectedOffre.id, type: 'FERMER' })}
                >
                  Fermer l’offre
                </Button>
              </div>
            )}
          </div>
        )}
      </Sheet>

      {/* Drawer Entretiens d'une candidature */}
      <Sheet
        open={!!selectedCandidature}
        onClose={() => {
          setSelectedCandidature(null)
          setEvalTargetId(null)
        }}
        title="Entretiens de la candidature"
        description={
          selectedCandidature
            ? `${
                candidatMap.get(selectedCandidature.candidatId)
                  ? `${candidatMap.get(selectedCandidature.candidatId)!.prenom} ${
                      candidatMap.get(selectedCandidature.candidatId)!.nom
                    }`
                  : `Candidat #${selectedCandidature.candidatId}`
              } • ${STATUT_CANDIDATURE_META[selectedCandidature.statut].label}`
            : undefined
        }
      >
        {selectedCandidature && (
          <div className="space-y-6">
            {selectedCandidature.lettreMotivation && (
              <div className="rounded-xl border border-slate-100 bg-slate-50 p-3.5 text-xs text-slate-700">
                <p className="font-semibold text-slate-900 mb-1">Lettre / notes</p>
                {selectedCandidature.lettreMotivation}
              </div>
            )}

            <div className="space-y-3">
              <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                Entretiens planifiés
              </h3>
              {(entretiensQuery.data?.length ?? 0) === 0 ? (
                <p className="text-xs text-slate-400">Aucun entretien planifié.</p>
              ) : (
                entretiensQuery.data!.map((ent) => (
                  <Card key={ent.id} className="p-4 space-y-2">
                    <div className="flex items-center justify-between gap-2">
                      <div>
                        <p className="text-xs font-semibold text-slate-900">
                          Entretien {TYPE_ENTRETIEN_LABEL[ent.typeEntretien]}
                        </p>
                        <p className="text-[11px] text-slate-500">
                          {formatDateTime(ent.dateHeure)} {ent.lieuOuLien ? `• ${ent.lieuOuLien}` : ''}
                        </p>
                      </div>
                      <StatusBadge meta={STATUT_ENTRETIEN_META[ent.statut]} />
                    </div>
                    {ent.statut === 'REALISE' && (
                      <div className="rounded-lg bg-emerald-50/60 px-3 py-2 text-xs text-emerald-950">
                        <span className="font-semibold">Note : {ent.note ?? '—'}/20</span>
                        {ent.compteRendu && <p className="mt-0.5 text-emerald-900">{ent.compteRendu}</p>}
                      </div>
                    )}
                    {ent.statut !== 'ANNULE' && evalTargetId !== ent.id && (
                      <div className="flex gap-2 pt-1">
                        <Button
                          size="xs"
                          variant="secondary"
                          onClick={() => {
                            setEvalTargetId(ent.id)
                            setEvalNote(ent.note != null ? String(ent.note) : '15')
                            setEvalCR(ent.compteRendu ?? '')
                          }}
                        >
                          Évaluer
                        </Button>
                      </div>
                    )}
                    {evalTargetId === ent.id && (
                      <div className="space-y-2.5 border-t border-slate-100 pt-3">
                        <Field label="Note (/20)">
                          <Input
                            type="number"
                            min={0}
                            max={20}
                            value={evalNote}
                            onChange={(e) => setEvalNote(e.target.value)}
                          />
                        </Field>
                        <Field label="Compte-rendu">
                          <Textarea
                            value={evalCR}
                            onChange={(e) => setEvalCR(e.target.value)}
                            placeholder="Synthèse de l'entretien…"
                          />
                        </Field>
                        <div className="flex justify-end gap-2">
                          <Button size="xs" variant="outline" onClick={() => setEvalTargetId(null)}>
                            Annuler
                          </Button>
                          <Button
                            size="xs"
                            loading={evaluateEntretienMutation.isPending}
                            onClick={() => evaluateEntretienMutation.mutate(ent.id)}
                          >
                            Enregistrer
                          </Button>
                        </div>
                      </div>
                    )}
                  </Card>
                ))
              )}
            </div>

            {selectedCandidature.statut !== 'REFUSEE' &&
              selectedCandidature.statut !== 'RETIREE' &&
              selectedCandidature.statut !== 'EMBAUCHEE' && (
                <Card className="p-4 space-y-3 bg-slate-50/50">
                  <h4 className="text-xs font-semibold text-slate-900">Planifier un entretien</h4>
                  <div className="grid gap-3 sm:grid-cols-2">
                    <Field label="Date et heure">
                      <Input
                        type="datetime-local"
                        value={entretienForm.dateHeure}
                        onChange={(e) =>
                          setEntretienForm((p) => ({ ...p, dateHeure: e.target.value }))
                        }
                      />
                    </Field>
                    <Field label="Type">
                      <Select
                        value={entretienForm.typeEntretien}
                        onChange={(e) =>
                          setEntretienForm((p) => ({
                            ...p,
                            typeEntretien: e.target.value as TypeEntretien,
                          }))
                        }
                      >
                        {(Object.keys(TYPE_ENTRETIEN_LABEL) as TypeEntretien[]).map((t) => (
                          <option key={t} value={t}>
                            {TYPE_ENTRETIEN_LABEL[t]}
                          </option>
                        ))}
                      </Select>
                    </Field>
                    <Field label="Évaluateur">
                      <Select
                        value={entretienForm.evaluateurId}
                        onChange={(e) =>
                          setEntretienForm((p) => ({ ...p, evaluateurId: e.target.value }))
                        }
                      >
                        <option value="">Non assigné</option>
                        {(employesQuery.data ?? []).map((emp) => (
                          <option key={emp.id} value={emp.id}>
                            {emp.prenom} {emp.nom}
                          </option>
                        ))}
                      </Select>
                    </Field>
                    <Field label="Lieu ou lien visio">
                      <Input
                        value={entretienForm.lieuOuLien}
                        onChange={(e) =>
                          setEntretienForm((p) => ({ ...p, lieuOuLien: e.target.value }))
                        }
                        placeholder="Salle A / Google Meet"
                      />
                    </Field>
                  </div>
                  <div className="flex justify-end">
                    <Button
                      size="sm"
                      loading={scheduleEntretienMutation.isPending}
                      onClick={() => scheduleEntretienMutation.mutate()}
                    >
                      Planifier l’entretien
                    </Button>
                  </div>
                </Card>
              )}
          </div>
        )}
      </Sheet>

      {/* Modal offre création/édition */}
      <Dialog
        open={offreModalOpen}
        onClose={() => setOffreModalOpen(false)}
        title={editingOffre ? "Modifier l'offre" : 'Nouvelle demande de recrutement'}
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setOffreModalOpen(false)}>
              Annuler
            </Button>
            <Button type="submit" form="offre-form" loading={saveOffreMutation.isPending}>
              {editingOffre ? 'Mettre à jour' : 'Créer en brouillon'}
            </Button>
          </>
        }
      >
        <form
          id="offre-form"
          onSubmit={offreHookForm.handleSubmit((v) => saveOffreMutation.mutate(v))}
          className="grid gap-4 sm:grid-cols-2"
        >
          <Field label="Titre de l'offre" required className="sm:col-span-2" error={offreHookForm.formState.errors.titre?.message}>
            <Input {...offreHookForm.register('titre')} placeholder="Ingénieur Backend Java / Spring Boot" />
          </Field>
          <Field label="Poste" required error={offreHookForm.formState.errors.poste?.message}>
            <Input {...offreHookForm.register('poste')} placeholder="Ingénieur Backend" />
          </Field>
          <Field label="Département" required error={offreHookForm.formState.errors.departement?.message}>
            <Input {...offreHookForm.register('departement')} list="recrut-depts" />
            <datalist id="recrut-depts">
              {DEPARTEMENTS_SUGGESTIONS.map((d) => (
                <option key={d} value={d} />
              ))}
            </datalist>
          </Field>
          <Field label="Type de contrat" required>
            <Select {...offreHookForm.register('typeContrat')}>
              {(Object.keys(TYPE_CONTRAT_LABEL) as TypeContrat[]).map((c) => (
                <option key={c} value={c}>
                  {TYPE_CONTRAT_LABEL[c]}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Nombre de postes" required>
            <Input type="number" min={1} {...offreHookForm.register('nombrePostes')} />
          </Field>
          <Field label="Salaire min (TND)">
            <Input type="number" step="0.01" {...offreHookForm.register('salaireMin')} />
          </Field>
          <Field label="Salaire max (TND)">
            <Input type="number" step="0.01" {...offreHookForm.register('salaireMax')} />
          </Field>
          <Field label="Lieu">
            <Input {...offreHookForm.register('lieu')} />
          </Field>
          <Field label="Date de clôture prévue">
            <Input type="date" {...offreHookForm.register('dateCloture')} />
          </Field>
          <Field label="Description" required className="sm:col-span-2" error={offreHookForm.formState.errors.description?.message}>
            <Textarea {...offreHookForm.register('description')} rows={4} />
          </Field>
        </form>
      </Dialog>

      {/* Modal décision Direction */}
      <Dialog
        open={!!decisionOffre}
        onClose={() => setDecisionOffre(null)}
        title={
          decisionOffre?.action === 'APPROUVER'
            ? "Approuver la demande d'offre"
            : 'Rejeter la demande'
        }
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setDecisionOffre(null)}>
              Annuler
            </Button>
            <Button
              variant={decisionOffre?.action === 'APPROUVER' ? 'success' : 'danger'}
              loading={offerActionMutation.isPending}
              onClick={() =>
                decisionOffre &&
                offerActionMutation.mutate({
                  id: decisionOffre.offre.id,
                  type: decisionOffre.action,
                  commentaire: decisionComment.trim() || undefined,
                })
              }
            >
              Confirmer
            </Button>
          </>
        }
      >
        <Field
          label={decisionOffre?.action === 'REJETER' ? 'Motif du rejet' : 'Commentaire (facultatif)'}
          required={decisionOffre?.action === 'REJETER'}
        >
          <Textarea
            value={decisionComment}
            onChange={(e) => setDecisionComment(e.target.value)}
            placeholder="Décision de la Direction…"
          />
        </Field>
      </Dialog>

      {/* Modal nouveau candidat */}
      <Dialog
        open={candidatModalOpen}
        onClose={() => setCandidatModalOpen(false)}
        title="Nouveau candidat"
        footer={
          <>
            <Button variant="outline" onClick={() => setCandidatModalOpen(false)}>
              Annuler
            </Button>
            <Button type="submit" form="candidat-form" loading={saveCandidatMutation.isPending}>
              Enregistrer
            </Button>
          </>
        }
      >
        <form
          id="candidat-form"
          onSubmit={candidatHookForm.handleSubmit((v) => saveCandidatMutation.mutate(v))}
          className="grid gap-4 sm:grid-cols-2"
        >
          <Field label="Prénom" required error={candidatHookForm.formState.errors.prenom?.message}>
            <Input {...candidatHookForm.register('prenom')} />
          </Field>
          <Field label="Nom" required error={candidatHookForm.formState.errors.nom?.message}>
            <Input {...candidatHookForm.register('nom')} />
          </Field>
          <Field label="Email" required error={candidatHookForm.formState.errors.email?.message}>
            <Input type="email" {...candidatHookForm.register('email')} />
          </Field>
          <Field label="Téléphone">
            <Input {...candidatHookForm.register('telephone')} />
          </Field>
          <Field label="URL CV">
            <Input {...candidatHookForm.register('cvUrl')} placeholder="https://…" />
          </Field>
          <Field label="URL LinkedIn">
            <Input {...candidatHookForm.register('linkedinUrl')} placeholder="https://linkedin.com/in/…" />
          </Field>
          <Field label="Compétences" className="sm:col-span-2">
            <Textarea {...candidatHookForm.register('competences')} placeholder="Java, Spring Boot, React, PostgreSQL…" />
          </Field>
        </form>
      </Dialog>

      {/* Modal postuler */}
      <Dialog
        open={applyModalOpen}
        onClose={() => setApplyModalOpen(false)}
        title="Enregistrer une candidature"
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setApplyModalOpen(false)}>
              Annuler
            </Button>
            <Button
              loading={applyMutation.isPending}
              disabled={!applyCandidatId}
              onClick={() => applyMutation.mutate()}
            >
              Enregistrer
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <Field label="Candidat" required>
            <Select value={applyCandidatId} onChange={(e) => setApplyCandidatId(e.target.value)}>
              <option value="">Sélectionner un candidat…</option>
              {(candidatsQuery.data ?? []).map((c) => (
                <option key={c.id} value={c.id}>
                  {c.prenom} {c.nom} ({c.email})
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Lettre de motivation / notes RH">
            <Textarea value={applyLettre} onChange={(e) => setApplyLettre(e.target.value)} />
          </Field>
        </div>
      </Dialog>

      {/* Modal Embauche */}
      <Dialog
        open={!!hireTarget}
        onClose={() => setHireTarget(null)}
        title="Finaliser l'embauche"
        description="Création atomique du collaborateur, du dossier administratif et du parcours d'intégration."
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setHireTarget(null)}>
              Annuler
            </Button>
            <Button variant="success" loading={hireMutation.isPending} onClick={() => hireMutation.mutate()}>
              Confirmer l'embauche
            </Button>
          </>
        }
      >
        <div className="grid gap-4 sm:grid-cols-2">
          <Field label="Date d'embauche" required>
            <Input
              type="date"
              value={hireForm.dateEmbauche}
              onChange={(e) => setHireForm((p) => ({ ...p, dateEmbauche: e.target.value }))}
            />
          </Field>
          <Field label="Email professionnel (optionnel)" hint="Par défaut : email du candidat">
            <Input
              type="email"
              value={hireForm.emailProfessionnel}
              onChange={(e) => setHireForm((p) => ({ ...p, emailProfessionnel: e.target.value }))}
            />
          </Field>
          <Field label="Manager direct">
            <Select
              value={hireForm.managerId}
              onChange={(e) => setHireForm((p) => ({ ...p, managerId: e.target.value }))}
            >
              <option value="">Aucun</option>
              {(employesQuery.data ?? []).map((emp) => (
                <option key={emp.id} value={emp.id}>
                  {emp.prenom} {emp.nom}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Rôle">
            <Select
              value={hireForm.role}
              onChange={(e) => setHireForm((p) => ({ ...p, role: e.target.value as RoleEmploye }))}
            >
              {(Object.keys(ROLE_META) as RoleEmploye[]).map((r) => (
                <option key={r} value={r}>
                  {ROLE_META[r].label}
                </option>
              ))}
            </Select>
          </Field>
          <div className="sm:col-span-2 flex items-center gap-2 rounded-xl border border-slate-200 p-3">
            <input
              id="start-onboarding"
              type="checkbox"
              checked={hireForm.demarrerIntegration}
              onChange={(e) =>
                setHireForm((p) => ({ ...p, demarrerIntegration: e.target.checked }))
              }
              className="h-4 w-4 accent-indigo-600"
            />
            <label htmlFor="start-onboarding" className="text-xs font-medium text-slate-800">
              Démarrer automatiquement le parcours d’intégration avec checklist standard
            </label>
          </div>
          {hireForm.demarrerIntegration && (
            <>
              <Field label="Tuteur d'intégration">
                <Select
                  value={hireForm.tuteurIntegrationId}
                  onChange={(e) =>
                    setHireForm((p) => ({ ...p, tuteurIntegrationId: e.target.value }))
                  }
                >
                  <option value="">Aucun tuteur</option>
                  {(employesQuery.data ?? []).map((emp) => (
                    <option key={emp.id} value={emp.id}>
                      {emp.prenom} {emp.nom}
                    </option>
                  ))}
                </Select>
              </Field>
              <Field label="Durée prévue (jours)">
                <Input
                  type="number"
                  min={1}
                  value={hireForm.dureeIntegrationJours}
                  onChange={(e) =>
                    setHireForm((p) => ({ ...p, dureeIntegrationJours: e.target.value }))
                  }
                />
              </Field>
            </>
          )}
        </div>
      </Dialog>

      {/* Résultat embauche atomique */}
      <Dialog
        open={!!hireResult}
        onClose={() => setHireResult(null)}
        title="Embauche effectuée avec succès"
        size="md"
        footer={<Button onClick={() => setHireResult(null)}>Fermer</Button>}
      >
        {hireResult && (
          <div className="space-y-3 text-xs">
            <div className="rounded-xl border border-emerald-200 bg-emerald-50 p-3.5 text-emerald-900">
              <strong>
                {hireResult.employe.prenom} {hireResult.employe.nom}
              </strong>{' '}
              ({hireResult.employe.matricule}) a été créé(e) avec succès.
            </div>
            <Card className="p-3.5 space-y-1.5">
              <p>
                <strong>Dossier RH :</strong> #{hireResult.dossier.id} ({hireResult.dossier.typeContrat})
              </p>
              <p>
                <strong>Intégration :</strong>{' '}
                {hireResult.integration
                  ? `Parcours #${hireResult.integration.id} démarré`
                  : 'Non démarrée'}
              </p>
            </Card>
          </div>
        )}
      </Dialog>
    </div>
  )
}
