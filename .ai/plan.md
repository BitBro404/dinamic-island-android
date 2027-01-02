# Plan: HyperBridge iOS

Estado: segunda versión terminada y validada por el usuario. Rama `feat/ios-island`, sin commit.

## Objetivo

App separada, basada en HyperBridge 0.6.1 (Apache-2.0), con la isla de HyperOS lo más parecida posible a la de un iPhone. Incluye aviso de pago de Google Wallet y clima local.

## Hechos comprobados

- Teléfono: Redmi Note 14 Pro 5G (malachite), HyperOS 3, Android 16, protocolo de isla 3.
- HyperOS dibuja la isla; la app solo envía contenido (`miui.focus.param`).
- Wallet (`com.google.android.apps.walletnfcrel`) está instalado y es la app de pago por defecto. Su canal de compras es `tapandpay.transactions.low`, con importancia alta.
- El NFC estaba apagado al revisar el teléfono.
- El proveedor de Clima de Xiaomi (`content://weather`) no devolvió datos en ninguna ruta probada.
- La app original no pide `INTERNET` ni ubicación.
- La app original declara el permiso `com.d4viddf.hyperbridge.permission.UPDATE_SOURCE`. Dos apps con firmas distintas no pueden declarar el mismo permiso: hay que renombrarlo.

## Supuestos por comprobar

- HyperOS acepta islas de un paquete con otro nombre (tarea 1; si falla, se para y se consulta).
- Tocar la píldora de reposo puede abrir un panel propio. Se comprueba también en la tarea 1.
- El aviso de compra de Wallet trae comercio e importe. Se confirma con un pago real.

## Alcance

1. Paquete `com.d4viddf.hyperbridge.ios`, nombre "HyperBridge iOS", permiso renombrado.
2. Píldora negra permanente activada de fábrica.
3. Música: isla nativa de HyperOS. La app ignora los avisos con MediaSession, salvo que haya un traductor personalizado.
4. Pago: al llegar el aviso del canal de compras, isla con marca verde, comercio e importe, unos segundos. No se guarda ni se envía ningún dato del pago.
5. Clima: icono a la izquierda y temperatura a la derecha en la píldora de reposo. Al tocar: ciudad, estado, máxima, mínima y probabilidad de lluvia.
   - Fuente: Open-Meteo, por HTTPS y sin cuenta ni clave.
   - Ubicación aproximada, redondeada a 2 decimales (cerca de 1 km). Actualización cada 30 minutos como mucho.
   - Nombre de ciudad con `Geocoder` de Android.
   - Permisos nuevos: `INTERNET`, `ACCESS_COARSE_LOCATION`, `ACCESS_BACKGROUND_LOCATION`. El usuario concede los de ubicación.

### Segunda versión (depende de que la primera funcione)

6. Panel propio al tocar la píldora de reposo: clima, brillo, volumen, linterna, accesos a apps y memoria libre.
7. Batería de audífonos y reloj Bluetooth al conectarse (permiso `BLUETOOTH_CONNECT`).
8. Llamadas, temporizador, carga, descargas y mensajes con aspecto iOS. La base ya trae los traductores.
9. Botón "Liberar memoria", opcional y manual, sobre una lista de apps elegida por el usuario. Requiere Shizuku. Usa `am kill`, que solo cierra procesos en segundo plano, no `force-stop`.

Referencias funcionales, sin copiar código ni recursos: Material Capsule (`com.pryshedko.mtisland`) y Dynamic Notch (`com.dynamicisland.notchscreenview`).

## Exclusiones

- Cierre automático de apps: Android las vuelve a abrir y gasta más batería.
- Isla dibujada con servicio de accesibilidad: chocaría con la de HyperOS.

- Animaciones y gestos de iOS: los controla HyperOS.
- Detectar pagos NFC sin aviso de Wallet: Android no los comunica a otras apps.
- Publicación en tiendas. Dependencias nuevas: ninguna.

## Archivos

- `app/build.gradle.kts`, `AndroidManifest.xml`, `strings.xml`
- `data/AppPreferences.kt`
- `service/PermanentIslandManager.kt`, `service/NotificationReaderService.kt`
- `service/translators/MediaTranslator.kt`
- Nuevos: `service/translators/PaymentTranslator.kt`, `service/weather/` (consulta y estado)
- Una entrada en ajustes para el permiso de ubicación
- Autoreferencias a `com.d4viddf.hyperbridge` en `ThemeInstallerActivity.kt` y `TranslatorViewModel.kt`

## Tareas

- [x] 0. Instalar JDK 21 y SDK de Android
- [x] 1. Renombrar el paquete, instalar y comprobar que HyperOS muestra la isla
- [x] 2. Píldora permanente de fábrica (depende de 1)
- [x] 3. Música: se deja a HyperOS, que ya dibuja carátula y barras animadas. El diseño propio se retiró por redundante
- [x] 4. Pago, con pruebas unitarias del filtro de canal (depende de 1)
- [x] 5. Clima, con pruebas unitarias de lectura de JSON y redondeo (depende de 2)
- [x] 6. Probar en el teléfono con capturas
- [x] 7. Segunda versión aprobada, sin el botón de cerrar apps: carga breve (6 s), batería Bluetooth, color de llamadas y temporizador, panel al tocar la tarjeta

## Aceptación y verificación

- La app original sigue instalada y con sus datos.
- `./gradlew assembleDebug testDebugUnitTest` sin fallos nuevos respecto a la base.
- Capturas de reposo, música, pago y clima. El pago se simula en pruebas y se confirma con una compra real del usuario.
- Un aviso de Wallet que no sea del canal de compras no muestra "pago".
- Sin red o sin ubicación, la píldora queda negra y vacía, sin errores.

## Riesgos

- La app lee notificaciones y ahora tendría internet. Mitigación: la única conexión es a Open-Meteo y solo lleva coordenadas redondeadas.
- El aviso de Wallet puede significar pago autorizado, no liquidado.
- HyperOS puede cerrar la app si no tiene inicio automático y batería sin restricciones.

## Verificado

- HyperOS muestra la isla de `com.d4viddf.hyperbridge.ios` (captura de la píldora negra).
- `./gradlew assembleDebug testDebugUnitTest`: 756 pruebas, 0 fallos.
- Open-Meteo responde con el formato que lee la app.

- Pago simulado: se expande con marca verde, comercio e importe, se encoge con el importe y vuelve la píldora.
- Clima: icono y temperatura en la píldora; detalles al tocarla (confirmado por el usuario).
- Música: HyperOS muestra su isla animada aunque la app publique la suya.

## Sin verificar

- Texto real del aviso de compra de Wallet.

## Notas

- Las islas de carga, USB o VPN esconden el clima mientras están activas.
- "Pausar islas" (ajustes, No molestar) hace que la app ignore los avisos, incluidos los que no son de pago.
- Xiaomi bloquea `adb shell input`; los toques los hace el usuario.
- No capturar la pantalla por debajo de la barra de estado: aparecen mensajes privados.

## Siguiente paso

El usuario prueba la tercera versión en el teléfono (tareas 8 a 15). Sin commit.

## Hallazgo: la píldora no respondía a toques

HyperOS marca como temporal (`tempShow`) toda isla añadida con `islandProperty = 0` y no le entrega toques. La píldora usaba 0 siempre que "mostrar en pantalla de bloqueo" estaba activo. Ahora usa 0 solo con el teléfono bloqueado y se vuelve a publicar al bloquear o desbloquear, porque la propiedad solo cuenta al añadirla. Falta que el usuario confirme la tarjeta, el botón **Abrir panel** y el cambio al bloquear y desbloquear.

El panel muestra además los audífonos y relojes conectados con su batería (`BluetoothIslandController.connectedDevices`), leída con métodos ocultos de Android. Confirmado por el usuario.

Confirmado por el usuario: tarjeta del clima al tocar la píldora, isla de carga, batería de audífonos, controles del panel y toque tras desbloquear. Pendiente de una ocasión real: color de llamada y temporizador, y compra con Wallet.

## Tercera versión (aprobada, escrita e instalada; falta la prueba del usuario)

Sin dependencias, cambios de base de datos ni permisos que el usuario deba conceder. Nuevo en el manifiesto: `SET_ALARM`, que Android concede solo.

- [~] 8. Fondo negro en llamadas, temporizador, mensajes, carga y audífonos, solo si no hay un tema activo (`CallTranslator`, `TimerTranslator`, `MessageTranslator`, `ChargingTranslator`, `BluetoothIslandController`)
- [~] 9. Cronómetro con tiempo en vivo (`setBigIslandCountUp`) en vez de un texto fijo; respetar la duración configurada, que hoy pisa el segundo `setIslandConfig`
- [~] 10. Mensajes: botones en cápsula gris
- [~] 11. Panel: se abre creciendo desde la isla y se cierra deslizando hacia arriba; respeta "quitar animaciones"
- [~] 12. Panel: pronóstico de las próximas horas (`hourly` de Open-Meteo, misma conexión)
- [~] 13. Panel: música con título y botones anterior, pausa y siguiente (`MediaSessionManager` con el acceso a notificaciones ya concedido)
- [~] 14. Panel: temporizadores rápidos de 5, 10 y 30 minutos en la app Reloj
- [~] 15. Aviso breve de batería baja al 20 % y al 10 %, una vez por nivel y sin estar cargando

Pruebas unitarias: lectura de las horas (12) y regla de avisos (15). El resto lo confirma el usuario en el teléfono.
Riesgos: HyperOS puede ignorar el fondo en algún tipo de isla; la app Reloj de Xiaomi puede no aceptar el temporizador directo (14).
Fuera: cerrar apps (necesita Shizuku) y rediseñar la isla de música, que dibuja HyperOS.

Notas de la tercera versión: los mensajes solo usan fondo negro con el sistema en modo oscuro, porque su plantilla no permite elegir el color del texto. `BriefIsland` es la isla breve que comparten Bluetooth y batería baja.

Corrección tras la prueba del usuario: la cuenta atrás desaparecía a los 10 s porque la tarea 9 pasaba `config.timeout` a HyperOS. Los temporizadores usan ahora la duración de un día, como las llamadas, y terminan con su aviso original. `SourceTimer` lee del `miui.focus.param` del Reloj la duración total y la pausa; la tarjeta lleva barra de progreso, refrescada cada 2 a 30 s con la pantalla encendida.

Corrección: al detener la cuenta atrás en el Reloj, un refresco de la barra en curso cancelaba la retirada pendiente y la isla quedaba hasta la limpieza periódica (13 s medidos). Ahora se descarta el refresco de un temporizador ya retirado, y los temporizadores siempre terminan con su aviso original. Confirmado por el usuario en el teléfono.

Añadido a petición del usuario: botones de pausar o reanudar y cancelar en la tarjeta del temporizador y del cronómetro. Salen de `miui.focus.actions` del Reloj, porque el aviso estándar solo trae "Detener"; con otras apps se usan los botones estándar.

Corrección: en pausa, el Reloj retira `showChronometer`, y el aviso se clasificaba como STANDARD (isla de 10 s con el botón "Detener"). Ahora se reconoce por `timerType` en `miui.focus.param`. El usuario confirmó pausar y reanudar en la cuenta atrás y el cronómetro.

## Cuarta versión (aprobada por el usuario)

Sin dependencias, cambios de base de datos ni permisos nuevos.

- [~] 16. Códigos de verificación: la detección y el botón de copiar ya existían (Acciones inteligentes, activadas). Mostrar el código en la píldora y taparlo con el teléfono bloqueado o con "ocultar código" activo (`MessageTranslator`, `StandardTranslator`, `CodeText`)
- [~] 17. Alerta de lluvia: isla corta si hay 60 % o más de probabilidad en las próximas 2 h y no llueve ya; una cada 6 h (`Weather`, `RainAlerts`, `RainIslandController`)
- [~] 18. Compilación release firmada con la clave de depuración, para actualizar encima sin perder ajustes

Verificación: pruebas unitarias, `assembleRelease`, instalación, `dumpsys meminfo` antes y después (antes: 133 MB de RAM, APK de 108 MB).

Riesgos:
- Android 15+ puede ocultar los códigos a las apps que leen notificaciones (`RECEIVE_SENSITIVE_NOTIFICATIONS` está en `ignore`). Notificaciones de prueba enviadas por adb no se marcaron como sensibles; un SMS real puede comportarse distinto.
- La reducción de código puede romper algo que se use por reflexión (métodos ocultos de Bluetooth, JSON de HyperOS).

Estado: escrito e instalado en release, sin commit. 778 pruebas, 0 fallos. APK de 108 a 10 MB. RAM de 133 a 27 MB, medida 35 s después de instalar y sin abrir el panel, así que no es una comparación exacta. Arranca sin cierres, conserva ajustes y permisos, y la píldora del clima funciona.

Falta que el usuario pruebe: código real por SMS o correo, y panel, carga, audífonos y temporizador en release. La lluvia no se puede forzar. Con release ya no funciona `adb shell run-as`; para diagnosticar se instala la versión debug encima.

## Aviso de conexión con el computador (pedido por el usuario)

- [~] 19. Isla corta "PC conectado" con el nombre del equipo (`service/pclink/`). KDE Connect y Zorin Connect: su aviso fijo (canal `persistent`) dice "Conectado a: nombre"; comprobado en su código fuente y en 9 idiomas, todos con dos puntos. Enlace a Windows, Xiaomi y AirDroid: por el texto "conectado a…" en español o inglés, **sin comprobar** porque no se encontró documentado.
- No repite el mismo equipo antes de 30 min (KDE Connect se cae y vuelve con el Wi-Fi). El aviso fijo deja de crear su propia isla.
- No avisa de la desconexión: no se pidió.

## openGym en la isla (pedido por el usuario)

Leído en su código: en Android 16 publica un solo aviso (id 41) con cronómetro estándar, texto "Up next: ejercicio, serie · peso", barra en segundos durante el descanso y botones sin icono. Al acabar el descanso publica otro (canal `rest-over*`, categoría alarma).

- [x] 20. Descanso y entrenamiento en la isla de temporizador: ejercicio y serie en el título, barra si el total cuadra con la cuenta atrás, botones de texto, descanso en pausa (`service/gym/OpenGym.kt`, `SourceTimer`, `TimerTranslator`)
- [x] 21. Isla corta al terminar el descanso; sin ella saldría un cronómetro detenido en 00:00. Con la pantalla apagada no sale: queda el aviso de openGym.
- Confirmado por el usuario con openGym 1.4.7: barra, tres botones, texto, pausa y fin del descanso. 785 pruebas, 0 fallos.

