# Vigía 1.0

Aplicación Android de apoyo para registrar cierres oculares prolongados durante un viaje. La detección se ejecuta localmente con CameraX y MediaPipe. Puede fallar con poca luz, lentes oscuros o una mala posición del teléfono. Los umbrales son experimentales.

## Instalación

El APK de depuración incluido en la entrega requiere Android 10 o posterior. Abre Vigia-1.0.apk en el teléfono y sigue las indicaciones de Android. Una actualización conserva el historial cuando se instala sobre una versión con la misma firma. Si aparece un conflicto de firmas, evita desinstalar la aplicación si necesitas conservar tus datos.

## Compilación

1. Extrae el ZIP y abre en Android Studio la carpeta que contiene settings.gradle.kts.
2. Instala Android SDK 36. Selecciona el JDK incluido con Android Studio. El entorno de verificación usó JBR 25 y el wrapper de Gradle 9.6.0.
3. Sincroniza Gradle con internet la primera vez. El modelo face_landmarker.task está incluido en app/src/main/assets. No se requieren claves de Firebase.
4. Selecciona el módulo app y un dispositivo físico con cámara frontal. Pulsa Run.

Desde la raíz del proyecto en macOS o Linux con JAVA_HOME y ANDROID_HOME configurados ejecuta

```sh
./gradlew assembleDebug testDebugUnitTest
```

En Windows usa gradlew.bat. El APK generado aparece en app/build/outputs/apk/debug/app-debug.apk.

## Organización

- ui contiene las pantallas y componentes Compose. interfaz/tema contiene la identidad visual.
- navegacion define el NavHost. La ruta del informe recibe el identificador del viaje.
- viewmodel contiene el estado de presentación, la selección de viaje y las consultas del informe.
- model contiene las entidades, las reglas oculares y los cálculos del informe.
- data agrupa Room, sus migraciones, las preferencias y el repositorio.
- servicios gestiona la cámara, el sonido, la ubicación y la creación de PDF.
- Sesion coordina permisos, ciclo de vida, calibración y el monitoreo activo.

El historial de Git empieza con la versión funcional anterior a la refactorización.

## Comprobación en el teléfono

Con el vehículo estacionado comprueba el historial anterior, la navegación y el botón Atrás. Inicia un viaje, concede la cámara y elige si deseas compartir la ubicación. Comprueba calibración, alerta, reinicio y finalización. Abre el informe desde el historial y exporta el PDF. Repite con rotación, sin internet y sin ubicación. La búsqueda de direcciones requiere conexión y los mapas sin conexión dependen de la caché. Las consultas externas pueden revelar zonas del mapa y direcciones buscadas. Los informes pueden contener coordenadas.
