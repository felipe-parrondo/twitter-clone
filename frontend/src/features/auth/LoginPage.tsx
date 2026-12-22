import { type SubmitEvent, useState } from 'react'
import { Link, useLocation } from 'react-router'
import { Button } from '@/components/Button'
import { TextField } from '@/components/TextField'
import { AuthLayout, FormError } from '@/features/auth/AuthLayout'
import { useLogIn } from '@/features/auth/session'
import { fieldErrors } from '@/lib/api'

export function LoginPage() {
  const [credentials, setCredentials] = useState({ email: '', password: '' })
  const logIn = useLogIn()
  const { state } = useLocation()
  const errors = fieldErrors(logIn.error)

  function submit(event: SubmitEvent) {
    event.preventDefault()
    logIn.mutate(credentials)
  }

  return (
    <AuthLayout
      pageName="Log in"
      title="Log in to see what people are saying"
      footer={
        <>
          New here?{' '}
          <Link to="/register" state={state} className="font-semibold text-accent hover:underline">
            Create an account
          </Link>
        </>
      }
    >
      <form onSubmit={submit} noValidate className="flex flex-col gap-4">
        <TextField
          label="Email"
          type="email"
          autoComplete="email"
          value={credentials.email}
          onChange={(e) => setCredentials({ ...credentials, email: e.target.value })}
          error={errors.email}
        />
        <TextField
          label="Password"
          type="password"
          autoComplete="current-password"
          value={credentials.password}
          onChange={(e) => setCredentials({ ...credentials, password: e.target.value })}
          error={errors.password}
        />
        <FormError error={logIn.error} fields={errors} />
        <Button type="submit" disabled={logIn.isPending}>
          {logIn.isPending ? 'Logging in…' : 'Log in'}
        </Button>
      </form>
    </AuthLayout>
  )
}
