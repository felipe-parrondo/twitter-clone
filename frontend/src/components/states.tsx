import { LoaderCircle } from 'lucide-react'
import type { ReactNode } from 'react'
import { Button } from '@/components/Button'

export function Spinner({ label }: { label: string }) {
  return (
    <div role="status" className="grid place-items-center p-8">
      <LoaderCircle aria-hidden className="size-6 animate-spin text-accent" />
      <span className="sr-only">{label}</span>
    </div>
  )
}

export function ErrorState({ error, onRetry }: { error: Error; onRetry: () => unknown }) {
  return (
    <div role="alert" className="flex flex-col items-center gap-4 px-6 py-12 text-center">
      <p className="text-muted">{error.message}</p>
      <Button variant="outline" onClick={() => onRetry()}>
        Try again
      </Button>
    </div>
  )
}

export function EmptyState({ title, children }: { title: string; children?: ReactNode }) {
  return (
    <div className="flex flex-col items-center gap-2 px-6 py-16 text-center">
      <h2 className="text-lg font-bold">{title}</h2>
      <div className="max-w-xs text-balance text-muted">{children}</div>
    </div>
  )
}
