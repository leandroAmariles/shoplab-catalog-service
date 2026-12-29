package com.shoplab.catalog.mcp;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.shoplab.catalog.application.GetProductDetailUseCase;
import com.shoplab.catalog.application.GetProductsPageUseCase;
import com.shoplab.catalog.domain.ProductRepository;
import com.shoplab.catalog.mcp.format.McpTextFormatter;
import com.shoplab.catalog.mcp.tools.GetProductDetailsTool;
import com.shoplab.catalog.mcp.tools.SearchProductsTool;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** The MCP tools over a simulated port: what the agent reads for every outcome of a call. */
class McpToolsTest {

    private static final String SECRET_CAUSE = "password=hunter2 SELECT * FROM products";

    private final ProductRepository repository = mock(ProductRepository.class);
    private WebTestClient client;

    @BeforeEach
    void start() {
        McpTextFormatter formatter = new McpTextFormatter();
        client = WebTestClient.bindToController(new McpServerController(
                new SearchProductsTool(new GetProductsPageUseCase(repository), formatter),
                new GetProductDetailsTool(new GetProductDetailUseCase(repository), formatter))).build();
    }

    @Test
    void anUnknownProductIsAnAnswerAndNotAFailure() {
        when(repository.findById("zz")).thenReturn(Mono.empty());

        assertThat(call("getProductDetails", Map.of("product_id", "zz"))).containsEntry("isError", false)
                .extractingByKey("content").asString()
                .contains("No se encontró ningún producto con el identificador 'zz'");
    }

    @ParameterizedTest(name = "{0} without {1}")
    @CsvSource({"searchProducts,query", "search_products,query", "getProductDetails,product_id",
            "get_product_details,product_id"})
    void aMissingRequiredArgumentIsInvalid(String tool, String argument) {
        Map<String, Object> result = call(tool, Map.of());

        assertThat(result).containsEntry("isError", true);
        assertThat(result.get("content").toString()).contains("SLHD_CATALOG_00002", argument);
    }

    @Test
    void aFailureSignalledByThePortHidesItsCause() {
        DataAccessResourceFailureException failure = new DataAccessResourceFailureException(SECRET_CAUSE);
        when(repository.findProducts(anyLong(), anyInt(), any(), any(), any())).thenReturn(Flux.error(failure));
        when(repository.findById("a1")).thenReturn(Mono.error(failure));

        assertUnavailable(call("searchProducts", Map.of("query", "watches")));
        assertUnavailable(call("getProductDetails", Map.of("product_id", "a1")));
    }

    @Test
    void aFailureThrownByThePortHidesItsCauseToo() {
        DataAccessResourceFailureException failure = new DataAccessResourceFailureException(SECRET_CAUSE);
        when(repository.findProducts(anyLong(), anyInt(), any(), any(), any())).thenThrow(failure);
        when(repository.findById("a1")).thenThrow(failure);

        assertUnavailable(call("search_products", Map.of("query", "watches")));
        assertUnavailable(call("get_product_details", Map.of("product_id", "a1")));
    }

    @Test
    void listsTheSameToolDefinitions() {
        client.post().uri("/mcp").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("jsonrpc", "2.0", "id", "1", "method", "tools/list"))
                .exchange().expectStatus().isOk()
                .expectBody()
                .jsonPath("$.result.tools[*].name").isEqualTo(List.of("searchProducts", "getProductDetails"))
                .jsonPath("$.result.tools[0].inputSchema.required").isEqualTo(List.of("query"))
                .jsonPath("$.result.tools[0].inputSchema.properties.length()").isEqualTo(4)
                .jsonPath("$.result.tools[1].inputSchema.required").isEqualTo(List.of("product_id"))
                .jsonPath("$.result.tools[1].inputSchema.properties.length()").isEqualTo(1);
    }

    private static void assertUnavailable(Map<String, Object> result) {
        assertThat(result).containsEntry("isError", true);
        assertThat(result.get("content").toString())
                .contains("SLHD_CATALOG_00003")
                .doesNotContain("hunter2", "SELECT");
    }

    private Map<String, Object> call(String tool, Map<String, Object> arguments) {
        Map<String, Object> body = client.post().uri("/mcp").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("jsonrpc", "2.0", "id", "1", "method", "tools/call",
                        "params", Map.of("name", tool, "arguments", arguments)))
                .exchange().expectStatus().isOk()
                .expectBody(new ParameterizedTypeReference<Map<String, Object>>() { })
                .returnResult().getResponseBody();
        @SuppressWarnings("unchecked")
        Map<String, Object> result = (Map<String, Object>) body.get("result");
        return result;
    }
}
