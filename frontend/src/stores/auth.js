import { defineStore } from 'pinia'
import { authApi } from '../api'
import { TOKEN_KEY } from '../api/http'

/**
 * Authentication state (Pinia store):
 * keeps the JWT and the signed-in user profile, and exposes role-aware helpers.
 */
export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    user: null
  }),

  getters: {
    isAuthenticated: (state) => Boolean(state.token),
    role: (state) => state.user?.role || '',
    /** Landing page for the signed-in role. */
    homePath: (state) => {
      if (state.user?.role === 'ADMIN') return '/admin'
      if (state.user?.role === 'INSTRUCTOR') return '/instructor'
      return '/search'
    }
  },

  actions: {
    async login(username, password) {
      const data = await authApi.login({ username, password })
      this.token = data.token
      localStorage.setItem(TOKEN_KEY, data.token)
      this.user = data.user
      return data.user
    },

    async fetchMe() {
      if (!this.token) return null
      this.user = await authApi.me()
      return this.user
    },

    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem(TOKEN_KEY)
    }
  }
})
