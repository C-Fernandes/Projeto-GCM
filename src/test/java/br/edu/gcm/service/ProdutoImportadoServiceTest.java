package br.edu.gcm.service;

import static org.junit.jupiter.api.Assertions.*;

import br.edu.gcm.exception.DadosInvalidosException;
import br.edu.gcm.model.ItemPedido;
import br.edu.gcm.model.Produto;
import br.edu.gcm.model.TipoProduto;
import br.edu.gcm.model.Venda;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProdutoImportadoServiceTest {
    private ProdutoService service;

    @BeforeEach
    void setUp() {
        service = new ProdutoService();
    }

    private Produto cadastrar(int codigo, String preco, TipoProduto tipo) {
        return service.cadastrar(new Produto(codigo, new BigDecimal(preco), tipo));
    }

    private BigDecimal preco(int codigo) {
        return service.buscar(codigo).getPreco();
    }

    @Test
    void cadastraProdutoImportadoComOsMesmosAtributosDoProdutoOriginal() {
        Produto importado = cadastrar(1, "200.00", TipoProduto.IMPORTADO);
        assertEquals(TipoProduto.IMPORTADO, importado.getTipo());
        assertEquals(1, importado.getCodigo());
        assertEquals(new BigDecimal("200.00"), importado.getPreco());
        assertEquals(0, importado.getEstoque());
        assertNull(importado.getPontuacaoPopularidade());
        assertEquals(TipoProduto.IMPORTADO, service.buscar(1).getTipo());
    }

    @Test
    void reajusteAlteraSomenteOsImportados() {
        cadastrar(1, "200.00", TipoProduto.NORMAL);
        cadastrar(2, "200.00", TipoProduto.DESTAQUE);
        cadastrar(3, "200.00", TipoProduto.IMPORTADO);
        cadastrar(4, "59.90", TipoProduto.IMPORTADO);

        List<Produto> reajustados = service.reajustarImportados(new BigDecimal("10.5"));

        assertEquals(List.of(3, 4), reajustados.stream().map(Produto::getCodigo).toList());
        assertEquals(new BigDecimal("221.00"), reajustados.get(0).getPreco());
        assertEquals(new BigDecimal("66.19"), reajustados.get(1).getPreco());
        assertEquals(new BigDecimal("221.00"), preco(3));
        assertEquals(new BigDecimal("66.19"), preco(4));
        assertEquals(new BigDecimal("200.00"), preco(1));
        assertEquals(new BigDecimal("200.00"), preco(2));
    }

    @Test
    void reajustePreservaEstoqueETipoDoImportado() {
        cadastrar(1, "100.00", TipoProduto.IMPORTADO);
        service.entrada(1, 7);

        Produto reajustado = service.reajustarImportados(new BigDecimal("10")).get(0);

        assertEquals(new BigDecimal("110.00"), reajustado.getPreco());
        assertEquals(7, reajustado.getEstoque());
        assertEquals(TipoProduto.IMPORTADO, reajustado.getTipo());
        assertNull(reajustado.getPontuacaoPopularidade());
    }

    @Test
    void reajusteNaoMexeNaPontuacaoDoDestaque() {
        cadastrar(1, "50.00", TipoProduto.DESTAQUE);
        cadastrar(2, "50.00", TipoProduto.IMPORTADO);

        service.reajustarImportados(new BigDecimal("20"));

        assertEquals(new BigDecimal("50.00"), preco(1));
        assertEquals(10, service.buscar(1).getPontuacaoPopularidade());
        assertEquals(new BigDecimal("60.00"), preco(2));
    }

    @Test
    void reajusteSemImportadosRetornaListaVaziaENaoAlteraNada() {
        cadastrar(1, "10.00", TipoProduto.NORMAL);
        assertTrue(service.reajustarImportados(new BigDecimal("10.5")).isEmpty());
        assertEquals(new BigDecimal("10.00"), preco(1));
    }

    @Test
    void reajustesSeguidosSeAcumulam() {
        cadastrar(1, "100.00", TipoProduto.IMPORTADO);
        service.reajustarImportados(new BigDecimal("10"));
        service.reajustarImportados(new BigDecimal("10"));
        assertEquals(new BigDecimal("121.00"), preco(1));
    }

    @Test
    void reajusteAceitaTaxaNegativaAteZerarOPreco() {
        cadastrar(1, "200.00", TipoProduto.IMPORTADO);
        assertEquals(new BigDecimal("180.00"), service.reajustarImportados(new BigDecimal("-10")).get(0).getPreco());
        assertEquals(new BigDecimal("0.00"), service.reajustarImportados(new BigDecimal("-100")).get(0).getPreco());
    }

    @Test
    void reajusteRejeitaTaxaInvalidaSemAlterarPrecos() {
        cadastrar(1, "200.00", TipoProduto.IMPORTADO);
        assertThrows(DadosInvalidosException.class, () -> service.reajustarImportados(null));
        assertThrows(DadosInvalidosException.class, () -> service.reajustarImportados(new BigDecimal("-100.01")));
        assertEquals(new BigDecimal("200.00"), preco(1));
    }

    @Test
    void taxaInvalidaERejeitadaMesmoSemImportados() {
        cadastrar(1, "10.00", TipoProduto.NORMAL);
        assertThrows(DadosInvalidosException.class, () -> service.reajustarImportados(null));
        assertThrows(DadosInvalidosException.class, () -> service.reajustarImportados(new BigDecimal("-101")));
    }

    @Test
    void vendaUsaOPrecoReajustado() {
        cadastrar(1, "100.00", TipoProduto.IMPORTADO);
        service.entrada(1, 5);
        service.reajustarImportados(new BigDecimal("10"));

        Venda venda = service.vender(List.of(new ItemPedido(1, 2)));

        assertEquals(0, new BigDecimal("220.00").compareTo(venda.total()));
        assertEquals(3, service.buscar(1).getEstoque());
    }
}
