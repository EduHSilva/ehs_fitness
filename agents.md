# EHS Fitness — Guia do Repositório

## Visão geral

O repositório contém dois clientes para o EHS Fitness:

- `web/`: aplicação web Nuxt 4 / Vue 3 (publicada em `/app/fitness/`).
- `app/`: aplicativo Android nativo em Kotlin + Jetpack Compose (`com.ehs.fitness`).

Não há código de backend neste repositório. Os dois clientes usam a URL configurada
por ambiente para consumir a API externa. O app Flutter legado foi removido.

## Escopo do produto

- **Web**: superfície de gestão. O aluno sem profissional cria e mantém os próprios
  treinos, planos de periodização, agenda e dieta. `HEALTH_PERSONAL` gerencia
  treinos/planos/agenda dos alunos vinculados e `HEALTH_NUTRITIONIST` gerencia a dieta;
  ambos leem o plano completo.
- **App Android**: consulta e execução para o aluno (início, treinos, agenda, dieta,
  registros, perfil e diretório de profissionais). O aluno sem profissional e o próprio
  profissional também cadastram, editam e excluem **treinos** e **refeições** no app; a
  agenda semanal e a gestão de alunos vinculados continuam exclusivas do web. O início
  registra a creatina e recebe treino/cardio automaticamente ao concluir um treino
  quando o acompanhamento está ativado no web, e a tela Registros mostra o calendário
  do mês com os minutos de cardio e as médias.
- O aluno com profissional ativo no domínio fica somente leitura naquele domínio
  (personal → treinos/agenda; nutricionista → dieta).
- Regras completas e matriz de permissões: `regras-negocio.md`. Pendências: `TODO.md`.

## App Android (`app/`)

- Projeto Gradle em `app/`; módulo da aplicação em `app/app/`.
- Código-fonte: `app/app/src/main/java/com/ehs/fitness/`.
- Configuração local: `app/local.properties` (não versionado), com
  `fitness.apiBaseUrl`, `fitness.googleWebClientId` e `fitness.siteBaseUrl`; as mesmas
  chaves existem como variáveis `FITNESS_API_BASE_URL`, `FITNESS_GOOGLE_WEB_CLIENT_ID` e
  `FITNESS_SITE_BASE_URL` (vazio = host de `apiBaseUrl`, usado também em
  `/app/fitness/plan`).
- Recursos: `app/app/src/main/res/` (tema claro/escuro, ícones, strings).

Organização do código:

```text
core/
  network/        # cliente HTTP, envelope da API, erros
  prefs/          # SharedPreferences
  session/        # sessão autenticada persistida
  settings/       # tema claro/escuro
  links/          # páginas institucionais (privacidade, senha)
  events/         # aviso de dados alterados entre telas
  ui/theme/       # tokens visuais
  ui/components/  # componentes Compose compartilhados
data/
  remote/         # DTOs e interfaces Retrofit
  mappers/        # DTO -> modelo de domínio
  model/          # modelos usados pelas telas
  repository/     # casos de uso de acesso à API
domain/           # regras puras (auth, workouts, diet, tracking, subscription) + testes JVM
feature/          # auth, home, workouts, diet, history, professionals, profile, subscription
navigation/       # Routes e FitnessApp (drawer, top bar, bottom bar, NavHost)
di/               # AppContainer (injeção manual)
```

Regras para Kotlin/Compose:

- Chamadas HTTP ficam em `data/remote` (contrato) e `data/repository` (uso). Telas e
  ViewModels não montam URL nem payload.
- Validação, normalização e formatação puras ficam em `domain/`, cobertas por testes
  em `app/app/src/test/java/com/ehs/fitness/domain/`.
- Cada tela tem um ViewModel com `StateFlow`; a tela apenas coleta o estado e dispara
  ações. Erros de rede são convertidos em mensagem com `userMessage(...)`.
- Use os tokens de `core/ui/theme` (`MaterialTheme.colorScheme` e
  `FitnessTheme.colors`); não escreva hex nos componentes.
- O app é somente pt-BR. Envie `Accept-Language: pt_BR` (o backend compara o valor
  exato) e `observation` (não `obs`) nos alimentos.
