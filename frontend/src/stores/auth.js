import { defineStore } from 'pinia'
import { authApi } from '@/api'

/**
 * Holds the JWT and the logged-in profile. Both are mirrored into localStorage so a
 * page refresh keeps the session (the token itself never leaves the request header).
 */
export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('token') || '',
    user: JSON.parse(localStorage.getItem('user') || 'null'),
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    role: (state) => state.user?.role || '',
    realName: (state) => state.user?.realName || '',
    isAdmin: (state) => state.user?.role === 'ADMIN',
    isAdvisor: (state) => state.user?.role === 'ADVISOR',
    isRep: (state) => state.user?.role === 'REP',
    isStudent: (state) => state.user?.role === 'STUDENT',
    canReview: (state) => ['ADMIN', 'ADVISOR', 'REP'].includes(state.user?.role),
  },

  actions: {
    async login(username, password) {
      const data = await authApi.login({ username, password })
      this.token = data.token
      this.user = data.user
      localStorage.setItem('token', data.token)
      localStorage.setItem('user', JSON.stringify(data.user))
      return data.user
    },

    async reloadProfile() {
      const user = await authApi.me()
      this.user = user
      localStorage.setItem('user', JSON.stringify(user))
      return user
    },

    logout() {
      this.token = ''
      this.user = null
      localStorage.removeItem('token')
      localStorage.removeItem('user')
    },
  },
})
