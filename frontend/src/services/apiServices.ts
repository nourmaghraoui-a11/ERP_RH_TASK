import { api } from '@/lib/api'
import type {
  AuthUserResponse,
  BudgetFormationResponse,
  BulletinPaieResponse,
  CandidatRequest,
  CandidatResponse,
  CandidatureRequest,
  CandidatureResponse,
  ComplementDossierRequest,
  DashboardResponse,
  DemandeCongeRequest,
  DemandeCongeResponse,
  DemandeModificationRequest,
  DemandeModificationResponse,
  DocumentEmployeResponse,
  DocumentRequest,
  DossierEmployeResponse,
  DossierRequest,
  EmbaucheRequest,
  EmbaucheResponse,
  EmployeRequest,
  EmployeResponse,
  EntretienRequest,
  EntretienResponse,
  EvaluationEntretienRequest,
  EvaluationPeriodeEssaiRequest,
  FormationRequest,
  FormationResponse,
  GenererBulletinRequest,
  InscriptionFormationResponse,
  JournalEchangeResponse,
  LigneFraisRequest,
  LoginRequest,
  LoginResponse,
  LotPaieRequest,
  LotPaieResponse,
  ModuleSimule,
  NoteFraisRequest,
  NoteFraisResponse,
  NoteFraisResumeResponse,
  OffreEmploiRequest,
  OffreEmploiResponse,
  ParcoursIntegrationRequest,
  ParcoursIntegrationResponse,
  ProfilSalarialRequest,
  ProfilSalarialResponse,
  ProgressionIntegrationResponse,
  ProjetSimule,
  SoldeCongeResponse,
  StatutCandidature,
  StatutConge,
  StatutEchange,
  StatutEmploye,
  StatutIntegration,
  StatutModificationDossier,
  StatutNoteFrais,
  StatutOffre,
  StatutTache,
  SynthesePaieResponse,
  TacheIntegrationRequest,
  TacheIntegrationResponse,
  StatutBulletin,
} from '@/types/api'

export const authService = {
  login: async (data: LoginRequest) =>
    (await api.post<LoginResponse>('/api/auth/login', data)).data,
  me: async () => (await api.get<AuthUserResponse>('/api/auth/me')).data,
}

export const dashboardService = {
  getStats: async () => (await api.get<DashboardResponse>('/api/dashboard')).data,
}

export const employeService = {
  list: async (params?: { departement?: string; statut?: StatutEmploye }) =>
    (await api.get<EmployeResponse[]>('/api/employes', { params })).data,
  get: async (id: number) => (await api.get<EmployeResponse>(`/api/employes/${id}`)).data,
  create: async (data: EmployeRequest) =>
    (await api.post<EmployeResponse>('/api/employes', data)).data,
  update: async (id: number, data: EmployeRequest) =>
    (await api.put<EmployeResponse>(`/api/employes/${id}`, data)).data,
  changeStatus: async (id: number, statut: StatutEmploye) =>
    (await api.put<EmployeResponse>(`/api/employes/${id}/statut`, null, { params: { statut } }))
      .data,
}

export const congeService = {
  list: async (params?: { employeId?: number; statut?: StatutConge }) =>
    (await api.get<DemandeCongeResponse[]>('/api/conges', { params })).data,
  get: async (id: number) => (await api.get<DemandeCongeResponse>(`/api/conges/${id}`)).data,
  create: async (data: DemandeCongeRequest) =>
    (await api.post<DemandeCongeResponse>('/api/conges', data)).data,
  approve: async (id: number, commentaire?: string) =>
    (await api.put<DemandeCongeResponse>(`/api/conges/${id}/approuver`, { commentaire })).data,
  refuse: async (id: number, commentaire?: string) =>
    (await api.put<DemandeCongeResponse>(`/api/conges/${id}/refuser`, { commentaire })).data,
  cancel: async (id: number) =>
    (await api.put<DemandeCongeResponse>(`/api/conges/${id}/annuler`)).data,
  solde: async (employeId: number, annee?: number) =>
    (await api.get<SoldeCongeResponse>(`/api/conges/solde/${employeId}`, { params: { annee } }))
      .data,
}

