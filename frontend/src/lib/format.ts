import { format, parseISO, isValid, differenceInCalendarDays } from 'date-fns'
import { fr } from 'date-fns/locale'

export function formatDate(value?: string | null): string {
  if (!value) return '—'
  const d = parseISO(value)
  if (!isValid(d)) return value
  return format(d, 'd MMM yyyy', { locale: fr })
}

export function formatDateTime(value?: string | null): string {
  if (!value) return '—'
  const d = parseISO(value)
  if (!isValid(d)) return value
  return format(d, "d MMM yyyy 'à' HH:mm", { locale: fr })
}

export function formatMonthYear(annee: number, mois: number): string {
  const d = new Date(annee, mois - 1, 1)
  return format(d, 'MMMM yyyy', { locale: fr }).replace(/^./, (c) => c.toUpperCase())
}

export function formatCurrency(value?: number | string | null, devise = 'TND'): string {
  if (value === null || value === undefined || value === '') return '—'
  const n = typeof value === 'string' ? Number(value) : value
  if (Number.isNaN(n)) return '—'
  return `${new Intl.NumberFormat('fr-FR', {
    minimumFractionDigits: 3,
    maximumFractionDigits: 3,
  }).format(n)} ${devise}`
}

export function countDaysInclusive(dateDebut?: string, dateFin?: string): number {
  if (!dateDebut || !dateFin) return 0
  const start = parseISO(dateDebut)
  const end = parseISO(dateFin)
  if (!isValid(start) || !isValid(end) || end < start) return 0
  return differenceInCalendarDays(end, start) + 1
}

export function toInputDate(date: Date = new Date()): string {
  return format(date, 'yyyy-MM-dd')
}
