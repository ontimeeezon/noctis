# Noctis Android
Aplicación Android experimental con estética gótica, Jetpack Compose, generador local y cliente opcional para IA remota.

## APK
El workflow **Build Noctis APK** compila automáticamente en GitHub Actions y publica el artefacto `Noctis-debug-apk`.

## IA remota
La app llama a `POST /api/reply` en el servidor configurado. Si el servidor no está configurado o no responde, la app usa el generador local.

### Servidor
- Requiere Node.js 20 o superior.
- Copia `backend/.env.example` a `.env` en el entorno de despliegue.
- Configura `AI_API_KEY` como secreto del servidor; nunca la pongas en Android ni en Git.
- `AI_BASE_URL` debe ser una API compatible con el formato Chat Completions.
- `AI_MODEL` selecciona el modelo.
- Ejecuta `npm start` desde `backend`.

### Configurar URL en la app
En `gradle.properties` local (no subir secretos) añade:
`NOCTIS_API_URL=https://tu-servidor.example`
El workflow acepta la variable de repositorio `NOCTIS_API_URL` y la pasa a Gradle para compilar el APK con la URL pública del backend.

La IA remota no queda activa hasta desplegar el servidor y configurar una clave de API administrada por un adulto. No guardes claves en el repositorio.
