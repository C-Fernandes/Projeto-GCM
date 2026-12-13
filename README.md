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

O campo opcional `estoque` define o estoque inicial (ex.: `{"codigo": 123, "preco": 59.90, "tipo": "NORMAL", "estoque": 20}`); quando omitido, o estoque inicial é zero. O retorno é `201` com `codigo`, `preco`, `tipo` e `estoque`. Campos obrigatórios ausentes ou com tipo inválido, preço negativo e estoque inicial negativo retornam `400`, sem cadastrar o produto; código já cadastrado retorna `409`.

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
- `validacao-release-candidate.yml` (Validação de release candidate): a cada push de tag `rc-X.Y.Z` em um commit de `release/**`, compila, executa os testes e publica o relatório do Checkstyle como artefato `quality-<tag>.txt`.

### Proteção da branch develop

A `develop` tem uma regra de proteção de branch (Settings > Branches) com:

- Check obrigatório: `Validar pull request`, o job do workflow de validação, vindo do GitHub Actions. O merge fica bloqueado enquanto esse check estiver pendente ou com falha.
- Branch atualizada antes do merge: o pull request precisa estar em dia com a `develop`, para que o check valide exatamente o que será integrado.
- Regras aplicadas também a administradores, sem push forçado e sem exclusão da branch.

### Demonstração

A sequência exigida na Tarefa 02 foi executada na branch `feature/21-demonstracao-workflows`: push com build bem-sucedido, pull request com um teste quebrado (validação falha e merge bloqueado), novo push com a correção (validação passa) e merge com criação da tag `build-21-demonstracao-workflows`. Os links das execuções estão na issue #21.

## Entrega da Tarefa 03

A versão 1.0 foi estabilizada na `release/1.0` enquanto as funcionalidades da versão 1.1 entravam na `develop`. Cada correção saiu da `release/1.0`, voltou para ela por pull request, ganhou uma tag `rc-1.0.x` e depois foi integrada à `develop`.

### Release candidates

Cada tag disparou o workflow de validação de release candidate, que publicou o relatório do Checkstyle como artefato. Para baixar o artefato é preciso estar logado no GitHub.

| Tag | Execução do workflow | Artefato |
|---|---|---|
| `rc-1.0.0` | [execução](https://github.com/C-Fernandes/Projeto-GCM/actions/runs/47560507514) | [quality-rc-1.0.0.txt](https://github.com/C-Fernandes/Projeto-GCM/actions/runs/47560507514/artifacts/15949164106) |
| `rc-1.0.1` | [execução](https://github.com/C-Fernandes/Projeto-GCM/actions/runs/47649172037) | [quality-rc-1.0.1.txt](https://github.com/C-Fernandes/Projeto-GCM/actions/runs/47649172037/artifacts/15987028286) |
| `rc-1.0.2` | [execução](https://github.com/C-Fernandes/Projeto-GCM/actions/runs/47715012589) | [quality-rc-1.0.2.txt](https://github.com/C-Fernandes/Projeto-GCM/actions/runs/47715012589/artifacts/16014797766) |

### Pull requests

Funcionalidades da versão 1.1, integradas à `develop`:

- Produto Destaque: [#36](https://github.com/C-Fernandes/Projeto-GCM/pull/36)
- Produto Importado: [#39](https://github.com/C-Fernandes/Projeto-GCM/pull/39)

Correções da versão 1.0, feitas na `release/1.0` e depois integradas à `develop`:

- Bug 1, estoque insuficiente: [#37](https://github.com/C-Fernandes/Projeto-GCM/pull/37) (correção) e [#38](https://github.com/C-Fernandes/Projeto-GCM/pull/38) (integração)
- Bug 2, valores inválidos: [#40](https://github.com/C-Fernandes/Projeto-GCM/pull/40) (correção) e [#41](https://github.com/C-Fernandes/Projeto-GCM/pull/41) (integração)

O workflow de validação de release candidate entrou pelo [#35](https://github.com/C-Fernandes/Projeto-GCM/pull/35).

### Histórico

![Histórico da Tarefa 03, com as bifurcações e junções entre develop, release/1.0, feature e bugfix](docs/tarefa-03-historico.png)

A imagem mostra as frentes em ordem cronológica, do mais recente para o mais antigo. Ela veio da saída deste comando, com os nomes das branches sem o prefixo `origin/`:

```sh
git log --graph --date-order --boundary --format='%h %ad%d %s' --date=format:'%d/%m %H:%M' origin/develop origin/release/1.0 ^build-21-demonstracao-workflows
```