- Cadastro do próprio plano no app: treinos (`feature/workouts/WorkoutForm*`) e
  refeições (`feature/diet/DietForm*`) podem ser criados, editados e excluídos quando
  não há profissional ativo no domínio. Profissionais editam apenas o próprio plano;
  a gestão de alunos vinculados continua exclusiva do web. O gate usa
  `GET /fitness/students/links` (`StudentRepository`) + as roles da sessão: com vínculo
  ativo, a lista mostra "Gerenciado por <profissional>" e os formulários abrem em modo
  somente leitura. Agenda semanal permanece sem cadastro no app.
- Plano/assinatura: o **Perfil** mostra o status via `GET /payments/subscriptions/me`
  (`feature/subscription/`, `SubscriptionRepository`), os limites do plano gratuito e um
  atalho para a página de planos no site (`/app/fitness/plan`). A compra/portal não
  acontece no app. O 402 `PLAN_LIMIT_EXCEEDED` é interceptado no `ApiClient`
  (`PlanLimitExceededException`) e exibido pelo `PlanLimitDialog` global
  (`PlanLimitCenter.handle`), com atalho para o site; ADMIN aparece como ilimitado.
- A aba **Profissionais** (`feature/professionals/`) lista personal trainers e
  nutricionistas ativos (`GET /fitness/professionals`) com busca por nome e filtro por
  especialidade; por ora é somente listagem, sem convite.
- Executar um treino é permitido: a tela de execução mostra o exercício atual e o
  cronômetro de descanso. O progresso fica apenas no app (`SharedPreferences`), não é
  enviado à API e precisa sobreviver a sair da tela ou encerrar o processo. A exceção é
  a carga do exercício atual: o ajuste é salvo no aparelho (`LoadOverrideRepository`, por
  conta e exercício) e vale nas próximas execuções. Quando a API aceita
  (`PUT /fitness/workout/load`), a carga também vai para o plano e o ajuste local é
  dispensado; com profissional ativo (`403`) ou sem conexão, o ajuste permanece apenas
  no app, com aviso na tela.
- Ao concluir a execução, o app grava o registro do dia (`WorkoutLogRepository` →
  `PUT /fitness/workout/log`): upsert idempotente por aluno + data, com `workout_id`,
  cardio e notas. O ajuste de carga que muda o valor também vira delta
  (`POST /fitness/workout/log/load`), independente do resultado do
  `PUT /fitness/workout/load`; sem conexão o delta fica numa fila em `SharedPreferences`
  (`LoadChangeQueueRepository`) e é reenviado ao abrir o início ou concluir outro treino.
  As regras puras da fila/deduplicação estão em `domain/workouts/LoadChanges.kt`.
- Cardio é uma etapa única por tempo (`duration_seconds`), nunca séries × repetições.
- O acompanhamento diário (creatina, treino e cardio em minutos) é definido no web
  (`GET/PUT /fitness/config/user`); o app registra e exibe
  (`GET/PUT /fitness/config/history`). A creatina é marcada na home; treino e cardio são
  preenchidos ao concluir um treino (cardio = soma dos `duration_seconds` dos exercícios
  de cardio concluídos) e aparecem na home como status somente leitura. O histórico é
  escrito apenas pelo aluno; o profissional com vínculo ativo lê os registros em modo
  somente leitura (`GET /fitness/config/history?from=&to=&student_id=`). O app expõe a
  tela Registros (calendário mensal, filtro por tipo, minutos de cardio por dia e média
  por dia de cardio) com os tipos ativos na configuração. O registro de treino
  (`/fitness/workout/log` + deltas de carga) é complementar a este acompanhamento: ele
  guarda qual treino foi feito no dia e a evolução de carga, enquanto `config/history`
  segue sendo a fonte do cartão do início e da tela Registros.
- Novas dependências entram em `app/gradle/libs.versions.toml` e são referenciadas por
  alias em `app/app/build.gradle.kts`.

