@echo off
"C:\Program Files\GitHub CLI\gh.exe" release create v3.4.1 "C:\Users\juanc\FinanzasApp\app\build\outputs\apk\release\app-release.apk" --repo MatthTorres/spendly --draft --title "v3.4.1 - OCR: lee el total real, no el NIT" --notes "Correccion del lector OCR de facturas reportada con una factura real (Calzamoda).

- Antes tomaba el NIT (98.322.345-4) como monto; ahora excluye lineas de identificacion: NIT, CUIT, DNI, CIF, RFC, resolucion, referencias y factura No., ademas de numeros con digito verificador (ej. 98.322.345-4).
- Se excluye SUBTOTAL de las palabras clave (contiene total) y el total va al final.
- Nuevo orden de prioridad: lineas con palabra clave (total/importe/a pagar) > numeros con decimales explicitos (110,000.00) > cualquier numero con separador de miles.
- Fecha: si el anio sale muy en el futuro (error tipico de OCR: 2028 en vez de 2026) se conserva dia/mes con el anio actual.
-6 pruebas unitarias nuevas con el texto de la factura real (28 en total)." > C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
"C:\Program Files\GitHub CLI\gh.exe" release edit v3.4.1 --repo MatthTorres/spendly --draft=false >> C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
