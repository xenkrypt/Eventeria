import { request } from '@/api/client'
import type { AuthResponse, LoginRequest, RegisterRequest, User } from '@/types/auth'

export const register = (input: RegisterRequest) =>
  request<AuthResponse>('/api/auth/register', { method: 'POST', body: input })

export const login = (input: LoginRequest) =>
  request<AuthResponse>('/api/auth/login', { method: 'POST', body: input })

export const fetchCurrentUser = () => request<User>('/api/auth/me')