export const dossierService = {
  list: async () => (await api.get<DossierEmployeResponse[]>('/api/dossiers')).data,
  get: async (id: number) => (await api.get<DossierEmployeResponse>(`/api/dossiers/${id}`)).data,
  getByEmploye: async (employeId: number) =>
    (await api.get<DossierEmployeResponse>(`/api/dossiers/employe/${employeId}`)).data,
  create: async (data: DossierRequest) =>
    (await api.post<DossierEmployeResponse>('/api/dossiers', data)).data,
  update: async (id: number, data: DossierRequest) =>
    (await api.put<DossierEmployeResponse>(`/api/dossiers/${id}`, data)).data,
  listDocuments: async (dossierId: number) =>
    (await api.get<DocumentEmployeResponse[]>(`/api/dossiers/${dossierId}/documents`)).data,
  addDocument: async (dossierId: number, data: DocumentRequest) =>
    (await api.post<DocumentEmployeResponse>(`/api/dossiers/${dossierId}/documents`, data)).data,
  deleteDocument: async (dossierId: number, documentId: number) =>
    api.delete(`/api/dossiers/${dossierId}/documents/${documentId}`),
  listDemandes: async (params?: { employeId?: number; statut?: StatutModificationDossier }) =>
    (
      await api.get<DemandeModificationResponse[]>('/api/dossiers/demandes-modification', {
        params,
      })
    ).data,
  listDemandesByDossier: async (dossierId: number) =>
    (
      await api.get<DemandeModificationResponse[]>(
        `/api/dossiers/${dossierId}/demandes-modification`
      )
    ).data,
  submitDemande: async (dossierId: number, data: DemandeModificationRequest) =>
    (
      await api.post<DemandeModificationResponse>(
        `/api/dossiers/${dossierId}/demandes-modification`,
        data
      )
    ).data,
  requestComplement: async (demandeId: number, commentaire: string) =>
    (
      await api.put<DemandeModificationResponse>(
        `/api/dossiers/demandes-modification/${demandeId}/demander-complement`,
        { commentaire }
      )
    ).data,
  completeDemande: async (demandeId: number, data: ComplementDossierRequest) =>
    (
      await api.put<DemandeModificationResponse>(
        `/api/dossiers/demandes-modification/${demandeId}/completer`,
        data
      )
    ).data,
  validateDemande: async (demandeId: number, commentaire?: string) =>
    (
      await api.put<DemandeModificationResponse>(
        `/api/dossiers/demandes-modification/${demandeId}/valider`,
        { commentaire }
      )
    ).data,
  refuseDemande: async (demandeId: number, commentaire: string) =>
    (
      await api.put<DemandeModificationResponse>(
        `/api/dossiers/demandes-modification/${demandeId}/refuser`,
        { commentaire }
      )
    ).data,
}

export const formationService = {
  list: async () => (await api.get<FormationResponse[]>('/api/formations')).data,
  get: async (id: number) => (await api.get<FormationResponse>(`/api/formations/${id}`)).data,
  create: async (data: FormationRequest) =>
    (await api.post<FormationResponse>('/api/formations', data)).data,
  update: async (id: number, data: FormationRequest) =>
    (await api.put<FormationResponse>(`/api/formations/${id}`, data)).data,
  remove: async (id: number) => api.delete(`/api/formations/${id}`),
  requestEnrollment: async (formationId: number, motif?: string) =>
    (
      await api.post<InscriptionFormationResponse>(`/api/formations/${formationId}/demandes`, {
        motif,
      })
    ).data,
  listInscriptions: async (formationId: number) =>
    (await api.get<InscriptionFormationResponse[]>(`/api/formations/${formationId}/inscriptions`))
      .data,
  listByEmploye: async (employeId: number) =>
    (
      await api.get<InscriptionFormationResponse[]>(
        `/api/formations/employe/${employeId}/inscriptions`
      )
    ).data,
  validateManager: async (inscriptionId: number, commentaire?: string) =>
    (
      await api.put<InscriptionFormationResponse>(
        `/api/formations/inscriptions/${inscriptionId}/valider-manager`,
        { commentaire }
      )
    ).data,
  refuse: async (inscriptionId: number, commentaire: string) =>
    (
      await api.put<InscriptionFormationResponse>(
        `/api/formations/inscriptions/${inscriptionId}/refuser`,
        { commentaire }
      )
    ).data,
  enrollFinal: async (inscriptionId: number) =>
    (
      await api.put<InscriptionFormationResponse>(
        `/api/formations/inscriptions/${inscriptionId}/inscrire`
      )
    ).data,
  finish: async (inscriptionId: number) =>
    (
      await api.put<InscriptionFormationResponse>(
        `/api/formations/inscriptions/${inscriptionId}/terminer`
      )
    ).data,
  cancel: async (inscriptionId: number) =>
    (
      await api.put<InscriptionFormationResponse>(
        `/api/formations/inscriptions/${inscriptionId}/annuler`
      )
    ).data,
}

