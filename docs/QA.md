# Checklist de QA Manual e Integración contra Supabase — InventTrack

Este documento amplía las pruebas manuales del [README.md](../README.md) para validar la integración real contra **Supabase**, la persistencia de sesión/preferencias, la accesibilidad, **StrictMode** y el **Android Studio Profiler**.

---

## 0. Preparación del entorno

1. Copiar `local.properties.example` como `local.properties` en la raíz del proyecto.
2. Completar `SUPABASE_URL` y `SUPABASE_ANON_KEY` (Supabase → *Project Settings → API*).
3. Verificar que `USE_FAKE_DATA` no esté en `true` (o eliminarlo para usar `DefaultAppContainer`).
4. Contar con dos usuarios en Supabase:
   - Cuenta **admin**: `demo@inventtrack.com` / `demo1234` (o usuario con `rol = 'admin'` en `profiles`).
   - Cuenta **empleado**: usuario registrado con `rol = 'empleado'` en `profiles`.
5. Contar con dos dispositivos físicos o emuladores (Dispositivo A y Dispositivo B) para las pruebas de **Realtime**.

---

## 1. Navegación, autenticación y sesión persistente

- [ ] **Splash → Login:** al iniciar sin sesión, pasa de Splash a Login; al pulsar *Atrás* desde Login no vuelve a Splash.
- [ ] **Login → Crear cuenta:** navegar a registro, crear cuenta o volver con *Atrás* a Login.
- [ ] **Validaciones en Login:** probar correo vacío, correo sin `@` y contraseña corta (< 8 caracteres); verificar mensajes claros sin crasheos.
- [ ] **Inicio de sesión real:** iniciar sesión con cuenta admin → entra a Inicio; pulsar *Atrás* no regresa a Login ni Splash.
- [ ] **Barra inferior sin duplicados:** recorrer `Inicio`, `Productos`, `Movim.`, `Chatbot`, `Más`, repetir pulsaciones sobre la misma pestaña y verificar que *Atrás* no recorra copias duplicadas.
- [ ] **Cierre y reapertura (persistencia):** activar **Modo oscuro** en *Más → Configuración*, cerrar completamente la app (recientes / *Force stop*) y volver a abrirla.
  - **Resultado esperado:** entra directo a **Inicio** con la sesión restaurada y el **Modo oscuro** activo.
- [ ] **Cerrar sesión:** ir a *Más → Cerrar sesión*; confirmar que vuelve a Login y que pulsar *Atrás* no regresa a pantallas internas.

---

## 2. CRUD completo de productos y categorías (Supabase)

### Categorías (*Más → Categorías*)
- [ ] **Listar:** muestra categorías desde Supabase con el conteo real de productos.
- [ ] **Crear:** agregar categoría nueva válida → aparece en la lista y en el formulario de productos.
- [ ] **Duplicado:** intentar crear una categoría con un nombre ya existente (ej. `analgésicos`) → muestra error y no duplica.
- [ ] **Editar:** renombrar una categoría → el cambio persiste al recargar y se refleja en los productos asociados.
- [ ] **Eliminar con productos:** intentar borrar una categoría con productos asignados → muestra error explicativo y no la borra.
- [ ] **Eliminar vacía:** borrar la categoría nueva sin productos → desaparece de la lista y de Supabase.

### Productos (*Productos* y *Nuevo / Editar producto*)
- [ ] **Validaciones:** probar nombre vacío, precio negativo o texto, stock mínimo negativo/texto y categoría inválida → muestra errores por campo sin guardar.
- [ ] **Crear:** registrar producto nuevo (con precio, stock inicial, stock mínimo y código de barras) → aparece en la lista y en Supabase.
- [ ] **Búsqueda y filtros:** buscar por nombre y por código de barras; filtrar por categoría, *Solo stock bajo*, *Por vencer* y ordenar por Nombre / Stock / Precio.
- [ ] **Editar:** modificar nombre, descripción, precio o stock mínimo → persiste en Supabase (el stock actual no se altera desde edición directa).
- [ ] **Archivar vs. Eliminar:**
  - Producto **con movimientos:** confirmar eliminación → se archiva (`activo = false`) y desaparece de la lista activa conservando el historial.
  - Producto **sin movimientos:** confirmar eliminación → se elimina de Supabase.

