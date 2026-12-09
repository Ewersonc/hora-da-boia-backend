-- Cardápio inicial: 15 pratos e 10 bebidas. As fotos são ilustrações servidas pelo próprio backend (/imagens/cardapio).
-- A migração roda uma única vez e, mesmo que rodasse de novo, a chave_seed única impede duplicar
-- e o ON DUPLICATE KEY não altera produtos que o administrador já editou.
INSERT INTO produto (chave_seed, nome, descricao, preco, categoria, foto_padrao) VALUES
    ('carne-de-sol-com-macaxeira', 'Carne de sol com macaxeira', 'Carne de sol macia, desfiada na hora, com macaxeira cozida na manteiga de garrafa e vinagrete.', 54.90, 'PRATO', '/imagens/cardapio/carne-de-sol-com-macaxeira.svg'),
    ('baiao-de-dois', 'Baião de dois cremoso', 'Arroz e feijão de corda com queijo coalho, nata e coentro. Acompanha farofa crocante.', 42.90, 'PRATO', '/imagens/cardapio/baiao-de-dois.svg'),
    ('escondidinho-de-charque', 'Escondidinho de charque', 'Purê de macaxeira gratinado com charque desfiado, requeijão e cebola roxa.', 38.90, 'PRATO', '/imagens/cardapio/escondidinho-de-charque.svg'),
    ('moqueca-de-peixe', 'Moqueca de peixe', 'Posta de peixe no leite de coco e azeite de dendê, com pimentões e coentro. Serve arroz e pirão.', 69.90, 'PRATO', '/imagens/cardapio/moqueca-de-peixe.svg'),
    ('feijoada-da-boia', 'Feijoada da Boia', 'Feijão preto com carnes selecionadas, couve na manteiga, laranja, farofa e arroz branco.', 59.90, 'PRATO', '/imagens/cardapio/feijoada-da-boia.svg'),
    ('picanha-na-chapa', 'Picanha na chapa', 'Picanha grelhada no ponto, com fritas rústicas, vinagrete e farofa de alho.', 89.90, 'PRATO', '/imagens/cardapio/picanha-na-chapa.svg'),
    ('bobo-de-camarao', 'Bobó de camarão', 'Camarões em creme de mandioca com leite de coco e dendê. Acompanha arroz branco.', 74.90, 'PRATO', '/imagens/cardapio/bobo-de-camarao.svg'),
    ('file-a-parmegiana', 'Filé à parmegiana', 'Filé empanado coberto com molho de tomate caseiro e queijo gratinado. Serve arroz e batata frita.', 52.90, 'PRATO', '/imagens/cardapio/file-a-parmegiana.svg'),
    ('risoto-de-cogumelos', 'Risoto de cogumelos', 'Arroz arbóreo cremoso com mix de cogumelos, vinho branco e parmesão. Opção vegetariana.', 48.90, 'PRATO', '/imagens/cardapio/risoto-de-cogumelos.svg'),
    ('lasanha-a-bolonhesa', 'Lasanha à bolonhesa', 'Massa fresca em camadas com ragu de carne, molho branco e queijo gratinado.', 44.90, 'PRATO', '/imagens/cardapio/lasanha-a-bolonhesa.svg'),
    ('salada-da-casa-com-frango', 'Salada da casa com frango', 'Folhas frescas, tomate, cenoura e milho com frango grelhado e molho de mostarda e mel.', 36.90, 'PRATO', '/imagens/cardapio/salada-da-casa-com-frango.svg'),
    ('tilapia-frita-com-pirao', 'Tilápia frita com pirão', 'Tilápia inteira frita e crocante com pirão de caldo de peixe, arroz e salada.', 49.90, 'PRATO', '/imagens/cardapio/tilapia-frita-com-pirao.svg'),
    ('strogonoff-de-frango', 'Strogonoff de frango', 'Frango em molho cremoso de tomate e creme de leite, com arroz branco e batata palha.', 41.90, 'PRATO', '/imagens/cardapio/strogonoff-de-frango.svg'),
    ('pudim-de-leite', 'Pudim de leite da casa', 'Pudim de leite condensado com calda de caramelo, receita de família.', 16.90, 'PRATO', '/imagens/cardapio/pudim-de-leite.svg'),
    ('cartola', 'Cartola', 'Banana-da-terra frita com queijo coalho derretido, açúcar e canela.', 22.90, 'PRATO', '/imagens/cardapio/cartola.svg'),
    ('suco-de-caju', 'Suco de caju', 'Suco natural da fruta, gelado, 400 ml.', 12.00, 'BEBIDA', '/imagens/cardapio/suco-de-caju.svg'),
    ('suco-de-maracuja', 'Suco de maracujá', 'Suco natural, levemente adoçado, 400 ml.', 12.00, 'BEBIDA', '/imagens/cardapio/suco-de-maracuja.svg'),
    ('limonada-suica', 'Limonada suíça', 'Limão batido com leite condensado e gelo, 400 ml.', 14.00, 'BEBIDA', '/imagens/cardapio/limonada-suica.svg'),
    ('agua-de-coco', 'Água de coco', 'Água de coco gelada, servida no copo, 300 ml.', 10.00, 'BEBIDA', '/imagens/cardapio/agua-de-coco.svg'),
    ('cajuina-gelada', 'Cajuína gelada', 'Bebida típica de caju, sem álcool, 300 ml.', 9.00, 'BEBIDA', '/imagens/cardapio/cajuina-gelada.svg'),
    ('refrigerante-lata', 'Refrigerante em lata', 'Linha tradicional, 350 ml. Pergunte pelos sabores disponíveis.', 8.00, 'BEBIDA', '/imagens/cardapio/refrigerante-lata.svg'),
    ('agua-mineral', 'Água mineral', 'Com ou sem gás, garrafa de 500 ml.', 6.00, 'BEBIDA', '/imagens/cardapio/agua-mineral.svg'),
    ('cerveja-long-neck', 'Cerveja long neck', 'Pilsen gelada, 330 ml. Venda para maiores de 18 anos.', 14.00, 'BEBIDA', '/imagens/cardapio/cerveja-long-neck.svg'),
    ('caipirinha-de-limao', 'Caipirinha de limão', 'Cachaça, limão e açúcar. Também com vodca. Venda para maiores de 18 anos.', 22.00, 'BEBIDA', '/imagens/cardapio/caipirinha-de-limao.svg'),
    ('cafe-coado', 'Café coado', 'Café fresco coado na hora, xícara de 100 ml.', 7.00, 'BEBIDA', '/imagens/cardapio/cafe-coado.svg')
ON DUPLICATE KEY UPDATE chave_seed = chave_seed;
