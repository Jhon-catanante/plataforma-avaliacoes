# Plataforma de Avaliações — Especificação do Projeto

> **Status:** v1.1 — escopo de turma única e login simplificado do aluno
> **Uso deste documento:** fonte de verdade para requisitos, regras de negócio e decisões técnicas.
> Ao trabalhar com IA (Claude Code), referencie este arquivo (`@docs/ESPECIFICACAO.md`) e cite os
> identificadores (ex.: `RN-07`, `RF-12`) nas tarefas e nos commits.

---

## 1. Visão geral

Plataforma web para que um **professor** crie avaliações (provas e simulados), monte questões, aplique-as
à **sua turma** em janelas de horário controladas e acompanhe resultados. O sistema atende **uma única
turma** (decisão de escopo — ver ADR 9). Os **alunos** respondem em um
ambiente com **mecanismos anticola** (detecção de saída de tela, tela cheia, marca d'água, embaralhamento
e, opcionalmente, bloqueio total via **Safe Exam Browser**). Resultados são corrigidos automaticamente
no servidor, exportados em **PDF** e enviados por **e-mail**.

### 1.1 Objetivos

- Substituir formulários genéricos (Google Forms) por uma ferramenta própria, com controle de integridade.
- Garantir que **nenhuma regra de correção, gabarito ou cronômetro dependa do navegador**.
- Manter rastreabilidade: toda infração e todo ajuste de nota são registrados e auditáveis.

### 1.2 Fora de escopo (v1)

- Webcam/proctoring por imagem (dado sensível — ver §9 LGPD).
- Aplicativo mobile nativo.
- Correção de dissertativas por IA.
- Multi-instituição / multi-tenant.
- Múltiplas turmas e múltiplos professores com turmas próprias (o modelo permite evoluir via migração).
- E-mail ou matrícula de aluno (coleta mínima — LGPD).
- Uso da Data API, Auth ou Storage do Supabase (o Supabase é **apenas** o PostgreSQL gerenciado).

---

## 2. Perfis de usuário

| Perfil | Descrição |
|---|---|
| `PROFESSOR` | Gerencia a turma, alunos, avaliações, questões, aplicações, notas e relatórios. Entra com **e-mail + senha**. |
| `ALUNO` | Visualiza avaliações disponíveis, realiza tentativas e consulta as próprias notas. Entra com **nome + senha**. |

### 2.1 Acesso do aluno

1. O professor cadastra os alunos **colando a lista de nomes** (um por linha). Contas nascem **sem senha**.
2. **Primeiro acesso:** o aluno informa o **código de acesso da turma** (passado em sala), escolhe o próprio
   nome na lista e **cria a sua senha**. Em seguida já entra autenticado.
3. **Acessos seguintes:** escolhe o nome e digita a senha. O navegador lembra o código (cookie `HttpOnly`).
4. **Esqueceu a senha:** o professor **reseta** no painel; a conta volta ao estado "sem senha" e o aluno cria
   uma nova no próximo acesso (com o código da turma).

O código da turma impede que a lista de nomes (dados de menores) fique pública e que terceiros "reivindiquem"
contas ainda sem senha. O professor pode **gerar um novo código** a qualquer momento.

### 2.2 Acesso do professor

E-mail + senha. O **professor inicial** é criado na inicialização a partir de variáveis de ambiente, com
**troca obrigatória de senha** no primeiro acesso.

---

## 3. Glossário

| Termo | Significado |
|---|---|
| **Avaliação** | Conjunto de questões. Tipo `PROVA` ou `SIMULADO`. |
| **Questão** | Item da avaliação: múltipla escolha, verdadeiro/falso ou dissertativa. |
| **Turma** | O grupo único de alunos atendido pelo sistema, com nome e **código de acesso**. |
| **Aplicação** | Uma avaliação liberada para a turma em uma **janela de horário**, com regras anticola próprias. A mesma avaliação pode ter várias aplicações (ex.: prova e recuperação). |
| **Tentativa** | Execução de uma aplicação por um aluno. Contém respostas, eventos e nota. |
| **Evento suspeito** | Registro de comportamento potencialmente irregular durante a tentativa. |
| **Infração** | Evento suspeito que **conta** para a tolerância (ver RN-14). |
| **Ajuste de nota** | Alteração manual e auditada da nota de uma tentativa. |

---

## 4. Requisitos funcionais

### 4.1 Turma, alunos e acesso

