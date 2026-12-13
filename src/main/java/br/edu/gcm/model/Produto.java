package br.edu.gcm.model;

import br.edu.gcm.exception.DadosInvalidosException;
import br.edu.gcm.exception.EstoqueInsuficienteException;
import java.math.BigDecimal;
import java.math.RoundingMode;

public class Produto {
    private static final BigDecimal TAXA_MINIMA = new BigDecimal("-100");

    private final Integer codigo;
    private final BigDecimal preco;
    private final Integer estoque;
    private final TipoProduto tipo;
    private final Integer pontuacaoPopularidade;

    public Produto(Integer codigo, BigDecimal preco) {
        this(codigo, preco, TipoProduto.NORMAL);
    }

    public Produto(Integer codigo, BigDecimal preco, TipoProduto tipo) {
        this(codigo, preco, tipo, null);
    }

    public Produto(Integer codigo, BigDecimal preco, TipoProduto tipo, Integer estoqueInicial) {
        this(codigo, preco, estoqueInicial == null ? 0 : estoqueInicial, tipo == null ? TipoProduto.NORMAL : tipo,
                tipo == TipoProduto.DESTAQUE ? 10 : null);
        if (codigo == null) throw new DadosInvalidosException("Informe o código do produto.");
        if (preco == null || preco.signum() < 0) throw new DadosInvalidosException("Informe um preço maior ou igual a zero.");
        if (estoque < 0) throw new DadosInvalidosException("Informe um estoque inicial maior ou igual a zero.");
    }

    private Produto(Integer codigo, BigDecimal preco, Integer estoque, TipoProduto tipo, Integer pontuacaoPopularidade) {
        this.codigo = codigo;
        this.preco = preco;
        this.estoque = estoque;
        this.tipo = tipo;
        this.pontuacaoPopularidade = pontuacaoPopularidade;
    }

    public Produto comEntrada(Integer quantidade) {
        validarQuantidade(quantidade);
        try {
            return new Produto(codigo, preco, Math.addExact(estoque, quantidade), tipo, pontuacaoPopularidade);
        } catch (ArithmeticException e) {
            throw new DadosInvalidosException("Quantidade excede o limite do estoque.");
        }
    }

    public Produto comSaida(Integer quantidade) {
        validarQuantidade(quantidade);
        if (quantidade > estoque) throw new EstoqueInsuficienteException(codigo);
        return new Produto(codigo, preco, estoque - quantidade, tipo, pontuacaoPopularidade);
    }

    public Produto comPontosDeVenda(int quantidade) {
        if (tipo != TipoProduto.DESTAQUE) return this;
        try {
            return new Produto(codigo, preco, estoque, tipo, Math.addExact(pontuacaoPopularidade, quantidade / 10));
        } catch (ArithmeticException e) {
            throw new DadosInvalidosException("Pontuação excede o limite permitido.");
        }
    }

    public Produto comReajuste(BigDecimal taxa) {
        validarTaxa(taxa);
        if (tipo != TipoProduto.IMPORTADO) return this;
        BigDecimal fator = BigDecimal.ONE.add(taxa.movePointLeft(2));
        return new Produto(codigo, preco.multiply(fator).setScale(2, RoundingMode.HALF_UP), estoque, tipo, pontuacaoPopularidade);
    }

    public static void validarTaxa(BigDecimal taxa) {
        if (taxa == null || taxa.compareTo(TAXA_MINIMA) < 0) throw new DadosInvalidosException("Informe uma taxa de reajuste maior ou igual a -100.");
    }

    private static void validarQuantidade(Integer quantidade) {
        if (quantidade == null || quantidade <= 0) throw new DadosInvalidosException("Informe uma quantidade inteira maior que zero.");
    }

    public Integer getCodigo() { return codigo; }
    public BigDecimal getPreco() { return preco; }
    public Integer getEstoque() { return estoque; }
    public TipoProduto getTipo() { return tipo; }
    public Integer getPontuacaoPopularidade() { return pontuacaoPopularidade; }
}
