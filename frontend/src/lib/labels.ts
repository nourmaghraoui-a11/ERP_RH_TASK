import type {
  CategorieFrais,
  CategorieTache,
  RoleEmploye,
  StatutBulletin,
  StatutCandidature,
  StatutConge,
  StatutEchange,
  StatutEmploye,
  StatutEntretien,
  StatutInscription,
  StatutIntegration,
  StatutModificationDossier,
  StatutNoteFrais,
  StatutOffre,
  StatutTache,
  TypeConge,
  TypeContrat,
  TypeDocument,
  TypeEntretien,
} from '@/types/api'

export type BadgeTone =
  | 'slate'
  | 'indigo'
  | 'violet'
  | 'emerald'
  | 'amber'
  | 'rose'
  | 'sky'

export interface LabelMeta {
  label: string
  tone: BadgeTone
}

export const ROLE_META: Record<RoleEmploye, LabelMeta> = {
  EMPLOYE: { label: 'Employé', tone: 'slate' },
  MANAGER: { label: 'Manager', tone: 'sky' },
  RH: { label: 'Ressources Humaines', tone: 'indigo' },
  DIRECTION: { label: 'Direction', tone: 'violet' },
  COMPTABILITE: { label: 'Comptabilité', tone: 'emerald' },
}

export const STATUT_EMPLOYE_META: Record<StatutEmploye, LabelMeta> = {
  EN_INTEGRATION: { label: 'En intégration', tone: 'indigo' },
  ACTIF: { label: 'Actif', tone: 'emerald' },
  SUSPENDU: { label: 'Suspendu', tone: 'amber' },
  INACTIF: { label: 'Inactif', tone: 'rose' },
}

export const STATUT_CONGE_META: Record<StatutConge, LabelMeta> = {
  EN_ATTENTE: { label: 'En attente', tone: 'amber' },
  APPROUVE: { label: 'Approuvé', tone: 'emerald' },
  REFUSE: { label: 'Refusé', tone: 'rose' },
  ANNULE: { label: 'Annulé', tone: 'slate' },
}

export const TYPE_CONGE_LABEL: Record<TypeConge, string> = {
  ANNUEL: 'Congé annuel',
  MALADIE: 'Maladie',
  SANS_SOLDE: 'Sans solde',
  MATERNITE: 'Maternité',
}

export const TYPE_CONTRAT_LABEL: Record<TypeContrat, string> = {
  CDI: 'CDI',
  CDD: 'CDD',
  STAGE: 'Stage',
  FREELANCE: 'Freelance',
}

export const TYPE_DOCUMENT_LABEL: Record<TypeDocument, string> = {
  CONTRAT: 'Contrat',
  PIECE_IDENTITE: "Pièce d'identité",
  DIPLOME: 'Diplôme',
  CERTIFICAT_MEDICAL: 'Certificat médical',
  AUTRE: 'Autre',
}

export const STATUT_MODIF_DOSSIER_META: Record<StatutModificationDossier, LabelMeta> = {
  EN_ATTENTE: { label: 'En attente RH', tone: 'amber' },
  COMPLEMENT_DEMANDE: { label: 'Complément demandé', tone: 'violet' },
  VALIDEE: { label: 'Validée', tone: 'emerald' },
  REFUSEE: { label: 'Refusée', tone: 'rose' },
}

export const STATUT_INSCRIPTION_META: Record<StatutInscription, LabelMeta> = {
  DEMANDEE: { label: 'Demandée', tone: 'amber' },
  VALIDEE_MANAGER: { label: 'Validée manager', tone: 'sky' },
  INSCRIT: { label: 'Inscrit', tone: 'indigo' },
  TERMINE: { label: 'Terminée', tone: 'emerald' },
  REFUSEE: { label: 'Refusée', tone: 'rose' },
  ANNULE: { label: 'Annulée', tone: 'slate' },
}

export const STATUT_INTEGRATION_META: Record<StatutIntegration, LabelMeta> = {
  EN_COURS: { label: 'En cours', tone: 'indigo' },
  TERMINE: { label: 'Confirmé', tone: 'emerald' },
  NON_CONFIRME: { label: 'Non confirmé', tone: 'rose' },
  ANNULE: { label: 'Annulé', tone: 'slate' },
}

export const STATUT_TACHE_META: Record<StatutTache, LabelMeta> = {
  A_FAIRE: { label: 'À faire', tone: 'slate' },
  EN_COURS: { label: 'En cours', tone: 'amber' },
  TERMINEE: { label: 'Terminée', tone: 'emerald' },
  IGNOREE: { label: 'Ignorée', tone: 'rose' },
}

