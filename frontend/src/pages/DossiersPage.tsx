import { useMemo, useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  Check,
  Edit3,
  FilePlus2,
  FileText,
  FolderKanban,
  HelpCircle,
  Paperclip,
  Plus,
  Trash2,
  X,
} from 'lucide-react'
import { toast } from 'sonner'
import { useAuth } from '@/contexts/AuthContext'
import { dossierService, employeService } from '@/services/apiServices'
import {
  DEPARTEMENTS_SUGGESTIONS,
  STATUT_MODIF_DOSSIER_META,
  TYPE_CONTRAT_LABEL,
  TYPE_DOCUMENT_LABEL,
} from '@/lib/labels'
import { formatDate, toInputDate } from '@/lib/format'
import { getErrorMessage } from '@/lib/utils'
import type {
  DocumentRequest,
  DossierEmployeResponse,
  StatutModificationDossier,
  TypeContrat,
  TypeDocument,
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
  Select,
  Skeleton,
  Textarea,
} from '@/components/ui/primitives'
import { ConfirmDialog, Dialog, Sheet, Tabs } from '@/components/ui/overlays'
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

type DossierTab = 'mon-dossier' | 'dossiers' | 'demandes'

export function DossiersPage() {
  const { user, hasRole } = useAuth()
  const queryClient = useQueryClient()
  const isRh = hasRole('RH', 'DIRECTION')
  const isManager = hasRole('MANAGER')

  const [tab, setTab] = useState<DossierTab>(isRh ? 'dossiers' : 'mon-dossier')
  const [search, setSearch] = useState('')
  const [filterStatutDemande, setFilterStatutDemande] = useState<StatutModificationDossier | ''>('')
  const [selectedDossier, setSelectedDossier] = useState<DossierEmployeResponse | null>(null)

  // Modals RH dossier
  const [dossierModalOpen, setDossierModalOpen] = useState(false)
  const [editingDossier, setEditingDossier] = useState<DossierEmployeResponse | null>(null)
  const [dossierForm, setDossierForm] = useState({
    employeId: '',
    dateNaissance: '',
    adresse: '',
    telephone: '',
    contactUrgenceNom: '',
    contactUrgenceTelephone: '',
    poste: '',
    departement: 'Ingénierie',
    dateEmbauche: toInputDate(),
    typeContrat: 'CDI' as TypeContrat,
  })

  // Modal ajout document
  const [docForm, setDocForm] = useState<DocumentRequest>({
    typeDocument: 'CONTRAT',
    nomFichier: '',
    chemin: '',
  })
  const [docDeleteTarget, setDocDeleteTarget] = useState<{
    dossierId: number
    docId: number
    nom: string
  } | null>(null)

  // Modal demande modification (Employé)
  const [modifOpen, setModifOpen] = useState(false)
  const [modifTargetDossierId, setModifTargetDossierId] = useState<number | null>(null)
  const [modifForm, setModifForm] = useState({
    dateNaissance: '',
    adresse: '',
    telephone: '',
    contactUrgenceNom: '',
    contactUrgenceTelephone: '',
    motif: '',
  })
  const [modifJustificatifs, setModifJustificatifs] = useState<DocumentRequest[]>([])

  // Modal compléter demande (Employé)
  const [complementTargetId, setComplementTargetId] = useState<number | null>(null)
  const [complementMotif, setComplementMotif] = useState('')
  const [complementJustificatifs, setComplementJustificatifs] = useState<DocumentRequest[]>([])

  // Modal décision RH
  const [rhDecision, setRhDecision] = useState<{
    demandeId: number
    action: 'COMPLEMENT' | 'VALIDER' | 'REFUSER'
  } | null>(null)
  const [rhComment, setRhComment] = useState('')

  const employesQuery = useQuery({
    queryKey: ['employes', 'all'],
    queryFn: () => employeService.list(),
    enabled: hasRole('RH', 'DIRECTION', 'MANAGER', 'COMPTABILITE'),
  })

  const employeMap = useMemo(() => {
    const map = new Map<number, string>()
    for (const e of employesQuery.data ?? []) map.set(e.id, `${e.prenom} ${e.nom}`)
    return map
  }, [employesQuery.data])

  const myDossierQuery = useQuery({
    queryKey: ['dossiers', 'me', user?.employeId],
    queryFn: () => dossierService.getByEmploye(user!.employeId),
    enabled: !!user,
    retry: false,
  })

  const allDossiersQuery = useQuery({
    queryKey: ['dossiers', 'all'],
    queryFn: dossierService.list,
    enabled: isRh,
  })

  const demandesQuery = useQuery({
    queryKey: ['dossiers', 'demandes', filterStatutDemande, user?.employeId],
    queryFn: () =>
      dossierService.listDemandes({
        employeId: !isRh && !isManager ? user?.employeId : undefined,
        statut: filterStatutDemande || undefined,
      }),
    enabled: !!user,
  })

  const activeDossierForDocs = selectedDossier ?? myDossierQuery.data ?? null

  const documentsQuery = useQuery({
    queryKey: ['dossiers', 'documents', activeDossierForDocs?.id],
    queryFn: () => dossierService.listDocuments(activeDossierForDocs!.id),
    enabled: !!activeDossierForDocs,
  })

  const filteredDossiers = useMemo(() => {
    const q = search.trim().toLowerCase()
    const list = allDossiersQuery.data ?? []
    if (!q) return list
    return list.filter((d) => {
      const empName = (employeMap.get(d.employeId) ?? '').toLowerCase()
      return (
        empName.includes(q) ||
        (d.poste ?? '').toLowerCase().includes(q) ||
        (d.departement ?? '').toLowerCase().includes(q)
      )
    })
  }, [allDossiersQuery.data, employeMap, search])

  const saveDossierMutation = useMutation({
    mutationFn: () => {
      const payload = {
        employeId: Number(dossierForm.employeId),
        dateNaissance: dossierForm.dateNaissance || null,
        adresse: dossierForm.adresse.trim() || null,
        telephone: dossierForm.telephone.trim() || null,
        contactUrgenceNom: dossierForm.contactUrgenceNom.trim() || null,
        contactUrgenceTelephone: dossierForm.contactUrgenceTelephone.trim() || null,
        poste: dossierForm.poste.trim() || null,
        departement: dossierForm.departement.trim() || null,
        dateEmbauche: dossierForm.dateEmbauche || null,
        typeContrat: dossierForm.typeContrat,
      }
      return editingDossier
        ? dossierService.update(editingDossier.id, payload)
        : dossierService.create(payload)
    },
    onSuccess: (saved) => {
      toast.success(editingDossier ? 'Dossier mis à jour.' : 'Dossier créé.')
      setDossierModalOpen(false)
      if (selectedDossier?.id === saved.id) setSelectedDossier(saved)
      queryClient.invalidateQueries({ queryKey: ['dossiers'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const addDocMutation = useMutation({
    mutationFn: (dossierId: number) =>
      dossierService.addDocument(dossierId, {
        typeDocument: docForm.typeDocument,
        nomFichier: docForm.nomFichier.trim(),
        chemin: docForm.chemin?.trim() || null,
      }),
    onSuccess: () => {
      toast.success('Document ajouté au dossier.')
      setDocForm({ typeDocument: 'CONTRAT', nomFichier: '', chemin: '' })
      queryClient.invalidateQueries({ queryKey: ['dossiers', 'documents'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const deleteDocMutation = useMutation({
    mutationFn: ({ dossierId, docId }: { dossierId: number; docId: number }) =>
      dossierService.deleteDocument(dossierId, docId),
    onSuccess: () => {
      toast.success('Document supprimé.')
      setDocDeleteTarget(null)
      queryClient.invalidateQueries({ queryKey: ['dossiers', 'documents'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const submitModifMutation = useMutation({
    mutationFn: () =>
      dossierService.submitDemande(modifTargetDossierId!, {
        dateNaissance: modifForm.dateNaissance || null,
        adresse: modifForm.adresse.trim() || null,
        telephone: modifForm.telephone.trim() || null,
        contactUrgenceNom: modifForm.contactUrgenceNom.trim() || null,
        contactUrgenceTelephone: modifForm.contactUrgenceTelephone.trim() || null,
        motif: modifForm.motif.trim(),
        justificatifs: modifJustificatifs.filter((j) => j.nomFichier.trim().length > 0),
      }),
    onSuccess: () => {
      toast.success('Demande de modification transmise aux RH.')
      setModifOpen(false)
      setModifJustificatifs([])
      queryClient.invalidateQueries({ queryKey: ['dossiers', 'demandes'] })
      queryClient.invalidateQueries({ queryKey: ['notif'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const completeModifMutation = useMutation({
    mutationFn: () =>
      dossierService.completeDemande(complementTargetId!, {
        motifComplement: complementMotif.trim() || null,
        justificatifs: complementJustificatifs.filter((j) => j.nomFichier.trim().length > 0),
      }),
    onSuccess: () => {
      toast.success('Complément transmis pour réexamen RH.')
      setComplementTargetId(null)
      setComplementMotif('')
      setComplementJustificatifs([])
      queryClient.invalidateQueries({ queryKey: ['dossiers', 'demandes'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const rhDecisionMutation = useMutation({
    mutationFn: () => {
      if (!rhDecision) throw new Error('Aucune décision')
      switch (rhDecision.action) {
        case 'COMPLEMENT':
          return dossierService.requestComplement(rhDecision.demandeId, rhComment)
        case 'VALIDER':
          return dossierService.validateDemande(rhDecision.demandeId, rhComment.trim() || undefined)
        case 'REFUSER':
          return dossierService.refuseDemande(rhDecision.demandeId, rhComment)
      }
    },
    onSuccess: () => {
      toast.success('Décision RH enregistrée.')
      setRhDecision(null)
      setRhComment('')
      queryClient.invalidateQueries({ queryKey: ['dossiers'] })
      queryClient.invalidateQueries({ queryKey: ['notif'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const openCreateDossier = () => {
    setEditingDossier(null)
    setDossierForm({
      employeId: '',
      dateNaissance: '',
      adresse: '',
      telephone: '',
      contactUrgenceNom: '',
      contactUrgenceTelephone: '',
      poste: '',
      departement: 'Ingénierie',
      dateEmbauche: toInputDate(),
      typeContrat: 'CDI',
    })
    setDossierModalOpen(true)
  }

  const openEditDossier = (d: DossierEmployeResponse) => {
    setEditingDossier(d)
    setDossierForm({
      employeId: String(d.employeId),
      dateNaissance: d.dateNaissance ?? '',
      adresse: d.adresse ?? '',
      telephone: d.telephone ?? '',
      contactUrgenceNom: d.contactUrgenceNom ?? '',
      contactUrgenceTelephone: d.contactUrgenceTelephone ?? '',
      poste: d.poste ?? '',
      departement: d.departement ?? '',
      dateEmbauche: d.dateEmbauche ?? '',
      typeContrat: d.typeContrat ?? 'CDI',
    })
    setDossierModalOpen(true)
  }

  const openSubmitModif = (d: DossierEmployeResponse) => {
    setModifTargetDossierId(d.id)
    setModifForm({
      dateNaissance: '',
      adresse: '',
      telephone: '',
      contactUrgenceNom: '',
      contactUrgenceTelephone: '',
      motif: '',
    })
    setModifJustificatifs([{ typeDocument: 'AUTRE', nomFichier: '', chemin: '' }])
    setModifOpen(true)
  }

  return (
    <div className="space-y-6">
      <PageHeader
        title="Dossiers employés"
        description="Dossiers administratifs, documents officiels et workflow de demande de modification avec justificatifs."
        actions={
          isRh && (
            <Button onClick={openCreateDossier}>
              <Plus className="h-4 w-4" />
              Nouveau dossier
            </Button>
          )
        }
      />

      <Tabs
        value={tab}
        onChange={setTab}
        tabs={[
          {
            value: 'mon-dossier',
            label: 'Mon dossier',
            icon: <FolderKanban className="h-3.5 w-3.5" />,
          },
          ...(isRh
            ? [
                {
                  value: 'dossiers' as const,
                  label: 'Tous les dossiers',
                  count: allDossiersQuery.data?.length,
                  icon: <FileText className="h-3.5 w-3.5" />,
                },
              ]
            : []),
          {
            value: 'demandes',
            label: 'Demandes de modification',
            count: demandesQuery.data?.length,
            icon: <Paperclip className="h-3.5 w-3.5" />,
          },
        ]}
      />

      {/* TAB 1 : MON DOSSIER */}
      {tab === 'mon-dossier' && (
        <div className="space-y-6">
          {myDossierQuery.isLoading ? (
            <Skeleton className="h-56 w-full" />
          ) : myDossierQuery.isError || !myDossierQuery.data ? (
            <EmptyState
              icon={<FolderKanban className="h-6 w-6" />}
              title="Aucun dossier administratif trouvé"
              description="Votre dossier RH n'a pas encore été créé par le service des Ressources Humaines."
            />
          ) : (
            <div className="grid gap-6 lg:grid-cols-12">
              <Card className="lg:col-span-7">
                <CardHeader className="flex flex-row items-center justify-between border-b border-slate-100">
                  <div>
                    <CardTitle>Informations officielles</CardTitle>
                    <CardDescription>
                      Pour modifier vos données personnelles, soumettez une demande vérifiée par les RH.
                    </CardDescription>
                  </div>
                  <Button size="sm" onClick={() => openSubmitModif(myDossierQuery.data!)}>
                    <Edit3 className="h-3.5 w-3.5" />
                    Demander une modification
                  </Button>
                </CardHeader>
                <CardContent className="grid gap-4 pt-5 sm:grid-cols-2 text-xs">
                  <div className="rounded-xl border border-slate-100 p-3">
                    <p className="text-slate-400">Poste & Contrat</p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {myDossierQuery.data.poste || '—'}{' '}
                      {myDossierQuery.data.typeContrat &&
                        `(${TYPE_CONTRAT_LABEL[myDossierQuery.data.typeContrat]})`}
                    </p>
                  </div>
                  <div className="rounded-xl border border-slate-100 p-3">
                    <p className="text-slate-400">Département</p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {myDossierQuery.data.departement || '—'}
                    </p>
                  </div>
                  <div className="rounded-xl border border-slate-100 p-3">
                    <p className="text-slate-400">Date d'embauche</p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {formatDate(myDossierQuery.data.dateEmbauche)}
                    </p>
                  </div>
                  <div className="rounded-xl border border-slate-100 p-3">
                    <p className="text-slate-400">Date de naissance</p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {formatDate(myDossierQuery.data.dateNaissance)}
                    </p>
                  </div>
                  <div className="rounded-xl border border-slate-100 p-3">
                    <p className="text-slate-400">Téléphone</p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {myDossierQuery.data.telephone || '—'}
                    </p>
                  </div>
                  <div className="rounded-xl border border-slate-100 p-3">
                    <p className="text-slate-400">Adresse</p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {myDossierQuery.data.adresse || '—'}
                    </p>
                  </div>
                  <div className="rounded-xl border border-slate-100 p-3 sm:col-span-2">
                    <p className="text-slate-400">Contact d'urgence</p>
                    <p className="mt-1 text-sm font-semibold text-slate-900">
                      {myDossierQuery.data.contactUrgenceNom || '—'}{' '}
                      {myDossierQuery.data.contactUrgenceTelephone
                        ? `• ${myDossierQuery.data.contactUrgenceTelephone}`
                        : ''}
                    </p>
                  </div>
                </CardContent>
              </Card>

              <Card className="lg:col-span-5">
                <CardHeader className="border-b border-slate-100">
                  <CardTitle>Documents rattachés</CardTitle>
                  <CardDescription>Pièces validées dans votre dossier officiel</CardDescription>
                </CardHeader>
                <CardContent className="pt-4 space-y-2.5">
                  {(documentsQuery.data?.length ?? 0) === 0 ? (
                    <p className="py-8 text-center text-xs text-slate-400">
                      Aucun document archivé pour le moment.
                    </p>
                  ) : (
                    documentsQuery.data!.map((doc) => (
                      <div
                        key={doc.id}
                        className="flex items-center justify-between gap-3 rounded-xl border border-slate-100 bg-slate-50/50 px-3.5 py-2.5"
                      >
                        <div className="min-w-0">
                          <p className="text-xs font-semibold text-slate-900 truncate">
                            {doc.nomFichier}
                          </p>
                          <p className="text-[11px] text-slate-500">
                            {TYPE_DOCUMENT_LABEL[doc.typeDocument]} • {formatDate(doc.dateAjout)}
                          </p>
                        </div>
                        <Badge tone="indigo">{TYPE_DOCUMENT_LABEL[doc.typeDocument]}</Badge>
                      </div>
                    ))
                  )}
                </CardContent>
              </Card>
            </div>
          )}
        </div>
      )}

      {/* TAB 2 : TOUS LES DOSSIERS (RH/DIRECTION) */}
      {tab === 'dossiers' && isRh && (
        <div className="space-y-4">
          <SearchInput
            value={search}
            onChange={setSearch}
            placeholder="Rechercher un dossier par collaborateur, poste ou département…"
            className="max-w-md"
          />

          {allDossiersQuery.isLoading ? (
            <Skeleton className="h-48 w-full" />
          ) : filteredDossiers.length === 0 ? (
            <EmptyState
              icon={<FolderKanban className="h-6 w-6" />}
              title="Aucun dossier"
              description="Créez un dossier administratif pour un collaborateur."
            />
          ) : (
            <TableWrapper>
              <thead>
                <tr>
                  <Th>Collaborateur</Th>
                  <Th>Poste & Département</Th>
                  <Th>Contrat</Th>
                  <Th>Téléphone</Th>
                  <Th>Embauche</Th>
                  <Th className="text-right">Actions</Th>
                </tr>
              </thead>
              <tbody>
                {filteredDossiers.map((d) => (
                  <tr
                    key={d.id}
                    onClick={() => setSelectedDossier(d)}
                    className="cursor-pointer hover:bg-indigo-50/40"
                  >
                    <Td className="font-semibold text-slate-900">
                      {employeMap.get(d.employeId) ?? `Employé #${d.employeId}`}
                    </Td>
                    <Td>
                      <p className="text-slate-800">{d.poste || '—'}</p>
                      <p className="text-xs text-slate-400">{d.departement || '—'}</p>
                    </Td>
                    <Td>
                      {d.typeContrat ? (
                        <Badge tone="indigo">{TYPE_CONTRAT_LABEL[d.typeContrat]}</Badge>
                      ) : (
                        '—'
                      )}
                    </Td>
                    <Td className="text-xs text-slate-600">{d.telephone || '—'}</Td>
                    <Td className="text-xs text-slate-500">{formatDate(d.dateEmbauche)}</Td>
                    <Td className="text-right">
                      <Button
                        size="xs"
                        variant="outline"
                        onClick={(e) => {
                          e.stopPropagation()
                          openEditDossier(d)
                        }}
                      >
                        <Edit3 className="h-3.5 w-3.5" />
                        Modifier
                      </Button>
                    </Td>
                  </tr>
                ))}
              </tbody>
            </TableWrapper>
          )}
        </div>
      )}

      {/* TAB 3 : DEMANDES DE MODIFICATION */}
      {tab === 'demandes' && (
        <div className="space-y-4">
          <div className="flex items-center gap-3">
            <Select
              value={filterStatutDemande}
              onChange={(e) =>
                setFilterStatutDemande(e.target.value as StatutModificationDossier | '')
              }
              className="w-56"
            >
              <option value="">Tous les statuts</option>
              {(Object.keys(STATUT_MODIF_DOSSIER_META) as StatutModificationDossier[]).map((s) => (
                <option key={s} value={s}>
                  {STATUT_MODIF_DOSSIER_META[s].label}
                </option>
              ))}
            </Select>
          </div>

          {demandesQuery.isError && <ErrorAlert message={getErrorMessage(demandesQuery.error)} />}

          {demandesQuery.isLoading ? (
            <Skeleton className="h-48 w-full" />
          ) : (demandesQuery.data?.length ?? 0) === 0 ? (
            <EmptyState
              icon={<Paperclip className="h-6 w-6" />}
              title="Aucune demande de modification"
              description="Les demandes soumises avec justificatifs apparaîtront ici."
            />
          ) : (
            <div className="space-y-3">
              {demandesQuery.data!.map(({ demande, justificatifs }) => {
                const isOwn = demande.employeId === user?.employeId
                return (
                  <Card key={demande.id} className="p-5 space-y-3">
                    <div className="flex flex-col gap-3 sm:flex-row sm:items-start sm:justify-between">
                      <div>
                        <div className="flex flex-wrap items-center gap-2">
                          <span className="text-sm font-semibold text-slate-900">
                            {employeMap.get(demande.employeId) ?? `Employé #${demande.employeId}`}
                          </span>
                          <StatusBadge meta={STATUT_MODIF_DOSSIER_META[demande.statut]} />
                        </div>
                        <p className="mt-1 text-xs text-slate-500">
                          Demande #{demande.id} • Soumise le {formatDate(demande.dateCreation)}
                          {demande.dateDecision && ` • Décision le ${formatDate(demande.dateDecision)}`}
                        </p>
                      </div>

                      <div className="flex flex-wrap gap-1.5">
                        {isOwn && demande.statut === 'COMPLEMENT_DEMANDE' && (
                          <Button
                            size="xs"
                            onClick={() => {
                              setComplementTargetId(demande.id)
                              setComplementMotif('')
                              setComplementJustificatifs([
                                { typeDocument: 'AUTRE', nomFichier: '', chemin: '' },
                              ])
                            }}
                          >
                            <FilePlus2 className="h-3.5 w-3.5" />
                            Fournir le complément
                          </Button>
                        )}
                        {isRh && demande.statut === 'EN_ATTENTE' && (
                          <>
                            <Button
                              size="xs"
                              variant="outline"
                              onClick={() => {
                                setRhComment('')
                                setRhDecision({ demandeId: demande.id, action: 'COMPLEMENT' })
                              }}
                            >
                              <HelpCircle className="h-3.5 w-3.5" />
                              Complément
                            </Button>
                            <Button
                              size="xs"
                              variant="success"
                              onClick={() => {
                                setRhComment('')
                                setRhDecision({ demandeId: demande.id, action: 'VALIDER' })
                              }}
                            >
                              <Check className="h-3.5 w-3.5" />
                              Valider
                            </Button>
                          </>
                        )}
                        {isRh &&
                          (demande.statut === 'EN_ATTENTE' ||
                            demande.statut === 'COMPLEMENT_DEMANDE') && (
                            <Button
                              size="xs"
                              variant="danger"
                              onClick={() => {
                                setRhComment('')
                                setRhDecision({ demandeId: demande.id, action: 'REFUSER' })
                              }}
                            >
                              <X className="h-3.5 w-3.5" />
                              Refuser
                            </Button>
                          )}
                      </div>
                    </div>

                    <p className="text-xs text-slate-700">
                      <strong>Motif :</strong> {demande.motif}
                    </p>

                    <div className="flex flex-wrap gap-2 text-[11px]">
                      {demande.adresse && <Badge tone="slate">Adresse : {demande.adresse}</Badge>}
                      {demande.telephone && <Badge tone="slate">Tél : {demande.telephone}</Badge>}
                      {demande.dateNaissance && (
                        <Badge tone="slate">Naissance : {formatDate(demande.dateNaissance)}</Badge>
                      )}
                      {demande.contactUrgenceNom && (
                        <Badge tone="slate">Urgence : {demande.contactUrgenceNom}</Badge>
                      )}
                      {demande.contactUrgenceTelephone && (
                        <Badge tone="slate">Tél urgence : {demande.contactUrgenceTelephone}</Badge>
                      )}
                    </div>

                    {justificatifs.length > 0 && (
                      <div className="flex flex-wrap gap-2 pt-1">
                        {justificatifs.map((j) => (
                          <Badge key={j.id} tone="indigo">
                            <Paperclip className="h-3 w-3" />
                            {j.nomFichier} ({TYPE_DOCUMENT_LABEL[j.typeDocument]})
                          </Badge>
                        ))}
                      </div>
                    )}

                    {demande.commentaireRh && (
                      <div className="rounded-xl bg-slate-50 px-3.5 py-2 text-xs text-slate-700">
                        <strong>Commentaire RH :</strong> {demande.commentaireRh}
                      </div>
                    )}
                  </Card>
                )
              })}
            </div>
          )}
        </div>
      )}

      {/* Drawer détail dossier RH */}
      <Sheet
        open={!!selectedDossier}
        onClose={() => setSelectedDossier(null)}
        title={
          selectedDossier
            ? employeMap.get(selectedDossier.employeId) ?? `Dossier #${selectedDossier.id}`
            : ''
        }
        description={
          selectedDossier
            ? `${selectedDossier.poste || '—'} • ${selectedDossier.departement || '—'}`
            : undefined
        }
      >
        {selectedDossier && (
          <div className="space-y-6">
            <div className="grid grid-cols-2 gap-3 text-xs">
              <div className="rounded-xl border border-slate-100 p-3">
                <p className="text-slate-400">Adresse</p>
                <p className="mt-1 font-medium text-slate-900">{selectedDossier.adresse || '—'}</p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3">
                <p className="text-slate-400">Téléphone</p>
                <p className="mt-1 font-medium text-slate-900">{selectedDossier.telephone || '—'}</p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3">
                <p className="text-slate-400">Contact urgence</p>
                <p className="mt-1 font-medium text-slate-900">
                  {selectedDossier.contactUrgenceNom || '—'}{' '}
                  {selectedDossier.contactUrgenceTelephone || ''}
                </p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3">
                <p className="text-slate-400">Contrat</p>
                <p className="mt-1 font-medium text-slate-900">
                  {selectedDossier.typeContrat
                    ? TYPE_CONTRAT_LABEL[selectedDossier.typeContrat]
                    : '—'}
                </p>
              </div>
            </div>

            <div className="space-y-3">
              <h4 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
                Documents du dossier
              </h4>
              {(documentsQuery.data ?? []).map((doc) => (
                <div
                  key={doc.id}
                  className="flex items-center justify-between rounded-xl border border-slate-100 px-3.5 py-2.5 text-xs"
                >
                  <div>
                    <p className="font-semibold text-slate-900">{doc.nomFichier}</p>
                    <p className="text-slate-400">
                      {TYPE_DOCUMENT_LABEL[doc.typeDocument]} • {formatDate(doc.dateAjout)}
                    </p>
                  </div>
                  {isRh && (
                    <button
                      type="button"
                      onClick={() =>
                        setDocDeleteTarget({
                          dossierId: selectedDossier.id,
                          docId: doc.id,
                          nom: doc.nomFichier,
                        })
                      }
                      className="rounded p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600 cursor-pointer"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  )}
                </div>
              ))}

              {isRh && (
                <Card className="p-4 bg-slate-50/70 space-y-3">
                  <p className="text-xs font-semibold text-slate-800">Ajouter un document</p>
                  <div className="grid gap-2.5 sm:grid-cols-2">
                    <Select
                      value={docForm.typeDocument}
                      onChange={(e) =>
                        setDocForm((p) => ({
                          ...p,
                          typeDocument: e.target.value as TypeDocument,
                        }))
                      }
                    >
                      {(Object.keys(TYPE_DOCUMENT_LABEL) as TypeDocument[]).map((t) => (
                        <option key={t} value={t}>
                          {TYPE_DOCUMENT_LABEL[t]}
                        </option>
                      ))}
                    </Select>
                    <Input
                      value={docForm.nomFichier}
                      onChange={(e) => setDocForm((p) => ({ ...p, nomFichier: e.target.value }))}
                      placeholder="contrat_signe.pdf"
                    />
                  </div>
                  <Button
                    size="xs"
                    disabled={!docForm.nomFichier.trim()}
                    loading={addDocMutation.isPending}
                    onClick={() => addDocMutation.mutate(selectedDossier.id)}
                  >
                    Ajouter le document
                  </Button>
                </Card>
              )}
            </div>
          </div>
        )}
      </Sheet>

      {/* Modal créer / éditer dossier RH */}
      <Dialog
        open={dossierModalOpen}
        onClose={() => setDossierModalOpen(false)}
        title={editingDossier ? 'Modifier le dossier officiel' : 'Créer un dossier employé'}
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setDossierModalOpen(false)}>
              Annuler
            </Button>
            <Button
              loading={saveDossierMutation.isPending}
              disabled={!dossierForm.employeId}
              onClick={() => saveDossierMutation.mutate()}
            >
              Enregistrer
            </Button>
          </>
        }
      >
        <div className="grid gap-4 sm:grid-cols-2">
          {!editingDossier && (
            <Field label="Collaborateur" required className="sm:col-span-2">
              <Select
                value={dossierForm.employeId}
                onChange={(e) => setDossierForm((p) => ({ ...p, employeId: e.target.value }))}
              >
                <option value="">Sélectionner…</option>
                {(employesQuery.data ?? []).map((emp) => (
                  <option key={emp.id} value={emp.id}>
                    {emp.prenom} {emp.nom} ({emp.matricule})
                  </option>
                ))}
              </Select>
            </Field>
          )}
          <Field label="Poste">
            <Input
              value={dossierForm.poste}
              onChange={(e) => setDossierForm((p) => ({ ...p, poste: e.target.value }))}
            />
          </Field>
          <Field label="Département">
            <Input
              value={dossierForm.departement}
              onChange={(e) => setDossierForm((p) => ({ ...p, departement: e.target.value }))}
              list="dossier-depts"
            />
            <datalist id="dossier-depts">
              {DEPARTEMENTS_SUGGESTIONS.map((d) => (
                <option key={d} value={d} />
              ))}
            </datalist>
          </Field>
          <Field label="Type de contrat">
            <Select
              value={dossierForm.typeContrat}
              onChange={(e) =>
                setDossierForm((p) => ({ ...p, typeContrat: e.target.value as TypeContrat }))
              }
            >
              {(Object.keys(TYPE_CONTRAT_LABEL) as TypeContrat[]).map((c) => (
                <option key={c} value={c}>
                  {TYPE_CONTRAT_LABEL[c]}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Date d'embauche">
            <Input
              type="date"
              value={dossierForm.dateEmbauche}
              onChange={(e) => setDossierForm((p) => ({ ...p, dateEmbauche: e.target.value }))}
            />
          </Field>
          <Field label="Date de naissance">
            <Input
              type="date"
              value={dossierForm.dateNaissance}
              onChange={(e) => setDossierForm((p) => ({ ...p, dateNaissance: e.target.value }))}
            />
          </Field>
          <Field label="Téléphone">
            <Input
              value={dossierForm.telephone}
              onChange={(e) => setDossierForm((p) => ({ ...p, telephone: e.target.value }))}
            />
          </Field>
          <Field label="Adresse" className="sm:col-span-2">
            <Input
              value={dossierForm.adresse}
              onChange={(e) => setDossierForm((p) => ({ ...p, adresse: e.target.value }))}
            />
          </Field>
          <Field label="Contact d'urgence (nom)">
            <Input
              value={dossierForm.contactUrgenceNom}
              onChange={(e) =>
                setDossierForm((p) => ({ ...p, contactUrgenceNom: e.target.value }))
              }
            />
          </Field>
          <Field label="Contact d'urgence (téléphone)">
            <Input
              value={dossierForm.contactUrgenceTelephone}
              onChange={(e) =>
                setDossierForm((p) => ({ ...p, contactUrgenceTelephone: e.target.value }))
              }
            />
          </Field>
        </div>
      </Dialog>

      {/* Modal demande de modification (Employé) */}
      <Dialog
        open={modifOpen}
        onClose={() => setModifOpen(false)}
        title="Soumettre une demande de modification"
        description="Renseignez uniquement les champs à mettre à jour et joignez vos justificatifs."
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setModifOpen(false)}>
              Annuler
            </Button>
            <Button
              loading={submitModifMutation.isPending}
              disabled={!modifForm.motif.trim()}
              onClick={() => submitModifMutation.mutate()}
            >
              Envoyer aux RH
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <div className="grid gap-3 sm:grid-cols-2">
            <Field label="Nouvelle adresse (optionnel)">
              <Input
                value={modifForm.adresse}
                onChange={(e) => setModifForm((p) => ({ ...p, adresse: e.target.value }))}
              />
            </Field>
            <Field label="Nouveau téléphone (optionnel)">
              <Input
                value={modifForm.telephone}
                onChange={(e) => setModifForm((p) => ({ ...p, telephone: e.target.value }))}
              />
            </Field>
            <Field label="Contact d'urgence (nom)">
              <Input
                value={modifForm.contactUrgenceNom}
                onChange={(e) =>
                  setModifForm((p) => ({ ...p, contactUrgenceNom: e.target.value }))
                }
              />
            </Field>
            <Field label="Contact d'urgence (téléphone)">
              <Input
                value={modifForm.contactUrgenceTelephone}
                onChange={(e) =>
                  setModifForm((p) => ({ ...p, contactUrgenceTelephone: e.target.value }))
                }
              />
            </Field>
          </div>
          <Field label="Motif de la demande" required>
            <Textarea
              value={modifForm.motif}
              onChange={(e) => setModifForm((p) => ({ ...p, motif: e.target.value }))}
              placeholder="Ex : Changement d'adresse suite à déménagement"
            />
          </Field>

          <div className="space-y-2">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold text-slate-700">Justificatifs</span>
              <Button
                size="xs"
                variant="outline"
                onClick={() =>
                  setModifJustificatifs((p) => [
                    ...p,
                    { typeDocument: 'AUTRE', nomFichier: '', chemin: '' },
                  ])
                }
              >
                <Plus className="h-3 w-3" />
                Ajouter pièce
              </Button>
            </div>
            {modifJustificatifs.map((j, idx) => (
              <div key={idx} className="grid gap-2 sm:grid-cols-12 items-center">
                <div className="sm:col-span-4">
                  <Select
                    value={j.typeDocument}
                    onChange={(e) => {
                      const next = [...modifJustificatifs]
                      next[idx] = { ...j, typeDocument: e.target.value as TypeDocument }
                      setModifJustificatifs(next)
                    }}
                  >
                    {(Object.keys(TYPE_DOCUMENT_LABEL) as TypeDocument[]).map((t) => (
                      <option key={t} value={t}>
                        {TYPE_DOCUMENT_LABEL[t]}
                      </option>
                    ))}
                  </Select>
                </div>
                <div className="sm:col-span-7">
                  <Input
                    value={j.nomFichier}
                    onChange={(e) => {
                      const next = [...modifJustificatifs]
                      next[idx] = { ...j, nomFichier: e.target.value }
                      setModifJustificatifs(next)
                    }}
                    placeholder="attestation_domicile.pdf"
                  />
                </div>
                <div className="sm:col-span-1 text-right">
                  <button
                    type="button"
                    onClick={() =>
                      setModifJustificatifs((p) => p.filter((_, i) => i !== idx))
                    }
                    className="rounded p-1.5 text-slate-400 hover:text-rose-600 cursor-pointer"
                  >
                    <X className="h-4 w-4" />
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      </Dialog>

      {/* Modal compléter demande */}
      <Dialog
        open={!!complementTargetId}
        onClose={() => setComplementTargetId(null)}
        title="Fournir un complément"
        size="md"
        footer={
          <>
            <Button variant="outline" onClick={() => setComplementTargetId(null)}>
              Annuler
            </Button>
            <Button loading={completeModifMutation.isPending} onClick={() => completeModifMutation.mutate()}>
              Envoyer le complément
            </Button>
          </>
        }
      >
        <div className="space-y-4">
          <Field label="Précision / réponse aux RH">
            <Textarea
              value={complementMotif}
              onChange={(e) => setComplementMotif(e.target.value)}
              placeholder="Voici le document mis à jour…"
            />
          </Field>
          {complementJustificatifs.map((j, idx) => (
            <div key={idx} className="grid gap-2 sm:grid-cols-2">
              <Select
                value={j.typeDocument}
                onChange={(e) => {
                  const next = [...complementJustificatifs]
                  next[idx] = { ...j, typeDocument: e.target.value as TypeDocument }
                  setComplementJustificatifs(next)
                }}
              >
                {(Object.keys(TYPE_DOCUMENT_LABEL) as TypeDocument[]).map((t) => (
                  <option key={t} value={t}>
                    {TYPE_DOCUMENT_LABEL[t]}
                  </option>
                ))}
              </Select>
              <Input
                value={j.nomFichier}
                onChange={(e) => {
                  const next = [...complementJustificatifs]
                  next[idx] = { ...j, nomFichier: e.target.value }
                  setComplementJustificatifs(next)
                }}
                placeholder="piece_complementaire.pdf"
              />
            </div>
          ))}
        </div>
      </Dialog>

      {/* Modal décision RH */}
      <Dialog
        open={!!rhDecision}
        onClose={() => setRhDecision(null)}
        title={
          rhDecision?.action === 'VALIDER'
            ? 'Valider et appliquer au dossier officiel'
            : rhDecision?.action === 'COMPLEMENT'
              ? 'Demander un complément'
              : 'Refuser la demande'
        }
        size="sm"
        footer={
          <>
            <Button variant="outline" onClick={() => setRhDecision(null)}>
              Annuler
            </Button>
            <Button
              variant={
                rhDecision?.action === 'VALIDER'
                  ? 'success'
                  : rhDecision?.action === 'REFUSER'
                    ? 'danger'
                    : 'primary'
              }
              loading={rhDecisionMutation.isPending}
              onClick={() => rhDecisionMutation.mutate()}
            >
              Confirmer
            </Button>
          </>
        }
      >
        <Field
          label={rhDecision?.action === 'VALIDER' ? 'Commentaire (facultatif)' : 'Commentaire obligatoire'}
          required={rhDecision?.action !== 'VALIDER'}
        >
          <Textarea value={rhComment} onChange={(e) => setRhComment(e.target.value)} />
        </Field>
      </Dialog>

      {/* Suppression document */}
      <ConfirmDialog
        open={!!docDeleteTarget}
        onClose={() => setDocDeleteTarget(null)}
        onConfirm={() =>
          docDeleteTarget &&
          deleteDocMutation.mutate({
            dossierId: docDeleteTarget.dossierId,
            docId: docDeleteTarget.docId,
          })
        }
        title="Supprimer ce document ?"
        message={docDeleteTarget ? `Le fichier ${docDeleteTarget.nom} sera retiré du dossier.` : ''}
        confirmLabel="Supprimer"
        loading={deleteDocMutation.isPending}
      />
    </div>
  )
}
