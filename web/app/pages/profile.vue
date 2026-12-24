<script setup lang="ts">
import { errorMessage } from '~/types/api'
import { changePassword, updateAccount } from '~/features/profile/profile.api'
import { fetchAuthMe, linkGoogleAccount, unlinkGoogleAccount } from '~/features/auth/auth.api'
import { decodeGoogleIdTokenEmail, useGoogleIdentityPrompt } from '~/features/auth/google'
import { sessionUserFromAuth } from '~/composables/useSession'
import { useStrava } from '~/features/strava/useStrava'
import { stravaSectionVisible } from '~/features/strava/strava'
import { domainLabel } from '~/features/students/types'

const router = useRouter()
const route = useRoute()
const { request } = useFitnessApi()
const { user, token, domains, write, clear } = useSession()
const colorMode = useColorMode()

const {
  status: stravaStatus,
  loading: stravaLoading,
  connecting: stravaConnecting,
  syncing: stravaSyncing,
  disconnecting: stravaDisconnecting,
  error: stravaError,
  feedback: stravaFeedback,
  pendingDisconnect: stravaPendingDisconnect,
  configured: stravaConfigured,
  connected: stravaConnected,
  athleteName: stravaAthleteName,
  connectedAtLabel: stravaConnectedAt,
  lastSyncedLabel: stravaLastSynced,
  busy: stravaBusy,
  handleReturn: handleStravaReturn,
  connect: connectStravaAccount,
  sync: syncStrava,
  requestDisconnect: requestStravaDisconnect,
  cancelDisconnect: cancelStravaDisconnect,
  confirmDisconnect: confirmStravaDisconnect
} = useStrava()

const stravaVisible = computed(() => stravaSectionVisible(stravaStatus.value))

const disconnectOpen = computed({
  get: () => stravaPendingDisconnect.value,
  set: (open: boolean) => {
    if (!open) cancelStravaDisconnect()
  }
})

const name = ref('')
const savingName = ref(false)
const nameFeedback = ref('')
const nameError = ref('')

const currentPassword = ref('')
const newPassword = ref('')
const confirmPassword = ref('')
const savingPassword = ref(false)
const passwordFeedback = ref('')
const passwordError = ref('')

const googleLoading = ref(true)
const googleLinking = ref(false)
const googleUnlinking = ref(false)
const googleError = ref('')
const googleFeedback = ref('')
const googlePendingUnlink = ref(false)
const googleBusy = computed(() => googleLinking.value || googleUnlinking.value)
const googleLinked = computed(() => user.value?.googleLinked === true)
const googleEmail = computed(() => user.value?.googleEmail ?? '')
const googleUnlinkOpen = computed({
  get: () => googlePendingUnlink.value,
  set: (open: boolean) => {
    if (!open && !googleUnlinking.value) googlePendingUnlink.value = false
  }
})

const {
  enabled: googleEnabled,
  failed: googleFailed,
  promptGoogle
} = useGoogleIdentityPrompt({
  onCredential: (credential) => {
    void linkGoogleAccountToken(credential)
  },
  onUnavailable: () => {
    googleError.value = 'Não foi possível abrir o Google. Tente novamente.'
  }
})

const googleAvailable = computed(() => googleEnabled.value && !googleFailed.value)

async function refreshAccount() {
  const account = (await fetchAuthMe(request)).data
  if (!account?.token) throw new Error('Conta não retornada pela API.')
  write(account.token, sessionUserFromAuth(account, user.value))
  name.value = user.value?.name || user.value?.username || ''
}

async function linkGoogleAccountToken(idToken: string) {
  if (googleBusy.value) return
  googleLinking.value = true
  googleError.value = ''
  googleFeedback.value = ''
  try {
    const response = await linkGoogleAccount(request, idToken)
    if (user.value) {
      const linkedEmail = decodeGoogleIdTokenEmail(idToken)
      write(token.value, {
        ...user.value,
        googleLinked: true,
        googleEmail: linkedEmail || user.value.googleEmail || null
      })
    }
    await refreshAccount().catch(() => undefined)
    googleFeedback.value = response.message || 'Conta Google vinculada com sucesso.'
  } catch (cause) {
    googleError.value = errorMessage(cause, 'Não foi possível vincular a conta Google.')
  } finally {
    googleLinking.value = false
  }
}

function requestGoogleUnlink() {
  if (googleBusy.value) return
  googleError.value = ''
  googleFeedback.value = ''
  googlePendingUnlink.value = true
}

function cancelGoogleUnlink() {
  if (googleUnlinking.value) return
  googlePendingUnlink.value = false
}

