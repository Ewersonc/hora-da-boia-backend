# Hora da Boia — Backend

Sistema web de reservas de mesas para restaurante. Trabalho de Engenharia de Software de Ewerson Costa e Darlison Valdivino.

O cliente escolhe data, número de pessoas e horário e recebe um código de reserva. A equipe acompanha a agenda do dia, registra reservas de balcão e controla o comparecimento. O administrador configura mesas, horários e regras. O sistema impede duas reservas na mesma mesa e no mesmo horário, inclusive com requisições simultâneas.


## Funcionalidades

- **Cliente:** identificação só com nome e telefone (sem senha) pelo botão "Agendar horário", consulta de horários livres, reserva, alteração, cancelamento e lista de reservas. O cadastro com e-mail e senha continua existindo na API.
- **Cardápio:** a página inicial lista pratos e bebidas ativos, vindos da API. A carga inicial traz 15 pratos e 10 bebidas.
- **Atendente:** agenda do dia, reserva de balcão (cliente sem cadastro), status de comparecimento e cancelamento.
- **Administrador:** tudo do atendente, mais mesas, horário de funcionamento, parâmetros de reserva, atendentes, histórico e **gestão do cardápio** (cadastrar, editar, desativar e excluir pratos e bebidas, com foto).
- **Automático:** a cada minuto, reservas confirmadas que passaram da tolerância de atraso viram "não compareceu".

Regras principais: reserva de 2 horas por padrão, mesa escolhida automaticamente (a menor que comporta o grupo), cancelamento e alteração até 2 horas antes, antecedência de 1 hora a 30 dias. Todos os valores são configuráveis. Veja a Especificação de Requisitos em `docs/fase-1`.

## Tecnologias

Java 21, Spring Boot 3, Spring Data JPA, Spring Security com JWT, MySQL 8, Flyway, JUnit 5, Testcontainers e pytest. O frontend (HTML, CSS e JavaScript) está em um projeto separado, `hora-da-boia-frontend`, e consome esta API.

## Cardápio e identificação por telefone

| Método e rota | Acesso | Função |
|---|---|---|
| `GET /api/cardapio` | público | `{ pratos: [...], bebidas: [...] }`, só produtos ativos |
| `GET /api/produtos/{id}/foto` | público | foto enviada pelo administrador |
| `GET /api/admin/produtos` | administrador | todos os produtos, inclusive inativos |
| `POST /api/admin/produtos` | administrador | cria produto (multipart: parte JSON `dados` e arquivo opcional `foto`) |
| `PUT /api/admin/produtos/{id}` | administrador | edita produto (mesmo formato; `removerFoto: true` volta à foto padrão) |
| `PATCH /api/admin/produtos/{id}/situacao` | administrador | `{ "ativo": true/false }` |
| `DELETE /api/admin/produtos/{id}` | administrador | exclui definitivamente |
| `POST /api/auth/identificacao` | público | `{ nome, telefone }`: devolve o token do cliente existente ou de um novo |

- **Carga inicial:** a migração `V102__cardapio_inicial.sql` insere os 25 produtos uma única vez (Flyway). A coluna `chave_seed` é única e a carga usa `ON DUPLICATE KEY UPDATE chave_seed = chave_seed`, então reiniciar ou reimplantar não duplica nem sobrescreve o que o administrador editou. As fotos iniciais são ilustrações servidas em `/imagens/cardapio`.
- **Fotos enviadas:** JPEG, PNG ou WebP de até 2 MB, conferidas pelo conteúdo do arquivo e guardadas no banco (tabela `produto_foto`), para sobreviver a novos deploys em hospedagens com disco efêmero.
- **Identificação por telefone:** o telefone (só dígitos, sem 55) é a referência; telefone já cadastrado reaproveita o cliente. Contas criadas com e-mail e senha **não** entram só pelo telefone (a API responde 409 e o cliente usa a tela de acesso). Cliente sem senha não tem e-mail; a migração `V101` tornou `email` e `senha_hash` opcionais.
- **Limite conhecido:** quem souber o telefone de um cliente sem senha consegue acessar as reservas dele. Veja as sugestões de melhoria na entrega.

### Mapa de mesas, avaliações e sobremesas

