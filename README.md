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
| C1 | 1-2-3-8 | Arquivo vazio: `readLine()` devolve `null` na primeira vez (0 iterações) |
| C2 | 1-2-3-4-5-3-8 | Há linhas, mas nenhuma tem o código procurado; o laço termina no fim do arquivo |
| C3 | 1-2-3-4-5-6-8 | Código encontrado: `parseInt` e saída por `break` |
| C4 | 1-2-7-8 | `IOException` ao abrir o arquivo (por exemplo, `estoque.csv` ausente) |
| C5 | 1-2-3-7-8 | `IOException` durante a leitura (`readLine`) |

Os cinco caminhos são linearmente independentes: cada um contém uma aresta que os demais não têm (6→8 em C3, 2→7 em C4, 3→7 em C5), e C1 e C2 se distinguem pelo ciclo 3-4-5-3. Em laços não se enumeram todas as quantidades de iterações; a variação de iterações é exercitada no teste de ciclo (bloco E dos testes).

### `registrarSaida` (3 caminhos)

| ID | Nós percorridos | Condição de execução |
|---|---|---|
| R1 | 1-2-6-7 | `quantidade > disponivel`: devolve `false` |
| R2 | 1-2-3-4-7 | `quantidade <= disponivel` e gravação concluída: devolve `true` |
| R3 | 1-2-3-5-6-7 | `quantidade <= disponivel`, mas a gravação lança `IOException`: devolve `false` |

## 7. Matriz de casos de teste e resultados

Evidências reproduzíveis: os dois programas de teste geram `evidencias/resultado_original.txt` (**RO**, 18 casos executados) e `evidencias/resultado_revisado.txt` (**RR**, 24 casos executados), com os comandos da seção 2. Cada linha da matriz corresponde ao bloco de mesmo ID nesses arquivos, que registram entrada, esperado, observado e situação. As capturas de tela estão em `evidencias/` (`print1.png` a `print4.png` para o original e `print1revisado.png` a `print4revisado.png` para o revisado) e aparecem logo abaixo da matriz.

Fixtures: **F0** = `estoque.csv` vazio; **F1** = `A001;10`, `B002;5`, `C003;7`; **F2** = `C003;abc`, `D004`. Nas colunas de resultado, `ultima` significa `ultimaMovimentacao`.

