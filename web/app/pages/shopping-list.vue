<script setup lang="ts">
import { useStudentContext } from '~/features/students/useStudentContext'
import { SHOPPING_PERIODS, formatWeight } from '~/features/shopping/shopping'
import { useShoppingList } from '~/features/shopping/useShoppingList'

const { studentId, studentName, loadContext } = useStudentContext()
const { loading, error, period, days, items, totalGrams, checkedCount, load, isChecked, toggle } = useShoppingList(studentId)

onMounted(async () => {
  await Promise.all([loadContext(), load()])
})
definePageMeta({ key: route => route.fullPath })
useSeoMeta({ title: 'Lista de compras' })
</script>

<template>
  <div class="app-shell">
    <AppSidebar active="shopping" />
    <main class="app-main module-page">
      <header class="app-topbar">
        <div><p>PLANEJAMENTO DE COMPRAS</p><h1>Lista de compras</h1></div>
        <div class="topbar-actions">
          <button
            class="round-button"
            aria-label="Atualizar lista"
            :disabled="loading"
            @click="load"
          >
            <UIcon name="i-lucide-refresh-cw" />
          </button>
        </div>
      </header>
      <StudentSwitcher />
      <p
        v-if="studentName"
        class="student-context"
      >
        <UIcon name="i-lucide-user-round" />
        Lista gerada a partir da dieta de <b>{{ studentName }}</b>.
        <NuxtLink :to="{ path: '/diet', query: $route.query }">Ver dieta</NuxtLink>
      </p>
      <section class="module-intro">
        <div>
          <p class="eyebrow">
            <span /> planejamento semanal e mensal
          </p><h2>Sua lista a partir da dieta</h2><p>As quantidades somam os alimentos das refeições do plano e multiplicam pelos dias do período escolhido.</p>
        </div><UIcon name="i-lucide-shopping-cart" />
      </section>
      <div class="history-filters shopping-periods">
        <button
          v-for="option in SHOPPING_PERIODS"
          :key="option.value"
          type="button"
          class="history-filter"
          :class="{ active: period === option.value }"
          @click="period = option.value"
        >
          <UIcon name="i-lucide-calendar-range" /> {{ option.label }}<small>{{ option.hint }}</small>
        </button>
      </div>
      <div
        v-if="loading"
        class="page-state"
      >
        <UIcon
          name="i-lucide-loader-circle"
          class="spin"
        /><p>Montando a lista de compras...</p>
      </div><div
        v-else-if="error"
        class="page-state error-state"
      >
        <UIcon name="i-lucide-circle-alert" /><p>{{ error }}</p><button
          class="primary-button"
          @click="load"
        >
          Tentar novamente
        </button>
      </div><div
        v-else-if="!items.length"
        class="page-state"
      >
        <UIcon name="i-lucide-shopping-basket" /><h2>Nenhum alimento no plano</h2><p>Cadastre refeições na alimentação para gerar a lista de compras.</p><NuxtLink
          :to="{ path: '/diet', query: $route.query }"
          class="primary-button"
        >
          Ir para alimentação
        </NuxtLink>
      </div>
      <template v-else>
        <section class="day-summary">
          <span class="metric-icon orange"><UIcon name="i-lucide-scale" /></span>
          <div>
            <p>TOTAL PARA {{ days }} DIAS</p>
            <strong>{{ formatWeight(totalGrams) }}</strong>
            <small>{{ items.length }} item(ns) · {{ checkedCount }}/{{ items.length }} comprados</small>
          </div>
        </section>
        <section class="shopping-card">
          <ul class="shopping-list">
            <li
              v-for="item in items"
              :key="item.key"
              :class="{ done: isChecked(item.key) }"
            >
              <label>
                <input
                  type="checkbox"
                  :checked="isChecked(item.key)"
                  @change="toggle(item.key)"
                >
                <span>
                  <b>{{ item.name }}</b>
                  <small>{{ formatWeight(item.grams) }}<template v-if="item.portionText"> · {{ item.portionText }}</template></small>
                </span>
              </label>
            </li>
          </ul>
        </section>
      </template>
    </main>
  </div>
</template>
