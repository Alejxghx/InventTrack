# InventTrack

[![Android CI](https://github.com/JohandryViles/InventTrack/actions/workflows/android.yml/badge.svg)](https://github.com/JohandryViles/InventTrack/actions/workflows/android.yml)

App Android de inventario para farmacia (etapas 2, 3 y 4).

## Ejecutar

Abrir este directorio en Android Studio, sincronizar Gradle y ejecutar `app` en Android 8.0 (API 26) o superior. Usar JDK 17 o 21 para Gradle y tener instalado Android SDK 35.

```sh
./gradlew :app:assembleDebug :app:lintDebug
./gradlew :app:testDebugUnitTest
```

## Backend: Supabase (etapa 4)

### Credenciales

Las claves nunca se suben al repositorio. Copiar `local.properties.example` como `local.properties` (ya está en `.gitignore`) y completar `SUPABASE_URL` y `SUPABASE_ANON_KEY` (Supabase → Project Settings → API). Gradle las pasa a `BuildConfig`. Si están vacías, o con `USE_FAKE_DATA=true`, la app usa los repositorios fake en memoria (`FakeAppContainer`), útil para trabajar sin red.

La app solo lleva la clave **anon**, que es pública: la seguridad la ponen las políticas RLS. La clave `service_role` y la de Anthropic nunca van en la app; la de Anthropic vive solo como secreto de la Edge Function.

### Configurar el proyecto Supabase (una vez)

1. Crear el proyecto (región São Paulo). En Authentication → Sign In / Providers → Email: activar email y contraseña y desactivar *Confirm email* (o configurar SMTP).
2. SQL Editor: ejecutar `supabase/migrations/0001_init.sql`.
3. Authentication → Users → Add user: crear la cuenta demo con rol admin según las instrucciones del equipo.
4. SQL Editor: ejecutar `supabase/seed.sql` (datos de `MockDataSource`).
5. InvenBot: `supabase link --project-ref <ref>`, `supabase secrets set ANTHROPIC_API_KEY=...` y `supabase functions deploy invenbot`.

### Qué hay en la base de datos

- Tablas `profiles`, `categorias`, `productos` (con `activo` para borrado lógico), `lotes` y `movimientos`; vista `categorias_con_conteo`.
- `registrar_movimiento(...)`: RPC atómica (bloquea el producto, valida el stock, lo actualiza e inserta el movimiento). Es la única forma de cambiar `stock_actual`.
- RLS en todas las tablas: `anon` no tiene permisos; con sesión se lee todo y se crea o edita; solo un `admin` puede borrar; `movimientos` es de solo lectura (auditoría inmutable); cada usuario edita solo su nombre (no su rol).
- Realtime en `productos` y `movimientos`: los cambios de otro dispositivo aparecen solos.

En la app, `data/remote/` tiene el cliente, los DTO y los mappers, y `data/repository/supabase/` las implementaciones. Cada repositorio guarda una caché `MutableStateFlow`, que es la fuente única de verdad, la recarga con Realtime y convierte los errores en `Result.failure` con mensajes en español. Ningún ViewModel ni ninguna pantalla importa `io.github.jan.supabase`.

## Funcionalidades integradas

- **Productos y categorías:** altas, edición, búsqueda, filtros, orden y archivado lógico cuando existen movimientos.
- **Lotes y códigos de barras:** registro por lotes, sugerencia FEFO y escaneo de códigos.
- **Alertas:** revisión periódica de stock bajo y productos próximos a vencer mediante WorkManager.
- **InvenBot:** asistente de inventario con función Edge Function y respuesta alternativa por reglas.
- **Análisis y exportación:** métricas semanales, mensuales y anuales, y exportación de movimientos del período visible a CSV para compartir.

## Arquitectura (MVVM)

```
com.inventtrack
├── InventTrackApplication.kt   crea el AppContainer
├── di/                         AppContainer y AppViewModelProvider
├── data/
│   ├── model/                  Producto, Categoria, Movimiento, Lote, Usuario
│   ├── remote/                 cliente Supabase, DTO, mappers y Realtime
│   └── repository/             interfaces y repositorios fake/Supabase
├── ui/
│   ├── analytics/              series, porcentajes, rotación y exportación CSV
│   ├── products/                productos, lotes y códigos de barras
│   ├── movements/               registro y validación de movimientos
│   ├── dashboard/               resumen de inventario
│   └── chatbot/                 InvenBot
└── navigation/                 Routes.kt y AppNavigation.kt
```

Flujo: `Screen (Compose) → ViewModel → Repository (interfaz) → implementación`. Los repositorios mantienen estado reactivo con `StateFlow`; los ViewModels exponen `uiState` mediante `stateIn` y los eventos de una sola vez mediante `SharedFlow`. La interfaz observa el estado con `collectAsStateWithLifecycle()`.

### Movimientos y Análisis

`MovementRoute` observa `MovementViewModel`, valida producto y cantidad, bloquea dobles envíos y llama a `MovementRepository.register()`. El stock se lee del repositorio compartido y se actualiza por la operación transaccional del servidor.

`AnalyticsRoute` observa `AnalyticsViewModel`. Los períodos van desde el lunes, el primer día del mes o el primer día del año hasta hoy. Las barras agrupan por día, bloques de siete días del mes (incluyendo S5) o trimestre. La dona muestra el porcentaje de unidades de salida por categoría. La rotación se estima con el stock inicial y final del período.

La opción **Exportar CSV** utiliza los mismos movimientos filtrados del período seleccionado. El archivo contiene fecha, producto, tipo, cantidad, usuario y nota. Los campos se escapan conforme al formato CSV; el archivo se escribe en la caché privada y se comparte mediante un `FileProvider` no exportado.

Los datos de ejemplo se usan en los repositorios fake para pruebas y demostraciones. `FakeAuthRepository.startSession` es una utilidad de pruebas usada por `SplashViewModelTest`; no es un método de inicio de sesión de producción.

## Seguridad y configuración

- `local.properties` está ignorado por Git y contiene solo valores locales de configuración.
- La aplicación usa la clave pública anon de Supabase; la protección de datos depende de RLS.
- Las claves `service_role` y Anthropic permanecen fuera de la aplicación. La clave de Anthropic se configura como secreto de la Edge Function.
- Las pruebas unitarias usan fakes y no necesitan credenciales reales.

## Equipo de desarrollo

- Johandry Viles
- Javier Zamora
- Robert García
- Andy García
- Deny Mera

## Entrega

Cada integrante revisa y realiza sus propios commits con su identidad en el repositorio del equipo. El documento académico de cada integrante se entrega además en el aula virtual; el código no sustituye esa entrega.
