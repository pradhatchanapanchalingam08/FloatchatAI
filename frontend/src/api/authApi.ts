import { apiClient } from './client'
import type { AuthUser, LoginPayload, RegisterPayload } from '@/types'

export async function login(payload: LoginPayload): Promise<AuthUser> {
  const { data } = await apiClient.post<AuthUser>('/auth/login', payload)
  return data
}
export async function register(payload: RegisterPayload): Promise<AuthUser> {
  const { data } = await apiClient.post<AuthUser>('/auth/register', payload)
  return data
}
