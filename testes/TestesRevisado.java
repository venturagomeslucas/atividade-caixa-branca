import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.concurrent.Callable;
import java.util.stream.Stream;

/**
 * Programa de testes repetivel (caixa branca) para a versao REVISADA de EstoqueArquivo.
 * Usa os mesmos casos do TestesOriginal (mesmos IDs e mesmas expectativas) para permitir
 * a comparacao antes/depois, mais casos novos para as validacoes acrescentadas.
 * Cada caso roda em uma pasta temporaria propria. O relatorio e salvo em ../evidencias/.
 */
public class TestesRevisado {

    static final StringBuilder REL = new StringBuilder();
    static int total = 0;
    static int passou = 0;
    static Path base;
    static int seq = 0;

    static final String F0 = "";                              // vazio
    static final String F1 = "A001;10\nB002;5\nC003;7\n";     // normal
    static final String F2 = "C003;abc\nD004\n";              // linhas malformadas

    // ---------------------------------------------------------------
    // Utilidades
    // ---------------------------------------------------------------
    static void log(String s) {
        System.out.println(s);
        REL.append(s).append(System.lineSeparator());
    }

    static Path novaPasta() throws IOException {
        return Files.createDirectory(base.resolve("caso" + (++seq)));
    }

    static EstoqueArquivo estoque(Path dir, String csv) throws IOException {
        if (csv != null) {
            Files.writeString(dir.resolve("estoque.csv"), csv, StandardCharsets.UTF_8);
        }
        return new EstoqueArquivo(dir.resolve("estoque.csv"), dir.resolve("movimentacoes.txt"));
    }

    static String lerMov(Path dir) {
        try {
            Path p = dir.resolve("movimentacoes.txt");
            return Files.exists(p) ? Files.readString(p, StandardCharsets.UTF_8) : "";
        } catch (IOException e) {
            return "";
        }
    }

    static String q(String s) {
        return s == null ? "null" : "\"" + s.replace("\n", "\\n") + "\"";
    }

    static String exec(Callable<Object> acao) {
        try {
            return "retorno:" + acao.call();
        } catch (Throwable t) {
            return "excecao:" + t.getClass().getSimpleName();
        }
    }

    static boolean confere(String esperado, String obs) {
        if (esperado.startsWith("EXCECAO:")) {
            return obs.equals("excecao:" + esperado.substring(8));
        }
        switch (esperado) {
            case "EXCECAO":
                return obs.startsWith("excecao:");
            case "SEM_EXCECAO_BRUTA":
                return !(obs.equals("excecao:NumberFormatException")
                        || obs.equals("excecao:ArrayIndexOutOfBoundsException"));
            case "REJEITAR":
                return !obs.equals("retorno:true");
            default:
                return obs.equals(esperado);
        }
    }

    static String texto(String esperado) {
        if (esperado.startsWith("EXCECAO:")) return "excecao " + esperado.substring(8);
        switch (esperado) {
            case "EXCECAO":
                return "uma excecao (erro sinalizado)";
            case "SEM_EXCECAO_BRUTA":
                return "erro tratado (sem NumberFormatException / ArrayIndexOutOfBounds)";
            case "REJEITAR":
                return "rejeitar (false ou excecao; nunca true)";
            default:
                return esperado;
        }
    }

    static void resultado(String id, String entrada, String esperado, String obs, boolean ok) {
        total++;
        if (ok) passou++;
        log(id);
        log("   entrada:   " + entrada);
        log("   esperado:  " + esperado);
        log("   observado: " + obs);
        log("   situacao:  " + (ok ? "PASSOU" : "FALHOU"));
        log("");
    }

    static void caso(String id, String entrada, String esperado, Callable<Object> acao) {
        String obs = exec(acao);
        resultado(id, entrada, texto(esperado), obs, confere(esperado, obs));
    }

    /** Caso de consultarQuantidade com um arquivo de estoque em pasta propria. */
    static void consulta(String id, String fixture, String csv, String codigo, String esperado)
            throws IOException {
        EstoqueArquivo e = estoque(novaPasta(), csv);
        caso(id, "consultarQuantidade(" + q(codigo) + ") " + fixture, esperado,
                () -> e.consultarQuantidade(codigo));
    }

