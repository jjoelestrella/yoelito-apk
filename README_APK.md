# yoelito · Proyecto Android (APK)

App nativa mínima: un WebView a pantalla completa que carga tu generador
publicado (https://perchance.org/e3jxl333ux), con micrófono, subida de
archivos (audio/video/imagen para el AudioLab, VideoLab y adjuntos) y
descargas (incluye los WAV/webm generados, que son `blob:` y se guardan
en Descargas vía puente JavaScript).

## Qué necesitas
- **Android Studio** (gratis, Windows/Mac/Linux) con un SDK Android.
- Este proyecto ya trae icono, nombre (`yoelito`) y permisos.

## Compilar el APK (10 min aprox.)
1. Android Studio → **Open** → elige la carpeta de este proyecto.
2. Espera a que sincronice Gradle (descarga dependencias solo la 1ª vez).
3. Menú **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.
4. El APK sale en `app/build/outputs/apk/debug/app-debug.apk`.
   Pásalo al móvil e instálalo (permite "orígenes desconocidos").
5. Para publicar en Play Store: **Build → Generate Signed App Bundle**,
   sube el `.aab` a Play Console (necesita cuenta de desarrollador).

## Si renombras el generador
Cambia `START_URL` en
`app/src/main/java/com/yoelito/app/MainActivity.kt` por tu nueva URL
(`https://perchance.org/TU-NOMBRE`) y recompila.

## Notas
- Todo funciona online: la IA, la música y la nube de Perchance van por red.
- Sin internet la app abre la última versión guardada y el generador entra
  en **modo Local**: estudio (música procedural, audio, video, karaoke con
  tus archivos), biblioteca y memoria. Los mensajes se encolan y se envían
  solos al reconectar. La IA no puede ir offline (los modelos pesan GBs).
- Los datos (chats, memoria, canciones) se guardan en el propio móvil.
- iOS/IPA no se puede generar con este método (Apple exige Xcode y su flujo).
