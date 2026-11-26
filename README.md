# Baozi Store API

API para o cadastro de clientes, produtos e pedidos da Baozi Store, uma loja de pão chinês.

Projeto da disciplina Desenvolvimento Web Back End do curso de Análise e Desenvolvimento de Sistemas da UNINTER.

**Autor:** Felipe Robert Oliveira de Souza — RU 5180133.

## Tecnologias

- Java 21.
- Spring Boot 3.5.16, Spring MVC e Bean Validation.
- Spring Data JPA / Hibernate.
- H2 relacional, com persistência em arquivo.
- Maven Wrapper 3.9.16.
- JUnit 5 e MockMvc para testes de integração.
- Postman para testes das requisições HTTP.

## Executar

A execução requer **JDK 21**. O Maven Wrapper baixa o Maven e as dependências na primeira execução. O banco H2 roda com a aplicação.

No PowerShell, dentro da pasta do projeto:

```powershell
.\mvnw.cmd spring-boot:run
```

No Windows, o script `iniciar-api.ps1` também inicia a aplicação:

```powershell
powershell -ExecutionPolicy Bypass -File .\iniciar-api.ps1
```

No Linux/macOS:

```sh
sh ./mvnw spring-boot:run
```

A API atende em `http://127.0.0.1:8080`. Ctrl+C encerra a aplicação. A variável de ambiente `PORT` permite alterar a porta.

Para gerar e executar o JAR:

```powershell
.\mvnw.cmd clean package
java -jar target/baozi-store-api-1.0.0.jar
```

## Estudo de caso

A Baozi Store é uma pequena loja de pão chinês. O cliente **João**, cadastrado em **26/11/2026**, compra **3 unidades de Baozi de porco**, vendido por **R$ 8,50 a unidade** e disponível em estoque. O pedido registra os IDs do cliente e do produto e a quantidade comprada.

Os dados desse exemplo são cadastrados pela coleção Postman.

## Modelo de dados

| Entidade | Campo | Tipo | Regra |
|---|---|---|---|
| Cliente | id | Long | Gerado pelo banco |
| Cliente | nome | String | Obrigatório, até 150 caracteres |
| Cliente | clienteDesde | LocalDate | Obrigatória, sem data futura |
| Produto | id | Long | Gerado pelo banco |
| Produto | nome | String | Obrigatório, até 150 caracteres |
| Produto | preco | BigDecimal | Maior que zero, até 2 casas decimais |
| Produto | estoque | Boolean | Obrigatório; true indica disponibilidade |
| Pedido | id | Long | Gerado pelo banco |
| Pedido | clienteId | Long | Cliente existente |
| Pedido | produtoId | Long | Produto existente e disponível |
| Pedido | quantidade | Integer | Inteiro positivo |

Cada pedido referencia exatamente um cliente e um produto. Cliente e Produto possuem relação 1:N com Pedido. No Java, essas referências são mapeadas com `@ManyToOne` e chaves estrangeiras; no JSON do pedido, são expostas como `clienteId` e `produtoId` por DTOs.

O campo `estoque` indica se o produto está disponível para venda. Um cliente ou produto com pedidos vinculados só pode ser excluído após a exclusão desses pedidos.

## Endpoints

| Método | Caminho | Resultado esperado |
|---|---|---|
| POST | /clientes | 201 Created + Location e cliente criado |
| GET | /clientes | 200 OK + lista |
| GET | /clientes/{id} | 200 OK + cliente |
| DELETE | /clientes/{id} | 204 No Content |
| POST | /produtos | 201 Created + Location e produto criado |
| GET | /produtos | 200 OK + lista |
| GET | /produtos/{id} | 200 OK + produto |
| DELETE | /produtos/{id} | 204 No Content |
| POST | /pedidos | 201 Created + Location e pedido criado |
| GET | /pedidos | 200 OK + lista |
| GET | /pedidos/{id} | 200 OK + pedido |
| DELETE | /pedidos/{id} | 204 No Content |

POST exige `Content-Type: application/json`. DELETE bem-sucedido retorna corpo vazio. GET geral sem registros retorna `[]`.

### Corpos de criação

POST `/clientes`:

```json
{
  "nome": "João",
  "clienteDesde": "2026-11-26"
}
```

POST `/produtos`:

```json
{
  "nome": "Baozi de porco",
  "preco": 8.50,
  "estoque": true
}
```

POST `/pedidos` (substitua os IDs pelos valores retornados nos cadastros):

```json
{
  "clienteId": 1,
  "produtoId": 1,
  "quantidade": 3
}
```

### Respostas de erro

- **400:** campos ausentes ou inválidos, JSON malformado, propriedade desconhecida ou tipo incorreto.
- **404:** registro consultado/excluído inexistente ou cliente/produto do pedido não encontrado.
- **409:** exclusão de cliente/produto com pedidos vinculados ou criação de pedido de produto indisponível.

O JSON de erro informa `timestamp`, `status`, `mensagem`, `caminho` e `campos`. Valores decimais não são aceitos em campos inteiros. IDs são gerados no servidor; um `id` enviado no cadastro não sobrescreve registros existentes.

## Banco

Configuração em `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:h2:file:./data/baozi-store;WRITE_DELAY=0
spring.jpa.hibernate.ddl-auto=update
```

Os dados ficam em `data/baozi-store.mv.db` e permanecem após reiniciar a aplicação. `WRITE_DELAY=0` configura a gravação do log sem atraso. A pasta `data/` não é versionada.

O perfil `test` usa um banco H2 em memória. O console H2 está desativado e o servidor atende apenas em `127.0.0.1`.

## Organização

```text
src/main/java/br/com/baozistore/
  controller/  Endpoints Spring MVC
  model/       Entidades JPA
  repository/  Repositórios Spring Data JPA
  service/     Regras e transações
  dto/         Entrada e saída dos pedidos
  exception/   Tratamento de erros
src/test/      Testes de integração
postman/       Coleção e ambiente importáveis
docs/          Diagramas UML
```

## Testes automatizados

```powershell
.\mvnw.cmd test
```

Os 15 testes cobrem os 12 endpoints e suas validações: relacionamentos entre as entidades, exclusões com pedidos vinculados, produto indisponível, quantidade e preço inválidos, campos obrigatórios, data futura, recurso inexistente e formato do JSON. Também verificam que o cadastro não sobrescreve um registro pelo ID enviado na requisição.

O relatório dos testes fica em `target/surefire-reports/`.

## Postman

1. Inicie a API.
2. Importe `postman/Baozi-Store.postman_collection.json` e, opcionalmente, `postman/Baozi-Local.postman_environment.json`.
3. Execute as requisições numeradas de 01 a 12, em ordem, pelo botão Send ou Collection Runner.
4. Os POSTs salvam os IDs nas variáveis da coleção. Os GETs e DELETEs reutilizam esses valores, sem depender de IDs fixos.
5. Ao final, os DELETEs removem o pedido, o cliente e o produto criados no teste.

A coleção verifica o status HTTP e o conteúdo das respostas. Após cada exclusão, um GET confirma o retorno 404.

## Diagrama de casos de uso

O diagrama mostra o ator Usuário da API e as operações de cadastro, listagem, consulta por ID e exclusão de cada entidade.

- [Diagrama em PNG](docs/casos-de-uso.png)
- [Fonte PlantUML](docs/casos-de-uso.puml)
- [Versão SVG](docs/casos-de-uso.svg)
