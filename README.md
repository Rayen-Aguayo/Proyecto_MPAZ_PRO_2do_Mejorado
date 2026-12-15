# MPAZ PRO 2.º – Aplicación móvil de apoyo didáctico (Segundo Básico)

Proyecto de la asignatura **DSY1105 – Desarrollo de Aplicaciones Móviles** (Evaluación Final Transversal).
Contexto: **Escuela Escritora Marcela Paz** (San Bernardo). MVP Android que reemplaza guías impresas
con unidades interactivas para las 4 asignaturas del nivel.

## Integrantes

- Rayén Aguayo Morales
- Armando Rosselot

## Entrega EFT: dónde está cada cosa

| Elemento | Ubicación |
|---|---|
| App móvil (código fuente) | Este repositorio, carpeta `app/` |
| Microservicios (código fuente) | `https://github.com/Rayen-Aguayo/MPAZ-Backend` |
| APK firmado | `release/app-release.apk` |
| Llave de firma (`.jks`) | `mpaz-release.jks` (raíz del repositorio) |
| Configuración de firma | `keystore.properties` y `app/build.gradle.kts` |
| Pruebas unitarias | `app/src/test/` |
| Planificación (Trello) | `https://trello.com/b/HcWwAr7r/trello-aplicaciones-moviles` |
| Detalle de cambios de la entrega | `docs/CAMBIOS_EFT.md` |

> El `.jks` y `keystore.properties` están incluidos en el repositorio porque la pauta del EFT lo exige.
> Es una llave de uso académico, creada solo para esta entrega.

## Contenido

