<script setup lang="ts">
import { storeInviteToken } from '~/features/students/invite'

useSeoMeta({
  description: 'Planeje treinos, organize sua alimentação e acompanhe sua evolução em um só lugar.'
})

const route = useRoute()

onMounted(() => {
  const strava = route.query.strava
  if (strava === 'connected' || strava === 'error') {
    return navigateTo({ path: '/profile', query: { strava } }, { replace: true })
  }
  const invite = route.query.invite
  if (typeof invite !== 'string' || !invite.trim()) return
  storeInviteToken(invite)
  return navigateTo(
    readSessionToken() ? { path: '/home', query: { invite } } : { path: '/login', query: { invite } },
    { replace: true }
  )
})

const benefits = [
  { icon: 'i-lucide-dumbbell', title: 'Treinos que cabem na sua rotina', description: 'Organize exercícios, séries e metas do seu jeito.' },
  { icon: 'i-lucide-utensils', title: 'Alimentação sem complicação', description: 'Registre refeições e tenha clareza sobre suas escolhas.' },
  { icon: 'i-lucide-chart-no-axes-combined', title: 'Evolução que você enxerga', description: 'Acompanhe sua constância e celebre cada avanço.' }
]
</script>

<template>
  <div class="public-page">
    <header class="site-header">
      <NuxtLink
        to="/"
        class="brand"
        aria-label="Fitness, página inicial"
      >
        <span class="brand-mark"><UIcon name="i-lucide-activity" /></span>
        <span><b>Fitness</b></span>
      </NuxtLink>

      <nav
        class="header-actions"
        aria-label="Navegação principal"
      >
        <a
          href="#como-funciona"
          class="nav-link"
        >Como funciona</a>
        <a
          href="#planos"
          class="nav-link"
        >Planos</a>
        <NuxtLink
          to="/login"
          class="login-link"
        >Entrar</NuxtLink>
        <NuxtLink
          to="/login"
          class="primary-button header-button"
        >Começar agora <UIcon name="i-lucide-arrow-up-right" /></NuxtLink>
      </nav>
    </header>

    <main>
      <section class="hero-section">
        <div class="hero-copy">
          <p class="eyebrow">
            <span /> sua saúde, no seu ritmo
          </p>
          <h1>Uma rotina mais leve.<br><em>Um você mais forte.</em></h1>
          <p class="hero-description">
            Treinos, alimentação e evolução reunidos em um só lugar para transformar pequenos hábitos em grandes resultados.
          </p>
          <div class="hero-actions">
            <NuxtLink
              to="/login"
              class="primary-button"
            >Começar gratuitamente <UIcon name="i-lucide-arrow-right" /></NuxtLink>
            <a
              href="#planos"
              class="text-button"
            >Ver planos <UIcon name="i-lucide-tag" /></a>
          </div>
          <div class="social-proof">
            <div
              class="avatar-stack"
              aria-hidden="true"
            >
              <span>LM</span><span>JR</span><span>MS</span><span>+</span>
            </div>
            <p><b>Feito para a sua jornada</b><br>começar é o primeiro passo.</p>
          </div>
        </div>

        <div
          class="hero-visual"
          aria-label="Prévia do painel Fitness"
        >
          <div class="sun" /><div class="shape shape-one" /><div class="shape shape-two" />
          <div class="dashboard-card">
            <div class="dashboard-top">
              <span class="mini-brand"><i><UIcon name="i-lucide-activity" /></i> Fitness</span><span class="avatar">A</span>
            </div>
            <p class="dashboard-greeting">
              Olá, Ana <span>✦</span>
            </p>
            <h2>Vamos fazer acontecer?</h2>
            <div class="goal-card">
              <div><span class="goal-icon"><UIcon name="i-lucide-flame" /></span><p>Meta semanal<br><b>3 de 5 treinos</b></p></div><strong>60%</strong>
            </div>
            <div class="progress">
              <span />
            </div>
            <div class="workout-preview">
              <span class="workout-icon"><UIcon name="i-lucide-dumbbell" /></span><div><small>PRÓXIMO TREINO</small><b>Superior · Peito e braços</b><span>45 min · 6 exercícios</span></div><UIcon name="i-lucide-chevron-right" />
            </div>
          </div>
          <div class="floating-card streak-card">
            <span><UIcon name="i-lucide-zap" /></span><p><b>7 dias</b><br>de sequência!</p>
          </div>
          <div class="floating-card nutrition-card">
            <span><UIcon name="i-lucide-apple" /></span><p><b>Alimentação</b><br>no caminho certo</p><UIcon name="i-lucide-check" />
          </div>
        </div>
      </section>

      <section
        id="como-funciona"
        class="benefits-section"
      >
        <p class="eyebrow centered">
          <span /> tudo para evoluir
        </p>
        <h2>Seu bem-estar merece<br>um lugar só dele.</h2>
        <div class="benefit-grid">
          <article
            v-for="benefit in benefits"
            :key="benefit.title"
            class="benefit-card"
          >
            <span class="benefit-icon"><UIcon :name="benefit.icon" /></span>
            <h3>{{ benefit.title }}</h3><p>{{ benefit.description }}</p>
          </article>
        </div>
      </section>

      <section
        id="planos"
        class="public-plans-section"
      >
        <p class="eyebrow centered">
          <span /> planos e assinatura
        </p>
        <h2>Comece grátis.<br>Sem limites quando precisar.</h2>
        <p class="public-plans-subtitle">
          Use o Fitness de graça com até 10 alunos ativos e 5 modelos de treino e de refeição. No plano pago, tudo fica ilimitado.
        </p>

        <div class="public-plan-grid">
          <article class="public-plan-card">
            <div class="public-plan-head">
              <h3>Gratuito</h3>
              <span class="public-plan-badge">Para começar</span>
            </div>
            <p class="public-plan-price">
              <strong>R$ 0</strong><span>/mês</span>
            </p>
            <p class="public-plan-text">
              O essencial para organizar seus treinos e a alimentação.
            </p>
            <ul class="public-plan-list">
              <li><span><UIcon name="i-lucide-check" /></span>Até 10 alunos ativos</li>
              <li><span><UIcon name="i-lucide-check" /></span>Até 5 modelos de treino</li>
              <li><span><UIcon name="i-lucide-check" /></span>Até 5 modelos de refeição</li>
              <li><span><UIcon name="i-lucide-check" /></span>Treinos, alimentação e acompanhamento de evolução</li>
            </ul>
            <NuxtLink
              to="/login"
              class="secondary-button public-plan-cta"
            >Começar gratuitamente</NuxtLink>
          </article>

          <article class="public-plan-card public-plan-card--highlight">
            <div class="public-plan-head">
              <h3>Fitness pago</h3>
              <div class="public-plan-badges">
                <span class="public-plan-badge public-plan-badge--primary">Teste grátis por 3 dias</span>
                <span class="public-plan-badge">Incluído no Tudo</span>
              </div>
            </div>
            <p class="public-plan-price">
              <strong>R$ 50</strong><span>/mês</span>
            </p>
            <p class="public-plan-text">
              Para quem acompanha mais alunos e quer a biblioteca completa sem limites.
            </p>
            <div class="public-plan-cycles">
              <p>Ciclos disponíveis</p>
              <div>
                <div>Mensal<span>R$ 50/mês</span></div>
                <div>Trimestral<span>R$ 142,50/trimestre (-5%)</span></div>
                <div>Anual<span>R$ 540/ano (-10%)</span></div>
              </div>
            </div>
            <ul class="public-plan-list">
              <li><span><UIcon name="i-lucide-check" /></span>Alunos ativos ilimitados</li>
              <li><span><UIcon name="i-lucide-check" /></span>Modelos de treino ilimitados</li>
              <li><span><UIcon name="i-lucide-check" /></span>Modelos de refeição ilimitados</li>
            </ul>
            <NuxtLink
              to="/login"
              class="primary-button public-plan-cta"
            >Começar teste grátis <UIcon name="i-lucide-arrow-right" /></NuxtLink>
          </article>
        </div>

        <p class="public-plans-note">
          Assinatura segura pelo site via Stripe (Checkout e Billing Portal), com teste grátis de 3 dias e cancelamento a qualquer momento. Ao cancelar, seus dados continuam salvos e você volta ao plano gratuito. O Fitness também está incluído no plano Tudo (R$ 60/mês), junto com Finanças e Orçamentos.
        </p>
      </section>
    </main>

    <footer class="legal-footer">
      <span>Fitness © {{ new Date().getFullYear() }} · Desenvolvido por EHS Solutions</span>
      <a href="/app/privacidade/">Política de Privacidade</a>
    </footer>
  </div>
</template>
