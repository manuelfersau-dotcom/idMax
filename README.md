# idMax · 1.1.0 en desarrollo

**Tu identidad, siempre contigo.** Billetera Android para organizar copias personales de documentos, datos de Pago Móvil y encomiendas. Las copias no sustituyen documentos oficiales.

## Qué cambia

- Identidad azul medianoche y turquesa, tema del sistema y marca propia.
- Plantillas de Chile para cédula, residencia, licencia, permiso de circulación, SOAP y revisión técnica junto a las venezolanas. La captura automática heredada sigue orientada a Venezuela.
- Aplicación independiente `com.fersau.idmax`. No importa registros ni reemplaza iDve.
- Room con SQLCipher y clave protegida mediante Android Keystore. El cifrado de la base no cubre archivos externos, preferencias ni exportaciones. Desinstalar puede borrar el acceso a los datos locales.
- Comprobación de GitHub Releases al abrir y desde Ajustes. Usa etiquetas como `v1.1.1`. La instalación requiere intervención del usuario.

## Compilación

[Android CI](../../actions/workflows/idmax.yml) genera una compilación de prueba. Sin configuración de Firebase se muestra un aviso al abrir. Usa datos ficticios hasta validar autenticación, reapertura de la base, adjuntos, bloqueo y actualización en un dispositivo.

Para configurar Firebase registra la aplicación Android con el identificador de arriba, habilita Google y correo/contraseña, añade las huellas SHA de los certificados utilizados y descarga la configuración actualizada. Revisa App Check. Guarda el JSON en base64 como secreto de Actions `IDMAX_GOOGLE_SERVICES_BASE64`. No subas credenciales al repositorio.

Para [generar el APK firmado](../../actions/workflows/release-idmax.yml) ejecuta el flujo manual en main con los secretos anteriores y `IDMAX_KEYSTORE_BASE64` (almacén con alias upload), `IDMAX_STORE_PASSWORD` e `IDMAX_KEY_PASSWORD`. Conserva la misma clave en una copia segura para futuras actualizaciones. El flujo verifica la firma y entrega APK y SHA-256 sin publicarlos automáticamente.

## Créditos

Basado en [iDve](https://github.com/gregorirdev/idve) de @gramoscaraballo. Revisa los permisos de distribución antes de publicar.

Personalización idMax · Desarrollado por [@webdesing.fersau](https://www.instagram.com/webdesing.fersau/)