## Quinta versión: velocidad y estabilidad (aprobada por el usuario)

Pruebas en el teléfono con una compilación release temporal que aceptaba avisos de `com.android.shell` (código revertido, versión normal reinstalada).

Hechos medidos:
- Islas estándar, mensaje, código, texto largo y caracteres raros: aparecen y la píldora vuelve al retirarlas. 0 cierres.
- Procesar un aviso: mediana 22 ms, p95 44 ms, máximo 53 ms (30 avisos).
- `ShizukuManager` crea un `AppPreferences` por cada publicación o retirada, y cada uno abre un observador de la tabla de ajustes que nunca se cierra: 17, 77 y 93 en unos minutos. La píldora se republica cada minuto con la pantalla encendida, así que crece sin parar en uso normal. Con cada cambio de ajuste se consultan todos.
- Isla fantasma: si el aviso se retira mientras se procesa, la isla sale igual. Intermitente; duró entre 1,3 s y más de 3 s.
- `activeTranslations` conserva entradas de islas ya cerradas (1 a 2 con 0 a 1 islas).
- 36 islas publicadas a la vez: `MAX_ISLANDS` (9) y `handleLimitReached` no se usan.

Por lectura del código, sin reproducir:
- Un error no capturado en cualquier corrutina del servicio cierra la app (`Job()` sin manejador).
- La caché de ajustes se vacía y se rellena en cada cambio: un aviso que llegue en ese instante lee valores vacíos y se descarta.
- La sincronización de cada minuto decide con una lista ya antigua y fuera del candado: puede retirar una isla recién publicada.
- Publicar y retirar van en corrutinas sin orden: una retirada puede adelantarse a su publicación.
- El panel sigue consultando música (0,7 s) y Bluetooth (5 s) si la pantalla se apaga con él abierto.

Tareas (sin dependencias, cambios de base de datos ni permisos nuevos):
- [x] 22. Una sola instancia de `AppPreferences` por proceso, sin tocar a sus ~50 usuarios; caché actualizada sin vaciarla; la migración antigua se reintenta tras el primer desbloqueo
- [x] 23. No publicar, o retirar enseguida, la isla de un aviso ya retirado (hoy solo lo hacen los temporizadores)
- [~] 24. `SupervisorJob` y manejador de errores en los dos servicios; el error queda en Diagnóstico solo con su tipo, sin contenido
- [x] 25. Cola única y ordenada para publicar y retirar en `ShizukuManager`
- [~] 26. Sincronización: volver a comprobar bajo el candado antes de retirar
- [x] 27. Quitar las entradas sobrantes de `activeTranslations`
- [x] 28. Máximo 9 islas: al pasar, sale la de mensaje o aviso normal más antigua; nunca llamadas, temporizadores ni navegación
- [~] 29. El panel deja de consultar cuando no está visible

Pruebas: unitarias primero para 22, 23, 25 y 28; suite completa; release; repetir en el teléfono las mismas pruebas (observadores = constante, 0 fantasmas en 30 intentos, máximo 9 islas).
Riesgos: 22 toca los ajustes de toda la app; 25 puede retrasar una isla si la anterior tarda.
Fuera: caché del permiso de isla (22 ms por aviso ya es rápido), quitar código sin uso.

Notas: publicar y retirar pasan por `OrderedQueue` en `ShizukuManager`; `cancelPlain` y `notifyPlain` usan la misma cola sin el rodeo de red. El error de lint `privacy_title` (francés) y las traducciones incompletas vienen del proyecto original y no se tocan.

Resultado en el teléfono: 0 fantasmas en 30 intentos, 9 islas como máximo con 40 avisos, ningún observador nuevo en unas 50 publicaciones, 0 cierres, mediana de 18 ms por aviso. 792 pruebas, 0 fallos. La prueba de la caché falla con el código anterior. Versión normal instalada.
Sin probar en el teléfono: 24 (fallo forzado), 26 (carrera de la sincronización) y 29 (panel con la pantalla apagada).

## Píldora siempre visible (pedido por el usuario)

- [~] 30. La píldora deja de retirarse cuando sale otra isla: HyperOS la reduce a burbuja con el icono del clima. Solo se refresca cuando está sola, para no quitarle el sitio a la otra, y se reafirma al terminar la última. Se sigue ocultando en horizontal si ese ajuste está activo (`PermanentIslandVisibilityPolicy`, `PermanentIslandManager`).

Comprobado en el teléfono con avisos simulados: la píldora sigue publicada, el clima sale como burbuja junto a otra isla y vuelve a su tamaño al terminar. Con dos islas más, HyperOS la tapa (solo dibuja dos). Hasta que carga el clima tras un reinicio, la burbuja es el logo de la app. Falta la confirmación del usuario.

## Sexta versión: gestos en la isla y tarjeta del clima (aprobada por el usuario)

### Pedido
1. Deslizar un aviso a izquierda o derecha en la isla lo borra.
2. Deslizar hacia arriba oculta esa isla y da paso a la siguiente.
3. El detalle del clima sale del panel rápido y tiene su propia tarjeta, inspirada en `dinamic-island` (Linux).
4. Toque corto: izquierda abre notificaciones, derecha abre los ajustes rápidos del sistema. Toque largo a cada lado: configurable.

Decidido por el usuario: la píldora conserva icono y temperatura y la burbuja sigue al lado; si hay otra isla, el toque llega a ella como hoy.

### Hechos comprobados
- HyperOS dibuja la isla en `DynamicIslandWindow` (`KEYGUARD_DIALOG`, uid del sistema) y no informa a la app de los deslizamientos.
- Una ventana `TYPE_APPLICATION_OVERLAY` queda debajo de ella. Una `TYPE_ACCESSIBILITY_OVERLAY`, según el orden de capas de Android, queda encima. Falta verlo en el teléfono.
- El recorte de la cámara ocupa x 577-643 e y 0-130 (pantalla de 1220 px).
- Un servicio de accesibilidad puede abrir notificaciones y ajustes rápidos (`performGlobalAction`) y repetir un toque (`dispatchGesture`).
- La app ya puede borrar el aviso original (`cancelSourceNotification`). No puede borrar los avisos fijos (música, llamadas, temporizadores).

### Diseño
- Servicio de accesibilidad mínimo: sin leer el contenido de la pantalla ni recibir eventos. Solo una franja transparente sobre la isla, gestos y acciones globales.
- En reposo: toque corto y largo por mitades. Con otra isla: el toque se deja pasar, retirando la franja un instante y repitiéndolo.
- Sin franja con el teléfono bloqueado, en horizontal o con la píldora apagada.
- Deslizar a un lado: borra el aviso si se puede; si es fijo, solo oculta su isla.
- Deslizar arriba: oculta la isla y conserva el aviso en el panel de notificaciones. Vuelve solo si llega contenido nuevo.
- El gesto se aplica a la isla que está delante, que se deduce como la más reciente de las nuestras.
- Toque largo, opciones: panel rápido, tarjeta del clima, linterna, una app a elegir, notificaciones, ajustes rápidos o nada. De fábrica: izquierda clima, derecha panel rápido.

### Tareas
- [~] 31. Prueba previa en el teléfono: la franja recibe toques sobre la isla y el toque repetido llega a HyperOS. **Si falla, parar y consultar.**
- [~] 32. Reconocer gestos y elegir la acción, como lógica pura con pruebas unitarias (depende de 31)
- [~] 33. Servicio, franja y acciones de toque corto y largo (32)
- [~] 34. Deslizar a los lados y hacia arriba, con cola de islas ocultas y pruebas (32)
- [~] 35. Pantalla de ajustes de gestos, con aviso claro del permiso y textos en inglés y español (33)
- [~] 36. Tarjeta propia del clima: ahora, sensación, humedad, viento, lluvia, UV, amanecer y atardecer, próximas horas y 7 días. Quitar el clima del panel rápido. Misma conexión a Open-Meteo, con más campos
- [~] 37. Suite completa, prueba en el teléfono con avisos simulados y versión normal instalada (33-36)

### Aceptación
- Deslizar a un lado quita la isla y el aviso; hacia arriba quita la isla y el aviso sigue en el panel. En ambos casos aparece la siguiente isla o el clima.
- En reposo, cada toque abre lo suyo. Con un temporizador o un mensaje, el toque hace lo mismo que hoy.
- Con el permiso apagado, la app funciona como ahora.

### Riesgos
- El permiso de accesibilidad es amplio y lo activa el usuario. Algunas apps de banco avisan o se bloquean si hay un servicio de accesibilidad activo; se puede apagar en cualquier momento.
- El adb no puede simular toques en este teléfono: los gestos los prueba el usuario.
- Si la isla de otra app o del sistema está delante, la app no la conoce y el gesto podría aplicarse a la nuestra.
- Tocar la franja central de la barra de estado ya no la baja con un deslizamiento hacia abajo, salvo que el toque repetido funcione; se comprueba en la 31.

Sin dependencias nuevas ni cambios de esquema de datos: los ajustes usan la tabla actual.

Estado: escrito e instalado, sin commit. En el teléfono: la franja queda por encima de la isla y detecta toques, toques largos y deslizamientos (hechos por el usuario). Borrar, ocultar y volver con contenido nuevo, comprobado con avisos simulados y un disparador de prueba, no con el dedo. Toque con otra isla (repetido), acciones de toque largo y tarjeta del clima: falta que los pruebe el usuario.
Las islas de carga, audífonos y similares se quitan al deslizar, pero pueden volver con su siguiente actualización.

Añadido por el usuario:
- [~] 38. Lo que está en curso (música, llamada, temporizador, navegación, descarga) manda: el clima se retira y vuelve al terminar. Junto a un aviso pasajero sigue como burbuja.
- [~] 39. Interruptor para los toques cortos y largos. Apagado, los toques pasan a HyperOS; los deslizamientos siguen.

38 comprobado con un reproductor y un mensaje simulados; falta música real. 39 falta que lo pruebe el usuario. Un reproductor sin notificación no tiene isla posible, y ahí se queda el clima.

- [~] 40. Fallo del usuario: al deslizar la música salía el clima y no volvía. HyperOS deja la isla en estado oculto (隐藏态) y no la recupera. Ahora el gesto no le llega: deslizar alterna entre la píldora y la isla de HyperOS (`NativeIslandTracker.setAside`).

  Segunda parte: retirar el clima (tarea 38) dejaba la isla vacía si HyperOS tenía oculta la música, cosa que la app no puede saber. Ahora la píldora no se retira: se publica con `islandProperty` 2 e `islandPriority` 3 y pasa a 1 y 2 solo si el usuario desliza la música.
  Comprobado en el teléfono con reproductor y mensaje simulados. El cambio al deslizar sobre la isla de música de HyperOS falta con música real sonando.

## Séptima versión: cápsula propia al estilo de Material Capsule

Aprobada por el usuario el 2026-12-30.

### Objetivo
Gestos y personalización visual equivalentes a los de Material Capsule. Se escribe con código propio: no se copia código, iconos ni textos suyos.

### Hechos
- HyperOS dibuja la isla actual. La app solo le envía contenido, así que tamaño, posición, forma y animaciones quedan fuera de su control.
- La franja de gestos (`IslandGestureService`, accesibilidad) queda por encima de `DynamicIslandWindow`. Ahí se puede dibujar una cápsula propia.
- Compose, Material 3, Palette y el control multimedia ya están en el proyecto: sin dependencias nuevas.
- Fuentes sobre Material Capsule: su ficha de Google Play y una reseña de Xataka Android. La lista exacta de sus opciones no es pública; se iguala lo que describen.

### Supuestos (los resuelve la tarea 41)
- La cápsula tapa del todo la isla de HyperOS, o esta se puede apagar.
- La ventana aguanta cambios de tamaño fluidos y un consumo razonable.

### Diseño
- Interruptor "Cápsula propia" frente a "Isla de HyperOS". Apagado, todo sigue como hoy.
- Con la cápsula activa, la app deja de publicar sus islas en HyperOS y pasa el mismo contenido a la cápsula. Con el teléfono bloqueado sigue la píldora de HyperOS.
- Los ajustes usan la tabla actual de preferencias, sin cambio de esquema.

### Tareas
- [~] 41. Prueba previa: cápsula mínima con clima y música real; medir solapamiento, fluidez y memoria. **Si falla, parar y consultar.**
  Validada por el usuario: con música real no asoma la isla de HyperOS.
- [~] 42. Modelo de contenido y prioridad de la cápsula, con pruebas unitarias (41)
- [~] 43. Cápsula: reposo, burbuja y tarjeta expandida para música, mensajes con respuesta, temporizador, llamada, carga y descargas (42)
- [~] 44. Gestos asignables: toque, doble toque, toque largo por mitades, y deslizar a izquierda, derecha, arriba y abajo. Acciones: las actuales más pausar o reanudar, canción siguiente y anterior, captura, bloquear pantalla, abrir la app del aviso, borrar, ocultar y cambiar de isla (43)
- [~] 45. Apariencia: ancho, alto, posición, esquinas, borde, opacidad, color negro, Material You, de la carátula o propio, color por tipo, forma y giro de la carátula, velocidad de animación. Vista previa en los ajustes (43)
- [ ] 46. Tarjetas: apps y contactos favoritos, brillo, volumen, linterna, velocidad de red, notas y código de barras (43)
- [ ] 47. Pantalla de ajustes, textos en español e inglés y copia de seguridad de los ajustes nuevos (44-46)
- [ ] 48. Suite completa, prueba en el teléfono y versión normal (47)

### Aceptación
- Cada gesto hace la acción elegida; cada ajuste visual se ve al momento.
- Nunca se ven dos islas a la vez con el teléfono desbloqueado.
- Al apagar la cápsula vuelve la isla de HyperOS sin reiniciar.

### Exclusiones
- Widgets de otras apps dentro de la cápsula y desplazar otra app hasta arriba: esto último exige leer el contenido de la pantalla.

### Riesgos
- Con doble toque asignado, el toque simple espera unos 300 ms.
- La isla de música de HyperOS puede asomar o parpadear debajo de la cápsula.
- Más memoria que ahora: hay una ventana dibujada siempre.
- Si HyperOS detiene el servicio de accesibilidad, la cápsula desaparece hasta que se reactive.
- Los contactos favoritos piden un permiso nuevo; solo se solicita si el usuario usa esa tarjeta.

