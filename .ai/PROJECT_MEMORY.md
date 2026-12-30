# Memoria del proyecto

- HyperOS 3 acepta islas de un paquete propio; no hace falta el nombre original.
- La app necesita acceso a notificaciones y permiso para mostrarlas.
- HyperOS dibuja su propia isla para todo aviso con MediaSession y gana a la nuestra.
- Una isla añadida con la pantalla apagada queda oculta: hay que publicarla al encender.
- Compilar: JDK 21 en `~/Android/jdk`, SDK en `~/Android/Sdk`.
- Para simular avisos: `adb shell cmd notification post`; salen como `com.android.shell`, que la versión final no acepta como pago.

- HyperOS no entrega toques a las islas añadidas con `islandProperty = 0`; usar 0 solo con el teléfono bloqueado y volver a publicar al cambiar.
- `BluetoothDevice.isConnected` y `getBatteryLevel` (ocultos) funcionan por reflexión en HyperOS 3 / Android 16.
