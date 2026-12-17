import { cn } from '@/lib/utils'

export function PeopleFlowLogo({
  dark = false,
  compact = false,
  className,
}: {
  dark?: boolean
  compact?: boolean
  className?: string
}) {
  return (
    <div className={cn('flex items-center gap-2.5 select-none', className)}>
      <div className="relative flex h-9 w-9 shrink-0 items-center justify-center rounded-xl bg-gradient-to-br from-indigo-600 via-indigo-500 to-violet-600 shadow-md shadow-indigo-500/25">
        <svg
          width="20"
          height="20"
          viewBox="0 0 24 24"
          fill="none"
          xmlns="http://www.w3.org/2000/svg"
          className="text-white"
        >
          <path
            d="M7 18V8.5C7 6.567 8.567 5 10.5 5H13.5C15.985 5 18 7.015 18 9.5C18 11.985 15.985 14 13.5 14H10.5"
            stroke="currentColor"
            strokeWidth="2.4"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
          <circle cx="17.5" cy="18" r="2.2" fill="currentColor" opacity="0.9" />
        </svg>
      </div>
      {!compact && (
        <div className="flex flex-col leading-none">
          <span
            className={cn(
              'text-[15px] font-bold tracking-tight',
              dark ? 'text-white' : 'text-slate-900'
            )}
          >
            People<span className={dark ? 'text-indigo-200' : 'text-indigo-600'}>Flow</span>
          </span>
          <span
            className={cn(
              'mt-0.5 text-[10px] font-medium tracking-wide',
              dark ? 'text-indigo-200/80' : 'text-slate-400'
            )}
          >
            ERP Ressources Humaines
          </span>
        </div>
      )}
    </div>
  )
}
