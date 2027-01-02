# Memoria del proyecto

- HyperOS 3 acepta islas de un paquete propio; no hace falta el nombre original.
- La app necesita acceso a notificaciones y permiso para mostrarlas.
- HyperOS dibuja su propia isla para todo aviso con MediaSession y gana a la nuestra.
- Una isla añadida con la pantalla apagada queda oculta: hay que publicarla al encender.
- Compilar: JDK 21 en `~/Android/jdk`, SDK en `~/Android/Sdk`.
- Para simular avisos: `adb shell cmd notification post`; salen como `com.android.shell`, que la versión final no acepta como pago.

- HyperOS no entrega toques a las islas añadidas con `islandProperty = 0`; usar 0 solo con el teléfono bloqueado y volver a publicar al cambiar.
- `BluetoothDevice.isConnected` y `getBatteryLevel` (ocultos) funcionan por reflexión en HyperOS 3 / Android 16.

- Temporizadores: el Reloj de Xiaomi publica en `miui.focus.param` la duración total (`timerTotal`) y el estado (`timerType`: 1/2 cronómetro en marcha/en pausa, -1/-2 cuenta atrás). HyperOS mueve solo los dígitos; la barra exige volver a publicar la isla. Todo refresco periódico debe comprobar antes que el aviso original no se haya retirado, o la isla revive.
- Botones del Reloj de Xiaomi: pausar, reanudar y cancelar están en el bundle `miui.focus.actions`; el aviso estándar solo trae "Detener". En pausa desaparece `showChronometer`, así que el temporizador se reconoce por `timerType`.
- HyperOS dibuja a la vez `chatInfo` con temporizador, `progressInfo` y tres `textButton`. Los botones redondos necesitan icono; sin él hay que usar botones de texto.
- Si la cápsula propia está activada y el servicio de accesibilidad lleva 10 s caído, sale un aviso (`capsuleDown`, `ServiceHealthNotifier.showCapsuleDown`). Reinstalar encima con `adb install -r` conserva el permiso de accesibilidad.
- Al responder desde la barra, WhatsApp vuelve a publicar el aviso con el mensaje del usuario al final (`person` igual a `style.user`) y sin botón "marcar como leído". El historial de respuesta aparece también en mensajes ajenos, así que no basta para reconocer una respuesta propia.
- Cada fotograma de la ventana de la cápsula cuesta unos 11 ms de CPU, dibuje lo que dibuje: para gastar menos hay que dibujar menos veces.
- El tráfico de los equipos del hotspot no aparece en los contadores de `ap0` que lee la app (`TrafficStats`): pasa por BPF offload. Sí aparece en los de datos móviles, a golpes de 4 a 8 s. Probar siempre con una descarga real de internet, no con un ping al teléfono.
- `IslandSheet` la comparten el panel, el clima y las notas. La tarjeta del clima ya es desplazable: hacer desplazable la hoja cierra la app.
- Para abrir una pantalla de Ajustes hacen falta `NEW_TASK` y `CLEAR_TASK`; sin ellos vuelve la que ya estaba abierta.
- La señal `WIFI_AP_STATE_CHANGED` (hotspot encendido o apagado) solo llega con `ACCESS_WIFI_STATE`; sin él Android la descarta sin error en la app. Se ve en `dumpsys activity broadcasts`.
- Android conserva un aviso pospuesto aunque su app ya lo haya quitado: no basta con que esté en `snoozedNotifications` para darlo por vigente.
- Una app normal no puede apagar el hotspot (`TETHER_PRIVILEGED`): hay que abrir `TETHER_SETTINGS`.
- Aspecto del hotspot y de los interruptores del panel: el usuario eligió gráfica y círculos de color por defecto, con bloques y dos grupos elegibles en los ajustes generales.
- Consumo de referencia con el hotspot a la vista: 1,5-1,6 % de un núcleo. Medir pasados unos minutos de instalar: justo después salen picos más altos.
