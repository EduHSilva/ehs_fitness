# Regras de negócio — EHS Fitness

> Plataforma (auth, roles, isolamento): `D:/Projetos/ehs_microservices/regras-negocio.md`.
> O serviço `fitness` é um app Go; o login e as roles vêm do `users`.
> Pendências de implementação: `TODO.md` (clientes) e `D:/Projetos/ehs_microservices/TODO.md`.

## Marca

- Nome exibido na web e no app: **Fitness**. Cor de marca indigo (`#4F46E5`).
- Web (sidebar, landing, login) e app (drawer, login, perfil) exibem "Desenvolvido por
  EHS Solutions".

## Escopo dos clientes

- **Web** é a superfície de gestão. O aluno sem profissional cria e mantém os próprios
  treinos, agenda e dieta; o personal trainer e o nutricionista gerenciam os alunos
  vinculados. Nas telas de plano e acompanhamento o profissional alterna o aluno
  consultado por um seletor, com o próprio usuário selecionado por padrão.
- **App Android** cobre consulta e execução para o aluno (início, treinos, agenda,
  dieta, registros, perfil e diretório de profissionais) e o cadastro do **próprio**
  plano quando não há profissional ativo no domínio: treinos e refeições podem ser
  criados, editados e excluídos no app pelo aluno sem vínculo e pelo próprio
  profissional. A agenda semanal e a gestão de alunos vinculados continuam exclusivas
  do web.
- O servidor não distingue o tipo de cliente. O modo somente leitura do app é regra de
  interface; a autorização real continua sendo validada pela API.

## Acesso e papéis

- Roles: `HEALTH_USER` (aluno), `HEALTH_PERSONAL` (personal trainer) e
  `HEALTH_NUTRITIONIST` (nutricionista). Todas entram com `app: FITNESS`.
- `HEALTH_PERSONAL` e `HEALTH_NUTRITIONIST` ganham empresa automática no cadastro
  ("<nome> personal" / "<nome> nutricionista").
- O gateway valida `aud` + role `HEALTH_*`. O serviço `fitness` valida o vínculo
  aluno ↔ profissional, o domínio do profissional e se o aluno está em modo somente
  leitura.
- `ADMIN` tem acesso administrativo pela regra da plataforma, mas não tem fluxo de
  gestão de alunos no produto.

### Cadastro com CPF e vínculo Google

- Todo cadastro exige **CPF válido e único** (11 dígitos, normalizado sem máscara). O
  backend é a fonte da verdade: CPF inválido ou validação inválida responde `400`; CPF
  já cadastrado responde `409`. O cadastro continua respondendo `202` genérico (sem
  revelar existência de conta); e-mail já existente também responde `202` sem criar
  nova conta.
- Web e app exibem o campo CPF em todos os fluxos de cadastro (aluno, personal e
  nutricionista), com máscara `000.000.000-00` e mensagem do backend para `400`/`409`.
- O vínculo Google no cadastro é opcional: o cliente obtém o ID token pelo fluxo
  Google existente (GSI no web, Credential Manager no app) e envia `tokenGmail` no
  corpo de `POST /users/auth/register`. Token inválido responde `400`; Google já
  vinculado a outra conta responde `409`.
- `POST /users/auth/login` com `tokenGmail` só entra em conta existente já vinculada ao
  Google; sem vínculo responde `401` com orientação para entrar com e-mail/senha e
  vincular no perfil, **sem criar conta automaticamente**. O frontend não
  auto-provisiona conta e trata esse `401` como orientação de vínculo, não como sessão
  expirada.
- As respostas de login, `GET /users/auth/me` e `PUT /users/auth/password` incluem
  `cpf`, `googleLinked` e `googleEmail` (o ID token do Google nunca é persistido nem
  devolvido).
- `POST /users/auth/google/link` (JWT) recebe `{"tokenGmail":"..."}` e vincula o Google
  à conta autenticada: `200` idempotente para o mesmo Google, `400` token inválido e
  `409` conflito (Google já vinculado a outra conta ou conta já vinculada a outro
  Google). `DELETE /users/auth/google/unlink` (JWT) desvincula: `200` idempotente e
  `409` quando a conta não possui senha local.
- No perfil (web e app), a seção "Conta Google" mostra `googleEmail` quando vinculada
  ou "não vinculada", oferece **Vincular Google** e **Desvincular** (com confirmação),
  exibe mensagens de sucesso/erro do backend e atualiza o usuário pelo retorno ou por
  `/users/auth/me`.

