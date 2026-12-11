# API REST de Gestión de Clientes y Usuarios (Spring Boot)

Servicio backend desarrollado con **Spring Boot** que implementa un CRUD completo para la administración de clientes y usuarios, con autenticación basada en **JWT (HS256)**, autorización por roles y persistencia en **PostgreSQL**.

---

## 🛠️ Stack Tecnológico

* **Lenguaje y Framework:** Java 25, Spring Boot 4.1.2
* **Web y Seguridad:** Spring Web MVC, Spring Security, OAuth2 Resource Server (JWT)
* **Datos y Persistencia:** Spring Data JPA / Hibernate, PostgreSQL
* **Pruebas y Utilidades:** H2 (en memoria), Maven, Lombok

---

## 📋 Prerrequisitos

Antes de ejecutar el proyecto, verifica que cuentas con:

1. **JDK 25**
2. **PostgreSQL** (corriendo en el puerto `5432`)
3. **Maven 3.9+** (o usar el Maven Wrapper `./mvnw` incluido en el proyecto)

Comprueba tu entorno en la terminal:

```powershell
java -version
.\mvnw.cmd -v
```

---

## 🚀 Instalación y Configuración

1. **Clonar el repositorio:**

```bash
git clone [https://github.com/Chiliswilis/Crud-Spring-Boot.git](https://github.com/Chiliswilis/Crud-Spring-Boot.git)
cd Crud-Spring-Boot
```

2. **Crear la base de datos en PostgreSQL:**

```sql
CREATE DATABASE crudspringboot;
```

3. **Configurar variables de entorno (opcional en desarrollo):**
   Por defecto, `application.properties` apunta a `jdbc:postgresql://localhost:5432/crudspringboot` con usuario `postgres` y contraseña `admin`.

---

## 💻 Ejecución del Proyecto

### Entorno Local (Perfil `dev`)
Si no se especifica un perfil, el proyecto arranca automáticamente en modo `dev` con una clave JWT local y un usuario administrador inicial (`admin` / `Admin12345`).

```powershell
.\mvnw.cmd spring-boot:run
```

La API quedará escuchando en: `http://localhost:8081`

### Entorno de Producción (Perfil `prod`)
Para producción es obligatorio definir `JWT_SECRET` (mínimo 32 caracteres) y credenciales seguras mediante variables de entorno:

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
$env:DB_URL="jdbc:postgresql://localhost:5432/crudspringboot"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="tu-password-db"
$env:JWT_SECRET="tu-clave-secreta-minimo-32-caracteres"
$env:ADMIN_USERNAME="admin"
$env:ADMIN_PASSWORD="tu-password-admin"
.\mvnw.cmd spring-boot:run
```

---

## 🧪 Pruebas Automatizadas

La suite de tests corre de forma aislada utilizando **H2 en memoria** (no requiere PostgreSQL activo):

```powershell
.\mvnw.cmd test
```

---

## 🔐 Autenticación y Control de Acceso

La API opera sin estado (*stateless*). Al autenticarse en `/api/v0/auth/login`, el servidor retorna un token JWT que debe enviarse en las peticiones protegidas mediante el header:

```http
Authorization: Bearer <tu_token>
```

En cada solicitud se valida el estado actual del usuario en base de datos; si fue deshabilitado o eliminado, el acceso se revoca de inmediato.

* **Público:** Registro e inicio de sesión.
* **`ROLE_USER`:** Lectura de clientes y consulta de perfil propio.
* **`ROLE_ADMIN`:** Gestión total de clientes y administración de usuarios/roles.

---

## 📡 Resumen de Endpoints

### Autenticación (`/api/v0/auth`)
| Método | Ruta | Permiso | Acción |
| :--- | :--- | :--- | :--- |
| `POST` | `/register` | Público | Registrar cuenta (asigna `ROLE_USER`) |
| `POST` | `/login` | Público | Iniciar sesión y obtener JWT |
| `GET` | `/me` | Autenticado | Obtener datos del usuario en sesión |

### Clientes (`/api/v0/customers`)
| Método | Ruta | Permiso | Acción |
| :--- | :--- | :--- | :--- |
| `GET` | `/all` | `USER`, `ADMIN` | Listar todos los clientes |
| `GET` | `/{id}` | `USER`, `ADMIN` | Obtener cliente por ID |
| `POST` | `/create` | `ADMIN` | Registrar nuevo cliente |
| `PUT` | `/update/{id}` | `ADMIN` | Modificar datos de un cliente |
| `DELETE` | `/delete/{id}` | `ADMIN` | Eliminar cliente |

### Usuarios (`/api/v0/users`)
| Método | Ruta | Permiso | Acción |
| :--- | :--- | :--- | :--- |
| `GET` | `/all` | `ADMIN` | Listar usuarios registrados |
| `GET` | `/{id}` | `ADMIN` | Consultar usuario por ID |
| `PUT` | `/{id}/roles` | `ADMIN` | Actualizar roles asignados |
| `PATCH` | `/{id}/status` | `ADMIN` | Habilitar o deshabilitar cuenta |
| `DELETE` | `/delete/{id}` | `ADMIN` | Eliminar usuario |

---

## 📂 Arquitectura de Paquetes

* `config/` — Configuración de Spring Security, JWT e inicialización de datos.
* `controller/` — Controladores REST y mapeo de rutas.
* `dto/` — Objetos de transferencia para peticiones y respuestas.
* `exception/` — Excepciones personalizadas y manejador global de errores.
* `model/` — Entidades JPA.
* `repository/` — Interfaces de acceso a datos con Spring Data.
* `service/` — Lógica de negocio.
* `validation/` — Reglas de validación personalizadas (formato de usuario, email, contraseña, edad y roles).