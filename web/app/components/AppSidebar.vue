<script setup lang="ts">
defineProps<{ active: 'home' | 'diet' | 'shopping' | 'workouts' | 'plans' | 'agenda' | 'tracking' | 'history' | 'students' | 'library' | 'plan' | 'profile' | 'export' }>()

const router = useRouter()
const { isProfessional, clear } = useSession()

function logout() {
  clear()
  router.push('/login')
}
</script>

<template>
  <aside class="app-sidebar">
    <NuxtLink
      to="/home"
      class="brand app-brand"
    ><span class="brand-mark"><UIcon name="i-lucide-activity" /></span><span><b>Fitness</b></span></NuxtLink>
    <nav
      class="app-nav"
      aria-label="Navegacao do aplicativo"
    >
      <NuxtLink
        to="/home"
        :class="{ active: active === 'home' }"
      ><UIcon name="i-lucide-house" /> Inicio</NuxtLink>
      <NuxtLink
        to="/diet"
        :class="{ active: active === 'diet' }"
      ><UIcon name="i-lucide-utensils" /> Alimentacao</NuxtLink>
      <NuxtLink
        to="/shopping-list"
        :class="{ active: active === 'shopping' }"
      ><UIcon name="i-lucide-shopping-cart" /> Lista de compras</NuxtLink>
      <NuxtLink
        to="/workouts"
        :class="{ active: active === 'workouts' }"
      ><UIcon name="i-lucide-dumbbell" /> Treinos</NuxtLink>
      <NuxtLink
        to="/plans"
        :class="{ active: active === 'plans' }"
      ><UIcon name="i-lucide-layers" /> Planos</NuxtLink>
      <NuxtLink
        to="/agenda"
        :class="{ active: active === 'agenda' }"
      ><UIcon name="i-lucide-calendar-days" /> Agenda</NuxtLink>
      <NuxtLink
        to="/tracking"
        :class="{ active: active === 'tracking' }"
      ><UIcon name="i-lucide-heart-pulse" /> Acompanhamento</NuxtLink>
      <NuxtLink
        to="/history"
        :class="{ active: active === 'history' }"
      ><UIcon name="i-lucide-calendar-check" /> Registros</NuxtLink>
      <NuxtLink
        v-if="isProfessional"
        to="/students"
        :class="{ active: active === 'students' }"
      ><UIcon name="i-lucide-users" /> Alunos</NuxtLink>
      <NuxtLink
        v-if="isProfessional"
        to="/library"
        :class="{ active: active === 'library' }"
      ><UIcon name="i-lucide-library" /> Biblioteca</NuxtLink>
      <NuxtLink
        v-if="isProfessional"
        to="/plan"
        :class="{ active: active === 'plan' }"
      ><UIcon name="i-lucide-credit-card" /> Assinatura</NuxtLink>
    </nav>
    <div class="sidebar-bottom">
      <NuxtLink
        to="/export"
        :class="{ active: active === 'export' }"
      >
        <UIcon name="i-lucide-file-down" /> Exportar plano
      </NuxtLink>
      <NuxtLink
        to="/profile"
        :class="{ active: active === 'profile' }"
      >
        <UIcon name="i-lucide-settings-2" /> Configuracoes
      </NuxtLink>
      <button
        type="button"
        @click="logout"
      >
        <UIcon name="i-lucide-log-out" /> Sair
      </button>
      <p class="sidebar-credit">
        Desenvolvido por EHS Solutions
      </p>
    </div>
  </aside>
</template>
