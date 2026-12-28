@echo off
"C:\Program Files\GitHub CLI\gh.exe" release create v3.4.2 "C:\Users\juanc\FinanzasApp\app\build\outputs\apk\release\app-release.apk" --repo MatthTorres/spendly --draft --title "v3.4.2 - OCR preparado para facturas largas" --notes "Endurecimiento del lector OCR para todo tipo de facturas, incluidas las largas (electronicas y tickets con muchos items).

- Ranking de fuerza para elegir el total: total a pagar / total factura / importe total / gran total ganan sobre total comun; conteos y entregas (TOTAL ARTICULOS, unidades, CAMBIO, ENTREGADO, RECIBIDO) nunca se toman como el total.
- En facturas de60+ items el conteo de articulos ya no puede ganarle al total a pagar.
- Los numeros con digito verificador (NIT/CUIT) y las lineas de identificacion siguen excluidos.
- Fechas: se ignoran las de lineas de resolucion, vencimiento, expira, caducidad o validez; se queda con la fecha de emision.
-31 pruebas unitarias en total, con casos de factura larga, cambio y fechas multiples." > C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
"C:\Program Files\GitHub CLI\gh.exe" release edit v3.4.2 --repo MatthTorres/spendly --draft=false >> C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
