// Types strictement alignés avec les DTO et Enums du backend Spring Boot ERP RH

export type RoleEmploye = 'EMPLOYE' | 'MANAGER' | 'RH' | 'DIRECTION' | 'COMPTABILITE'
export type StatutEmploye = 'EN_INTEGRATION' | 'ACTIF' | 'SUSPENDU' | 'INACTIF'
export type TypeContrat = 'CDI' | 'CDD' | 'STAGE' | 'FREELANCE'
export type TypeDocument = 'CONTRAT' | 'PIECE_IDENTITE' | 'DIPLOME' | 'CERTIFICAT_MEDICAL' | 'AUTRE'
export type TypeConge = 'ANNUEL' | 'MALADIE' | 'SANS_SOLDE' | 'MATERNITE'
export type StatutConge = 'EN_ATTENTE' | 'APPROUVE' | 'REFUSE' | 'ANNULE'
export type StatutModificationDossier = 'EN_ATTENTE' | 'COMPLEMENT_DEMANDE' | 'VALIDEE' | 'REFUSEE'
export type StatutInscription = 'DEMANDEE' | 'VALIDEE_MANAGER' | 'INSCRIT' | 'TERMINE' | 'REFUSEE' | 'ANNULE'
export type StatutIntegration = 'EN_COURS' | 'TERMINE' | 'NON_CONFIRME' | 'ANNULE'
export type StatutTache = 'A_FAIRE' | 'EN_COURS' | 'TERMINEE' | 'IGNOREE'
export type CategorieTache = 'ADMINISTRATIF' | 'INFORMATIQUE' | 'MATERIEL' | 'FORMATION' | 'EQUIPE'
export type DecisionPeriodeEssai = 'VALIDEE' | 'NON_VALIDEE'
export type StatutOffre = 'BROUILLON' | 'SOUMISE' | 'APPROUVEE' | 'REJETEE' | 'PUBLIEE' | 'SUSPENDUE' | 'POURVUE' | 'FERMEE'
export type StatutCandidature =
  | 'RECUE'
  | 'PRESELECTIONNEE'
  | 'ENTRETIEN'
  | 'OFFRE_ENVOYEE'
  | 'OFFRE_ACCEPTEE'
  | 'OFFRE_REFUSEE'
  | 'CONTRAT_SIGNE'
  | 'EMBAUCHEE'
  | 'REFUSEE'
  | 'RETIREE'
export type TypeEntretien = 'TELEPHONIQUE' | 'TECHNIQUE' | 'RH' | 'MANAGER' | 'FINAL'
export type StatutEntretien = 'PLANIFIE' | 'REALISE' | 'ANNULE'
export type StatutNoteFrais = 'BROUILLON' | 'SOUMISE' | 'APPROUVEE' | 'REFUSEE' | 'VALIDEE' | 'REMBOURSEE' | 'ANNULEE'
export type CategorieFrais = 'TRANSPORT' | 'HEBERGEMENT' | 'RESTAURATION' | 'FOURNITURES' | 'TELECOM' | 'AUTRE'
export type StatutBulletin = 'BROUILLON' | 'A_CORRIGER' | 'VALIDE' | 'PAYE'
export type ModuleSimule = 'COMPTABILITE' | 'GESTION_PROJET' | 'BANQUE'
export type SensEchange = 'ENVOI' | 'RECEPTION'
export type StatutEchange = 'SUCCES' | 'ECHEC'

// Auth
export interface LoginRequest {
  email: string
  motDePasse: string
}

export interface LoginResponse {
  token: string
  type: string
  expiresInMs: number
  employeId: number
  email: string
  nom: string
  prenom: string
  role: RoleEmploye
}

export interface AuthUserResponse {
  employeId: number
  email: string
  nom: string
  prenom: string
  role: RoleEmploye
}

// Dashboard
export interface DashboardResponse {
  congesParStatut: Record<StatutConge, number>
  totalDossiers: number
  totalFormations: number
  inscriptionsParStatut: Record<StatutInscription, number>
}

// Employes
export interface EmployeResponse {
  id: number
  matricule: string
  nom: string
  prenom: string
  email: string
  telephone: string | null
  poste: string
  departement: string
  dateEmbauche: string
  managerId: number | null
  role: RoleEmploye
  statut: StatutEmploye
  dateCreation: string
}

export interface EmployeRequest {
  matricule?: string | null
  nom: string
  prenom: string
  email: string
  telephone?: string | null
  poste: string
  departement: string
  dateEmbauche: string
  managerId?: number | null
  role?: RoleEmploye | null
  statut?: StatutEmploye | null
  motDePasse?: string | null
}

// Conges
export interface DemandeCongeResponse {
  id: number
  employeId: number
  typeConge: TypeConge
  dateDebut: string
  dateFin: string
  motif: string | null
  statut: StatutConge
  dateDemande: string
  commentaireManager: string | null
}

export interface DemandeCongeRequest {
  employeId: number
  typeConge: TypeConge
  dateDebut: string
  dateFin: string
  motif?: string | null
}

