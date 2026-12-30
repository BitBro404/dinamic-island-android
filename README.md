# Isla Dinámica para Android

Hace que la isla de los teléfonos Xiaomi, Redmi y POCO con HyperOS se comporte más como la *Dynamic Island* del
iPhone: siempre visible, con el clima en reposo y un panel rápido al tocarla.

Es un fork personal y no oficial de **[HyperBridge](https://github.com/D4vidDf/HyperBridge)**, de
[D4vidDf](https://github.com/D4vidDf). La mayor parte del código es suya y de sus colaboradores y traductores. Se
instala como app aparte (`com.d4viddf.hyperbridge.ios`). Los fallos de este fork van aquí, no al proyecto original.

La versión para escritorios Linux está en [dinamic-island](https://github.com/BitBro404/dinamic-island).

## Qué añade este fork

| | |
|---|---|
| **Clima** | Icono y temperatura en la píldora, tarjeta con detalles y aviso de lluvia. Con otra isla abierta queda como burbuja al lado. |
| **Panel rápido** | Brillo, volumen, linterna, apps, memoria, música, temporizadores, pronóstico de 6 horas y batería de los dispositivos conectados. |
| **Pagos** | Isla corta tras pagar con Google Wallet. Comercio e importe quedan ocultos con el teléfono bloqueado. |
| **Temporizadores** | Barra de progreso en las cuentas atrás; pausar, reanudar y cancelar desde la isla. |
| **Entrenamientos** | Series y descansos de openGym, con sus botones. |
| **PC conectado** | Aviso cuando KDE Connect o Zorin Connect enlazan con el ordenador. |
| **Códigos** | Los códigos de verificación salen en la píldora y se ocultan con el teléfono bloqueado. |
| **Batería** | Islas de carga, batería baja y batería de los audífonos. |

Conserva las funciones de HyperBridge: temas, traductores, Widget Studio y Shizuku. Están explicadas en su
[documentación](https://hyper-bridge.app/docs/).

## Requisitos

- Xiaomi, Redmi o POCO con HyperOS 3 y Android 15 o posterior. Solo se ha probado en un teléfono, con Android 16.
- HyperOS dibuja dos islas como máximo; si hay más, las demás quedan tapadas.

## Instalar desde el código

No hay APK publicado. Necesitas JDK 21, el SDK de Android y la depuración USB activada:

```bash
git clone https://github.com/BitBro404/dinamic-island-android.git
cd dinamic-island-android
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Después abre la app y concede el acceso a notificaciones, el permiso para mostrarlas y el inicio automático.

Para ejecutar las pruebas: `./gradlew testDebugUnitTest`.

## Privacidad

El clima está apagado hasta que lo activas. Al activarlo, la app envía a Open-Meteo coordenadas redondeadas, sin
cuenta ni clave.

## Créditos

- **[HyperBridge](https://github.com/D4vidDf/HyperBridge)**, de D4vidDf, sus
  [colaboradores](https://github.com/D4vidDf/HyperBridge/graphs/contributors) y sus
  [traductores](https://crowdin.com/project/hyper-bridge) (Apache 2.0): la app en la que se basa este fork. Puedes
  [apoyar a su autor](https://github.com/sponsors/D4vidDf).
- **[HyperIsland-ToolKit](https://github.com/D4vidDf/HyperIsland-ToolKit)**, de D4vidDf (Apache 2.0): construye las islas que dibuja HyperOS.
- **[Stardawn](https://www.coolapk1s.com/feed/70418983)**: investigación sobre las notificaciones XMSF en las ROM chinas.
- **[Open-Meteo](https://open-meteo.com/)** ([CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)): datos del clima.
- **[Shizuku-API](https://github.com/RikkaApps/Shizuku-API)**, de RikkaApps (MIT): funciones con privilegios.
- **[Haze](https://github.com/chrisbanes/haze)**, de Chris Banes (Apache 2.0): desenfoques.
- **[AndroidX, Jetpack Compose y Material 3](https://developer.android.com/jetpack)** y **[Gson](https://github.com/google/gson)**,
  de Google, y **[Kotlin](https://kotlinlang.org/)** con sus bibliotecas, de JetBrains (Apache 2.0).

**Inspiración.** Solo ideas; no se copió código ni recursos:

- **[Material Capsule](https://play.google.com/store/apps/details?id=com.pryshedko.mtisland)** (MT Island)
- **[Dynamic Notch](https://play.google.com/store/apps/details?id=com.dynamicisland.notchscreenview)**
- La Dynamic Island de Apple

**Apps con las que funciona.** Solo se usan sus notificaciones y los botones que traen; no se incluye código suyo:

- **[openGym](https://gitea.com/DuarteSantos/openGym)**, de Duarte Santos (AGPL 3.0)
- **[KDE Connect](https://github.com/KDE/kdeconnect-android)**, de la comunidad KDE (GPL 2.0 o 3.0), y
  **[Zorin Connect](https://github.com/ZorinOS/zorin-connect-android)**, de Zorin OS, que se basa en ella

Este proyecto no está afiliado a Apple, Xiaomi, Google ni a ninguna de las apps anteriores.

## Licencia

[Apache 2.0](LICENSE), la misma que HyperBridge.
