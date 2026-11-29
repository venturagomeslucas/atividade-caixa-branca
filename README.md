# Atividade de Caixa Branca: EstoqueArquivo (Cenário 2)

**Aluno:** Lucas Gomes Ventura
**Disciplina:** UX/UI e Testes de Software / **Professor:** Daniel Ohata / **RA:** 252280
**Modalidade:** individual

---

## 1. Introdução e identificação do cenário

O cenário atribuído foi o **Cenário 2: estoque por arquivo CSV**. O código-base é a classe `EstoqueArquivo`, que controla um estoque simples com dois arquivos:

- `estoque.csv`: linhas no formato `codigo;quantidade`, lido por `consultarQuantidade(...)`.
- `movimentacoes.txt`: saídas acrescentadas por `registrarSaida(...)`, no formato `codigo;quantidade`.

Os dois métodos principais, que recebem grafo de fluxo de controle, são `consultarQuantidade(String codigo)` e `registrarSaida(String codigo, int quantidade)`. O segundo chama o primeiro para obter o saldo, e essa interação é descrita na seção 4 e testada na seção 7.

Estrutura do repositório:

```
atividade-caixa-branca/
├── original/        código-base sem alterações
├── revisado/        código revisado
├── testes/          TestesOriginal.java e TestesRevisado.java
├── diagramas/       imagens e arquivo-fonte (.drawio) dos grafos
├── evidencias/      resultado_original.txt, resultado_revisado.txt e capturas
├── PLANO_DE_TESTE.xlsx
└── README.md
```

## 2. Instruções de execução

Requisitos: JDK instalado (desenvolvido e testado com JDK 25). Os comandos abaixo partem da **raiz do repositório**.

**Versão revisada e seus testes**

```
javac -d out_revisado revisado/EstoqueArquivo.java testes/TestesRevisado.java
cd testes
java -cp ../out_revisado TestesRevisado
```

**Versão original e seus testes**

```
javac -d out_original original/EstoqueArquivo.java testes/TestesOriginal.java
cd testes
java -cp ../out_original TestesOriginal
```

Observações:

- As duas classes se chamam `EstoqueArquivo`, por isso cada versão é compilada em uma pasta de saída própria (`out_original` e `out_revisado`, ignoradas no `.gitignore`).
- Os testes devem ser executados de dentro de `testes/`, porque gravam o relatório em `../evidencias/` (`resultado_original.txt` e `resultado_revisado.txt`).
- Cada caso de teste roda em uma pasta temporária própria, criada e apagada pelo programa.

## 3. Análise estática (Etapa 1)

A análise completa está na planilha **PLANO_DE_TESTE.xlsx**, aba **CAIXA BRANCA (ESTÁTICO)**, com 10 ocorrências registradas (ID, item verificado, status, artefato com erro, descrição, categoria, severidade, justificativa da severidade, risco/consequência e correção). Revisor: Lucas Gomes Ventura, em 29/11/2026. Todos os 10 itens verificados ficaram com status **NÃO** (o código original não atende ao critério).

Distribuição por severidade: **2 críticas** (IDs 1 e 3), **4 altas** (IDs 2, 4, 5 e 6), **3 médias** (IDs 7, 8 e 9) e **1 baixa** (ID 10). A justificativa de cada severidade está na coluna correspondente da planilha.

### Ocorrências

