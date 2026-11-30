# Eventia

Aplicación Android para descubrir eventos y lugares, ver su ubicación en un mapa, guardar favoritos para consultarlos sin conexión e inscribirse a eventos con cupos limitados.

Proyecto final de **Programación de Aplicaciones Móviles 1**.

## Versiones

| Herramienta | Versión |
| --- | --- |
| Android Studio | 2026.1 (build 261.26222.65) |
| JDK | 25 (JBR incluido en Android Studio). El código compila con Java 17 |
| Gradle | 9.5.0 (wrapper) |
| Android Gradle Plugin | 9.3.3 |
| Kotlin | 2.2.10 |
| compileSdk / targetSdk | 37 |
| minSdk | 31 (Android 12). Las prácticas usan 33; se bajó a 31 para probar en un teléfono con Android 12, el código no usa nada exclusivo de Android 13 |

| Biblioteca | Versión | Para qué |
| --- | --- | --- |
| Jetpack Compose (BOM) + Material 3 | 2026.02.01 | Interfaz |
| Navigation Compose | 2.9.8 | Navegación con argumentos (`event/{id}`) |
| Retrofit + converter-gson | 3.0.0 | API REST |
| Room (`androidx.room3`) | 3.0.3 | Favoritos y caché del catálogo |
| DataStore Preferences | 1.1.7 | Sesión (token) y hora de la última descarga |
| Hilt | 2.60.1 | Inyección de dependencias |
| Coil 3 | 3.3.0 | Imágenes desde URL |
| Maps Compose | 4.4.1 | Mapa con marcadores |

## Configuración y ejecución

1. Abrir la carpeta `Eventia` en Android Studio y esperar la sincronización de Gradle.
2. Crear o editar `local.properties` en la raíz y agregar la API key de Google Maps:
   ```properties
   MAPS_API_KEY=tu_api_key
   ```
   El archivo `local.properties` **no se sube a Git**. Sin key, la app funciona igual, pero los mapas se ven en gris.
3. Elegir un emulador o dispositivo con Android 12 o superior y presionar **Run**.

**API:** `https://eventia.jmacboy.dev/api/` (definida en `di/HiltAppModule.kt`, constante `BASE_URL`).

**Cuenta de prueba:** `test@test.com` / `test!123` (de la colección de Postman de la materia). También se puede crear una cuenta desde la app.

## Arquitectura

MVVM + Repository, con inyección de dependencias con Hilt.

```
Pantalla (Compose)  ──observa StateFlow──▶  ViewModel (@HiltViewModel)
                                                │ llama
                                                ▼
                                  Repository (interfaz + implementación)
                                   │                 │                │
                                   ▼                 ▼                ▼
                            Retrofit (API)     Room (BD local)   DataStore (sesión)
```

- Las **pantallas** solo dibujan el estado y avisan al ViewModel de lo que hace el usuario.
- Cada **ViewModel** tiene un `data class ...UiState` con carga, contenido, vacío y error, expuesto como `StateFlow`.
- Los **repositorios** son interfaces (`EventRepository`, `FavoriteRepository`, `AuthRepository`). Los ViewModels no tocan Retrofit, Room ni DataStore directamente.
- Los **DTO** de la API (`api/models`) se convierten a **modelos de dominio** (`models/Models.kt`) en `repositories/Mappers.kt`, así que no llegan a la UI.

### Estructura

```
com.example.eventia
├── MainActivity.kt
├── api/                 EventiaAPI (Retrofit), AuthInterceptor (token + 401), models/ (DTOs)
├── db/                  AppDatabase, dao/, entities/ (CachedEvent, FavoriteEvent)
├── datastore/           SessionStore (token, usuario, hora de última actualización)
├── di/                  EventiaApplication, HiltAppModule
├── models/              Modelos de dominio (Event, Venue, Category, User, Catalog)
├── repositories/        EventRepository, FavoriteRepository, AuthRepository, Mappers
├── utils/               AppError (errores HTTP → mensajes), DateUtils, NetworkMonitor, MapsUtils
└── ui/
    ├── components/      EventCard (reutilizada), StateViews, LocationMap
    ├── navigation/      AppNavigation (NavHost + barra inferior), MainViewModel
    ├── screens/         Login, Explore (eventos/lugares), EventDetail, VenueDetail, Map, Favorites, Profile
    └── theme/
```

