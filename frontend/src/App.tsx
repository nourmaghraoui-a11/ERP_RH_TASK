import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { Toaster } from 'sonner'
import { AuthProvider } from '@/contexts/AuthContext'
import { ProtectedRoute } from '@/components/layout/ProtectedRoute'
import { AppShell } from '@/components/layout/AppShell'
import { LoginPage } from '@/pages/LoginPage'
import { DashboardPage } from '@/pages/DashboardPage'
import { EmployesPage } from '@/pages/EmployesPage'
import { DossiersPage } from '@/pages/DossiersPage'
import { RecrutementPage } from '@/pages/RecrutementPage'
import { IntegrationPage } from '@/pages/IntegrationPage'
import { FormationsPage } from '@/pages/FormationsPage'
import { CongesPage } from '@/pages/CongesPage'
import { FraisPage } from '@/pages/FraisPage'
import { PaiePage } from '@/pages/PaiePage'
import { SimulationPage } from '@/pages/SimulationPage'

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      staleTime: 30_000,
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
})

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route
              element={
                <ProtectedRoute>
                  <AppShell />
                </ProtectedRoute>
              }
            >
              <Route path="/" element={<DashboardPage />} />
              <Route
                path="/employes"
                element={
                  <ProtectedRoute roles={['RH', 'DIRECTION', 'MANAGER', 'COMPTABILITE']}>
                    <EmployesPage />
                  </ProtectedRoute>
                }
              />
              <Route path="/dossiers" element={<DossiersPage />} />
              <Route path="/recrutement" element={<RecrutementPage />} />
              <Route path="/integration" element={<IntegrationPage />} />
              <Route path="/formations" element={<FormationsPage />} />
              <Route path="/conges" element={<CongesPage />} />
              <Route path="/frais" element={<FraisPage />} />
              <Route path="/paie" element={<PaiePage />} />
              <Route
                path="/simulation"
                element={
                  <ProtectedRoute roles={['RH', 'COMPTABILITE', 'DIRECTION']}>
                    <SimulationPage />
                  </ProtectedRoute>
                }
              />
            </Route>
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
        <Toaster richColors position="top-right" closeButton />
      </AuthProvider>
    </QueryClientProvider>
  )
}

export default App
