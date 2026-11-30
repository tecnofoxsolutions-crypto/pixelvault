# Despliegue de PixelVault en AWS (Learner Lab)

Es la guía del profesor ("Guía de despliegue PokéStore en AWS") con los nombres de PixelVault. El resultado:

| Pieza | Dónde corre |
|---|---|
| Front (React) | Bucket de **S3** con hosting de sitio estático |
| Backend (Spring Boot) | **EC2 t3.small**, contenedor `api` en el puerto 80 |
| MySQL 8.4 | Misma EC2, contenedor `mysql` sin puertos abiertos hacia afuera |

**Orden:** primero el backend, porque el front necesita la IP del backend al compilarse.

## 0. En el PC, antes de empezar

- Docker Desktop instalado y corriendo.
- Node.js 18 o superior.
- El repositorio subido a GitHub: `https://github.com/tecnofoxsolutions-crypto/pixelvault`.
- Revisar que `git status` no muestre `.env`, `.env.prod`, `.env.production`, `target/` ni `node_modules/`.

**Prueba de producción en el PC (opcional pero recomendada):**

```powershell
cd backend
Copy-Item .env.prod.example .env.prod
notepad .env.prod   # completar con valores de prueba; CORS_ORIGINS=http://localhost:5173
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d --build
```

Abrir `http://localhost/api/productos`: deben aparecer los 15 juegos. Para apagarlo: `docker compose -f docker-compose.prod.yml down`.

## 1. Learner Lab

1. AWS Academy → Módulos → Iniciar el Laboratorio → **Start Lab** y esperar el círculo verde.
2. Presionar **AWS** para abrir la consola. La región debe ser **N. Virginia (us-east-1)**.
3. **AWS Details → Download PEM**, que descarga `labsuser.pem`. En PowerShell, en la carpeta de la llave:

```powershell
icacls labsuser.pem /inheritance:r
icacls labsuser.pem /grant:r "$($env:USERNAME):(R)"
```

`labsuser.pem` nunca se sube a GitHub.

## 2. EC2 e IP elástica

**EC2 → Lanzar instancia:**

| Campo | Valor |
|---|---|
| Nombre | `pixelvault-api` |
| AMI | Amazon Linux 2023 |
| Tipo | `t3.small` |
| Par de claves | `vockey` |
| Almacenamiento | 20 GiB gp3 |
| Grupo de seguridad nuevo `pixelvault-sg` | SSH 22 desde **Mi IP** · HTTP 80 desde 0.0.0.0/0. Nada más: ni 3306 ni 8080 |

**IP fija:** Direcciones IP elásticas → Asignar → Acciones → Asociar a `pixelvault-api`. Anotarla: en esta guía aparece como `TU_IP`.

## 3. Nombre del bucket (antes de configurar el backend)

Elegir un nombre único en minúsculas, por ejemplo `pixelvault-duoc-2026`. La URL del front será:

```text
http://NOMBRE-BUCKET.s3-website-us-east-1.amazonaws.com
```

## 4. Backend y base de datos en la EC2

```powershell
ssh -i labsuser.pem ec2-user@TU_IP
```

**Instalar Docker, Git, Compose y 2 GB de swap:**

```bash
sudo dnf update -y
sudo dnf install -y docker git
sudo systemctl enable --now docker
sudo usermod -aG docker ec2-user
sudo mkdir -p /usr/local/lib/docker/cli-plugins
sudo curl -SL https://github.com/docker/compose/releases/latest/download/docker-compose-linux-x86_64 -o /usr/local/lib/docker/cli-plugins/docker-compose
sudo chmod +x /usr/local/lib/docker/cli-plugins/docker-compose
sudo dd if=/dev/zero of=/swapfile bs=128M count=16
sudo chmod 600 /swapfile && sudo mkswap /swapfile && sudo swapon /swapfile
echo '/swapfile swap swap defaults 0 0' | sudo tee -a /etc/fstab
exit
```

**Volver a entrar** por SSH (para que tome el grupo docker) y confirmar con `docker compose version`.

**Descargar el código y crear los secretos:**

```bash
git clone https://github.com/tecnofoxsolutions-crypto/pixelvault.git
cd pixelvault/backend
cp .env.prod.example .env.prod
openssl rand -base64 48      # copiar el resultado: es el JWT_SECRET
nano .env.prod
```

Valores de `.env.prod`:

