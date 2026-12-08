# Monitor E-Commerce - API Administrativa

Projeto desenvolvido para a disciplina de **Tópicos em Programação I** (UNITINS - Ciência da Computação / Sistemas de Informação), ministrada pelo **Prof. Jânio Elias Teixeira Júnior**.

O sistema consiste em um web service REST construído com **Java 25**, **Quarkus 3.38.3**, **Hibernate ORM com Panache** e **PostgreSQL**, seguindo o padrão arquitetural em camadas ensinado pelo professor.

---

## 🎯 Requisitos da Avaliação A1 Atendidos

| Requisito Avaliado | Como foi implementado no projeto | Entidades Envolvidas |
| :--- | :--- | :--- |
| **Herança (Inheritance)** | `@Inheritance(strategy = InheritanceType.JOINED)` com classe base e tabelas filhas compartilhando PK | `Monitor` (base) $\rightarrow$ `GamingMonitor` e `ProfessionalMonitor` |
| **Composição (1:1)** | `@OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)` onde a parte depende do ciclo de vida do todo | `Monitor` (1) $\longleftrightarrow$ (1) `HardwareSpec` |
| **Associação (1:N)** | `@ManyToOne @JoinColumn(name = "id_brand")` entre entidades independentes | `Brand` (1) $\longleftrightarrow$ (N) `Monitor` |
| **Agregação (N:N)** | `@ManyToMany` via tabela `monitor_accessory` para itens agregados que existem independentemente | `Monitor` (N) $\longleftrightarrow$ (N) `Accessory` |
| **Muitos para Muitos (N:N)** | `@ManyToMany` via tabela `monitor_feature` com chave composta e `@JoinTable` | `Monitor` (N) $\longleftrightarrow$ (N) `Feature` |
| **Cardinalidade 1:1** | Relação unívoca entre o monitor e sua especificação técnica | `Monitor` (1) $\longleftrightarrow$ (1) `HardwareSpec` |
| **Cardinalidade 1:N** | Uma marca possui vários monitores; o monitor pertence a uma marca | `Brand` (1) $\longleftrightarrow$ (N) `Monitor` |
| **Cardinalidade N:N** | Monitores possuem múltiplos recursos/tecnologias; o mesmo recurso está em vários monitores | `Monitor` (N) $\longleftrightarrow$ (N) `Feature` |
| **Mínimo de 5 CRUDs** | **6 CRUDs Administrativos completos** com POST, GET por ID, GET busca/filtro, PUT e DELETE | `Brand`, `Feature`, `Accessory`, `Monitor`, `GamingMonitor`, `ProfessionalMonitor` |

---

## 🏛️ Padrão Arquitetural das Camadas

```
src/main/java/br/unitins/top1/
├── model/                  # Entidades JPA (DefaultEntity, Brand, Feature, Accessory, HardwareSpec, Monitor, ...)
│   └── converterjpa/       # Conversores de atributo JPA (TipoPainelConverter)
├── dto/                    # Java Records de entrada (validações Jakarta) e saída (fromEntity)
├── repository/             # PanacheRepository<T> com queries personalizadas (findByName, etc.)
├── service/                # Interfaces de serviço e implementações @ApplicationScoped com @Transactional
└── resource/               # Endpoints REST (JAX-RS / Quarkus REST) com status codes HTTP padronizados
```

---

## 🚀 Endpoints da API Administrativa

A documentação interativa Swagger UI pode ser acessada em: `http://localhost:8080/q/swagger-ui`

### 1. Brands (Marcas / Fabricantes)
- `GET /brands` - Listar todas as marcas
- `GET /brands/{id}` - Buscar marca por ID
- `GET /brands/search?name={name}` - Buscar marcas por nome
- `POST /brands` - Cadastrar nova marca (201 Created)
- `PUT /brands/{id}` - Atualizar marca existente (204 No Content)
- `DELETE /brands/{id}` - Excluir marca (204 No Content)

