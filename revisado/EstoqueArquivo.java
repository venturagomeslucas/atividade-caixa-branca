import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.OptionalInt;

/**
 * Controle simples de estoque baseado em arquivos (VERSÃO REVISADA).
 *
 * <p>Premissa: o arquivo estoque.csv guarda a quantidade cadastrada de cada item
 * (formato "codigo;quantidade"). As saídas são acrescentadas em movimentacoes.txt
 * (formato "codigo;quantidade"), e o saldo disponível de um item é a quantidade
 * cadastrada menos o total já registrado como saída.</p>
 *
 * <p>Mudanças em relação ao original: arquivos fechados com try-with-resources,
 * nenhuma exceção engolida, validação das entradas, retorno que distingue
 * "código não encontrado" de "erro", caminhos configuráveis e saldo que passa
 * a considerar as saídas já registradas.</p>
 */
public class EstoqueArquivo {

    private final Path arquivoEstoque;
    private final Path arquivoMovimentacoes;
    private String ultimaMovimentacao = "";

    /** Usa os arquivos padrão, no diretório de execução. */
    public EstoqueArquivo() {
        this(Path.of("estoque.csv"), Path.of("movimentacoes.txt"));
    }

    /** Permite informar os arquivos (útil para testes). */
    public EstoqueArquivo(Path arquivoEstoque, Path arquivoMovimentacoes) {
        this.arquivoEstoque = arquivoEstoque;
        this.arquivoMovimentacoes = arquivoMovimentacoes;
    }

    /**
     * Consulta a quantidade cadastrada de um item no estoque.csv.
     *
     * @param codigo código do item (não pode ser nulo, vazio ou conter ";" ou quebra de linha)
     * @return a quantidade, ou OptionalInt vazio se o código não existir no arquivo
     * @throws IllegalArgumentException se o código for inválido
     * @throws IOException se o arquivo não puder ser lido ou tiver linha inválida para o código
     */
    public OptionalInt consultarQuantidade(String codigo) throws IOException {
        validarCodigo(codigo);
        // try-with-resources: o leitor é sempre fechado, inclusive em caso de erro
        try (BufferedReader leitor = abrirLeitor()) {
            String linha;
            while ((linha = leitor.readLine()) != null) {
                // limite -1 mantém colunas vazias no fim (evita array vazio em linhas como ";")
                String[] colunas = linha.split(";", -1);
                if (colunas[0].trim().equals(codigo)) {
                    if (colunas.length < 2) {
                        throw new IOException("Linha invalida no estoque para o codigo " + codigo);
                    }
                    try {
                        return OptionalInt.of(Integer.parseInt(colunas[1].trim()));
                    } catch (NumberFormatException e) {
                        throw new IOException("Quantidade invalida no estoque para o codigo " + codigo, e);
                    }
                }
            }
        }
        return OptionalInt.empty();
    }

    /**
     * Registra a saída de uma quantidade de um item.
     *
     * @return true se a saída foi registrada; false se o saldo disponível é insuficiente
     * @throws IllegalArgumentException se o código ou a quantidade forem inválidos
     * @throws IOException se houver falha ao ler o estoque/movimentações ou ao gravar
     */
    public synchronized boolean registrarSaida(String codigo, int quantidade) throws IOException {
        validarCodigo(codigo);
        if (quantidade <= 0) {
            throw new IllegalArgumentException("quantidade deve ser maior que zero");
        }
        int cadastrada = consultarQuantidade(codigo).orElse(0);
        int disponivel = cadastrada - totalSaidas(codigo);
        if (quantidade > disponivel) {
            return false; // estoque insuficiente (erros de I/O não chegam aqui: viram exceção)
        }
        gravarLinha(codigo + ";" + quantidade + System.lineSeparator());
        // só atualiza o estado depois que a gravação foi concluída
        ultimaMovimentacao = codigo;
        return true;
    }

    public String getUltimaMovimentacao() {
        return ultimaMovimentacao;
    }

    /** Soma as saídas já registradas para o código em movimentacoes.txt. */
    private int totalSaidas(String codigo) throws IOException {
        if (!Files.exists(arquivoMovimentacoes)) {
            return 0;
        }
        int total = 0;
        for (String linha : Files.readAllLines(arquivoMovimentacoes, StandardCharsets.UTF_8)) {
            if (linha.isBlank()) {
                continue;
            }
            String[] colunas = linha.split(";", -1);
            if (colunas.length != 2) {
                throw new IOException("Linha invalida em movimentacoes");
            }
            if (colunas[0].trim().equals(codigo)) {
                try {
                    total += Integer.parseInt(colunas[1].trim());
                } catch (NumberFormatException e) {
                    throw new IOException("Quantidade invalida em movimentacoes", e);
                }
            }
        }
        return total;
    }

    private void validarCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()
                || codigo.contains(";") || codigo.contains("\n")) {
            throw new IllegalArgumentException("codigo invalido");
        }
    }

    /** Abre o estoque.csv. Isolado em um método para poder ser substituído nos testes. */
    protected BufferedReader abrirLeitor() throws IOException {
        return Files.newBufferedReader(arquivoEstoque, StandardCharsets.UTF_8);
    }

    /** Grava uma linha no fim de movimentacoes.txt (abre, grava e fecha o arquivo). */
    protected void gravarLinha(String linha) throws IOException {
        Files.writeString(arquivoMovimentacoes, linha, StandardCharsets.UTF_8,
                StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