Estado de la 41: cápsula mínima instalada (`service/capsule/`), con interruptor en los ajustes de gestos. Comprobado en el teléfono: clima, retirada ante un aviso, vuelta, y encendido y apagado. En reposo: 0 fotogramas y 30 ms de CPU en 20 s; memoria 72 MB frente a 42 MB más 18 MB en swap antes. Falta con música real: solapamiento con el reproductor de HyperOS, fluidez al abrir la tarjeta y consumo de las barras. Mientras dure la prueba, la cápsula se aparta cuando la app publica una isla en HyperOS.

Orden de islas en HyperOS, medido con 14 parejas: primero `islandProperty` 1, luego 2, y 0 al final; después `islandPriority` menor; después la más reciente. Lo usa `PlacedIsland.front` para saber qué aviso se desliza.

Revisión del 2026-12-30: corregidos nueve hallazgos (aviso equivocado al deslizar, interruptor de toques, música sin clima, pantalla completa, zona muerta de la tarjeta, reposición de la píldora, carátulas anchas, "Hoy" tras medianoche, textos repetidos).

Estado de la 42 y la 43: `ShizukuManager` pasa cada isla de la app por `CapsuleIslands.take`. Con la cápsula visible, la isla no llega a HyperOS; al ocultarse la cápsula (bloqueo, pantalla completa, giro o isla con vista propia) vuelve a HyperOS. `IslandContent` lee el `miui.focus.param` que ya generan los traductores, así que no hay código por tipo de aviso. Las apps configuradas con Live Updates de Android no traen ese dato y se leen del aviso estándar. Orden: lo más reciente primero y el clima al final. Segundo elemento: burbuja; al tocarla pasa delante. Deslizar a un lado borra, hacia arriba oculta. Las islas de widgets siguen en HyperOS y la cápsula se aparta.

Consumo con música antes del cambio: 1270 ms de CPU y 170 fotogramas en 15 s. Las barras pasan de 160 a 300 ms por paso. **Pendiente medir de nuevo.**

Limpieza de memoria de Xiaomi al bloquear (`LockScreenClean`): fuerza el cierre de la app y Android le quita el permiso de accesibilidad. La píldora de HyperOS vuelve sola (`IslandGestureService.isRunning`), pero la cápsula no puede reactivarse. El usuario debe excluir la app de esa limpieza.

Estado de la 44: `IslandTrigger` (ocho gestos, cada uno con su ajuste guardado) y acciones nuevas en `IslandAction`. Salvo los toques largos, solo valen con la cápsula propia, porque HyperOS se queda con parte de los toques en su isla. El toque simple solo espera a un segundo toque si el doble toque tiene acción.

Estado de la 45: `CapsuleStyle` guarda toda la apariencia en un solo ajuste (JSON) y limita los valores fuera de rango. `CapsuleColors` elige fondo y color de texto por contraste. `CapsuleStyleCard` tiene los controles y una vista previa hecha con el mismo código de la cápsula. El giro de la carátula solo existe en la tarjeta abierta, para no redibujar la pantalla en reposo. El tipo de aviso viaja en `hyper_island_type`. **Siguiente paso: 46, solo cuando el usuario lo pida.**

## Octava versión: aspecto más cercano a las apps de terceros (aprobada)

### Objetivo
Que la cápsula propia tenga el color, el movimiento y el reproductor de dynamicSpot y Material Capsule. Código propio, sin dependencias nuevas ni ajustes nuevos.

### Hechos
- dynamicSpot, según sus notas de versión: visualizador con el color de la carátula, barra de reproducción táctil y colores Material You. Material Capsule, según reseñas: estilo Material 3 Expressive.
- En la cápsula actual las barras son blancas o negras, no hay barra de reproducción, los botones de música son iconos sueltos, el contenido cambia con un fundido simple y la burbuja aparece de golpe.
- `NowPlaying` no lee posición ni duración; el `MediaController` que guarda sí las ofrece.

### Tareas
- [~] 49. Color de acento: sacar un color vivo de la carátula, con contraste suficiente sobre el fondo. Lo usan las barras y el reproductor. Prueba unitaria del contraste y de las carátulas grises.
- [~] 50. Tarjeta de música: barra de reproducción arrastrable con tiempos, botón central relleno con el acento, botones laterales más suaves, icono de la app sobre la carátula y degradado suave con el color de la carátula. Sin duración (radio, directos), sin barra. Prueba unitaria de la posición y los tiempos (49)
- [~] 51. Movimiento: el contenido entra con escala y fundido; la burbuja sale de la cápsula y vuelve a ella con rebote; los botones se encogen al pulsarlos. Respeta la velocidad elegida.
- [~] 52. Tarjetas de avisos: degradado suave con el color del aviso, primer botón relleno con ese color y barra de progreso más gruesa y animada (49)
- [~] 53. Suite completa, prueba en el teléfono, medir CPU en reposo y con música, instalar la versión normal (50-52)

### Aceptación
- Todo texto e icono se lee sobre cualquier carátula y con cualquier fondo elegido en Apariencia.
- En reposo sin música: 0 fotogramas. Con música: no más consumo que ahora.
- Un color elegido por el usuario en Apariencia manda sobre el degradado.

### Exclusiones
- Desenfoque del fondo: Android desenfoca la pantalla entera detrás de la ventana, no solo la cápsula.
- Visualizador con el sonido real: exige permiso de micrófono y gasto constante. Las barras siguen simuladas.
- La tarea 46 (favoritos, notas, linterna...) añade funciones, no aspecto; sigue aparte.

### Riesgos
- La barra de reproducción recibe el arrastre lateral, que en el resto de la tarjeta la cierra.
- Hay más dibujo con la tarjeta abierta; la posición se actualiza una vez por segundo y solo con ella abierta.

Estado de la octava versión (2026-12-30): 49 a 53 hechas, a falta de que el usuario las valide. `NowPlaying` guarda el color vivo de la carátula y la duración; `Ink.accent` lo aclara u oscurece hasta un contraste de 3; `capsuleGlow` solo actúa con fondo negro y sin color propio por tipo. La posición se lee una vez por segundo con la tarjeta abierta. En el teléfono, con un reproductor simulado: arrastre, pausa, cierre al deslizar, carátula gris y canción sin duración. Consumo: 680 ms de CPU y 100 fotogramas en 15 s con música (antes 1270 y 170); 0 y 0 en reposo. **Siguiente paso: validación del usuario con música real.**

## Novena versión: avisos a gusto del usuario, abiertos y cerrados (aprobada)

### Objetivo
Que el usuario decida cómo se ve cada aviso en la cápsula propia, cerrado y abierto, con vista previa. Los avisos del panel de Android quedan fuera: los dibuja HyperOS.

### Hechos
- `CapsuleStyle` ya guarda la apariencia en un solo ajuste (JSON) y rellena con valores por defecto lo que falta. Los controles nuevos caben ahí, sin cambio de esquema.
- Los tamaños, líneas, botones e intensidad de la luz de `IslandViews` son hoy constantes.
- dynamicSpot, según sus notas de versión: color por app, color automático según la app y estilo de icono.

### Tareas
- [~] 54. Modelo: campos nuevos en `CapsuleStyle` con límites, y app de origen en `CapsuleIsland`. Pruebas: un estilo guardado antes conserva sus valores; altura de la tarjeta con cada tamaño y número de líneas; orden de prioridad de los colores.
- [~] 55. Aviso cerrado: tamaño del texto e icono; forma del icono (original, redondeada, círculo); mostrar icono y texto, solo icono o solo texto; texto largo cortado o desplazado una vez (54)
- [~] 56. Aviso abierto: tamaño del texto; líneas del mensaje (1 a 6); tamaño de la foto; icono de la app sobre la foto; nombre de la app y hora; intensidad de la luz (0 a 60 %); botones rellenos, suaves o con borde; segundos que permanece abierto (54)
- [~] 57. Color de los avisos: el del aviso, el del icono de la app o uno elegido por app. Prioridad: por app, por tipo, automático (54)
- [~] 58. Ajustes: tarjeta "Avisos" con pestañas Cerrado y Abierto, y vista previa de un mensaje de ejemplo con el mismo código que la cápsula. Textos en español e inglés. Comprobar que la copia de seguridad incluye `capsule_style` (55-57)
- [~] 59. Suite completa, prueba en el teléfono con avisos simulados, consumo en reposo, versión normal (58)

### Aceptación
- Sin tocar nada, los avisos se ven igual que ahora.
- Con el texto más grande y seis líneas, nada se corta ni sale de la pantalla.
- El texto se lee con cualquier color elegido.
- En reposo, 0 fotogramas: el texto desplazado se detiene tras una pasada.

### Exclusiones
- Avisos del panel de Android y de la pantalla de bloqueo: los dibuja HyperOS.
- Estilos listos para elegir, tipografías propias y estilo distinto completo por app: solo si el usuario los pide.

### Riesgos
- Las pruebas simuladas no deben tocar avisos reales: usar solo identificadores propios y no simular el gesto de borrar.

Estado de la novena versión (2026-12-30): 54 a 59 hechas, a falta de que el usuario las valide. `NoticeStyle` va dentro de `CapsuleStyle`; `islandCardHeight` mide los textos; `CapsuleApp` sale de la clave del aviso original. La copia de seguridad guarda todos los ajustes, incluido `capsule_style`. 835 pruebas. Visto en el teléfono con mensajes simulados: seis líneas, solo imagen, solo texto, color por app y la pestaña Cerrado de los ajustes. Sin ver: botones, pestaña Abierto y selector de apps. Sin medir: consumo en reposo.

## Décima versión: la personalización de Material Capsule (aprobada)

### Objetivo
Igualar la personalización visual que muestra la ficha de Google Play de Material Capsule. Código, iconos y textos propios.

### Hechos (ficha y capturas, 2026-12-30)
- Ya lo tenemos: tamaño, posición, opacidad, borde, esquinas, colores por tipo, Material You como fondo, formas y giro de la carátula, icono de la app sobre la foto, botones de los avisos, gestos y copia de seguridad.
- Falta: formas onduladas en iconos y botones, barra de progreso ondulada, paletas para los acentos, halo de luz alrededor de la cápsula cerrada, aviso cerrado con icono de la app y foto, botones pequeños a la derecha, eventos con dos iconos y ajustes agrupados en secciones.
- `MaterialShapes` y `LinearWavyProgressIndicator` ya vienen en la versión de Material 3 del proyecto: sin dependencias nuevas.

### Tareas
- [~] 60. Formas: añadir flor, galleta, trébol y gota a la carátula, la foto del aviso, el botón de reproducir y los iconos de acceso.
- [~] 61. Barra ondulada o recta en música y descargas; solo se mueve con la tarjeta abierta.
- [~] 62. Paleta de acentos: del contenido, Material You o un color propio, para barras, botones y progreso.
- [~] 63. Halo alrededor de la cápsula cerrada al llegar un aviso: apagado, breve o fijo, con su intensidad.
- [~] 64. Avisos: cerrado con icono de la app a la izquierda y foto a la derecha; abierto con nombre en color y botones compactos a la derecha o anchos.
- [~] 65. Eventos (carga, wifi, Bluetooth, sonido): dos iconos de color a los lados de la cámara, sin texto (60)
- [~] 66. Ajustes en pantalla propia, con secciones Cápsula, Avisos, Música y Eventos, y vista previa fija arriba (60-65)
- [~] 67. Suite completa, prueba en el teléfono, consumo y versión normal (66)

### Aceptación
- Los valores por defecto conservan el aspecto actual.
- En reposo, 0 fotogramas; el halo fijo no se anima.

### Exclusiones
- Tarjetas nuevas (accesos directos, códigos de barras, widgets, notas, buscador, velocidad de red): son funciones, no aspecto. Tarea 46.

Estado de la décima versión (2026-12-30): 60 a 67 hechas, a falta de que el usuario las valide. `CapsuleLookScreen` sustituye a `CapsuleStyleCard` y `NoticeStyleCard`; se abre desde la tarjeta de gestos. `CapsuleEvent` viaja en `hyper_island_type`. De paso: el segundo interruptor seguido (wifi, sonido...) iba a HyperOS en vez de a la cápsula.

## Undécima versión: temas y tarjetas propias (aprobada)

### Objetivo
Cambiar todo el aspecto con un toque y abrir desde la cápsula tarjetas útiles que el usuario arma con sus piezas.

### Hechos
- Un tema es un `CapsuleStyle` con nombre: no hace falta código de dibujo nuevo.
- El panel (`PanelActivity`) ya tiene linterna, brillo, volumen, temporizadores, apps elegidas, batería de Bluetooth y memoria. Son funciones privadas: se comparten, no se copian.
- `IslandAction` ya permite asignar cualquier gesto a una acción nueva.

### Tareas
- [~] 68. Temas incluidos: iPhone, Expresivo, Neón, Cristal, Retro y Pastel. Prueba: todos se pueden leer y sobreviven al guardado.
- [~] 69. Temas propios: guardar el aspecto actual con nombre, aplicar, renombrar y borrar. Aplicar uno conserva los colores por app. Sección Temas al principio de la pantalla de aspecto, con miniatura real de cada uno (68)
- [~] 70. Modelo de tarjeta: nombre, color, y de una a cuatro piezas ordenadas; hasta cinco tarjetas en un solo ajuste (JSON). Pruebas de guardado y límites.
- [~] 71. Piezas: apps, linterna con temporizadores, brillo, volumen, clima, batería y memoria, y nota rápida. Comparten código con el panel (70)
- [~] 72. Abrir en la cápsula: acción "Mis tarjetas" para cualquier gesto; deslizar a los lados cambia de tarjeta, hacia arriba cierra. Un aviso nuevo pasa delante (71)
- [~] 73. Editor: sección Tarjetas con vista previa, añadir, ordenar y quitar piezas (72)
- [~] 74. Suite completa, prueba en el teléfono, consumo en reposo y versión normal (69, 73)

### Aceptación
- Aplicar un tema es un toque y se puede volver al aspecto anterior.
- Sin tarjetas creadas, nada cambia.
- En reposo, 0 fotogramas: las piezas solo leen datos con la tarjeta abierta.

### Exclusiones
- Contactos favoritos (permiso nuevo), velocidad de red (lectura continua), códigos de barras y widgets de otras apps: solo si el usuario los pide.