| ID | Local | Ocorrência | Categoria | Severidade |
|---|---|---|---|---|
| 1 | `consultarQuantidade`, L22-24 | O `catch (IOException)` está vazio (comentário "Erro de leitura ignorado"); o método segue e devolve 0 | Tratamento de exceções | Crítica |
| 2 | `consultarQuantidade`, L13 | O `BufferedReader` não é fechado, nem após o `break` (L19) nem em caso de exceção | Recursos externos | Alta |
| 3 | `registrarSaida`, L32-33 | O `FileWriter` recebe `write(...)`, mas nunca é descarregado nem fechado | Recursos externos / falha lógica | Crítica |
| 4 | `registrarSaida`, L36-38 | O `catch (IOException)` está vazio (comentário "Falha ignorada") e o fluxo cai no `return false` (L40) | Tratamento de exceções | Alta |
| 5 | `registrarSaida`, L30 | A condição `quantidade <= disponivel` não impede `quantidade <= 0` | Validação de entrada / condições de borda | Alta |
| 6 | `registrarSaida`, L28-40 | O método só acrescenta uma linha em `movimentacoes.txt`; o `estoque.csv` não é atualizado e as saídas não são descontadas do saldo | Falha lógica | Alta |
| 7 | `consultarQuantidade`, L16-18 | `Integer.parseInt(colunas[1])` é chamado sem verificar se a coluna existe nem se o conteúdo é um número | Validação de entrada | Média |
| 8 | `consultarQuantidade`, L17 e L25 | Quando o código não é encontrado, o método devolve 0, o mesmo valor de um item com saldo zero | Retorno / contrato do método | Média |
| 9 | `consultarQuantidade` (L13) e `registrarSaida` (L32) | Os nomes `estoque.csv` e `movimentacoes.txt` estão fixos dentro dos métodos | Organização / testabilidade | Média |
| 10 | Classe `EstoqueArquivo` e seus métodos | Só há comentário de classe; os métodos não têm documentação e acumulam várias responsabilidades | Documentação e responsabilidades | Baixa |

### Risco, correção recomendada e evidência nos testes

| ID | Risco / consequência | Correção recomendada | Evidência |
|---|---|---|---|
| 1 | Sem `estoque.csv` (ou com falha de leitura), `consultarQuantidade("A001")` devolve 0 sem alerta, e `registrarSaida("X", 0)` passa a retornar `true` | Propagar a `IOException` ou registrar log e sinalizar o erro ao chamador, em vez de devolver 0 como valor válido | CQ-CT04, RS-CT08 |
| 2 | Muitas consultas seguidas podem esgotar os descritores de arquivo, e o `estoque.csv` pode ficar bloqueado para escrita ou exclusão | Abrir o leitor com `try-with-resources` | Sem teste automatizado (verificado na leitura do código) |
| 3 | `registrarSaida("A001", 3)` retorna `true`, mas o `movimentacoes.txt` pode ficar vazio, perdendo o registro da saída | `try-with-resources` (fecha e descarrega) ou `Files.writeString(..., APPEND)` | RS-CT02, RS-CT03 |
| 4 | Arquivo sem permissão ou disco cheio impede o registro, e o usuário entende que faltou estoque | Propagar a exceção ou usar um retorno que diferencie erro de gravação de estoque insuficiente | RS-CT04 |
| 5 | `registrarSaida("A001", -5)` retorna `true` | Rejeitar `quantidade <= 0` (`IllegalArgumentException`) antes de consultar o saldo | RS-CT05, RS-CT06 |
| 6 | `registrarSaida("A001", 10)` chamado duas vezes devolve `true` nas duas, registrando 20 unidades de um saldo de 10 | Descontar do saldo as saídas já feitas ou atualizar o estoque; se não for corrigido, documentar como limitação | RS-CT07 |
| 7 | A linha `C003;abc` gera `NumberFormatException`; a linha `D004` (sem `;`) gera `ArrayIndexOutOfBoundsException` | Verificar `colunas.length` e tratar o `parseInt`, devolvendo erro com mensagem descritiva | CQ-CT06, CQ-CT07 |
| 8 | `registrarSaida("X", 0)` com código inexistente retorna `true` | Usar `OptionalInt` (ou exceção) quando o código não for encontrado | RS-CT08, CQ-CT02 |
| 9 | Os testes dependem do diretório de execução e de arquivos reais | Receber os caminhos (`Path`) pelo construtor | CQ-CT05 (não executável no original) |
| 10 | Código difícil de entender, testar, evoluir e manter | Documentar os métodos (JavaDoc) e separar responsabilidades em outros métodos | Sem teste (revisão do código) |

## 4. Grafos de fluxo de controle (Etapa 2)

Os grafos foram construídos sobre o **código original**, antes das correções. Fonte editável: `diagramas/` (arquivo `.drawio`).

### Convenções adotadas

