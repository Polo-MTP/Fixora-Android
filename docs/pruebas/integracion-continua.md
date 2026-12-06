# Integración continua

Automatización de pruebas de la app Android con GitHub Actions (rúbrica de la Unidad 4, «CI/CD o automatización de pruebas»).

**Responsable:** Misael Trejo Pérez · **Workflows:** [Actions de Fixora-Android](https://github.com/Polo-MTP/Fixora-Android/actions)

## Qué corre y cuándo

| Workflow | Cuándo corre | Qué revisa |
| --- | --- | --- |
| **Android CI** (`.github/workflows/android-ci.yml`) | En cada pull request hacia `develop` o `main`, y en cada cambio que entra a esas ramas | Pruebas unitarias, lint y compilación del APK de dev |
| **Conventional Commits** (`.github/workflows/conventional-commits.yml`) | En cada pull request | Nombre de la rama, título del PR y formato de los commits |

## Pasos de Android CI

1. Descarga el código y prepara Java 25 y Gradle, con la caché de Gradle entre ejecuciones.
2. **Pruebas unitarias:** `./gradlew :app:testDevDebugUnitTest`. Si una falla, el workflow se detiene y el PR queda en rojo.
3. **Lint:** `./gradlew :app:lintDevDebug`. Falla si hay errores de lint.
4. **Compilación:** `./gradlew :app:assembleDevDebug`.
5. **Resumen:** escribe en la página del workflow cuántas pruebas corrieron, cuántas fallaron y los errores y avisos de lint.
6. **Artefactos:** guarda los reportes HTML de pruebas y de lint (30 días) y el APK de dev (14 días).

Si llega otro commit al mismo PR, la ejecución anterior se cancela para no gastar tiempo en código viejo.

## Dónde ver la evidencia

- **En el pull request:** al final aparece la revisión «Pruebas, lint y compilación» en verde o en rojo.
- **En la pestaña Actions:** cada ejecución muestra la tabla de resumen y, abajo, los artefactos para descargar:
  - `reportes-pruebas-y-lint`: abre `reports/tests/testDevDebugUnitTest/index.html` para ver cada prueba con su resultado y `lint-results-devDebug.html` para el lint.
  - `apk-dev`: el APK del PR, listo para instalar en un celular de pruebas.

## Cómo correr lo mismo en local

```bash
export JAVA_HOME=<ruta del JDK 25, por ejemplo el de Android Studio>
./gradlew :app:testDevDebugUnitTest :app:lintDevDebug :app:assembleDevDebug
```

Los reportes quedan en `app/build/reports/`.