| ID | Requisito |
|---|---|
| RF-01 | Professor consulta e edita o nome da turma e **gera um novo código de acesso**. |
| RF-02 | Professor adiciona alunos **em lote** (lista de nomes), lista, renomeia, **desativa** e reativa alunos. |
| RF-03 | Aluno realiza o **primeiro acesso** com código da turma + escolha do nome + criação de senha. |
| RF-04 | Professor **reseta a senha** de um aluno (conta volta a "sem senha"); vê quem já ativou a conta e quando. |

### 4.2 Avaliações e questões (CRUD completo)

| ID | Requisito |
|---|---|
| RF-05 | Professor cria, lista, consulta, edita e arquiva avaliações (`PROVA` ou `SIMULADO`). |
| RF-06 | Professor adiciona, edita, reordena e remove questões de uma avaliação em `RASCUNHO`. |
| RF-07 | Tipos de questão: `MULTIPLA_ESCOLHA` (2–6 alternativas, exatamente 1 correta), `VERDADEIRO_FALSO` (modelada como múltipla escolha com 2 alternativas fixas) e `DISSERTATIVA` (fase 4). |
| RF-08 | Cada questão tem um **valor** em pontos. |
| RF-09 | Professor visualiza a avaliação como o aluno verá (pré-visualização). |
| RF-10 | Professor **publica** a avaliação (passa a ser imutável — RN-01). |
| RF-11 | Professor **duplica** uma avaliação (gera nova em `RASCUNHO`, inclusive a partir de uma publicada). |

### 4.3 Aplicações

| ID | Requisito |
|---|---|
| RF-12 | Professor cria uma aplicação: avaliação publicada + início + fim + duração + regras anticola. |
| RF-13 | Professor edita uma aplicação **antes do início**; após o início, só pode **prorrogar o fim** ou **encerrar antecipadamente**. |
| RF-14 | Professor acompanha a aplicação em andamento: quem iniciou, quem entregou, infrações em tempo quase real. |

### 4.4 Realização da prova (aluno)

| ID | Requisito |
|---|---|
| RF-15 | Aluno vê as aplicações disponíveis (dentro da janela). |
| RF-16 | Aluno inicia uma tentativa; o servidor calcula e fixa o **prazo final** (RN-08). |
| RF-17 | Respostas são **salvas automaticamente** a cada alteração (autosave). |
| RF-18 | Cronômetro exibido com base no tempo do servidor. |
| RF-19 | Aluno entrega a tentativa; ao expirar o prazo, o servidor encerra automaticamente. |
| RF-20 | Ao final, o aluno vê a nota se a aplicação permitir (`mostrarNotaAoFinal`). |

### 4.5 Notas (CRUD auditado)

O "CRUD de nota" é mapeado sobre a tentativa, preservando integridade:

| Operação | Como acontece |
|---|---|
| **Create** | Automática — nota calculada pelo servidor na entrega/expiração. |
| **Read** | Professor: por aplicação e por aluno. Aluno: apenas as próprias. |
| **Update** | `PATCH` de **ajuste de nota** com motivo obrigatório (gera registro em `ajuste_nota`). |
| **Delete** | **Anulação** da tentativa (soft delete) com motivo obrigatório. Nunca há exclusão física. |

| ID | Requisito |
|---|---|
| RF-21 | Professor consulta os resultados de uma aplicação: nota, tempo gasto, infrações por aluno. |
| RF-22 | Professor abre uma tentativa e vê respostas, gabarito e linha do tempo de eventos. |
| RF-23 | Professor ajusta nota (RN-17) ou anula tentativa, sempre com motivo. |
| RF-24 | Aluno consulta histórico das próprias notas. |

### 4.6 Relatórios, PDF e e-mail

| ID | Requisito |
|---|---|
| RF-25 | Gerar **PDF do relatório da aplicação**: lista de alunos, notas, estatísticas, infrações. |
| RF-26 | Gerar **PDF individual** da tentativa (respostas + gabarito + eventos). |
| RF-27 | Enviar o relatório da aplicação por **e-mail ao professor**, automaticamente ao encerrar a janela e sob demanda. |
| RF-28 | Download dos PDFs direto pelo painel (o e-mail é notificação, não o único canal). |

---

## 5. Regras de negócio

### 5.1 Avaliações

| ID | Regra |
|---|---|
| RN-01 | Avaliação `PUBLICADA` é **imutável** (questões, alternativas, valores). Para alterar, duplicar. |
| RN-02 | Só é possível publicar avaliação com ≥ 1 questão e com todas as questões válidas (RF-07). |
| RN-03 | Avaliação com aplicações **não pode ser excluída**, apenas arquivada. |
| RN-04 | `SIMULADO` pode permitir múltiplas tentativas (`maxTentativas > 1`); `PROVA` tem padrão 1. |

