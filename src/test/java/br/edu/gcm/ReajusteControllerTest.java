package br.edu.gcm;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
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
class ReajusteControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void cadastraProdutoImportado() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":2001,\"preco\":200.00,\"tipo\":\"IMPORTADO\"}"))
                .andExpect(status().isCreated())
                .andExpect(content().json("{\"codigo\":2001,\"preco\":200.00,\"estoque\":0,\"tipo\":\"IMPORTADO\"}", true));
    }

    @Test
    void reajusteRespondeComOsImportadosEOsNovosPrecos() throws Exception {
        cadastrar(2101, "200.00", "NORMAL");
        cadastrar(2102, "200.00", "DESTAQUE");
        cadastrar(2103, "200.00", "IMPORTADO");
        cadastrar(2104, "59.90", "IMPORTADO");

        reajustar("{\"taxa\":10.5}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].tipo").value(everyItem(is("IMPORTADO"))))
                .andExpect(jsonPath("$[?(@.codigo == 2101)]").isEmpty())
                .andExpect(jsonPath("$[?(@.codigo == 2102)]").isEmpty())
                .andExpect(content().string(containsString("{\"codigo\":2103,\"preco\":221.00,\"estoque\":0,\"tipo\":\"IMPORTADO\"}")))
                .andExpect(content().string(containsString("{\"codigo\":2104,\"preco\":66.19,\"estoque\":0,\"tipo\":\"IMPORTADO\"}")));
    }

    @Test
    void reajusteAceitaTaxaInteira() throws Exception {
        cadastrar(2201, "100.00", "IMPORTADO");
        reajustar("{\"taxa\":10}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.codigo == 2201)].preco").value(contains(110.0)));
    }

    @Test
    void reajusteRejeitaTaxaAusenteOuInvalidaSemAlterarPrecos() throws Exception {
        cadastrar(2301, "50.00", "IMPORTADO");
        for (String body : new String[]{"{}", "{\"taxa\":null}", "{\"taxa\":\"10.5\"}", "{\"taxa\":true}",
                "{\"taxa\":-100.01}", "{\"taxa\":-500}", "[]", "{"}) {
            reajustar(body).andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        mvc.perform(put("/loja/produto/reajuste").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
        reajustar("{\"taxa\":0}")
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("{\"codigo\":2301,\"preco\":50.00,\"estoque\":0,\"tipo\":\"IMPORTADO\"}")));
    }

    @Test
    void documentaReajusteNoOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/loja/produto/reajuste'].put.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/loja/produto/reajuste'].put.responses['400']").exists());
    }

    private void cadastrar(int codigo, String preco, String tipo) throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":" + codigo + ",\"preco\":" + preco + ",\"tipo\":\"" + tipo + "\"}"))
                .andExpect(status().isCreated());
    }

    private ResultActions reajustar(String body) throws Exception {
        return mvc.perform(put("/loja/produto/reajuste").contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