---

## 3. Movimientos, Lotes/FEFO y Realtime en dos dispositivos

- [ ] **Validaciones de movimiento:** probar producto vacío, cantidad vacía, `0`, `-1`, texto, número mayor a `Int.MAX_VALUE` y salida mayor al stock disponible → muestra error sin modificar el stock.
- [ ] **Lotes y sugerencia FEFO:**
  - Registrar una **Entrada** creando un nuevo lote con número y fecha de vencimiento → el lote queda asociado al producto.
  - Al seleccionar **Salida** para un producto con varios lotes con stock > 0, verificar que sugiere primero el lote próximo a vencer (**FEFO**).
- [ ] **Realtime entre dos dispositivos:**
  1. Abrir la lista de **Productos** en **Dispositivo A** y **Dispositivo B** con sesión iniciada.
  2. En **Dispositivo A**, registrar una **Entrada** o **Salida** válida (ej. `+10` o `-5` unidades de *Paracetamol 500mg*).
  3. Observar **Dispositivo B** sin reiniciar la app.
  - **Resultado esperado:** el stock en *Productos*, los movimientos en *Más → Historial* (filtros `Hoy`, `Ayer`, `7 días`, `Este mes`, `Entradas`/`Salidas`) y las métricas en *Más → Análisis* se actualizan automáticamente vía Realtime.

---

## 4. Resiliencia sin internet y permisos RLS

- [ ] **Sin conexión:**
  1. Activar modo avión / desconectar Wi-Fi y datos móviles.
  2. Intentar refrescar productos/categorías o registrar un movimiento / guardar producto.
  - **Resultado esperado:** aparece el mensaje **"Sin conexión"** (o banner con botón **Reintentar**), sin excepciones no controladas ni cierre inesperado (*crash*).
  3. Reconectar internet y pulsar **Reintentar** → los datos vuelven a cargar.
- [ ] **Permisos de rol (`empleado` vs `admin`):**
  1. Iniciar sesión con un usuario con `rol = 'empleado'`.
  2. Intentar eliminar o archivar un producto o eliminar una categoría.
  - **Resultado esperado:** Supabase RLS bloquea la operación y la app muestra **"No tienes permiso"** sin modificar la base de datos.

---

## 5. Diseño adaptable, modo oscuro y accesibilidad

- [ ] **Rotación (horizontal y vertical):** probar Login, Productos, Formulario de Producto, Movimientos, Historial, Análisis, Chatbot y Configuración en orientación vertical y horizontal.
- [ ] **Pantalla pequeña y tablet:** comprobar que no haya textos cortados, botones tapados ni fallos de scroll con teclado abierto (`imePadding`).
- [ ] **Modo oscuro:** activar tema oscuro en la app o en el sistema y verificar contraste de textos, tarjetas, chips, diálogos y gráficas.
- [ ] **Texto grande:** en *Ajustes del sistema → Pantalla → Tamaño de fuente*, subir al máximo y recorrer todas las pantallas comprobando legibilidad y scroll.

---

## 6. Verificación de hilo principal (`StrictMode` + Profiler)

- [ ] **StrictMode en debug:** ejecutar la variante `debug` en emulador/dispositivo, abrir **Logcat** en Android Studio filtrando por `StrictMode` y navegar por Login, Productos, Movimientos, Categorías y Realtime.
  - **Resultado esperado:** no deben registrarse violaciones de red en el hilo principal (`StrictModeDiskRead` solo si existiera lectura puntual de inicialización; cero `NetworkViolation` en `main`).
- [ ] **Android Studio Profiler:** abrir *View → Tool Windows → Profiler*, adjuntar al proceso `com.inventtrack` y grabar una sesión de CPU/Network mientras se sincronizan productos y se registran movimientos para evidenciar que la red corre fuera del hilo principal.

---

## 7. Reporte de bugs en GitHub Issues

Si alguna prueba falla:
1. Ir a **Issues → New issue** en el repositorio `JohandryViles/InventTrack`.
2. Incluir: pantalla afectada, pasos para reproducir, resultado esperado, resultado actual, dispositivo/API y captura o log de Logcat.
3. Asignar la etiqueta **`bug`** y asignar el issue al integrante responsable del módulo.