| Variable | Valor |
|---|---|
| `DB_PASSWORD`, `MYSQL_ROOT_PASSWORD` | Dos contraseñas largas y distintas, sin el símbolo `$` |
| `JWT_SECRET` | Lo que generó `openssl` |
| `CORS_ORIGINS` | La URL del bucket del paso 3, sin `/` al final |
| `ADMIN_PASSWORD` | La clave de las cuentas Jim, Emanuel y Maximiliano en la nube |
| `DEMO_USER_PASSWORD` | La clave de fernando, adriana, ilie y francisco en la nube |
| `SWAGGER_ENABLED` | `false` |

Guardar con Ctrl+O y Enter, salir con Ctrl+X. Después:

```bash
chmod 600 .env.prod
docker build -t pixelvault-api .
docker compose -f docker-compose.prod.yml --env-file .env.prod up -d
docker compose -f docker-compose.prod.yml logs -f api   # esperar "Started PixelvaultApplication", salir con Ctrl+C
curl http://localhost/api/productos
```

Desde el navegador del PC, `http://TU_IP/api/productos` debe mostrar los juegos en JSON.

## 5. Front en S3 (desde el PC)

```powershell
cd frontend
Copy-Item .env.production.example .env.production
notepad .env.production      # VITE_API_URL=http://TU_IP/api
npm install
npm run build
```

En la consola de AWS:
1. **S3 → Crear bucket** con el nombre del paso 3, en us-east-1. Desmarcar **Bloquear todo el acceso público** y confirmar el aviso.
2. Abrir el bucket → **Propiedades → Alojamiento de sitios web estáticos → Editar**. Habilitarlo con documento de índice `index.html` y documento de error `index.html`, para que funcione recargar en rutas como `/carrito`.
3. **Permisos → Política del bucket** (cambiar NOMBRE-BUCKET):

```json
{
  "Version": "2012-10-17",
  "Statement": [
    { "Sid": "LecturaPublica", "Effect": "Allow", "Principal": "*",
      "Action": "s3:GetObject", "Resource": "arn:aws:s3:::NOMBRE-BUCKET/*" }
  ]
}
```

4. **Objetos → Cargar:** arrastrar el **contenido** de `frontend/dist/` (`index.html`, `assets/` e `img/`), no la carpeta `dist` completa.
5. Abrir la URL del paso 3.

## 6. Pruebas de punta a punta

- [ ] El inicio muestra los juegos y las categorías.
- [ ] Comprar sin sesión crea la cuenta y la orden aparece en Mis compras.
- [ ] El stock del juego comprado bajó.
- [ ] Como Administrador: crear, editar y eliminar un producto.
- [ ] Operador asigna repartidor → Repartidor inicia ruta y entrega con foto → el cliente ve la foto.
- [ ] Recargar en `/carrito` no da error.
- [ ] La consola del navegador (F12) no muestra errores de CORS.

Pruebas de seguridad (deben fallar):
- [ ] `http://TU_IP/api/usuarios` sin sesión responde **401**.
- [ ] `http://TU_IP/swagger-ui.html` responde **404**.
- [ ] `Test-NetConnection TU_IP -Port 3306` muestra `TcpTestSucceeded : False`.
- [ ] Jim con la clave `admin` **no** entra (en la nube vale `ADMIN_PASSWORD`).

## Día de la presentación

1. **Start Lab** y esperar el verde. La EC2 y los contenedores arrancan solos.
2. Esperar 1 a 2 minutos y abrir la URL del bucket.
3. Llevar `entrega/URL-PixelVault.txt` con la URL del front y de la API.

**Actualizar después de un cambio:**
- Backend: `git pull`, `docker build -t pixelvault-api .` y `docker compose ... up -d` en la EC2.
- Front: `npm run build`, vaciar el bucket y subir de nuevo el contenido de `dist/`.

## Problemas comunes

| Síntoma | Solución |
|---|---|
| El front dice "No se pudo conectar con la API" | Abrir `http://TU_IP/api/productos`. Si responde, revisar `VITE_API_URL`, recompilar y subir de nuevo |
| Error de CORS (F12) | `CORS_ORIGINS` debe ser exactamente la URL del bucket. Corregir `.env.prod` y volver a ejecutar `up -d` |
| S3 responde 403 | El bloqueo de acceso público sigue activo o la política tiene otro nombre de bucket |
| El contenedor `api` se reinicia una y otra vez | `docker compose -f docker-compose.prod.yml logs api` y revisar el swap con `free -h` |
| SSH: Connection timed out | Iniciar el lab y actualizar la regla del puerto 22 con Mi IP |
