import React, { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { useQueryClient } from '@tanstack/react-query'
import {
  setUnauthorizedHandler,
  TOKEN_STORAGE_KEY,
  USER_STORAGE_KEY,
} from '@/lib/api'
import { authService } from '@/services/apiServices'
import type { AuthUserResponse, LoginRequest, RoleEmploye } from '@/types/api'

interface AuthContextValue {
  user: AuthUserResponse | null
  token: string | null
  isLoading: boolean
  isAuthenticated: boolean
  login: (credentials: LoginRequest) => Promise<void>
  logout: () => void
  hasRole: (...roles: RoleEmploye[]) => boolean
}

const AuthContext = createContext<AuthContextValue | null>(null)

export function AuthProvider({ children }: { children: React.ReactNode }) {
  const queryClient = useQueryClient()
  const [token, setToken] = useState<string | null>(() => localStorage.getItem(TOKEN_STORAGE_KEY))
  const [user, setUser] = useState<AuthUserResponse | null>(() => {
    const raw = localStorage.getItem(USER_STORAGE_KEY)
    if (!raw) return null
    try {
      return JSON.parse(raw) as AuthUserResponse
    } catch {
      return null
    }
  })
  const [isLoading, setIsLoading] = useState<boolean>(!!localStorage.getItem(TOKEN_STORAGE_KEY))

  const logout = useCallback(() => {
    localStorage.removeItem(TOKEN_STORAGE_KEY)
    localStorage.removeItem(USER_STORAGE_KEY)
    setToken(null)
    setUser(null)
    queryClient.clear()
  }, [queryClient])

  useEffect(() => {
    setUnauthorizedHandler(logout)
    return () => setUnauthorizedHandler(null)
  }, [logout])

  useEffect(() => {
    if (!token) {
      setIsLoading(false)
      return
    }
    let cancelled = false
    authService
      .me()
      .then((me) => {
        if (!cancelled) {
          setUser(me)
          localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(me))
        }
      })
      .catch(() => {
        if (!cancelled) {
          logout()
        }
      })
      .finally(() => {
        if (!cancelled) setIsLoading(false)
      })
    return () => {
      cancelled = true
    }
  }, [token, logout])

  const login = useCallback(async (credentials: LoginRequest) => {
    const res = await authService.login(credentials)
    const authUser: AuthUserResponse = {
      employeId: res.employeId,
      email: res.email,
      nom: res.nom,
      prenom: res.prenom,
      role: res.role,
    }
    localStorage.setItem(TOKEN_STORAGE_KEY, res.token)
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(authUser))
    setToken(res.token)
    setUser(authUser)
  }, [])

  const hasRole = useCallback(
    (...roles: RoleEmploye[]) => (user ? roles.includes(user.role) : false),
    [user]
  )

  return (
    <AuthContext.Provider
      value={{
        user,
        token,
        isLoading,
        isAuthenticated: !!token && !!user,
        login,
        logout,
        hasRole,
      }}
    >
      {children}
    </AuthContext.Provider>
  )
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext)
  if (!ctx) {
    throw new Error('useAuth doit être utilisé dans un AuthProvider')
  }
  return ctx
}
