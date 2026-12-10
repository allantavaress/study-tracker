import { apiClient } from '../api/apiClient'
import type { AuthConfig, AuthResponse, User } from '../types'

export const authService = {
  async getConfig(): Promise<AuthConfig> {
    const { data } = await apiClient.get<AuthConfig>('/auth/config')
    return data
  },

  async login(email: string, password: string): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/login', { email, password })
    return data
  },

  async register(name: string, email: string, password: string): Promise<AuthResponse> {
    const { data } = await apiClient.post<AuthResponse>('/auth/register', { name, email, password })
    return data
  },

  async changePassword(currentPassword: string, newPassword: string): Promise<void> {
    await apiClient.put('/auth/password', { currentPassword, newPassword })
  },

  async me(): Promise<User> {
    const { data } = await apiClient.get<User>('/auth/me')
    return data
  },
}