### 5.2 Aplicação e tempo

| ID | Regra |
|---|---|
| RN-05 | Aplicação exige avaliação `PUBLICADA` e `fim > inicio`. |
| RN-06 | Aluno só inicia tentativa se: está ativo, está dentro da janela, não excedeu `maxTentativas` e não há tentativa `EM_ANDAMENTO`. |
| RN-07 | **Todo controle de tempo é do servidor.** O relógio do cliente é apenas exibição. |
| RN-08 | `prazoFinal = min(iniciadaEm + duracao, aplicacao.fim)`. |
| RN-09 | Respostas recebidas após `prazoFinal + 30s` (tolerância de rede) são rejeitadas. |
| RN-10 | Tentativas `EM_ANDAMENTO` com prazo vencido são encerradas por job agendado (status `EXPIRADA`) e corrigidas normalmente. |

### 5.3 Correção

| ID | Regra |
|---|---|
| RN-11 | **O gabarito nunca é enviado ao navegador do aluno** durante a tentativa. |
| RN-12 | Correção exclusivamente no servidor: `nota = (Σ pontos obtidos / Σ valor das questões) × notaMaxima`, com 2 casas decimais (`BigDecimal`, `RoundingMode.HALF_UP`). |
| RN-13 | Avaliação com dissertativas fica `AGUARDANDO_CORRECAO` até o professor pontuar todas (fase 4). |

### 5.4 Anticola

| ID | Regra |
|---|---|
| RN-14 | Contam como **infração**: `SAIU_DA_ABA`, `PERDEU_FOCO`, `SAIU_TELA_CHEIA`. Os demais eventos são apenas registrados. |
| RN-15 | Eventos de infração ocorridos em até **1s** um do outro contam como **uma** infração (debounce — `blur` + `visibilitychange` disparam juntos). |
| RN-16 | Ao exceder `toleranciaInfracoes`, aplica-se a `acaoAoExceder` da aplicação: `APENAS_REGISTRAR`, `ENCERRAR` (entrega com as respostas atuais) ou `ZERAR` (encerra e nota final = 0). **Padrão: `ENCERRAR` com tolerância 3.** |
| RN-17 | Qualquer penalidade é **reversível pelo professor** via ajuste de nota auditado. |
| RN-18 | A contagem de infrações é **do servidor**. O cliente apenas reporta eventos; a resposta do servidor determina o estado da tentativa. |
| RN-19 | Ausência de heartbeat por > 60s gera evento `PERDA_CONEXAO` (registrado, **não** conta como infração). |
| RN-20 | A tentativa fica vinculada à sessão que a iniciou. Acesso a partir de outra sessão gera evento `SESSAO_DUPLICADA` e é bloqueado. |
| RN-21 | Em aplicações com modo `SEB`, requisições sem cabeçalho `X-SafeExamBrowser-ConfigKeyHash` válido são recusadas e geram `ACESSO_SEM_SEB`. |

### 5.5 Acesso

| ID | Regra |
|---|---|
| RN-24 | Nome de aluno é único (sem diferenciar maiúsculas/minúsculas). Na importação em lote, nomes repetidos são ignorados e informados. |
| RN-25 | Primeiro acesso só é permitido com código da turma válido e para aluno **ativo e sem senha**. Duas tentativas simultâneas de ativar a mesma conta: apenas a primeira vence. |
| RN-26 | Senha: 8 a 64 caracteres e no máximo 72 bytes (limite do BCrypt), **sem** regras de composição (NIST SP 800-63B). |
| RN-27 | 5 falhas de senha consecutivas bloqueiam a conta por 15 minutos; sucesso zera o contador. Conta bloqueada não tem a senha verificada. |
| RN-28 | Gerar novo código invalida o anterior (inclusive o lembrado nos navegadores). |

### 5.6 Auditoria

| ID | Regra |
|---|---|
| RN-22 | Ajuste de nota exige motivo (10–500 caracteres) e registra: nota anterior, nota nova, autor, data/hora. |
| RN-23 | Nenhuma tentativa, resposta, evento ou ajuste é excluído fisicamente. |

---

## 6. Modelo de dados

Banco: **PostgreSQL** (Supabase em produção), schema **`avaliacoes`**. Chaves primárias `UUID`.
Datas em `timestamptz` (armazenadas em UTC; exibidas em `America/Sao_Paulo`).
Todas as tabelas têm `criado_em` e `atualizado_em`; entidades editáveis têm `versao` (lock otimista).

