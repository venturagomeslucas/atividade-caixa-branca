# Atividade de Caixa Branca: EstoqueArquivo (Cenário 2)

**Aluno:** Lucas Gomes Ventura
**Disciplina: UX/UI e Testes de Software / Professor: Daniel Ohata / RA:** 252280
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
| 3 | `registrarSaida`, L32-33 | O `FileWriter` recebe `write(...)`, mas nunca é descarregado nem fechado nunca. | Recursos externos / falha lógica | Crítica |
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

Evidências reproduzíveis: `evidencias/resultado_original.txt` (18 casos executados) e `evidencias/resultado_revisado.txt` **24 casos**, gerados pelos comandos da seção 2. Cada linha abaixo corresponde ao bloco de mesmo ID nesses arquivos, que registram entrada, esperado, observado e situação. Fixtures: **F0** = estoque vazio; **F1** = `A001;10`, `B002;5`, `C003;7`; **F2** = `C003;abc`, `D004`.

| ID | Método | Caminho | Entrada / pré-condição | Esperado | Observado no original | Observado no revisado |
|---|---|---|---|---|---|---|
| CQ-CT01 | consultarQuantidade | C1 | `"A001"` em F0 | Não encontrado (0 no original; `OptionalInt.empty` no revisado) | 0, **PASSOU** | PASSOU |
| CQ-CT02 | consultarQuantidade | C2 | `"Z999"` em F1 | Não encontrado | 0, **PASSOU** | PASSOU |
| CQ-CT03 | consultarQuantidade | C3 | `"B002"` em F1 | 5 | 5, **PASSOU** | PASSOU |
| CQ-CT04 | consultarQuantidade | C4 | `"A001"` sem `estoque.csv` | Exceção | retornou 0, **FALHOU** | PASSOU |
| CQ-CT05 | consultarQuantidade | C5 | `"A001"` com `Reader` falso que lança `IOException` | `IOException` | Não executável (arquivo fixo no método) | PASSOU |
| CQ-CT06 | consultarQuantidade | C3 | `"C003"` em F2 (quantidade `abc`) | Erro tratado | `NumberFormatException`, **FALHOU** | PASSOU |
| CQ-CT07 | consultarQuantidade | C3 | `"D004"` em F2 (linha sem `;`) | Erro tratado | `ArrayIndexOutOfBoundsException`, **FALHOU** | PASSOU |
| CQ-CT08 | consultarQuantidade | entrada inválida | `null` em F1 | `IllegalArgumentException` | retornou 0, **FALHOU** | PASSOU |
| RS-CT01 | registrarSaida | R1 | `("A001", 11)` em F1 | `false`, nada gravado | `false`, **PASSOU** | PASSOU |
| RS-CT02 | registrarSaida | R2 | `("A001", 3)` em F1 | `true`, grava `A001;3` | `true`, arquivo vazio, **FALHOU** | PASSOU |
| RS-CT03 | registrarSaida | R2 | `("A001", 10)` em F1 (limite) | `true`, grava `A001;10` | `true`, arquivo vazio, **FALHOU** | PASSOU |
| RS-CT04 | registrarSaida | R3 | `("A001", 3)` com gravação falhando | Exceção, estado inalterado | `false`, **FALHOU** | PASSOU |
| RS-CT05 | registrarSaida | R2 (borda) | `("A001", -5)` | Rejeitar | `true`, **FALHOU** | PASSOU |
| RS-CT06 | registrarSaida | R2 (borda) | `("A001", 0)` | Rejeitar | `true`, **FALHOU** | PASSOU |
| RS-CT07 | registrarSaida | R2 (saldo) | `("A001", 10)` duas vezes em F1 | 1ª `true`, 2ª `false` | `true` e `true`, **FALHOU** | PASSOU |
| RS-CT08 | integração | C4 + R2 | `("X", 0)` sem `estoque.csv` | Rejeitar | `true`, **FALHOU** | PASSOU |
| CL-CT02 | consultarQuantidade | ciclo | `"A001"` em F1 (1 iteração, sai por `break`/`return`) | 10 | 10, **PASSOU** | PASSOU |
| CL-CT04 | consultarQuantidade | ciclo | `"C003"` em F1 (3 iterações) | 7 | 7, **PASSOU** | PASSOU |
| CL-CT06 | consultarQuantidade | ciclo | `"Z999"` em arquivo de 1 linha | Não encontrado | 0, **PASSOU** | PASSOU |
| V-CT01 a V-CT05 | validação do código | entrada | `null`, vazio, `A;1`, `A\n1` e `A001` válido | Exceção nos quatro inválidos; 10 no válido | Casos novos, não aplicáveis ao original | PASSOU |

**Resumo:** original com 7 casos aprovados e 11 reprovados, de 18 executados (CQ-CT05 não executável). Revisado com **24 de 24** aprovados. Os casos reprovados no original são a evidência dos defeitos listados na seção 3.

**Sobre RS-CT02 e RS-CT03:** nesses casos o original retornou `true` e atualizou `ultimaMovimentacao`, mas o arquivo `movimentacoes.txt` ficou vazio (0 bytes). A causa é o `FileWriter` criado em `registrarSaida` (L32-33), que recebe `write(...)` mas nunca é descarregado (`flush`) nem fechado (`close`): o texto fica no buffer e não chega ao disco. Assim, o método informa sucesso sem ter gravado a saída, o que confirma a ocorrência 3 da análise estática (severidade crítica). A falha está no código original, não no teste. Na versão revisada, a gravação usa `Files.writeString(..., CREATE, APPEND)`, que abre, grava e fecha o arquivo, e os mesmos casos passam.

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

**Complexidade ciclomática:** **[PREENCHER: V(G) dos métodos revisados, com a mesma convenção da seção 5.]** A atividade admite que a versão revisada tenha V(G) diferente ou igual; o ganho está em segurança, confiabilidade e tratamento de erros, não em reduzir V(G).

## 9. Limitações

- Os testes são um programa próprio (`TestesOriginal` e `TestesRevisado`), sem JUnit; a repetibilidade vem da execução com os comandos da seção 2.
- CQ-CT05 não pôde ser executado no original, sem alterar o código.
- `NumberFormatException` e `ArrayIndexOutOfBoundsException` não foram modeladas nos grafos (seção 4).
- `synchronized` protege só chamadas na mesma instância; dois processos ou instâncias gravando no mesmo arquivo continuam sem proteção.
- `totalSaidas` lê o arquivo de movimentações inteiro a cada saída, o que não escala para arquivos grandes.
- Os testes foram executados em Windows, com JDK 25; **[CONFERIR]** outros ambientes não foram testados.

## 10. Conclusão e referências

**[PREENCHER com suas palavras: o que a análise mostrou, quais defeitos eram os mais graves e o que os testes comprovaram.]**

Referências (se utilizadas):

- McCabe, T. J. A Complexity Measure. *IEEE Transactions on Software Engineering*, 1976.
- Material e enunciado da disciplina.
