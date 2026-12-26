import { defineStore } from 'pinia'

export interface CalendarToggleState {
  calendarOpen: boolean
}

export const useCalendarToggleStore = defineStore('calendar-toggle', {
  state: (): CalendarToggleState => {
    return {
      calendarOpen: false,
    }
  },
  actions: {
    toggleCalendar() {
      this.calendarOpen = !this.calendarOpen
    },
  },
})