```
turma (linha única)        usuario (PROFESSOR | ALUNO)

avaliacao ──< questao ──< alternativa

aplicacao (avaliacao_id)
   └─< tentativa (aluno_id) ─┬─< resposta
                             ├─< evento_suspeito
                             └─< ajuste_nota
```

### 6.1 Tabelas

**usuario**
| Coluna | Tipo | Regras |
|---|---|---|
| id | uuid | PK |
| nome | varchar(120) | not null; unique (case-insensitive) entre alunos |
| email | varchar(254) | unique (case-insensitive); obrigatório para `PROFESSOR`, ausente para `ALUNO` |
| senha_hash | varchar(100) | obrigatório para `PROFESSOR`; `null` = aluno ainda não ativou a conta |
| perfil | varchar(20) | `PROFESSOR` \| `ALUNO` |
| troca_senha_obrigatoria | boolean | default false |
| ativo | boolean | default true |
| tentativas_falhas | smallint | default 0 (RN-27) |
| bloqueado_ate | timestamptz | RN-27 |
| senha_definida_em | timestamptz | quando o aluno ativou a conta / trocou a senha |

**turma** — linha única (`id = 1`): `nome` varchar(80), `codigo_acesso` varchar(12).

**avaliacao**
| Coluna | Tipo | Regras |
|---|---|---|
| id | uuid | PK |
| titulo | varchar(150) | not null |
| descricao | text | |
| tipo | varchar(20) | `PROVA` \| `SIMULADO` |
| status | varchar(20) | `RASCUNHO` \| `PUBLICADA` \| `ARQUIVADA` |
| nota_maxima | numeric(5,2) | default 10.00 |
| embaralhar_questoes | boolean | default true |
| embaralhar_alternativas | boolean | default true |
| professor_id | uuid | FK usuario |
| publicada_em | timestamptz | |

**questao** — `id`, `avaliacao_id`, `enunciado` (text), `tipo`, `valor` numeric(5,2) > 0, `ordem` int.

**alternativa** — `id`, `questao_id`, `texto` (text), `correta` boolean, `ordem` int.
Constraint: exatamente 1 alternativa correta por questão objetiva (validado no domínio).

**aplicacao**
| Coluna | Tipo | Regras |
|---|---|---|
| id | uuid | PK |
| avaliacao_id | uuid | FK |
| inicio, fim | timestamptz | `fim > inicio` |
| duracao_minutos | int | > 0 |
| max_tentativas | smallint | default 1 |
| modo_anticola | varchar(20) | `DESLIGADO` \| `PADRAO` \| `SEB` |
| tolerancia_infracoes | smallint | default 3 |
| acao_ao_exceder | varchar(20) | `APENAS_REGISTRAR` \| `ENCERRAR` \| `ZERAR` |
| seb_config_key | varchar(64) | obrigatório se `SEB` |
| mostrar_nota_ao_final | boolean | default false |
| encerrada_em | timestamptz | encerramento antecipado |

**tentativa**
| Coluna | Tipo | Regras |
|---|---|---|
| id | uuid | PK |
| aplicacao_id | uuid | FK |
| aluno_id | uuid | FK |
| numero | smallint | unique (aplicacao, aluno, numero) |
| status | varchar(30) | `EM_ANDAMENTO` \| `ENTREGUE` \| `EXPIRADA` \| `ENCERRADA_POR_INFRACAO` \| `AGUARDANDO_CORRECAO` \| `ANULADA` |
| semente | bigint | embaralhamento determinístico |
| iniciada_em | timestamptz | |
| prazo_final | timestamptz | RN-08 |
| entregue_em | timestamptz | |
| ultimo_heartbeat_em | timestamptz | |
| sessao_hash | varchar(64) | RN-20 (hash do id de sessão) |
| contagem_infracoes | smallint | default 0 |
| nota_calculada | numeric(5,2) | |
| nota_final | numeric(5,2) | considera penalidades e ajustes |
| motivo_anulacao | varchar(500) | |

Índice parcial: unique (`aplicacao_id`, `aluno_id`) where `status = 'EM_ANDAMENTO'`.

**resposta** — `id`, `tentativa_id`, `questao_id`, `alternativa_id` (nullable), `texto` (nullable),
`pontuacao` numeric(5,2), `respondida_em`. Unique (`tentativa_id`, `questao_id`).

**evento_suspeito** — `id`, `tentativa_id`, `tipo`, `conta_como_infracao` boolean, `ocorrido_em`
(relógio do **servidor**), `dados` jsonb (user-agent, duração fora, etc.).

**ajuste_nota** — `id`, `tentativa_id`, `nota_anterior`, `nota_nova`, `motivo`, `autor_id`, `criado_em`.

