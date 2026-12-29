package com.shoplab.catalog.infrastructure.persistence;

/** The SQL that both persistence adapters share, so they cannot drift apart. */
public final class ProductSql {

    public static final String COLUMNS = """
            SELECT p.product_id, p.category_name, c.name_en, p.name_length, p.description_length,
                   p.photos_count, p.weight_g, p.length_cm, p.height_cm, p.width_cm,
                   p.reference_price, p.stock, p.updated_at
            """;

    public static final String FROM = """
            FROM products p
            LEFT JOIN product_categories c ON p.category_name = c.name
            """;

    public static final String ALL_CATEGORIES = "SELECT name, name_en FROM product_categories ORDER BY name ASC";

    private ProductSql() {
    }
}