### Riesgos
- La nota se escribe en la app: el teclado no funciona bien sobre una ventana de accesibilidad.

Estado de la undécima versión (2026-12-30): 68 a 74 hechas, a falta de que el usuario las valide. Los temas incluidos conservan tamaño y posición, además de los colores por app. Ajustes nuevos: `capsule_themes` y `capsule_cards`. La nota se escribe en `NoteActivity`. Suite: 842 pruebas, 0 fallos.

## Duodécima versión: lados, posición e iconos a elección (aprobada)

### Objetivo
El usuario decide qué se ve a cada lado de la cámara, dónde exactamente, con qué icono, y cuánto mide y dónde está la cápsula, para todas las apps o para una sola.

### Hechos
- Hoy cada tipo dibuja sus lados por su cuenta: `IslandRest`, `EventRest`, `MusicRest`, `WeatherRest`. Solo los avisos se pueden cambiar, y los dos lados a la vez.
- Ya hay ancho (30-46 %), alto (80-130 %), X (±40 dp) e Y (0-12 dp), con límites estrechos. La tarjeta abierta no se puede mover ni cambiar de ancho.
- `material-icons-extended` ya está en el proyecto: no hace falta una dependencia para los iconos.

### Diseño
- `SideStyle` (qué muestra, icono, color, tamaño, X, Y) para izquierda y derecha. Vale el más concreto: app, después tipo (música, clima, temporizador, carga, evento, mensaje, llamada, descarga), después todos.
- Sin cambios guardados, cada lado sigue en automático: el aspecto actual.
- Iconos guardados por nombre; uno desconocido vuelve a automático.

### Tareas
- [~] 75. Modelo `SideStyle` con herencia app > tipo > todos, límites y guardado en `capsule_style`. Pruebas: herencia, estilos viejos iguales, nombre de icono desconocido.
- [~] 76. Un solo dibujo de lados para avisos, eventos, música y clima: automático, nada, icono de la app, foto o carátula, icono elegido, texto, título, nombre de la app, tiempo, progreso, hora y batería. Los mismos en la izquierda y en la derecha (75)
- [~] 77. Colocación de cada lado: X e Y de 1 en 1 dp, tamaño de icono y de texto. Arrastrando en la vista previa o con controles - y + (76)
- [~] 78. Cápsula: ancho 20-100 %, alto 60-200 %, X ±150 dp, Y hasta 60 dp, ancho propio para avisos con texto. Tarjeta abierta: ancho, X e Y. La franja de gestos y la burbuja siguen a la cápsula. Pruebas de límites (75)
- [~] 79. Selector con unos 200 iconos por categorías, buscador y color propio (75)
- [~] 80. Pestaña "Lados": elegir a qué se aplica (todos, tipo o app), lado, contenido, icono y posición, con vista previa y volver a automático (76, 77, 79)
- [~] 81. Suite completa, prueba en el teléfono, consumo en reposo y versión normal (78, 80)

### Aceptación
- Cualquier contenido puede ir a cualquier lado, para todas las apps o para una.
- Sin tocar nada, la isla se ve igual que ahora.
- En reposo, 0 fotogramas; la hora se actualiza una vez por minuto.

### Límites y riesgos
- La cámara ocupa el centro: lo que se mueva hasta ahí queda tapado. La vista previa la dibuja.
- Hacia arriba solo se llega al borde de la pantalla: la cápsula ya está casi pegada.
- Más pequeña o apartada, asoma la isla vacía de HyperOS.
- Una cápsula grande cubre más barra de estado y sus toques.

### Exclusiones
- Imágenes propias de la galería como icono y paquetes de iconos: solo si el usuario los pide.

Estado de la duodécima versión (2026-12-30): 75 a 81 hechas, a falta de que el usuario las valide. Dibujo común en `Sides.kt`; modelo en `SideStyle.kt`; 268 iconos en `CapsuleIcon.kt`; ajustes en `SideSettings.kt`. Todo se guarda en `capsule_style`. Los temas conservan los lados elegidos. Suite: 850 pruebas, 0 fallos.

## Aviso de cápsula caída (aprobado por el usuario)

**Objetivo:** avisar cuando la cápsula propia está activada pero el servicio de accesibilidad no corre, porque Xiaomi se lo quitó.

Hechos: `PermanentIslandManager` ya combina `ownCapsuleFlow` e `IslandGestureService.isRunning`; `ServiceHealthNotifier` y su canal ya existen. Tras la limpieza de Xiaomi la app vuelve sola, y entonces se detecta la caída.

### Tareas
- [x] 82. Prueba y flujo `capsuleDown(wanted, running)`: verdadero solo si la cápsula sigue caída 10 s; falso enseguida al volver o al apagarla.
- [x] 83. `ServiceHealthNotifier.showCapsuleDown` y `cancelCapsuleDown`: un aviso, sin repetir sonido, que al tocarlo abre los ajustes de accesibilidad. Se retira solo. Textos en inglés y español (82)
- [x] 84. Conectarlo en `PermanentIslandManager` (83)
- [x] 85. Suite completa, `assembleRelease`, instalación y prueba en el teléfono: apagar accesibilidad, ver el aviso, encenderla, ver que se retira (84)

### Exclusiones
- Reactivar el permiso solo: Android no lo permite a una app normal.
- Ajuste para apagar el aviso: ya se puede silenciar el canal "Estado del servicio".

### Riesgos
- Si el usuario quita el permiso a propósito con la cápsula activada, también avisa.
- Si Xiaomi no deja volver a la app, no hay quien avise.
- Reinstalar encima puede apagar accesibilidad; habría que volver a activarla.

Sin dependencias, permisos ni cambios de base de datos. Verificar: `./gradlew testDebugUnitTest assembleRelease`.

Estado: 851 pruebas, 0 fallos; release instalada. Con accesibilidad activa no sale ningún aviso al arrancar. Confirmado por el usuario en el teléfono: el aviso sale y la cápsula vuelve. Sin probar: la limpieza real de Xiaomi al bloquear.

## Jerarquía de avisos, ondas de música y respuesta (aprobado por el usuario, con permiso de micrófono y estilos actuales)

**Objetivo:** que salgan los avisos de Google y Xiaomi, que el foco siga la jerarquía del usuario, que la música se vea como ondas que reaccionan al sonido y que responder sea más cómodo.

### Hechos
- `isAppAllowed` descarta sin dejar rastro todo aviso de una app no activada en la biblioteca. La biblioteca solo lista apps con icono, así que `com.google.android.gms` no se puede activar.
- Google Calendar no está instalado en el teléfono (sí Xiaomi Calendar). Drive, Meet, Gmail y Wallet sí, con permiso para avisar.
- `CapsulePolicy.order` pone delante lo más reciente. La lista de "Prioridad de apps" no influye: `handleLimitReached` no se llama desde ningún sitio.
- No hay ningún filtro por app abierta. En `CapsuleIslands.read`, un aviso con `FLAG_ONLY_ALERT_ONCE` cuenta como repetido y no se anuncia.
- `Bars` repite alturas fijas; no escucha nada.
- `InlineReplyService` es una barra inferior sin remitente ni mensaje; pierde el texto al tocar fuera o si el envío falla. `BaseTranslator` quita "Responder" cuando se elimina el aviso original.
- No existe DESIGN.md.

### Supuestos
- La causa de que falten Google y Xiaomi es la lista de apps activadas. Sin comprobar: el teléfono no deja leerla por USB.
- La causa del caso "WhatsApp abierto" es la marca de repetido. Sin comprobar.

### Diseño
- Niveles: 0 llamadas; 1 Teams, ClickUp e IA (Claude, ChatGPT, Gemini); 2 WhatsApp y redes sociales; 3 Google; 4 sistema, Xiaomi y demás apps; 5 música; 6 clima. Dentro de un nivel, lo más reciente.
- El nivel más alto ocupa la cápsula y se abre solo. Uno inferior que llega va a la burbuja si es el segundo; si no, espera turno. Cambiar a mano sigue funcionando hasta que llegue algo nuevo.
- Una sola vez se activan las apps instaladas de los niveles 1 a 3, las de Xiaomi con icono y `com.google.android.gms`. Después se pueden apagar y se respeta. En Google y Xiaomi se ignoran los avisos permanentes de servicio y los de importancia mínima.
- Ondas: `Visualizer` de Android sobre la salida de sonido, solo con música sonando, pantalla encendida y cápsula visible. Nada se guarda ni se envía. Sin permiso o sin señal, onda simulada.
- Respuesta: mejorar la pantalla actual, no crear otra.

### Tareas
- [x] 86. Registrar en Diagnóstico el descarte por app no activada. Con avisos reales, confirmar las dos causas supuestas; si son otras, parar y replantear
- [x] 87. Activación única de las apps y filtro de avisos permanentes. Pruebas: se activan una vez, apagar una se respeta, servicio permanente ignorado (86)
- [x] 88. Nivel por app y tipo en `CapsulePolicy.order` y `lead`. Pruebas: Teams antiguo delante de WhatsApp nuevo, llamada delante de todo, clima último, cambio a mano
- [~] 89. Mensaje nuevo con la app abierta: se anuncia si cambia el contenido. Prueba con `FLAG_ONLY_ALERT_ONCE` (86)
- [x] 90. Demo visual de la onda y de la respuesta; esperar el visto bueno del usuario
- [x] 91. Comprobar en el teléfono que `Visualizer` da señal desde el servicio, si enciende el punto verde del micrófono y cuánto gasta. Si no da señal, avisar antes de seguir (90)
- [x] 92. Onda en la cápsula y en la tarjeta de música, en lugar de `Bars`. Prueba del cálculo de niveles (91)
- [~] 93. Respuesta: remitente y mensaje a la vista, respuestas rápidas que traiga la app, borrador conservado, error visible sin perder el texto, y "Responder" también al quitar el aviso original. Pruebas del borrador y del envío fallido (90)
- [~] 94. Suite completa, `assembleRelease`, instalación y prueba en el teléfono (87-89, 92, 93)

### Aceptación
- Un aviso de Drive, Gmail o Xiaomi Calendar sale en la cápsula.
- Con Teams y WhatsApp a la vez, Teams tiene el foco aunque WhatsApp llegue después.
- Un chat nuevo de WhatsApp sale mientras se está en otra conversación.
- La onda cambia con el volumen de la canción y se aplana en pausa. En reposo, 0 fotogramas.
- Un envío fallido no borra lo escrito.

### Aprobaciones aparte
- Permisos nuevos: `RECORD_AUDIO` (lo exige `Visualizer`) y `MODIFY_AUDIO_SETTINGS`.
- Base visual: crear DESIGN.md o usar los estilos actuales.

### Riesgos
- Más apps activadas son más avisos en la cápsula.
- Un aviso de nivel 1 sin atender mantiene el foco hasta que caduca o se descarta.
- La onda gasta más que las barras; algunas apps no dejan escuchar su sonido.

### Exclusiones
- Pantalla para editar los niveles. Con la cápsula apagada o el teléfono bloqueado, el orden lo decide HyperOS.
- Sin dependencias ni cambios de esquema.

Verificar: `./gradlew testDebugUnitTest assembleRelease`. Siguiente paso: aprobación.

Estado (2027-01-01): 86, 87, 88 y 90 hechas. 92 y 93 programadas e instaladas; 862 pruebas, 0 fallos. No se activan Mi Picks ni los juegos de Xiaomi (solo publicidad).
- 86: con WhatsApp en primer plano, sus mensajes nuevos sí generan isla (17:49:18, 17:49:26 y 17:50:11). La causa supuesta de la 89 queda descartada; falta que el usuario diga si los ve. Un aviso de la app de Google también generó isla. No se pudo probar que las apps estuvieran apagadas antes.
- 91: `Visualizer` da señal real (-2255 a -2601 mB con YouTube Music). Sin punto verde en la captura de la barra. El medidor se cierra al pausar.
- 92: el nivel se compara con los momentos cercanos, porque la música casi no varía (3 dB). Gasto con la onda en la cápsula: unos 2000-2300 ms de CPU en 10 s y 13 fotogramas por segundo; en pausa, 0 fotogramas. Las barras gastaban unos 850 ms en 10 s. `gfxinfo` cuenta cada fotograma dos veces.
- Hallazgo: el aviso de depuración USB es permanente y de nivel sistema, así que deja la música en la burbuja mientras el cable está puesto.
- 93: falta responder de verdad desde el teléfono, también con el aviso original quitado.
- Registros temporales quitados; 863 pruebas, 0 fallos; instalada.

## Elegir isla al deslizar, menos gasto y respuestas desde la barra (aprobado, 2027-01-01)

### Hechos
- Deslizar la cápsula a los lados borra el aviso (`IslandTrigger`, valor inicial `DELETE`). Ya existe `SWITCH`, que solo avanza.
- `CapsulePolicy.lead` olvida lo elegido a mano cuando llega cualquier cosa nueva, aunque sea de un nivel inferior.
- Gasto medido: en reposo, 10 ms de CPU en 30 s. Con la onda a la vista, 2000-2300 ms en 10 s: sobre todo el dibujo (`RenderThread` 800 ms e hilo principal 620 ms en una muestra de 10 s).
- No hay ningún filtro para los mensajes propios: `resolveNotificationContent` muestra el texto más reciente, sea de quien sea.

### Supuesto
- Al responder desde la barra, WhatsApp vuelve a publicar el aviso con la respuesta como último mensaje. Se confirma en la 98 antes de arreglarlo.

### Diseño
- Con dos o más cosas, a la izquierda pasa a la siguiente y a la derecha a la anterior, en orden de jerarquía y dando la vuelta. El clima cuenta. Con una sola, borra, como hoy.
- Lo elegido se queda hasta que llega algo nuevo de su nivel o superior, desaparece o se elige otra cosa. Lo inferior va detrás.
- El contenido se desliza en el sentido del dedo. Borrar: abrir la tarjeta y deslizarla a un lado. Ocultar: hacia arriba. Si el usuario cambió esos gestos en ajustes, se respeta.
- Onda: menos coste por fotograma, sin cambiar su aspecto. Quieta con el ahorro de batería activo.
- Último mensaje propio: no crea isla, cierra la que haya, pulsa "marcar como leído" si la app lo ofrece y quita el aviso. Solo si la conversación tiene también mensajes de otra persona o historial de respuesta, para no ocultar apps que no indican el remitente.

