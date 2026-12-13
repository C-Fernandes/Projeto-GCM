package br.edu.gcm.service;

import static org.junit.jupiter.api.Assertions.*;

import br.edu.gcm.exception.DadosInvalidosException;
import br.edu.gcm.exception.ProdutoNaoEncontradoException;
import br.edu.gcm.model.ItemPedido;
import br.edu.gcm.model.Produto;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ValoresInvalidosServiceTest {
    private ProdutoService service;

    @BeforeEach
    void setUp() {
        service = new ProdutoService();
    }

    private void cadastrar(int codigo, int estoque) {
        service.cadastrar(new Produto(codigo, new BigDecimal("10.00")));
        if (estoque > 0) service.entrada(codigo, estoque);
    }

    private int estoque(int codigo) {
        return service.buscar(codigo).getEstoque();
    }

    @Test
    void cadastroComPrecoNegativoNaoCriaOProduto() {
        for (String preco : List.of("-0.01", "-1", "-999.99")) {
            assertThrows(DadosInvalidosException.class, () -> service.cadastrar(new Produto(1, new BigDecimal(preco))));
        }
        assertThrows(ProdutoNaoEncontradoException.class, () -> service.buscar(1));
    }

    @Test
    void cadastroAceitaPrecoZero() {
        Produto produto = service.cadastrar(new Produto(1, BigDecimal.ZERO));
        assertEquals(0, produto.getPreco().signum());
        assertEquals(0, estoque(1));
    }

    @Test
    void precoNegativoRejeitadoDeixaOCodigoLivre() {
        assertThrows(DadosInvalidosException.class, () -> service.cadastrar(new Produto(1, new BigDecimal("-5"))));
        Produto produto = service.cadastrar(new Produto(1, new BigDecimal("5.00")));
        assertEquals(new BigDecimal("5.00"), produto.getPreco());
    }

    @Test
    void entradaComQuantidadeZeroOuNegativaNaoAlteraEstoque() {
        cadastrar(1, 5);
        for (int quantidade : List.of(0, -1, Integer.MIN_VALUE)) {
            assertThrows(DadosInvalidosException.class, () -> service.entrada(1, quantidade));
        }
        assertEquals(5, estoque(1));
    }

    @Test
    void saidaComQuantidadeZeroOuNegativaNaoAlteraEstoque() {
        cadastrar(1, 5);
        for (int quantidade : List.of(0, -1, Integer.MIN_VALUE)) {
            assertThrows(DadosInvalidosException.class, () -> service.saida(1, quantidade));
        }
        assertEquals(5, estoque(1));
    }

    @Test
    void saidaComQuantidadeInvalidaEmProdutoSemEstoqueEDadoInvalido() {
        cadastrar(1, 0);
        assertThrows(DadosInvalidosException.class, () -> service.saida(1, 0));
        assertThrows(DadosInvalidosException.class, () -> service.saida(1, -1));
        assertEquals(0, estoque(1));
    }

    @Test
    void vendaComQuantidadeZeroOuNegativaNaoAlteraEstoque() {
        cadastrar(1, 5);
        for (int quantidade : List.of(0, -3, Integer.MIN_VALUE)) {
            assertThrows(DadosInvalidosException.class, () -> service.vender(List.of(new ItemPedido(1, quantidade))));
        }
        assertEquals(5, estoque(1));
    }

    @Test
    void vendaComQuantidadeInvalidaEmQualquerItemNaoAlteraNenhumEstoque() {
        cadastrar(1, 5);
        cadastrar(2, 5);
        assertThrows(DadosInvalidosException.class,
                () -> service.vender(List.of(new ItemPedido(1, 2), new ItemPedido(2, 0))));
        assertThrows(DadosInvalidosException.class,
                () -> service.vender(List.of(new ItemPedido(1, -1), new ItemPedido(2, 2))));
        assertEquals(5, estoque(1));
        assertEquals(5, estoque(2));
    }

    @Test
    void vendaComQuantidadeInvalidaTemPrioridadeSobreEstoqueInsuficiente() {
        cadastrar(1, 1);
        cadastrar(2, 5);
        assertThrows(DadosInvalidosException.class,
                () -> service.vender(List.of(new ItemPedido(1, 10), new ItemPedido(2, 0))));
        assertEquals(1, estoque(1));
        assertEquals(5, estoque(2));
    }

    @Test
    void vendaComQuantidadeInvalidaTemPrioridadeSobreProdutoInexistente() {
        cadastrar(1, 5);
        assertThrows(DadosInvalidosException.class,
                () -> service.vender(List.of(new ItemPedido(999, 1), new ItemPedido(1, -1))));
        assertEquals(5, estoque(1));
    }
}
