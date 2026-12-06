# Proceso de liberación

Cómo se versiona, se libera, se entrega y, si hace falta, se revierte una versión de la app Android (rúbrica de la Unidad 4, «Proceso de liberación»).

**Responsable:** Misael Trejo Pérez · **Versiones publicadas:** [Releases de Fixora-Android](https://github.com/Polo-MTP/Fixora-Android/releases) · **Historial:** [CHANGELOG.md](../../CHANGELOG.md)

## Ramas

| Rama | Para qué |
| --- | --- |
| `develop` | Integración: cada tarea entra aquí por pull request con squash |
| `release/vX.Y.Z` | Prepara una versión: sube el número, cierra el changelog y se prueba |
| `main` | Lo liberado. Solo recibe ramas `release/*` y `hotfix/*` |
| `hotfix/ANDROID-NN-…` | Corrección urgente sobre lo que está en `main` |

Las reglas del repositorio exigen un pull request con una aprobación para `develop` y `main`, que se una con squash, y que pasen las revisiones de formato; además impiden el push forzado y el borrado. El workflow de formato rechaza que entre a `main` una rama que no sea `release/*` o `hotfix/*`.

## Versionado

Se usa [versionado semántico](https://semver.org/lang/es/): `MAYOR.MENOR.PARCHE`.

| Sube | Cuándo | Ejemplo |
| --- | --- | --- |
| **MAYOR** | Cambia algo que obliga a actualizar la API al mismo tiempo, o se rompe la compatibilidad con datos guardados | 1.4.2 → 2.0.0 |
| **MENOR** | Funciones nuevas que siguen funcionando con la API actual | 1.1.0 → 1.2.0 |
| **PARCHE** | Solo correcciones, sin funciones nuevas | 1.2.0 → 1.2.1 |

- La versión vive en **un solo lugar**: `fixora.version` en `gradle.properties`.
- El `versionCode` que pide Android se calcula de ella: `MAYOR × 10000 + MENOR × 100 + PARCHE`. Por ejemplo, 1.2.0 es 10200. Así siempre crece y nunca se desincroniza con el nombre.
- La variante `dev` agrega `-dev` al nombre (`1.2.0-dev`) y otro `applicationId`, para tenerla instalada junto a la de producción.
- Cada versión liberada lleva un **tag** `vX.Y.Z` en el commit de `main` y una **release** en GitHub con su changelog y el APK.

| Versión | Fecha | `versionCode` | Contenido |
| --- | --- | :---: | --- |
| 1.0.0 | 23 nov 2026 | 1 | Sprints 1 a 4 |
| 1.0.1 | 23 nov 2026 | 2 | API de producción y enlaces del portal |
| 1.1.0 | 28 nov 2026 | 3 | Sprint 5: chat, ajustes, cobro y reseñas |
| 1.2.0 | Por liberar | 10200 | Sprint 6, citas, correcciones de la simulación y rediseños |

Las versiones 1.0.0 a 1.1.0 usaban un `versionCode` escrito a mano (1, 2 y 3). Desde la 1.2.0 se calcula, y como 10200 es mayor que 3, la nueva versión se instala encima de las anteriores sin desinstalar.

## Checklist de liberación

Antes de unir la rama `release/vX.Y.Z` a `main`:

- [ ] `develop` tiene todo lo que entra en la versión y no hay pull requests a medias que deban ir.
- [ ] El workflow **Android CI** está en verde en la rama de release: pruebas unitarias, lint y compilación.
- [ ] Se ejecutaron los [casos de prueba](casos-de-prueba.md) en un celular y no hay ninguno en «Falló» sin defecto registrado.
- [ ] No hay defectos de severidad alta abiertos en el [registro de defectos](registro-de-defectos.md).
- [ ] `fixora.version` en `gradle.properties` tiene el número nuevo.
- [ ] En `CHANGELOG.md`, «Sin publicar» se renombró a `[X.Y.Z] - fecha`, tiene sus enlaces de comparación al final y se abrió una sección «Sin publicar» vacía.
- [ ] La versión de la API que necesita la app ya está desplegada en el servidor, con sus migraciones.
- [ ] Se compiló el APK de producción y se instaló en un celular para probar el inicio de sesión y una solicitud contra la API de producción.

## Pasos para liberar

1. Crear la rama desde `develop`: `git switch -c release/vX.Y.Z develop`.
2. Traer `main` a la rama (`git merge origin/main`). Como `main` recibe las versiones con squash, sin este paso el pull request mostraría conflictos con la versión anterior; si los hay, se queda lo de `develop`.
3. Cambiar `fixora.version` y cerrar la sección del changelog. Commit: `chore(release): vX.Y.Z (ANDROID-NN)`.
4. Abrir el pull request hacia `main` con el changelog de la versión en la descripción, revisar el checklist y unirlo con squash, como piden las reglas.
5. Crear el tag y la release sobre el commit de `main`:

   ```bash
   git switch main && git pull
   git tag -a vX.Y.Z -m "Fixora Android vX.Y.Z"
   git push origin vX.Y.Z
   gh release create vX.Y.Z --title "vX.Y.Z" --notes-file notas.md fixora-vX.Y.Z.apk
   ```

6. Regresar el cambio de versión y el changelog a `develop`, con una rama desde `develop` que traiga `main` (`git merge origin/main`) y su pull request.

En las versiones 1.0.0 a 1.1.0 el cambio de versión se quedó en `main` y nunca regresó a `develop`; por eso `develop` seguía diciendo «1.0». Los pasos 2 y 6 evitan que vuelva a pasar.

## Estrategia de despliegue

- **Cómo se entrega:** la app no está en Google Play. Se entrega el **APK de producción** adjunto a la release de GitHub, que se instala en los celulares de prueba y en el de la demostración. Cada pull request también deja un APK de dev como artefacto del CI.
- **Qué APK:** mientras no exista la llave de firma de release (ANDROID-39), se entrega el de la variante `prodProfile` (`./gradlew :app:assembleProdProfile`): es igual al de producción, optimizado, pero firmado con la llave de depuración para poder instalarlo. Cuando exista la llave, se cambia a `assembleProdRelease`.
- **Orden con la API:** primero se despliega la versión de la API que necesita la app (con sus migraciones) y después se entrega el APK. La API mantiene compatibles los endpoints que usa la versión anterior de la app, así que una app vieja sigue funcionando mientras se actualiza.
- **Comprobación después de instalar:** iniciar sesión como cliente y como técnico, abrir el mapa y crear una solicitud de prueba. Si algo falla, se aplica el rollback.

## Plan de rollback

Si una versión nueva falla después de entregarse:

| Situación | Qué se hace |
| --- | --- |
| La app falla, pero la API está bien | Se instala el APK de la versión anterior desde su release de GitHub. Como el `versionCode` de la anterior es menor, Android pide desinstalar antes; se desinstala, se instala la anterior y se vuelve a iniciar sesión. Los datos están en la API, así que no se pierde nada. |
| La falla está en el código | Se corrige en una rama `hotfix/ANDROID-NN-…` desde `main` y se libera como parche (`vX.Y.Z+1`), con el mismo checklist. Si la corrección tarda, se revierte el merge en `main` con `git revert -m 1 <commit>` y se libera la versión revertida como parche. |
| La falla viene de la API | Se revierte el despliegue de la API a la imagen anterior (ver el despliegue del servidor) y la app sigue igual. |

Se registra lo que pasó como defecto en el [registro de defectos](registro-de-defectos.md), con la versión afectada.
