# Hora da Boia — Backend

Sistema web de reservas de mesas para restaurante. Trabalho de Engenharia de Software de Ewerson Costa e Darlison Valdivino.

O cliente vê o cardápio, escolhe data, número de pessoas e horário e recebe um código de reserva. A equipe acompanha a agenda e o mapa de mesas, registra reservas de balcão e controla o comparecimento. O administrador configura mesas, horários, regras e cardápio. O sistema impede duas reservas na mesma mesa e no mesmo horário, inclusive com requisições simultâneas.

## Funcionalidades

- **Cliente:** identificação só com nome e telefone (sem senha), consulta de horários livres, reserva, alteração, cancelamento, lista de reservas e avaliação da visita (1 a 5 estrelas e comentário). O cadastro com e-mail e senha continua existindo na API.
- **Cardápio:** pratos, sobremesas e bebidas ativos, exibidos na página inicial. A carga inicial traz 13 pratos, 5 sobremesas e 10 bebidas.
- **Atendente:** agenda do dia, mapa de mesas (livre, reservada, ocupada), reserva de balcão, status de comparecimento e cancelamento.
- **Administrador:** tudo do atendente, mais mesas, horário de funcionamento, parâmetros de reserva, atendentes, histórico, gestão do cardápio (com foto) e histórico de avaliações.
- **Automático:** a cada minuto, reservas confirmadas que passaram da tolerância de atraso viram "não compareceu".

Valores padrão: reserva de 90 minutos, 15 minutos de preparo da mesa, horários de 15 em 15 minutos, cancelamento e alteração até 2 horas antes, antecedência de 1 hora a 30 dias. Todos são configuráveis. Veja a Especificação de Requisitos em `docs/fase-1`.

## Tecnologias

Java 21, Spring Boot 3, Spring Data JPA, Spring Security com JWT, MySQL 8, Flyway, JUnit 5, Testcontainers e pytest. O frontend (Vite + React) está em um projeto separado, `hora-da-boia-frontend`, e consome esta API.

## Rotas principais

| Rota | Acesso | Função |
|---|---|---|
| `POST /api/auth/identificacao` | público | `{ nome, telefone }`: devolve o token do cliente existente ou de um novo |
| `GET /api/cardapio` | público | `{ pratos, sobremesas, bebidas }`, só produtos ativos |
| `GET /api/produtos/{id}/foto` | público | foto enviada pelo administrador |
| `GET /api/disponibilidade?data=&pessoas=` | público | `horarios` (livres) e `indisponiveis` (da mesma grade) |
| `/api/admin/produtos` | administrador | `GET`, `POST` e `PUT /{id}` (multipart: parte JSON `dados` e `foto` opcional), `PATCH /{id}/situacao`, `DELETE /{id}` |
| `GET /api/atendimento/mapa-mesas?momento=` | atendente e administrador | situação de cada mesa ativa; sem `momento`, usa a hora atual |
| `POST /api/avaliacoes`, `GET /api/avaliacoes/minhas` | cliente | `{ reservaId, nota (1 a 5), comentario (até 300) }` e avaliações já feitas |
| `GET /api/admin/avaliacoes?nota=` | administrador | resumo (média, total, quantidade por nota) e histórico |

As demais rotas (reservas, mesas, atendentes, configurações) estão no Swagger.

## Regras de negócio

- **Identificação por telefone:** o telefone (só dígitos, sem 55) localiza o cliente; telefone já cadastrado reaproveita o cadastro. Contas com e-mail e senha não entram só pelo telefone (a API responde 409). Limite conhecido: quem souber o telefone de um cliente sem senha acessa as reservas dele.
- **Telefone:** identificação, reserva de balcão e cadastro de atendente validam DDD + 8 ou 9 dígitos e guardam o número formatado.
- **Ocupação de mesa:** uma reserva ocupa a mesa de `início` até `início + duração`, e a mesa precisa de um intervalo de preparo livre antes e depois. A regra está em `RegraOcupacao`, usada tanto na consulta de horários quanto na criação e alteração de reservas, e o conflito é sempre por mesa. As mesas candidatas são bloqueadas (`SELECT ... FOR UPDATE`) antes da checagem.
- **Parâmetros:** duração (90 min), intervalo de preparo (15 min) e passo entre horários (15 min) ficam em Configurações > Parâmetros de reserva. A grade começa na abertura do dia e a reserva precisa terminar até o fechamento.
- **Mapa de mesas:** `OCUPADA` é reserva marcada como *compareceu* cobrindo o horário; `RESERVADA`, reserva confirmada cobrindo o horário; `LIVRE`, o resto.
- **Avaliação:** só o dono da reserva avalia, uma vez por reserva, depois da visita (*compareceu*, ou confirmada cujo horário já terminou).
- **Cardápio:** a carga inicial é a migração `V102` (mais `V104` para sobremesas), que roda uma vez e não sobrescreve edições do administrador. Fotos enviadas (JPEG, PNG ou WebP, até 2 MB) ficam no banco, na tabela `produto_foto`.
- **Fotos reais da carga inicial:** coloque em `src/main/resources/static/imagens/cardapio/` um arquivo com o mesmo nome do produto (`baiao-de-dois.jpg`, por exemplo; também vale `.jpeg`, `.webp` e `.png`) e reinicie. Ele tem prioridade sobre o `.svg`. Os nomes são os de `chave_seed` em `V102__cardapio_inicial.sql` e `V104__sobremesas_e_avaliacoes.sql`.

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

No perfil `dev` existem 4 mesas de exemplo e o administrador `admin@horadaboia.local` (senha `admin12345`). Crie atendentes pela tela de Atendentes. Clientes se identificam pelo botão "Agendar horário" da página inicial, só com nome e telefone.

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
- **Parâmetros do restaurante:** horários, duração, intervalo de preparo, antecedências, prazo de cancelamento e tolerância se ajustam pela tela de Configurações, sem alterar o código.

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
  db/migration/ migrações Flyway (V100 é só de dev)
  static/imagens/cardapio/ fotos e ilustrações da carga inicial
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