| ID | Método | Caminho | Entrada | Pré-condição | Esperado | Observado no original | Observado no revisado | Situação (orig. / rev.) | Evidência |
|---|---|---|---|---|---|---|---|---|---|
| CQ-CT01 | consultarQuantidade | C1 | `"A001"` | `estoque.csv` existe e está vazio (F0) | Não encontrado | `0` | `OptionalInt.empty` | PASSOU / PASSOU | RO, print1; RR, print1revisado |
| CQ-CT02 | consultarQuantidade | C2 | `"Z999"` | F1 | Não encontrado | `0` | `OptionalInt.empty` | PASSOU / PASSOU | RO, print1; RR, print1revisado |
| CQ-CT03 | consultarQuantidade | C3 | `"B002"` | F1 | Quantidade 5 | `5` | `OptionalInt[5]` | PASSOU / PASSOU | RO, print1 e print2; RR, print1revisado |
| CQ-CT04 | consultarQuantidade | C4 | `"A001"` | `estoque.csv` não existe | Exceção (erro sinalizado) | `0` | `NoSuchFileException` | FALHOU / PASSOU | RO, print1; RR, print1revisado |
| CQ-CT05 | consultarQuantidade | C5 | `"A001"` | F1; leitura simulada com `Reader` falso que lança `IOException` | `IOException` | Não executável (arquivo fixo no método) | `IOException` | não executável / PASSOU | RO, print2; RR, print1revisado |
| CQ-CT06 | consultarQuantidade | C3 | `"C003"` | F2 (linha `C003;abc`) | Erro tratado | `NumberFormatException` | `IOException` | FALHOU / PASSOU | RO, print2; RR, print1revisado e print2revisado |
| CQ-CT07 | consultarQuantidade | C3 | `"D004"` | F2 (linha `D004`, sem `;`) | Erro tratado | `ArrayIndexOutOfBoundsException` | `IOException` | FALHOU / PASSOU | RO, print2; RR, print2revisado |
| CQ-CT08 | consultarQuantidade | entrada inválida | `null` | F1 | `IllegalArgumentException` | `0` | `IllegalArgumentException` | FALHOU / PASSOU | RO, print2; RR, print2revisado |
| RS-CT01 | registrarSaida | R1 | `("A001", 11)` | F1; sem saídas anteriores | `false`; nada gravado; `ultima` vazia | `false`; gravado vazio; `ultima=[]` | `false`; gravado vazio; `ultima=[]` | PASSOU / PASSOU | RO, print2; RR, print2revisado |
| RS-CT02 | registrarSaida | R2 | `("A001", 3)` | F1; sem saídas anteriores | `true`; grava `A001;3`; `ultima=A001` | `true`; gravado vazio; `ultima=[A001]` | `true`; gravado `A001;3`; `ultima=[A001]` | FALHOU / PASSOU | RO, print2; RR, print2revisado |
| RS-CT03 | registrarSaida | R2 (limite) | `("A001", 10)` | F1; sem saídas anteriores | `true`; grava `A001;10`; `ultima=A001` | `true`; gravado vazio; `ultima=[A001]` | `true`; gravado `A001;10`; `ultima=[A001]` | FALHOU / PASSOU | RO, print3; RR, print2revisado |
| RS-CT04 | registrarSaida | R3 | `("A001", 3)` | F1; original: `movimentacoes.txt` somente leitura; revisado: `gravarLinha` substituído por versão que lança `IOException` | Exceção; `ultima` inalterada | `false` | `IOException`; `ultima=[]` | FALHOU / PASSOU | RO, print1; RR, print1revisado |
| RS-CT05 | registrarSaida | R2 (borda) | `("A001", -5)` | F1 | Rejeitar (`false` ou exceção, nunca `true`); nada gravado | `true`; `ultima=[A001]` | `IllegalArgumentException`; nada gravado; `ultima=[]` | FALHOU / PASSOU | RO, print3; RR, print2revisado |
| RS-CT06 | registrarSaida | R2 (borda) | `("A001", 0)` | F1 | Rejeitar (`false` ou exceção, nunca `true`); nada gravado | `true`; `ultima=[A001]` | `IllegalArgumentException`; nada gravado; `ultima=[]` | FALHOU / PASSOU | RO, print3; RR, print2revisado |
| RS-CT07 | registrarSaida | R2 (saldo) | `("A001", 10)` duas vezes seguidas | F1; mesma instância, sem saídas anteriores | 1ª `true` e 2ª `false` | 1ª `true` e 2ª `true` | 1ª `true` e 2ª `false` | FALHOU / PASSOU | RO, print3; RR, print2revisado |
| RS-CT08 | integração | C4 + R2 | `("X", 0)` | `estoque.csv` não existe | Rejeitar; nada gravado | `true`; `ultima=[X]` | `IllegalArgumentException` (quantidade 0, ver nota); nada gravado | FALHOU / PASSOU | RO, print1; RR, print1revisado |
| CL-CT02 | consultarQuantidade | ciclo: 1 iteração (C3) | `"A001"` | F1 | Quantidade 10 | `10` | `OptionalInt[10]` | PASSOU / PASSOU | RO, print3; RR, print3revisado |
| CL-CT04 | consultarQuantidade | ciclo: 3 iterações (C3) | `"C003"` | F1 | Quantidade 7 | `7` | `OptionalInt[7]` | PASSOU / PASSOU | RO, print3; RR, print3revisado |
| CL-CT06 | consultarQuantidade | ciclo: 1 iteração sem achar (C2) | `"Z999"` | `estoque.csv` com uma linha (`A001;10`) | Não encontrado | `0` | `OptionalInt.empty` | PASSOU / PASSOU | RO, print4; RR, print3revisado |
| V-CT01 | validarCodigo | condição: nulo | `null` | F1 | `IllegalArgumentException` | não se aplica (caso novo; no original o nulo é CQ-CT08) | `IllegalArgumentException` | não se aplica / PASSOU | RR, print3revisado |
| V-CT02 | validarCodigo | condição: vazio | `""` | F1 | `IllegalArgumentException` | não se aplica (caso novo) | `IllegalArgumentException` | não se aplica / PASSOU | RR, print3revisado |
| V-CT03 | validarCodigo | condição: contém `;` | `"A;1"` | F1 | `IllegalArgumentException` | não se aplica (caso novo) | `IllegalArgumentException` | não se aplica / PASSOU | RR, print3revisado |
| V-CT04 | validarCodigo | condição: quebra de linha | `"A\n1"` | F1 | `IllegalArgumentException` | não se aplica (caso novo) | `IllegalArgumentException` | não se aplica / PASSOU | RR, print3revisado |
| V-CT05 | validarCodigo | nenhuma condição verdadeira | `"A001"` | F1 | Quantidade 10 | não se aplica (caso novo) | `OptionalInt[10]` | não se aplica / PASSOU | RR, print3revisado e print4revisado |

