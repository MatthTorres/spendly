# 💰 Spendly

**App Android para anotar tus gastos diarios desde el celular.** Olvídate de la hoja de cálculo: registra en segundos cuánto gastaste, en qué y cuándo, con tu propio perfil y tus propios datos.

![API 24+](https://img.shields.io/badge/API-24%2B-brightgreen.svg)
![Versión](https://img.shields.io/badge/version-3.7.0-blue.svg)
![Licencia MIT](https://img.shields.io/badge/licencia-MIT-green.svg)

## ✨ Características

- **Registro e inicio de sesión** — crea tu cuenta directo en el celular.
- **Varios usuarios en un solo teléfono** — cada cuenta tiene su perfil, sus monedas y sus gastos **completamente separados**.
- **Perfil personalizable** — nombre de usuario, moneda (`USD`, `COP`, `MXN`, `$`, `€`), tema y tipo de gasto por defecto.
- **Tipos de gastos sugeridos** — ropa, mercado, celular, transporte, arriendo, mascota, cuidado personal, médico, viaje, inversión y más.
- **Formulario rápido** — monto, nombre/descripción, tipo, y **fecha y hora automáticas** (editables si hace falta).
- **Lista y total** — consulta todos tus gastos y el total acumulado.
- **Importar desde tu hoja de cálculo** — trae tus gastos existentes desde Excel o Google Sheets (CSV): el programa detecta las columnas (fecha, hora, nombre, tipo, monto) y te deja corregir el mapeo antes de importar. No duplica si repites la importación.
- **Foto de la factura** — tómala con la cámara o cárgala de la galería; la app lee el monto, la fecha y el nombre del lugar (OCR en dispositivo, sin internet). si la foto sale borrosa o ilegible te lo indica y sugiere repetirla o escribir a mano.
- **Términos de uso integrados** — consultables desde el login, obligatorios al registrarse.
- **Funciona sin internet** — todos los datos se guardan localmente en tu teléfono.
- **Español, inglés y portugués** — selector de idioma en el registro y en ajustes.

## 📦 Instalación

1. Descarga el APK de la última [Release](../../releases).
2. Cópialo a tu celular y ábrelo desde el explorador de archivos.
3. Permite la instalación desde **orígenes desconocidos** si Android te lo pide.
4. Crea tu cuenta y empieza a anotar gastos.

> **Android 7.0 (API 24) o superior.**

## 🛠 Compilar desde el código

Requisitos: **JDK 17**, **Android SDK** (platform 34 + build-tools 34.0.0).

```bash
# APK de depuración
./gradlew assembleDebug

# APK de release firmado (requiere keystore.properties, ver abajo)
./gradlew assembleRelease

# Pruebas unitarias
./gradlew test
```

### Firma de release

El APK de release se firma con un keystore **que no se sube al repo**. Para generar el tuyo:

```bash
keytool -genkeypair -v -keystore keystore/mi-bolsillo.keystore \
  -alias mibolsillo -keyalg RSA -keysize 2048 -validity 10000
```

Luego crea `keystore.properties` en la raíz:

```properties
storeFile=keystore/mi-bolsillo.keystore
storePassword=TU_CONTRASEÑA
keyAlias=mibolsillo
keyPassword=TU_CONTRASEÑA
```

Ambos archivos están en `.gitignore`: **nunca los subas al repositorio**.

## 📁 Estructura del proyecto

```
app/src/main/java/com/finanzas/
├── MainActivity.java   # pantallas: login, registro, perfil, gastos
├── Csv.java            # lectura de hojas de cálculo (CSV)
└── Store.java          # datos locales, usuarios, aislamiento por cuenta
app/src/main/res/layout/   # pantallas en XML
app/src/test/              # pruebas unitarias (JUnit)
```

## 📄 Licencia

Distribuido bajo la [Licencia MIT](LICENSE).