| Método e rota | Acesso | Função |
|---|---|---|
| `GET /api/atendimento/mapa-mesas?momento=` | atendente e administrador | situação de cada mesa ativa (`LIVRE`, `RESERVADA`, `OCUPADA`); sem `momento`, usa a hora atual |
| `POST /api/avaliacoes` | cliente | `{ reservaId, nota (1 a 5), comentario (até 300) }` |
| `GET /api/avaliacoes/minhas` | cliente | avaliações já feitas pelo cliente |
| `GET /api/admin/avaliacoes?nota=` | administrador | resumo (média, total, quantidade por nota) e histórico |

- **Mapa:** `OCUPADA` é reserva marcada como *compareceu* cobrindo o horário; `RESERVADA` é reserva confirmada cobrindo o horário; `LIVRE`, o resto. A mesa volta a `LIVRE` quando a reserva termina.
- **Avaliação:** só o dono da reserva avalia, uma vez por reserva, depois da visita (reserva *compareceu*, ou confirmada cujo horário já terminou).
- **Cardápio:** categorias `PRATO`, `SOBREMESA` e `BEBIDA`. A migração `V104` move *Pudim* e *Cartola* para sobremesas e acrescenta 3 sobremesas (total: 13 pratos, 5 sobremesas e 10 bebidas).
- **Telefone:** reserva de balcão e cadastro de atendente validam o telefone (DDD + 8 ou 9 dígitos) e o guardam formatado.

### Fotos reais do cardápio

Os produtos da carga inicial usam ilustrações. Para trocar por fotos reais, coloque os arquivos em `src/main/resources/static/imagens/cardapio/` com o **mesmo nome do produto** e extensão `.jpg`, `.jpeg`, `.webp` ou `.png` (têm prioridade sobre o `.svg`) e reinicie a aplicação. Prefira imagens de cerca de 800 x 600 px e até 200 KB. Nomes esperados:

- `carne-de-sol-com-macaxeira`
- `baiao-de-dois`
- `escondidinho-de-charque`
- `moqueca-de-peixe`
- `feijoada-da-boia`
- `picanha-na-chapa`
- `bobo-de-camarao`
- `file-a-parmegiana`
- `risoto-de-cogumelos`
- `lasanha-a-bolonhesa`
- `salada-da-casa-com-frango`
- `tilapia-frita-com-pirao`
- `strogonoff-de-frango`
- `pudim-de-leite`
- `cartola`
- `suco-de-caju`
- `suco-de-maracuja`
- `limonada-suica`
- `agua-de-coco`
- `cajuina-gelada`
- `refrigerante-lata`
- `agua-mineral`
- `cerveja-long-neck`
- `caipirinha-de-limao`
- `cafe-coado`
- `bolo-de-rolo`
- `mousse-de-maracuja`
- `sorvete-de-tapioca`

Produtos novos, cadastrados pelo administrador, recebem a foto direto na tela de Cardápio.

## Disponibilidade e intervalo entre reservas

Uma reserva ocupa **uma mesa** de `início` até `início + duração`. A mesa ainda precisa de um **intervalo de preparo** livre antes e depois de cada reserva. A regra está em um único lugar (`RegraOcupacao`), usada tanto pela consulta de horários livres quanto pela criação e alteração de reservas.

| Parâmetro | Onde configurar | Padrão |
|---|---|---|
| Duração da reserva | Configurações > Parâmetros de reserva (`duracao_minutos`) | 90 min (era 120) |
| Intervalo de preparo da mesa | idem (`intervalo_preparo_minutos`) | 15 min (novo) |
| Passo entre horários | idem (`passo_minutos`) | 15 min (era fixo em 30) |

A grade de horários começa na abertura do dia e avança de passo em passo; o último horário é aquele cuja reserva termina até o fechamento. `GET /api/disponibilidade` devolve `horarios` (livres) e `indisponiveis` (da mesma grade, para a tela mostrá-los desabilitados). O conflito é sempre por mesa: reservar uma mesa não bloqueia as outras. Na criação, as mesas candidatas são bloqueadas (`SELECT ... FOR UPDATE`) antes da checagem, então duas requisições para a mesma mesa são serializadas.

## Instalação

Requisitos: Java 21, Maven 3.9 ou superior e um MySQL 8 instalado e em execução na porta 3306 (o Docker só é necessário para rodar `mvn test`).

```
git clone https://github.com/[usuario]/hora-da-boia.git
cd hora-da-boia
```