- Um nó representa um bloco sequencial ou uma decisão; as linhas de cada nó estão na legenda.
- Entram como decisão: o `while`, o `if` e as arestas de exceção. O término do laço (fim do arquivo) é uma aresta própria.
- `break` e `return` entram na topologia (arestas até o nó de saída).
- **Exceções modeladas:** somente `IOException`, que é a única capturada pelo código. Ela sai do nó do `try` (abertura, leitura ou gravação) para o nó do `catch`.
- **Exceções não modeladas:** `NumberFormatException` e `ArrayIndexOutOfBoundsException` (linha 18). Como o `catch` só trata `IOException`, elas não desviam para o `catch`: saem do método sem passar por nenhum nó do grafo. Esse comportamento é um defeito do original e é demonstrado pelos testes CQ-CT06 e CQ-CT07.
- Em `registrarSaida`, a chamada a `consultarQuantidade` é representada por um único nó (1). A interação entre os métodos está descrita abaixo.

### Grafo 1: `consultarQuantidade`

![Grafo de consultarQuantidade](diagramas/grafo1_consultarQuantidade_drawio.png)

| Nó | Conteúdo |
|---|---|
| 1 | `quantidade = 0` (L11) |
| 2 | abre o leitor (L13-14) |
| 3 | `while ... readLine() != null` (L15) |
| 4 | `split` (L16) |
| 5 | `if (colunas[0].equals(codigo))` (L17) |
| 6 | `parseInt` + `break` (L18-19) |
| 7 | `catch (IOException)` (L22-24) |
| 8 | `return quantidade` (L25) |

### Grafo 2: `registrarSaida`

![Grafo de registrarSaida](diagramas/grafo2_registrarSaida_drawio.png)

| Nó | Conteúdo |
|---|---|
| 1 | `disponivel = consultarQuantidade(codigo)` (L29) |
| 2 | `if (quantidade <= disponivel)` (L30) |
| 3 | abre o `FileWriter` e grava (L32-33) |
| 4 | `ultimaMovimentacao = codigo; return true` (L34-35) |
| 5 | `catch (IOException)` (L36-38) |
| 6 | `return false` (L40) |
| 7 | nó de saída (reúne os dois `return`) |

### Interação entre os dois métodos

`registrarSaida` depende do resultado de `consultarQuantidade`. No original, uma falha de leitura em `consultarQuantidade` (caminhos C4 e C5) é engolida e devolve `0`; com isso `registrarSaida` toma a decisão do nó 2 com um saldo falso. Esse efeito é exercitado pelo teste de integração RS-CT08.

## 5. Cálculo de V(G)

Fórmula: **V(G) = E − N + 2P**, com P = 1 (um componente conexo por método).

### `consultarQuantidade`

Arestas (E = 11): 1→2, 2→3, 2→7, 3→4, 3→7, 3→8, 4→5, 5→3, 5→6, 6→8, 7→8.

- N = 8, E = 11, P = 1, **V(G) = 11 − 8 + 2 = 5**
- Verificação por decisões: nó 2 (exceção na abertura) = 1; nó 3 (`while` e exceção na leitura, três saídas) = 2; nó 5 (`if`) = 1. Total de 4 decisões, logo 4 + 1 = 5.
- Verificação por regiões: 5 regiões (laço 3-4-5, trecho 3→4→5→6→8, triângulo 2-3-7, triângulo 3-7-8 e a região externa).

### `registrarSaida`

Arestas (E = 8): 1→2, 2→3, 2→6, 3→4, 3→5, 4→7, 5→6, 6→7.

- N = 7, E = 8, P = 1, **V(G) = 8 − 7 + 2 = 3**
- Verificação por decisões: nó 2 (`if`) = 1; nó 3 (exceção na gravação) = 1. Total de 2 decisões, logo 2 + 1 = 3.
- Verificação por regiões: 3 regiões.

Convenção: cada aresta de exceção conta como uma decisão. O código não tem `switch`.

## 6. Caminhos básicos independentes

### `consultarQuantidade` (5 caminhos)

| ID | Nós percorridos | Condição de execução |
|---|---|---|
| C1 | 1-2-3-8 | Arquivo vazio: `readLine()` devolve `null` na
