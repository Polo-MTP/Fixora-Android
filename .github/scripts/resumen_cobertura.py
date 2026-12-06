"""Resumen de la cobertura de las pruebas unitarias por capa (ANDROID-74).

Lee el XML de Jacoco que genera `./gradlew :app:createDevDebugUnitTestCoverageReport` y escribe
una tabla en Markdown. Aparta el código que generan Hilt, Compose y Android (no lo escribe el
equipo) y separa las capas, porque las pantallas de Compose se prueban en el celular, no con
pruebas unitarias.
"""

import glob
import re
import sys
import xml.etree.ElementTree as ET

REPORTE = "app/build/reports/coverage/test/dev/debug/report.xml"

GENERADO = re.compile(
    r"(^|/|\$)(Hilt_|Dagger|R\$|R$|BuildConfig)|_(Factory|MembersInjector|HiltModules|"
    r"Impl_Factory|GeneratedInjector)|ComposableSingletons|_ComponentTreeDeps|hilt_aggregated_deps"
)


def capa(paquete: str, clase: str) -> str:
    nombre = clase.split("/")[-1]
    if "ViewModel" in nombre:
        return "ViewModels"
    if "/domain" in paquete:
        return "Reglas (domain)"
    if "/data" in paquete:
        return "Datos y red (data)"
    if "/designsystem" in paquete or "/core/ui" in paquete:
        return "Pantallas (Compose)"
    if "/core" in paquete:
        return "Núcleo (core)"
    if "/ui" in paquete or "/navigation" in paquete:
        return "Pantallas (Compose)"
    return "Otros"


def porcentaje(cubiertas: int, total: int) -> str:
    return f"{100 * cubiertas / total:.1f} %" if total else "—"


def main() -> int:
    archivos = glob.glob(REPORTE)
    if not archivos:
        print("No se encontró el reporte de cobertura.")
        return 0
    raiz = ET.parse(archivos[0]).getroot()

    capas: dict[str, list[int]] = {}
    total = [0, 0, 0, 0]
    for paquete in raiz.iter("package"):
        nombre_paquete = paquete.get("name", "")
        for clase in paquete.iter("class"):
            nombre_clase = clase.get("name", "")
            if GENERADO.search(nombre_clase):
                continue
            lineas = ramas = None
            for contador in clase.findall("counter"):
                if contador.get("type") == "LINE":
                    lineas = contador
                elif contador.get("type") == "BRANCH":
                    ramas = contador
            if lineas is None:
                continue
            valores = [
                int(lineas.get("covered")),
                int(lineas.get("covered")) + int(lineas.get("missed")),
                int(ramas.get("covered")) if ramas is not None else 0,
                int(ramas.get("covered")) + int(ramas.get("missed")) if ramas is not None else 0,
            ]
            datos = capas.setdefault(capa(nombre_paquete, nombre_clase), [0, 0, 0, 0])
            for i, valor in enumerate(valores):
                datos[i] += valor
                total[i] += valor

    orden = [
        "Reglas (domain)",
        "ViewModels",
        "Datos y red (data)",
        "Núcleo (core)",
        "Pantallas (Compose)",
        "Otros",
    ]
    print("## Cobertura de las pruebas unitarias\n")
    print("| Capa | Líneas | Cobertura de líneas | Cobertura de ramas |")
    print("| --- | ---: | ---: | ---: |")
    for nombre in orden:
        if nombre in capas:
            c = capas[nombre]
            print(f"| {nombre} | {c[1]} | {porcentaje(c[0], c[1])} | {porcentaje(c[2], c[3])} |")
    logica = [sum(capas.get(n, [0, 0, 0, 0])[i] for n in orden[:4]) for i in range(4)]
    print(
        f"| **Lógica (sin pantallas)** | **{logica[1]}** | **{porcentaje(logica[0], logica[1])}** "
        f"| **{porcentaje(logica[2], logica[3])}** |"
    )
    print(
        f"| **Total** | **{total[1]}** | **{porcentaje(total[0], total[1])}** "
        f"| **{porcentaje(total[2], total[3])}** |"
    )
    print(
        "\nNo cuenta el código que generan Hilt, Compose y Android. Las pantallas de Compose se "
        "revisan con los casos de prueba en el celular."
    )
    return 0


if __name__ == "__main__":
    sys.exit(main())
