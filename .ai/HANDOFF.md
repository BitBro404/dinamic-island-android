# Handoff

- Objetivo y estado: ver `plan.md`.
- Compilar: `JAVA_HOME=~/Android/jdk ANDROID_HOME=~/Android/Sdk ./gradlew assembleDebug testDebugUnitTest`
- Instalar: `adb install -r app/build/outputs/apk/debug/app-debug.apk` (el usuario acepta en el teléfono).
- Decisiones: pagos solo desde el canal `tapandpay.transactions.low` de Wallet; la marca verde exige un importe y ningún indicio de rechazo; comercio e importe ocultos con el teléfono bloqueado; clima apagado hasta que el usuario lo activa; la música queda en manos de HyperOS.
- No repetir: el proveedor `content://weather` de Xiaomi no devuelve datos.
- Próximo paso: el de `plan.md`.
