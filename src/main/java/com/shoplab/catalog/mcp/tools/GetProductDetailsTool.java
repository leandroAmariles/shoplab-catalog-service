package com.shoplab.catalog.mcp.tools;

import com.shoplab.catalog.application.GetProductDetailUseCase;
import com.shoplab.catalog.mcp.format.McpTextFormatter;
import com.shoplab.catalog.shared.exception.BusinessException;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
public class GetProductDetailsTool {

    private final GetProductDetailUseCase getProductDetailUseCase;
    private final McpTextFormatter formatter;

    public GetProductDetailsTool(GetProductDetailUseCase getProductDetailUseCase, McpTextFormatter formatter) {
        this.getProductDetailUseCase = getProductDetailUseCase;
        this.formatter = formatter;
    }

    public Map<String, Object> getDefinition() {
        return Map.of(
                "name", "getProductDetails",
                "description", 
                        "Obtiene la ficha técnica, dimensiones, peso, precio de referencia y "
                        + "disponibilidad exacta en stock de un producto por su product_id.",
                "inputSchema", Map.of(
                        "type", "object",
                        "properties", Map.of(
                                "product_id", Map.of("type", "string", "description", 
                                        "Identificador único alfanumérico del producto")
                        ),
                        "required", List.of("product_id")
                )
        );
    }

    public Mono<String> execute(Map<String, Object> arguments) {
        if (!(arguments.get("product_id") instanceof String productId) || productId.isBlank()) {
            return Mono.error(new IllegalArgumentException("Debe proporcionar un product_id válido."));
        }

        return Mono.defer(() -> getProductDetailUseCase.execute(productId))
                .map(formatter::formatProductDetail)
                // An unknown id is an answer for the agent, not a failure of the tool.
                .onErrorResume(BusinessException.class, ex -> Mono.just(
                        "No se encontró ningún producto con el identificador '" + productId + "' en el catálogo."));
    }
}