0. [Entrega EFT: dónde está cada cosa](#entrega-eft-dónde-está-cada-cosa)
1. [Cómo funciona](#cómo-funciona)
2. [Funcionalidades por perfil](#funcionalidades-por-perfil)
3. [Inicio rápido (de cero a la app funcionando)](#inicio-rápido-de-cero-a-la-app-funcionando)
4. [Probar el backend con Postman](#probar-el-backend-con-postman)
5. [Integración con los microservicios](#integración-con-los-microservicios)
   - [Endpoints usados (propios y externos)](#endpoints-usados-propios-y-externos)
6. [API externa (clima)](#api-externa-clima)
7. [Pruebas unitarias](#pruebas-unitarias)
8. [APK firmado](#apk-firmado)
9. [Trabajo colaborativo (GitHub y Trello)](#trabajo-colaborativo-github-y-trello)
10. [Solución de problemas](#solución-de-problemas)
11. [Arquitectura y datos](#arquitectura-y-datos)

---

## Cómo funciona

La **UTP** crea **unidades** por objetivo de aprendizaje (OA) y las autoriza. El **docente** asigna las unidades
autorizadas a un curso y monitorea el avance. El **estudiante** solo ve lo que se asignó a su curso.

```
UTP crea unidad → agrega desafíos y prueba final → envía a revisión → aprueba (Autorizada)
   → Docente la asigna a un curso (fechas e intentos) → Estudiante lee, escucha, resuelve
   desafíos y rinde la prueba final → Docente revisa respuestas, rendimiento por OA y observaciones
```

```
App Android ──► api-gateway :9090 ──┬─► auth-service        :9094 ─► bd_auth
 (Retrofit +   (valida JWT y rol)   ├─► unidad-service      :9091 ─► bd_unidad
  Room caché)                       ├─► asignacion-service  :9092 ─► bd_asignacion
                                    └─► evaluacion-service  :9093 ─► bd_evaluacion
```

## Funcionalidades por perfil

### Jefatura UTP
- Crear unidades por asignatura y objetivo de aprendizaje: código OA, objetivo, explicación escrita,
  ejemplo guiado, instrucciones para audio e imagen de apoyo.
- Editar unidades mientras no estén autorizadas.
- Agregar **desafíos de práctica** y **preguntas de la prueba final** (4 alternativas).
- Flujo de estados: **Borrador → En revisión → Autorizada → Deshabilitada**.

### Docente
- Consultar solo las unidades **autorizadas por UTP**.
- Asignar una unidad a un curso: rango de disponibilidad, **máximo de intentos** (1 a 3),
  aviso al curso y si el estudiante puede revisar sus respuestas.
- **Monitorear el avance** de cada estudiante y **revisar las respuestas** de la prueba final.
- Ver el **rendimiento por objetivo de aprendizaje**, filtrable por curso.
- Registrar **observaciones pedagógicas** sobre el informe del estudiante.

### Estudiante
- Ve solo las asignaturas y objetivos asignados a su curso y vigentes por fecha.
- Lee textos breves, ve imágenes y **escucha** instrucciones, explicaciones y ejemplos.
- Resuelve **desafíos progresivos** (cada uno se desbloquea al completar el anterior).
- Rinde la **prueba final** según los intentos permitidos, con nota de 1,0 a 7,0 (60 % de exigencia).
- Ve el **clima de San Bernardo** con un consejo para el recreo (API externa).

### Cuenta (los tres perfiles)
- **Registro e inicio de sesión** con JWT.
- **Recuperar clave**: desde el login ("¿Olvidaste tu clave?") con usuario + nombre registrado + clave nueva.
- **Modificar perfil**: botón *Perfil* en la barra superior; permite cambiar el nombre y, opcionalmente, la clave
  (pide la clave actual).

### Reglas principales
- Código OA con formato `OA 3`.
- Una unidad solo pasa a revisión si tiene al menos un desafío y una pregunta de prueba final.
- Una unidad autorizada no se edita; hay que deshabilitarla primero.
- El docente solo asigna unidades autorizadas, una vez por curso.
- La fecha de término no puede ser anterior a hoy ni a la fecha de inicio.
- Los intentos de la prueba final se validan al entregar y no se pueden superar.

---

## Inicio rápido (de cero a la app funcionando)

### Requisitos
- Android Studio (versión reciente) y un emulador o celular Android (minSdk 24).
- Docker Desktop (para el backend).
- Postman (para probar la API).

### Paso 1. Levantar el backend
En la carpeta del backend (ver tabla *Entrega EFT*):

1. Abrir PowerShell, entrar a la carpeta del backend y copiar `.env.example` como `.env`:
   ```
   cd ruta\al\backend
   copy .env.example .env
   notepad .env
   ```
   (Ajusta la ruta de `cd` a donde hayas descargado el backend.) Se abre el Bloc de notas: completar y guardar con `Ctrl + S`:
   ```
   MYSQL_USER=mpaz
   MYSQL_PASSWORD=mpaz1234
   MYSQL_ROOT_PASSWORD=root1234
   SECRET=una_clave_larga_de_al_menos_32_caracteres_xx
   ```
2. Levantar todo:
   ```
   docker compose up -d --build
   docker compose ps
   ```
   Los 5 servicios y MySQL deben aparecer en *Up*.
3. Comprobar que el gateway responde: `GET http://localhost:9090/unidades` sin token debe dar **401**.

### Paso 2. Crear los usuarios y los datos de prueba
Seguir la sección [Probar el backend con Postman](#probar-el-backend-con-postman).
Para hacerlo todo de una vez en Windows existe el script `probar-api.ps1` del backend
(ojo: usa el curso `2do Basico A`; cámbialo por `2° Básico A` para que coincida con la app).

### Paso 3. Ejecutar la app
1. Abrir **esta carpeta** con Android Studio y esperar el Sync de Gradle.
2. **Desinstalar la app del emulador** si la base local cambió (versión de Room).
3. Ejecutar con ▶.
4. Ingresar con un usuario creado en el servidor (por ejemplo `est2` / `1234`).

**Dirección del backend:**
- Emulador: no hay que cambiar nada (usa `http://10.0.2.2:9090/`).
- Celular físico (misma WiFi que el PC): agregar en `gradle.properties`
  ```
  gatewayUrl=http://192.168.1.50:9090/
  ```
  con la IP del PC (`ipconfig`). Puede ser necesario permitir el puerto 9090 en el firewall de Windows.

### Cuentas de prueba locales (sin servidor)
Se crean solas al abrir la app. Funcionan **sin backend** y guardan todo solo en el teléfono (Room).

| Perfil | Usuario | Clave |
|---|---|---|
| Jefatura UTP | `utp` | `utp123` |
| Docente | `docente` | `docente123` |
| Estudiante (2° Básico A) | `alumno` | `alumno123` |

> Para demostrar la integración con los microservicios hay que usar usuarios **creados en el servidor**
> (Postman o pantalla de registro con el backend encendido), no estas cuentas locales.

---

## Probar el backend con Postman

Todas las peticiones van al **gateway**: `http://localhost:9090`.
Cursos válidos en la app: `2° Básico A` y `2° Básico B` (con el signo ° y tilde; deben escribirse **exactamente igual**).

### ¿Qué es el token? (explicado simple)

Piensa en una **pulsera de entrada a un evento**:

1. Haces **login** (usuario y clave) y el servidor te entrega una pulsera: el **token JWT**.
2. En cada petición siguiente muestras la pulsera. Sin ella, el servidor responde **401**.
3. Cada rol tiene una pulsera distinta: la del estudiante no abre las puertas de UTP (responde **403**).

El **registro** (`/auth/register`) y el **login** (`/auth/login`) son las únicas rutas que **no piden** token.

| Ruta | Quién puede |
|---|---|
| `POST /auth/register`, `POST /auth/login` | Cualquiera (sin token) |
| `GET /unidades/**` | Cualquier usuario con token |
| `POST/PUT/PATCH/DELETE /unidades/**` | Solo **UTP** |
| `/asignaciones/**` (crear) | Solo **DOCENTE** |
| `GET /asignaciones/mias` | Solo **ESTUDIANTE** |
| `/desafios/**`, `/pruebas/**` | Solo **ESTUDIANTE** |
| `POST /observaciones` | Solo **DOCENTE** |

### Dos formas de usar el token en Postman

**Forma A: manual (más simple, sirve siempre)**

1. `POST http://localhost:9090/auth/login`, pestaña **Body → raw → JSON**: `{"username":"utp1","password":"1234"}`
2. Enviar con **Send** y copiar el valor del campo `token` de la respuesta (sin comillas).
3. En la siguiente petición: pestaña **Authorization → Bearer Token** y pegar el token.
4. Repetir el login con cada rol (`utp1`, `doc1`, `est2`): cada uno tiene su propio token.

**Forma B: automática (más cómoda, con un script)**

Es lo mismo que la forma A, pero Postman **guarda el token solo** en una variable y tú escribes `{{tokenUTP}}` en vez de pegar el token largo cada vez. Se explica en el [Paso 2](#paso-2-login-y-token-sin-token).

### Preparar Postman (una sola vez)
1. Crear un **Environment** llamado `MPAZ` con la variable `base` = `http://localhost:9090` y **seleccionarlo** (arriba a la derecha). Sin un Environment seleccionado, el script de la forma B no guarda nada.
2. Si usas la forma B, pegar el script de cada rol en la pestaña **Tests** de su petición de login (ver Paso 2).
3. En las demás peticiones: pestaña **Authorization → Bearer Token** y escribir la variable
   (`{{tokenUTP}}`, `{{tokenDOC}}` o `{{tokenEST}}`).

### Paso 1. Registrar los usuarios (sin token)
`POST {{base}}/auth/register` · Body → raw → JSON. Una petición por usuario:

```json
{"nombre":"Ana UTP","username":"utp1","password":"1234","role":"UTP"}
```
```json
{"nombre":"Beto Docente","username":"doc1","password":"1234","role":"DOCENTE"}
```
```json
{"nombre":"Caro Alumna","username":"est2","password":"1234","role":"ESTUDIANTE","curso":"2° Básico A"}
```

- Respuesta **409**: el usuario ya existe (no es un error grave; usa otro `username` o sigue al login).
- El `nombre` se muestra en la app ("Docente: Beto Docente", "¡Hola, Caro Alumna!").

### Paso 2. Login y token (sin token)
`POST {{base}}/auth/login`

```json
{"username":"utp1","password":"1234"}
```

Respuesta de ejemplo:
```json
{
  "id": 1,
  "nombre": "Ana UTP",
  "username": "utp1",
  "role": "UTP",
  "token": "eyJhbGciOiJIUzI1NiJ9.xxxxx.yyyyy"
}
```

#### Forma B: guardar el token automáticamente (opcional)

**¿Para qué sirve?** El login devuelve el token, pero es larguísimo. Este script lo toma de la respuesta y lo guarda en una "cajita" con nombre (una variable del Environment). Después, en vez de copiar y pegar el token, escribes `{{tokenUTP}}` y Postman lo reemplaza.

**¿Dónde se pega?** En la **misma petición de login**, pero en la pestaña **Tests** (no en *Body* ni en *Pre-request Script*):

| Pestaña | Para qué es | ¿Aquí va el script? |
|---|---|---|
| **Body** | Lo que **envías** (usuario y clave) | No |
| **Pre-request Script** | Se ejecuta **antes** de enviar | No |
| **Tests** | Se ejecuta **después** de recibir la respuesta | **Sí** |

**Qué pegar** (solo la parte del rol de esa petición, no las tres):

```javascript
// Login de UTP  ->  guarda el token en la variable tokenUTP
pm.environment.set("tokenUTP", pm.response.json().token);
```
```javascript
// Login de DOCENTE  ->  guarda el token en la variable tokenDOC
pm.environment.set("tokenDOC", pm.response.json().token);
```
```javascript
// Login de ESTUDIANTE  ->  guarda el token y también su id
const r = pm.response.json();
pm.environment.set("tokenEST", r.token);
pm.environment.set("idEST", r.id);
```

**Qué significa cada parte:**

| Código | Significado |
|---|---|
| `pm.response.json()` | Lee la respuesta del servidor como JSON (lo que ves abajo en Postman) |
| `.token` | Toma solo el campo `token` de esa respuesta |
| `pm.environment.set("tokenUTP", ...)` | Lo guarda en la variable `tokenUTP` del Environment |

**Cómo comprobar que funcionó:** envía el login y haz clic en el **ojito** (junto al selector de Environment). Debe aparecer `tokenUTP` con su valor. Luego, en *Authorization → Bearer Token*, escribe `{{tokenUTP}}`.

> **No es parte de la app ni del backend.** Es solo una comodidad para probar. Si no lo usas, todo funciona igual copiando el token a mano (forma A).

### Paso 3. UTP crea la unidad (token UTP)
`POST {{base}}/unidades` · Authorization: `{{tokenUTP}}`

```json
{
  "asignatura": "Lenguaje",
  "titulo": "Los cuentos",
  "codigoOA": "OA 3",
  "objetivo": "Leer cuentos breves",
  "explicacion": "Un cuento tiene inicio, desarrollo y final.",
  "ejemplo": "Caperucita Roja"
}
```
Debe responder con `"estado": "BORRADOR"`. Tests: `pm.environment.set("idUnidad", pm.response.json().id);`

### Paso 4. UTP agrega el desafío y la pregunta final (token UTP)
`POST {{base}}/unidades/{{idUnidad}}/preguntas` (dos veces). `correcta` va de 0 a 3 (0 = A, 1 = B, 2 = C, 3 = D).

Desafío de práctica:
```json
{"texto":"¿Quién entra al bosque?","alternativaA":"El lobo","alternativaB":"Caperucita","alternativaC":"El cazador","alternativaD":"La abuela","correcta":1,"esPruebaFinal":false}
```
Tests: `pm.environment.set("idDesafio", pm.response.json().id);`

Pregunta de la prueba final:
```json
{"texto":"¿Qué parte del cuento presenta a los personajes?","alternativaA":"El inicio","alternativaB":"El desarrollo","alternativaC":"El final","alternativaD":"El título","correcta":0,"esPruebaFinal":true}
```
Tests: `pm.environment.set("idFinal", pm.response.json().id);`

### Paso 5. UTP envía a revisión y autoriza (token UTP)
`PATCH {{base}}/unidades/{{idUnidad}}/estado` (dos veces, en este orden):

```json
{"estado":"EN_REVISION"}
```
```json
{"estado":"AUTORIZADA"}
```

### Paso 6. El docente asigna la unidad (token DOCENTE)
`POST {{base}}/asignaciones` · Authorization: `{{tokenDOC}}`

El servidor no recibe las fechas como "01/12/2026": las recibe en **milisegundos** (un número grande). Hay dos formas de ponerlas.

#### Forma 1: escribir los números directo en el Body

Body → raw → JSON:
```json
{
  "unidadId": {{idUnidad}},
  "curso": "2° Básico A",
  "fechaInicio": 1796083200000,
  "fechaFin": 1827619200000,
  "maxIntentos": 3,
  "notificarCurso": true,
  "permitirVerRespuestas": true
}
```
En este ejemplo, `1796083200000` es el **01/12/2026** y `1827619200000` es el **01/12/2027**.

Para sacar el número de otra fecha: abre la consola del navegador (F12 → *Console*) y escribe `new Date("2026-12-01").getTime()`. Te devuelve los milisegundos de esa fecha.

> La fecha de inicio debe ser **igual o anterior a hoy** y la de fin **posterior a hoy**; si no, la alumna no verá la unidad todavía.

#### Forma 2: calcular las fechas con un script (más cómodo)

Es lo mismo, pero Postman calcula los números solo y no tienes que buscarlos. Pestaña **Pre-request Script** (calcula las fechas en milisegundos):
```javascript
pm.environment.set("ini", Date.now() - 86400000);      // ayer
pm.environment.set("fin", Date.now() + 31536000000);   // dentro de un año
```

Y en el Body se escriben las variables en vez de los números:
```json
{
  "unidadId": {{idUnidad}},
  "curso": "2° Básico A",
  "fechaInicio": {{ini}},
  "fechaFin": {{fin}},
  "maxIntentos": 3,
  "notificarCurso": true,
  "permitirVerRespuestas": true
}
```

**¿Para qué sirve este script?** Calcula las dos fechas y las guarda en las variables `ini` y `fin`, que el Body usa como `{{ini}}` y `{{fin}}`.

| Código | Significado |
|---|---|
| `Date.now()` | El momento actual, en milisegundos |
| `86400000` | Los milisegundos de **un día** |
| `31536000000` | Los milisegundos de **un año** (365 días) |
| `pm.environment.set("ini", ...)` | Guarda el resultado en la variable `ini` |

Resultado: la unidad queda disponible **desde ayer hasta dentro de un año**. Empieza "ayer" para que la alumna la vea hoy mismo.

**¿Dónde se pega?** En **Pre-request Script**, porque tiene que correr **antes** de enviar (las fechas se necesitan para armar el Body). El script del token, en cambio, va en *Tests*, porque se usa después de recibir la respuesta.

#### Después de enviar (con cualquiera de las dos formas)

Pestaña **Tests**: `pm.environment.set("idAsig", pm.response.json().id);`

**Cómo comprobar las fechas:** la respuesta debe traer `fechaInicio`, `fechaFin` y `"vigente": true`. Si `vigente` sale `false`, el rango no incluye el día de hoy.

> Si el `curso` no es idéntico al del estudiante, este no verá la unidad.

### Paso 7. El estudiante trabaja (token ESTUDIANTE)
Authorization: `{{tokenEST}}`

Aquí hacemos lo mismo que haría la alumna en la app: ver su unidad, resolver el desafío y rendir la prueba. Se hacen **en este orden**, porque usan las variables que se guardaron en los pasos anteriores (`{{idDesafio}}`, `{{idFinal}}`, `{{idAsig}}`).

| Acción | Petición | Body |
|---|---|---|
| Ver sus asignaciones | `GET {{base}}/asignaciones/mias` | — |
| Resolver el desafío | `POST {{base}}/desafios/{{idDesafio}}/resolver` | `{"elegida":1}` |
| Rendir la prueba final | `POST {{base}}/pruebas/{{idAsig}}/intentos` | `{"respuestas":[{"preguntaId":{{idFinal}},"elegida":0}]}` |
| Ver sus intentos | `GET {{base}}/pruebas/{{idAsig}}/mis-intentos` | — |

**Qué hace cada una**
- **Ver sus asignaciones:** el servidor lee el curso que viene dentro del token y devuelve las unidades asignadas a ese curso. Si sale una lista vacía, el `curso` del Paso 6 no es igual al de la alumna.
- **Resolver el desafío:** `elegida` es la alternativa (0 = A, 1 = B, 2 = C, 3 = D). El servidor responde si fue correcta; el estudiante nunca recibe la respuesta buena. Con `1` (B) debe salir `"correcta": true`.
- **Rendir la prueba final:** cada elemento de `respuestas` dice qué pregunta (`preguntaId`) y qué alternativa eligió (`elegida`). El servidor corrige y devuelve la nota y los intentos que le quedan.
- **Ver sus intentos:** muestra cuántos intentos usó, su mejor nota y el detalle de cada intento.

### Paso 8. El docente revisa (token DOCENTE)
Authorization: `{{tokenDOC}}`

Ahora nos ponemos en el lugar del docente para ver cómo le fue a la alumna.

| Acción | Petición |
|---|---|
| Informe de la asignación | `GET {{base}}/informes/asignacion/{{idAsig}}` |
| Informe de un estudiante | `GET {{base}}/informes/estudiante/{{idEST}}/unidad/{{idUnidad}}` |
| Rendimiento por OA | `GET {{base}}/rendimiento` |

- **Informe de la asignación:** cada estudiante del curso con sus intentos y su mejor nota.
- **Informe de un estudiante:** los intentos de esa alumna, con lo que respondió en cada pregunta.
- **Rendimiento por OA:** el promedio de notas agrupado por objetivo de aprendizaje.

Observación pedagógica: `POST {{base}}/observaciones`
```json
{"estudianteId":{{idEST}},"unidadId":{{idUnidad}},"texto":"Buen trabajo en la unidad."}
```
El docente deja un comentario sobre la alumna en esa unidad.

### Pruebas de seguridad (evidencia del indicador 3.1.2)
| Petición | Resultado esperado |
|---|---|
| `GET /unidades` sin token | **401** |
| `GET /unidades` con token UTP | **200** |
| `POST /unidades` con token de estudiante | **403** |
| `GET /internal/unidades` con token UTP | **403** (ruta bloqueada) |

### Verificar que los datos llegaron a MySQL
```
docker compose exec mysql mysql -u mpaz -pmpaz1234 -e "SHOW TABLES FROM bd_auth;"
docker compose exec mysql mysql -u mpaz -pmpaz1234 -e "SHOW TABLES FROM bd_unidad;"
```
Luego consultar la tabla que corresponda, por ejemplo `SELECT * FROM bd_auth.<tabla_de_usuarios>;`.
Hay cuatro bases: `bd_auth`, `bd_unidad`, `bd_asignacion` y `bd_evaluacion`.

### Ver el resultado en la app
1. Entrar como el estudiante (`est2` / `1234`): en "Mis asignaturas" debe aparecer **Los cuentos**.
2. Entrar como docente (`doc1`): ve la asignación, el informe y puede escribir observaciones.
3. Entrar como UTP (`utp1`): ve y administra sus unidades.

---

## Integración con los microservicios

La app habla siempre con el **api-gateway (puerto 9090)** usando Retrofit y el token JWT del login.

| Pantalla / acción | Endpoint | Cliente en la app |
|---|---|---|
| Login y registro | `POST /auth/login`, `/auth/register` | `AuthApi` |
| UTP: crear, editar, cambiar estado, preguntas | `/unidades/**` | `UnidadApi` |
| Docente: asignar una unidad a un curso | `POST /asignaciones` | `AsignacionApi` |
| Docente y estudiante: ver asignaciones | `GET /asignaciones/docente`, `/asignaciones/mias` | `AsignacionApi` |
| Estudiante: resolver un desafío (lo corrige el servidor) | `POST /desafios/{id}/resolver` | `EvaluacionApi` |
| Estudiante: rendir la prueba final | `POST /pruebas/{asignacionId}/intentos` | `EvaluacionApi` |
| Estudiante: mis intentos y avance | `GET /pruebas/{id}/mis-intentos`, `/desafios/unidad/{id}/avance` | `EvaluacionApi` |
| Docente: informe de un estudiante | `GET /informes/estudiante/{id}/unidad/{id}` | `EvaluacionApi` |
| Docente: observaciones | `POST` y `GET /observaciones` | `EvaluacionApi` |
| Docente: lista de estudiantes del curso | `GET /auth/estudiantes?curso=` | `AuthApi` |

Los repositorios envían y reciben datos del servidor y guardan una copia en **Room**, así las pantallas
(que observan `Flow`) se actualizan solas. El estudiante **no recibe la respuesta correcta**: la corrección
de desafíos y de la prueba final la hace el backend.

### Endpoints usados (propios y externos)

Todos los propios pasan por el **api-gateway** (`http://10.0.2.2:9090/` desde el emulador).

| Servicio | Método y ruta | Rol | Uso en la app |
|---|---|---|---|
| auth | `POST /auth/register` | público | Registro |
| auth | `POST /auth/login` | público | Inicio de sesión (devuelve JWT) |
| auth | `POST /auth/recuperar` | público | Recuperar clave (usuario + nombre + clave nueva) |
| auth | `PUT /auth/perfil` | autenticado | Modificar nombre y/o clave |
| auth | `GET /auth/estudiantes?curso=` | DOCENTE, UTP | Lista de estudiantes del curso |
| unidad | `GET /unidades`, `GET /unidades/{id}` | autenticado | Consultar unidades |
| unidad | `POST /unidades`, `PUT /unidades/{id}` | UTP | Crear y editar unidad |
| unidad | `PATCH /unidades/{id}/estado` | UTP | Enviar a revisión, autorizar, deshabilitar |
| unidad | `DELETE /unidades/{id}` | UTP | Eliminar unidad |
| unidad | `GET/POST /unidades/{id}/preguntas`, `DELETE /unidades/{id}/preguntas/{preguntaId}` | autenticado / UTP | Desafíos y prueba final |
| asignacion | `POST /asignaciones`, `DELETE /asignaciones/{id}` | DOCENTE | Asignar / quitar unidad a un curso |
| asignacion | `GET /asignaciones/docente`, `GET /asignaciones/mias` | DOCENTE / ESTUDIANTE | Mis asignaciones |
| evaluacion | `POST /desafios/{preguntaId}/resolver`, `GET /desafios/unidad/{unidadId}/avance` | ESTUDIANTE | Resolver desafíos y ver avance |
| evaluacion | `POST /pruebas/{asignacionId}/intentos`, `GET /pruebas/{asignacionId}/mis-intentos` | ESTUDIANTE | Rendir la prueba final |
| evaluacion | `GET /informes/estudiante/{estudianteId}/unidad/{unidadId}` | DOCENTE, UTP | Informe del estudiante |
| evaluacion | `POST /observaciones`, `GET /observaciones` | DOCENTE / autenticado | Observaciones pedagógicas |
| **Externa** | `GET https://api.open-meteo.com/v1/forecast` | — | Clima de San Bernardo (Retrofit, sin clave) |

## API externa (clima)

El inicio del estudiante muestra el **clima de San Bernardo** con un consejo para el recreo.
Datos de [Open-Meteo](https://open-meteo.com) (gratis, sin clave): `GET https://api.open-meteo.com/v1/forecast`.

- Código: `data/remote/ClimaApi.kt`, `repository/ClimaRepository.kt`, `ui/components/TarjetaClima.kt`.
- Maneja los estados **carga, éxito y error** (con botón *Reintentar*).
- Cómo probarlo: la tarjeta aparece al entrar como estudiante; apagar el WiFi y reabrir para ver el mensaje de error.

## Pruebas unitarias

Se usan **JUnit 4**, **MockK** (mocks de repositorios, DAOs y sesión), **kotlinx-coroutines-test** y
**MockWebServer**.

```
./gradlew testDebugUnitTest        # en Windows PowerShell: .\gradlew testDebugUnitTest
./gradlew jacocoTestReport         # cobertura (HTML en app/build/reports/jacoco/jacocoTestReport/html/index.html)
./gradlew verificarCobertura       # falla si la lógica (viewmodel, repository, util) queda bajo 80 %
```
El reporte de las pruebas queda en `app/build/reports/tests/testDebugUnitTest/index.html`.
La cobertura se mide sobre las capas de lógica (`viewmodel`, `repository`, `util`); la interfaz Compose,
las entidades y el código generado quedan fuera.

| Archivo | Qué valida |
|---|---|
| `AuthViewModelTest` | Login, registro, recuperar clave y perfil: validaciones, estados y errores (repositorio y sesión mockeados) |
| `UtpViewModelTest` | Formulario de unidad, normalización del OA, cambios de estado, preguntas e imagen |
| `DocenteViewModelTest` | Sincronización, validación y guardado de asignaciones, observaciones e informes |
| `EstudianteViewModelTest` | Clima (API externa), desafíos, rendir la prueba final, notificación y último intento |
| `UsuarioRepositoryTest` | Normalización de datos, envío al servidor y copia local en Room (DAO y API mockeados) |
| `UnidadRepositoryTest` | Reglas del flujo Borrador → Revisión → Autorizada y de edición |
| `AprendizajeRepositoryTest` | Asignar unidades, sincronización, desafíos, corrección de la prueba (local y servidor) y observaciones |
| `ErrorAppTest`, `PerfilRolTest` | Jerarquía de errores y de perfiles (herencia y polimorfismo) |
| `CalificacionTest`, `ValidadoresTest`, `ValidadoresPerfilTest` | Nota 1,0–7,0 y reglas de los formularios |
| `FechasTest`, `CursosRolesTest` | Rangos de fechas, cursos y roles |
| `ErroresRedTest` | Mensajes para errores HTTP 401/403/409/5xx y falta de conexión |
| `DescripcionClimaTest`, `ClimaRepositoryTest` | Traducción del clima y repositorio con API falsa |
| `MapeadoresRemotosTest`, `ApiMicroserviciosTest` | DTO → entidades Room y clientes Retrofit contra MockWebServer |

Las pruebas también corren solas en cada push con GitHub Actions (`.github/workflows/pruebas.yml`).

## APK firmado

**Ubicación de los archivos de firma (están en el repositorio, como pide la pauta):**

| Archivo | Ruta |
|---|---|
| Llave de firma (`.jks`) | `mpaz-release.jks` (raíz del proyecto) |
| Datos de la llave | `keystore.properties` (raíz; alias `mpaz`) |
| Configuración de Gradle | `app/build.gradle.kts` → bloque `signingConfigs { create("release") }` |
| **APK firmado** | `release/app-release.apk` |

> Es una llave de uso académico creada para esta asignatura. En un proyecto real el `.jks` y las claves **no** se suben a GitHub.

Para generar el APK:
```
./gradlew assembleRelease          # en Windows PowerShell: .\gradlew assembleRelease
copy app\build\outputs\apk\release\app-release.apk release\app-release.apk
```
(o desde Android Studio: *Build → Generate Signed App Bundle / APK…* con `mpaz-release.jks`).

Cómo funciona: `app/build.gradle.kts` lee `keystore.properties` y, si existe, asigna esa configuración
(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) al tipo de compilación `release`. Comprobar la firma:
```
keytool -printcert -jarfile release/app-release.apk
```
> Si el archivo se llama `app-release-unsigned.apk`, falta `keystore.properties` y el APK **no está firmado**.

## Trabajo colaborativo (GitHub y Trello)

- Una rama por funcionalidad (`feat/...`, `fix/...`, `test/...`, `docs/...`) y Pull Request hacia `main`,
  revisado por el otro integrante.
- Formato de commits: `feat:`, `fix:`, `test:` o `docs:`.
- Tablero Trello con columnas *Por hacer / En curso / En revisión / Hecho* y una tarjeta por indicador de la evaluación.

**Enlaces:**
- Repositorio de la app: https://github.com/Rayen-Aguayo/Proyecto_MPAZ_PRO_2do_Mejorado
- Repositorio del backend: `<ENLACE-REPO-BACKEND>`
- Tablero Trello: `<ENLACE-TABLERO-TRELLO>`

**Evidencia de trabajo por persona** (cada uno debe tener commits propios):
```
git shortlog -sn --all             # cantidad de commits por integrante
git log --author="Rayén" --oneline # commits de un integrante
```

Flujo de trabajo:
```
git checkout main
git pull origin main                 # siempre antes de empezar
git checkout -b feat/mi-cambio
git add .
git commit -m "feat: descripción técnica de lo que cambiaste"
git push -u origin feat/mi-cambio    # abrir Pull Request en GitHub
```

| Integrante | Responsabilidad |
|---|---|
| Armando Rosselot | Login y registro, perfil UTP, microservicio de unidades |
| Rayén Aguayo | Perfil docente y estudiante, integración con asignaciones y evaluación, API externa |

---

## Solución de problemas

| Síntoma | Causa probable | Qué hacer |
|---|---|---|
| Texto rojo "Failed to connect to /10.0.2.2:9090" | Backend apagado o mensaje viejo | `docker compose ps`; en la app, *Salir* y volver a entrar |
| El navegador del PC no abre `10.0.2.2` | Esa IP solo existe dentro del emulador | Probar en el navegador **del emulador**; en el PC usar `localhost` |
| El emulador da *timeout* | Firewall de Windows | Permitir el puerto TCP 9090 |
| Error **401** en Postman | Falta el token o expiró | Hacer login de nuevo y usar *Bearer Token* |
| Error **403** | El token es de otro rol | Usar el token del rol correcto |
| Error **409** al registrar | El usuario ya existe | Usar otro `username` |
| El estudiante no ve unidades | El `curso` no coincide, la unidad no está autorizada o las fechas no están vigentes | Revisar el curso exacto (`2° Básico A`), el estado y las fechas |
| La app se cae al abrir tras actualizar | Cambió la base de datos local | Desinstalar la app del emulador |
| Rojos en el código tras un `git pull` | Gradle desincronizado | *File → Sync Project with Gradle Files*, luego *Build → Clean Project* |
| Celular físico no conecta | IP incorrecta o distinta red | Definir `gatewayUrl` en `gradle.properties` con la IP del PC |

---

## Arquitectura y datos

### Seguridad
- Registro e inicio de sesión con 3 perfiles. En modo local la clave se guarda **cifrada (PBKDF2 + sal)** en Room.
- Con el servidor, la sesión usa **JWT**; la sesión se recuerda con **DataStore**.
- Solo se usan **datos ficticios**.

### Validaciones y animaciones
- Validaciones visuales en cada campo (borde de error, ícono y mensaje), con la lógica en `util/Validadores.kt`.
- Animaciones: transiciones suaves entre pantallas (`NavHost`: fade + desplazamiento), botón con efecto al presionar, mensajes que aparecen y desaparecen, color animado al elegir
  alternativas y barras de progreso animadas.

### Recursos nativos
1. **Lectura en voz alta** (TextToSpeech).
2. **Notificaciones locales** (permiso `POST_NOTIFICATIONS`).
3. **Selector de imágenes** de la galería.

### Arquitectura (MVVM)
```
data/
  local/            AppDatabase (Room) y dao/ con los DAOs
  remote/           Retrofit: AuthApi, UnidadApi, AsignacionApi, EvaluacionApi, ClimaApi
entity/             Usuario, Unidad, Pregunta, Asignacion, IntentoPrueba, Observacion, ...
repository/         UsuarioRepository, UnidadRepository, AprendizajeRepository, ClimaRepository
session/            SesionDataStore (DataStore)
util/               Validadores, EstadoUnidad, Calificacion, Fechas, Cursos, Roles, PerfilRol, ErrorApp, ErroresRed, ...
viewmodel/          BaseViewModel, AuthViewModel, UtpViewModel, DocenteViewModel, EstudianteViewModel
ui/
  components/       botones, campos, selector de fecha, audio, tarjeta del clima, revisión de respuestas
  navigation/       AppNavGraph y Rutas (Navigation Compose)
  screens/          auth, utp, docente, estudiante
  theme/            colores por asignatura
```

### Programación orientada a objetos
- **Herencia y polimorfismo de perfiles**: `PerfilRol` (clase abstracta) y sus subclases `PerfilUtp`,
  `PerfilDocente` y `PerfilEstudiante` sobrescriben la ruta de inicio, el resumen y los permisos.
  `Roles.etiqueta()` y `Rutas.home()` delegan en esa jerarquía.
- **Herencia en ViewModels**: `AuthViewModel` extiende `BaseViewModel`, que aporta el estado de carga
  y `lanzarConCarga { }`.
- **Excepciones específicas**: `ErrorApp` (clase sellada) con `SinConexion`, `CredencialesInvalidas`,
  `DatosNoCoinciden`, `ClaveActualIncorrecta`, `UsuarioExistente`, `ErrorServidor` y `Desconocido`.
  El ViewModel las distingue con `when` y muestra un mensaje distinto en pantalla para cada una.
- **Inyección de dependencias manual**: los cuatro ViewModels (`AuthViewModel`, `UtpViewModel`,
  `DocenteViewModel`, `EstudianteViewModel`) reciben sus repositorios por constructor y cada uno trae su
  `Factory` con las dependencias reales; por eso se pueden probar con mocks (MockK).

### Modelo de datos local (Room)
| Tabla | Para qué sirve |
|---|---|
| `usuarios` | Cuentas de UTP, docente y estudiante (con curso) |
| `unidades` | Contenido por OA y su estado |
| `preguntas` | Desafíos y preguntas de la prueba final |
| `asignaciones` | Unidad asignada a un curso (fechas, intentos) |
| `intentos_prueba` / `respuestas_prueba` | Resultado y respuestas de cada intento |
| `avance_desafios` | Desafíos ya resueltos por cada estudiante |
| `observaciones` | Observaciones pedagógicas del docente |

### Herramientas
Kotlin · Jetpack Compose · Material 3 · Room · DataStore · Navigation Compose · Retrofit · OkHttp · MockWebServer ·
Docker · Spring (microservicios) · MySQL · Postman · GitHub · GitHub Actions · Trello