### Matriz de permissões

| Ação | Aluno sem profissional no domínio | Aluno com profissional no domínio | Personal trainer | Nutricionista |
| --- | --- | --- | --- | --- |
| Ver o próprio plano / do aluno vinculado | Sim | Sim | Próprio + alunos | Próprio + alunos |
| Criar, editar e excluir treino/agenda | Sim | Não | Próprio + alunos vinculados | Próprio (leitura dos alunos) |
| Criar, editar e excluir plano de periodização | Sim | Não | Próprio + alunos vinculados | Próprio (leitura dos alunos) |
| Criar, editar e excluir refeição | Sim | Não | Próprio (leitura dos alunos) | Próprio + alunos vinculados |
| Listar/gerenciar alunos e convites | Não | Não | Sim | Sim |
| Ver config e acompanhamento diário | Sim | Sim | Próprio + alunos (registros somente leitura) | Próprio + alunos (registros somente leitura) |
| Registrar treino do dia e mudanças de carga | Sim | Sim (dado de atividade) | Próprio | Próprio |
| Ler registro de treino/carga do aluno vinculado | Não | Não | Sim (vínculo ativo) | Sim (vínculo ativo) |

- "Profissional no domínio" significa personal para treinos/agenda e nutricionista
  para dieta. O aluno pode ter os dois ao mesmo tempo; cada vínculo bloqueia a edição
  apenas no seu domínio.
- Sem vínculo ativo no domínio, o aluno volta a poder editar aquele domínio.
- Ser profissional não impede manter o próprio plano: o papel acrescenta a gestão de
  alunos, não substitui a experiência de aluno.

## Vínculo aluno ↔ profissional

- O profissional convida o aluno **por e-mail**. O vínculo só existe depois que o aluno
  aceita; antes disso o profissional não vê nenhum dado do aluno.
- O convite só pode ser aceito por uma conta com role `HEALTH_USER` cujo e-mail seja o
  convidado. Se a pessoa ainda não tem conta, precisa se cadastrar como aluno antes de
  aceitar.
- Pode haver **no máximo um profissional ativo por domínio**: um personal e um
  nutricionista. Um novo vínculo no mesmo domínio exige encerrar o anterior.
- Convites pendentes expiram (prazo padrão: 7 dias), podem ser reenviados e revogados.
- Qualquer um dos dois lados pode encerrar o vínculo a qualquer momento.
- Se o aluno perder a role `HEALTH_USER` ou o profissional perder a role do domínio, o
  vínculo deixa de valer e o acesso é revogado.
- O profissional não edita dados da conta do aluno (nome, e-mail, senha, roles). Ele vê
  nome, e-mail, objetivo e o plano.
- Um profissional não pode convidar a própria conta, nem uma conta que já tenha role de
  profissional (`409 inviteProfessional`): quem gerencia não é convidado como aluno.
- O aluno consulta os próprios vínculos ativos em `GET /fitness/students/links` para saber
  quem gerencia cada domínio; a consulta exige `HEALTH_USER` (403 caso contrário).

## Propriedade e acesso aos dados

- Todo treino, refeição e agendamento pertence ao **aluno** (`student_id`), não ao autor.
  O autor da última escrita é registrado (`author_id`) para auditoria.
- As rotas de leitura e escrita aceitam `student_id` opcional; ausente = o próprio
  usuário do token. O cliente nunca envia `user_id` para escolher outro aluno.
- Escrita do profissional exige vínculo ativo e role do domínio. Escrita do aluno é
  recusada quando há profissional ativo naquele domínio. Falha de permissão = 403.
- Aluno inexistente ou sem vínculo ativo = 404, para não revelar a existência da conta.
- Ao encerrar o vínculo, os planos permanecem com o aluno e ele recupera a edição; o
  profissional perde o acesso.
- Configurações e acompanhamento diário são privados do aluno; o profissional não
  acessa.
- O catálogo base de exercícios é curado e global; o catálogo de alimentos é global.
- Cada usuário pode criar e editar exercícios na própria biblioteca, visíveis apenas
  para ele (`POST`/`PUT /fitness/workout/exercises`). O profissional usa a própria
  biblioteca ao montar planos dos alunos; a base curada não é editável pelos clientes.
- Listagens vazias devem devolver `[]`, nunca `null`.

## Treinos