async function confirmGoogleUnlink() {
  if (googleBusy.value) return
  googlePendingUnlink.value = false
  googleUnlinking.value = true
  googleError.value = ''
  googleFeedback.value = ''
  try {
    const response = await unlinkGoogleAccount(request)
    if (user.value) {
      write(token.value, { ...user.value, googleLinked: false, googleEmail: null })
    }
    await refreshAccount().catch(() => undefined)
    googleFeedback.value = response.message || 'Conta Google desvinculada com sucesso.'
  } catch (cause) {
    googleError.value = errorMessage(cause, 'Não foi possível desvincular a conta Google.')
  } finally {
    googleUnlinking.value = false
  }
}

const themes = [
  { value: 'light', label: 'Claro', icon: 'i-lucide-sun' },
  { value: 'dark', label: 'Escuro', icon: 'i-lucide-moon' },
  { value: 'system', label: 'Sistema', icon: 'i-lucide-monitor' }
] as const

const displayName = computed(() => user.value?.name || user.value?.username || '')
const initials = computed(() => displayName.value.slice(0, 1).toUpperCase() || '?')
const rolesLabel = computed(() => (user.value?.roles ?? [])
  .map(role => role === 'HEALTH_USER' ? 'Aluno' : role === 'HEALTH_PERSONAL' ? 'Personal trainer' : role === 'HEALTH_NUTRITIONIST' ? 'Nutricionista' : role)
  .join(' · '))
const domainsLabel = computed(() => domains.value.map(domainLabel).join(' + '))

function setTheme(value: 'light' | 'dark' | 'system') {
  colorMode.preference = value
}

function logout() {
  clear()
  router.push('/login')
}

async function saveName() {
  nameError.value = ''
  nameFeedback.value = ''
  const username = name.value.trim()
  if (!username) {
    nameError.value = 'Informe seu nome.'
    return
  }
  if (!user.value?.id) {
    nameError.value = 'Sessão sem identificador da conta.'
    return
  }
  savingName.value = true
  try {
    const updated = (await updateAccount(request, user.value.id, username)).data
    if (!updated) throw new Error('Conta não retornada pela API.')
    write(token.value, { ...user.value, name: updated.username, username: updated.username, email: updated.email })
    name.value = updated.username
    nameFeedback.value = 'Nome atualizado.'
  } catch (cause) {
    nameError.value = errorMessage(cause, 'Não foi possível atualizar o nome.')
  } finally {
    savingName.value = false
  }
}

async function savePassword() {
  passwordError.value = ''
  passwordFeedback.value = ''
  if (!currentPassword.value) return void (passwordError.value = 'Informe a senha atual.')
  if (newPassword.value.length < 8) return void (passwordError.value = 'A nova senha deve ter ao menos 8 caracteres.')
  if (newPassword.value !== confirmPassword.value) return void (passwordError.value = 'A confirmação não confere.')
  savingPassword.value = true
  try {
    const account = (await changePassword(request, currentPassword.value, newPassword.value)).data
    if (account?.token && user.value) {
      write(account.token, sessionUserFromAuth(account, user.value))
    }
    currentPassword.value = ''
    newPassword.value = ''
    confirmPassword.value = ''
    passwordFeedback.value = 'Senha alterada. As outras sessões foram encerradas.'
  } catch (cause) {
    passwordError.value = errorMessage(cause, 'Não foi possível alterar a senha.')
  } finally {
    savingPassword.value = false
  }
}

onMounted(async () => {
  if (!user.value) return router.replace('/login')
  name.value = displayName.value
  const outcome = route.query.strava
  if (outcome) {
    const query = { ...route.query }
    delete query.strava
    await router.replace({ path: '/profile', query })
  }
  await handleStravaReturn(outcome)
  try {
    await refreshAccount()
  } catch (cause) {
    if (user.value) {
      googleError.value = errorMessage(cause, 'Não foi possível atualizar os dados da conta.')
    }
  } finally {
    googleLoading.value = false
  }
})

useSeoMeta({ title: 'Configurações' })
</script>

