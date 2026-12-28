@echo off
"C:\Program Files\GitHub CLI\gh.exe" release create v3.6.1 "C:\Users\juanc\FinanzasApp\app\build\outputs\apk\release\app-release.apk" --repo MatthTorres/spendly --draft --title "v3.6.1 - OCR para facturas electronicas colombianas" --notes "Ajustes del lector OCR con dos facturas electronicas reales (Benavides y Dollar City).

- Montos sin decimales con punto de miles: TOTAL40.800 se lee como40800 (formato COP), ademas de1.234,56 /1,234.56 / $12.50.
- Varias lineas con total en el mismo ticket: con la misma fuerza gana el mayor (TOTAL42000 le gana a Total:2000); SUBTOTAL sigue excluido.
- N.I.T. con puntos entre letras (N.I.T.900.823...) ahora se reconoce como linea de identificacion; tambien RIF.
- Nuevas lineas debiles que no son el total: TOTAL PAGADO, ABONO, VUELTO.
- Ya funcionaba y quedo cubierto con pruebas: nombre en la primera linea (BENAVIDES AMAYA S.A.S, Dollarcity), FECHA EMISION, y fechas de resolucion/vencimiento ignoradas.
-37 pruebas unitarias en total." > C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
"C:\Program Files\GitHub CLI\gh.exe" release edit v3.6.1 --repo MatthTorres/spendly --draft=false >> C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
