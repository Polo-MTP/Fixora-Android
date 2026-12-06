# Cobertura de las pruebas

Cobertura de las pruebas unitarias de la app Android, medida con Jacoco (rúbrica de la Unidad 4, «Pruebas unitarias»).

**Responsable:** Misael Trejo Pérez · **Medición:** `develop` del 6 de diciembre de 2026, con 421 pruebas unitarias en 70 clases, todas pasando

## Resultado

| Capa | Qué contiene | Líneas | Cobertura de líneas | Cobertura de ramas |
| --- | --- | ---: | ---: | ---: |
| Reglas (domain) | Reglas de negocio: horarios, montos, estados, validaciones | 961 | **95.5 %** | 79.5 % |
| ViewModels | Estado y acciones de cada pantalla | 2,922 | **72.5 %** | 55.3 % |
| Datos y red (data) | Repositorios y llamadas a la API | 2,534 | **65.5 %** | 50.8 % |
| Núcleo (core) | Sesión, tokens, red y notificaciones | 510 | 28.4 % | 37.2 % |
| **Lógica (sin pantallas)** | Todo lo anterior | **6,927** | **69.9 %** | **56.4 %** |
| Pantallas (Compose) | Diseño de las pantallas y componentes visuales | 12,597 | 4.5 % | 5.0 % |
| **Total** | | **19,833** | **27.4 %** | **26.0 %** |

No se cuenta el código que generan Hilt, Compose y Android (fábricas, inyectores, `R`, `BuildConfig`), porque no lo escribe el equipo.

**Cómo leerlo:**
- Las pruebas unitarias se enfocan en la **lógica**: reglas, ViewModels y repositorios. Ahí la cobertura es de **69.9 %** de las líneas, y de **95.5 %** en las reglas de negocio, que es donde un error cuesta más (cobros, horarios de citas, estados del servicio).
- Las **pantallas de Compose** casi no tienen pruebas unitarias: son diseño y se revisan con los [casos de prueba](casos-de-prueba.md) en el celular. Por eso bajan el total al 27.4 %.

## Cobertura de la lógica por módulo

| Módulo | Líneas de lógica | Cobertura |
| --- | ---: | ---: |
| Mapa y búsqueda | 229 | 95.6 % |
| Emergencia | 65 | 93.8 % |
| Ficha del negocio | 205 | 91.7 % |
| Inicio | 128 | 91.4 % |
| Reseñas | 248 | 90.7 % |
| Notificaciones | 172 | 89.0 % |
| Formulario de solicitud y citas | 341 | 86.5 % |
| Agenda | 257 | 86.0 % |
| Historial | 301 | 84.7 % |
| Solicitudes y seguimiento | 927 | 83.6 % |
| Ingresos | 197 | 81.7 % |
| Servicios del proveedor | 122 | 81.1 % |
| Chat | 382 | 80.4 % |
| Disponibilidad (En línea) | 122 | 76.2 % |
| Empleados | 210 | 73.8 % |
| Pagos y adeudos | 424 | 71.5 % |
| Mi cuenta y direcciones | 591 | 70.6 % |
| Traslado (envío de ubicación) | 119 | 65.5 % |
| Reportes | 344 | 62.8 % |
| Estadísticas | 72 | 61.1 % |
| Portafolio y certificados | 299 | 56.2 % |
| Red (core) | 86 | 51.2 % |
| Inicio de sesión y registro | 348 | 40.8 % |
| Sesión (core) | 119 | 40.3 % |
| Notificaciones push (core) | 300 | 17.7 % |
| Perfil del técnico | 300 | 1.7 % |

**Huecos conocidos:**
- **Perfil del técnico** (foto, biografía y vehículo) no tiene pruebas de sus ViewModels.
- **Inicio de sesión y registro** tiene probadas las validaciones y la recuperación, pero no los ViewModels del login y del registro.
- **Notificaciones push** depende del servicio de Firebase y de Android, que no corren en pruebas unitarias; se revisa en el celular.

## Cómo se genera

La cobertura está activada para las compilaciones de debug (`enableUnitTestCoverage = true` en `app/build.gradle.kts`):

```bash
./gradlew :app:createDevDebugUnitTestCoverageReport
python3 .github/scripts/resumen_cobertura.py
```

- El reporte completo queda en `app/build/reports/coverage/test/dev/debug/index.html`, con cada clase y sus líneas cubiertas en verde y sin cubrir en rojo.
- El script imprime la tabla por capa de arriba.

En GitHub, el workflow **Android CI** lo genera en cada pull request: la tabla aparece en el resumen de la ejecución y el reporte HTML en el artefacto `reportes-pruebas-lint-y-cobertura` (ver [Integración continua](integracion-continua.md)).