Observações sobre a matriz:

- CL-CT01, CL-CT03 e CL-CT05 do roteiro de teste de ciclo são os mesmos casos CQ-CT01, CQ-CT03 e CQ-CT02, por isso não aparecem repetidos.
- RS-CT08 no revisado é rejeitado pela validação da quantidade (`0`), antes de o `estoque.csv` ausente ser lido. Ele prova que a entrada inválida é barrada, e a falha de leitura em si é coberta por CQ-CT04.

**Resumo:** original com 7 casos aprovados e 11 reprovados, de 18 executados (CQ-CT05 não executável). Revisado com **24 de 24** aprovados. Os casos reprovados no original são a evidência dos defeitos listados na seção 3.

**Sobre RS-CT02 e RS-CT03:** nesses casos o original retornou `true` e atualizou `ultimaMovimentacao`, mas o arquivo `movimentacoes.txt` ficou vazio (0 bytes). A causa é o `FileWriter` criado em `registrarSaida` (L32-33), que recebe `write(...)` mas nunca é descarregado (`flush`) nem fechado (`close`): o texto fica no buffer e não chega ao disco. Assim, o método informa sucesso sem ter gravado a saída, o que confirma a ocorrência 3 da análise estática (severidade crítica). A falha está no código original, não no teste. Na versão revisada, a gravação usa `Files.writeString(..., CREATE, APPEND)`, que abre, grava e fecha o arquivo, e os mesmos casos passam.

### Evidências de execução

Capturas do relatório gerado pelos programas de teste, a partir dos comandos da seção 2. O texto completo de cada execução está em `evidencias/resultado_original.txt` e `evidencias/resultado_revisado.txt`.

#### Versão original

Captura 1: blocos A, B e C. CQ-CT04 (retorno 0 sem `estoque.csv`), RS-CT08 e RS-CT04 falham; CQ-CT01 e CQ-CT02 passam.

![Original, captura 1](evidencias/print1.png)

Captura 2: CQ-CT03 passa; CQ-CT05 não é executável no original; CQ-CT06 (`NumberFormatException`), CQ-CT07 (`ArrayIndexOutOfBoundsException`) e CQ-CT08 (código nulo devolve 0) falham; RS-CT01 passa; RS-CT02 retorna `true` com `gravado=[]`.

![Original, captura 2](evidencias/print2.png)

Captura 3: RS-CT03, RS-CT05, RS-CT06 e RS-CT07 falham (arquivo vazio, quantidades inválidas aceitas e saldo que não baixa); CL-CT02 e CL-CT04 passam.

![Original, captura 3](evidencias/print3.png)

Captura 4: CL-CT06 e o resumo final: **7 passaram, 11 falharam, de 18 casos executados**.

![Original, captura 4](evidencias/print4.png)

#### Versão revisada

Captura 1: blocos A, B e C. CQ-CT04 lança `NoSuchFileException`; RS-CT08 é rejeitado; as falhas simuladas CQ-CT05 e RS-CT04 lançam `IOException`; CQ-CT01 a CQ-CT03 passam.

![Revisado, captura 1](evidencias/print1revisado.png)

Captura 2: CQ-CT06 a CQ-CT08 e RS-CT01 a RS-CT07 passam; RS-CT02 e RS-CT03 gravam `A001;3` e `A001;10`; as quantidades negativa e zero são rejeitadas; a saída repetida (RS-CT07) devolve `true` e depois `false`.

