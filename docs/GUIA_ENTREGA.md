# Guía de entrega (Evaluación Parcial 2 · DSY1105)

## 1. Antes de probar
1. Levantar el backend: `docker compose up -d --build` en `MPAZ-Backend/MPAZ-Backend`.
2. Crear dos usuarios por Postman o desde la app: un **DOCENTE** y un **ESTUDIANTE** (con curso `2° Básico A`), más uno **UTP**.
3. Como la base de datos local cambió (versión 3), **desinstalar la app del emulador** antes de ejecutarla.
4. Recorrido: UTP crea y autoriza una unidad → docente la asigna → estudiante resuelve desafíos y rinde la prueba → docente revisa el informe y escribe una observación.

## 2. Evidencia de Git (3.3.2)
Que cada integrante haga sus propios commits y pull requests. Ejemplo de reparto:

```
git checkout -b feat/api-clima          # Rayén
git add .
git commit -m "feat: tarjeta de clima con API externa Open-Meteo"
git push -u origin feat/api-clima       # abrir Pull Request a main y que lo revise Armando

git checkout -b test/pruebas-unitarias  # Armando
git commit -m "test: pruebas de clientes Retrofit con MockWebServer"
```

Ramas sugeridas: `feat/integracion-asignaciones`, `feat/integracion-evaluacion`, `feat/api-clima`, `test/pruebas-unitarias`, `docs/readme-trello`.

## 3. Trello (3.3.2)
Crear un tablero con columnas *Por hacer / En curso / En revisión / Hecho* y una tarjeta por cada indicador (IE 3.1.3, 3.1.4, 3.2.1, 3.3.1, 3.3.2) con responsable y fecha. Pegar el enlace en el README y sacar una captura para el informe.

## 4. Lista de revisión por indicador
- **3.1.3** Con el backend encendido: asignar una unidad, rendir una prueba y escribir una observación; revisar en Postman o en MySQL que los datos están en `bd_asignacion` y `bd_evaluacion`.
- **3.1.4** La tarjeta del clima aparece en el inicio del estudiante; apagar el WiFi y comprobar el mensaje de error con *Reintentar*.
- **3.2.1** `./gradlew testDebugUnitTest` en verde (capturar el reporte en `app/build/reports/tests`).
- **3.3.1** APK firmado generado con `assembleRelease`.
- **3.3.2** Enlaces a GitHub y Trello en el README, historial de commits de ambos.
