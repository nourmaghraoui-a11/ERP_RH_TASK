import { clsx, type ClassValue } from 'clsx'
import { twMerge } from 'tailwind-merge'

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}

export function getInitials(prenom?: string | null, nom?: string | null): string {
  const p = (prenom ?? '').trim().charAt(0).toUpperCase()
  const n = (nom ?? '').trim().charAt(0).toUpperCase()
  return (p + n) || 'PF'
}

export function getErrorMessage(error: unknown): string {
  if (typeof error === 'string') return error
  if (error && typeof error === 'object') {
    const maybeAxios = error as {
      response?: {
        status?: number
        data?: { erreur?: string; details?: Record<string, string>; message?: string }
      }
      message?: string
    }
    if (maybeAxios.response?.data) {
      const { erreur, details, message } = maybeAxios.response.data
      if (details && Object.keys(details).length > 0) {
        const detailText = Object.entries(details)
          .map(([k, v]) => `${k}: ${v}`)
          .join(' • ')
        return erreur ? `${erreur} (${detailText})` : detailText
      }
      if (erreur) return erreur
      if (message) return message
    }
    if (maybeAxios.response?.status === 401) {
      return 'Session expirée ou identifiants invalides.'
    }
    if (maybeAxios.response?.status === 403) {
      return "Vous n'avez pas les autorisations nécessaires pour cette action."
    }
    if (maybeAxios.response?.status === 404) {
      return 'Ressource introuvable.'
    }
    if (maybeAxios.message) {
      if (maybeAxios.message.includes('Network Error')) {
        return "Impossible de contacter le serveur backend. Vérifiez qu'il est démarré sur le port 8080."
      }
      return maybeAxios.message
    }
  }
  return 'Une erreur inattendue est survenue.'
}
