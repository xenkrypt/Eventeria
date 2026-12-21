import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useForm, useWatch } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { register as registerUser } from '@/api/auth'
import { useAuth } from '@/auth/useAuth'
import { AuthCard } from '@/components/forms/AuthCard'
import { FormError } from '@/components/forms/FormError'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { applyApiErrors } from '@/lib/forms'
import { useExitTransition } from '@/hooks/useExitTransition'
import { redirectTarget } from '@/lib/redirect'
import { cn } from '@/lib/utils'
import { signupSchema, type SignupValues } from '@/schemas/auth'
import type { Role } from '@/types/auth'

const ROLE_OPTIONS: { value: Role; title: string; description: string }[] = [
  { value: 'ATTENDEE', title: 'Attendee', description: 'Discover and attend events' },
  { value: 'ORGANIZER', title: 'Organizer', description: 'Create and publish events' },
]

export default function SignupPage() {
  const { user, login: signIn } = useAuth()
  const navigate = useNavigate()
  const { state } = useLocation()
  const [formError, setFormError] = useState<string | null>(null)
  const target = redirectTarget(state)
  const { leaving, leave } = useExitTransition()

  const {
    register,
    handleSubmit,
    setError,
    control,
    formState: { errors },
  } = useForm<SignupValues>({
    resolver: zodResolver(signupSchema),
    defaultValues: { role: 'ATTENDEE' },
  })
  const role = useWatch({ control, name: 'role' })

  const mutation = useMutation({ mutationFn: registerUser })

  if (user) return <Navigate to={target} replace />

  const onSubmit = handleSubmit((values) => {
    setFormError(null)
    mutation.mutate(values, {
      onSuccess: (response) =>
        leave(() => {
          signIn(response)
          void navigate(target, { replace: true })
        }),
      onError: (error) => setFormError(applyApiErrors(error, setError, ['name', 'email', 'password', 'role'])),
    })
  })

  return (
    <AuthCard
      leaving={leaving}
      title="Create your account"
      subtitle="Join Eventeria in a minute."
      footer={
        <>
          Already have an account?{' '}
          <Link to="/login" state={state} className="font-medium text-foreground underline-offset-4 hover:underline">
            Log in
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} noValidate className="stagger space-y-4">
        <FormError message={formError} />
        <fieldset className="grid grid-cols-2 gap-3">
          <legend className="sr-only">Account type</legend>
          {ROLE_OPTIONS.map((option) => (
            <label
              key={option.value}
              className={cn(
                'cursor-pointer rounded-xl border p-3 text-sm transition-colors has-[:focus-visible]:ring-2 has-[:focus-visible]:ring-ring',
                role === option.value ? 'border-brand bg-brand/10' : 'hover:bg-muted',
              )}
            >
              <input type="radio" value={option.value} className="sr-only" {...register('role')} />
              <span className="block font-semibold">{option.title}</span>
              <span className="block text-xs text-muted-foreground">{option.description}</span>
            </label>
          ))}
        </fieldset>
        <FormField label="Name" htmlFor="name" error={errors.name?.message}>
          <Input id="name" autoComplete="name" aria-invalid={!!errors.name} {...register('name')} />
        </FormField>
        <FormField label="Email" htmlFor="email" error={errors.email?.message}>
          <Input id="email" type="email" autoComplete="email" aria-invalid={!!errors.email} {...register('email')} />
        </FormField>
        <FormField label="Password" htmlFor="password" error={errors.password?.message} hint="At least 8 characters">
          <Input
            id="password"
            type="password"
            autoComplete="new-password"
            aria-invalid={!!errors.password}
            {...register('password')}
          />
        </FormField>
        <Button type="submit" className="h-10 w-full" disabled={mutation.isPending || leaving}>
          {mutation.isPending ? 'Creating account…' : 'Sign up'}
        </Button>
      </form>
    </AuthCard>
  )
}