export const integrationService = {
  list: async (statut?: StatutIntegration) =>
    (await api.get<ParcoursIntegrationResponse[]>('/api/integrations', { params: { statut } }))
      .data,
  get: async (id: number) =>
    (await api.get<ParcoursIntegrationResponse>(`/api/integrations/${id}`)).data,
  getByEmploye: async (employeId: number) =>
    (await api.get<ParcoursIntegrationResponse>(`/api/integrations/employe/${employeId}`)).data,
  start: async (data: ParcoursIntegrationRequest) =>
    (await api.post<ParcoursIntegrationResponse>('/api/integrations', data)).data,
  progress: async (id: number) =>
    (await api.get<ProgressionIntegrationResponse>(`/api/integrations/${id}/progression`)).data,
  listTasks: async (id: number) =>
    (await api.get<TacheIntegrationResponse[]>(`/api/integrations/${id}/taches`)).data,
  addTask: async (id: number, data: TacheIntegrationRequest) =>
    (await api.post<TacheIntegrationResponse>(`/api/integrations/${id}/taches`, data)).data,
  changeTaskStatus: async (id: number, tacheId: number, statut: StatutTache) =>
    (
      await api.put<TacheIntegrationResponse>(
        `/api/integrations/${id}/taches/${tacheId}/statut`,
        null,
        { params: { statut } }
      )
    ).data,
  evaluateProbation: async (id: number, data: EvaluationPeriodeEssaiRequest) =>
    (
      await api.put<ParcoursIntegrationResponse>(
        `/api/integrations/${id}/evaluer-essai`,
        data
      )
    ).data,
  finish: async (id: number, commentaire?: string) =>
    (
      await api.put<ParcoursIntegrationResponse>(`/api/integrations/${id}/terminer`, null, {
        params: { commentaire },
      })
    ).data,
  cancel: async (id: number, commentaire?: string) =>
    (
      await api.put<ParcoursIntegrationResponse>(`/api/integrations/${id}/annuler`, null, {
        params: { commentaire },
      })
    ).data,
}

export const recrutementService = {
  listOffres: async (params?: { departement?: string; statut?: StatutOffre }) =>
    (await api.get<OffreEmploiResponse[]>('/api/recrutement/offres', { params })).data,
  createOffre: async (data: OffreEmploiRequest) =>
    (await api.post<OffreEmploiResponse>('/api/recrutement/offres', data)).data,
  updateOffre: async (id: number, data: OffreEmploiRequest) =>
    (await api.put<OffreEmploiResponse>(`/api/recrutement/offres/${id}`, data)).data,
  submitOffre: async (id: number) =>
    (await api.put<OffreEmploiResponse>(`/api/recrutement/offres/${id}/soumettre`)).data,
  approveOffre: async (id: number, commentaire?: string) =>
    (await api.put<OffreEmploiResponse>(`/api/recrutement/offres/${id}/approuver`, { commentaire }))
      .data,
  rejectOffre: async (id: number, commentaire: string) =>
    (await api.put<OffreEmploiResponse>(`/api/recrutement/offres/${id}/rejeter`, { commentaire }))
      .data,
  publishOffre: async (id: number) =>
    (await api.put<OffreEmploiResponse>(`/api/recrutement/offres/${id}/publier`)).data,
  closeOffre: async (id: number) =>
    (await api.put<OffreEmploiResponse>(`/api/recrutement/offres/${id}/fermer`)).data,
  listCandidats: async () =>
    (await api.get<CandidatResponse[]>('/api/recrutement/candidats')).data,
  createCandidat: async (data: CandidatRequest) =>
    (await api.post<CandidatResponse>('/api/recrutement/candidats', data)).data,
  listCandidaturesOffre: async (offreId: number, statut?: StatutCandidature) =>
    (
      await api.get<CandidatureResponse[]>(`/api/recrutement/offres/${offreId}/candidatures`, {
        params: { statut },
      })
    ).data,
  listCandidaturesCandidat: async (candidatId: number) =>
    (
      await api.get<CandidatureResponse[]>(
        `/api/recrutement/candidats/${candidatId}/candidatures`
      )
    ).data,
  apply: async (offreId: number, data: CandidatureRequest) =>
    (
      await api.post<CandidatureResponse>(
        `/api/recrutement/offres/${offreId}/candidatures`,
        data
      )
    ).data,
  changeCandidatureStatus: async (
    id: number,
    statut: StatutCandidature,
    commentaire?: string
  ) =>
    (
      await api.put<CandidatureResponse>(`/api/recrutement/candidatures/${id}/statut`, null, {
        params: { statut, commentaire },
      })
    ).data,
  hire: async (id: number, data: EmbaucheRequest) =>
    (await api.post<EmbaucheResponse>(`/api/recrutement/candidatures/${id}/embaucher`, data))
      .data,
  listEntretiens: async (candidatureId: number) =>
    (await api.get<EntretienResponse[]>(`/api/recrutement/candidatures/${candidatureId}/entretiens`))
      .data,
  scheduleEntretien: async (candidatureId: number, data: EntretienRequest) =>
    (
      await api.post<EntretienResponse>(
        `/api/recrutement/candidatures/${candidatureId}/entretiens`,
        data
      )
    ).data,
  evaluateEntretien: async (id: number, data: EvaluationEntretienRequest) =>
    (await api.put<EntretienResponse>(`/api/recrutement/entretiens/${id}/evaluer`, data)).data,
  cancelEntretien: async (id: number) =>
    (await api.put<EntretienResponse>(`/api/recrutement/entretiens/${id}/annuler`)).data,
}

