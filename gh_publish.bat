@echo off
"C:\Program Files\GitHub CLI\gh.exe" release create v3.4.0 "C:\Users\juanc\FinanzasApp\app\build\outputs\apk\release\app-release.apk" --repo MatthTorres/spendly --draft --title "v3.4.0 - Importar gastos desde tu hoja de calculo" --notes "Nueva funcion: importa gastos existentes desde Excel o Google Sheets.

- Boton Importar hoja de calculo en la lista de gastos (elige un CSV desde el selector de archivos del sistema).
- Deteccion automatica de columnas por encabezados en espanol, ingles y portugues: fecha, hora, nombre, tipo y monto.
- Dialogo de mapeo con 5 selectores para corregir cualquier columna antes de importar (la de monto es obligatoria).
- Compatible con el CSV que exporta la app y con hojas propias: separador ; , o tabulador, codificacion UTF-8 o Windows-1252, montos 1.234,56 / 1,234.56 / $12.50, fechas dd/mm/aaaa o aaaa-mm-dd.
- Salta la fila TOTAL, las filas vacias y las invalidas; los tipos nuevos se agregan a tus chips.
- No duplica: si importas el mismo archivo otra vez, lo detecta y lo informa.
- 16 pruebas unitarias nuevas para el lector CSV (22 en total)." > C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
"C:\Program Files\GitHub CLI\gh.exe" release edit v3.4.0 --repo MatthTorres/spendly --draft=false >> C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
