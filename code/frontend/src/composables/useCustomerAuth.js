import { ref, computed } from 'vue'
import { authApi } from '../api/auth'

const KEY = 'bshoes_customer'

export function readCustomer() {
  try {
    const parsed = JSON.parse(localStorage.getItem(KEY) || 'null')
    return parsed && typeof parsed === 'object' && !Array.isArray(parsed) ? parsed : null
  } catch {
    return null
  }
}

const customer = ref(readCustomer())

function persist(c) {
  customer.value = c
  try {
    if (c) localStorage.setItem(KEY, JSON.stringify(c))
    else localStorage.removeItem(KEY)
  } catch {}
}

export function useCustomerAuth() {
  const isAuthed = computed(() => !!customer.value?.token)

  async function login(taiKhoan, matKhau) {
    const data = await authApi.khachLogin(taiKhoan, matKhau)
    persist(data)
  }

  async function logout() {
    if (customer.value?.token) {
      try {
        await authApi.khachLogout(customer.value.token)
      } catch (e) {
        // ignore
      }
    }
    persist(null)
  }
  
  function getToken() {
    return customer.value?.token
  }

  return { customer, isAuthed, login, logout, persist, getToken }
}
