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