### Tareas
- [x] 95. `CapsulePolicy`: anterior y siguiente, y `lead` por nivel. Pruebas: ida y vuelta, una sola cosa, llega algo inferior, igual y superior
- [x] 96. Gestos laterales con esas reglas y animación en el sentido del dedo (95)
- [x] 97. Onda: reducir el coste de dibujo y pararla con ahorro de batería. Meta: 850 ms o menos en 10 s, lo de las barras antiguas
- [x] 98. Confirmar el supuesto con una respuesta real: registrar solo app, número de mensajes y si el último es propio, nunca el texto. Si es otra cosa, replantear
- [x] 99. Mensaje propio: sin isla, leído y fuera. Pruebas: propio, ajeno, grupo, sin remitente (98)
- [~] 100. Medir el gasto al llegar avisos y con la pantalla apagada; corregir solo lo que salga alto
- [x] 101. Suite, `assembleRelease`, instalación, prueba en el teléfono y quitar registros temporales (95-100)

### Riesgos
- Quitar un aviso propio borra también de la barra los mensajes anteriores de ese chat; siguen en la app.
- Una app sin botón "marcar como leído" puede conservar el chat como no leído.

### Exclusiones
- Sin dependencias, permisos ni cambios de esquema.

Estado (2027-01-01): 869 pruebas, 0 fallos. 
- 96 y 99: programadas; falta verlas en el teléfono.
- 98: confirmado. Tras responder, WhatsApp republica con el último mensaje a nombre del usuario y sin botón "marcar como leído". El historial de respuesta también viene en mensajes ajenos: no basta por sí solo.
- 97: cada fotograma cuesta unos 11 ms sea cual sea el dibujo (un rectángulo, igual), así que solo baja el gasto dibujar menos. La onda de la píldora va a unos 6 fotogramas por segundo y la de la tarjeta a 13. Medido: 1060, 1450 y 1100 ms en 10 s (antes 2000-2300). No llega a la meta de 850. En pausa, 0.
- 100: en reposo, 10 ms en 30 s; un aviso de WhatsApp, unos 40 ms (una muestra). Falta medir con la pantalla apagada.
- Código de medida quitado; versión final instalada; 869 pruebas, 0 fallos.
- Sin explicar: la música elegida perdió el sitio frente al aviso USB una vez (18:42). Si se repite, registrar `choose` y `since`.
- El usuario validó en el teléfono el cambio al deslizar y las respuestas de WhatsApp (96 y 99).

## Avisos siempre en la píldora pequeña (pedido por el usuario, 2027-01-01)
- [x] 102. Ningún aviso se abre solo, salvo llamadas o si el usuario da un tiempo en "Se abre solo". Pruebas en `NoticeStyleTest`
- [x] 103. Mensajes y avisos normales: icono de la app y nombre o título (`IslandContent.named`). La tarjeta conserva foto y texto. Pruebas en `IslandContentTest`
- [x] 104. 872 pruebas, 0 fallos; instalada y validada por el usuario. PR #2 fusionado (`b8039b9`)

## Avisos permanentes detrás de la música y nivel por app (aprobado, 2027-01-01)

### Hechos
- Todas las islas se publican como permanentes (`setOngoing(true)`), así que esa marca no distingue el USB de un mensaje. Las propias se reconocen por su número; las de otras apps, por el aviso original (`sbn.isOngoing`).
- "Prioridad de apps" y sus tres modos no hacen nada: `handleLimitReached` no se llama. Sale en `PrioritySettingsScreen`, `AppPriorityScreen` y una página del asistente inicial.
- El nivel de cada app está fijo en `NoticeLevel.of`.

### Diseño
- Orden: llamadas, trabajo e IA, redes, Google, sistema, música, permanentes, clima. Los permanentes siguen al deslizar y en la burbuja.
- Permanente: depuración USB o inalámbrica, VPN y avisos normales fijos de otras apps. No lo son: descargas, temporizadores, navegación, llamadas, carga, grabación de pantalla ni cámara o micrófono en uso.
- Un permanente nuevo nunca quita el sitio a la música ni a lo elegido a mano.
- "Nivel de las apps" sustituye a "Prioridad de apps": lista de las apps activadas, y para cada una Trabajo e IA, Mensajes y redes, Google o Resto. Lo no tocado usa el nivel de ahora, y se puede volver a él. Las llamadas siempre van primero.
- Los niveles elegidos se guardan en los ajustes que ya existen y entran en la copia de seguridad. Sin cambio de esquema. El orden viejo guardado se ignora.
- Base visual: los estilos actuales de la app.

### Tareas
- [x] 105. Nivel `BACKGROUND` en `NoticeLevel` y `CapsulePolicy` (orden y elección). Pruebas: USB detrás de la música, sistema breve delante, permanente nuevo no quita lo elegido, sin música va delante del clima
- [x] 106. Marcar como permanentes la depuración, la VPN y los avisos fijos de otras apps. Pruebas con descarga, temporizador y navegación fuera (105)
- [x] 107. Guardar y leer el nivel elegido por app, y aplicarlo a los avisos nuevos. Pruebas: elegido, sin elegir, valor dañado, llamada siempre primero, el filtro de servicios de Google y Xiaomi no cambia
- [x] 108. Pantalla "Nivel de las apps" en lugar de la actual; quitar los modos sin efecto, su página del asistente y el código muerto. Incluir la copia de seguridad (107)
- [~] 109. Suite, `assembleRelease`, instalación y prueba en el teléfono con cable y música (105-108)

### Riesgos
- Al quitar una página del asistente cambian los números de las siguientes: comprobar el recorrido entero.
- Una app que marque como fijo un aviso importante lo verá detrás de la música.

### Exclusiones
- Niveles por chat o por tipo de aviso. Con la cápsula apagada o el teléfono bloqueado, el orden lo decide HyperOS.
- Sin dependencias ni permisos nuevos.

Estado (2027-01-01): programado e instalado en `feat/app-levels`, sin commit. 877 pruebas, 0 fallos.
- Falta que el usuario pruebe la pantalla "Nivel de las apps". El asistente inicial se revisó en el código, no se recorrió: exige borrar los datos de la app.

## Las demás redes sociales se comportan como WhatsApp (aprobado, 2027-01-01)

Objetivo: que los avisos de Telegram, TikTok, Facebook e Instagram sigan el mismo recorrido que los de WhatsApp.

### Hechos
- En el teléfono están Telegram, TikTok, Facebook Lite e Instagram Lite, y las cuatro publicaron avisos hoy.
- La app distingue mensajes (`MESSAGE`) de avisos normales (`STANDARD`) por la categoría `msg` o la plantilla `MessagingStyle`. Los chats de WhatsApp las llevan; los avisos de TikTok vistos en el teléfono, ninguna.
- Un `STANDARD` se trata distinto en cuatro puntos:
  1. Al tocarlo, la isla no se cierra ni se quita el aviso original: eso solo lo hace `IslandTapActivity`, reservado a `MESSAGE` (`postStandardNotification`). La isla se publica sin `FLAG_AUTO_CANCEL`, así que `openIsland` tampoco la cierra.
  2. Si la app reutiliza el mismo aviso para algo nuevo, cuenta como retoque (`IslandUpdateResolver`): no vuelve a ponerse delante.
  3. No usa el color de mensajes (`CapsuleTint.of`).
  4. Una respuesta escrita en la barra no cierra la isla: `isOwnReply` exige `MESSAGE` y `MessagingStyle`.
- `isMessagingEvent` tiene una excepción fija solo para WhatsApp (`WHATSAPP_PACKAGES`).
- La clave `android.remoteInputHistory` existe con valor nulo en avisos sin responder: hay que mirar que tenga contenido, no que exista.

### Supuestos por comprobar
- Forma de los avisos de Facebook Lite, Instagram Lite y Telegram: no había ninguno visible al analizar.
- Que las cuatro estén activadas en la app. `enableKnownAppsOnce` las activó una sola vez; si se apagaron después, siguen apagadas.

### Diseño
- Un aviso normal de una app de nivel "Mensajes y redes" se trata como `MESSAGE`, salvo si es permanente o resumen de grupo. Se decide en `detectNotificationType`, así que los cuatro puntos se corrigen a la vez.
- Cuenta el nivel de fábrica, no el que elija el usuario: mover una app de nivel cambia su orden, no su forma.
- Una respuesta con historial no vacío cierra la isla aunque la app no use `MessagingStyle`.

### Tareas
- [x] 110. Función pura en `NoticeLevel` y su uso en `detectNotificationType`. Pruebas: las cuatro apps y WhatsApp sí; permanente, resumen de grupo y app de otro nivel no
- [x] 111. `isOwnReply` con historial no vacío sin `MessagingStyle`. Pruebas: vacío o nulo no cierra, con contenido sí, WhatsApp igual que ahora (110)
- [x] 112. Registro temporal con `Log.w` (app, tipo y resultado, nunca texto) para ver en el teléfono qué pasa con un aviso real de cada app; corregir lo que salga y retirarlo (110, 111)
- [~] 113. Suite, `assembleRelease`, instalación y prueba en el teléfono (112)
  Visto 2027-01-01: mensajes reales de WhatsApp, Facebook e Instagram salen en la isla. Falta un mensaje de Telegram y otro de TikTok.

### Criterios de aceptación
- Un aviso de cada app sale en la píldora pequeña con su icono y nombre, vuelve delante si llega otro y se cierra al tocarlo.
- WhatsApp se comporta igual que ahora.

### Riesgos
- Los videos recomendados de TikTok y las sugerencias de Facebook también contarán como mensajes: mismo color y orden que un chat.
- Afecta también a X, Snapchat, LinkedIn, Discord, Reddit y Pinterest, que son del mismo nivel.
- Un traductor propio que apunte a avisos `STANDARD` de estas apps dejaría de aplicarse.

### Exclusiones
- Separar mensajes directos de publicidad dentro de una misma app. Sin dependencias, permisos ni cambios de esquema.

Verificación: `testDebugUnitTest`, `assembleRelease` y un aviso real por app. Siguiente paso: un mensaje real de Telegram y otro de TikTok (113); el registro temporal ya se retiró.

## Filtrar la publicidad de las redes (aprobado, 2027-01-01)

Objetivo: que la isla muestre lo personal de las redes y deje en la barra lo promocional.

### Hechos (canales leídos en el teléfono)
- TikTok, Facebook Lite e Instagram Lite separan sus avisos por canal, con identificadores fijos. Instagram les añade `__device__` y un código; Facebook, `_SV`; TikTok, `_associated_N`. Se comparan por el principio.
- El nombre visible del canal cambia con el idioma, así que no sirve para filtrar.
- Instagram publica un aviso del canal `badging` cerca de varios de sus mensajes directos, y Facebook uno de `110_foreground_service`. No son mensajes.
- Telegram no tiene canales de publicidad: se queda fuera del filtro.

### Diseño
- Lista de canales promocionales por app. Lo que no esté en ella se muestra: un canal nuevo o desconocido nunca hace perder un mensaje.
  - TikTok: `recommend_video_push`, `follow_new_video_push`, `live_push`, `audio_live_notify`.
  - Facebook: `pymk`, `video`, `marketplace`, `memories`, `pages_you_follow`, `updates_from_friends`, `events`, `birthday`, `stages`, `community_wellness`, `DATING`, `reminders`, `badge_stale_notif`, `110_foreground_service`.
  - Instagram: `ads`, `product_announcement`, `shopping`, `live_videos`, `igtv_video`, `first_posts`, `view_counts`, `reminders`, `badging`, `silent_badging`, `silent_tray_mobility`, `missed_notifications`, `fblite_media_upload`.
- Siguen saliendo: mensajes y solicitudes, llamadas, comentarios, menciones, etiquetas, me gusta, seguidores, solicitudes de amistad, grupos y los canales "otros".
- Lo filtrado no crea isla y el aviso original se queda en la barra, sin tocar.
- Un interruptor "Ocultar publicidad de las redes" en "Nivel de las apps", encendido de fábrica. Se guarda en los ajustes que ya existen y entra en la copia de seguridad. Sin cambio de esquema.
- Base visual: los estilos actuales de la app.

### Tareas
- [x] 114. Función pura con las listas. Pruebas: cada canal promocional fuera; mensajes, comentarios, canal desconocido, canal nulo y otras apps dentro; un canal parecido (`video` frente a `video_call`) no se confunde (113)
- [x] 115. Ajuste y su uso en `processStandardNotification`, antes de crear la isla y de quitar el original. Pruebas: encendido de fábrica, apagado, valor dañado (114)
- [x] 116. Interruptor en `AppLevelsScreen` con textos en `values` y `values-es-rES`; copia de seguridad (115)
- [~] 117. Suite, `assembleRelease`, instalación y prueba: un video recomendado de TikTok no sale y un mensaje directo sí (116)
  Visto: TikTok `follow_new_video_push`, Facebook `updates_from_friends` e Instagram `badging` no salen; los mensajes de Facebook e Instagram sí. Falta un mensaje directo de TikTok.

### Riesgos
- Si una app cambia el identificador de un canal, su publicidad vuelve a salir. No se pierden mensajes.
- El canal `other` de TikTok y Facebook mezcla cosas: se muestra, así que algo de publicidad puede colarse.

### Exclusiones
- Elegir canal por canal, otras redes (X, Snapchat, LinkedIn, Discord, Reddit, Pinterest) y quitar los avisos de la barra. Sin dependencias ni permisos nuevos.

Estado: programado en `SocialAds` e instalado. 885 pruebas, 0 fallos. Siguiente paso: un mensaje directo real de TikTok (117).

## Contador de mensajes y menos gasto de la onda (aprobado, 2027-01-01)

### Hechos
- WhatsApp manda en cada chat la lista de mensajes pendientes (`EXTRA_MESSAGES`): 3, 1 y 2 en los tres chats vistos. La app ya la lee en `extractMessageContent`, con quién escribió cada uno.
- `conversationUnreadMessageCount` vale 0 en WhatsApp: no sirve.
- Con la pantalla apagada y música sonando, `Wave` no dibuja, pero su bucle sigue despertando cada 150 ms y el medidor de sonido (`Visualizer`) sigue encendido.
- Con la pantalla encendida, la onda gasta 1060-1450 ms de procesador cada 10 s; la meta era 850. Cada fotograma cuesta lo mismo dibuje lo que dibuje, así que solo ayuda dibujar menos veces.
- X, Snapchat, LinkedIn, Discord, Reddit y Pinterest no están instaladas en el teléfono: no se pueden leer sus canales ni probar un filtro.

