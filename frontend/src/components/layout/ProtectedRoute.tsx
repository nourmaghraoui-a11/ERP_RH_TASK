import React from 'react'
import { Navigate } from 'react-router-dom'
import { ShieldAlert } from 'lucide-react'
import { useAuth } from '@/contexts/AuthContext'
import type { RoleEmploye } from '@/types/api'
import { EmptyState } from '@/components/ui/feedback'
import { Button } from '@/components/ui/primitives'

export function ProtectedRoute({
  children,
  roles,
}: {
  children: React.ReactNode
  roles?: RoleEmploye[]
}) {
  const { isAuthenticated, isLoading, hasRole } = useAuth()

  if (isLoading) {
    return (
      <div className="flex min-h-screen items-center justify-center bg-[#F8F9FB]">
        <div className="flex flex-col items-center gap-3">
          <div className="h-9 w-9 animate-spin rounded-full border-2 border-indigo-600 border-t-transparent" />
          <p className="text-xs font-medium text-slate-500">Chargement de PeopleFlow…</p>
        </div>
      </div>
    )
  }

  if (!isAuthenticated) {
    return <Navigate to="/login" replace />
  }

  if (roles && !hasRole(...roles)) {
    return (
      <div className="py-12">
        <EmptyState
          icon={<ShieldAlert className="h-6 w-6 text-rose-500" />}
          title="Accès restreint"
          description="Votre rôle actuel ne vous autorise pas à consulter ce module."
          action={
            <Button variant="outline" onClick={() => window.history.back()}>
              Retour
            </Button>
          }
        />
      </div>
    )
  }

  return <>{children}</>
}
