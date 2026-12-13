package br.edu.gcm;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ValoresInvalidosControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void cadastroComPrecoNegativoResponde400ENaoCadastra() throws Exception {
        for (String preco : new String[]{"-0.01", "-1", "-999.99"}) {
            cadastrar("{\"codigo\":3001,\"preco\":" + preco + "}")
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        mvc.perform(get("/loja/produto/3001/estoque")).andExpect(status().isNotFound());
        cadastrar("{\"codigo\":3001,\"preco\":10.00}").andExpect(status().isCreated());
    }

    @Test
    void cadastroAceitaPrecoZero() throws Exception {
        cadastrar("{\"codigo\":3002,\"preco\":0}").andExpect(status().isCreated()).andExpect(jsonPath("$.estoque").value(0));
    }

    @Test
    void entradaComQuantidadeZeroOuNegativaResponde400SemAlterarEstoque() throws Exception {
        cadastrarComEstoque(3003, 5);
        for (String quantidade : new String[]{"0", "-1", "-2147483648"}) {
            movimentar(3003, "entrada", quantidade).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        assertEstoque(3003, 5);
    }

    @Test
    void saidaComQuantidadeZeroOuNegativaResponde400SemAlterarEstoque() throws Exception {
        cadastrarComEstoque(3004, 5);
        for (String quantidade : new String[]{"0", "-1", "-2147483648"}) {
            movimentar(3004, "saida", quantidade).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        assertEstoque(3004, 5);
    }

    @Test
    void saidaComQuantidadeInvalidaResponde400MesmoSemEstoque() throws Exception {
        cadastrar("{\"codigo\":3005,\"preco\":10}").andExpect(status().isCreated());
        movimentar(3005, "saida", "0").andExpect(status().isBadRequest());
        movimentar(3005, "saida", "-1").andExpect(status().isBadRequest());
        assertEstoque(3005, 0);
    }

    @Test
    void vendaComQuantidadeZeroOuNegativaResponde400SemAlterarNenhumEstoque() throws Exception {
        cadastrarComEstoque(3006, 5);
        cadastrarComEstoque(3007, 5);
        for (String itens : new String[]{
                "{\"codigo\":3006,\"quantidade\":0}",
                "{\"codigo\":3006,\"quantidade\":-1}",
                "{\"codigo\":3006,\"quantidade\":2},{\"codigo\":3007,\"quantidade\":0}",
                "{\"codigo\":3006,\"quantidade\":-2},{\"codigo\":3007,\"quantidade\":2}"}) {
            vender(itens).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        assertEstoque(3006, 5);
        assertEstoque(3007, 5);
    }

    @Test
    void vendaComQuantidadeInvalidaResponde400MesmoComItemSemEstoqueOuInexistente() throws Exception {
        cadastrarComEstoque(3008, 1);
        cadastrarComEstoque(3009, 5);
        vender("{\"codigo\":3008,\"quantidade\":10},{\"codigo\":3009,\"quantidade\":0}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        vender("{\"codigo\":999990,\"quantidade\":1},{\"codigo\":3009,\"quantidade\":-1}")
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        assertEstoque(3008, 1);
        assertEstoque(3009, 5);
    }

    private ResultActions cadastrar(String body) throws Exception {
        return mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private void cadastrarComEstoque(int codigo, int estoque) throws Exception {
        cadastrar("{\"codigo\":" + codigo + ",\"preco\":10}").andExpect(status().isCreated());
        movimentar(codigo, "entrada", String.valueOf(estoque)).andExpect(status().isOk());
    }

    private ResultActions movimentar(int codigo, String operacao, String quantidade) throws Exception {
        return mvc.perform(put("/loja/produto/" + codigo + "/" + operacao).contentType(MediaType.APPLICATION_JSON)
                .content("{\"quantidade\":" + quantidade + "}"));
    }

    private ResultActions vender(String itens) throws Exception {
        return mvc.perform(post("/loja/venda").contentType(MediaType.APPLICATION_JSON).content("{\"itens\":[" + itens + "]}"));
    }

    private void assertEstoque(int codigo, int estoque) throws Exception {
        mvc.perform(get("/loja/produto/" + codigo + "/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":" + codigo + ",\"estoque\":" + estoque + "}", true));
    }
}
