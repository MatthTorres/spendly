@echo off
"C:\Program Files\GitHub CLI\gh.exe" release create v3.5.0 "C:\Users\juanc\FinanzasApp\app\build\outputs\apk\release\app-release.apk" --repo MatthTorres/spendly --draft --title "v3.5.0 - El OCR toma el nombre del lugar" --notes "Al tomar la foto de la factura, la app ahora tambien lee el nombre del comercio y lo pone en el campo Nombre o descripcion del gasto (solo si esta vacio).

- Toma la primera linea con letras del encabezado del ticket (el logo): CALZAMODA, Tienda Los Pinos, etc.
- Salta cabeceras: FACTURA/BOLETA/TICKET/NOTA, pagos, totales, cantidades, articulos, items, fechas, NIT/RUC/CUIT, resoluciones, redes y paginas web.
- Salta direcciones: calles, avenidas, carreras, colonias, barrios y lineas con #.
- Requiere al menos4 letras y que las letras dominen la linea para no capturar numeros ni NIT.
- Si ya escribiste un nombre a mano, no lo sobreescribe.
-33 pruebas unitarias en total." > C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
"C:\Program Files\GitHub CLI\gh.exe" release edit v3.5.0 --repo MatthTorres/spendly --draft=false >> C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