---

## 7. Interface e rotas

### 7.1 Convenções HTTP

- Páginas server-side com **Thymeleaf**. Formulários HTML só suportam `GET`/`POST`; os verbos
  `PUT`, `PATCH` e `DELETE` são usados via `HiddenHttpMethodFilter`
  (`spring.mvc.hiddenmethod.filter.enabled=true` + campo oculto `_method`).
- Padrão **POST/Redirect/GET** após escrita; mensagens via flash attributes.
- API JSON em `/api/v1/**` apenas para interações em tempo real da prova. Erros no formato
  **Problem Details (RFC 9457)**.
- **CSRF habilitado** em tudo (Thymeleaf injeta o token; o JS lê da meta tag para a API).

### 7.2 Professor (`/professor/**`, `ROLE_PROFESSOR`)

| Método | Rota | Ação |
|---|---|---|
| GET | `/professor` | Painel (turma, código de acesso, resumo) |
| PUT | `/professor/turma` | Renomear turma |
| POST | `/professor/turma/codigo` | Gerar novo código de acesso |
| GET | `/professor/alunos` | Listar alunos (status de ativação) + formulário de lote |
| POST | `/professor/alunos` | Adicionar alunos em lote |
| GET | `/professor/alunos/{id}/editar` | Formulário |
| PUT | `/professor/alunos/{id}` | Renomear |
| DELETE | `/professor/alunos/{id}` | Desativar |
| POST | `/professor/alunos/{id}/reativar` | Reativar |
| POST | `/professor/alunos/{id}/senha` | Resetar senha |
| GET/POST/PUT/DELETE | `/professor/avaliacoes[/{id}]` | CRUD de avaliações (DELETE = arquivar) |
| POST | `/professor/avaliacoes/{id}/questoes` | Adicionar questão |
| PUT | `/professor/avaliacoes/{id}/questoes/{qid}` | Editar questão |
| PATCH | `/professor/avaliacoes/{id}/questoes/{qid}/ordem` | Reordenar |
| DELETE | `/professor/avaliacoes/{id}/questoes/{qid}` | Remover questão (só `RASCUNHO`) |
| GET | `/professor/avaliacoes/{id}/preview` | Pré-visualizar |
| POST | `/professor/avaliacoes/{id}/publicar` | Publicar |
| POST | `/professor/avaliacoes/{id}/duplicar` | Duplicar |
| GET/POST/PUT/DELETE | `/professor/aplicacoes[/{id}]` | CRUD de aplicações (RF-13) |
| POST | `/professor/aplicacoes/{id}/encerrar` | Encerrar antecipadamente |
| GET | `/professor/aplicacoes/{id}/resultados` | Resultados da turma |
| GET | `/professor/aplicacoes/{id}/relatorio.pdf` | Download PDF |
| POST | `/professor/aplicacoes/{id}/relatorio/email` | Enviar PDF por e-mail |
| GET | `/professor/tentativas/{id}` | Detalhe da tentativa |
| GET | `/professor/tentativas/{id}/relatorio.pdf` | PDF individual |
| PATCH | `/professor/tentativas/{id}/nota` | Ajustar nota (motivo obrigatório) |
| DELETE | `/professor/tentativas/{id}` | Anular tentativa (motivo obrigatório) |

### 7.3 Aluno (`/aluno/**`, `ROLE_ALUNO`)

| Método | Rota | Ação |
|---|---|---|
| GET | `/aluno` | Avaliações disponíveis e próximas |
| POST | `/aluno/aplicacoes/{id}/tentativas` | Iniciar tentativa → redireciona para a prova |
| GET | `/aluno/tentativas/{id}` | Tela da prova |
| POST | `/aluno/tentativas/{id}/entrega` | Entregar |
| GET | `/aluno/tentativas/{id}/resultado` | Resultado (se permitido) |
| GET | `/aluno/notas` | Histórico de notas |

### 7.4 API da prova (`/api/v1`, `ROLE_ALUNO`, dono da tentativa)

| Método | Rota | Corpo / Retorno |
|---|---|---|
| PUT | `/api/v1/tentativas/{id}/respostas/{questaoId}` | `{alternativaId \| texto}` → `204` · `409` se prazo esgotado |
| POST | `/api/v1/tentativas/{id}/eventos` | `{tipo, dados}` → `{status, infracoes, tolerancia}` |
| POST | `/api/v1/tentativas/{id}/heartbeat` | — → `{status, segundosRestantes}` |

Se a resposta indicar `status != EM_ANDAMENTO`, o cliente redireciona para a tela de resultado.