export const fraisService = {
  list: async (params?: { employeId?: number; statut?: StatutNoteFrais }) =>
    (await api.get<NoteFraisResumeResponse[]>('/api/frais', { params })).data,
  get: async (id: number) => (await api.get<NoteFraisResponse>(`/api/frais/${id}`)).data,
  create: async (data: NoteFraisRequest) =>
    (await api.post<NoteFraisResponse>('/api/frais', data)).data,
  addLine: async (id: number, data: LigneFraisRequest) =>
    (await api.post<NoteFraisResponse>(`/api/frais/${id}/lignes`, data)).data,
  removeLine: async (id: number, ligneId: number) =>
    (await api.delete<NoteFraisResponse>(`/api/frais/${id}/lignes/${ligneId}`)).data,
  submit: async (id: number) =>
    (await api.put<NoteFraisResponse>(`/api/frais/${id}/soumettre`)).data,
  approve: async (id: number, decideurId: number, commentaire?: string) =>
    (await api.put<NoteFraisResponse>(`/api/frais/${id}/approuver`, { decideurId, commentaire }))
      .data,
  refuse: async (id: number, decideurId: number, commentaire: string) =>
    (await api.put<NoteFraisResponse>(`/api/frais/${id}/refuser`, { decideurId, commentaire }))
      .data,
  validateAccounting: async (id: number, decideurId: number, commentaire?: string) =>
    (
      await api.put<NoteFraisResponse>(`/api/frais/${id}/valider-comptabilite`, {
        decideurId,
        commentaire,
      })
    ).data,
  cancel: async (id: number) =>
    (await api.put<NoteFraisResponse>(`/api/frais/${id}/annuler`)).data,
}

export const paieService = {
  getProfil: async (employeId: number) =>
    (await api.get<ProfilSalarialResponse>(`/api/paie/profils/${employeId}`)).data,
  saveProfil: async (data: ProfilSalarialRequest) =>
    (await api.put<ProfilSalarialResponse>('/api/paie/profils', data)).data,
  listBulletins: async (params?: {
    employeId?: number
    annee?: number
    mois?: number
    statut?: StatutBulletin
  }) => (await api.get<BulletinPaieResponse[]>('/api/paie/bulletins', { params })).data,
  getBulletin: async (id: number) =>
    (await api.get<BulletinPaieResponse>(`/api/paie/bulletins/${id}`)).data,
  generate: async (data: GenererBulletinRequest) =>
    (await api.post<BulletinPaieResponse>('/api/paie/bulletins', data)).data,
  generateLot: async (data: LotPaieRequest) =>
    (await api.post<LotPaieResponse>('/api/paie/bulletins/lot', data)).data,
  sendToCorrection: async (id: number, commentaire: string) =>
    (await api.put<BulletinPaieResponse>(`/api/paie/bulletins/${id}/a-corriger`, { commentaire }))
      .data,
  correctAndRegenerate: async (id: number, primeExceptionnelle?: number) =>
    (
      await api.put<BulletinPaieResponse>(`/api/paie/bulletins/${id}/corriger`, null, {
        params: { primeExceptionnelle },
      })
    ).data,
  validate: async (id: number) =>
    (await api.put<BulletinPaieResponse>(`/api/paie/bulletins/${id}/valider`)).data,
  pay: async (id: number) =>
    (await api.put<BulletinPaieResponse>(`/api/paie/bulletins/${id}/payer`)).data,
  remove: async (id: number) => api.delete(`/api/paie/bulletins/${id}`),
  synthese: async (annee: number, mois: number) =>
    (await api.get<SynthesePaieResponse>('/api/paie/synthese', { params: { annee, mois } })).data,
}

export const simulationService = {
  journal: async (params?: { module?: ModuleSimule; statut?: StatutEchange; limite?: number }) =>
    (await api.get<JournalEchangeResponse[]>('/api/simulation/journal', { params })).data,
  projets: async () => (await api.get<ProjetSimule[]>('/api/simulation/projets')).data,
  getBudgetFormation: async (annee: number) =>
    (await api.get<BudgetFormationResponse>(`/api/simulation/budgets-formation/${annee}`)).data,
  setBudgetFormation: async (annee: number, montantAlloue: number) =>
    (
      await api.put<BudgetFormationResponse>(`/api/simulation/budgets-formation/${annee}`, {
        montantAlloue,
      })
    ).data,
}