- Um treino tem nome e dia da semana (1–7). Só pode existir **um treino por dia** para
  o mesmo aluno; dia 0 significa "não agendado".
- Nome é único por aluno; cada treino precisa de pelo menos um exercício.
- A agenda é gravada em bloco com os 7 dias (`PUT /fitness/workouts/week`), cada treino
  em no máximo um dia, todos do aluno-alvo. A gravação substitui a semana inteira.
- A leitura da agenda deve ser própria (`GET /fitness/workouts/week`), em vez de cada
  cliente derivar a semana do `dayOfWeek`.
- Exercício: referência ao catálogo, séries, repetições, carga, descanso e observações.
  Carga, descanso e observações são opcionais e vão como `null` quando vazios.
- A ordem dos exercícios no treino é definida no cadastro (`position`) e preservada na
  leitura; o app executa os exercícios nessa ordem.
- O descanso entre séries é definido por exercício, em segundos (`rest_seconds`), no
  cadastro do treino (web ou app); o app usa esse valor no cronômetro de execução.
- Técnicas avançadas são definidas por exercício **na prescrição do treino**
  (`ExerciseWorkout`), não no catálogo; vazio = séries normais e os campos são
  retrocompatíveis (zero/vazio = sem técnica):
  - **Drop set** (`technique=drop_set`): `technique_sets` (1–5 mini-séries) e
    `drop_percent` (5–50%) de redução da carga.
  - **Rest-pause** (`technique=rest_pause`): `technique_sets` (1–5 mini-séries),
    `rest_pause_seconds` (5–60) de descanso curto e `rest_pause_reps` (1–30)
    repetições extras.
  - **Bi-set** (`technique=bi_set`): `technique_group` (1–99) pareia exatamente dois
    exercícios de musculação do mesmo treino; um grupo com um só exercício ou com mais
    de dois é recusado.
- Cardio (`duration_seconds > 0`) não aceita técnica avançada. A API valida os limites
  no create/edit e responde `400`; parâmetros que não pertencem à técnica escolhida são
  descartados. O `GET` de treino, a lista (`GET /workouts`) e a agenda
  (`GET /workouts/week`, que passou a incluir `exercises`) devolvem os campos.
- Execução no app: o drop set encadeia as mini-séries após a última série normal com a
  carga reduzida pelo percentual (sem descanso longo); o rest-pause faz o descanso curto
  e as repetições extras; o bi-set alterna os dois exercícios sem descanso e descansa ao
  completar a rodada do par. A carga ajustada continua sendo a base do plano.
- Cardio é prescrito por tempo em `duration_seconds` (0 = exercício de séries e
  repetições). No cadastro (web e app) o cardio usa duração em **minutos** e assume
  1 série/0 repetições; a execução no app mostra uma etapa única por tempo em vez de
  séries.
- Não há status/ciclo de vida do treino. Padrão da interface: 3 séries × 12 repetições.
- Só o aluno autorizado ou o profissional do domínio edita/exclui.
- Durante a execução no app, a carga do exercício atual pode ser ajustada. O ajuste é
  salvo no aparelho por conta e exercício e vale para as próximas execuções. Quando
  houver conexão e a regra de escrita do plano permitir, ele também é gravado no plano
  (`PUT /fitness/workout/load`, `workout_id` + `exercise_id` + `load`) e o ajuste local é
  dispensado. Aluno com profissional ativo recebe `403`: nesse caso (ou sem conexão) a
  carga continua valendo apenas no app, com aviso na tela. Independentemente do
  resultado do `PUT`, o ajuste que realmente muda o valor também vai para o registro de
  treino como delta de carga (ver Registro de treino).

## Planos de treino (periodização)

- O plano de treino é o macrocliclo do aluno: nome, data de início, duração em semanas e
  status (`DRAFT`, `ACTIVE`, `ENDED`). A duração fica entre 1 e 104 semanas (90 dias ≈ 13
  semanas); o plano nasce como rascunho e só entra em vigor ao ser ativado.
- O plano pertence ao aluno (`student_id`) e registra o autor da última escrita
  (`author_id`), como treinos e refeições. Nome é único por aluno.
- Fases sequenciais tipadas: `ADAPTATION` (adaptação), `PROGRESSION` (progressão de carga)
  e `DELOAD` (deload). Cada fase tem duração em semanas (1–52), ajuste de carga em %,
  observação e os treinos da fase. No máximo 12 fases.
