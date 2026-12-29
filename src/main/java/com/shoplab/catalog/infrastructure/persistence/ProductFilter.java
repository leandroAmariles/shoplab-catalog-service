package com.shoplab.catalog.infrastructure.persistence;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;

/**
 * The {@code WHERE} of a product search. Olist has no product titles: a word matches the product id or the category in
 * Portuguese or English. Every value of the request is a bind parameter, never part of the SQL.
 *
 * @param where  the clause, with one marker for each parameter
 * @param params the values of the markers, in order
 */
public record ProductFilter(String where, List<Object> params) {

    /** Longer searches add conditions without narrowing anything useful. */
    private static final int MAX_QUERY_WORDS = 8;

    /**
     * @param marker the marker of the parameter at a zero based position: each driver writes its own
     */
    public static ProductFilter of(String category, String query, Boolean inStock, IntFunction<String> marker) {
        StringBuilder where = new StringBuilder(" WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (category != null && !category.isBlank()) {
            where.append(" AND (p.category_name = ").append(bind(params, category, marker))
                    .append(" OR c.name_en = ").append(bind(params, category, marker)).append(')');
        }
        if (query != null && !query.isBlank()) {
            String[] words = query.trim().split("\\s+");
            for (int i = 0; i < Math.min(words.length, MAX_QUERY_WORDS); i++) {
                String pattern = "%" + escapeLike(words[i]) + "%";
                where.append(" AND (p.product_id ILIKE ").append(bind(params, pattern, marker))
                        .append(" OR p.category_name ILIKE ").append(bind(params, pattern, marker))
                        .append(" OR c.name_en ILIKE ").append(bind(params, pattern, marker)).append(')');
            }
        }
        if (Boolean.TRUE.equals(inStock)) {
            where.append(" AND p.stock > 0");
        }
        return new ProductFilter(where.toString(), List.copyOf(params));
    }

    private static String bind(List<Object> params, Object value, IntFunction<String> marker) {
        params.add(value);
        return marker.apply(params.size() - 1);
    }

    private static String escapeLike(String word) {
        return word.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
