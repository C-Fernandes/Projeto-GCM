# Projeto-GCM

API Java da disciplina de Gerenciamento de Configuração e Mudanças. O armazenamento é em memória e os produtos são perdidos ao encerrar a aplicação.

## Requisitos

- JDK 21
- Maven 3.9 ou superior

## Executar

```sh
mvn spring-boot:run
```

A API fica disponível em `http://localhost:8080`.

No cadastro, `tipo` aceita `NORMAL`, `DESTAQUE` ou `IMPORTADO`. Quando omitido, o tipo é `NORMAL`. Um produto `DESTAQUE` começa com 10 pontos de popularidade e ganha um ponto para cada 10 unidades vendidas do produto em cada venda. Um produto `IMPORTADO` tem os mesmos atributos do normal e é o único tipo que recebe o reajuste de preço.

Para cadastrar um produto:

```sh
curl -i -X POST http://localhost:8080/loja/produto -H "Content-Type: application/json" -d '{"codigo":1,"preco":12.50}'
```

O retorno é `201` com `codigo`, `preco` e `estoque` inicial igual a zero. Campos obrigatórios ausentes ou com tipo inválido e preço negativo retornam `400`, sem cadastrar o produto; código já cadastrado retorna `409`.

Para consultar o estoque:

```sh
curl -i http://localhost:8080/loja/produto/1/estoque
```

O retorno é `200` com `codigo` e `estoque`, ou `404` se o produto não existir.

Para dar entrada no estoque:

```sh
curl -i -X PUT http://localhost:8080/loja/produto/1/entrada -H "Content-Type: application/json" -d '{"quantidade":10}'
```

O retorno é `200` com `codigo` e o `estoque` já somado. Quantidade ausente, não inteira ou menor que 1 retorna `400`. Produto inexistente retorna `404`.

Para dar saída no estoque:

```sh
curl -i -X PUT http://localhost:8080/loja/produto/1/saida -H "Content-Type: application/json" -d '{"quantidade":4}'
```

O retorno é `200` com `codigo` e o `estoque` já descontado. Quantidade ausente, não inteira ou menor que 1 retorna `400`. Produto inexistente retorna `404`. Quantidade maior que o estoque retorna `409` com `{"erro": "Estoque insuficiente para o produto <codigo>"}`, pois o estoque não pode ficar negativo. Em qualquer erro, o estoque fica como estava.

Para registrar uma venda:

```sh
curl -i -X POST http://localhost:8080/loja/venda -H "Content-Type: application/json" -d '{"itens":[{"codigo":1,"quantidade":2}]}'
```

O retorno é `201` com o `total` da venda e, para cada item, `codigo`, `quantidade`, `subtotal` (`preco × quantidade`) e o `estoque` depois da saída. Lista de itens ausente ou vazia ou item com campo inválido retorna `400`. Produto inexistente retorna `404`. Estoque insuficiente em algum item retorna `409` com `{"erro": "Estoque insuficiente para o produto <codigo>"}`. A venda é tudo ou nada: se um item der erro, nenhum estoque muda.

Para reajustar o preço dos produtos importados:

```sh
curl -i -X PUT http://localhost:8080/loja/produto/reajuste -H "Content-Type: application/json" -d '{"taxa":10.5}'
```

O retorno é `200` com a lista dos produtos importados já com o novo preço, arredondado para duas casas (200,00 com taxa 10,5 vira 221,00). Os outros tipos não mudam. Taxa ausente, não numérica ou menor que -100 retorna `400`, e nenhum preço muda.

## Front-end (console)

Com a API em execução, em outro terminal:

```sh
java frontend/ConsoleApp.java
```

O menu oferece as cinco operações e mostra o código HTTP e a resposta da API. Para outra URL: `java frontend/ConsoleApp.java http://host:porta`. O console só consome a API REST; as regras ficam na camada de serviço.

## Testar

```sh
mvn verify
```

- `ProdutoServiceTest`: testes unitários da camada de serviço, chamando as cinco operações direto, sem a API.
- `ProdutoControllerTest` e `VendaControllerTest`: testes da API REST, cobrindo sucesso, códigos `200`, `201`, `400`, `404` e `409`, estoque após cada operação e atomicidade da venda.
- `ProdutoImportadoServiceTest` e `ReajusteControllerTest`: cadastro do produto importado e reajuste de preço, no serviço e na API.

## Documentação da API

Com a aplicação em execução, acesse http://localhost:8080/swagger-ui.html para consultar e testar os endpoints. A descrição OpenAPI em JSON está em http://localhost:8080/v3/api-docs. Erros retornam um objeto com `status` e `mensagem`.

## Integração contínua

Os workflows ficam em `.github/workflows/`:

- `build-feature.yml` (Build de feature): a cada push em `feature/**`, resolve as dependências e compila, sem executar os testes.
- `validacao-pull-request.yml` (Validação de pull request): a cada abertura ou atualização de pull request para `develop`, compila e executa os testes sobre o resultado do merge com a `develop`.
- `tag-integracao.yml` (Marcação da configuração integrada): quando um pull request de uma branch `feature/` é aceito na `develop`, cria ou atualiza a tag `build-<nome da branch sem feature/>` no commit do merge.

### Proteção da branch develop

A `develop` tem uma regra de proteção de branch (Settings > Branches) com:

- Check obrigatório: `Validar pull request`, o job do workflow de validação, vindo do GitHub Actions. O merge fica bloqueado enquanto esse check estiver pendente ou com falha.
- Branch atualizada antes do merge: o pull request precisa estar em dia com a `develop`, para que o check valide exatamente o que será integrado.
- Regras aplicadas também a administradores, sem push forçado e sem exclusão da branch.

### Demonstração

A sequência exigida na Tarefa 02 foi executada na branch `feature/21-demonstracao-workflows`: push com build bem-sucedido, pull request com um teste quebrado (validação falha e merge bloqueado), novo push com a correção (validação passa) e merge com criação da tag `build-21-demonstracao-workflows`. Os links das execuções estão na issue #21.