- As fases não se sobrepõem: são encadeadas na ordem enviada e a soma das semanas deve ser
  igual à duração do plano.
- Ajuste de carga: entre `-60%` e `+50%`; o deload exige ajuste negativo e as demais fases
  não podem reduzir a carga. O percentual incide sobre a carga dos exercícios dos treinos
  da fase na execução (o app aplica localmente; o backend não reescreve os treinos).
  Referência prática usada nos defaults: o deload reduz de 40% a 60% do volume/carga e a
  progressão fica na faixa de 2,5% a 10% por semana.
- Cada fase referencia treinos já cadastrados do aluno (`workout_ids`), sem duplicar
  exercícios; excluir um treino remove o vínculo da fase e a fase mantém os demais.
- No máximo **um plano ativo por aluno**: ativar um plano encerra o anterior (`ENDED` com
  `ended_at`) na mesma transação; ativar o plano já ativo é idempotente.
- Escrita segue a regra de propriedade: aluno sem personal ativo escreve o próprio plano;
  personal com vínculo ativo escreve o do aluno vinculado; aluno com personal ativo recebe
  `403`. Nutricionista não escreve planos (`403`) e lê o plano do aluno vinculado.
- Leitura: o próprio aluno e qualquer profissional com vínculo ativo no domínio.
- O web é a superfície de gestão (`/plans`). O app ainda não tem tela de planos nesta
  entrega; o contrato abaixo já é o que o app vai consumir (consulta do plano ativo e das
  fases).

## Dieta

- Refeição: nome (único por aluno), horário e pelo menos um alimento.
- Alimento: referência ao catálogo (valores por 100 g), quantidade e observação. O campo
  correto é `observation` (não `obs`). O catálogo global é a TACO (597 itens) mais um
  complemento curado de suplementos e industrializados comuns (whey, barras, bebidas
  vegetais etc.), com valores médios de rótulo; o seed sincroniza por `code` (upsert) a
  cada boot.
- Biblioteca pessoal de alimentos (`foods.author_id` nulo = catálogo global): o usuário
  cadastra/edita/exclui os próprios alimentos (nome e macros por 100 g) via
  `POST`/`PUT`/`DELETE /fitness/diet/meal/food`, visíveis apenas para o autor; o
  catálogo global não é editável nem excluível por esses endpoints. Nome único por
  autor (ignorando caixa), macros entre 0 e 9999,99; exclusão é soft delete. Alimentos
  pessoais têm `code` próprio (`user-<uuid>`) e a resposta traz `custom: true`.
- A busca de alimentos (`GET /fitness/diet/meal/food?query=`) combina o catálogo global
  com os alimentos do próprio usuário (os pessoais aparecem primeiro); `mine=true` lista
  somente os alimentos do usuário (limite 100).
- Refeições só aceitam alimentos globais ou do próprio usuário; na edição, alimentos
  que já estavam na refeição continuam aceitos (por exemplo, o nutricionista mantém o
  alimento pessoal do aluno). Refeições antigas continuam exibindo o alimento mesmo
  depois de ele ser excluído (preload sem escopo apenas em `Foods.Food`).
- A quantidade da refeição é sempre em gramas. Quando conhecida, o catálogo traz uma
  medida caseira de referência (`portion_label` + `portion_grams`, ex.: 1 ovo ≈ 50 g,
  1 fatia de pão ≈ 25 g); o web usa isso como atalho de preenchimento e exibe o
  equivalente, mas o payload continua enviando gramas. As porções são estimativas e não
  substituem a pesagem.
- A resposta de refeição expõe `food_id`, `food_name` e os macros por 100 g
  (`calories`, `protein`, `carbs`, `fat`, `fiber`) para exibição; os clientes escalam
  pelos gramas e podem somar o total da refeição.
- O backend não calcula totais nem metas de macros. A busca de alimentos ignora acento
  e caixa e combina as palavras do nome (limite 30); a UI exige 2 caracteres.
- Só o aluno autorizado ou o nutricionista do domínio edita/exclui. O web (`/diet`) tem
  a tela "Meus alimentos" para gerenciar a biblioteca pessoal (lista, cadastro, edição e
  exclusão); o app apenas exibe os alimentos nas refeições (os macros já vêm no payload).
- LGPD: a purga do titular remove apenas os alimentos pessoais (`author_id = user_id`);
  o catálogo global é preservado.