### Diseño
- Contador: mensajes seguidos de otras personas al final de la conversación, desde la última respuesta propia. Se ve desde 2: "Ana · 3". Si el nombre no cabe, se corta el nombre, nunca el número. Las apps que no mandan la lista se quedan como ahora.
- Onda: con la pantalla apagada o en ahorro de energía se suelta el medidor y se espera sin despertar cada 150 ms. Con la pantalla encendida, el paso de la píldora pasa de 150 a 250 ms (unos 4 dibujos por segundo). La tarjeta grande no cambia.
- Base visual: los estilos actuales de la app.

### Tareas
- [x] 118. Contar los mensajes pendientes, función pura. Pruebas: varios de otros, respuesta propia en medio, uno solo, lista vacía, mensajes sin autor (112)
- [x] 119. Llevar el número a la isla y dibujarlo en la píldora, también con nombre largo. Pruebas en `IslandContentTest` (118)
- [x] 120. Onda: soltar el medidor y dejar de despertar con la pantalla apagada; paso de 250 ms en la píldora
- [~] 121. Medir 10 s con pantalla encendida y 30 s apagada, antes y después. Suite, `assembleRelease`, instalación y prueba (119, 120)
  Falta medir con música sonando, ver el contador en pantalla y repetir el toque en Instagram con el enlace cancelado.

### Criterios de aceptación
- Tres mensajes seguidos de un chat muestran "nombre · 3"; al responder, la cuenta empieza de nuevo.
- Onda en píldora: 850 ms o menos cada 10 s. Pantalla apagada: sin despertares de la onda y medidor apagado. Al encenderla, la onda vuelve sola.

### Riesgos
- A 250 ms la onda se verá menos fluida. Si no gusta, se vuelve a 150 ms y no se alcanza la meta.
- Una app que mande también mensajes ya leídos mostraría un número mayor. Se comprueba con Telegram.

### Exclusiones
- Filtro de publicidad para las seis redes no instaladas. Sin dependencias, permisos ni cambios de esquema.

Fallo encontrado (2027-01-01 20:19): tocar un aviso de Instagram no abría la app.
- Causa: Instagram vuelve a publicar el mismo aviso 1,2 s después en el canal `badging` y cancela el enlace anterior (`PendingIntent canceled`). La isla guardaba el viejo.
- Solución: si el enlace ya no vale, `openSource` usa el del aviso actual y, si no, abre la app. Lo mismo al responder (`currentReply`).

## Carga fija y pantalla de prioridades (aprobado 2027-01-01, diseño de carga B)

### Hechos
- El clima no gana a la carga: ya es el último en `CapsulePolicy.order`. `ChargingIslandController` retira la tarjeta a los 6 s de enchufar (`VISIBLE_MS`) y, sin nada más que mostrar, queda el clima.
- Visto en el teléfono: cargando por USB, con la tarjeta de carga encendida en los ajustes, la píldora mostraba la depuración USB y no la carga.
- El orden está fijo en el código: llamadas, trabajo e IA, mensajes y redes, Google, resto, música, permanentes y clima. "Nivel de las apps" solo cambia de grupo una app, no el orden de los grupos.
- La tarjeta de carga cuenta ahora como "Resto".

### Supuesto
- "Tarjetas" son los grupos que compiten por la píldora, no las tarjetas propias del usuario.

### Diseño
- Regla de llegada (pedida por el usuario): lo que llega pasa delante 6 s, también si su grupo está por debajo, y lo que había queda en la burbuja. Después manda el orden elegido y lo nuevo pasa a la burbuja. Nunca pasa por delante de una llamada. Los permanentes no la usan. Un aviso que se repite sin novedad tampoco.
- Carga: nuevo grupo `CHARGING`, que usa la misma regla al enchufar y se queda en su puesto hasta desenchufar. Pasados los 6 s no se consulta cada 5 s: se actualiza con los avisos de batería del sistema.
- Cada cosa es una tarjeta aparte y se recorre deslizando a izquierda o derecha, como ahora.
- Diseño de la carga en la cápsula: aviso de cargando y círculo de progreso. Propuestas: A icono y círculo; B "Cargando" y círculo; C icono, porcentaje y círculo. Vatios y tiempo restante, en un ajuste apagado de fábrica. Sin ellos solo se redibuja cuando cambia el porcentaje o el estado.
- Solo con la cápsula propia visible. Apagada u oculta (apaisado, bloqueo), la carga sigue durando 6 s y no se pasa a la isla de HyperOS.
- Orden de fábrica: llamadas, trabajo e IA, mensajes y redes, Google, resto, música, carga, permanentes, clima.
- "Nivel de las apps" pasa a llamarse "Prioridades": arriba, la lista de grupos con botones de subir y bajar y "Restablecer"; debajo, las apps como ahora.
- Llamadas fijas al principio y clima fijo al final: el clima está siempre, así que por encima de otro grupo lo taparía para siempre.
- Un grupo por encima de la música le quita el sitio; por debajo, se ve deslizando. Los permanentes siguen sin interrumpir lo que el usuario eligió al deslizar.
- El orden se guarda como texto en los ajustes existentes (sin cambio de esquema) y entra en la copia de seguridad con las prioridades. Un grupo desconocido se ignora; uno que falta vuelve a su sitio de fábrica.
- Base visual: los estilos actuales de la app.

### Tareas
- [x] 122. `NoticeLevel`: grupos `MUSIC` y `CHARGING`, orden de fábrica, leer y guardar el orden. Pruebas: vacío, dañado, repetido, grupo que falta, llamadas y clima fijos
- [x] 123. `CapsulePolicy.order` y `lead` con el orden elegido y la regla de llegada. Pruebas: las actuales con el orden de fábrica; mensaje nuevo sobre música 6 s y luego burbuja; llamada nunca tapada; carga sobre clima y permanentes; elección al deslizar (122)
- [x] 124. Carga: quedarse tras los 6 s, sin consulta periódica, y no pasar a HyperOS. Diseño elegido y ajuste de vatios y tiempo, apagado de fábrica. Pruebas de `ChargingAnnouncement` y del nivel (122)
- [x] 125. Ajuste `NOTICE_ORDER`, su uso en el servicio y en `BackupManager` e `ImportPreviewScreen`. Pruebas en `AppPreferencesCacheTest` (122)
- [x] 126. Lista en `AppLevelsScreen`, textos en `values` y `values-es-rES`, nombre nuevo en el menú (125)
- [~] 127. Suite, `assembleRelease`, instalación y prueba con el cargador (123-126)

### Criterios de aceptación
- Enchufado y sin otra cosa, la píldora muestra la carga hasta desenchufar; luego vuelve el clima.
- Cambiar el orden se nota al momento en la píldora y se conserva al reiniciar la app.
- Sin tocar nada, el resto del orden queda como ahora.

### Riesgos
- Varios mensajes seguidos mantienen los mensajes delante, porque cada uno cuenta sus 6 s.
- Con vatios y tiempo encendidos, más gasto mientras carga.

### Exclusiones
- Arrastrar para ordenar, cambiar la pantalla de carga de HyperOS, ordenar avisos dentro de un grupo y ordenar las tarjetas propias. Sin dependencias ni permisos nuevos.

Verificación: `testDebugUnitTest`, `assembleRelease` y prueba en el teléfono. Estado: programado e instalado. 895 pruebas, 0 fallos. Visto en el teléfono: "Cargando" y círculo se quedan en la píldora pasados los 6 s. Siguiente paso: probar un mensaje con música, desenchufar y cambiar el orden en la pantalla.

## Acciones inteligentes: pagos, redes, rutas y viajes (aprobado y programado, 2027-01-01)

### Hechos (prueba desechable del detector actual con textos típicos de Colombia)
- "Compra por $120.000 … tarjeta *4521. Clave dinámica 839201" ofrece copiar **4521**. "Enviaste $ 45000 … Tu clave es secreta" ofrece copiar **45000**.
- Guías de Servientrega y Coordinadora ofrecen "Llamar". "Mi cuenta es 3001234567" también.
- "Placa ABC123" ofrece "Cómo llegar" (la toma por la plaza catalana `plaça`).
- "Carrera 15 # 93-60", "Cra", "Kr", "Cl", "Diagonal" y "Transversal" no se reconocen. "Calle 100 # 19-61" sí.
- `detectNotificationType` da por ruta cualquier aviso de un paquete con `maps` o `waze`: también los canales "Me gusta", "Tu área" o "Novedades de Maps". La ruta de verdad usa "Navegación GPS".
- Pagos: solo se reconoce el canal de compras de Google Wallet. Nequi (canal `Clevertap-Nequi`) sale como un aviso normal.
- "Llega en 12 min" no se aprovecha. inDrive tiene canales de estado del viaje (`01_order_state`, `02_order_state_updating`).
- Instaladas: Maps, Wallet, Nequi, inDrive, Chrome, WhatsApp, Telegram, TikTok, Facebook Lite, Instagram Lite. No: Rappi, Uber, DiDi, Waze.

### Supuestos
- "Identificar correctamente las redes" es distinguir mensaje, me gusta, comentario y seguidor, y no ofrecer botones equivocados.
- "Previo permiso" es un interruptor por app, apagado de fábrica. Solo se leen los avisos que la app ya manda, nunca la ubicación.