export interface SoldeCongeResponse {
  employeId: number
  annee: number
  joursAcquis: number
  joursPris: number
  joursRestants: number
}

// Dossier employe
export interface DossierEmployeResponse {
  id: number
  employeId: number
  dateNaissance: string | null
  adresse: string | null
  telephone: string | null
  contactUrgenceNom: string | null
  contactUrgenceTelephone: string | null
  poste: string | null
  departement: string | null
  dateEmbauche: string | null
  typeContrat: TypeContrat | null
}

export interface DossierRequest {
  employeId: number
  dateNaissance?: string | null
  adresse?: string | null
  telephone?: string | null
  contactUrgenceNom?: string | null
  contactUrgenceTelephone?: string | null
  poste?: string | null
  departement?: string | null
  dateEmbauche?: string | null
  typeContrat?: TypeContrat | null
}

export interface DocumentEmployeResponse {
  id: number
  dossierId: number
  typeDocument: TypeDocument
  nomFichier: string
  dateAjout: string
}

export interface DocumentRequest {
  typeDocument: TypeDocument
  nomFichier: string
  chemin?: string | null
}

export interface DemandeModificationDossierResponse {
  id: number
  dossierId: number
  employeId: number
  dateNaissance: string | null
  adresse: string | null
  telephone: string | null
  contactUrgenceNom: string | null
  contactUrgenceTelephone: string | null
  motif: string
  statut: StatutModificationDossier
  commentaireRh: string | null
  dateCreation: string
  dateDecision: string | null
}

export interface JustificatifModificationDossierResponse {
  id: number
  demandeId: number
  typeDocument: TypeDocument
  nomFichier: string
  dateAjout: string
}

export interface DemandeModificationResponse {
  demande: DemandeModificationDossierResponse
  justificatifs: JustificatifModificationDossierResponse[]
}

export interface DemandeModificationRequest {
  dateNaissance?: string | null
  adresse?: string | null
  telephone?: string | null
  contactUrgenceNom?: string | null
  contactUrgenceTelephone?: string | null
  motif: string
  justificatifs?: DocumentRequest[]
}

export interface ComplementDossierRequest {
  motifComplement?: string | null
  justificatifs?: DocumentRequest[]
}

// Formations
export interface FormationResponse {
  id: number
  titre: string
  description: string | null
  dateDebut: string
  dateFin: string
  dureeHeures: number
  placesMax: number
  cout: number
  actif: boolean
}

export interface FormationRequest {
  titre: string
  description?: string | null
  dateDebut: string
  dateFin: string
  dureeHeures: number
  placesMax: number
  cout?: number | null
}

export interface InscriptionFormationResponse {
  id: number
  formationId: number
  employeId: number
  statut: StatutInscription
  dateInscription: string
  motifDemande: string | null
  commentaireDecision: string | null
  dateDecision: string | null
  referenceBudget: string | null
}

// Integration
export interface ParcoursIntegrationResponse {
  id: number
  employeId: number
  tuteurId: number | null
  dateDebut: string
  dateFinPrevue: string
  dateFinReelle: string | null
  statut: StatutIntegration
  commentaire: string | null
  decisionPeriodeEssai: DecisionPeriodeEssai | null
  dateEvaluationEssai: string | null
  commentaireEvaluation: string | null
}

export interface ParcoursIntegrationRequest {
  employeId: number
  tuteurId?: number | null
  dateDebut: string
  dateFinPrevue: string
  commentaire?: string | null
  genererTachesParDefaut?: boolean
}

export interface TacheIntegrationResponse {
  id: number
  parcoursId: number
  titre: string
  description: string | null
  categorie: CategorieTache
  responsableId: number | null
  dateEcheance: string | null
  statut: StatutTache
  obligatoire: boolean
  dateCompletion: string | null
}

export interface TacheIntegrationRequest {
  titre: string
  description?: string | null
  categorie: CategorieTache
  responsableId?: number | null
  dateEcheance?: string | null
  obligatoire?: boolean
}

export interface ProgressionIntegrationResponse {
  parcoursId: number
  employeId: number
  statut: StatutIntegration
  totalTaches: number
  tachesTerminees: number
  tachesObligatoiresRestantes: number
  pourcentage: number
}

export interface EvaluationPeriodeEssaiRequest {
  decision: DecisionPeriodeEssai
  commentaire?: string | null
}

// Recrutement
export interface OffreEmploiResponse {
  id: number
  titre: string
  description: string
  poste: string
  departement: string
  typeContrat: TypeContrat
  lieu: string | null
  salaireMin: number | null
  salaireMax: number | null
  nombrePostes: number
  statut: StatutOffre
  responsableId: number | null
  datePublication: string | null
  dateCloture: string | null
  dateCreation: string
  commentaireDirection: string | null
  dateSoumission: string | null
  dateDecisionDirection: string | null
}

export interface OffreEmploiRequest {
  titre: string
  description: string
  poste: string
  departement: string
  typeContrat: TypeContrat
  lieu?: string | null
  salaireMin?: number | null
  salaireMax?: number | null
  nombrePostes?: number | null
  responsableId?: number | null
  dateCloture?: string | null
}

