import {
  Activity,
  Briefcase,
  CalendarDays,
  FolderKanban,
  GraduationCap,
  LayoutDashboard,
  Receipt,
  Rocket,
  Users,
  Wallet,
  type LucideIcon,
} from 'lucide-react'
import type { RoleEmploye } from '@/types/api'

export interface NavItem {
  path: string
  label: string
  description: string
  section: string
  icon: LucideIcon
  roles?: RoleEmploye[]
}

export const NAV_ITEMS: NavItem[] = [
  {
    path: '/',
    label: 'Tableau de bord',
    description: 'Vue synthétique et indicateurs clés',
    section: 'Général',
    icon: LayoutDashboard,
  },
  {
    path: '/employes',
    label: 'Employés',
    description: 'Annuaire et gestion des collaborateurs',
    section: 'Organisation',
    icon: Users,
    roles: ['RH', 'DIRECTION', 'MANAGER', 'COMPTABILITE'],
  },
  {
    path: '/dossiers',
    label: 'Dossiers employés',
    description: 'Contrats, documents et demandes de mise à jour',
    section: 'Organisation',
    icon: FolderKanban,
  },
  {
    path: '/recrutement',
    label: 'Recrutement',
    description: 'Offres, candidatures, entretiens et embauches',
    section: 'Talents',
    icon: Briefcase,
  },
  {
    path: '/integration',
    label: 'Intégration',
    description: "Parcours d'accueil et période d'essai",
    section: 'Talents',
    icon: Rocket,
  },
  {
    path: '/formations',
    label: 'Formations',
    description: 'Catalogue, demandes et suivi budgétaire',
    section: 'Talents',
    icon: GraduationCap,
  },
  {
    path: '/conges',
    label: 'Congés',
    description: 'Soldes annuels, demandes et approbations',
    section: 'Vie RH',
    icon: CalendarDays,
  },
  {
    path: '/frais',
    label: 'Notes de frais',
    description: 'Dépenses, justificatifs et validations',
    section: 'Finance',
    icon: Receipt,
  },
  {
    path: '/paie',
    label: 'Paie',
    description: 'Profils salariaux, bulletins et masse salariale',
    section: 'Finance',
    icon: Wallet,
  },
  {
    path: '/simulation',
    label: 'Simulation & Admin',
    description: 'Journal des échanges, budgets et projets',
    section: 'Système',
    icon: Activity,
    roles: ['RH', 'COMPTABILITE', 'DIRECTION'],
  },
]

export function getVisibleNavItems(role?: RoleEmploye): NavItem[] {
  if (!role) return []
  return NAV_ITEMS.filter((item) => !item.roles || item.roles.includes(role))
}