## Cómo se cumple cada requisito

| Requisito | Dónde |
| --- | --- |
| RF-01 Catálogo | `EventListViewModel` + `ExploreScreen`. Imagen sustituta con Coil (`EventImage`) |
| RF-02 Detalle sin perder posición | Navegación a `event/{id}`; el ViewModel y el `LazyColumn` del catálogo se conservan en la pila |
| RF-03 Búsqueda + filtro | `onQueryChange` espera 300 ms (`delay(300)` y cancela la búsqueda anterior). Chips de categoría combinables y "Limpiar filtros" |
| RF-06 Actualizar | Deslizar hacia abajo (`PullToRefreshBox`) o botón ↻. Si falla y hay datos, se mantienen y se muestra un Toast |
| RF-13 Lugares | Pestaña "Lugares" + `VenueDetailScreen`; evento ↔ lugar navegan entre sí |
| RF-04 Favoritos | Tabla `favorite_event` en Room. "Deshacer" con Snackbar en `FavoritesScreen` |
| RF-05 Sin conexión | Favoritos 100% locales. El detalle se busca en favoritos o caché si no hay red. Aviso global con `NetworkMonitor` |
| RF-14 Caché | `EventRepositoryImpl.getEvents()`: API → guarda en `cached_event`; si `IOException` → lee Room y muestra "Sin conexión · datos de hace X" |
| RF-11 Cuenta | `LoginViewModel` valida correo y contraseña de 8+ caracteres; errores 422 bajo cada campo. Token en DataStore; el Splash entra directo si hay sesión |
| 401 | `AuthInterceptor` borra la sesión y emite `sessionExpired`; `AppNavigation` lleva al login |
| RF-12 Inscripción | `EventDetailViewModel.toggleAttendance()`. La API devuelve el evento actualizado (cupos). 409 → diálogo. Sin sesión → login y regresa |
| RF-07/08 Mapa | `MapScreen`: marcadores solo con coordenadas válidas (`Event.hasLocation`), filtro de categoría, tarjeta con "Ver detalle" |
| RF-09 Indicaciones | `utils/MapsUtils.kt`: Intent `geo:` a la app de mapas externa. Si no hay ninguna, Toast sin cerrar la app |

## Escenarios verificados manualmente

- [x] Login con la cuenta de prueba → catálogo con datos reales de la API.
- [x] Evento sin imagen → se muestra la imagen sustituta.
- [x] Cerrar la app, activar modo avión y abrirla → entra sin login (sesión guardada) y muestra el catálogo desde caché con el aviso "Sin conexión · datos de hace...".
- [x] Favorito marcado → sigue después de forzar el cierre de la app.
- [x] Quitar un favorito sin conexión → Snackbar "Deshacer" lo restaura.
- [x] Sin red al iniciar sesión → mensaje "Sin conexión a Internet" (no se cierra la app).
- [x] Inscribirse → cupos 997 → 996, "Estás inscrito" y el evento aparece en Perfil > Próximas.
- [x] Cancelar la inscripción → el evento desaparece del perfil.
- [ ] Rotación del dispositivo (pendiente de verificar).
- [ ] Evento sin cupos (409) y token inválido (401) (pendiente de verificar).

## Limitaciones conocidas

- Sin API key de Google Maps, los mapas aparecen grises; los marcadores y el botón "Cómo llegar" siguen funcionando.
- El caché guarda solo el catálogo completo (sin filtros). Sin conexión, la búsqueda y el filtro se aplican sobre ese caché.
- Los lugares no se guardan en caché: sin conexión, la pestaña "Lugares" muestra el error con "Reintentar".
- RF-10 (eventos cercanos, opcional) no está implementado.