    /** Caso de registrarSaida: confere retorno, conteudo gravado e ultimaMovimentacao. */
    static void saida(String id, String fixture, String csv, String cod, int qtd,
                      String esperado, boolean deveGravar) throws IOException {
        Path dir = novaPasta();
        EstoqueArquivo e = estoque(dir, csv);
        String obs = exec(() -> e.registrarSaida(cod, qtd));
        String gravado = lerMov(dir);
        String ultima = e.getUltimaMovimentacao();

        boolean ok = confere(esperado, obs);
        if (deveGravar) {
            ok = ok && gravado.contains(cod + ";" + qtd) && cod.equals(ultima);
        } else {
            ok = ok && gravado.isEmpty() && ultima.isEmpty();
        }
        String esperadoTxt = texto(esperado)
                + (deveGravar ? " + gravar \"" + cod + ";" + qtd + "\" e ultimaMovimentacao=" + cod
                              : " + nao gravar nada");
        String observado = obs + " | gravado=[" + gravado.trim() + "] | ultimaMovimentacao=[" + ultima + "]";
        resultado(id, "registrarSaida(" + q(cod) + ", " + qtd + ") " + fixture, esperadoTxt, observado, ok);
    }

    static void apagarRecursivo(Path raiz) {
        try (Stream<Path> s = Files.walk(raiz)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignorado) {
                    // limpeza de pasta temporaria: se falhar, o sistema operacional remove depois
                }
            });
        } catch (IOException ignorado) {
            // idem
        }
    }

    // ---------------------------------------------------------------
    // Execucao
    // ---------------------------------------------------------------
    public static void main(String[] args) throws Exception {
        String nomeSaida = args.length > 0 ? args[0] : "resultado_revisado.txt";
        base = Files.createTempDirectory("estoque-teste-");

        log("TESTES DE CAIXA BRANCA - EstoqueArquivo (versao REVISADA)");
        log("Data: " + LocalDateTime.now());
        log("Pasta de execucao: " + Path.of("").toAbsolutePath());
        log("");

        // ===== BLOCO A: arquivo ausente =====
        log("##### BLOCO A: estoque.csv ausente #####");
        log("");
        consulta("CQ-CT04 [caminho C4]", "sem estoque.csv", null, "A001", "EXCECAO");
        saida("RS-CT08 [integracao]", "sem estoque.csv", null, "X", 0, "REJEITAR", false);

        // ===== BLOCO B: falhas simuladas (test doubles) =====
        log("##### BLOCO B: falhas simuladas #####");
        log("");

        // CQ-CT05 (C5): IOException no meio da leitura, com um Reader falso
        Path d5 = novaPasta();
        Files.writeString(d5.resolve("estoque.csv"), F1, StandardCharsets.UTF_8);
        EstoqueArquivo leituraComFalha = new EstoqueArquivo(
                d5.resolve("estoque.csv"), d5.resolve("movimentacoes.txt")) {
            @Override
            protected BufferedReader abrirLeitor() {
                return new BufferedReader(new Reader() {
                    @Override
                    public int read(char[] b, int off, int len) throws IOException {
                        throw new IOException("falha simulada de leitura");
                    }

                    @Override
                    public void close() {
                    }
                });
            }
        };
        caso("CQ-CT05 [caminho C5]", "consultarQuantidade(\"A001\") com Reader que lanca IOException",
                "EXCECAO:IOException", () -> leituraComFalha.consultarQuantidade("A001"));

        // RS-CT04 (R3): IOException na gravacao, estado nao pode mudar
        Path d4 = novaPasta();
        Files.writeString(d4.resolve("estoque.csv"), F1, StandardCharsets.UTF_8);
        EstoqueArquivo gravacaoComFalha = new EstoqueArquivo(
                d4.resolve("estoque.csv"), d4.resolve("movimentacoes.txt")) {
            @Override
            protected void gravarLinha(String linha) throws IOException {
                throw new IOException("falha simulada de gravacao");
            }
        };
        String obs4 = exec(() -> gravacaoComFalha.registrarSaida("A001", 3));
        boolean ok4 = confere("EXCECAO", obs4) && gravacaoComFalha.getUltimaMovimentacao().isEmpty();
        resultado("RS-CT04 [caminho R3]",
                "registrarSaida(\"A001\", 3) com gravacao que lanca IOException",
                "uma excecao + ultimaMovimentacao inalterada",
                obs4 + " | ultimaMovimentacao=[" + gravacaoComFalha.getUltimaMovimentacao() + "]",
                ok4);

        // ===== BLOCO C: consultarQuantidade =====
        log("##### BLOCO C: consultarQuantidade #####");
        log("");
        consulta("CQ-CT01 [C1: arquivo vazio, 0 iteracoes]", "em F0 (vazio)", F0, "A001",
                "retorno:OptionalInt.empty");
        consulta("CQ-CT02 [C2: nenhuma linha casa, 3 iteracoes]", "em F1", F1, "Z999",
                "retorno:OptionalInt.empty");
        consulta("CQ-CT03 [C3: codigo encontrado, 2 iteracoes]", "em F1", F1, "B002",
                "retorno:OptionalInt[5]");
        consulta("CQ-CT06 [C3 + entrada invalida]", "em F2 (quantidade \"abc\")", F2, "C003",
                "SEM_EXCECAO_BRUTA");
        consulta("CQ-CT07 [C3 + linha sem ponto e virgula]", "em F2 (linha \"D004\")", F2, "D004",
                "SEM_EXCECAO_BRUTA");
        consulta("CQ-CT08 [entrada invalida: codigo nulo]", "em F1", F1, null,
                "EXCECAO:IllegalArgumentException");

        // ===== BLOCO D: registrarSaida =====
        log("##### BLOCO D: registrarSaida #####");
        log("");
        saida("RS-CT01 [R1: estoque insuficiente]", "em F1", F1, "A001", 11, "retorno:false", false);
        saida("RS-CT02 [R2: gravacao concluida]", "em F1", F1, "A001", 3, "retorno:true", true);
        saida("RS-CT03 [R2: limite quantidade == disponivel]", "em F1", F1, "A001", 10,
                "retorno:true", true);
        saida("RS-CT05 [quantidade negativa]", "em F1", F1, "A001", -5, "REJEITAR", false);
        saida("RS-CT06 [quantidade zero]", "em F1", F1, "A001", 0, "REJEITAR", false);

        Path d7 = novaPasta();
        EstoqueArquivo e7 = estoque(d7, F1);
        String o1 = exec(() -> e7.registrarSaida("A001", 10));
        String o2 = exec(() -> e7.registrarSaida("A001", 10));
        resultado("RS-CT07 [saida repetida: saldo deve baixar]",
                "registrarSaida(\"A001\", 10) duas vezes seguidas em F1",
                "1a chamada true e 2a chamada false",
                "1a " + o1 + " | 2a " + o2,
                o1.equals("retorno:true") && o2.equals("retorno:false"));

        // ===== BLOCO E: teste de ciclo (while) =====
        log("##### BLOCO E: teste de ciclo (while da consultarQuantidade) #####");
        log("(CL-CT01, CL-CT03 e CL-CT05 do roteiro sao os mesmos casos");
        log(" CQ-CT01, CQ-CT03 e CQ-CT02 do bloco C)");
        log("");
        consulta("CL-CT02 [1 iteracao, sai por return]", "em F1", F1, "A001", "retorno:OptionalInt[10]");
        consulta("CL-CT04 [3 iteracoes, casa na ultima linha]", "em F1", F1, "C003",
                "retorno:OptionalInt[7]");
        consulta("CL-CT06 [1 iteracao sem encontrar, sai pelo fim do arquivo]",
                "em arquivo de 1 linha", "A001;10\n", "Z999", "retorno:OptionalInt.empty");

        // ===== BLOCO F: teste de condicoes (validarCodigo, com ||) =====
        log("##### BLOCO F: teste de condicoes (validacao do codigo) #####");
        log("");
        consulta("V-CT01 [codigo == null]", "em F1", F1, null, "EXCECAO:IllegalArgumentException");
        consulta("V-CT02 [codigo vazio]", "em F1", F1, "", "EXCECAO:IllegalArgumentException");
        consulta("V-CT03 [codigo com ponto e virgula]", "em F1", F1, "A;1",
                "EXCECAO:IllegalArgumentException");
        consulta("V-CT04 [codigo com quebra de linha]", "em F1", F1, "A\n1",
                "EXCECAO:IllegalArgumentException");
        consulta("V-CT05 [codigo valido: nenhuma condicao verdadeira]", "em F1", F1, "A001",
                "retorno:OptionalInt[10]");

        // ===== Resumo =====
        log("==================================================");
        log("RESUMO: " + passou + " passaram, " + (total - passou) + " falharam, de " + total
                + " casos executados.");
        log("==================================================");

        Path saidaPath = Path.of("..", "evidencias", nomeSaida);
        Files.createDirectories(saidaPath.getParent());
        Files.writeString(saidaPath, REL.toString(), StandardCharsets.UTF_8);
        System.out.println("Relatorio salvo em: " + saidaPath.toAbsolutePath().normalize());

        apagarRecursivo(base);
    }
}