### 7.5 Comum

| Método | Rota | Ação |
|---|---|---|
| GET | `/login` | Escolha: aluno ou professor |
| GET | `/login/professor` | Formulário do professor |
| POST | `/login` | Autenticação (professor por e-mail; aluno pelo id escolhido na lista) |
| POST | `/logout` | Sair |
| GET/POST | `/acesso` | Código da turma |
| GET | `/acesso/alunos` | Lista de nomes (exige código válido) |
| GET | `/acesso/alunos/{id}/entrar` | Senha do aluno |
| GET/POST | `/acesso/alunos/{id}/primeiro-acesso` | Criação de senha |
| GET/POST | `/conta/senha` | Troca de senha (obrigatória para o professor inicial) |

---

## 8. Anticola — especificação técnica

### 8.1 Camadas de proteção

| Camada | Modo `PADRAO` | Modo `SEB` |
|---|---|---|
| Tela cheia obrigatória para iniciar (Fullscreen API) | ✅ | (SEB já é quiosque) |
| Detecção de saída (`visibilitychange`, `blur`, `fullscreenchange`) | ✅ | ✅ |
| Bloqueio de copiar/colar/menu de contexto/seleção | ✅ (dificultador) | ✅ (nativo) |
| Bloqueio real de Alt+Tab e outros apps | ❌ impossível no navegador | ✅ |
| Marca d'água com nome + matrícula | ✅ | ✅ |
| Embaralhamento de questões/alternativas por aluno | ✅ | ✅ |
| Sessão única por tentativa | ✅ | ✅ |

### 8.2 Fluxo no cliente (JavaScript puro, `static/js/prova.js`)

1. Tela de instruções → botão "Iniciar" solicita tela cheia (exige gesto do usuário).
2. Listeners registram eventos e enviam a `POST /eventos` (com debounce local de 1s, reforçado no servidor).
3. Aviso visual a cada infração: "Infração 1 de 3 — ao atingir o limite a prova será encerrada".
4. Heartbeat a cada 15s; cronômetro ressincronizado com `segundosRestantes`.
5. Autosave por questão (`PUT /respostas/{questaoId}`), com fila e retry em caso de queda de rede.
6. `navigator.sendBeacon` em `pagehide` para registrar saída mesmo ao fechar a aba.

### 8.3 Marca d'água

Camada `position: fixed; pointer-events: none` sobre toda a prova, com nome + matrícula + data/hora
repetidos em diagonal, baixa opacidade. Objetivo: tornar rastreável qualquer foto vazada.

### 8.4 Embaralhamento

Ordem derivada de `tentativa.semente` (`new Random(semente)` + Fisher–Yates). Como a avaliação publicada
é imutável (RN-01), a ordem é reprodutível para correção, PDF e revisão sem armazenar listas.

### 8.5 Safe Exam Browser

- Professor gera o arquivo `.seb` (SEB Config Tool) e informa a **Config Key** na aplicação.
- Servidor valida em toda requisição da tentativa:
  `X-SafeExamBrowser-ConfigKeyHash == SHA-256(URL absoluta da requisição + configKey)` (hex).
- Comparação em tempo constante (`MessageDigest.isEqual`).

---

## 9. Segurança e LGPD

| Tema | Decisão |
|---|---|
| Autenticação | Spring Security, form login, sessão server-side (cookie `HttpOnly`, `Secure`, `SameSite=Lax`). Professor: e-mail + senha. Aluno: código da turma + nome + senha (§2.1). Sessão renovada após login e troca de senha. |
| Senhas | `DelegatingPasswordEncoder` (Argon2 ou BCrypt). Política mínima: 8+ caracteres. |
| Autorização | Por perfil **e por propriedade**: aluno só acessa as próprias tentativas e notas; somente o professor acessa gabaritos e resultados (verificação no service, não só na rota). |
| Força bruta | Bloqueio da conta após 5 falhas (RN-27). Rate limit por IP (Bucket4j) na fase 3. |
| CSRF | Habilitado em páginas e API. |
| Cabeçalhos | CSP restritiva (sem inline script), `X-Frame-Options: DENY`, HSTS em produção. |
| Gabarito | Nunca serializado para o aluno durante a tentativa (DTOs específicos, nunca entidades na view). |
| IDs | UUID (evita enumeração). |
| Segredos | Somente por variáveis de ambiente / `.env` fora do Git. `.env.example` versionado. |
| Supabase | Schema `avaliacoes` (não exposto), **Data API desativada**, **RLS ativado** em todas as tabelas, conexão via **session pooler** com `sslmode=require`. |
| LGPD | Alunos possivelmente menores (art. 14): coleta mínima (**apenas nome**); lista de nomes só visível com o código da turma; **sem** webcam/biometria; eventos usados só para fins acadêmicos; logs sem dados pessoais desnecessários. |

