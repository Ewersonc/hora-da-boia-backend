-- Cardápio (pratos e bebidas) e identificação de cliente apenas por nome e telefone.

-- Cliente identificado só pelo telefone não tem e-mail nem senha.
-- O índice único de e-mail continua valendo (o MySQL aceita vários NULL).
ALTER TABLE usuario MODIFY email VARCHAR(150) NULL;
ALTER TABLE usuario MODIFY senha_hash VARCHAR(100) NULL;

-- Telefone só com dígitos (sem DDI 55), usado para localizar o cliente.
ALTER TABLE usuario ADD COLUMN telefone_normalizado VARCHAR(20) NULL;
UPDATE usuario SET telefone_normalizado = REGEXP_REPLACE(telefone, '[^0-9]', '') WHERE telefone IS NOT NULL;
UPDATE usuario SET telefone_normalizado = SUBSTRING(telefone_normalizado, 3)
    WHERE telefone_normalizado LIKE '55%' AND CHAR_LENGTH(telefone_normalizado) IN (12, 13);
CREATE INDEX idx_usuario_perfil_telefone ON usuario (perfil, telefone_normalizado);

CREATE TABLE produto (
    id             BIGINT AUTO_INCREMENT PRIMARY KEY,
    chave_seed     VARCHAR(60)   NULL UNIQUE,
    nome           VARCHAR(100)  NOT NULL,
    descricao      VARCHAR(400)  NOT NULL,
    preco          DECIMAL(10,2) NOT NULL,
    categoria      VARCHAR(10)   NOT NULL,
    foto_padrao    VARCHAR(200)  NULL,
    foto_enviada   BOOLEAN       NOT NULL DEFAULT FALSE,
    ativo          BOOLEAN       NOT NULL DEFAULT TRUE,
    criado_em      DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    atualizado_em  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_produto_categoria CHECK (categoria IN ('PRATO', 'BEBIDA')),
    CONSTRAINT chk_produto_preco     CHECK (preco > 0)
) ENGINE=InnoDB;

CREATE INDEX idx_produto_categoria_ativo ON produto (categoria, ativo);

-- Foto enviada pelo administrador, guardada no banco para sobreviver a novos deploys.
CREATE TABLE produto_foto (
    produto_id     BIGINT      PRIMARY KEY,
    tipo_conteudo  VARCHAR(30) NOT NULL,
    conteudo       MEDIUMBLOB  NOT NULL,
    CONSTRAINT fk_produto_foto_produto FOREIGN KEY (produto_id) REFERENCES produto (id) ON DELETE CASCADE
) ENGINE=InnoDB;
