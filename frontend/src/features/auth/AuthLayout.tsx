import type { ReactNode } from 'react'
import { Logo } from '@/components/Logo'

type AuthLayoutProps = {
  pageName: string
  title: string
  children: ReactNode
  footer: ReactNode
}

export function AuthLayout({ pageName, title, children, footer }: AuthLayoutProps) {
  return (
    <main className="mx-auto flex min-h-dvh w-full max-w-md flex-col justify-center gap-6 px-5 py-10">
      <title>{`${pageName} · Chirp`}</title>
      <div className="flex items-center gap-3">
        <Logo />
        <span className="text-xl font-extrabold tracking-tight">Chirp</span>
      </div>
      <h1 className="text-3xl font-extrabold tracking-tight text-balance">{title}</h1>
      {children}
      <p className="text-muted">{footer}</p>
    </main>
  )
}

/** A failure that belongs to the whole form rather than to one field. */
export function FormError({ error, fields }: { error: Error | null; fields: object }) {
  if (!error || Object.keys(fields).length > 0) return null
  return (
    <p role="alert" className="font-medium text-danger">
      {error.message}
    </p>
  )
}