### Diseño
- Códigos: nunca un importe ni los dígitos de una tarjeta; gana el número que va junto a la palabra clave.
- Pagos: los avisos con importe de una lista de apps de pago muestran el importe en la píldora y el detalle en la tarjeta. Bloqueado el teléfono, no se ve el importe. Solo de esas apps: un SMS, correo o chat que diga "recibiste $50.000" nunca se presenta como pago, porque es un engaño habitual. Solo informan de algo que ya pasó (aclarado por el usuario): sin botones de pagar, aprobar ni repetir; tocarlos abre la app.
- Redes: el tipo sale del canal del aviso, con los canales ya leídos para `SocialAds`. Mensaje, como ahora; me gusta, comentario y seguidor añaden su icono junto al nombre. Un canal desconocido se queda como ahora.
- Rutas: un aviso de Maps o Waze solo es ruta si es de categoría navegación o permanente.
- Viajes y pedidos: con el permiso de la app, el aviso que trae un tiempo de llegada muestra los minutos en la píldora y el estado en la tarjeta, y se queda mientras la app mantenga su aviso. Sirve también para webs que avisen por Chrome. Una web que no manda avisos no se puede seguir.
- Nuevo grupo "Rutas y viajes" en Prioridades, detrás de las llamadas.
- Direcciones de Colombia (carrera, cra, kr, cl, diagonal, transversal, con # o No.). "Placa" deja de ser una plaza salvo escrita `plaça`.
- Guías: Servientrega, Interrapidísimo, Coordinadora y Envía ofrecen "Rastrear paquete", nunca "Llamar". Se abre la página oficial si su enlace se comprueba; si no, el rastreador general.
- El botón de enlace dice a dónde va: "Abrir rappi.com".
- Base visual: los estilos actuales de la app.

### Tareas
- [x] 128. Códigos, teléfonos y "Placa": corregir los casos de arriba. Pruebas: cada texto de Hechos, más los que ya pasan
- [x] 129. Direcciones de Colombia y guías de envío; comprobar los enlaces oficiales. Pruebas por formato
- [x] 130. Rutas de Maps y Waze solo cuando lo son. Pruebas: navegación, permanente, "Me gusta", "Tu área"
- [x] 131. Pagos de las apps de la lista, empezando por Nequi. Pruebas: recibido, enviado, rechazado, promoción con importe, mismo texto desde WhatsApp y Gmail
- [x] 132. Tipo de aviso de las redes por canal y su icono. Pruebas: cada tipo, canal desconocido (las de `SocialAds`, sin cambios)
- [x] 133. Lector de tiempo de llegada, función pura. Pruebas: "en 12 min", "1 h 5 min", "llega a las 8:40", sin tiempo, "oferta por 30 min"
- [x] 134. Tarjeta de viaje, grupo nuevo en Prioridades y permiso por app apagado de fábrica. Pruebas: sin permiso, con permiso, fin del viaje, orden guardado antes (130, 133)
- [x] 135. Botón de enlace con el dominio. Pruebas: dominio largo, `www`, dominio engañoso como `rappi.com.pago.xyz`
- [~] 136. Suite, `assembleRelease`, instalación y avisos reales de Maps, Nequi e inDrive (128-135)

### Criterios de aceptación
- Ningún texto de Hechos ofrece un botón equivocado.
- Sin permiso, una app de viajes se comporta como ahora.
- Ningún importe se ve con el teléfono bloqueado, se guarda ni se registra.

### Riesgos
- Los textos de Nequi, inDrive y Rappi no se han visto: el lector se ajustará con avisos reales. Rappi, Uber, DiDi y Waze no se pueden probar en este teléfono.
- Si una app cambia sus canales o frases, su aviso vuelve a salir como uno normal.

### Exclusiones
- Iniciar o aprobar pagos, leer la ubicación o la pantalla, mapa dibujado en la cápsula y avisos de bancos por SMS. Sin dependencias, permisos de Android ni cambios de esquema.

### Resultado
- No se encontró un enlace oficial por guía para Servientrega, Interrapidísimo, Coordinadora ni Envía: las cuatro abren el rastreador general.
- El permiso está en Acciones inteligentes, "Rutas y viajes", y no depende del interruptor general. Si "Navegación" está apagada para una app, sus viajes salen como avisos normales.
- Me gusta, comentario y seguidor: canales de TikTok, Instagram y Facebook leídos en el teléfono. Facebook no tiene canal de me gusta.
- Falta ver avisos reales de Maps, Nequi, inDrive y de cada tipo de red.

Siguiente paso: avisos reales del usuario.

## Recordatorio de pendientes y más billeteras (aprobado y programado, 2027-01-01)

### Hechos
- Nombres de paquete comprobados en Google Play: Nu `com.nu.production`, DaviPlata `com.davivienda.daviplataapp`, Mercado Pago `com.mercadopago.wallet`, PayPal `com.paypal.android.p2pmobile`, dale! `com.avalsolucionesdigitalessa.dale_app_embedded`, Lulo `co.com.lulobank.production`.
- Instaladas: Nequi, DaviPlata y Google Wallet. Nu no está instalada.
- `PaymentNotice.isMovement` ya decide por una lista de apps y por el texto.
- `NotificationReaderService` tiene la lista de avisos vivos; un aviso abierto, respondido o descartado deja de estar en ella.
- `BriefIsland` enseña una píldora silenciosa de 6 s y se retira sola. Hoy no abre nada al tocarla.
- No molestar: ya se consulta el del sistema y el propio de la app antes de mostrar un aviso.

### Decisiones del usuario
- Pagos: solo Nequi, Nu, Wallet y apps parecidas. Se descarta la app del banco (Davivienda y demás bancos tradicionales).
- Recordatorio: el comportamiento propuesto.

### Diseño
- Pagos: la lista pasa a Nequi, Nu, DaviPlata, dale!, Lulo, Mercado Pago y PayPal, con las mismas reglas: solo informar, sin importe con el teléfono bloqueado, publicidad fuera.
- Pendiente: mensaje (de chat o red social, sin publicidad, me gusta, comentarios ni seguidores) o llamada perdida que sigue en la barra. Los resúmenes de grupo no cuentan.
- Cada pendiente se recuerda al pasar el intervalo desde que llegó y luego en cada intervalo, 3 veces como mucho. Un mensaje nuevo del mismo chat empieza de cero.
- Uno: icono de la app y nombre. Varios: campana y "3 pendientes", con los nombres en la tarjeta. Tocar abre el más reciente.
- Solo con la pantalla encendida y desbloqueada. Si el tiempo pasó con ella apagada, se muestra una vez al desbloquear. Sin alarmas: la espera se cancela al apagar la pantalla o al no quedar pendientes.
- Se calla con No molestar, durante una llamada o una ruta, y en horizontal.
- Ajustes: interruptor "Recordar pendientes", apagado de fábrica, e intervalo de 5, 15 o 30 minutos.
- Base visual: los estilos actuales de la app.

### Tareas
- [x] 137. Ampliar la lista de billeteras. Pruebas: cada app, la del banco fuera, la publicidad fuera
- [x] 138. Regla de qué se recuerda y cuándo, función pura. Pruebas: intervalo, máximo de 3, mensaje nuevo, leído, varios, me gusta, publicidad, llamada perdida
- [x] 139. Píldora del recordatorio y apertura al tocarla; espera ligada a la pantalla y a los pendientes (138)
- [x] 140. Ajustes del recordatorio y su copia de seguridad. Pruebas: apagado de fábrica, valor dañado (138)
- [~] 141. Suite, `assembleRelease`, instalación y prueba real con un mensaje sin abrir (137-140)

### Criterios de aceptación
- Apagado, no hay ninguna espera activa.
- Un aviso leído o descartado no se vuelve a recordar.
- Nunca suena ni vibra, ni enciende la pantalla.

### Riesgos
- Si "quitar el aviso original" está activo para una app, sus mensajes no están en la barra y no se pueden recordar.
- Si Android reinicia el servicio, la cuenta de 3 empieza otra vez.
- No se han visto textos reales de ninguna de las billeteras; solo se pueden probar Nequi, DaviPlata y Wallet.

### Exclusiones
- Sonido, vibración, pantalla apagada, intervalo libre y elegir apps una a una. Sin dependencias, permisos de Android ni cambios de esquema.

### Resultado
- Ajuste en Ajustes globales, "Recordar pendientes". La copia de seguridad ya guarda todos los ajustes, no hizo falta tocarla.
- Si todos los pendientes se leen durante la espera, esta despierta una vez, ve que no queda nada y termina.
- Falta la prueba real: un mensaje sin abrir, una llamada perdida, y varios a la vez.

Siguiente paso: prueba real del usuario.

## openGym por encima de la música y app más ligera, y transferencias de archivos (aprobado, 2027-01-01)

### Hechos
- El aviso de openGym llega como temporizador. Hoy es del grupo "Resto": va delante de la música solo si el usuario no subió la música en Prioridades.
- La píldora cerrada enseña icono y reloj. El ejercicio va en el título de la tarjeta, en una sola línea (`OpenGym.title`).
- Texto durante el descanso: "Up next: ejercicio, serie · peso". Durante la serie, el título es el ejercicio.
- Medido el 2027-01-01, pantalla encendida, cargando, sin música y con la app abierta detrás: 90 ms de procesador en 20 s (0,45 % de un núcleo) y 121-126 MB de memoria (PSS). Hay 200 imágenes que suman 17,6 MB.
- El reloj de la cápsula despierta una vez por segundo y solo con la cápsula a la vista. Con la pantalla apagada la cápsula se retira.
- Candidatos vistos en el código, sin medir por separado: repaso completo de los avisos cada 60 s con la pantalla encendida; lectura de todos los avisos cada segundo mientras hay una isla de medios; iconos de apps a 192 px guardados sin límite (`CapsuleIslands.apps`).

### Supuestos
- "Si no estoy en la app" pide verlo fuera de openGym. Dentro de openGym la píldora también seguirá: ocultarla obligaría a vigilar qué app está abierta, con gasto continuo y peor privacidad.

### Diseño
- Nuevo grupo "Entrenamiento" en Prioridades, tras llamadas y rutas, y por delante de mensajes y música. Un orden ya guardado lo recibe en ese sitio. Un mensaje nuevo sale 6 s delante y luego vuelve el ejercicio.
- Píldora cerrada: ejercicio a la izquierda, reloj a la derecha; se corta si es largo.
- Tarjeta: ejercicio, debajo serie y peso, reloj grande y barra del descanso, con los botones actuales.
- Fin del descanso: la última serie anunciada ("Press · 80 kg × 8"); sin ella, "Siguiente serie". Se olvida al acabar el entrenamiento.
- Si el texto no tiene la forma esperada se enseña entero, como ahora.
- Ligereza: medir antes, cambiar solo lo que la medida señale y medir después con el mismo guion. Un cambio sin mejora medible se deshace.
- Base visual: los estilos actuales de la app y los dibujos enseñados.

### Tareas
- [x] 142. Separar ejercicio, serie y peso de los textos de openGym, función pura. Pruebas: descanso, serie, pausa, coma en el nombre, otro idioma, texto inesperado
- [x] 143. Grupo "Entrenamiento". Pruebas: delante de la música aunque se hubiera subido, orden guardado antes, mensaje 6 s delante, llamada primero
- [x] 144. Píldora cerrada y tarjeta (142)
- [x] 145. Fin del descanso con la serie que sigue (142). Pruebas: sin serie anterior, entrenamiento terminado
- [~] 146. Guion de medida de un minuto: reposo, música, descanso de openGym y avisos seguidos; procesador por hilo y memoria, app cerrada
- [~] 147. Aligerar: repaso de 60 s, lectura por segundo de los medios, tamaño y límite de los iconos, y soltar imágenes cuando Android pida memoria. Solo lo que 146 justifique
- [~] 148. Suite, `assembleRelease`, instalación y medida de antes y después (142-147)
- [ ] 149. Prueba real con un entrenamiento y música (usuario)

### Criterios de aceptación
- Con música y un entrenamiento, el ejercicio queda delante y la música en la burbuja o al deslizar.
- Reposo: no más de 90 ms en 20 s. Descanso de openGym: no más de 200 ms en 20 s. Memoria con la app cerrada: menor que la medida de 146.
- Ninguna función se quita ni cambia por ahorrar.

### Riesgos
- Las metas de consumo son propuestas: la de openGym no tiene medida previa. Si no se llega, se informa con el dato.
- Quitar de más el repaso de 60 s dejaría islas colgadas; se conserva donde HyperOS dibuja la isla.
- Si openGym cambia sus textos, la tarjeta vuelve a la línea única.

### Exclusiones
- Animaciones del ejercicio, progreso semanal, resumen final y ocultar la píldora dentro de openGym. Sin dependencias, permisos ni cambios de esquema.

### Transferencias de archivos (añadidas y aprobadas por el usuario)
- Hechos: Bluetooth (`com.android.bluetooth`) y Xiaomi Share (`com.miui.mishare.connectivity`) no tienen icono en el menú, así que no se pueden activar en la lista. Quick Share es `com.google.android.gms`. Canales leídos en el teléfono: `opp_notification_channel`, `mishare_files_notification` (y `_low_priority`), `nearby_sharing_file`, `nearby_sharing_alert`.
- Diseño: se reconocen por app y canal, con un interruptor propio. Con progreso, círculo y barra; sin él, el texto del aviso. Al terminar, marca verde o aviso en rojo unos segundos. Aceptar o rechazar se hace en la ventana de Android, nunca desde la isla. Grupo "Transferencias", tras el entrenamiento y por delante de la música.
- Si Xiaomi Share trae su propia isla, no se duplica.
- [x] 150. Reconocer la transferencia, su sentido y su final, función pura. Pruebas: cada canal, otro canal de la misma app, sentido, éxito, fallo, petición entrante
- [x] 151. Píldora, tarjeta sin botón de aceptar y grupo en Prioridades (150)
- [x] 152. Interruptor. Pruebas: apagado no llega nada, las demás apps no cambian
- [ ] 153. Prueba real por Bluetooth, Quick Share y Xiaomi Share (usuario)

### Estado (2027-01-01)
- 921 pruebas, 0 fallos; `assembleRelease` correcto e instalada.
- 146/148: con la cápsula activa, app cerrada, pantalla encendida, USB y sin música: 90 ms en 45 s (40 ms por 20 s) y 79 MB de PSS. No hay medida anterior en las mismas condiciones (la de 90 ms/20 s y 121-126 MB era con la app abierta detrás). Falta medir un descanso de openGym. El `force-stop` usado para medir apagó la accesibilidad, y Xiaomi no deja reactivarla por adb. No volver a usar `force-stop`.
- 147: único cambio, los iconos de apps guardados por la cápsula pasan de no tener límite a 12 (147 KB cada uno). Descartados tras leer el código: el repaso de 60 s no redibuja nada con la cápsula activa; la lectura por segundo de los medios solo corre con traductores propios; los iconos de la lista de apps ya tienen tope de 144 px. No se añadió la limpieza al pedir memoria Android.
- Las transferencias solo reconocen el final y el sentido en español e inglés.

Accesibilidad reactivada por el usuario y comprobada. Siguiente paso: pruebas reales 149 y 153.

## Bluetooth sin música y hotspot en la isla (aprobado, 2027-01-01)

### Hechos
- Las transferencias por Bluetooth ya están programadas (150-152), sin probar con un envío real.
- `BluetoothIslandController` saca una isla con la batería al conectar audífonos o reloj, si su interruptor está activo.
- El hotspot solo tiene hoy un aviso breve de encendido o apagado, apagado de fábrica (`SystemToggle.HOTSPOT`), que usa la difusión `WIFI_AP_STATE_CHANGED`.
- El teléfono tiene un canal de Android para el hotspot (`android` / `HOTSPOT_NOTIFICATION`). No se ha visto su aviso: falta saber si dice cuántos equipos hay.
- La lista de equipos conectados pide un permiso de sistema que una app normal no puede tener. El aviso es la única vía encontrada sin Shizuku, que no está instalado.
- El tráfico se puede pedir con `TrafficStats`, por interfaz (`softap0`, `ap0`) o total de datos móviles. Falta comprobar cuál responde en este teléfono.

### Diseño
- Bluetooth: conectar audífonos ya no saca isla; al sonar algo sale la de música. El reloj sigue igual con su interruptor. El panel sigue mostrando la batería de ambos.
- Hotspot, píldora cerrada: a la izquierda descarga y carga; a la derecha, icono y número de equipos. Tarjeta: los mismos datos en grande y total de la sesión. Al tocar se abren los ajustes del hotspot.
- Descarga es lo que reciben los equipos conectados; carga, lo que envían.
- Ajuste "Hotspot": interruptor y elección entre kbps y Mbps.
- Grupo propio "Hotspot" en Prioridades, detrás de la música; se puede mover.
- La velocidad se lee cada 2 s solo con la pantalla encendida, el hotspot activo y el dato a la vista. No se publica un aviso por lectura: la cápsula la lee directamente.
- Solo en la cápsula propia.
- Sin número fiable de equipos, se enseña el icono sin número. Nunca un cero inventado.

### Tareas
- [x] 154. Comprobar con el hotspot encendido y un equipo conectado: texto del aviso, interfaz y si `TrafficStats` responde a la app. Decide 156 y 157
- [x] 155. Audífonos sin isla de conexión. Pruebas: audio no, reloj sí, panel con ambos
- [x] 156. Velocidad: cálculo, unidades y sentido. Pruebas: kbps, Mbps, primera lectura, contador que vuelve a cero, dato no disponible (154)
- [x] 157. Número de equipos desde el aviso. Pruebas: ninguno, uno, varios, texto sin número (154)
- [x] 158. Píldora, tarjeta, grupo y ajuste (156, 157). Pruebas: orden guardado antes, interruptor apagado, unidad guardada
- [x] 159. Suite, `assembleRelease`, instalación y medida de consumo con el hotspot activo (155-158)
- [ ] 160. Prueba real con audífonos y hotspot (usuario)

### Criterios de aceptación
- Conectar audífonos no saca isla; la música sí.
- La píldora del hotspot aparece al encenderlo y se va al apagarlo.
- Con el hotspot apagado, la pantalla apagada o el dato oculto, no hay lecturas.

### Riesgos
- Si `TrafficStats` no da la interfaz del hotspot, el total móvil incluye lo que gasta el propio teléfono. Se avisaría al usuario y decidiría.
- Si el aviso no dice cuántos equipos hay, el número no sería posible sin Shizuku.
- Conviene medir antes la cápsula sin el hotspot (146): hoy está apagada.

### Exclusiones
- Encender o apagar el hotspot, nombres de los equipos y límites de datos. Sin dependencias, permisos ni cambios de esquema.

### Estado (2027-01-01)
- Comprobado en el teléfono: el aviso dice "1 dispositivo conectado…", la interfaz es `ap0` y `TrafficStats` responde a la app. Con tráfico de prueba desde el PC la píldora marca la velocidad.
- 927 pruebas, 0 fallos; instalada; accesibilidad intacta; 0 cierres.
- Consumo con el hotspot en la píldora: unos 130 ms cada 15 s (0,9 % de un núcleo), frente a unos 30 ms sin él. Buscar la interfaz una sola vez no cambió la medida de forma apreciable.
- Sin comprobar: tarjeta abierta, ajuste de unidad, dos o más equipos, apagar el hotspot y audífonos.

Siguiente paso: prueba real 160 (usuario), junto con 149 y 153.

## Píldora que se contrae a los 5 segundos (aprobado, 2027-01-01)

### Hechos
- La cápsula ya tiene dos anchos: el normal (`width`, 36 % de fábrica) y el de avisos con texto (`wideWidth` o normal + 14, hasta 52 %). Hoy un aviso con texto queda ancho todo el tiempo (`CapsuleIsland.isWide`).
- `CapsuleWindow` usa el mismo cálculo para la franja que recibe los toques: tiene que contraerse a la vez.
- Un aviso nuevo sale delante 6 s (`CapsulePolicy.ARRIVAL_MS`) y luego vuelve a su sitio.
- `CapsuleIsland.since` marca cuándo llegó lo nuevo. Los avisos que solo avanzan (reloj, progreso) y el hotspot no lo cambian.
- Hoy el número de mensajes es el de un chat (`EXTRA_UNREAD`), no el de la app.
- El pago abre su tarjeta 5 s y queda cerrado otros 3 s. `PaymentNotice.approved` distingue aprobado de lo demás, pero lo demás no siempre es un fallo.
- La personalización por lados (`SidesStyle`) ya decide por su cuenta si hace falta el ancho grande.

### Diseño
- Ancha 5 s desde que llega algo nuevo; luego, ancho normal y contenido corto. El turno delante baja de 6 a 5 s para que coincidan.
- Redes: icono de la app y suma de mensajes de todos sus chats visibles en la cápsula. Sin conteo fiable, cada chat cuenta 1.
- Pagos: primero su tarjeta, como hoy; al cerrarse, icono y ✓. X solo si el texto dice que se rechazó o falló. En otro caso, solo el icono.
- Hotspot: velocidades sin unidad, icono y número. Se ensancha de nuevo cuando cambia el número de equipos, sin pasar por delante de lo que haya.
- Archivos: icono de la app y porcentaje; al acabar, ✓ o X. Sin porcentaje, la flecha.
- Otros avisos: solo el icono.
- No se contraen: llamadas, rutas y viajes, y entrenamiento.
- Un cambio de velocidad, progreso o reloj no ensancha. Volver a ella deslizando tampoco.
- Un lado que el usuario personalizó se respeta, aunque obligue al ancho grande.
- La tarjeta abierta, la burbuja, la música y el clima no cambian.
- Ajuste "Contraer a los 5 segundos" junto al ancho, activado. Apagado, todo queda como hoy.
- Base visual: estilos actuales de la app y el dibujo enseñado.

### Tareas
- [x] 161. Regla de cuándo está contraída, función pura. Pruebas: antes y después de 5 s, excepciones, lado personalizado, ajuste apagado, avance sin novedad, hotspot con otro número de equipos
- [x] 162. Total por app. Pruebas: un chat, varios, otra app, sin conteo
- [x] 163. Pago rechazado. Pruebas: aprobado, rechazado y neutro, en español e inglés
- [x] 164. Contenido corto de cada tipo y animación; la franja de toque sigue al ancho (161-163)
- [x] 165. Ajuste. Pruebas: se guarda, un estilo guardado antes lo recibe activado, los temas lo conservan
- [x] 166. Suite, `assembleRelease`, instalación, capturas de la franja superior y medida de consumo (161-165)
- [ ] 167. Prueba real: mensaje, pago, hotspot y archivo (usuario)

### Criterios de aceptación
- A los 5 s todo lo que no es excepción mide el ancho normal y nada queda cortado.
- Fuera de la píldora contraída los toques llegan a la app de debajo.
- Un solo despertar por aviso para contraer, sin repetición. Consumo en reposo igual que antes (unos 40 ms cada 20 s).

### Riesgos
- En kbps, una velocidad de 5 cifras no cabe contraída: se abrevia, por ejemplo "12k".
- Los cambios anteriores (142-160) siguen sin commit y sin prueba real. Si algo falla, será más difícil saber qué cambio lo causó.
- El ancho de HyperIsland no se ha medido: se usa el ancho normal del usuario.

### Exclusiones
- Cambiar la tarjeta abierta, elegir los segundos y contraer la música o el clima. Sin dependencias, permisos ni cambios de esquema.

### Estado (2027-01-01)
- 935 pruebas, 0 fallos; `assembleRelease` correcto; instalada; 0 cierres.
- Comprobado en el teléfono: el hotspot llega ancho, se contrae y se ensancha al volver; la carga se contrae a rayo y círculo.
- Sin prueba automática ni real: que otro número de equipos ensanche la píldora.
- Isla de HyperOS detrás de la píldora: la app pospone una hora el aviso `HOTSPOT_NOTIFICATION` mientras la cápsula está activa y el ajuste del hotspot encendido (aprobado por el usuario). Android no deja a la app devolverlo antes. El aviso pospuesto se lee cada 5 s con la pantalla encendida; el apagado llega por `WIFI_AP_STATE_CHANGED`.
- Comprobado: el aviso queda pospuesto y la píldora sigue.
- Sin comprobar: que el número cambie con otro equipo, y apagar y volver a encender el hotspot. Si el número no cambia, la alternativa es dejar la píldora ancha con el hotspot encendido.

- [x] 168. Deslizar a un lado ya no quita lo que sigue en marcha: hotspot, carga, entrenamiento, llamadas, rutas, y todo lo que tenga reloj o progreso. En la píldora pasa a otra isla o no hace nada; en la tarjeta abierta, la cierra. Causa: sin otra isla a la que pasar, el gesto borraba la única, y en la tarjeta siempre la borraba.

Siguiente paso: prueba real 167 (usuario).

## Velocidad del hotspot en 0,0 (resuelto con la opción A, 2027-01-02)

### Hechos
- El teléfono reenvía el tráfico de los equipos por un atajo del sistema (BPF offload). `TrafficStats` no lo cuenta en `ap0`: con una descarga real de 10 MB marcó 0. La prueba del hotspot (154-160) usó un ping al propio teléfono, que no pasa por el atajo, y por eso pareció correcta.
- Ese tráfico sí aparece en los contadores de la red móvil, a golpes cada 4 a 8 segundos: 6,2 MB y 4,2 MB para esa descarga. Incluyen también lo que gasta el propio teléfono.
- El contador exacto de `ap0` está en `/proc/net/dev`, que Android no deja leer a las apps.
- En la tarjeta, el título se corta: "Punto de" en vez de "Punto de acceso".

### Opciones
- A: total de la red móvil (equipos más teléfono), sin permisos nuevos, promediado para absorber los golpes.
- B: solo los equipos, con el permiso de acceso a datos de uso. Sin comprobar que se actualice a tiempo.

### Resultado
- [x] 175. Velocidad con el total de datos móviles, promedio de los últimos 16 s, leída cada 4 s y solo a la vista. Sin dato los primeros 8 s.
- [x] 176. La tarjeta dice "Datos móviles desde las HH:MM" y su título es "Hotspot".
- Comprobado: con una descarga limitada a unos 4000 kbps, la píldora marcó 4647 y 4891, con el gasto del teléfono incluido.
- Consumo con el hotspot a la vista y tráfico: unos 290 ms cada 15 s (1,9 % de un núcleo), con picos mayores sin explicar mientras se usaba Instagram.

- [x] 178. La isla volvía tras apagar el hotspot: Android conserva el aviso pospuesto y la app lo releía al encender la pantalla. Ahora solo cuenta si existe la interfaz del hotspot. 943 pruebas, 0 fallos.
- [x] 179. Con 178 seguía igual al apagarlo: Android negaba a la app la señal `WIFI_AP_STATE_CHANGED` por faltar `ACCESS_WIFI_STATE` (permiso normal, sin pregunta al usuario). Añadido al manifiesto. El usuario confirmó que funciona.

- [x] 180. Botones en la tarjeta: "Ocultar" quita la isla hasta que se apague el hotspot; "Apagar en Ajustes" además abre la pantalla con el interruptor. Android reserva apagarlo a las apps del sistema (`TETHER_PRIVILEGED`). El usuario confirmó que funciona.

## Interruptores al estilo Xiaomi en el panel (aprobado, 2027-01-01)

### Hechos
- La app ya tiene un panel (`PanelActivity`) con música, Bluetooth conectado, brillo, volumen, temporizadores, linterna, apps y memoria. Se abre con un gesto sobre la isla.
- `SystemToggle` ya conoce Wi-Fi, Bluetooth, datos, punto de acceso, NFC, ubicación, modo avión, no molestar, sonido y ahorro de batería, con su pantalla de ajustes. Solo informa: Android no deja a una app normal cambiar casi ninguno.
- En este teléfono existe el panel pequeño del sistema para Wi-Fi y NFC (`MiuiSettingsPanelActivity`) y el diálogo para encender Bluetooth. El resto abre su pantalla de ajustes. Ninguno se ha abierto todavía para ver cómo queda.
- El permiso de modificar ajustes del sistema está declarado, pero no concedido.
- Shizuku no está instalado.

### Diseño
- Rejilla arriba del panel: cuatro botones grandes (Wi-Fi, datos móviles, Bluetooth, punto de acceso) y ocho redondos (NFC, ubicación, avión, sonido, no molestar, ahorro de batería, brillo automático, linterna). Encendido en color, apagado en gris. La linterna pasa de su fila actual a la rejilla.
- Cambian al tocar: linterna, sonido, no molestar y brillo automático. Los tres últimos piden antes su permiso de Android, que concede el usuario.
- Wi-Fi y NFC: panel pequeño del sistema. Bluetooth: diálogo para encender; para apagar, sus ajustes. Los demás: su pantalla de ajustes.
- Mantener pulsado abre siempre sus ajustes.
- El estado se lee al abrir el panel y mientras está a la vista. Sin consumo con el panel cerrado.
- Base visual: estilos actuales del panel y el dibujo enseñado.

### Tareas
- [x] 169. Qué hace cada botón y su estado, funciones puras. Pruebas: los doce, encendido, apagado y desconocido
- [x] 170. Leer los estados mientras el panel está abierto (169)
- [x] 171. Rejilla y acciones, con textos en español e inglés y etiquetas de accesibilidad (169, 170)
- [x] 172. Permisos pedidos solo al tocar el botón que los necesita (171)
- [x] 173. Suite, `assembleRelease`, instalación y comprobación de cada pantalla que se abre (169-172)
- [x] 174. Prueba real (usuario)

### Permiso nuevo en el manifiesto
- `ACCESS_NOTIFICATION_POLICY`, para no molestar y silencio. Se pide al usuario en los ajustes de Android.

### Exclusiones
- Cambiar Wi-Fi, datos, NFC, avión o punto de acceso sin salir del panel: exige Shizuku, que sería otra fase. Editar u ordenar los botones. Pulsar por accesibilidad los botones del centro de control de Xiaomi: obligaría a la app a leer la pantalla. Sin dependencias ni cambios de esquema.

### Estado (2027-01-02)
- Rama `feat/panel-toggles`, sin commit. 941 pruebas, 0 fallos; instalada; 0 cierres.
- Comprobado en el teléfono: a qué pantalla lleva cada acción. No se ha visto el panel dibujado: no se puede abrir desde el PC.
- Android solo deja a la app apagar el No molestar que encendió ella; si lo encendió otro, se abren sus ajustes.

- [x] 177. Cierre de la app al abrir el clima: la hoja común se hizo desplazable y la tarjeta del clima ya lo era por dentro. El desplazamiento queda solo en el panel. 943 pruebas, 0 fallos; el usuario confirmó que el clima y el panel funcionan.

Siguiente paso: ninguno en esta sección.

## Hotspot e interruptores: comportamiento y aspecto (aprobado, 2027-01-02)
Objetivo: que el hotspot se lea mejor y que los interruptores respondan al instante. Sin permisos, dependencias ni cambios de datos nuevos.
Decisión del usuario: A por defecto en ambos y B elegible en los ajustes generales (claves `hotspot_blocks` y `panel_toggles_grouped`, sin cambio de esquema). Hotspot: A gráfica del último minuto (recomendada) o B bloques. Interruptores: A círculos de color (recomendada) o B dos grupos.
- [x] 181. Prueba y código: historial de velocidad del último minuto en `SpeedMeter` (solo con A). Se llena solo con la isla a la vista.
- [x] 182. Tarjeta del hotspot con el aspecto elegido. "Apagar" deja el fondo rojo y pasa a texto rojo.
- [x] 183. "Midiendo…" en la tarjeta mientras no hay velocidad, en vez de "–".
- [x] 184. Tocar la velocidad en la tarjeta cambia entre kbps y Mbps (ajuste que ya existe).
- [x] 185. Interruptores con el aspecto elegido. Iconos oscuros sobre color, contraste mínimo 3.
- [x] 186. Vibración corta al tocar y cambio visible al instante; si el sistema no lo acepta, vuelve al estado real.
- [x] 187. "Falta permiso" para los que aún no pueden cambiar (brillo automático, No molestar), dicho también al lector de pantalla.
- [x] 188. Medir el consumo con el hotspot a la vista y buscar la causa de los picos con otra app abierta.
- [x] 189. Suite completa, `assembleRelease`, instalar sin `force-stop` y prueba del usuario.
Archivos: `HotspotViews.kt`, `SpeedMeter.kt`, `TogglesGrid.kt`, `PanelToggles.kt`, textos y sus pruebas.
Riesgos: la gráfica dibuja un fotograma más cada 4 s con la tarjeta abierta; los colores nuevos salen de la base visual actual y necesitan el sí del usuario.

### Estado (2027-01-02)
- Rama `feat/hotspot-looks`. 946 pruebas, 0 fallos; instalada; accesibilidad activa; 0 cierres.
- Con el hotspot apagado y TikTok delante: 130 y 40 ms cada 20 s, sin cuadros dibujados. Los picos no se repitieron; su causa sigue sin conocerse. 
- Con el hotspot encendido y TikTok delante: media de 1,6 % de un núcleo en un minuto (970 ms) y 1,5 % en otro tramo de 45 s (670 ms). Cada lectura, una cada 4 s, cuesta unos 45 ms y dibuja 2 cuadros. Los tramos altos (460 ms/15 s) coinciden con 32-36 cuadros seguidos, propios de una animación de la cápsula. 108 MB PSS.
- No se repitió el pico de 1210 ms/15 s, medido poco después de instalar; que fuera por animaciones y la compilación tras instalar es una hipótesis.

El usuario confirmó que los diseños A y B se ven bien.

Siguiente paso: ninguno en esta sección.
