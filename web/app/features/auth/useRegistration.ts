import type { AccountRole } from './auth.api'
import { registerAccount } from './auth.api'
import { INVALID_CPF_MESSAGE, cpfDigits, formatCpf, isValidCpf } from './cpf'
import { decodeGoogleIdTokenEmail } from './google'

export function useRegistration() {
  const name = ref('')
  const email = ref('')
  const cpf = ref('')
  const password = ref('')
  const role = ref<AccountRole>('HEALTH_USER')
  const googleToken = ref('')
  const googleEmail = ref('')
  const errorMessage = ref('')
  const loading = ref(false)
  const confirmationOpen = ref(false)
  /** Mensagem do back: avisa que, se o e-mail já tem conta, é preciso entrar. */
  const confirmationMessage = ref('')

  function updateCpf(value: string) {
    cpf.value = formatCpf(value)
  }

  function applyGoogleToken(token: string) {
    googleToken.value = token
    googleEmail.value = decodeGoogleIdTokenEmail(token)
  }

  function clearGoogleLink() {
    googleToken.value = ''
    googleEmail.value = ''
  }

  async function register() {
    errorMessage.value = ''

    if (!name.value.trim() || !email.value.trim() || !password.value || !cpf.value.trim()) {
      errorMessage.value = 'Preencha seu nome, e-mail, senha e CPF para continuar.'
      return
    }
    if (!isValidCpf(cpf.value)) {
      errorMessage.value = INVALID_CPF_MESSAGE
      return
    }

    loading.value = true
    try {
      const response = await registerAccount({
        username: name.value.trim(),
        email: email.value.trim(),
        password: password.value,
        cpf: cpfDigits(cpf.value),
        role: role.value,
        ...(googleToken.value ? { tokenGmail: googleToken.value } : {})
      })
      confirmationMessage.value = response.message || ''
      confirmationOpen.value = true
    } catch (cause: unknown) {
      const error = cause as { data?: { message?: string }, message?: string }
      errorMessage.value = error.data?.message ?? error.message ?? 'Não foi possível criar sua conta.'
    } finally {
      loading.value = false
    }
  }

  async function goToLogin() {
    confirmationOpen.value = false
    await navigateTo('/login')
  }

  return {
    name,
    email,
    cpf,
    password,
    role,
    googleToken,
    googleEmail,
    errorMessage,
    loading,
    confirmationOpen,
    confirmationMessage,
    updateCpf,
    applyGoogleToken,
    clearGoogleLink,
    register,
    goToLogin
  }
}
