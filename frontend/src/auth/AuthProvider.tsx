import { useCallback, useMemo, useState, type ReactNode } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { ApiError } from '@/api/client'
import { fetchCurrentUser } from '@/api/auth'
import { AuthContext, type AuthContextValue } from '@/auth/AuthContext'
import { clearToken, getToken, setToken } from '@/lib/token'
import type { AuthResponse } from '@/types/auth'

const ME_KEY = ['auth', 'me'] as const

export function AuthProvider({ children }: { children: ReactNode }) {
  const queryClient = useQueryClient()
  const [token, setTokenState] = useState(getToken)

  const me = useQuery({
    queryKey: ME_KEY,
    enabled: token !== null,
    retry: false,
    queryFn: async () => {
      try {
        return await fetchCurrentUser()
      } catch (error) {
        if (error instanceof ApiError && error.status === 401) {
          clearToken()
          setTokenState(null)
        }
        throw error
      }
    },
  })

  const login = useCallback(
    (response: AuthResponse) => {
      setToken(response.token)
      queryClient.setQueryData(ME_KEY, response.user)
      setTokenState(response.token)
    },
    [queryClient],
  )

  const logout = useCallback(() => {
    clearToken()
    setTokenState(null)
    queryClient.clear()
  }, [queryClient])

  const value = useMemo<AuthContextValue>(
    () => ({
      user: token ? me.data : undefined,
      isLoading: token !== null && me.isPending,
      login,
      logout,
    }),
    [token, me.data, me.isPending, login, logout],
  )

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}
