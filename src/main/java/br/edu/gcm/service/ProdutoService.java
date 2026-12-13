package br.edu.gcm.service;

import br.edu.gcm.model.ItemPedido;
import br.edu.gcm.model.ItemVenda;
import br.edu.gcm.model.Produto;
import br.edu.gcm.model.TipoProduto;
import br.edu.gcm.model.Venda;
import br.edu.gcm.exception.DadosInvalidosException;
import br.edu.gcm.exception.ProdutoDuplicadoException;
import br.edu.gcm.exception.ProdutoNaoEncontradoException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import org.springframework.stereotype.Service;

@Service
public class ProdutoService {
    private final ConcurrentMap<Integer, Produto> produtos = new ConcurrentHashMap<>();

    public Produto cadastrar(Produto produto) {
        if (produto == null) throw new DadosInvalidosException("Informe o produto.");
        if (produtos.putIfAbsent(produto.getCodigo(), produto) != null) {
            throw new ProdutoDuplicadoException();
        }
        return produto;
    }

    public Produto buscar(Integer codigo) {
        validarCodigo(codigo);
        Produto produto = produtos.get(codigo);
        if (produto == null) throw new ProdutoNaoEncontradoException();
        return produto;
    }

    public synchronized Produto entrada(Integer codigo, Integer quantidade) {
        validarCodigo(codigo);
        Produto produto = produtos.computeIfPresent(codigo, (chave, atual) -> atual.comEntrada(quantidade));
        if (produto == null) throw new ProdutoNaoEncontradoException();
        return produto;
    }

    public synchronized Produto saida(Integer codigo, Integer quantidade) {
        validarCodigo(codigo);
        Produto produto = produtos.computeIfPresent(codigo, (chave, atual) -> atual.comSaida(quantidade));
        if (produto == null) throw new ProdutoNaoEncontradoException();
        return produto;
    }

    public synchronized Venda vender(List<ItemPedido> pedidos) {
        validarPedidos(pedidos);
        validarEstoqueTotalPorProduto(pedidos);
        Map<Integer, Produto> atualizados = new HashMap<>();
        Map<Integer, Integer> quantidades = new HashMap<>();
        List<ItemVenda> itens = new ArrayList<>();
        for (ItemPedido pedido : pedidos) {
            Produto atual = atualizados.containsKey(pedido.codigo()) ? atualizados.get(pedido.codigo()) : buscar(pedido.codigo());
            Produto novo = atual.comSaida(pedido.quantidade());
            atualizados.put(pedido.codigo(), novo);
            quantidades.merge(pedido.codigo(), pedido.quantidade(), Math::addExact);
            itens.add(new ItemVenda(novo, pedido.quantidade()));
        }
        atualizados.replaceAll((codigo, produto) -> produto.comPontosDeVenda(quantidades.get(codigo)));
        produtos.putAll(atualizados);
        return new Venda(itens);
    }

    public synchronized List<Produto> reajustarImportados(BigDecimal taxa) {
        Produto.validarTaxa(taxa);
        Map<Integer, Produto> reajustados = new TreeMap<>();
        for (Produto produto : produtos.values()) {
            if (produto.getTipo() == TipoProduto.IMPORTADO) reajustados.put(produto.getCodigo(), produto.comReajuste(taxa));
        }
        produtos.putAll(reajustados);
        return List.copyOf(reajustados.values());
    }

    private static void validarCodigo(Integer codigo) {
        if (codigo == null) throw new DadosInvalidosException("Informe o código do produto.");
    }

    private void validarEstoqueTotalPorProduto(List<ItemPedido> pedidos) {
        Map<Integer, Integer> totais = new LinkedHashMap<>();
        for (ItemPedido pedido : pedidos) {
            try {
                totais.merge(pedido.codigo(), pedido.quantidade(), Math::addExact);
            } catch (ArithmeticException e) {
                throw new DadosInvalidosException("Quantidade total do produto excede o limite permitido.");
            }
        }
        totais.forEach((codigo, total) -> buscar(codigo).comSaida(total));
    }

    private static void validarPedidos(List<ItemPedido> pedidos) {
        if (pedidos == null || pedidos.isEmpty()) throw new DadosInvalidosException("Informe ao menos um item na venda.");
        for (ItemPedido pedido : pedidos) {
            if (pedido == null) throw new DadosInvalidosException("Item da venda inválido.");
            validarCodigo(pedido.codigo());
            if (pedido.quantidade() == null || pedido.quantidade() <= 0) throw new DadosInvalidosException("Informe uma quantidade inteira maior que zero.");
        }
    }
}