<template>
  <div class="app-shell">
    <UModal
      v-model:open="disconnectOpen"
      title="Desconectar Strava"
      description="As atividades importadas do Strava serão removidas do acompanhamento. O cardio manual será preservado."
      :dismissible="!stravaDisconnecting"
    >
      <template #footer>
        <div class="form-actions">
          <button
            class="secondary-button"
            type="button"
            :disabled="stravaDisconnecting"
            @click="cancelStravaDisconnect"
          >
            Cancelar
          </button>
          <button
            class="primary-button"
            type="button"
            :disabled="stravaDisconnecting"
            @click="confirmStravaDisconnect"
          >
            {{ stravaDisconnecting ? 'Desconectando...' : 'Desconectar' }}
          </button>
        </div>
      </template>
    </UModal>
    <UModal
      v-model:open="googleUnlinkOpen"
      title="Desvincular conta Google"
      description="Você deixará de entrar com o Google. Se a conta não tiver senha local, o desvínculo será bloqueado."
      :dismissible="!googleUnlinking"
    >
      <template #footer>
        <div class="form-actions">
          <button
            class="secondary-button"
            type="button"
            :disabled="googleUnlinking"
            @click="cancelGoogleUnlink"
          >
            Cancelar
          </button>
          <button
            class="primary-button"
            type="button"
            :disabled="googleUnlinking"
            @click="confirmGoogleUnlink"
          >
            {{ googleUnlinking ? 'Desvinculando...' : 'Desvincular' }}
          </button>
        </div>
      </template>
    </UModal>
    <AppSidebar active="profile" />
    <main class="app-main module-page">
      <header class="app-topbar">
        <div><p>SUA CONTA</p><h1>Configurações</h1></div>
        <div class="topbar-actions">
          <button
            class="secondary-button"
            type="button"
            @click="logout"
          >
            <UIcon name="i-lucide-log-out" /> Sair
          </button>
        </div>
      </header>

      <section class="module-intro">
        <div>
          <p class="eyebrow">
            <span /> conta e preferências
          </p>
          <h2>Seus dados e aparência</h2>
          <p>Atualize o nome, troque a senha e escolha o tema da interface.</p>
        </div>
        <UIcon name="i-lucide-settings-2" />
      </section>

      <section class="content-grid">
        <div>
          <article class="registration-card">
            <div class="registration-heading">
              <div>
                <p class="eyebrow">
                  <span /> perfil
                </p>
                <h2>Dados da conta</h2>
              </div>
            </div>
            <div class="student-title">
              <span class="student-avatar">{{ initials }}</span>
              <div>
                <h2>{{ displayName }}</h2>
                <p>{{ user?.email }}</p>
              </div>
            </div>
            <p
              v-if="rolesLabel || domainsLabel"
              class="skills-hint"
            >
              {{ rolesLabel }}<template v-if="domainsLabel">
                · {{ domainsLabel }}
              </template>
            </p>
            <form
              class="student-form"
              @submit.prevent="saveName"
            >
              <label>Nome<input
                v-model="name"
                maxlength="80"
                placeholder="Seu nome"
              ></label>
              <button
                class="primary-button"
                type="submit"
                :disabled="savingName"
              >
                {{ savingName ? 'Salvando...' : 'Salvar nome' }}
              </button>
            </form>
            <p
              v-if="nameFeedback"
              class="notice-banner"
              role="status"
            >
              <UIcon name="i-lucide-circle-check" /> {{ nameFeedback }}
            </p>
            <p
              v-if="nameError"
              class="form-error form-error-left"
              role="alert"
            >
              {{ nameError }}
            </p>
          </article>

          <article class="registration-card">
            <div class="registration-heading">
              <div>
                <p class="eyebrow">
                  <span /> acesso
                </p>
                <h2>Conta Google</h2>
              </div>
            </div>
            <p
              v-if="googleLoading"
              class="skills-hint"
            >
              Carregando conta Google...
            </p>
            <template v-else>
              <p
                v-if="googleLinked"
                class="skills-hint"
              >
                Conta Google vinculada:
                <b>{{ googleEmail || 'e-mail não informado' }}</b>
              </p>
              <p
                v-else
                class="skills-hint"
              >
                Conta Google não vinculada.
              </p>
              <div class="google-actions">
                <template v-if="googleLinked">
                  <button
                    class="secondary-button"
                    type="button"
                    :disabled="googleBusy"
                    @click="requestGoogleUnlink"
                  >
                    <UIcon name="i-lucide-unlink" />
                    {{ googleUnlinking ? 'Desvinculando...' : 'Desvincular' }}
                  </button>
                </template>
                <template v-else>
                  <button
                    v-if="googleAvailable"
                    class="primary-button"
                    type="button"
                    :disabled="googleBusy"
                    @click="promptGoogle"
                  >
                    <UIcon name="i-lucide-link" />
                    {{ googleLinking ? 'Vinculando...' : 'Vincular Google' }}
                  </button>
                  <p
                    v-else-if="googleFailed"
                    class="form-error form-error-left"
                    role="alert"
                  >
                    Não foi possível carregar o vínculo com Google.
                  </p>
                  <p
                    v-else
                    class="skills-hint"
                  >
                    O vínculo com Google não está disponível neste ambiente.
                  </p>
                </template>
              </div>
              <p
                v-if="googleFeedback"
                class="notice-banner"
                role="status"
              >
                <UIcon name="i-lucide-circle-check" /> {{ googleFeedback }}
              </p>
              <p
                v-if="googleError"
                class="form-error form-error-left"
                role="alert"
              >
                {{ googleError }}
              </p>
              <p
                v-if="!googleLinked"
                class="skills-hint"
                style="margin-top: 10px"
              >
                O Google só entra em contas já vinculadas. Vincule aqui usando uma conta Google
                existente; o vínculo não cria uma conta nova.
              </p>
            </template>
          </article>

          <article class="registration-card">
            <div class="registration-heading">
              <div>
                <p class="eyebrow">
                  <span /> segurança
                </p>
                <h2>Alterar senha</h2>
              </div>
            </div>
            <form
              class="student-form"
              @submit.prevent="savePassword"
            >
              <label>Senha atual<input
                v-model="currentPassword"
                type="password"
                autocomplete="current-password"
              ></label>
              <label>Nova senha<input
                v-model="newPassword"
                type="password"
                autocomplete="new-password"
              ></label>
              <label>Confirmar nova senha<input
                v-model="confirmPassword"
                type="password"
                autocomplete="new-password"
              ></label>
              <button
                class="primary-button"
                type="submit"
                :disabled="savingPassword"
              >
                {{ savingPassword ? 'Alterando...' : 'Alterar senha' }}
              </button>
            </form>
            <p
              v-if="passwordFeedback"
              class="notice-banner"
              role="status"
            >
              <UIcon name="i-lucide-circle-check" /> {{ passwordFeedback }}
            </p>
            <p
              v-if="passwordError"
              class="form-error form-error-left"
              role="alert"
            >
              {{ passwordError }}
            </p>
          </article>
        </div>

        <aside class="weekly-card">
          <div class="section-heading">
            <div>
              <p>APARÊNCIA</p>
              <h2>Tema</h2>
            </div>
          </div>
          <div class="theme-options">
            <button
              v-for="theme in themes"
              :key="theme.value"
              type="button"
              class="theme-option"
              :class="{ active: colorMode.preference === theme.value }"
              :aria-pressed="colorMode.preference === theme.value"
              @click="setTheme(theme.value)"
            >
              <UIcon :name="theme.icon" /> {{ theme.label }}
            </button>
          </div>
          <p class="skills-hint">
            O tema fica salvo neste navegador e também pode seguir a preferência do sistema.
          </p>

          <template v-if="stravaVisible">
            <div
              class="section-heading"
              style="margin-top: 20px"
            >
              <div>
                <p>INTEGRAÇÕES</p>
                <h2>Strava</h2>
              </div>
            </div>

            <p
              v-if="stravaLoading"
              class="skills-hint"
            >
              Carregando status do Strava...
            </p>
            <template v-else>
              <p
                v-if="stravaFeedback"
                class="notice-banner"
                role="status"
              >
                <UIcon name="i-lucide-circle-check" /> {{ stravaFeedback }}
              </p>
              <p
                v-if="stravaError"
                class="form-error form-error-left"
                role="alert"
              >
                {{ stravaError }}
              </p>

              <template v-if="stravaConnected">
                <p class="skills-hint">
                  <b>{{ stravaAthleteName }}</b> conectado<template v-if="stravaConnectedAt">
                    desde {{ stravaConnectedAt }}
                  </template>.
                  <br>
                  <template v-if="stravaLastSynced">
                    Última sincronização em {{ stravaLastSynced }}.
                  </template>
                  <template v-else>
                    Ainda não sincronizado.
                  </template>
                </p>
                <div class="strava-actions">
                  <button
                    class="secondary-button"
                    type="button"
                    :disabled="stravaBusy"
                    @click="syncStrava"
                  >
                    <UIcon
                      name="i-lucide-refresh-cw"
                      :class="{ spin: stravaSyncing }"
                    />
                    {{ stravaSyncing ? 'Sincronizando...' : 'Sincronizar agora' }}
                  </button>
                  <button
                    class="icon-text-button strava-disconnect"
                    type="button"
                    :disabled="stravaBusy"
                    @click="requestStravaDisconnect"
                  >
                    Desconectar
                  </button>
                </div>
              </template>
              <template v-else-if="stravaConfigured">
                <button
                  class="secondary-button"
                  type="button"
                  :disabled="stravaBusy"
                  @click="connectStravaAccount"
                >
                  <UIcon name="i-lucide-activity" /> {{ stravaConnecting ? 'Abrindo Strava...' : 'Conectar com Strava' }}
                </button>
                <p
                  class="skills-hint"
                  style="margin-top: 10px"
                >
                  Importe suas atividades de cardio do Strava para o acompanhamento. Você será direcionado ao Strava para autorizar o acesso.
                </p>
              </template>
            </template>
          </template>
        </aside>
      </section>
    </main>
  </div>
</template>