---

## 10. Requisitos não funcionais

| ID | Requisito |
|---|---|
| RNF-01 | Suportar ≥ 60 alunos simultâneos com p95 < 300 ms nas rotas da API da prova. |
| RNF-02 | Nenhuma perda de resposta já confirmada (autosave com confirmação do servidor). |
| RNF-03 | Interface responsiva (desktop prioritário), acessível (contraste AA, labels, navegação por teclado). |
| RNF-04 | Idioma pt-BR; fuso `America/Sao_Paulo` na exibição. |
| RNF-05 | Logs estruturados com correlação por requisição; sem senha/token em log. |
| RNF-06 | Envio de e-mail e geração de PDF **assíncronos**, sem bloquear requisições. |
| RNF-07 | Pool de conexões pequeno (Hikari máx. 5) compatível com o plano gratuito do Supabase. |

---

## 11. Stack e arquitetura

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 (LTS) |
| Framework | Spring Boot 4.x — Web MVC, Security, Data JPA, Validation, Mail, Actuator |
| Build | Maven (wrapper `./mvnw`) |
| Banco | PostgreSQL 16+ · Flyway |
| View | Thymeleaf + Thymeleaf Extras Spring Security · CSS próprio · JavaScript puro (ES modules) |
| PDF | OpenHTMLtoPDF (templates Thymeleaf) — **não usar iText (AGPL)** |
| E-mail | Spring Mail via SMTP transacional (Brevo/Resend; Gmail com senha de app em dev) |
| Testes | JUnit 5, AssertJ, Spring Boot Test, MockMvc, Spring Security Test, **Testcontainers** |
| Infra local | Docker Compose (PostgreSQL + Mailpit para capturar e-mails) |

### 11.1 Estrutura de pacotes (package-by-feature)

```
br.com.plataformaavaliacoes
├── PlataformaAvaliacoesApplication.java
├── compartilhado/      # exceções, ProblemDetails handler, auditoria base, utilitários de tempo
├── seguranca/          # SecurityConfig, UserDetailsService, rate limit, troca de senha
├── usuario/            # Usuario, perfis, bloqueio por tentativas
├── turma/              # Turma única, código de acesso, painel do professor
├── aluno/              # Gestão de alunos (professor) e área do aluno
├── acesso/             # Fluxo de entrada do aluno (código, nome, primeiro acesso)
├── avaliacao/          # Avaliacao, Questao, Alternativa, publicação, duplicação
├── aplicacao/          # Aplicacao, regras de janela, SEB
├── tentativa/          # Tentativa, Resposta, correção, embaralhamento, job de expiração
├── anticola/           # EventoSuspeito, política de infrações, API de eventos/heartbeat
├── nota/               # AjusteNota, consultas de resultado
└── relatorio/          # geração de PDF, envio de e-mail assíncrono
```

Cada feature segue: `Controller` (web/api) → `Service` (regras + transação) → `Repository` (Spring Data).
Regras de negócio ficam no **domínio/service**, nunca no controller ou no template.

### 11.2 Ambientes e configuração

| Perfil | Banco | E-mail |
|---|---|---|
| `dev` | PostgreSQL do Docker Compose | Mailpit (`localhost:8025`) |
| `test` | Testcontainers (descartável) | Mock |
| `prod` | Supabase (session pooler) | SMTP real |