export interface CandidatResponse {
  id: number
  nom: string
  prenom: string
  email: string
  telephone: string | null
  cvUrl: string | null
  linkedinUrl: string | null
  competences: string | null
  dateCreation: string
}

export interface CandidatRequest {
  nom: string
  prenom: string
  email: string
  telephone?: string | null
  cvUrl?: string | null
  linkedinUrl?: string | null
  competences?: string | null
}

export interface CandidatureResponse {
  id: number
  offreId: number
  candidatId: number
  statut: StatutCandidature
  lettreMotivation: string | null
  commentaireRh: string | null
  dateCandidature: string
}

export interface CandidatureRequest {
  candidatId: number
  lettreMotivation?: string | null
}

export interface EntretienResponse {
  id: number
  candidatureId: number
  dateHeure: string
  typeEntretien: TypeEntretien
  evaluateurId: number | null
  lieuOuLien: string | null
  statut: StatutEntretien
  note: number | null
  compteRendu: string | null
}

export interface EntretienRequest {
  dateHeure: string
  typeEntretien: TypeEntretien
  evaluateurId?: number | null
  lieuOuLien?: string | null
}

export interface EvaluationEntretienRequest {
  note?: number | null
  compteRendu?: string | null
}

export interface EmbaucheRequest {
  dateEmbauche: string
  emailProfessionnel?: string | null
  managerId?: number | null
  role?: RoleEmploye | null
  demarrerIntegration?: boolean
  tuteurIntegrationId?: number | null
  dureeIntegrationJours?: number | null
}

export interface EmbaucheResponse {
  candidature: CandidatureResponse
  employe: EmployeResponse
  dossier: DossierEmployeResponse
  integration: ParcoursIntegrationResponse | null
}

// Frais
export interface NoteFraisResumeResponse {
  id: number
  employeId: number
  titre: string
  statut: StatutNoteFrais
  montantTotal: number
  dateCreation: string
  dateSoumission: string | null
  dateDecision: string | null
  commentaireDecision: string | null
  dateValidation: string | null
  referenceComptable: string | null
  bulletinPaieId: number | null
  dateRemboursement: string | null
}

export interface LigneFraisResponse {
  id: number
  noteFraisId: number
  dateDepense: string
  categorie: CategorieFrais
  description: string
  montant: number
  codeProjet: string | null
  justificatif: string | null
}

export interface NoteFraisResponse {
  note: NoteFraisResumeResponse
  lignes: LigneFraisResponse[]
}

export interface NoteFraisRequest {
  employeId: number
  titre: string
}

export interface LigneFraisRequest {
  dateDepense: string
  categorie: CategorieFrais
  description: string
  montant: number
  codeProjet?: string | null
  justificatif?: string | null
}

// Paie
export interface ProfilSalarialResponse {
  id: number
  employeId: number
  salaireBrutBase: number
  primesFixes: number
  chefDeFamille: boolean
  nombreEnfants: number
}

export interface ProfilSalarialRequest {
  employeId: number
  salaireBrutBase: number
  primesFixes?: number | null
  chefDeFamille?: boolean
  nombreEnfants?: number | null
}

export interface BulletinPaieResponse {
  id: number
  employeId: number
  annee: number
  mois: number
  salaireBase: number
  primesFixes: number
  primeExceptionnelle: number
  joursAbsenceNonPayee: number
  retenueAbsence: number
  salaireBrut: number
  cnssSalarie: number
  irpp: number
  css: number
  remboursementFrais: number
  netAPayer: number
  chargesPatronales: number
  coutEmployeur: number
  statut: StatutBulletin
  referenceComptable: string | null
  referenceVirement: string | null
  dateGeneration: string
  datePaiement: string | null
  commentaireCorrection: string | null
}

export interface GenererBulletinRequest {
  employeId: number
  annee: number
  mois: number
  primeExceptionnelle?: number | null
}

export interface LotPaieRequest {
  annee: number
  mois: number
}

export interface LotPaieResponse {
  annee: number
  mois: number
  bulletinsGeneres: number
  ignores: string[]
}

export interface SynthesePaieResponse {
  annee: number
  mois: number
  nombreBulletins: number
  masseSalarialeBrute: number
  totalCnssSalarie: number
  totalIrpp: number
  totalCss: number
  totalRemboursementsFrais: number
  totalNetAPayer: number
  totalChargesPatronales: number
  coutTotalEmployeur: number
}

// Simulation
export interface ProjetSimule {
  code: string
  nom: string
  actif: boolean
}

export interface JournalEchangeResponse {
  id: number
  module: ModuleSimule
  sens: SensEchange
  operation: string
  reference: string | null
  contenu: string | null
  statut: StatutEchange
  messageErreur: string | null
  dateEchange: string
}

export interface BudgetFormationResponse {
  annee: number
  montantAlloue: number
  montantEngage: number
  montantDisponible: number
}
