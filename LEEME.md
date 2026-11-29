# Ritmo: alarmas para tu rutina

App de Android (Kotlin + Jetpack Compose) para organizar tu día con alarmas que suenan de verdad.

## Qué hace
- Rutina del día con progreso ("3/7 hechas"), próxima alarma y vista por día de la semana.
- Cada alarma tiene nombre, tipo (con icono y color), hora y días en que se repite.
- **Sonido general** para todas las alarmas, o **un sonido distinto para cada alarma**.
- Importas tus audios desde el teléfono (MP3, WAV, M4A, OGG). Trae 4 sonidos incluidos.
- Pantalla completa al sonar, incluso con el teléfono bloqueado: "Posponer" o "¡Hecho!".
- Volumen, subida suave del volumen, vibración y tiempo para posponer.
- Modo claro, oscuro o según el sistema.
- Las alarmas se vuelven a programar solas al reiniciar el teléfono.

## Obtener el APK sin instalar nada (GitHub)
1. Crea una cuenta en github.com y un repositorio nuevo (puede ser privado).
2. Sube TODO el contenido de esta carpeta (botón "Add file" → "Upload files", arrastra los archivos y carpetas, incluida `.github`).
3. Entra en la pestaña **Actions**: se inicia "Compilar APK" sola (tarda ~5 minutos).
4. Cuando termine (✓ verde), abre la ejecución y descarga **Ritmo-apk** al final de la página. Dentro está `Ritmo.apk`.

## Obtener el APK con Android Studio
Abre esta carpeta en Android Studio → menú **Build → Build App Bundle(s) / APK(s) → Build APK(s)**.

## Instalar en el teléfono
Pasa `Ritmo.apk` al teléfono, ábrelo y permite "instalar apps de origen desconocido".
Al abrir Ritmo, acepta las notificaciones. En **Ajustes** aparecen los permisos que falten
(alarmas exactas, pantalla completa) con un botón para activarlos.

Consejo: en algunos teléfonos (Xiaomi, Samsung, Huawei) conviene quitar a Ritmo del ahorro de batería
para que las alarmas nunca se retrasen.
