import { useMemo, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import {
  Building2,
  Calendar,
  Edit3,
  FolderKanban,
  Mail,
  Phone,
  Plus,
  UserCheck,
  Users,
} from 'lucide-react'
import { toast } from 'sonner'
import { useAuth } from '@/contexts/AuthContext'
import { employeService } from '@/services/apiServices'
import { DEPARTEMENTS_SUGGESTIONS, ROLE_META, STATUT_EMPLOYE_META } from '@/lib/labels'
import { formatDate, toInputDate } from '@/lib/format'
import { getErrorMessage } from '@/lib/utils'
import type { EmployeRequest, EmployeResponse, RoleEmploye, StatutEmploye } from '@/types/api'
import {
  Avatar,
  Button,
  Card,
  Field,
  Input,
  Select,
  Skeleton,
} from '@/components/ui/primitives'
import { Dialog, Sheet } from '@/components/ui/overlays'
import {
  EmptyState,
  ErrorAlert,
  PageHeader,
  SearchInput,
  StatusBadge,
  TableWrapper,
  Td,
  Th,
} from '@/components/ui/feedback'

const employeSchema = z.object({
  matricule: z.string().max(30).optional().or(z.literal('')),
  nom: z.string().trim().min(1, 'Nom requis').max(100),
  prenom: z.string().trim().min(1, 'Prénom requis').max(100),
  email: z.string().trim().email('Email invalide').max(150),
  telephone: z.string().max(30).optional().or(z.literal('')),
  poste: z.string().trim().min(1, 'Poste requis').max(100),
  departement: z.string().trim().min(1, 'Département requis').max(100),
  dateEmbauche: z.string().min(1, "Date d'embauche requise"),
  managerId: z.string().optional().or(z.literal('')),
  role: z.enum(['EMPLOYE', 'MANAGER', 'RH', 'DIRECTION', 'COMPTABILITE']),
  statut: z.enum(['EN_INTEGRATION', 'ACTIF', 'SUSPENDU', 'INACTIF']),
  motDePasse: z
    .string()
    .optional()
    .or(z.literal(''))
    .refine((v) => !v || v.length >= 6, 'Minimum 6 caractères'),
})

type EmployeFormValues = z.infer<typeof employeSchema>

export function EmployesPage() {
  const { hasRole } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()
  const canManage = hasRole('RH', 'DIRECTION')

  const [search, setSearch] = useState('')
  const [filterDept, setFilterDept] = useState<string>('')
  const [filterStatut, setFilterStatut] = useState<StatutEmploye | ''>('')
  const [selected, setSelected] = useState<EmployeResponse | null>(null)
  const [modalOpen, setModalOpen] = useState(false)
  const [editing, setEditing] = useState<EmployeResponse | null>(null)

  const employesQuery = useQuery({
    queryKey: ['employes', filterDept, filterStatut],
    queryFn: () =>
      employeService.list({
        departement: filterDept || undefined,
        statut: filterStatut || undefined,
      }),
  })

  const allEmployesQuery = useQuery({
    queryKey: ['employes', 'all'],
    queryFn: () => employeService.list(),
  })

  const employeMap = useMemo(() => {
    const map = new Map<number, EmployeResponse>()
    for (const e of allEmployesQuery.data ?? []) {
      map.set(e.id, e)
    }
    return map
  }, [allEmployesQuery.data])

  const departements = useMemo(() => {
    const set = new Set<string>(DEPARTEMENTS_SUGGESTIONS)
    for (const e of allEmployesQuery.data ?? []) {
      if (e.departement) set.add(e.departement)
    }
    return Array.from(set).sort()
  }, [allEmployesQuery.data])

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase()
    const list = employesQuery.data ?? []
    if (!q) return list
    return list.filter(
      (e) =>
        `${e.prenom} ${e.nom}`.toLowerCase().includes(q) ||
        e.email.toLowerCase().includes(q) ||
        e.matricule.toLowerCase().includes(q) ||
        e.poste.toLowerCase().includes(q)
    )
  }, [employesQuery.data, search])

  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<EmployeFormValues>({
    resolver: zodResolver(employeSchema),
  })

  const openCreate = () => {
    setEditing(null)
    reset({
      matricule: '',
      nom: '',
      prenom: '',
      email: '',
      telephone: '',
      poste: '',
      departement: 'Ingénierie',
      dateEmbauche: toInputDate(),
      managerId: '',
      role: 'EMPLOYE',
      statut: 'ACTIF',
      motDePasse: '',
    })
    setModalOpen(true)
  }

  const openEdit = (e: EmployeResponse) => {
    setEditing(e)
    reset({
      matricule: e.matricule,
      nom: e.nom,
      prenom: e.prenom,
      email: e.email,
      telephone: e.telephone ?? '',
      poste: e.poste,
      departement: e.departement,
      dateEmbauche: e.dateEmbauche,
      managerId: e.managerId ? String(e.managerId) : '',
      role: e.role,
      statut: e.statut,
      motDePasse: '',
    })
    setModalOpen(true)
  }

  const saveMutation = useMutation({
    mutationFn: (values: EmployeFormValues) => {
      const payload: EmployeRequest = {
        matricule: values.matricule?.trim() || null,
        nom: values.nom,
        prenom: values.prenom,
        email: values.email,
        telephone: values.telephone?.trim() || null,
        poste: values.poste,
        departement: values.departement,
        dateEmbauche: values.dateEmbauche,
        managerId: values.managerId ? Number(values.managerId) : null,
        role: values.role as RoleEmploye,
        statut: values.statut as StatutEmploye,
        motDePasse: values.motDePasse?.trim() || null,
      }
      return editing
        ? employeService.update(editing.id, payload)
        : employeService.create(payload)
    },
    onSuccess: (saved) => {
      toast.success(editing ? 'Collaborateur mis à jour.' : 'Collaborateur créé avec succès.')
      setModalOpen(false)
      if (selected?.id === saved.id) setSelected(saved)
      queryClient.invalidateQueries({ queryKey: ['employes'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  const statusMutation = useMutation({
    mutationFn: ({ id, statut }: { id: number; statut: StatutEmploye }) =>
      employeService.changeStatus(id, statut),
    onSuccess: (updated) => {
      toast.success(`Statut mis à jour : ${STATUT_EMPLOYE_META[updated.statut].label}`)
      setSelected(updated)
      queryClient.invalidateQueries({ queryKey: ['employes'] })
    },
    onError: (err) => toast.error(getErrorMessage(err)),
  })

  return (
    <div className="space-y-6">
      <PageHeader
        title="Collaborateurs"
        description="Annuaire centralisé, rattachement managérial et accès PeopleFlow."
        actions={
          canManage && (
            <Button onClick={openCreate}>
              <Plus className="h-4 w-4" />
              Nouvel employé
            </Button>
          )
        }
      />

      {/* Barre de filtres */}
      <Card className="p-4">
        <div className="flex flex-col gap-3 md:flex-row md:items-center">
          <SearchInput
            value={search}
            onChange={setSearch}
            placeholder="Rechercher par nom, matricule, email ou poste…"
            className="flex-1"
          />
          <div className="flex flex-wrap gap-2.5">
            <Select
              value={filterDept}
              onChange={(e) => setFilterDept(e.target.value)}
              className="w-44"
            >
              <option value="">Tous les départements</option>
              {departements.map((d) => (
                <option key={d} value={d}>
                  {d}
                </option>
              ))}
            </Select>
            <Select
              value={filterStatut}
              onChange={(e) => setFilterStatut(e.target.value as StatutEmploye | '')}
              className="w-40"
            >
              <option value="">Tous les statuts</option>
              {(Object.keys(STATUT_EMPLOYE_META) as StatutEmploye[]).map((s) => (
                <option key={s} value={s}>
                  {STATUT_EMPLOYE_META[s].label}
                </option>
              ))}
            </Select>
          </div>
        </div>
      </Card>

      {employesQuery.isError && <ErrorAlert message={getErrorMessage(employesQuery.error)} />}

      {employesQuery.isLoading ? (
        <Card className="p-6 space-y-3">
          <Skeleton className="h-10 w-full" />
          <Skeleton className="h-12 w-full" />
          <Skeleton className="h-12 w-full" />
        </Card>
      ) : filtered.length === 0 ? (
        <EmptyState
          icon={<Users className="h-6 w-6" />}
          title="Aucun collaborateur trouvé"
          description="Modifiez vos filtres de recherche ou créez un premier collaborateur."
          action={
            canManage && (
              <Button onClick={openCreate}>
                <Plus className="h-4 w-4" />
                Créer un collaborateur
              </Button>
            )
          }
        />
      ) : (
        <TableWrapper>
          <thead>
            <tr>
              <Th>Collaborateur</Th>
              <Th>Matricule</Th>
              <Th>Poste & Département</Th>
              <Th>Manager</Th>
              <Th>Rôle</Th>
              <Th>Statut</Th>
              <Th>Embauche</Th>
            </tr>
          </thead>
          <tbody>
            {filtered.map((emp) => {
              const manager = emp.managerId ? employeMap.get(emp.managerId) : undefined
              return (
                <tr
                  key={emp.id}
                  onClick={() => setSelected(emp)}
                  className="cursor-pointer transition-colors hover:bg-indigo-50/40"
                >
                  <Td>
                    <div className="flex items-center gap-3">
                      <Avatar prenom={emp.prenom} nom={emp.nom} seed={emp.id} size="sm" />
                      <div className="min-w-0">
                        <p className="font-semibold text-slate-900">
                          {emp.prenom} {emp.nom}
                        </p>
                        <p className="text-xs text-slate-500 truncate">{emp.email}</p>
                      </div>
                    </div>
                  </Td>
                  <Td>
                    <span className="font-mono text-xs text-slate-600">{emp.matricule}</span>
                  </Td>
                  <Td>
                    <p className="font-medium text-slate-800">{emp.poste}</p>
                    <p className="text-xs text-slate-400">{emp.departement}</p>
                  </Td>
                  <Td>
                    {manager ? (
                      <span className="text-xs text-slate-600">
                        {manager.prenom} {manager.nom}
                      </span>
                    ) : (
                      <span className="text-xs text-slate-400">—</span>
                    )}
                  </Td>
                  <Td>
                    <StatusBadge meta={ROLE_META[emp.role]} dot={false} />
                  </Td>
                  <Td>
                    <StatusBadge meta={STATUT_EMPLOYE_META[emp.statut]} />
                  </Td>
                  <Td className="text-xs text-slate-500 whitespace-nowrap">
                    {formatDate(emp.dateEmbauche)}
                  </Td>
                </tr>
              )
            })}
          </tbody>
        </TableWrapper>
      )}

      {/* Drawer détail collaborateur */}
      <Sheet
        open={!!selected}
        onClose={() => setSelected(null)}
        title={selected ? `${selected.prenom} ${selected.nom}` : ''}
        description={selected ? `${selected.poste} • ${selected.departement}` : undefined}
        footer={
          selected &&
          canManage && (
            <>
              <Button variant="outline" onClick={() => navigate(`/dossiers`)}>
                <FolderKanban className="h-4 w-4" />
                Dossiers
              </Button>
              <Button
                onClick={() => {
                  const target = selected
                  setSelected(null)
                  openEdit(target)
                }}
              >
                <Edit3 className="h-4 w-4" />
                Modifier
              </Button>
            </>
          )
        }
      >
        {selected && (
          <div className="space-y-6">
            <div className="flex items-center gap-4 rounded-2xl border border-slate-100 bg-slate-50/70 p-4">
              <Avatar prenom={selected.prenom} nom={selected.nom} seed={selected.id} size="lg" />
              <div className="min-w-0 flex-1">
                <div className="flex flex-wrap items-center gap-2">
                  <StatusBadge meta={ROLE_META[selected.role]} />
                  <StatusBadge meta={STATUT_EMPLOYE_META[selected.statut]} />
                </div>
                <p className="mt-2 font-mono text-xs text-slate-500">
                  Matricule : {selected.matricule}
                </p>
              </div>
            </div>

            <div className="grid gap-3 sm:grid-cols-2">
              <div className="rounded-xl border border-slate-100 p-3.5">
                <div className="flex items-center gap-2 text-xs text-slate-400">
                  <Mail className="h-3.5 w-3.5" /> Email
                </div>
                <p className="mt-1 text-sm font-medium text-slate-900 break-all">{selected.email}</p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3.5">
                <div className="flex items-center gap-2 text-xs text-slate-400">
                  <Phone className="h-3.5 w-3.5" /> Téléphone
                </div>
                <p className="mt-1 text-sm font-medium text-slate-900">
                  {selected.telephone || 'Non renseigné'}
                </p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3.5">
                <div className="flex items-center gap-2 text-xs text-slate-400">
                  <Building2 className="h-3.5 w-3.5" /> Département
                </div>
                <p className="mt-1 text-sm font-medium text-slate-900">{selected.departement}</p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3.5">
                <div className="flex items-center gap-2 text-xs text-slate-400">
                  <Calendar className="h-3.5 w-3.5" /> Embauche
                </div>
                <p className="mt-1 text-sm font-medium text-slate-900">
                  {formatDate(selected.dateEmbauche)}
                </p>
              </div>
              <div className="rounded-xl border border-slate-100 p-3.5 sm:col-span-2">
                <div className="flex items-center gap-2 text-xs text-slate-400">
                  <UserCheck className="h-3.5 w-3.5" /> Manager direct
                </div>
                <p className="mt-1 text-sm font-medium text-slate-900">
                  {selected.managerId && employeMap.get(selected.managerId)
                    ? `${employeMap.get(selected.managerId)!.prenom} ${
                        employeMap.get(selected.managerId)!.nom
                      } (${employeMap.get(selected.managerId)!.poste})`
                    : 'Aucun manager assigné'}
                </p>
              </div>
            </div>

            {canManage && (
              <div className="rounded-2xl border border-slate-200 p-4">
                <p className="text-xs font-semibold text-slate-900">
                  Changer rapidement le statut
                </p>
                <div className="mt-3 flex flex-wrap gap-2">
                  {(Object.keys(STATUT_EMPLOYE_META) as StatutEmploye[]).map((st) => (
                    <Button
                      key={st}
                      size="xs"
                      variant={selected.statut === st ? 'primary' : 'outline'}
                      loading={statusMutation.isPending}
                      onClick={() => {
                        if (selected.statut !== st) {
                          statusMutation.mutate({ id: selected.id, statut: st })
                        }
                      }}
                    >
                      {STATUT_EMPLOYE_META[st].label}
                    </Button>
                  ))}
                </div>
              </div>
            )}
          </div>
        )}
      </Sheet>

      {/* Modal création / édition */}
      <Dialog
        open={modalOpen}
        onClose={() => setModalOpen(false)}
        title={editing ? `Modifier ${editing.prenom} ${editing.nom}` : 'Nouveau collaborateur'}
        description="Les identifiants permettent l'authentification JWT immédiate sur PeopleFlow."
        size="lg"
        footer={
          <>
            <Button variant="outline" onClick={() => setModalOpen(false)}>
              Annuler
            </Button>
            <Button
              type="submit"
              form="employe-form"
              loading={saveMutation.isPending}
            >
              {editing ? 'Enregistrer' : 'Créer le collaborateur'}
            </Button>
          </>
        }
      >
        <form
          id="employe-form"
          onSubmit={handleSubmit((v) => saveMutation.mutate(v))}
          className="grid gap-4 sm:grid-cols-2"
        >
          <Field label="Prénom" required error={errors.prenom?.message}>
            <Input {...register('prenom')} placeholder="Sana" />
          </Field>
          <Field label="Nom" required error={errors.nom?.message}>
            <Input {...register('nom')} placeholder="Ben Ali" />
          </Field>
          <Field label="Email professionnel" required error={errors.email?.message}>
            <Input type="email" {...register('email')} placeholder="sana.benali@entreprise.com" />
          </Field>
          <Field label="Téléphone" error={errors.telephone?.message}>
            <Input {...register('telephone')} placeholder="+216 20 000 000" />
          </Field>
          <Field label="Poste" required error={errors.poste?.message}>
            <Input {...register('poste')} placeholder="Ingénieure Fullstack" />
          </Field>
          <Field label="Département" required error={errors.departement?.message}>
            <Input {...register('departement')} list="departements-list" />
            <datalist id="departements-list">
              {departements.map((d) => (
                <option key={d} value={d} />
              ))}
            </datalist>
          </Field>
          <Field label="Date d'embauche" required error={errors.dateEmbauche?.message}>
            <Input type="date" {...register('dateEmbauche')} />
          </Field>
          <Field
            label="Matricule"
            hint="Laissez vide pour génération automatique (EMP-XXXXXXXX)"
            error={errors.matricule?.message}
          >
            <Input {...register('matricule')} placeholder="EMP-001" />
          </Field>
          <Field label="Manager direct" error={errors.managerId?.message}>
            <Select {...register('managerId')}>
              <option value="">Aucun manager</option>
              {(allEmployesQuery.data ?? [])
                .filter((m) => !editing || m.id !== editing.id)
                .map((m) => (
                  <option key={m.id} value={m.id}>
                    {m.prenom} {m.nom} — {m.poste}
                  </option>
                ))}
            </Select>
          </Field>
          <Field label="Rôle applicatif" required error={errors.role?.message}>
            <Select {...register('role')}>
              {(Object.keys(ROLE_META) as RoleEmploye[]).map((r) => (
                <option key={r} value={r}>
                  {ROLE_META[r].label}
                </option>
              ))}
            </Select>
          </Field>
          <Field label="Statut" required error={errors.statut?.message}>
            <Select {...register('statut')}>
              {(Object.keys(STATUT_EMPLOYE_META) as StatutEmploye[]).map((s) => (
                <option key={s} value={s}>
                  {STATUT_EMPLOYE_META[s].label}
                </option>
              ))}
            </Select>
          </Field>
          <Field
            label={editing ? 'Nouveau mot de passe (optionnel)' : 'Mot de passe initial'}
            hint="Min. 6 caractères pour permettre la connexion JWT"
            error={errors.motDePasse?.message}
          >
            <Input type="password" {...register('motDePasse')} placeholder="••••••••" />
          </Field>
        </form>
      </Dialog>
    </div>
  )
}