export const CATEGORIE_TACHE_LABEL: Record<CategorieTache, string> = {
  ADMINISTRATIF: 'Administratif',
  INFORMATIQUE: 'Informatique',
  MATERIEL: 'Matériel',
  FORMATION: 'Formation',
  EQUIPE: 'Équipe',
}

export const STATUT_OFFRE_META: Record<StatutOffre, LabelMeta> = {
  BROUILLON: { label: 'Brouillon', tone: 'slate' },
  SOUMISE: { label: 'Soumise Direction', tone: 'amber' },
  APPROUVEE: { label: 'Approuvée', tone: 'sky' },
  REJETEE: { label: 'Rejetée', tone: 'rose' },
  PUBLIEE: { label: 'Publiée', tone: 'indigo' },
  SUSPENDUE: { label: 'Suspendue', tone: 'amber' },
  POURVUE: { label: 'Pourvue', tone: 'emerald' },
  FERMEE: { label: 'Fermée', tone: 'slate' },
}

export const STATUT_CANDIDATURE_META: Record<StatutCandidature, LabelMeta> = {
  RECUE: { label: 'Reçue', tone: 'slate' },
  PRESELECTIONNEE: { label: 'Présélectionnée', tone: 'sky' },
  ENTRETIEN: { label: 'Entretien', tone: 'indigo' },
  OFFRE_ENVOYEE: { label: 'Offre envoyée', tone: 'violet' },
  OFFRE_ACCEPTEE: { label: 'Offre acceptée', tone: 'emerald' },
  OFFRE_REFUSEE: { label: 'Offre refusée', tone: 'rose' },
  CONTRAT_SIGNE: { label: 'Contrat signé', tone: 'emerald' },
  EMBAUCHEE: { label: 'Embauchée', tone: 'emerald' },
  REFUSEE: { label: 'Refusée', tone: 'rose' },
  RETIREE: { label: 'Retirée', tone: 'slate' },
}

export const TYPE_ENTRETIEN_LABEL: Record<TypeEntretien, string> = {
  TELEPHONIQUE: 'Téléphonique',
  TECHNIQUE: 'Technique',
  RH: 'RH',
  MANAGER: 'Manager',
  FINAL: 'Final',
}

export const STATUT_ENTRETIEN_META: Record<StatutEntretien, LabelMeta> = {
  PLANIFIE: { label: 'Planifié', tone: 'indigo' },
  REALISE: { label: 'Réalisé', tone: 'emerald' },
  ANNULE: { label: 'Annulé', tone: 'slate' },
}

export const STATUT_FRAIS_META: Record<StatutNoteFrais, LabelMeta> = {
  BROUILLON: { label: 'Brouillon', tone: 'slate' },
  SOUMISE: { label: 'Soumise', tone: 'amber' },
  APPROUVEE: { label: 'Approuvée manager', tone: 'sky' },
  VALIDEE: { label: 'Validée compta', tone: 'indigo' },
  REMBOURSEE: { label: 'Remboursée', tone: 'emerald' },
  REFUSEE: { label: 'Refusée', tone: 'rose' },
  ANNULEE: { label: 'Annulée', tone: 'slate' },
}

export const CATEGORIE_FRAIS_META: Record<
  CategorieFrais,
  { label: string; plafond: number | null }
> = {
  TRANSPORT: { label: 'Transport', plafond: null },
  HEBERGEMENT: { label: 'Hébergement', plafond: 250 },
  RESTAURATION: { label: 'Restauration', plafond: 80 },
  FOURNITURES: { label: 'Fournitures', plafond: null },
  TELECOM: { label: 'Télécom', plafond: null },
  AUTRE: { label: 'Autre', plafond: null },
}

export const STATUT_BULLETIN_META: Record<StatutBulletin, LabelMeta> = {
  BROUILLON: { label: 'Brouillon', tone: 'slate' },
  A_CORRIGER: { label: 'À corriger', tone: 'rose' },
  VALIDE: { label: 'Validé', tone: 'indigo' },
  PAYE: { label: 'Payé', tone: 'emerald' },
}

export const STATUT_ECHANGE_META: Record<StatutEchange, LabelMeta> = {
  SUCCES: { label: 'Succès', tone: 'emerald' },
  ECHEC: { label: 'Échec', tone: 'rose' },
}

export const DEPARTEMENTS_SUGGESTIONS = [
  'Ingénierie',
  'Produit',
  'Design',
  'Ressources Humaines',
  'Finance',
  'Marketing',
  'Commercial',
  'Opérations',
  'Support',
]