Comandos, executados em `app/` (Windows: `gradlew.bat`):

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:lintDebug
```

### Limitações conhecidas do backend de fitness

O app contorna o que dá e o restante está registrado no TODO do backend:

- A agenda é lida em `GET /fitness/workouts/week` (7 dias; `workoutId` nulo = descanso) e
  gravada com `PUT /fitness/workouts/week`. `PUT /fitness/workout` aceita `dayOfWeek` no
  DTO, mas o handler o ignora.
- `GET /fitness/workouts` e `GET /fitness/diet/meals` devolvem `data: []` quando vazios
  (os clientes também tratam `null` como lista vazia). A refeição traz
  `food_id`/`food_name` e os macros por 100 g (`calories`, `protein`, `carbs`, `fat`,
  `fiber`); a edição remonta o formulário a partir desse `GET`. O catálogo global é a
  TACO (597 itens) mais um complemento curado de suplementos/industrializados (whey,
  barras, bebidas vegetais etc.), sincronizado por `code` no boot. A busca e a refeição
  também trazem `portion_label`/`portion_grams` (medida caseira de referência, ex.:
  fatia = 25 g); a quantidade continua em gramas e os clientes usam a porção só como atalho.
- `GET /fitness/workout?id=` e `GET /fitness/diet/meal?id=` respondem 404 para id
  inexistente.
- Planos de periodização: `GET/POST /fitness/plans`, `GET|PUT|DELETE /fitness/plans/{id}`
  e `POST /fitness/plans/{id}/activate` (um plano `ACTIVE` por aluno). O payload envia
  `{name, start_date, duration_weeks, phases[{type, duration_weeks,
  load_adjustment_percent, notes, workout_ids[]}]}`; a resposta traz `status`,
  `current_week` e as fases com `position` e datas derivadas. O app ainda não tem tela de
  planos (consulta virá depois) — o contrato já é o que ele vai consumir.
- `GET /payments/subscriptions/me` (serviço `payments`) devolve a assinatura e o
  entitlement do app (`apps.FITNESS`: `plan`, `features.unlimitedStudents`,
  `features.unlimitedLibrary`, limites `activeStudents`/`workoutTemplates`/
  `mealTemplates`; ADMIN = `PAY` sem assinatura). A biblioteca de modelos e os gates 402
  `PLAN_LIMIT_EXCEEDED` (`{code, feature, limit, current, message}`) ficam no web; no app
  ficam só o status e o atalho para o site.
- `GET /fitness/professionals` lista personal trainers e nutricionistas ativos
  (`id`, `name`, `domains`) para o diretório do app. Agrega as roles `HEALTH_PERSONAL`
  e `HEALTH_NUTRITIONIST` via `users` (`/internal/profiles/by-role`), exige chamada
  autenticada pelo gateway e responde `503` se o serviço `users` falhar.
- Existe vínculo aluno ↔ profissional com convites por e-mail (`/fitness/students`):
  o profissional usa `student_id` (nunca `user_id`) para ler/gravar o plano do aluno
  vinculado; o backend responde 403 quando o aluno tem profissional ativo no domínio.
  O aluno consulta os próprios vínculos em `GET /fitness/students/links` (domínio,
  profissional); os clientes usam isso para o gate somente leitura e o aviso
  "Gerenciado por <profissional>".
- O exercício do treino carrega `duration_seconds` (cardio por tempo; 0 = séries e
  repetições). `GET/PUT /fitness/config/user` aceitam `student_id` para qualquer
  profissional com vínculo ativo; `GET /fitness/config/history` sem parâmetros responde
  404 sem registro no dia, e com `from`/`to` devolve a lista do intervalo (máx. 366 dias)
  e aceita `student_id` para leitura pelo profissional vinculado.
- Registro de treino: `PUT /fitness/workout/log` (upsert diário, `date` ausente = hoje),
  `GET /fitness/workout/log?date=` (404 sem registro), `GET /fitness/workout/logs` e
  `GET /fitness/workout/log/loads` (`from`/`to`, máx. 366 dias). O aluno grava sempre os
  próprios registros, inclusive com personal ativo (a regra do plano não vale aqui);
  `student_id` de outro aluno responde `403`. A leitura aceita `student_id` para qualquer
  profissional com vínculo ativo. `POST /fitness/workout/log/load` só cria linha quando a
  carga muda (deduplicada contra a última mudança ou a carga do plano) e responde
  `created: false` quando nada foi gravado.
- `/users/auth/me` devolve `token: null`: os clientes preservam o token local até um 401.
- Carga, descanso e observações são opcionais: campo vazio vai como `null` no payload.

## Web (`web/`)

- Rotas e composição visual: `web/app/pages/`.
- Componentes visuais compartilhados: `web/app/components/`.
- Infraestrutura compartilhada, como cliente autenticado: `web/app/composables/`.
- Tipos transversais: `web/app/types/`.
- Funcionalidades de domínio: `web/app/features/<domínio>/`.
- Acompanhamento diário: `/tracking` usa `features/tracking/` e a configuração do aluno
  (`/fitness/config/user`); treinos cardio usam duração em minutos no formulário.
  `/history` usa a mesma feature para o calendário mensal (`fetchTrackingHistory`,
  `history.ts` puro + `useTrackingHistory`), somente leitura para aluno e profissional.
  O calendário mostra os minutos de cardio em cada dia e a média por dia de cardio nas
  estatísticas; está em `pages/history.vue` e o acesso pelos alunos vinculados em
  `pages/students.vue`.
- Planos de periodização: `/plans` usa `features/plans/` — `periodization.ts` (puro:
  encadeamento das fases, datas, rótulos e validação local), `plans.api.ts` e
  `usePlans.ts`. O formulário define nome, início, duração em semanas e fases
  sequenciais (adaptação/progressão/deload) com semanas, ajuste de carga em %, observação
  e treinos vinculados; a linha do tempo é pré-visualizada antes de salvar. Ativar e
  excluir pedem confirmação; o aluno com personal ativo vê a tela em somente leitura
  ("Gerenciado por <profissional>").
- Proxy da API: `web/server/api/[...path].ts`.
- Configuração local: `web/.env`, com `URL_API`.

Cada domínio web segue esta estrutura:

```text
features/<domínio>/
  types.ts             # modelos do domínio
  <domínio>.api.ts     # contrato e chamadas HTTP
  use<Domínio>.ts      # estado, validações e casos de uso da tela
  *.repository.ts      # somente persistência local intencional
