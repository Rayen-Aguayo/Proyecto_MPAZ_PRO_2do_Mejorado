# Cambios para la pauta del EFT (DSY1105)

| Requisito de la pauta | Dónde está |
|---|---|
| Recuperación de contraseña | `RecuperarScreen`, `AuthViewModel.recuperarClave`, `POST /auth/recuperar` (auth-service) |
| Modificación de perfil | `PerfilScreen`, `AuthViewModel.actualizarPerfil`, `PUT /auth/perfil` (auth-service) |
| POO: herencia y polimorfismo | `PerfilRol` + `PerfilUtp/Docente/Estudiante`, `BaseViewModel`, `ErrorApp` |
| Excepciones específicas con mensaje en pantalla | `ErrorApp` y `comoErrorAuth()`; `AuthViewModel` las distingue con `when` |
| Pruebas unitarias en ViewModel / Repository (MockK) | `AuthViewModelTest`, `UsuarioRepositoryTest`, `UnidadRepositoryTest` |
| ViewModels y repositorios probables con mocks | Los 4 ViewModels reciben dependencias por constructor (`*.Factory`); pruebas en `UtpViewModelTest`, `DocenteViewModelTest`, `EstudianteViewModelTest`, `AprendizajeRepositoryTest` |
| Transiciones suaves de navegación | `AppNavGraph` (`enterTransition`, `exitTransition`, `popEnterTransition`, `popExitTransition`) |
| Medición del 80 % | `./gradlew jacocoTestReport` y `./gradlew verificarCobertura` |
| APK firmado + `.jks` + configuración en el repo | `mpaz-release.jks`, `keystore.properties`, `app/build.gradle.kts`, carpeta `release/` |
| README con endpoints, APK/.jks, Trello y commits | `README.md` (completar los enlaces `<usuario>`, `<repo>`, Trello) |

## Pendiente de tu lado
1. Abrir en Android Studio, sincronizar Gradle y ejecutar `./gradlew testDebugUnitTest jacocoTestReport`.
2. Revisar el porcentaje real de cobertura (informe HTML) y compararlo con el 80 %.
3. `./gradlew assembleRelease` y copiar el APK a `release/app-release.apk`.
4. Reconstruir el backend (`docker compose up -d --build`) para que incluya los endpoints nuevos.
5. Completar enlaces de GitHub y Trello en el README, y que cada integrante tenga commits propios.
