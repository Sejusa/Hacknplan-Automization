# HacknPlan Feedback

App Android para apuntar feedback durante un playtest y convertirlo en tareas de HacknPlan.

## Instalar la app

Hace falta Android 8 o superior.

1. Desde el móvil, entra en GitHub con tu cuenta y descarga el `.apk` de la
   [última versión](https://github.com/Sejusa/Hacknplan-Automization/releases/latest). El repositorio es privado:
   si ves un error 404, pide acceso.
2. Abre el archivo descargado. Android te pedirá permiso para instalar apps desconocidas: acéptalo.
3. En la web de HacknPlan, crea tu propia API key en **tu avatar > Settings > API > Create**, con los permisos
   *Projects Read*, *Work Items Read* y *Work Items Write*. Cópiala en ese momento, porque solo se enseña una vez.
4. Pégala en la app y elige proyecto, tablero y categoría.

El proyecto de HacknPlan debe tener una etiqueta **Revisar** y una columna **Planned**. Si falta alguna, la app avisa.

**Actualizar:** instala el `.apk` nuevo encima, sin desinstalar. Se conservan la sesión y los borradores.

## Tu API key

- Cada persona usa la suya. No está en el código ni en el `.apk`, y no hay que compartirla con nadie.
- Se guarda cifrada en tu móvil, fuera de las copias de seguridad, y solo se envía por HTTPS a `api.hacknplan.com`.
- Si pierdes el móvil, revócala en HacknPlan, en **Settings > API > Revoke**.

## Desarrollo

Clona el repositorio, abre la carpeta en Android Studio (2026.2.3 o posterior), espera a que sincronice y pulsa Run.

Se trabaja con GitFlow: `main` solo tiene versiones estables y cada cambio sale de `develop` en su `feature/<nombre>`.

Tests: `./gradlew testDebugUnitTest` y, solo con un emulador, `./gradlew connectedDebugAndroidTest`. En un móvil,
este último desinstala la app al acabar y se pierden la sesión y los borradores.

### Sacar una versión

1. En `release/x.y.z`, sube `versionCode` y `versionName` en `app/build.gradle.kts`.
2. Genera el `.apk` con `./gradlew assembleRelease`, siempre en el mismo PC: la firma sale de su archivo
   `.android/debug.keystore`, en la carpeta del usuario. Con otra firma, todos tendrían que desinstalar la app.
3. Fusiona en `main` y en `develop`, crea la etiqueta `vx.y.z` y adjunta a la release de GitHub
   `app/build/outputs/apk/release/app-release.apk`.
