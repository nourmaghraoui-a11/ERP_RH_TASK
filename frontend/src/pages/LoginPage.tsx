import { useState } from 'react'
import { Navigate, useNavigate } from 'react-router-dom'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { ArrowRight, CheckCircle2, Eye, EyeOff, Lock, Mail, ShieldCheck, Sparkles } from 'lucide-react'
import { toast } from 'sonner'
import { useAuth } from '@/contexts/AuthContext'
import { getErrorMessage } from '@/lib/utils'
import { Button, Field, Input } from '@/components/ui/primitives'
import { ErrorAlert } from '@/components/ui/feedback'
import { PeopleFlowLogo } from '@/components/layout/Logo'

const loginSchema = z.object({
  email: z.string().trim().min(1, "L'adresse email est requise").email('Adresse email invalide'),
  motDePasse: z.string().min(1, 'Le mot de passe est requis'),
})

type LoginValues = z.infer<typeof loginSchema>

const HIGHLIGHTS = [
  'Gestion complète du cycle de vie collaborateur',
  'Workflows BPMN sécurisés par JWT et RBAC',
  'Paie, notes de frais et budgets connectés en temps réel',
]

export function LoginPage() {
  const { isAuthenticated, login } = useAuth()
  const navigate = useNavigate()
  const [showPassword, setShowPassword] = useState(false)
  const [serverError, setServerError] = useState<string | null>(null)

  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<LoginValues>({
    resolver: zodResolver(loginSchema),
    defaultValues: { email: '', motDePasse: '' },
  })

  if (isAuthenticated) {
    return <Navigate to="/" replace />
  }

  const onSubmit = async (values: LoginValues) => {
    setServerError(null)
    try {
      await login(values)
      toast.success('Connexion réussie. Bienvenue sur PeopleFlow !')
      navigate('/', { replace: true })
    } catch (err) {
      setServerError(getErrorMessage(err))
    }
  }

  return (
    <div className="grid min-h-screen lg:grid-cols-12 bg-[#F8F9FB]">
      {/* Panneau gauche : Identité visuelle PeopleFlow */}
      <div className="relative hidden lg:flex lg:col-span-5 xl:col-span-6 flex-col justify-between overflow-hidden bg-gradient-to-br from-indigo-950 via-indigo-900 to-violet-900 p-10 xl:p-14 text-white">
        {/* Motifs décoratifs subtils */}
        <div className="pointer-events-none absolute -left-24 -top-24 h-96 w-96 rounded-full bg-indigo-500/20 blur-3xl" />
        <div className="pointer-events-none absolute -bottom-32 -right-20 h-[28rem] w-[28rem] rounded-full bg-violet-500/25 blur-3xl" />
        <div
          className="pointer-events-none absolute inset-0 opacity-[0.06]"
          style={{
            backgroundImage: 'radial-gradient(circle at 1px 1px, white 1px, transparent 0)',
            backgroundSize: '28px 28px',
          }}
        />

        <div className="relative z-10">
          <PeopleFlowLogo dark />
        </div>

        <div className="relative z-10 max-w-lg space-y-6">
          <div className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-white/10 px-3.5 py-1 text-xs font-medium text-indigo-100 backdrop-blur-sm">
            <Sparkles className="h-3.5 w-3.5 text-indigo-300" />
            Plateforme ERP Ressources Humaines
          </div>
          <h1 className="text-4xl font-bold tracking-tight leading-[1.15] text-white">
            People first.
            <br />
            <span className="bg-gradient-to-r from-indigo-200 via-violet-200 to-sky-200 bg-clip-text text-transparent">
              Progress together.
            </span>
          </h1>
          <p className="text-sm leading-relaxed text-indigo-100/80">
            Centralisez le recrutement, l’intégration, les dossiers, les congés, les formations,
            les notes de frais et la paie dans une interface unifiée, fluide et sécurisée.
          </p>

          <ul className="space-y-3 pt-2">
            {HIGHLIGHTS.map((item) => (
              <li key={item} className="flex items-center gap-3 text-sm text-indigo-50/90">
                <CheckCircle2 className="h-4 w-4 shrink-0 text-indigo-300" />
                <span>{item}</span>
              </li>
            ))}
          </ul>
        </div>

        <div className="relative z-10 flex items-center justify-between border-t border-white/10 pt-6 text-xs text-indigo-200/70">
          <span>PeopleFlow ERP RH • Spring Boot 3.5 & React</span>
          <span className="inline-flex items-center gap-1.5">
            <ShieldCheck className="h-3.5 w-3.5 text-emerald-300" />
            JWT Stateless
          </span>
        </div>
      </div>

      {/* Panneau droit : Formulaire de connexion */}
      <div className="flex flex-col justify-center px-6 py-12 sm:px-12 lg:col-span-7 xl:col-span-6">
        <div className="mx-auto w-full max-w-md">
          <div className="mb-8 lg:hidden">
            <PeopleFlowLogo />
          </div>

          <div className="rounded-2xl border border-slate-200/90 bg-white p-8 shadow-xl shadow-slate-900/[0.04]">
            <div className="mb-6">
              <h2 className="text-2xl font-bold tracking-tight text-slate-900">
                Connexion à votre espace
              </h2>
              <p className="mt-1.5 text-sm text-slate-500">
                Saisissez vos identifiants professionnels pour accéder à PeopleFlow.
              </p>
            </div>

            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
              {serverError && <ErrorAlert message={serverError} />}

              <Field label="Adresse email professionnelle" required error={errors.email?.message}>
                <div className="relative">
                  <Mail className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <Input
                    type="email"
                    autoComplete="email"
                    placeholder="prenom.nom@entreprise.com"
                    className="h-10 pl-9"
                    {...register('email')}
                  />
                </div>
              </Field>

              <Field label="Mot de passe" required error={errors.motDePasse?.message}>
                <div className="relative">
                  <Lock className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
                  <Input
                    type={showPassword ? 'text' : 'password'}
                    autoComplete="current-password"
                    placeholder="••••••••"
                    className="h-10 pl-9 pr-10"
                    {...register('motDePasse')}
                  />
                  <button
                    type="button"
                    onClick={() => setShowPassword((prev) => !prev)}
                    className="absolute right-2.5 top-1/2 -translate-y-1/2 rounded p-1 text-slate-400 hover:text-slate-600 cursor-pointer"
                    tabIndex={-1}
                  >
                    {showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}
                  </button>
                </div>
              </Field>

              <Button
                type="submit"
                size="lg"
                loading={isSubmitting}
                className="mt-2 w-full justify-center"
              >
                Se connecter
                <ArrowRight className="h-4 w-4" />
              </Button>
            </form>

            <div className="mt-6 rounded-xl border border-slate-100 bg-slate-50/80 p-3.5 text-xs text-slate-500">
              <p className="font-medium text-slate-700">Accès sécurisé par rôles (RBAC)</p>
              <p className="mt-0.5 leading-relaxed">
                Votre interface s’adapte automatiquement à votre rôle : Employé, Manager, RH,
                Direction ou Comptabilité.
              </p>
            </div>
          </div>
        </div>
      </div>
    </div>
  )
}
