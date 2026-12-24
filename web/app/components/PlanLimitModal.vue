<script setup lang="ts">
import { planLimitFeatureLabel, planLimitMessage, planLimitUsage } from '~/features/plan/plan'
import { usePlanLimit } from '~/features/plan/usePlanLimit'
import { usePlan } from '~/features/plan/usePlan'

const { planLimit, close } = usePlanLimit()
const { isAdmin } = usePlan()

const open = computed({
  get: () => Boolean(planLimit.value),
  set: (value: boolean) => {
    if (!value) close()
  }
})

const title = computed(() => planLimitFeatureLabel(planLimit.value?.feature))
const message = computed(() => planLimitMessage(planLimit.value))
const usage = computed(() => planLimitUsage(planLimit.value))
</script>

<template>
  <UModal
    v-model:open="open"
    title="Limite do plano gratuito"
    :description="title"
    :dismissible="true"
  >
    <template #body>
      <div class="plan-limit-body">
        <p class="notice-banner">
          <UIcon name="i-lucide-lock" />
          <span>{{ message }}</span>
        </p>
        <p
          v-if="usage"
          class="plan-limit-usage"
        >
          Uso atual: <b>{{ usage }}</b>
        </p>
        <p class="skills-hint">
          <template v-if="isAdmin">
            Contas ADMIN têm limites ilimitados, mas a biblioteca ainda exige a role do domínio.
          </template>
          <template v-else>
            Assine o plano profissional para acompanhar alunos e salvar modelos sem limite.
          </template>
        </p>
        <div class="form-actions">
          <button
            type="button"
            class="secondary-button"
            @click="close"
          >
            Agora não
          </button>
          <NuxtLink
            v-if="!isAdmin"
            to="/plan"
            class="primary-button"
            @click="close"
          >
            <UIcon name="i-lucide-sparkles" /> Ver plano
          </NuxtLink>
        </div>
      </div>
    </template>
  </UModal>
</template>

<style scoped>
.plan-limit-body {
  display: grid;
  gap: 12px;
}

.plan-limit-body .notice-banner {
  align-items: flex-start;
  margin: 0;
}

.plan-limit-usage {
  margin: 0;
  color: var(--color-text);
  font-size: 13px;
}

.plan-limit-body .skills-hint {
  margin: 0;
}

.plan-limit-body .form-actions {
  align-items: center;
  margin-top: 4px;
}
</style>
