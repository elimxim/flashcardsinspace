import { defineStore } from 'pinia'
import { ErrorResponseBody } from '@/shared/api/api-error.ts'
import { UserApiError } from '@/shared/api/user-api-error.ts'

export enum ToastType {
  SUCCESS = 'success',
  ERROR = 'error',
  INFO = 'info',
  WARNING = 'warning',
}

export interface Toast {
  id: number
  type: ToastType
  title: string
  message?: string
  footer?: string
  duration: number
  persistent?: boolean
}

export interface ToastState {
  toasts: Toast[]
  paused: boolean
}

const MAX_TOASTS = 4

let lastId = 0

export const useSpaceToaster = defineStore('space-toaster', {
  state: (): ToastState => {
    return {
      toasts: [],
      paused: false,
    }
  },
  actions: {
    bakeError(apiError: UserApiError, error?: ErrorResponseBody) {
      this.bake({
        type: ToastType.ERROR,
        title: apiError.title,
        message: apiError.message,
        footer: error?.errorCode,
        duration: 4000,
      })
    },
    bakeSuccess(title: string, message: string, delay?: number) {
      const toast: Omit<Toast, 'id'> = {
        type: ToastType.SUCCESS,
        title: title,
        message: message,
        duration: 2000,
      }
      if (delay) {
        this.bakeWithDelay(toast, delay)
      } else {
        this.bake(toast)
      }
    },
    bakeWithDelay(toast: Omit<Toast, 'id'>, delay: number) {
      setTimeout(() => {
        this.bake(toast)
      }, delay)
    },
    bake(toast: Omit<Toast, 'id'>) {
      const others = this.toasts.filter(
        ({ title, message }) => title !== toast.title || message !== toast.message,
      )
      this.toasts = [{ ...toast, id: ++lastId }, ...others].slice(0, MAX_TOASTS)
    },
    pause() {
      this.paused = true
    },
    resume() {
      this.paused = false
    },
    dismiss(id: number) {
      this.toasts = this.toasts.filter((toast) => toast.id !== id)
      if (this.toasts.length === 0) this.paused = false
    },
    dismissAll() {
      this.$reset()
    },
  },
})