No IntelliJ, abra a pasta do projeto (File > Open) e selecione o `pom.xml`, importando como projeto Maven.

## Configuração

O perfil `dev` usa o MySQL local e cria o banco `horadaboia` sozinho se ele não existir (`createDatabaseIfNotExist`), então basta o MySQL estar rodando e o usuário configurado ter permissão de criar o banco. Se o seu MySQL usa outro usuário ou senha (por exemplo `root`), defina `DB_USER` e `DB_PASSWORD`. Para produção, veja `docs/deploy.md`.

| Variável | Uso | Padrão no perfil dev |
|---|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME` | Endereço do banco | `localhost`, `3306`, `horadaboia` |
| `DB_USER`, `DB_PASSWORD` | Credenciais do banco | `horadaboia`, `horadaboia` |
| `DB_URL` | URL JDBC completa (perfil `prod`) | sem padrão |
| `JWT_SECRET` | Chave de assinatura dos tokens | chave de desenvolvimento (sem padrão em `prod`) |
| `ADMIN_EMAIL`, `ADMIN_PASSWORD` | Administrador inicial | `admin@horadaboia.local` e `admin12345` (somente dev) |
| `PORT` | Porta HTTP (perfil `prod`) | `8080` |
| `CORS_ORIGENS` | Endereço(s) do frontend autorizados a chamar a API, separados por vírgula | `http://localhost:5500`, `http://127.0.0.1:5500`, `http://localhost:3000` |

Nunca faça commit do arquivo `.env`.

## Execução

1. Deixe o MySQL em execução (o banco é criado automaticamente na primeira subida).
2. Aplicação: `mvn spring-boot:run`
3. Acesse:
   - Documentação da API (Swagger): http://localhost:8080/swagger-ui.html
   - Saúde: http://localhost:8080/actuator/health
4. Para usar a interface, suba o projeto `hora-da-boia-frontend` (veja o README dele). Ele abre em http://localhost:5500 e chama esta API em http://localhost:8080.

No perfil `dev` existem 4 mesas de exemplo e o administrador `admin@horadaboia.local` (senha `admin12345`). Crie atendentes pela tela de Atendentes e clientes pela tela de cadastro (no frontend).

Se preferir o wrapper do Maven (`./mvnw`), gere-o uma vez com `mvn wrapper:wrapper` e faça o commit dos arquivos criados.

## Testes

```
mvn test
cd testes-api && pip install -r requirements.txt && pytest -v
```

O `mvn test` usa o Testcontainers, que sobe um MySQL temporário e exige o Docker em execução. O `pytest` precisa da aplicação rodando. O plano completo está em `TestCasePlan.md` e os registros de execução em `docs/evidencias-de-testes.md`.

## Manutenção

- **Logs:** a saída do `mvn spring-boot:run`.
- **Banco de dados:** o esquema muda apenas por novas migrações em `src/main/resources/db/migration`. Uma migração já aplicada nunca é editada.
- **Backup:** `mysqldump -u root -p horadaboia > backup.sql`.
- **Atualização:** `git pull` e `mvn spring-boot:run`.
- **Parâmetros do restaurante:** horários, duração, antecedências, prazo de cancelamento e tolerância se ajustam pela tela de Configurações, sem alterar o código.

## Organização

```
src/main/java/br/com/horadaboia/
  config/       relógio, OpenAPI e administrador inicial
  security/     filtro JWT e regras de acesso
  controller/   rotas REST
  service/      regras de negócio e transações
  repository/   Spring Data JPA
  model/        entidades e enumerados
  dto/          objetos de entrada e saída da API
  exception/    exceções de negócio e tratamento de erros
  scheduler/    agendador de não comparecimento
src/main/resources/
  db/migration/ migrações Flyway
testes-api/     testes de API em pytest
docs/           documentos das fases, registro de IA e implantação
```

## Documentação

- Fases 1 e 2: `docs/fase-1` e `docs/fase-2`
- Plano de testes: `TestCasePlan.md`
- Implantação: `docs/deploy.md`
- Manual do usuário: `docs/Manual_do_Usuário.pdf`
- Uso de IA: `docs/Registro_de_Utilização_da_IA.pdf` e `docs/Relatório_de_Utilização_de_IA.pdf`

## Commits

Padrão Conventional Commits em português, com a história no final:

```
feat(reserva): impede sobreposição de horários na mesma mesa (US08)
```
