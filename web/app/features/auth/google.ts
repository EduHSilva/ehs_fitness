export type GoogleTokenResponse = { credential?: string }

export type GooglePromptNotification = {
  isNotDisplayed?: () => boolean
  isSkippedMoment?: () => boolean
}

export type GoogleIdentity = {
  initialize: (options: {
    client_id: string
    callback: (response: GoogleTokenResponse) => void
    auto_select?: boolean
    cancel_on_tap_outside?: boolean
  }) => void
  renderButton: (parent: HTMLElement, options: Record<string, unknown>) => void
  prompt: (momentListener?: (notification: GooglePromptNotification) => void) => void
}

type GoogleWindow = Window & {
  google?: {
    accounts?: {
      id?: GoogleIdentity
    }
  }
}

/** Carrega o Google Identity Services uma única vez e devolve a API de ID token. */
export async function loadGoogleIdentity(): Promise<GoogleIdentity> {
  const w = window as GoogleWindow
  if (!w.google?.accounts?.id) {
    const existing = document.querySelector<HTMLScriptElement>('script[data-google-gsi]')
    if (existing) {
      if (!w.google?.accounts?.id) {
        await new Promise<void>((resolve, reject) => {
          existing.addEventListener('load', () => resolve(), { once: true })
          existing.addEventListener('error', () => reject(new Error('Falha ao carregar o Google')), { once: true })
        })
      }
    } else {
      await new Promise<void>((resolve, reject) => {
        const script = document.createElement('script')
        script.src = 'https://accounts.google.com/gsi/client'
        script.async = true
        script.defer = true
        script.dataset.googleGsi = 'true'
        script.onload = () => resolve()
        script.onerror = () => reject(new Error('Falha ao carregar o Google'))
        document.head.appendChild(script)
      })
    }
  }
  if (!w.google?.accounts?.id) throw new Error('Google indisponível')
  return w.google.accounts.id
}

/** Lê o e-mail do payload do ID token só para exibição; a validação é do backend. */
export function decodeGoogleIdTokenEmail(token: string): string {
  try {
    const payload = token.split('.')[1]
    if (!payload) return ''
    const base64 = payload.replace(/-/g, '+').replace(/_/g, '/')
    const padded = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=')
    const decoded = atob(padded)
    const data = JSON.parse(decoded) as { email?: unknown }
    return typeof data.email === 'string' ? data.email : ''
  } catch {
    return ''
  }
}

type GooglePromptHandlers = {
  onCredential: (token: string) => void
  onUnavailable?: () => void
}

/**
 * Fluxo de vínculo Google fora da tela de login: inicializa o GSI e abre o seletor
 * de contas ao clique do botão, entregando o ID token para o chamador.
 */
export function useGoogleIdentityPrompt(handlers: GooglePromptHandlers) {
  const config = useRuntimeConfig()
  const enabled = computed(() => Boolean(config.public.googleClientId))
  const failed = ref(false)
  let googleId: GoogleIdentity | null = null
  let initPromise: Promise<GoogleIdentity | null> | null = null

  async function ensureGoogle(): Promise<GoogleIdentity | null> {
    if (!enabled.value) return null
    if (googleId) return googleId
    if (!initPromise) {
      initPromise = (async () => {
        try {
          const id = await loadGoogleIdentity()
          id.initialize({
            client_id: config.public.googleClientId as string,
            callback: (response) => {
              if (response.credential) handlers.onCredential(response.credential)
            }
          })
          googleId = id
          return id
        } catch {
          failed.value = true
          return null
        }
      })()
    }
    return initPromise
  }

  function trigger(id: GoogleIdentity) {
    id.prompt((notification) => {
      if (notification.isNotDisplayed?.() || notification.isSkippedMoment?.()) {
        handlers.onUnavailable?.()
      }
    })
  }

  function promptGoogle() {
    if (!enabled.value) {
      handlers.onUnavailable?.()
      return
    }
    if (googleId) {
      trigger(googleId)
      return
    }
    void ensureGoogle().then((id) => {
      if (id) trigger(id)
      else handlers.onUnavailable?.()
    })
  }

  onMounted(() => {
    if (enabled.value) void ensureGoogle()
  })

  return { enabled, failed, promptGoogle }
}
