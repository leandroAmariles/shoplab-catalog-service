# catalog-service

Catálogo e inventario de ShopLab Helpdesk (LAB-113, ADR-0031): productos, categorías y vendedores de Olist en su propia
base `catalog`. Especificación en `shoplab-helpdesk/specs/LAB-113-catalog-service/`.

## API

| Ruta | Uso |
|---|---|
| `GET /api/catalog/products` | `page`, `size` (máx. 200), `category`, `query`, `inStock`; ordenado por `product_id` |
| `GET /api/catalog/products/{id}` | Ficha técnica, precio y stock |
| `GET /api/catalog/products/{id}/stock` | Stock y precio |
| `GET /api/catalog/categories` | Categorías en portugués e inglés |
| `POST /mcp` | Servidor MCP: `searchProducts` y `getProductDetails` (también `/mcp/sse` y `/mcp/messages`) |

Olist no tiene títulos de producto: `query` busca cada palabra en el ID y en la categoría (portugués o inglés). La
búsqueda semántica es de `retrieval-service` (LAB-34). El gateway solo publica `/api/catalog/**`; `/mcp` es interno.

Contrato: `openapi/catalog/v1/catalog-api.yaml` de `shoplab-contracts`.

## Datos

Flyway crea las tablas vacías. Los datos se copian desde la base del monolito con
`bash scripts/migrate-catalog.sh` de `shoplab-helpdesk`.

## Persistencia

El catálogo se lee con R2DBC (ADR-0041, LAB-140). Los adaptadores JDBC se conservan una release como vuelta atrás.

| Variable | Valor por defecto | Uso |
|---|---|---|
| `SHOPLAB_PERSISTENCE_MODE` | `r2dbc` | `r2dbc` o `jdbc` (`shoplab.persistence.mode`); otro valor impide arrancar |
| `R2DBC_URL` | `r2dbc:postgresql://localhost:5432/catalog` | Lecturas en modo `r2dbc` y readiness en los dos modos |
| `POSTGRES_URL` | `jdbc:postgresql://localhost:5432/catalog` | Flyway, y las lecturas en modo `jdbc` |
| `POSTGRES_USER`, `POSTGRES_PASSWORD` | `catalog` | Credenciales de las dos conexiones |
| `SERVICE_SCHEMA` | `catalog` | Esquema (`search_path` en R2DBC: el esquema y `public`) |

**Vuelta atrás**: `SHOPLAB_PERSISTENCE_MODE=jdbc` y reiniciar. No hay migraciones ni cambios de datos.

Readiness (`/actuator/health/readiness`) depende de `R2DBC_URL` en los dos modos y **no vigila el pool JDBC**: en modo
`jdbc` solo `/actuator/health` incluye el componente `db`.

## Construir

```bash
./mvnw verify   # necesita Docker y acceso a GitHub Packages (servidor `github-shoplab-contracts` en settings.xml)
GITHUB_TOKEN=... docker build --secret id=github_token,env=GITHUB_TOKEN -t catalog-service .
```

## Publicar y desplegar

El repositorio necesita la variable `DEPLOY_APP_ID` y los secretos `DEPLOY_APP_PRIVATE_KEY` y `RELEASE_PLEASE_TOKEN`.
No lleva autenticación hasta que exista el login (LAB-61).