```

Regras para Vue/Nuxt:

- Páginas não devem conter chamadas HTTP, tipos de domínio, acesso a `localStorage`, transformação de payload ou regras de negócio.
- Chamadas HTTP ficam em `*.api.ts`; estado, validação e tratamento de carregamento/erro ficam em `use<Domínio>.ts`.
- Não use mocks persistidos no navegador para simular recursos da API. Se o contrato ainda não estiver disponível, crie a função de integração, marque o ponto com `TODO` e apresente o erro ao usuário.
- O armazenamento local de token e usuário autenticado é permitido como persistência de sessão, não como fonte de dados de domínio.
- A área profissional é identificada pelas roles `HEALTH_PERSONAL`/`HEALTH_NUTRITIONIST`. O aluno com profissional ativo no domínio deve ver o plano em modo somente leitura (sem botões de criar/editar/excluir, com aviso "Gerenciado por <profissional>"); o gate usa `GET /fitness/students/links` (feature `students/useManagedLinks.ts`) e não depende do 403.
- Ao integrar o plano de um aluno, envie `student_id` (nunca `user_id`) e valide o papel no domínio: personal escreve treinos/agenda e nutricionista escreve dieta; ambos leem o plano completo.
- O componente `StudentSwitcher` (agenda, treinos, dieta, acompanhamento e registros) alterna o aluno consultado pelo profissional; a opção "Eu mesmo" é o padrão e a seleção viaja na query (`studentId`, `domain`, `linkId`, `studentName`). As páginas usam `definePageMeta({ key: route => route.fullPath })` para recarregar ao trocar de aluno.
- O web é a única superfície de gestão de plano; o app é consulta. Não mova criação/edição para o app.

Comandos, executados em `web/`:

```bash
pnpm dev
pnpm lint
pnpm typecheck
pnpm build
pnpm preview
```

O projeto declara `pnpm@11.9.0`. Use ESLint antes de entregar alterações web. Caso `typecheck` falhe por dependências ausentes ou incompatíveis, registre a falha e não a contorne alterando tipos sem necessidade.

## Qualidade e mudanças

- Adicione testes focados ao introduzir lógica nova: testes JVM em
  `app/app/src/test/java/com/ehs/fitness/domain/` no Android e testes para
  composables/serviços no web quando a infraestrutura estiver disponível.
- Preserve alterações não relacionadas já presentes no diretório de trabalho.
- Não versione `.env`, `local.properties`, tokens ou outras credenciais.
- Prefira commits curtos e específicos, por exemplo `refactor workout web feature`.