![Revisado, captura 2](evidencias/print2revisado.png)

Captura 3: teste de ciclo (CL-CT02, CL-CT04 e CL-CT06) e teste de condições da validação do código (V-CT01 a V-CT05).

![Revisado, captura 3](evidencias/print3revisado.png)

Captura 4: final da execução e resumo: **24 passaram, 0 falharam, de 24 casos executados**.

![Revisado, captura 4](evidencias/print4revisado.png)

### Caminhos difíceis de induzir e test doubles

- **C5** (`IOException` no meio da leitura) e **R3** (`IOException` ao gravar) dependem de falhas de disco que não se provocam de forma confiável com arquivos reais.
- No **original**, C5 não pôde ser testado, porque o arquivo está fixo dentro do método, e R3 só foi simulado com `movimentacoes.txt` somente leitura.
- No **revisado**, a leitura e a gravação foram isoladas nos métodos `abrirLeitor()` e `gravarLinha(...)`, que os testes sobrescrevem (classes anônimas). Um `Reader` falso lança `IOException` em `read` (C5) e uma gravação falsa lança `IOException` (R3). Esses são os test doubles usados.

## 8. Correções implementadas e comparação antes/depois

| Aspecto | Original | Revisado | Teste que comprova |
|---|---|---|---|
| Recursos | `BufferedReader` e `FileWriter` nunca fechados | `try-with-resources` na leitura; gravação por `Files.writeString` (abre, grava e fecha) | RS-CT02, RS-CT03 |
| Tratamento de erros | `catch` vazios que escondem falhas | Nenhuma exceção engolida; `IOException` propaga para quem chama | CQ-CT04, CQ-CT05, RS-CT04 |
| Entrada inválida | Sem validação | `validarCodigo` (nulo, vazio, `;`, quebra de linha) e quantidade maior que zero | CQ-CT08, V-CT01 a V-CT05, RS-CT05, RS-CT06 |
| Linhas malformadas | `NumberFormatException` e `ArrayIndexOutOfBounds` sem tratamento | `split(";", -1)`, checagem do número de colunas e `IOException` com mensagem clara | CQ-CT06, CQ-CT07 |
| Retorno | `int` (0 para tudo) | `OptionalInt` (vazio = código não encontrado; erro = exceção) | CQ-CT01, CQ-CT04 |
| Saldo | Só a quantidade do CSV | Quantidade cadastrada menos o total de saídas já registradas (`totalSaidas`) | RS-CT07 |
| Estado | `ultimaMovimentacao` mudava antes de confirmar a gravação | Só muda depois de a gravação concluir | RS-CT04 |
| Testabilidade | Caminhos de arquivo fixos | Construtor com caminhos e métodos `abrirLeitor`/`gravarLinha` substituíveis | CQ-CT05, RS-CT04 |
| Legibilidade | Sem documentação | JavaDoc, nomes e comentários explicando as decisões | (revisão do código) |
| Concorrência | Não considerada | `registrarSaida` é `synchronized` (por instância) | (não testado) |

### Complexidade ciclomática

O V(G) dos métodos revisados foi calculado com as mesmas convenções da seção 5: V(G) = E − N + 2P, com P = 1; cada `if`, laço e `catch` declarado conta como uma decisão; o `||` de uma condição composta conta uma vez; e uma exceção sem `catch` no método propaga para quem chamou, sem entrar como aresta. Os grafos da versão revisada não foram desenhados; abaixo estão os nós e as arestas usados na contagem, conferida também pelo número de decisões.

**`consultarQuantidade` revisado.** Nós: 1 `validarCodigo`; 2 abertura do leitor (`try-with-resources`); 3 `while`; 4 `split`; 5 `if` do código; 6 `if (colunas.length < 2)`; 7 `throw IOException`; 8 `parseInt` e `return`; 9 `catch (NumberFormatException)`; 10 `return OptionalInt.empty()`; 11 saída. Arestas (E = 14): 1→2, 2→3, 3→4, 3→10, 4→5, 5→3, 5→6, 6→7, 6→8, 7→11, 8→11, 8→9, 9→11, 10→11. Com N = 11, **V(G) = 14 − 11 + 2 = 5**. Conferência: `while`, `if` do código, `if` das colunas e `catch` do `NumberFormatException` somam 4 decisões, e 4 + 1 = 5.

