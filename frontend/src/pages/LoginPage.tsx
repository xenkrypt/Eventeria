import { useState } from 'react'
import { Link, Navigate, useLocation, useNavigate } from 'react-router'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { useMutation } from '@tanstack/react-query'
import { login } from '@/api/auth'
import { useAuth } from '@/auth/useAuth'
import { AuthCard } from '@/components/forms/AuthCard'
import { FormError } from '@/components/forms/FormError'
import { FormField } from '@/components/forms/FormField'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { applyApiErrors } from '@/lib/forms'
import { useExitTransition } from '@/hooks/useExitTransition'
import { redirectTarget } from '@/lib/redirect'
import { loginSchema, type LoginValues } from '@/schemas/auth'

export default function LoginPage() {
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
    formState: { errors },
  } = useForm<LoginValues>({ resolver: zodResolver(loginSchema) })

  const mutation = useMutation({ mutationFn: login })

  if (user) return <Navigate to={target} replace />

  const onSubmit = handleSubmit((values) => {
    setFormError(null)
    mutation.mutate(values, {
      onSuccess: (response) =>
        leave(() => {
          signIn(response)
          void navigate(target, { replace: true })
        }),
      onError: (error) => setFormError(applyApiErrors(error, setError, ['email', 'password'])),
    })
  })

  return (
    <AuthCard
      leaving={leaving}
      title="Welcome back"
      subtitle="Log in to manage your events."
      footer={
        <>
          New to Eventeria?{' '}
          <Link to="/signup" state={state} className="font-medium text-foreground underline-offset-4 hover:underline">
            Create an account
          </Link>
        </>
      }
    >
      <form onSubmit={onSubmit} noValidate className="stagger space-y-4">
        <FormError message={formError} />
        <FormField label="Email" htmlFor="email" error={errors.email?.message}>
          <Input id="email" type="email" autoComplete="email" aria-invalid={!!errors.email} {...register('email')} />
        </FormField>
        <FormField label="Password" htmlFor="password" error={errors.password?.message}>
          <Input
            id="password"
            type="password"
            autoComplete="current-password"
            aria-invalid={!!errors.password}
            {...register('password')}
          />
        </FormField>
        <Button type="submit" className="h-10 w-full" disabled={mutation.isPending || leaving}>
          {mutation.isPending ? 'Logging in…' : 'Log in'}
        </Button>
      </form>
    </AuthCard>
  )
}
