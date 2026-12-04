# Parchís en Red

Arquitectura de Software (ITSON) · Equipo 3 · Ramon Montoya Manjarrez y Gustavo Romero Gonzalez

Proyecto final: el Parchís completo **en red**, una computadora por jugador, con los cinco casos de uso:

| Caso de uso | Qué hace |
|---|---|
| CU-01 Registrarse y unirse a la sala | Nombre, color y avatar; entra a la sala de espera y ve a los de las otras computadoras. |
| CU-02 Iniciar partida | Con 2 a 4 jugadores y todos listos, cualquiera presiona "Iniciar partida" y empieza en todas las computadoras. |
| CU-03 Lanzar dado y mover ficha | Turnos, dado, salir con 5, capturas, barreras, casillas seguras, tiro extra con 6, captura o meta; tercer 6 pierde el turno; el dado se tira solo a los 15 s. |
| CU-04 Abandonar partida | Con confirmación; sus fichas salen del tablero, el turno pasa y, si queda uno solo, ese gana. Cerrar la ventana también abandona. |
| CU-05 Terminar partida y registrar estadísticas | Gana quien mete sus 4 fichas; pantalla de resultados con puntos y fichas, y cada computadora suma la partida jugada (y ganada) al perfil de su jugador en MySQL. |

Estilo arquitectónico asignado: **basado en eventos**, encapsulado en el subsistema de comunicación. Organizado en capas
(presentación, negocio y datos) y en un módulo de Maven por componente.

## Cómo ejecutarlo

Requiere Java 17 o superior, MySQL 8 y Maven (el que trae NetBeans sirve).

1. **Base de datos (una vez en cada computadora).** Correr `bd/parchis.sql` en MySQL (Workbench: File > Open SQL Script,
   y ejecutar). Crea la base `parchis`, la tabla `perfil` y un usuario solo para el juego.
2. **Conexión.** Copiar `parchis-bd.properties.ejemplo` como `parchis-bd.properties` y poner ahí el usuario y la
   contraseña. Ese archivo no se sube a GitHub.
3. **Compilar.** En NetBeans: abrir el proyecto `parchis` y hacer *Clean and Build*. O `mvn install`.
4. **Jugar.** En la computadora que tendrá el bus: `ejecutar-parchis.bat`. En las demás:
   `ejecutar-parchis.bat <ip-de-esa-computadora>` (la de Radmin, por ejemplo). La primera que entra abre el bus.

- El prototipo del estilo (Hito 2A): `ejecutar-prototipo.bat bus` en una computadora y
  `ejecutar-prototipo.bat <nombre> <ip-del-bus>` en cada una.
- Pruebas: `mvn test` (58 pruebas). Incluyen la prueba de contrato de la sala contra el mock y contra el subsistema real,
  las reglas del Parchís, partidas completas entre dos "computadoras" (en memoria y por el bus real con sockets), el
  abandono, las estadísticas y `PerfilBO` con `PerfilDAOMemoria`, sin MySQL.

### Una partida

1. Cada jugador abre el juego en su computadora (ver arriba), se registra y presiona "Confirmar estado".
2. Cuando todos están listos (mínimo 2), cualquiera presiona "Iniciar partida": a todos se les abre el tablero.
3. En tu turno presiona "Lanzar dado"; si puedes mover más de una ficha, haz clic en la que quieras (se marca con un aro).
4. "Abandonar partida" (arriba a la izquierda) te saca de la partida y de la sala.
5. Al terminar, la pantalla de resultados muestra el ganador, tus puntos y tus estadísticas; "Volver al inicio" te
   regresa a la sala para jugar otra.

## Cómo se juega en red sin servidor

Cada computadora tiene su propia copia de la sala y de la partida. Nadie la cambia directamente: cada acción (registrarse,
marcarse listo, iniciar, lanzar, mover, abandonar) se **publica como evento** en el bus, el bus la numera y la reparte a
todas en el mismo orden, y todas aplican las mismas reglas. **El dado lo tira la computadora del jugador en turno y el
valor viaja dentro del evento**, así todas llegan al mismo tablero.

## El CU-01

El jugador escribe su nombre, elige color y avatar, y presiona "Registrar perfil". Si todo está bien entra a la
sala de espera y ve a los demás jugadores, aunque estén en otra computadora; ahí puede confirmar que está listo.
Su perfil se guarda en MySQL de su computadora (si ya existía, se carga).