## Acompanhamento diário

- Registro diário com creatina (sim/não), treino (sim/não) e cardio (minutos), um por dia
  por aluno (upsert). Sem parâmetros, a consulta devolve apenas **hoje** (404 se não
  houver registro); com `from`/`to` (YYYY-MM-DD, inclusive, máximo 366 dias) devolve a
  lista ordenada por data.
- O app preenche treino e cardio ao concluir uma execução: grava `trained = true` e soma
  ao `cardio` do dia os minutos dos exercícios de cardio concluídos (`duration_seconds`).
  A creatina continua sendo marcada manualmente. Os dois campos ficam como status
  somente leitura na home, mas são salvos separadamente no histórico para relatórios.
- Configurações do aluno: `showCreatine`, `showWorkout` e `dailyCardio` (minutos; 0
  desativa) controlam o que aparece no app. Qualquer profissional com vínculo ativo
  (personal **ou** nutricionista) lê e ajusta a configuração do aluno via `student_id`.
- O histórico diário é escrito apenas pelo próprio aluno; o profissional com vínculo
  ativo lê os registros do aluno em modo somente leitura (`student_id` em
  `GET /config/history`).
- A primeira consulta sem configuração cria o default e devolve 200; nunca 500.
- O web expõe `/tracking` (Acompanhamento) para definir as opções do próprio usuário ou
  de um aluno vinculado; o app mostra o cartão de acompanhamento no início somente
  quando ao menos uma opção está ativa.
- O web expõe `/history` (Registros) com calendário mensal, filtro por tipo e estatísticas
  básicas do mês. A tela é somente leitura para o aluno e para o profissional vinculado,
  e mostra apenas os tipos ativos no acompanhamento. Cada dia com cardio exibe os minutos
  no calendário e as estatísticas trazem o total e a média por dia de cardio.
- O app também expõe a tela Registros (calendário mensal, filtros, minutos de cardio por
  dia e média por dia de cardio); cada aluno vê apenas os próprios registros.

## Registro de treino (somente mudanças)

- Ao concluir uma execução, o app grava um **registro diário** do treino
  (`PUT /fitness/workout/log`), idempotente por aluno + dia: repetir a conclusão no
  mesmo dia atualiza a mesma linha em vez de criar uma sessão nova. O registro guarda
  `workout_id`, o nome do treino no momento da execução (`workout_name`, para continuar
  legível depois de o plano ser editado/excluído), `completed_at`, `cardio_minutes` e
  `notes`.
- Ajustes de carga durante a execução viram **deltas append-only**
  (`POST /fitness/workout/log/load`), gravados somente quando o valor efetivo muda em
  relação ao último conhecido — a última mudança registrada ou, na ausência dela, a
  carga prescrita no plano. Repetir o mesmo valor não cria linha; carga ausente (`null`)
  e `0` são o mesmo "sem carga" e o valor é arredondado em duas casas.
- Permissões: o registro é **dado de atividade do aluno**. O aluno grava sempre os
  próprios registros, inclusive com profissional ativo no domínio — a regra de escrita
  do plano (`403` com personal ativo) **não** se aplica a ele. Ninguém grava por outro
  aluno: `student_id` diferente do usuário do token responde `403`. A leitura aceita
  `student_id` para qualquer profissional com vínculo ativo (personal ou nutricionista);
  aluno inexistente ou sem vínculo responde `404`.
- Leitura por dia (`GET /fitness/workout/log?date=`, ausente = hoje, `404` sem registro) e
  por intervalo (`GET /fitness/workout/logs?from=&to=`, inclusivo, máximo 366 dias como
  em `config/history`, ordenado por data, `[]` quando vazio). Os deltas do intervalo são
  lidos em `GET /fitness/workout/log/loads?from=&to=&workout_id=`.
- Relação com o acompanhamento diário: o registro de treino é **complementar** e não
  substitui `config/history`. Ao concluir, o app continua gravando `trained = true` e
  somando o cardio em `/fitness/config/history` (cartão do início e tela Registros); o
  registro diário e os deltas alimentam a evolução do treino e da carga.
- Offline e falhas: o delta é salvo no aparelho numa fila por conta
  (`SharedPreferences`) e reenviado de forma best-effort ao abrir o início ou concluir
  outro treino, mantendo apenas o último valor pendente por exercício e dia. Erro de
  validação (`400`/`403`/`404`) é descartado para não travar a fila; sem conexão, sessão
  expirada, `429` ou `5xx` a mudança permanece para a próxima tentativa. O registro
  diário não tem fila: se falhar, o app avisa na tela e a próxima conclusão no mesmo dia
  repete o upsert.
