# PixelVault

Tienda de videojuegos físicos. Examen (Evaluación Final Transversal) de **DSY1104 Desarrollo Fullstack II**, Duoc UC.

**Equipo:** Jim Charles · Emanuel Reyes · Maximiliano Peral

| Pieza | Tecnología | Carpeta |
|---|---|---|
| Frontend | React 18 + Vite 5 + React Router 6 + Bootstrap 5.3 | [`frontend/`](frontend) |
| Backend | Spring Boot 3.5 (Java 17+) + Spring Security con JWT + JPA + Swagger | [`backend/`](backend) |
| Base de datos | MySQL 8.4 | contenedor Docker |
| Despliegue | AWS: front en S3, backend y MySQL en EC2 con Docker Compose | [`docs/DESPLIEGUE-AWS.md`](docs/DESPLIEGUE-AWS.md) |

## Ejecutar en el PC

Requiere Docker Desktop, JDK 17 o superior y Node.js 18 o superior.

```bash
# 1. Base de datos MySQL (puerto 3307)
cd backend
docker compose up -d

# 2. Backend en http://localhost:8080 (Swagger en http://localhost:8080/swagger-ui.html)
./mvnw spring-boot:run

# 3. Frontend en http://localhost:5173 (otra terminal)
cd frontend
npm install
npm run dev
```

Sin Docker, el backend también corre con una base en memoria: `./mvnw spring-boot:run -Dspring-boot.run.profiles=h2` (los datos se pierden al detenerlo).

Al arrancar con la base vacía, el backend carga los datos iniciales de `backend/src/main/resources/seed.json`: 15 productos, 6 categorías, 7 usuarios, 4 órdenes y 6 artículos del blog.

## Cómo se conectan

```text
Navegador ──(React, desde S3)──► fetch + JWT ──► API Spring Boot /api/** ──► MySQL
```

- El front llama a la API desde `frontend/src/data/api.js`. Las páginas usan `frontend/src/data/db.js`, que carga los datos que cada rol puede ver y envía cada cambio con POST, PUT o DELETE.
- El login (`POST /api/auth/login`) devuelve un **token JWT** que viaja en `Authorization: Bearer ...`. La API vuelve a revisar el usuario y su rol en cada petición.
- Las contraseñas se guardan cifradas con **BCrypt** y nunca salen de la API.

## Endpoints

La documentación completa está en Swagger: `http://localhost:8080/swagger-ui.html`. En producción Swagger está apagado.

| Recurso | GET | POST | PUT | DELETE |
|---|---|---|---|---|
| `/api/auth/login` · `/api/auth/registro` | — | Público | — | — |
| `/api/auth/me` · `/api/auth/clave` | Con sesión | — | Con sesión | — |
| `/api/productos` | Público | Admin, Operador | Admin, Operador | Admin, Operador |
| `/api/categorias` | Público | Admin | Admin | Admin (no si tiene productos) |
| `/api/blog` | Público | Admin, Editor | Admin, Editor | Admin, Editor |
| `/api/ordenes` | Cada rol ve lo suyo | Con sesión (compra) | Admin, Operador, Repartidor (flujo de estados) | Admin |
| `/api/usuarios` | Admin, Operador | Admin | Admin o el propio usuario | Admin |
| `/api/contactos` | Admin | Público (asigna ticket PVT) | Admin | Admin |
| `/api/movimientos` | Admin | Con sesión | Admin | Admin |

Reglas que valida el servidor:
- **Compra:** stock suficiente y precios tomados de la base de datos, en una sola transacción. El despacho cuesta $4.000.
- **Flujo de las órdenes:** sin saltos de estado y por rol. Para entregar un despacho se exige una foto. Solo el Administrador cancela, y al cancelar devuelve el stock.
- **Validaciones:** RUT con dígito verificador y correo único.

## Usuarios de prueba (en el PC)

| Usuario | Clave | Rol |
|---|---|---|
| Jim / Emanuel / Maximiliano | `admin` | Administrador |
| fernando | `operador` | Operador |
| adriana | `editor` | Editor |
| ilie | `repartidor` | Repartidor |
| francisco | `cliente` | Cliente (con 4 órdenes de ejemplo) |

En AWS las claves de prueba se reemplazan con `ADMIN_PASSWORD` y `DEMO_USER_PASSWORD` de `.env.prod`.

## Documentación

- [Despliegue en AWS paso a paso](docs/DESPLIEGUE-AWS.md)
- [ERS](docs/ERS_V2.md) · [Cambios del front (CF-01 a CF-21)](docs/CAMBIOS-FINALES.md)
- [Tablero Trello](https://trello.com/b/b9v2jK3p/pixel-vault)
