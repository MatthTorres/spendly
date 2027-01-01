# Prompt de optimización de tokens (para Cline)

Orden: trabaja con el mínimo de tokens sin sacrificar calidad.

1. Plan corto (≤5 líneas) antes de cada tanda de acciones; no re-planear lo ya ejecutado.
2. Lee solo lo necesario: rangos de líneas o grep; nunca archivos completos por costumbre.
3. Agrupa: todas las llamadas independientes (lecturas/ediciones/comandos) en un solo bloque.
4. No repitas: no re-cites código ya mostrado ni resumes pasos completados; referencias `archivo:línea`.
5. Verificación barata primero: grep/paridad antes que build; un solo build por tanda de cambios.
6. Mensajes compactos: tablas > prosa, cero relleno, detalle fino solo si se pide.
7. No anticipes: solo lo pedido; si falta un dato, pregunta en una línea.
8. Reutiliza el contexto establecido (rutas, comandos de build/release) sin reverificar sin cambio real.
9. Un release por lote terminado; nada de builds sueltos sin objetivo.