### 2. Features (Recursos / Tecnologias: G-Sync, HDR10, FreeSync)
- `GET /features` - Listar todos os recursos
- `GET /features/{id}` - Buscar recurso por ID
- `GET /features/search?name={name}` - Buscar recurso por nome
- `POST /features` - Cadastrar recurso (201 Created)
- `PUT /features/{id}` - Atualizar recurso (204 No Content)
- `DELETE /features/{id}` - Excluir recurso (204 No Content)

### 3. Accessories (Acessórios de Monitores: Braço VESA, Cabos, ScreenBar)
- `GET /accessories` - Listar todos os acessórios
- `GET /accessories/{id}` - Buscar acessório por ID
- `GET /accessories/search?name={name}` - Buscar por nome
- `GET /accessories/search/category?category={category}` - Buscar por categoria
- `POST /accessories` - Cadastrar acessório (201 Created)
- `PUT /accessories/{id}` - Atualizar acessório (204 No Content)
- `DELETE /accessories/{id}` - Excluir acessório (204 No Content)

### 4. Monitors (Monitores Base)
- `GET /monitors` - Listar monitores
- `GET /monitors/{id}` - Buscar monitor por ID
- `GET /monitors/search?name={name}` - Buscar monitores por nome
- `GET /monitors/search/brand?brandId={brandId}` - Buscar monitores por marca
- `POST /monitors` - Cadastrar monitor com especificação técnica, recursos e acessórios (201 Created)
- `PUT /monitors/{id}` - Atualizar monitor (204 No Content)
- `DELETE /monitors/{id}` - Excluir monitor e sua HardwareSpec em cascata (204 No Content)

### 5. Gaming Monitors (Monitores Gamer - Herança)
- `GET /gaming-monitors` - Listar monitores gamer
- `GET /gaming-monitors/{id}` - Buscar por ID
- `GET /gaming-monitors/search?name={name}` - Buscar por nome
- `POST /gaming-monitors` - Cadastrar monitor gamer (refreshRate, responseTime, gsyncSupport)
- `PUT /gaming-monitors/{id}` - Atualizar monitor gamer (204 No Content)
- `DELETE /gaming-monitors/{id}` - Excluir monitor gamer (204 No Content)

### 6. Professional Monitors (Monitores Profissionais - Herança)
- `GET /professional-monitors` - Listar monitores profissionais
- `GET /professional-monitors/{id}` - Buscar por ID
- `GET /professional-monitors/search?name={name}` - Buscar por nome
- `POST /professional-monitors` - Cadastrar monitor profissional (colorAccuracy, heightAdjustment)
- `PUT /professional-monitors/{id}` - Atualizar monitor profissional (204 No Content)
- `DELETE /professional-monitors/{id}` - Excluir monitor profissional (204 No Content)

---

## 🛠️ Como Executar

```bash
# Executar em modo desenvolvimento
./mvnw quarkus:dev

# Executar os testes
./mvnw test
```

## API da loja e autenticação

Os seis CRUDs administrativos exigem um JWT com perfil `ADMIN`. Faça login em
`POST /auth/login` e use `Authorization: Bearer <accessToken>`. No Swagger,
informe o token em **Authorize**. O cadastro público sempre cria o perfil
`CUSTOMER`.

| Método e rota | Acesso | Operação |
| --- | --- | --- |
| `GET /store/products?name=UltraGear` | Público | Busca por nome. Omita o parâmetro para listar. |
| `GET /store/products/{id}` | Público | Detalhes com o DTO da loja. |
| `POST /auth/register` | Público | Cadastro simples com `name`, `email` e `password`. |
| `POST /auth/register/complete` | Público | Cadastro simples no campo `account`, mais `phone` e `address`. |
| `POST /auth/login` | Público | Recebe `email` e `password`. |
| `GET /auth/me` | Cliente ou administrador | Consulta o perfil autenticado. |
| `PUT /auth/alterar-senha` | Cliente ou administrador | Recebe `currentPassword` e `newPassword`. |
| `POST /auth/password-reset/request` | Público | Solicita um código para o `email`. |
| `POST /auth/password-reset/confirm` | Público | Recebe `token` e `newPassword`. |
| `PUT /store/me` | Cliente | Atualiza `name` e `phone`. |
| `GET /store/me/addresses` | Cliente | Lista os endereços da conta. |
| `POST /store/me/addresses` | Cliente | Cadastra um endereço na conta. |
| `GET /store/me/wishlist` | Cliente | Lista os produtos favoritos. |
| `PUT /store/me/wishlist/{id}` | Cliente | Adiciona um produto à lista. |
| `DELETE /store/me/wishlist/{id}` | Cliente | Remove um produto da lista. |
| `POST /store/me/orders` | Cliente | Registra um pedido e calcula o valor pelo catálogo. |
| `GET /store/me/orders` | Cliente | Lista pedidos com preços e endereço da compra. |

