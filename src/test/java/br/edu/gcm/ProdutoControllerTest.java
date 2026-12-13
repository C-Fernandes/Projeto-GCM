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

@SpringBootTest
@AutoConfigureMockMvc
class ProdutoControllerTest {
    @Autowired MockMvc mvc;

    @Test
    void cadastraEConsultaEstoque() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":101,\"preco\":12.50}"))
                .andExpect(status().isCreated()).andExpect(content().json("{\"codigo\":101,\"preco\":12.50,\"estoque\":0,\"tipo\":\"NORMAL\"}", true));
        mvc.perform(get("/loja/produto/101/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":101,\"estoque\":0}", true));
    }

    @Test
    void cadastroAceitaTiposEInicializaPontuacaoDoDestaque() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":1101,\"preco\":10,\"tipo\":\"DESTAQUE\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tipo").value("DESTAQUE"))
                .andExpect(jsonPath("$.pontuacaoPopularidade").value(10));
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":1102,\"preco\":10,\"tipo\":\"IMPORTADO\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.tipo").value("IMPORTADO"));
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":1103,\"preco\":10,\"tipo\":\"INVALIDO\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void rejeitaCodigoDuplicado() throws Exception {
        String produto = "{\"codigo\":102,\"preco\":10}";
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content(produto)).andExpect(status().isCreated());
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content(produto)).andExpect(status().isConflict());
    }

    @Test
    void rejeitaCamposAusentesOuInvalidos() throws Exception {
        for (String body : new String[]{"{}", "{\"codigo\":1}", "{\"preco\":1}", "{\"codigo\":null,\"preco\":1}",
                "{\"codigo\":\"1\",\"preco\":1}", "{\"codigo\":1.5,\"preco\":1}",
                "{\"codigo\":2147483648,\"preco\":1}", "{\"codigo\":1,\"preco\":\"1\"}",
                "{\"codigo\":1,\"preco\":null}", "[]", "{"}) {
            mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isBadRequest());
        }
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
    }

    @Test
    void produtoInexistenteRetorna404() throws Exception {
        mvc.perform(get("/loja/produto/999999/estoque")).andExpect(status().isNotFound());
    }
    @Test
    void retornaErroEstruturadoParaValidacaoEConflito() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.mensagem").isNotEmpty());
        String produto = "{\"codigo\":103,\"preco\":10}";
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content(produto)).andExpect(status().isCreated());
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content(produto))
                .andExpect(status().isConflict()).andExpect(jsonPath("$.status").value(409));
        mvc.perform(get("/loja/produto/999998/estoque"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void documentaAsOperacoesNoOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/loja/produto'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/loja/produto'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/loja/produto'].post.responses['409']").exists())
                .andExpect(jsonPath("$.paths['/loja/produto/{codigo}/estoque'].get.responses['404']").exists());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
    @Test
    void textosDaApiPreservamAcentuacao() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(jsonPath("$.mensagem").value("Requisi\u00e7\u00e3o inv\u00e1lida: informe os campos obrigat\u00f3rios com tipos v\u00e1lidos."));
        mvc.perform(get("/v3/api-docs"))
                .andExpect(jsonPath("$.components.schemas.ProdutoCadastroDTO.properties.codigo.description")
                        .value("C\u00f3digo inteiro do produto"));
    }

    @Test
    void entradaAcrescentaAoEstoqueAtual() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":201,\"preco\":10}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/loja/produto/201/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":10}"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":201,\"estoque\":10}", true));
        mvc.perform(put("/loja/produto/201/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":15}"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":201,\"estoque\":25}", true));
        mvc.perform(get("/loja/produto/201/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":201,\"estoque\":25}", true));
    }

    @Test
    void entradaEmProdutoInexistenteRetorna404() throws Exception {
        mvc.perform(put("/loja/produto/999997/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":10}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void entradaRejeitaQuantidadeAusenteOuInvalidaSemAlterarEstoque() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":202,\"preco\":10}"))
                .andExpect(status().isCreated());
        for (String body : new String[]{"{}", "{\"quantidade\":null}", "{\"quantidade\":\"10\"}", "{\"quantidade\":1.5}",
                "{\"quantidade\":2147483648}", "{\"quantidade\":0}", "{\"quantidade\":-5}", "[]", "{"}) {
            mvc.perform(put("/loja/produto/202/entrada").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        mvc.perform(put("/loja/produto/202/entrada").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
        mvc.perform(put("/loja/produto/abc/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":10}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/loja/produto/202/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":202,\"estoque\":0}", true));
    }

    @Test
    void documentaEntradaNoOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/loja/produto/{codigo}/entrada'].put.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/loja/produto/{codigo}/entrada'].put.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/loja/produto/{codigo}/entrada'].put.responses['404']").exists());
    }

    @Test
    void saidaSubtraiDoEstoqueAtual() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":301,\"preco\":10}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/loja/produto/301/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":15}"))
                .andExpect(status().isOk());
        mvc.perform(put("/loja/produto/301/saida").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":10}"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":301,\"estoque\":5}", true));
        mvc.perform(put("/loja/produto/301/saida").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":5}"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":301,\"estoque\":0}", true));
        mvc.perform(get("/loja/produto/301/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":301,\"estoque\":0}", true));
    }

    @Test
    void saidaEmProdutoInexistenteRetorna404() throws Exception {
        mvc.perform(put("/loja/produto/999996/saida").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":10}"))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void saidaRejeitaQuantidadeAusenteOuInvalidaSemAlterarEstoque() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":302,\"preco\":10}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/loja/produto/302/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":10}"))
                .andExpect(status().isOk());
        for (String body : new String[]{"{}", "{\"quantidade\":null}", "{\"quantidade\":\"5\"}", "{\"quantidade\":1.5}",
                "{\"quantidade\":2147483648}", "{\"quantidade\":0}", "{\"quantidade\":-5}", "[]", "{"}) {
            mvc.perform(put("/loja/produto/302/saida").contentType(MediaType.APPLICATION_JSON).content(body))
                    .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        }
        mvc.perform(put("/loja/produto/302/saida").contentType(MediaType.APPLICATION_JSON)).andExpect(status().isBadRequest());
        mvc.perform(put("/loja/produto/abc/saida").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":5}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/loja/produto/302/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":302,\"estoque\":10}", true));
    }

    @Test
    void saidaMaiorQueOEstoqueRetorna409SemAlterarEstoque() throws Exception {
        String erro = "{\"erro\":\"Estoque insuficiente para o produto 303\"}";
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":303,\"preco\":10}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/loja/produto/303/saida").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":1}"))
                .andExpect(status().isConflict()).andExpect(content().json(erro, true));
        mvc.perform(put("/loja/produto/303/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":5}"))
                .andExpect(status().isOk());
        mvc.perform(put("/loja/produto/303/saida").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":6}"))
                .andExpect(status().isConflict()).andExpect(content().json(erro, true));
        mvc.perform(get("/loja/produto/303/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":303,\"estoque\":5}", true));
    }

    @Test
    void saidaDeTodoOEstoqueZeraERejeitaNovaSaida() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":304,\"preco\":10}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/loja/produto/304/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":3}"))
                .andExpect(status().isOk());
        mvc.perform(put("/loja/produto/304/saida").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":3}"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":304,\"estoque\":0}", true));
        mvc.perform(put("/loja/produto/304/saida").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":2147483647}"))
                .andExpect(status().isConflict()).andExpect(content().json("{\"erro\":\"Estoque insuficiente para o produto 304\"}", true));
        mvc.perform(get("/loja/produto/304/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":304,\"estoque\":0}", true));
    }

    @Test
    void cadastroComEstoqueInicialRetornaEPersisteOEstoque() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":4701,\"preco\":59.90,\"tipo\":\"NORMAL\",\"estoque\":20}"))
                .andExpect(status().isCreated())
                .andExpect(content().json("{\"codigo\":4701,\"preco\":59.90,\"estoque\":20,\"tipo\":\"NORMAL\"}", true));
        mvc.perform(get("/loja/produto/4701/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":4701,\"estoque\":20}", true));
    }

    @Test
    void cadastroSemEstoqueInicialComecaComZero() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":4702,\"preco\":59.90,\"tipo\":\"NORMAL\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.estoque").value(0));
        mvc.perform(get("/loja/produto/4702/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":4702,\"estoque\":0}", true));
    }

    @Test
    void cadastroRejeitaEstoqueInicialNegativoSemCadastrar() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON)
                .content("{\"codigo\":4703,\"preco\":59.90,\"tipo\":\"NORMAL\",\"estoque\":-1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/loja/produto/4703/estoque")).andExpect(status().isNotFound());
    }

    @Test
    void cadastroRejeitaPrecoNegativo() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":501,\"preco\":-1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/loja/produto/501/estoque")).andExpect(status().isNotFound());
    }

    @Test
    void entradaQueEstouraOLimiteDoEstoqueRetorna400SemAlterarEstoque() throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content("{\"codigo\":502,\"preco\":1}"))
                .andExpect(status().isCreated());
        mvc.perform(put("/loja/produto/502/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":2147483647}"))
                .andExpect(status().isOk());
        mvc.perform(put("/loja/produto/502/entrada").contentType(MediaType.APPLICATION_JSON).content("{\"quantidade\":1}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/loja/produto/502/estoque"))
                .andExpect(status().isOk()).andExpect(content().json("{\"codigo\":502,\"estoque\":2147483647}", true));
    }

    @Test
    void documentaSaidaNoOpenApi() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/loja/produto/{codigo}/saida'].put.description").value(org.hamcrest.Matchers.containsString("negativo")))
                .andExpect(jsonPath("$.paths['/loja/produto/{codigo}/saida'].put.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/loja/produto/{codigo}/saida'].put.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/loja/produto/{codigo}/saida'].put.responses['404']").exists());
    }
}