Variáveis: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`,
`MAIL_PASSWORD`, `MAIL_FROM`, `APP_BASE_URL`, `PROFESSOR_INICIAL_NOME`, `PROFESSOR_INICIAL_EMAIL`, `PROFESSOR_INICIAL_SENHA`.

`spring.jpa.hibernate.ddl-auto=validate` em todos os perfis — **o esquema é responsabilidade exclusiva do Flyway**.
`spring.jpa.open-in-view=false`.

---

## 12. Convenções de código

- Injeção por construtor; classes `final` quando possível; sem `@Autowired` em campo.
- DTOs como `record`; validação com Bean Validation nos DTOs de entrada.
- Entidades JPA **nunca** expostas em views ou JSON.
- Valores monetários/notas com `BigDecimal`; datas com `Instant`/`OffsetDateTime`; tempo via `Clock` injetado (testável).
- Enums persistidos como `STRING`.
- Migrações: `V{n}__descricao_em_snake_case.sql`; migração aplicada **nunca** é editada.
- Commits no padrão **Conventional Commits** (`feat:`, `fix:`, `test:`, `refactor:`, `docs:`), citando RF/RN quando aplicável.
- Branches: `feat/<assunto>`, `fix/<assunto>`; integração via Pull Request.

---

## 13. Estratégia de testes

| Nível | O que cobre | Ferramenta |
|---|---|---|
| Unitário | Correção (RN-12), política de infrações (RN-14..16), prazo (RN-08), embaralhamento determinístico | JUnit + AssertJ, `Clock` fixo |
| Integração | Repositórios, migrações Flyway, transações | Testcontainers (PostgreSQL) |
| Web/Segurança | Autorização por perfil e por propriedade, CSRF, gabarito ausente no HTML/JSON do aluno | MockMvc + Spring Security Test |
| E2E (fase 2+) | Fluxo completo de prova com saída de tela | Playwright |

**Testes obrigatórios de segurança:** aluno A não acessa tentativa do aluno B; professor A não acessa
avaliação do professor B; resposta após prazo é rejeitada; HTML da prova não contém indicação de alternativa correta.

### Definição de pronto (DoD)

- [ ] Regras de negócio da tarefa cobertas por testes.
- [ ] `./mvnw verify` passando.
- [ ] Sem segredos no código; migrações novas versionadas.
- [ ] PR revisado (diff lido e entendido).

---

## 14. Roadmap

### Fase 1 — MVP
- [ ] Projeto base: Spring Boot, Docker Compose, Flyway, perfis, `CLAUDE.md`
- [ ] Autenticação: professor (e-mail) e aluno (código da turma + nome + senha), bloqueio, troca de senha
- [ ] Turma única com código de acesso e gestão de alunos em lote (RF-01..04)
- [ ] CRUD de avaliações com questões de múltipla escolha e V/F; publicação e duplicação (RF-05..11)
- [ ] Aplicações com janela de horário (RF-12..13)
- [ ] Realização da prova com autosave, cronômetro do servidor e entrega (RF-15..20)
- [ ] Correção automática e resultados (RF-21..22, RN-12)
- [ ] Job de expiração de tentativas (RN-10)

### Fase 2 — Anticola
- [ ] Tela cheia, detecção de eventos, debounce, tolerância e ações (RN-14..18)
- [ ] Heartbeat e sessão única (RN-19..20)
- [ ] Marca d'água e embaralhamento
- [ ] Acompanhamento ao vivo da aplicação (RF-14)

### Fase 3 — Relatórios e gestão
- [ ] Ajuste de nota e anulação auditados (RF-23)
- [ ] PDFs da aplicação e da tentativa (RF-25..26, RF-28)
- [ ] E-mail assíncrono ao encerrar aplicação (RF-27)
- [ ] Painel de notas do aluno (RF-24); rate limit por IP no login

### Fase 4 — Avançado
- [ ] Integração Safe Exam Browser (RN-21)
- [ ] Questões dissertativas com correção manual (RN-13)
- [ ] Banco de questões com sorteio por aluno
- [ ] Simulados com múltiplas tentativas e estatísticas por questão
- [ ] Backup automatizado (`pg_dump` via GitHub Actions)

---

## 15. Decisões registradas (ADR resumido)

| # | Decisão | Motivo | Alternativa descartada |
|---|---|---|---|
| 1 | PostgreSQL (Supabase) com Flyway | Persistência confiável, concorrência, integridade | Memória/arquivos JSON |
| 2 | Thymeleaf + JS puro | Um único projeto Java, menos complexidade, CSRF/sessão nativos | SPA React/TypeScript |
| 3 | Anticola com política configurável | Evitar zerar alunos por falso positivo; decisão final do professor | Zerar automaticamente sempre |
| 4 | SEB para bloqueio real | Navegador não pode bloquear o SO | Tentar bloquear via JS |
| 5 | Nota calculada + ajuste auditado | Integridade e rastreabilidade | CRUD livre de nota |
| 6 | Avaliação publicada imutável | Correção consistente entre alunos | Edição livre após aplicação |
| 7 | OpenHTMLtoPDF | Licença permissiva, layout em HTML/CSS | iText (AGPL) |
| 8 | Sem webcam | LGPD (menores, dado sensível) | Proctoring por imagem |
| 9 | Turma única | Uso real é uma turma; menos telas e regras (YAGNI) | Multi-turma desde o início |
| 10 | Aluno entra com nome + senha, protegido por código da turma | Simplicidade para o aluno sem expor nomes nem permitir "sequestro" de conta | Login por nome puro; e-mail/matrícula |