| Flujo | Qué pasa |
|---|---|
| Normal | Queda registrado y entra a la sala de espera. En las demás computadoras lo ven llegar. |
| A1 | El nombre está vacío, es muy largo o ya existe: se muestra el mensaje y no se registra. |
| A2 | El color ya lo tiene alguien (en cualquier computadora): se muestra el mensaje y solo se dejan elegir los libres. |
| A3 | La sala ya tiene 4 jugadores: se muestra el mensaje y no se registra. |

## El riesgo del estilo y cómo lo resolvimos

En el estilo basado en eventos el orden en que llegan los eventos no está garantizado. Si dos jugadores eligen el mismo
color al mismo tiempo, cada computadora podría ver un ganador distinto. Lo resolvimos así:

- Nadie se agrega a la sala directamente: quien se registra **publica una solicitud** en el bus.
- El bus (`RelevoEventos`) **numera cada evento** y lo reparte a todas las computadoras en ese orden.
- Cada computadora aplica las mismas validaciones en ese mismo orden, así que **en todas gana el primero** y al
  segundo le llega el flujo A2.
- El bus guarda el historial: quien se conecta tarde recibe primero lo que ya pasó y su sala queda igual a las demás.

## Componentes (un módulo de Maven cada uno)

| Módulo | Capa | Qué tiene |
|---|---|---|
| `parchis-presentacion` | Presentación | Las pantallas de los storyboards (`FormRegistro`, `FormSalaEspera`, `FormPartida` con `PanelTablero` y `AvisoJuego`, `FormResultados`), `ControlSala` (CU-01, CU-02), `ControlPartida` (CU-03 a CU-05), el `main` y `FabricaSubsistemas`. |
| `parchis-sala-api` | Negocio | Paquete de interfaces del subsistema Sala: `IFachadaSala` (registrar, marcar listo, iniciar partida, salir), `SalaException`, `ObservadorSala`. |
| `parchis-sala` | Negocio | Subsistema Sala real: `FachadaSala`, `EstadoSala` y las validaciones `NombreValido`, `SalaConLugar`, `ColorLibre`. |
| `parchis-partida-api` | Negocio | Paquete de interfaces del subsistema Partida: `IFachadaPartida` (lanzar, mover, abandonar), `ObservadorPartida`, `PartidaException`. |
| `parchis-partida` | Negocio | Subsistema Partida: `FachadaPartida` (la partida compartida por eventos y las estadísticas al terminar), `ReglasParchis`, `IDado` y `DadoAleatorio`. |
| `parchis-sala-mock` | Negocio | `FachadaSalaMock` del Hito 2A; pasa la misma prueba de contrato que el real. |
| `parchis-perfiles` | Negocio | Objeto de negocio `PerfilBO` (obtener o crear el perfil, registrar partida, consultar) y `NegocioException`. |
| `parchis-comunicacion-api` | Negocio | Paquete de interfaces de comunicación: `IComunicacion`, `ReceptorMensajes`. |
| `parchis-comunicacion-eventos` | Negocio | El estilo basado en eventos: `BusEventosRed`, `RelevoEventos` y el prototipo. |
| `parchis-datos` | Datos | `IPerfilDAO` (`guardar`, `buscarPorNombre`, `registrarPartida`), `PerfilDAOMySQL` (todo el SQL), `PerfilDAOMemoria` (para probar sin MySQL), `PerfilEntidad`, `ConexionBD`, `PersistenciaException`. |
| `parchis-dtos` | Entre capas | `JugadorDTO`, `SalaDTO`, `PerfilDTO`, `MensajeDTO`, `ColorJugador`, `PartidaDTO`, `EstadoFicha`, `ResultadoDTO`, `ResultadoJugadorDTO`. |

Las pantallas y los controles solo conocen las interfaces (`IFachadaSala`, `IFachadaPartida` y sus observadores) y los DTOs. `FabricaSubsistemas` es la única
clase que nombra implementaciones concretas.

El modelo de StarUML con las 4+1 vistas está en `modelo/ParchisEnRed_Equipo3.mdj`: casos de uso, análisis de los cinco
casos de uso, diseño de cada subsistema con sus secuencias, componentes y despliegue. `modelo/ParchisEnRed_CU01_Equipo3.mdj`
es la versión de los hitos 2A y 2B. El código de la Unidad I quedó en la etiqueta `unidad-1`.
