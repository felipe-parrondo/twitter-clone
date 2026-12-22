import { type SubmitEvent, useState } from 'react'
import { Link, useLocation } from 'react-router'
import { Button } from '@/components/Button'
import { TextField } from '@/components/TextField'
import { AuthLayout, FormError } from '@/features/auth/AuthLayout'
import { type Registration, useRegister } from '@/features/auth/session'
import { fieldErrors } from '@/lib/api'

const blank: Registration = { displayName: '', username: '', email: '', password: '' }

export function RegisterPage() {
  const [form, setForm] = useState(blank)
  const register = useRegister()
  const { state } = useLocation()
  const errors = fieldErrors(register.error)

  function submit(event: SubmitEvent) {
    event.preventDefault()
    register.mutate(form)
  }

  function field(name: keyof Registration) {
    return {
      name,
      value: form[name],
      onChange: (e: { target: { value: string } }) => setForm({ ...form, [name]: e.target.value }),
      error: errors[name],
    }
  }

  return (
    <AuthLayout
      pageName="Create account"
      title="Create your account"
      footer={
        <>
          Already have an account?{' '}
          <Link to="/login" state={state} className="font-semibold text-accent hover:underline">
            Log in
          </Link>
        </>
      }
    >
      <form onSubmit={submit} noValidate className="flex flex-col gap-4">
        <TextField label="Name" autoComplete="name" {...field('displayName')} />
        <TextField
          label="Username"
          autoComplete="username"
          autoCapitalize="none"
          spellCheck={false}
          hint="3 to 15 letters, numbers or underscores. You can’t change it later."
          {...field('username')}
        />
        <TextField label="Email" type="email" autoComplete="email" {...field('email')} />
        <TextField
          label="Password"
          type="password"
          autoComplete="new-password"
          hint="At least 8 characters"
          {...field('password')}
        />
        <FormError error={register.error} fields={errors} />
        <Button type="submit" disabled={register.isPending}>
          {register.isPending ? 'Creating account…' : 'Create account'}
        </Button>
      </form>
    </AuthLayout>
  )
}