**`registrarSaida` revisado.** Nós: 1 `validarCodigo`; 2 `if (quantidade <= 0)`; 3 `throw IllegalArgumentException`; 4 cálculo do saldo (`consultarQuantidade` e `totalSaidas`); 5 `if (quantidade > disponivel)`; 6 `return false`; 7 `gravarLinha`, atualização de `ultimaMovimentacao` e `return true`; 8 saída. Arestas (E = 9): 1→2, 2→3, 2→4, 3→8, 4→5, 5→6, 5→7, 6→8, 7→8. Com N = 8, **V(G) = 9 − 8 + 2 = 3**. Conferência: 2 decisões, e 2 + 1 = 3.

| Método | Original | Revisado |
|---|---|---|
| `consultarQuantidade` | 5 | 5 |
| `registrarSaida` | 3 | 3 |
| `validarCodigo` | não existia | 2 (5 se cada operando do `||` for contado) |
| `totalSaidas` | não existia | 7 |
| `abrirLeitor` e `gravarLinha` | não existiam | 1 cada |

Os dois métodos principais mantiveram o V(G) (5 e 3). A melhoria não veio de simplificar o fluxo de controle, e sim de tratar erros antes escondidos, validar as entradas e fechar os recursos. Em `registrarSaida`, o `catch` vazio removido (ocorrência 4) deixou de ser uma decisão e a nova validação `quantidade <= 0` ocupou o lugar, por isso o valor continuou 3. A soma do V(G) dos métodos com lógica de decisão passou de 8 para 17 (5 + 3 + 2 + 7), porque as validações e o cálculo do saldo passaram a existir; eles ficaram em métodos auxiliares, o que reduz o acúmulo de responsabilidades apontado na ocorrência 10.

## 9. Limitações

- Os testes são um programa próprio (`TestesOriginal` e `TestesRevisado`), sem JUnit; a repetibilidade vem da execução com os comandos da seção 2.
- CQ-CT05 não pôde ser executado no original, sem alterar o código.
- `NumberFormatException` e `ArrayIndexOutOfBoundsException` não foram modeladas nos grafos (seção 4).
- `synchronized` protege só chamadas na mesma instância; dois processos ou instâncias gravando no mesmo arquivo continuam sem proteção.
- `totalSaidas` lê o arquivo de movimentações inteiro a cada saída, o que não escala para arquivos grandes.
- Os grafos da versão revisada não foram desenhados; o V(G) dela foi calculado pela contagem de nós e arestas (seção 8).
- Os testes foram executados em Windows, com JDK 25; outros sistemas e versões do JDK não foram testados.

## 10. Conclusão e referências

Durante a análise do código original foram encontradas 10 ocorrências (2 críticas, 4 altas, 3 médias e 1 baixa). As mais graves foram o `catch` vazio de `consultarQuantidade`, que transformava uma falha de leitura em um saldo 0 falsamente válido, e o `FileWriter` de `registrarSaida`, que nunca é descarregado nem fechado, de forma que o método informava sucesso sem ter gravado de fato a saída. Os dois problemas se somam: sem o `estoque.csv`, o original ainda registra a saída e responde `true` (RS-CT08).

Os testes confirmaram os defeitos. O original passou em 7 e falhou em 11 dos 18 casos executados, e as falhas se relacionam com as ocorrências da análise estática: por exemplo, RS-CT07 mostra o saldo que nunca baixa e RS-CT05 e RS-CT06 mostram a aceitação de quantidades negativas ou zero. A versão revisada passou em 24 de 24 casos, incluindo os mesmos casos do original e casos novos para as validações acrescentadas.

Dois resultados merecem destaque. Primeiro, o V(G) dos dois métodos principais não mudou (5 e 3): a melhoria de qualidade veio do tratamento de erros, da validação das entradas e do fechamento dos recursos, e não de uma redução do fluxo de controle. Segundo, os caminhos C5 e R3 só puderam ser testados com falhas simuladas na versão revisada, depois de isolar a leitura e a gravação em `abrirLeitor()` e `gravarLinha(...)`, o que mostra que a forma como o código é escrito define o que é possível testar.
