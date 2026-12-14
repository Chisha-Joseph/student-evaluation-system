import { defineStore } from 'pinia'

/**
 * The semester is a global filter: every score, application and ranking is scoped to it.
 */
export const SEMESTERS = ['2026-2027-1', '2026-2027-2', '2025-2026-1', '2025-2026-2']

export const useAppStore = defineStore('app', {
  state: () => ({
    semester: localStorage.getItem('semester') || SEMESTERS[0],
  }),
  actions: {
    setSemester(value) {
      this.semester = value
      localStorage.setItem('semester', value)
    },
  },
})
