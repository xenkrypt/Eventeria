import { createContext } from 'react'
import type { AuthResponse, User } from '@/types/auth'

export interface AuthContextValue {
  user: User | undefined
  isLoading: boolean
  login: (response: AuthResponse) => void
  logout: () => void
}

export const AuthContext = createContext<AuthContextValue | null>(null)