- O web não escreve esses registros; o histórico (`/history`) permanece somente leitura.

## App Android

- Telas: início, treinos, agenda semanal, alimentação, registros, profissionais e
  perfil; além delas, execução do treino e os formulários de treino e refeição.
- **Cadastro do próprio plano**: o aluno sem profissional no domínio e o próprio
  profissional criam, editam e excluem treinos (com exercícios do catálogo, incluindo
  cardio em minutos, reordenação e exercício próprio) e refeições (busca de alimento,
  quantidade em gramas, observação e atalho de porção caseira). A exclusão pede
  confirmação.
- **Somente leitura com vínculo ativo**: personal ativo bloqueia a edição de treinos;
  nutricionista ativo bloqueia a edição de refeições. A lista mostra "Gerenciado por
  <profissional>" e esconde criar/editar/excluir. O gate usa
  `GET /fitness/students/links` + as roles da sessão; contas de profissional recebem
  `403` no endpoint de vínculos e continuam podendo editar o próprio plano. A agenda
  semanal permanece somente leitura no app.
- A aba **Profissionais** lista personal trainers e nutricionistas ativos
  (`GET /fitness/professionals`), com busca por nome e filtro por especialidade. Por ora
  é somente listagem; convites continuam no web.
- Perfil continua permitindo nome, tema, política de privacidade, troca de senha e sair.
- A integração com Strava só é exibida no perfil (web e app) quando
  `GET /fitness/strava/status` retorna `configured` ou `connected`; sem as chaves
  configuradas, a seção/botão de Strava fica oculto.
- O app permite **executar** um treino: mostra o exercício e a série atuais e inicia o
  cronômetro de descanso ao concluir a série. Cardio aparece como uma etapa única por
  tempo (`duration_seconds`). Técnicas avançadas da prescrição são executadas: drop set
  encadeia as mini-séries com a carga reduzida e sem descanso longo; rest-pause usa o
  descanso curto antes das repetições extras; bi-set alterna o par sem descanso e
  descansa ao completar a rodada. O progresso é local (SharedPreferences), não vai para a
  API e é retomado depois de sair da tela ou encerrar o app; "Encerrar treino" descarta
  a execução. A exceção é a carga do exercício atual, que o aluno pode ajustar na
  execução e que fica salva no aparelho (e também no plano quando a API aceita; ver
  Treinos).
- O início exibe o cartão de acompanhamento diário quando a configuração definida no web
  ativa creatina, treino e/ou cardio: o aluno marca a creatina, e treino e cardio são
  preenchidos automaticamente ao concluir um treino (upsert em `/fitness/config/history`
  com os campos separados). O cartão mostra os dois como status somente leitura e leva à
  tela Registros, que lista o mês corrente com calendário, minutos de cardio por dia e
  estatísticas com a média por dia de cardio.
- Profissionais editam o próprio plano no app (treinos para personal; refeições para
  nutricionista; ambos quando têm as duas roles). A gestão de alunos vinculados e os
  convites continuam no web. Contas com `HEALTH_USER` + role de profissional continuam
  sendo alunos no app e seguem o mesmo gate de vínculo.
- O app usa `GET /fitness/students/links` para trocar o aviso "acesse a versão web" por
  "Gerenciado por <profissional>" no domínio com vínculo ativo (personal → treinos;
  nutricionista → dieta) e esconder as ações de gestão. Sem consulta de vínculos, o
  aluno permanece somente leitura por segurança; o profissional continua podendo editar
  o próprio plano.
- Convites, aceite/recusa e encerramento de vínculo são feitos no web; o app não gerencia
  vínculos. A agenda semanal também é gerida apenas no web.

## Contrato do backend (atualizado em 2026-12-11)

Rotas expostas pelo gateway em `/fitness/**` (Swagger em `/fitness/swagger/index.html`).
`student_id` é opcional nas rotas de plano: ausente = o próprio usuário do token.

- `POST /fitness/students` — convite. Body `{email, domain, goal}`. Exige role do
  domínio (`HEALTH_PERSONAL`/`HEALTH_NUTRITIONIST`). `409` para convite pendente
  duplicado, aluno já vinculado no domínio ou conta com role de profissional; `400` para
  e-mail/domínio inválido ou a própria conta.
