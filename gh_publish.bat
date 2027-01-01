@echo off
"C:\Program Files\GitHub CLI\gh.exe" release create v3.7.0 "C:\Users\juanc\FinanzasApp\app\build\outputs\apk\release\app-release.apk" --repo MatthTorres/spendly --draft --title "v3.7.0 - Cargar foto de galeria + foto ilegible" --notes "Dos funciones nuevas y correcciones de OCR con facturas reales.

- Cargar foto existente: el boton de foto ahora pregunta si tomarla con la camara o elegirla de la galeria; la imagen se copia a Pictures/Spendly y sigue el mismo flujo (OCR + elegir tipo).
- Foto borrosa o ilegible: si el OCR no extrae nada, se mide la nitidez (varianza del laplaciano) y aparece Foto ilegible con opciones: Tomar otra foto / Cargar otra / Escribir a mano; si esta borrosa lo indica en el mensaje.
- Nombre pegado al NIT: D1 SAS NIT900... usa solo D1 SAS (ademas se recortan NIT/CUIT de 7+ digitos al final de la linea).
- Fecha pegada a la hora:26/12/202613:05 ya se lee (sin limite final de palabra).
- Se ignoran fechas de vigencia: Desde/Hasta/vigencia/vence (como las resoluciones DIAN).
-40 pruebas unitarias en total." > C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
"C:\Program Files\GitHub CLI\gh.exe" release edit v3.7.0 --repo MatthTorres/spendly --draft=false >> C:\Users\juanc\FinanzasApp\gh_upload.log 2>&1
