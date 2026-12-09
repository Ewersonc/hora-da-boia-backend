-- Nova categoria SOBREMESA e avaliações dos clientes.

ALTER TABLE produto DROP CHECK chk_produto_categoria;
ALTER TABLE produto ADD CONSTRAINT chk_produto_categoria CHECK (categoria IN ('PRATO', 'SOBREMESA', 'BEBIDA'));

-- Os dois doces que eram "pratos" na carga inicial passam a ser sobremesas (só se ainda forem pratos).
UPDATE produto SET categoria = 'SOBREMESA' WHERE chave_seed IN ('pudim-de-leite', 'cartola') AND categoria = 'PRATO';

INSERT INTO produto (chave_seed, nome, descricao, preco, categoria, foto_padrao) VALUES
    ('bolo-de-rolo', 'Bolo de rolo', 'Massa fina enrolada com recheio de goiabada cremosa, receita pernambucana.', 14.90, 'SOBREMESA', '/imagens/cardapio/bolo-de-rolo.svg'),
    ('mousse-de-maracuja', 'Mousse de maracujá', 'Mousse aerada de maracujá com calda da própria fruta.', 15.90, 'SOBREMESA', '/imagens/cardapio/mousse-de-maracuja.svg'),
    ('sorvete-de-tapioca', 'Sorvete de tapioca', 'Duas bolas de sorvete de creme com crocante de tapioca e coco.', 17.90, 'SOBREMESA', '/imagens/cardapio/sorvete-de-tapioca.svg')
ON DUPLICATE KEY UPDATE chave_seed = chave_seed;

-- Uma avaliação por reserva, feita pelo cliente dono da reserva.
CREATE TABLE avaliacao (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    reserva_id  BIGINT       NOT NULL UNIQUE,
    cliente_id  BIGINT       NOT NULL,
    nota        TINYINT      NOT NULL,
    comentario  VARCHAR(300) NULL,
    criado_em   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT chk_avaliacao_nota    CHECK (nota BETWEEN 1 AND 5),
    CONSTRAINT fk_avaliacao_reserva  FOREIGN KEY (reserva_id) REFERENCES reserva (id) ON DELETE CASCADE,
    CONSTRAINT fk_avaliacao_cliente  FOREIGN KEY (cliente_id) REFERENCES usuario (id)
) ENGINE=InnoDB;

CREATE INDEX idx_avaliacao_criado_em ON avaliacao (criado_em);