- `GET /fitness/students?domain=` — profissional: `students[]` (link_id, student_id,
  name, email, goal, domain, since) e `invites[]` pendentes.
- `GET /fitness/students/links` — aluno: vínculos ativos vistos do lado do aluno
  (`link_id`, `domain`, `professional_id`, `professional_name`, `goal`, `since`);
  `403` para conta sem `HEALTH_USER`, lista vazia sem vínculos. É o que permite ao web
  esconder o CRUD antes do 403 e ao app indicar quem gerencia o plano.
- `GET /fitness/professionals` — diretório autenticado de personal trainers e
  nutricionistas ativos (`id`, `name`, `domains[]`), agregando
  `/internal/profiles/by-role` do serviço `users`; `503` se o `users` falhar.
- `GET /fitness/students/{link_id}` — cartão do vínculo (próprio profissional ou aluno).
- `PATCH /fitness/students/links/{link_id}` — profissional dono edita `{goal}`.
- `DELETE /fitness/students/links/{link_id}` — qualquer lado encerra o vínculo ativo.
- `GET /fitness/students/invites?direction=sent|received` — `direction` explícito
  resolve a precedência de papéis (conta `HEALTH_PERSONAL` + `HEALTH_USER` vê as duas
  listas); sem o parâmetro, profissional recebe os enviados e aluno os recebidos.
  `direction` desconhecido responde `400`. Recebidos trazem `professional_name`.
- `POST /fitness/students/invites/{id}/resend` — pendente ou expirado (novo token/prazo).
- `DELETE /fitness/students/invites/{id}` — revoga um convite pendente.
- `POST /fitness/students/invites/accept` e `/decline` — body `{token}`. O aceite exige
  conta ativa com `HEALTH_USER` e o e-mail convidado; aluno já vinculado no domínio
  recebe `409`.
- Treino: `POST /fitness/workout` cria e `PUT`/`DELETE /fitness/workout?id=` atualiza e
  exclui, com `{name, exercises[]}`; cada exercício envia `exercise_id`, `series`,
  `repetitions`, `load?`, `rest_seconds?`, `duration_seconds?`, `notes`, `technique`
  (`drop_set`/`rest_pause`/`bi_set`/vazio), `technique_sets`, `drop_percent`,
  `rest_pause_seconds`, `rest_pause_reps` e `technique_group` (bi-set). Cardio assume
  1 série/0 repetições e não recebe técnica. `POST`/`PUT /fitness/workout/exercises`
  mantém a biblioteca própria de exercícios.
- Refeição: `POST /fitness/diet/meal` cria e `PUT`/`DELETE /fitness/diet/meal?id=`
  atualiza e exclui, com `{name, hour, foods[]}`; cada alimento envia `food_id`,
  `quantity` (gramas) e `observation`. `GET /fitness/diet/meal/food?query=` busca no
  catálogo global.
- Convite por e-mail via RabbitMQ (`FITNESS_INVITE`); o e-mail pode não ter conta ainda
  (o `student_id` é preenchido só quando a conta existe ou no aceite). Prazo padrão de
  7 dias (`FITNESS_INVITE_TTL_HOURS`), com expiração automática.
- Plano por aluno: `student_id`/`author_id`; escrita do aluno bloqueada enquanto houver
  profissional ativo no domínio; `403` para papel/vínculo inválido e `404` para aluno
  inexistente/não vinculado.
- `duration_seconds` no exercício do treino (cardio por tempo; 0 = séries/repetições).
- `PUT /fitness/workout/load` — body `{workout_id, exercise_id, load, student_id?}`;
  grava a carga de um exercício do treino (0 = sem carga) respeitando a mesma regra de
  escrita do plano (`400` carga/ids inválidos, `404` treino ou exercício inexistente,
  `403` aluno com profissional ativo).
- Planos de periodização: `GET /fitness/plans` e `POST /fitness/plans` criam/listam;
  `GET|PUT|DELETE /fitness/plans/{id}` detalham, substituem e excluem;
  `POST /fitness/plans/{id}/activate` ativa. Body de escrita
  `{name, start_date, duration_weeks, phases[{type, duration_weeks,
  load_adjustment_percent, notes, workout_ids[]}]}`, com a ordem do array definindo a
  sequência das fases. A resposta traz `status`, `current_week`, `end_date` e as fases com
  `position`, datas derivadas (`start_date`/`end_date`), ajuste de carga e os treinos
  vinculados (`id`, `name`, `dayOfWeek`). Erros: `400` para payload inválido, soma das
  fases diferente da duração, nome repetido ou treino de outro aluno; `404` para plano ou
  aluno fora do escopo; `403` para papel/vínculo inválido; `409` se a ativação concorrente
  colidir com o plano ativo.
