# CLAUDE.md

Plataforma de Avaliações — Spring Boot (Java 21) para professores criarem e aplicarem provas/simulados
com correção no servidor e mecanismos anticola.

**Fonte de verdade:** `docs/ESPECIFICACAO.md`. Antes de implementar, leia a seção relevante e cite os
identificadores (`RF-xx`, `RN-xx`) no plano, nos testes e na mensagem de commit. Se uma tarefa contradiz
a especificação, pare e pergunte — não "resolva" em silêncio.

## Comandos

| Ação | Comando |
|---|---|
| Rodar localmente (sobe o Postgres do `compose.yaml` sozinho) | `./mvnw spring-boot:run` |
| Build completo + testes (o que o CI roda) | `./mvnw verify` |
| Um teste específico | `./mvnw test -Dtest=NomeDaClasseTest` |
| Health check | `curl localhost:8080/actuator/health` |

Testes de integração usam **Testcontainers**: exigem Docker em execução.

## Arquitetura

- **Package-by-feature** em `br.com.plataformaavaliacoes.<feature>` (ver §11.1 da especificação).
  `compartilhado/` = infraestrutura transversal; `seguranca/` = Spring Security.
- Fluxo: `Controller` → `Service` (regras + `@Transactional`) → `Repository` (Spring Data JPA).
  Regras de negócio **nunca** em controller ou template.
- Views: Thymeleaf + CSS + JavaScript puro em `static/`. **Sem script/estilo inline** — a CSP bloqueia.
  Fragmentos comuns em `templates/fragmentos/layout.html`.
- PUT/PATCH/DELETE em formulários via campo oculto `_method` (HiddenHttpMethodFilter habilitado).
- API JSON somente em `/api/v1/**`, erros em Problem Details (RFC 9457).

## Banco de dados

- PostgreSQL, schema **`avaliacoes`** (nunca `public` — o Supabase expõe `public` pela Data API).
  O schema é fixado no pool (`spring.datasource.hikari.schema`), valendo para JPA, JdbcTemplate e SQL nativo.
- Esquema gerenciado **exclusivamente pelo Flyway** em `src/main/resources/db/migration`
  (`V{n}__descricao.sql`). `ddl-auto=validate`. **Nunca editar uma migração já commitada** — criar uma nova.
- Toda tabela nova: `ALTER TABLE ... ENABLE ROW LEVEL SECURITY;` (defesa em profundidade no Supabase).
- PK `uuid`; datas `timestamptz`; notas `numeric(5,2)`; enums como `varchar`.
- Perfis: `dev` (padrão, compose), testes (Testcontainers), `prod` (Supabase via variáveis `DB_*`).

## Convenções de código

- Injeção por construtor; sem `@Autowired` em campo. Classes de configuração/controller package-private.
- DTOs como `record` com Bean Validation. **Entidades JPA nunca chegam à view ou ao JSON.**
- Tempo sempre via `Clock` injetado (nunca `Instant.now()` direto). Notas com `BigDecimal`.
- Gabarito (`alternativa.correta`) nunca é enviado ao aluno durante a tentativa (RN-11).
- Autorização por perfil **e por propriedade** verificada no service.
- Código, nomes e mensagens em **português**; termos técnicos consagrados podem ficar em inglês.

## Testes

- Toda regra de negócio nova tem teste. Integração segue o padrão `@SpringBootTest` +
  `@Import(TestcontainersConfiguration.class)`; web com `MockMvcTester`.
- Nomes descritivos em português: `alunoNaoAcessaTentativaDeOutroAluno()`.
- Pronto = `./mvnw verify` verde.

## Git

- Branches `feat/...`, `fix/...`; integração via Pull Request (CI precisa passar).
- Conventional Commits em português: `feat: implementa CRUD de turmas (RF-01)`.
- Segredos só em `.env` (ignorado). Nunca commitar credenciais.
