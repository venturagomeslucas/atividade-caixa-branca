import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.concurrent.Callable;

/**
 * Programa de testes repetivel (caixa branca) para a classe EstoqueArquivo ORIGINAL.
 * Cria os arquivos de apoio sozinho, executa cada caso, compara o resultado
 * observado com o esperado e salva o relatorio em ../evidencias/.
 *
 * Executar a partir da pasta testes/ (veja os comandos no roteiro).
 */
public class TestesOriginal {

    static final StringBuilder REL = new StringBuilder();
    static int total = 0;
    static int passou = 0;

    // Arquivos de apoio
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

    static void escrever(String nome, String conteudo) throws IOException {
        Files.writeString(Path.of(nome), conteudo, StandardCharsets.UTF_8);
    }

    static void apagar(String nome) {
        try {
            Files.deleteIfExists(Path.of(nome));
        } catch (IOException e) {
            // No Windows o arquivo pode continuar aberto pelo codigo original
            // (vazamento de recurso). Seguimos sem apagar.
        }
    }

    static String ler(String nome) {
        try {
            Path p = Path.of(nome);
            return Files.exists(p) ? Files.readString(p, StandardCharsets.UTF_8) : "";
        } catch (IOException e) {
            return "";
        }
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

    /** Caso de registrarSaida: confere retorno, conteudo gravado e ultimaMovimentacao. */
    static void saida(String id, String cod, int qtd, String esperado, boolean deveGravar) {
        apagar("movimentacoes.txt");
        String antes = ler("movimentacoes.txt");
        EstoqueArquivo e = new EstoqueArquivo();
        String obs = exec(() -> e.registrarSaida(cod, qtd));
        String depois = ler("movimentacoes.txt");
        String novo = depois.length() >= antes.length() ? depois.substring(antes.length()) : depois;
        String ultima = e.getUltimaMovimentacao();

        boolean ok = confere(esperado, obs);
        if (deveGravar) {
            ok = ok && novo.contains(cod + ";" + qtd) && cod.equals(ultima);
        } else {
            ok = ok && novo.isEmpty() && ultima.isEmpty();
        }
        String esperadoTxt = texto(esperado)
                + (deveGravar ? " + gravar \"" + cod + ";" + qtd + "\" e ultimaMovimentacao=" + cod
                              : " + nao gravar nada");
        String observado = obs + " | gravado=[" + novo.trim() + "] | ultimaMovimentacao=[" + ultima + "]";
        resultado(id, "registrarSaida(\"" + cod + "\", " + qtd + ")", esperadoTxt, observado, ok);
    }

    // ---------------------------------------------------------------
    // Execucao
    // ---------------------------------------------------------------
    public static void main(String[] args) throws Exception {
        String nomeSaida = args.length > 0 ? args[0] : "resultado_original.txt";

        log("TESTES DE CAIXA BRANCA - EstoqueArquivo (versao ORIGINAL)");
        log("Data: " + LocalDateTime.now());
        log("Pasta de execucao: " + Path.of("").toAbsolutePath());
        log("");

        apagar("estoque.csv");
        apagar("movimentacoes.txt");

        // ===== BLOCO A: estoque.csv ausente (roda primeiro de proposito) =====
        // No Windows, o original nunca fecha os arquivos que abre; por isso os
        // casos que dependem de arquivo ausente rodam antes de qualquer leitura.
        log("##### BLOCO A: estoque.csv ausente #####");
        log("");
        caso("CQ-CT04 [caminho C4]",
                "consultarQuantidade(\"A001\") sem estoque.csv",
                "EXCECAO",
                () -> new EstoqueArquivo().consultarQuantidade("A001"));
        saida("RS-CT08 [integracao]", "X", 0, "REJEITAR", false);

        // ===== BLOCO B: falha de gravacao =====
        log("##### BLOCO B: falha ao gravar #####");
        log("");
        escrever("estoque.csv", F1);
        File mov = new File("movimentacoes.txt");
        mov.createNewFile();
        mov.setReadOnly(); // forca IOException ao abrir para escrita
        caso("RS-CT04 [caminho R3]",
                "registrarSaida(\"A001\", 3) com movimentacoes.txt somente leitura",
                "EXCECAO",
                () -> new EstoqueArquivo().registrarSaida("A001", 3));
        mov.setWritable(true);

        // ===== BLOCO C: consultarQuantidade =====
        log("##### BLOCO C: consultarQuantidade #####");
        log("");
        escrever("estoque.csv", F0);
        caso("CQ-CT01 [C1: arquivo vazio, 0 iteracoes]",
                "consultarQuantidade(\"A001\") em F0 (vazio)",
                "retorno:0",
                () -> new EstoqueArquivo().consultarQuantidade("A001"));

        escrever("estoque.csv", F1);
        caso("CQ-CT02 [C2: nenhuma linha casa, 3 iteracoes]",
                "consultarQuantidade(\"Z999\") em F1",
                "retorno:0",
                () -> new EstoqueArquivo().consultarQuantidade("Z999"));
        caso("CQ-CT03 [C3: codigo encontrado, 2 iteracoes]",
                "consultarQuantidade(\"B002\") em F1",
                "retorno:5",
                () -> new EstoqueArquivo().consultarQuantidade("B002"));

        log("CQ-CT05 [caminho C5]");
        log("   NAO EXECUTAVEL no original: o arquivo esta fixo dentro do metodo,");
        log("   entao nao ha como simular IOException no readLine sem alterar o codigo.");
        log("   Sera testado na versao revisada com um Reader falso.");
        log("");

        escrever("estoque.csv", F2);
        caso("CQ-CT06 [C3 + entrada invalida]",
                "consultarQuantidade(\"C003\") em F2 (quantidade \"abc\")",
                "SEM_EXCECAO_BRUTA",
                () -> new EstoqueArquivo().consultarQuantidade("C003"));
        caso("CQ-CT07 [C3 + linha sem ponto e virgula]",
                "consultarQuantidade(\"D004\") em F2 (linha \"D004\")",
                "SEM_EXCECAO_BRUTA",
                () -> new EstoqueArquivo().consultarQuantidade("D004"));

        escrever("estoque.csv", F1);
        caso("CQ-CT08 [entrada invalida: codigo nulo]",
                "consultarQuantidade(null) em F1",
                "EXCECAO:IllegalArgumentException",
                () -> new EstoqueArquivo().consultarQuantidade(null));

        // ===== BLOCO D: registrarSaida =====
        log("##### BLOCO D: registrarSaida #####");
        log("");
        escrever("estoque.csv", F1);
        saida("RS-CT01 [R1: estoque insuficiente]", "A001", 11, "retorno:false", false);
        saida("RS-CT02 [R2: gravacao concluida]", "A001", 3, "retorno:true", true);
        saida("RS-CT03 [R2: limite quantidade == disponivel]", "A001", 10, "retorno:true", true);
        saida("RS-CT05 [quantidade negativa]", "A001", -5, "REJEITAR", false);
        saida("RS-CT06 [quantidade zero]", "A001", 0, "REJEITAR", false);

        apagar("movimentacoes.txt");
        EstoqueArquivo e7 = new EstoqueArquivo();
        String o1 = exec(() -> e7.registrarSaida("A001", 10));
        String o2 = exec(() -> e7.registrarSaida("A001", 10));
        resultado("RS-CT07 [saida repetida: saldo deve baixar]",
                "registrarSaida(\"A001\", 10) duas vezes seguidas",
                "1a chamada true e 2a chamada false",
                "1a " + o1 + " | 2a " + o2,
                o1.equals("retorno:true") && o2.equals("retorno:false"));

        // ===== BLOCO E: teste de ciclo (while) =====
        log("##### BLOCO E: teste de ciclo (while da consultarQuantidade) #####");
        log("(CL-CT01, CL-CT03 e CL-CT05 do roteiro sao os mesmos casos");
        log(" CQ-CT01, CQ-CT03 e CQ-CT02 do bloco C)");
        log("");
        escrever("estoque.csv", F1);
        caso("CL-CT02 [1 iteracao, sai por break]",
                "consultarQuantidade(\"A001\") em F1",
                "retorno:10",
                () -> new EstoqueArquivo().consultarQuantidade("A001"));
        caso("CL-CT04 [3 iteracoes, casa na ultima linha]",
                "consultarQuantidade(\"C003\") em F1",
                "retorno:7",
                () -> new EstoqueArquivo().consultarQuantidade("C003"));
        escrever("estoque.csv", "A001;10\n");
        caso("CL-CT06 [1 iteracao sem encontrar, sai pelo fim do arquivo]",
                "consultarQuantidade(\"Z999\") em arquivo de 1 linha",
                "retorno:0",
                () -> new EstoqueArquivo().consultarQuantidade("Z999"));

        // ===== Resumo =====
        log("==================================================");
        log("RESUMO: " + passou + " passaram, " + (total - passou) + " falharam, de " + total + " casos executados.");
        log("(CQ-CT05 nao executavel no original)");
        log("==================================================");

        Path saidaPath = Path.of("..", "evidencias", nomeSaida);
        Files.createDirectories(saidaPath.getParent());
        Files.writeString(saidaPath, REL.toString(), StandardCharsets.UTF_8);
        System.out.println("Relatorio salvo em: " + saidaPath.toAbsolutePath().normalize());
    }
}
