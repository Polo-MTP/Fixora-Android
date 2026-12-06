"""Resumen de las pruebas y el lint para la página del workflow (ANDROID-73)."""

import glob
import re

RESULTADOS = "app/build/test-results/testDevDebugUnitTest/*.xml"
LINT = "app/build/reports/lint-results-devDebug.xml"

pruebas = fallas = errores = omitidas = 0
clases = 0
for archivo in glob.glob(RESULTADOS):
    encabezado = open(archivo, encoding="utf-8").read(4000)
    valores = re.search(
        r'tests="(\d+)".*?skipped="(\d+)".*?failures="(\d+)".*?errors="(\d+)"', encabezado, re.S
    )
    if valores:
        clases += 1
        pruebas += int(valores[1])
        omitidas += int(valores[2])
        fallas += int(valores[3])
        errores += int(valores[4])

try:
    lint = open(LINT, encoding="utf-8").read()
    lint_errores = str(lint.count('severity="Error"'))
    lint_avisos = str(lint.count('severity="Warning"'))
except FileNotFoundError:
    lint_errores = lint_avisos = "sin reporte"

estado = "Pasaron todas" if pruebas and not (fallas or errores) else "Revisar"
print("## Resultado de Android CI\n")
print("| | |")
print("| --- | --- |")
print(f"| Pruebas unitarias | {pruebas} en {clases} clases: {estado} |")
print(f"| Fallas y errores | {fallas + errores} |")
print(f"| Omitidas | {omitidas} |")
print(f"| Errores de lint | {lint_errores} |")
print(f"| Avisos de lint | {lint_avisos} |")
print("\nLos reportes completos están en el artefacto «reportes-pruebas-lint-y-cobertura».")
