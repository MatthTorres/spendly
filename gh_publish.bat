@echo off
"C:\Program Files\GitHub CLI\gh.exe" release create v3.6.0 "C:\Users\juanc\FinanzasApp\app\build\outputs\apk\release\app-release.apk" --repo MatthTorres/spendly --draft --title "v3.6.0 - Elige el tipo de gasto al subir la foto" --notes "Al confirmar la foto de la factura aparece un selector para elegir el tipo de gasto (Servicios, Comida, Arriendo, etc.).

- Lista con todos tus tipos (incluidos los personalizados) y el actual preseleccionado.
- Al tocar uno se aplica al gasto y se resalta en los chips del formulario.
- Boton Cancelar para dejar el tipo como estaba.
- El selector aparece mientras el OCR sigue leyendo monto, fecha y nombre en segundo plano.
- Se agrego una proteccion por si la pantalla de anadir no esta abierta al volver de la camara." > C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
"C:\Program Files\GitHub CLI\gh.exe" release edit v3.6.0 --repo MatthTorres/spendly --draft=false >> C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
