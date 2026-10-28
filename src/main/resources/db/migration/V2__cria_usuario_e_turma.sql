-- Usuários (professor e alunos) e configuração da turma única.
-- Especificação: §2, §6.1, RN-24..RN-28.

CREATE TABLE usuario (
    id                      uuid         PRIMARY KEY,
    nome                    varchar(120) NOT NULL,
    email                   varchar(254),
    senha_hash              varchar(100),
    perfil                  varchar(20)  NOT NULL,
    troca_senha_obrigatoria boolean      NOT NULL DEFAULT false,
    ativo                   boolean      NOT NULL DEFAULT true,
    tentativas_falhas       smallint     NOT NULL DEFAULT 0,
    bloqueado_ate           timestamptz,
    senha_definida_em       timestamptz,
    criado_em               timestamptz  NOT NULL,
    atualizado_em           timestamptz  NOT NULL,
    versao                  bigint       NOT NULL DEFAULT 0,

    CONSTRAINT ck_usuario_perfil CHECK (perfil IN ('PROFESSOR', 'ALUNO')),
    CONSTRAINT ck_usuario_nome_preenchido CHECK (length(trim(nome)) > 0),
    CONSTRAINT ck_usuario_tentativas CHECK (tentativas_falhas >= 0),
    -- Professor sempre tem e-mail e senha; aluno nunca tem e-mail (coleta mínima — LGPD)
    CONSTRAINT ck_usuario_professor_credenciais
        CHECK (perfil <> 'PROFESSOR' OR (email IS NOT NULL AND senha_hash IS NOT NULL)),
    CONSTRAINT ck_usuario_aluno_sem_email
        CHECK (perfil <> 'ALUNO' OR email IS NULL)
);

-- E-mail único sem diferenciar maiúsculas/minúsculas
CREATE UNIQUE INDEX uk_usuario_email ON usuario (lower(email)) WHERE email IS NOT NULL;

-- RN-24: nome de aluno único sem diferenciar maiúsculas/minúsculas
CREATE UNIQUE INDEX uk_usuario_nome_aluno ON usuario (lower(nome)) WHERE perfil = 'ALUNO';

ALTER TABLE usuario ENABLE ROW LEVEL SECURITY;

CREATE TABLE turma (
    id             smallint     PRIMARY KEY DEFAULT 1,
    nome           varchar(80)  NOT NULL,
    codigo_acesso  varchar(12)  NOT NULL,
    atualizado_em  timestamptz  NOT NULL,

    -- Escopo de turma única (ADR 9): no máximo uma linha
    CONSTRAINT ck_turma_unica CHECK (id = 1),
    CONSTRAINT ck_turma_nome_preenchido CHECK (length(trim(nome)) > 0)
);

ALTER TABLE turma ENABLE ROW LEVEL SECURITY;