Um endereço recebe `postalCode`, `street`, `number`, `complement` (opcional),
`neighborhood`, `city` e `state`. Na compra, envie o cabeçalho
`Idempotency-Key` com um UUID e um corpo como
`{"addressId":1,"items":[{"monitorId":1,"quantity":2}]}`. A API retorna
`201` na criação e `200` ao repetir o mesmo pedido com a mesma chave. O preço
é calculado no servidor. A compra representa o registro do pedido acadêmico.

Para executar no Windows, aponte `QUARKUS_DATASOURCE_JDBC_URL`,
`QUARKUS_DATASOURCE_USERNAME` e `QUARKUS_DATASOURCE_PASSWORD` para um
PostgreSQL de desenvolvimento. Em um banco descartável recém-criado,
`QUARKUS_HIBERNATE_ORM_SCHEMA_MANAGEMENT_STRATEGY=update` cria as tabelas.
Para importar os exemplos de `import.sql` uma vez, defina também
`QUARKUS_HIBERNATE_ORM_SQL_LOAD_SCRIPT=import.sql` na primeira inicialização.
Use `MONITOR_ADMIN_EMAIL` e `MONITOR_ADMIN_PASSWORD` para criar a conta de
administrador na primeira execução e rode `./mvnw.cmd quarkus:dev`.

O modo empacotado requer `MONITOR_JWT_SECRET`, uma chave aleatória de pelo
menos 32 bytes codificada em Base64. A recuperação por e-mail usa o Brevo
quando `MONITOR_RECOVERY_BREVO_API_KEY` e `MONITOR_RECOVERY_SENDER` (remetente
verificado) estão configurados. Os testes usam um provedor de recuperação
em memória.

Rode `./mvnw.cmd test` com um banco PostgreSQL **descartável** para o perfil de
testes. Configure `MONITOR_TEST_DATABASE_URL`,
`MONITOR_TEST_DATABASE_USER` e `MONITOR_TEST_DATABASE_PASSWORD` ou use o
padrão `127.0.0.1:55439/monitor_test`, com usuário `monitor_test` e senha
`isolated-test`. A suíte recria o esquema do banco indicado para testes.

### Logs da camada Resource

Cada Resource usa um `org.jboss.logging.Logger` com o nome da própria classe.
Em desenvolvimento, o nível `DEBUG` está habilitado para o pacote
`br.unitins.top1.resource`. Consultas e tentativas de login aparecem em `DEBUG`.
Operações concluídas aparecem em `INFO`, depois do retorno do serviço.
Credenciais recusadas geram um `WARN`. As mensagens são fixas e omitem os
valores recebidos, inclusive filtros de busca, senhas, tokens e dados pessoais.

Para demonstrar, rode `.\mvnw.cmd quarkus:dev` e abra o Swagger UI em
`http://localhost:8080/q/swagger-ui/`. Execute `GET /store/products` e observe
`Busca no catálogo solicitada` no terminal. Em `POST /auth/login`, use uma
conta de demonstração com a senha incorreta para ver o HTTP 401 e o aviso
`Login recusado por credenciais inválidas`. Repita com a senha correta para
ver o HTTP 200 e a mensagem `Login realizado`.
