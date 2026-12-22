import { type SubmitEvent, useId, useState } from 'react'
import { useNavigate } from 'react-router'
import { Button } from '@/components/Button'
import { PageHeader } from '@/components/PageHeader'
import { TextField } from '@/components/TextField'
import { useAccount } from '@/features/auth/session'
import { useUpdateProfile } from '@/features/users/users'
import { fieldErrors } from '@/lib/api'
import { countCharacters } from '@/lib/text'

const maxBioLength = 160

export function EditProfilePage() {
  const account = useAccount()
  const [form, setForm] = useState({ displayName: account.displayName, bio: account.bio })
  const updateProfile = useUpdateProfile()
  const navigate = useNavigate()
  const bioId = useId()

  const errors = fieldErrors(updateProfile.error)
  const remaining = maxBioLength - countCharacters(form.bio.trim())

  function submit(event: SubmitEvent) {
    event.preventDefault()
    updateProfile.mutate(form, { onSuccess: () => navigate(`/u/${account.username}`) })
  }

  return (
    <>
      <PageHeader title="Edit profile" />
      <form onSubmit={submit} noValidate className="flex flex-col gap-5 p-4">
        <TextField
          label="Name"
          autoComplete="name"
          value={form.displayName}
          onChange={(e) => setForm({ ...form, displayName: e.target.value })}
          error={errors.displayName}
        />
        <div className="flex flex-col gap-1.5">
          <label htmlFor={bioId} className="text-sm font-semibold">
            Bio
          </label>
          <textarea
            id={bioId}
            rows={4}
            value={form.bio}
            onChange={(e) => setForm({ ...form, bio: e.target.value })}
            aria-describedby={`${bioId}-note`}
            aria-invalid={errors.bio ? true : undefined}
            className="rounded-lg border border-line bg-surface p-3 text-base"
          />
          <p
            id={`${bioId}-note`}
            className={`text-sm ${errors.bio || remaining < 0 ? 'text-danger' : 'text-muted'}`}
          >
            {errors.bio ?? `${remaining} characters left`}
          </p>
        </div>
        {updateProfile.error && Object.keys(errors).length === 0 && (
          <p role="alert" className="font-medium text-danger">
            {updateProfile.error.message}
          </p>
        )}
        <div className="flex justify-end gap-3">
          <Button variant="outline" onClick={() => navigate(-1)}>
            Cancel
          </Button>
          <Button type="submit" disabled={remaining < 0 || updateProfile.isPending}>
            Save
          </Button>
        </div>
      </form>
    </>
  )
}