- `PUT /fitness/workout/log` — body `{workout_id, date?, cardio_minutes?, notes?,
  student_id?}`; upsert do treino concluído no dia (`date` ausente = hoje, não pode ser
  futura; notas até 500 caracteres; cardio até 1440 min). Responde o registro com
  `eventDate`, `workout_name`, `completed_at`, `cardio_minutes` e `notes`. Escreve
  somente o próprio registro: `student_id` de outro aluno responde `403` e `404` quando
  o treino não pertence ao aluno.
- `GET /fitness/workout/log?date=` — registro do dia (`404` sem registro); aceita
  `student_id` para leitura do profissional com vínculo ativo.
- `GET /fitness/workout/logs?from=&to=` — registros do intervalo (inclusivo, máximo 366
  dias, ordenado por data, `[]` quando vazio); aceita `student_id`.
- `POST /fitness/workout/log/load` — body `{workout_id, exercise_id, load, date?,
  student_id?}`; delta de carga append-only, gravado só quando muda em relação ao último
  valor conhecido (última mudança ou carga do plano). A resposta traz `created` (`false`
  quando nada foi gravado), `eventDate`, `workout_id`, `exercise_id` e `load`.
- `GET /fitness/workout/log/loads?from=&to=&workout_id?` — deltas do intervalo
  (inclusivo, máximo 366 dias); aceita `student_id`.
- `GET/PUT /fitness/workouts/week` devolvem os 7 dias (`workoutId` nulo = descanso);
  cada dia agendado inclui `exercises` com os campos da técnica avançada; listas vazias
  voltam como `[]`; refeição expõe `food_id` e `food_name` (o legado
  `tag_id` carrega o mesmo id); ids inexistentes respondem `404`; `GET /fitness/config/user`
  cria o default no primeiro acesso e aceita `student_id` para qualquer profissional com
  vínculo ativo; `/fitness/config/history` carrega `creatine`, `trained` e `cardio`
  (404 sem registro no dia, sem parâmetros); com `from`/`to` devolve a lista do intervalo
  e aceita `student_id` para leitura pelo profissional vinculado.
- CORS do serviço aceita `PATCH` (além de GET/POST/PUT/DELETE), para chamadas diretas do
  navegador a `PATCH /fitness/students/links/:id`.
- Swagger (`fitness/docs`) regenerado em 2026-11-18: inclui `duration_seconds`,
  `student_id` na configuração, `GET /students/links` e `direction` nos convites.
  `GET /professionals` entrou depois (2026-12-02). Em 2026-12-11 entraram as rotas
  `/plans` e o registro de treino: `PUT/GET /workout/log`, `GET /workout/logs`,
  `POST /workout/log/load` e `GET /workout/log/loads` (tag "Registro de treino").

## Pendências de implementação

Os clientes seguem o contrato acima: o web é a superfície de gestão dos alunos
vinculados; o app gerencia o próprio plano e entra em somente leitura com
"Gerenciado por" quando há vínculo ativo. Continuam abertos:

- Planos de periodização no app: falta apenas a tela de consulta (plano ativo, fases e
  treinos da fase) e o ajuste de carga por fase na execução; o contrato e o backend já
  estão prontos.
- Hábitos: fora do MVP atual (treinos, dieta e profissionais). A tela web deve ser
  removida/ocultada até o produto priorizar e existir contrato.
- Cálculo de calorias/consistência no dashboard da home (a dieta mostra o total do dia;
  a home ainda deriva o resumo dos dados carregados).
- Web: o histórico (`/history`) ainda não exibe o treino do dia nem a evolução de carga
  do registro `workout/logs`. O calendário continua baseado no acompanhamento diário
  (`config/history`), que é o que a tela mostra; a exibição do registro de treino no web
  fica para quando a tela deixar de depender só dos tipos ativos do acompanhamento.
- App: o registro diário não tem fila offline (só os deltas de carga têm). Se o upsert
  falhar, o app avisa e repete na próxima conclusão do mesmo dia.

