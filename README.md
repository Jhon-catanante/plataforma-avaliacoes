# Plataforma de Avaliações

Plataforma web para professores criarem e aplicarem provas e simulados às suas turmas, com correção
automática no servidor, mecanismos anticola, relatórios em PDF e envio por e-mail.

**Stack:** Java 21 · Spring Boot 4 · PostgreSQL (Supabase) · Flyway · Thymeleaf · Spring Security · Testcontainers

## Pré-requisitos

- JDK 21+
- Docker (Docker Desktop no Windows/macOS)

## Como rodar

```bash
./mvnw spring-boot:run
```

O PostgreSQL definido em `compose.yaml` sobe automaticamente. Acesse http://localhost:8080.

No Windows (PowerShell/CMD), use `mvnw.cmd` no lugar de `./mvnw`.

## Testes

```bash
./mvnw verify
```

Os testes de integração usam um PostgreSQL real e descartável via Testcontainers (requer Docker).

## Configuração de produção

Copie `.env.example` para `.env`, preencha com os dados do Supabase (session pooler) e execute com o
perfil `prod`:

```bash
./mvnw spring-boot:run -Dspring-boot.run.profiles=prod
```

## Documentação

- [Especificação do projeto](docs/ESPECIFICACAO.md) — requisitos, regras de negócio, modelo de dados e roadmap.
- [CLAUDE.md](CLAUDE.md) — convenções e comandos para desenvolvimento assistido por IA.

## Status

🚧 Em desenvolvimento — Fase 1 (MVP).
