package br.com.baozistore;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    private long criar(String rota, String json) throws Exception {
        String body = mvc.perform(post(rota).contentType(MediaType.APPLICATION_JSON).content(json))
            .andExpect(status().isCreated()).andExpect(header().exists("Location"))
            .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("id").asLong();
    }
    private long cliente() throws Exception {
        return criar("/clientes", """
            {"nome":"João","clienteDesde":"2026-11-26"}
            """);
    }
    private long produto(boolean disponivel) throws Exception {
        return criar("/produtos", "{\"nome\":\"Baozi de porco\",\"preco\":8.50,\"estoque\":" + disponivel + "}");
    }
    private String pedido(long clienteId, long produtoId, String quantidade) {
        return "{\"clienteId\":" + clienteId + ",\"produtoId\":" + produtoId + ",\"quantidade\":" + quantidade + "}";
    }

    @Test void cicloCompletoDasTresEntidades() throws Exception {
        long c = cliente(), p = produto(true);
        long ped = criar("/pedidos", pedido(c, p, "3"));
        for (String rota : new String[]{"/clientes", "/produtos", "/pedidos"}) {
            mvc.perform(get(rota)).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        }
        mvc.perform(get("/clientes/" + c)).andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("João"));
        mvc.perform(get("/produtos/" + p)).andExpect(status().isOk()).andExpect(jsonPath("$.preco").value(8.50));
        mvc.perform(get("/pedidos/" + ped)).andExpect(status().isOk())
            .andExpect(jsonPath("$.clienteId").value(c)).andExpect(jsonPath("$.produtoId").value(p))
            .andExpect(jsonPath("$.quantidade").value(3));
        mvc.perform(delete("/pedidos/" + ped)).andExpect(status().isNoContent()).andExpect(content().string(""));
        mvc.perform(delete("/clientes/" + c)).andExpect(status().isNoContent());
        mvc.perform(delete("/produtos/" + p)).andExpect(status().isNoContent());
        for (String rota : new String[]{"/clientes", "/produtos", "/pedidos"}) {
            mvc.perform(get(rota)).andExpect(status().isOk()).andExpect(content().json("[]"));
        }
    }

    @Test void protegeClienteEProdutoComPedidoVinculado() throws Exception {
        long c = cliente(), p = produto(true);
        criar("/pedidos", pedido(c, p, "3"));
        mvc.perform(delete("/clientes/" + c)).andExpect(status().isConflict());
        mvc.perform(delete("/produtos/" + p)).andExpect(status().isConflict());
        mvc.perform(get("/clientes/" + c)).andExpect(status().isOk());
        mvc.perform(get("/produtos/" + p)).andExpect(status().isOk());
    }

    @Test void rejeitaPedidoComClienteInexistente() throws Exception {
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(pedido(999999, produto(true), "3")))
            .andExpect(status().isNotFound());
    }
    @Test void rejeitaPedidoComProdutoInexistente() throws Exception {
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(pedido(cliente(), 999999, "3")))
            .andExpect(status().isNotFound());
    }
    @Test void rejeitaProdutoIndisponivel() throws Exception {
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(pedido(cliente(), produto(false), "3")))
            .andExpect(status().isConflict());
    }
    @Test void rejeitaQuantidadeZeroENegativa() throws Exception {
        long c = cliente(), p = produto(true);
        for (String qtd : new String[]{"0", "-1"}) {
            mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(pedido(c, p, qtd)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.quantidade").exists());
        }
    }
    @Test void rejeitaQuantidadeFracionada() throws Exception {
        mvc.perform(post("/pedidos").contentType(MediaType.APPLICATION_JSON).content(pedido(cliente(), produto(true), "1.5")))
            .andExpect(status().isBadRequest());
    }
    @Test void rejeitaCamposObrigatoriosAusentes() throws Exception {
        for (String rota : new String[]{"/clientes", "/produtos", "/pedidos"}) {
            mvc.perform(post(rota).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos").isNotEmpty());
        }
    }
    @Test void rejeitaNomeVazioEDataFutura() throws Exception {
        mvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"   \",\"clienteDesde\":\"2999-01-01\"}"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.campos.nome").exists())
            .andExpect(jsonPath("$.campos.clienteDesde").exists());
    }
    @Test void rejeitaPrecosInvalidos() throws Exception {
        for (String preco : new String[]{"0", "-1", "1.234"}) {
            mvc.perform(post("/produtos").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Baozi\",\"preco\":" + preco + ",\"estoque\":true}"))
                .andExpect(status().isBadRequest());
        }
    }
    @Test void consultaEExclusaoInexistentesRetornam404() throws Exception {
        for (String rota : new String[]{"/clientes/999999", "/produtos/999999", "/pedidos/999999"}) {
            mvc.perform(get(rota)).andExpect(status().isNotFound());
            mvc.perform(delete(rota)).andExpect(status().isNotFound());
        }
    }
    @Test void rejeitaJsonMalformadoEIdInvalido() throws Exception {
        mvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON).content("{invalido"))
            .andExpect(status().isBadRequest());
        mvc.perform(get("/clientes/abc")).andExpect(status().isBadRequest());
    }
    @Test void rejeitaCampoDesconhecido() throws Exception {
        mvc.perform(post("/clientes").contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Felipe\",\"clienteDesde\":\"2026-11-26\",\"campoInexistente\":true}"))
            .andExpect(status().isBadRequest());
    }
    @Test void rejeitaBooleanComoTexto() throws Exception {
        mvc.perform(post("/produtos").contentType(MediaType.APPLICATION_JSON)
            .content("{\"nome\":\"Baozi\",\"preco\":8.50,\"estoque\":\"true\"}"))
            .andExpect(status().isBadRequest());
    }
    @Test void idEnviadoPeloClienteNaoSobrescreveCadastro() throws Exception {
        long c = cliente();
        long novo = criar("/clientes", "{\"id\":" + c + ",\"nome\":\"Outro cliente\",\"clienteDesde\":\"2026-11-26\"}");
        org.junit.jupiter.api.Assertions.assertNotEquals(c, novo);
        mvc.perform(get("/clientes/" + c)).andExpect(status().isOk())
            .andExpect(jsonPath("$.nome").value("João"));
    }
}
