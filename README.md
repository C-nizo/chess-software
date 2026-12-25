# chess-software

Sistema de salas para jugar al ajedrez entre dos usuarios, desarrollado como proyecto individual de Ingeniería del Software 2.

El proyecto está en construcción. Este documento crece con cada incremento y sólo describe lo que ya funciona.

## Requisitos

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK
- Docker Desktop con Docker Compose, para NGINX y Consul

## Módulos

- `applications/players-service`: servicio web de usuarios, jugadores y sesiones.
- `applications/matches-service`: servicio web de salas, donde se encuentran los dos jugadores.
- `applications/game-service`: servicio web de partidas. Contiene el dominio de ajedrez, guarda las partidas en SQLite y valida cada jugada.
- `applications/chess-client`: aplicación de escritorio para jugar, recuperar y observar partidas.
- `load-balancer`: configuración de NGINX y Consul, por donde pasan todas las peticiones.

## Pruebas

```shell
mvn test
```

## Ejecutar el sistema completo

NGINX y Consul se ejecutan en contenedores; los servicios Java, directamente en el equipo. Los comandos se lanzan desde la raíz del proyecto, cada servicio en su propia terminal y en este orden:

```shell
mvn package
docker compose -f load-balancer/compose.yaml up -d --wait
java -jar applications/players-service/target/players-service-1.0-SNAPSHOT.jar 8081 players-1 data/players.db http://localhost:8500
java -jar applications/players-service/target/players-service-1.0-SNAPSHOT.jar 8084 players-2 data/players.db http://localhost:8500
java -jar applications/matches-service/target/matches-service-1.0-SNAPSHOT.jar 8082 matches-1 data/matches.db http://localhost:8090 http://localhost:8500
java -jar applications/game-service/target/game-service-1.0-SNAPSHOT.jar 8083 game-1 data/games.db http://localhost:8090 http://localhost:8500
java -jar applications/chess-client/target/chess-client-1.0-SNAPSHOT.jar http://localhost:8090
```

El último comando abre un cliente; se repite para cada usuario. Las dos instancias de `players-service` son iguales y comparten la base de datos, así que una sesión abierta en una vale en la otra.

| Componente | Puerto |
|---|---|
| NGINX, entrada pública | 8090 |
| Consul, API e interfaz web | 8500 |
| `players-service` | 8081 y 8084 |
| `matches-service` | 8082 |
| `game-service` | 8083 |

### Descubrimiento y balanceo

1. Al arrancar, cada instancia se registra en Consul con su identificador, dirección, puerto y comprobación de salud. Si el registro falla, la instancia se detiene.
2. Consul consulta `/health` cada 5 segundos y retira de su DNS las instancias que no responden.
3. NGINX pregunta a ese DNS qué instancias están sanas y reparte las peticiones entre ellas, sin reiniciarse ni cambiar su configuración.

| Ruta pública | Servicio | Ruta interna |
|---|---|---|
| `/api/players/...` | `players-service` | `/players/...` |
| `/api/matches/...` | `matches-service` | `/matches/...` |
| `/api/games/...` | `game-service` | `/games/...` |

El cliente y los servicios sólo conocen la entrada pública. Las rutas internas no se pueden pedir desde ella.

### Comprobar el reparto y la caída de una réplica

La cabecera `X-Node` indica qué instancia ha respondido. Con las dos réplicas en marcha, al repetir esta petición se alternan `players-1` y `players-2`; el 401 es correcto porque no lleva sesión:

```shell
curl -i http://localhost:8090/api/players/sessions/me
```

Al detener `players-1`, todas las respuestas pasan a ser de `players-2` y las sesiones siguen siendo válidas. Al arrancarla de nuevo con el mismo comando, vuelve a recibir peticiones en unos segundos. Las instancias y su estado se ven en http://localhost:8500.

### Detener el sistema

Se detienen los servicios con `Ctrl+C` y después los contenedores. Las partidas se conservan en `data/`.

```shell
docker compose -f load-balancer/compose.yaml down
```

### Límites de la infraestructura

- Consul funciona en modo de desarrollo y no guarda los registros. Si se reinicia, hay que arrancar de nuevo los servicios.
- Sólo `players-service` tiene réplica, y ambas instancias comparten un archivo del mismo equipo. Protege de la caída de un proceso, no de la del equipo.
- Un servicio que se recupera tarda unos 10 segundos en volver a recibir peticiones.
- `host.docker.internal` requiere Docker Desktop.

## players-service

Los argumentos son el puerto, el identificador de la instancia, el archivo de la base de datos, que se crea sola si no existe, y la dirección de Consul. Varias instancias pueden compartir el mismo archivo en la misma máquina.

### Contrato HTTP

| Método y ruta | Uso | Respuesta |
|---|---|---|
| `POST /players/users` | Registrar un usuario y su jugador | 201; `userId`, `playerId`, `alias` |
| `POST /players/sessions` | Iniciar sesión | 201; `token`, `userId`, `playerId` |
| `GET /players/sessions/me` | Identificar la sesión | 200; `userId`, `playerId` |
| `DELETE /players/sessions/me` | Cerrar la sesión | 204 |
| `DELETE /players/users/me` | Dar de baja al usuario | 204 |
| `GET /players/{playerId}` | Consultar un jugador, sin sesión | 200; `playerId`, `alias` |

Las rutas terminadas en `me` exigen la cabecera `Authorization: Bearer <token>`. El registro y el inicio de sesión reciben las credenciales sólo en el cuerpo JSON; los parámetros de la URL se ignoran:

```json
{"alias": "alice", "password": "fictional-pass"}
```

El alias tiene entre 3 y 20 letras sin tilde, números, guiones o guiones bajos, y no distingue mayúsculas. La contraseña tiene entre 8 y 128 caracteres.

| Código | Errores |
|---|---|
| 400 | `INVALID_REQUEST` |
| 401 | `INVALID_CREDENTIALS`, `INVALID_SESSION` |
| 404 | `PLAYER_NOT_FOUND` |
| 409 | `ALIAS_TAKEN` |
| 500 | `INTERNAL_ERROR` |

### Usuarios y jugadores

`User` es la cuenta con la que se entra; `Player` es la identidad que aparece en las partidas. Al dar de baja un usuario se invalidan sus sesiones y ya no puede entrar, pero su jugador se conserva para el histórico y su alias no se puede reutilizar.

De la contraseña sólo se guarda un resumen PBKDF2 con una sal distinta para cada usuario.

### Límites

Las sesiones no caducan: duran hasta cerrarlas o dar de baja al usuario. No hay recuperación de contraseña ni límite de intentos, y la comunicación local es HTTP sin cifrar. No se deben usar contraseñas reales.

## matches-service

Los argumentos son el puerto, el identificador de la instancia, el archivo de la base de datos, la dirección de entrada a los demás servicios, que se usa para validar la sesión en `players-service`, y la dirección de Consul.

### Contrato HTTP

Todas las rutas de salas exigen la cabecera `Authorization: Bearer <token>` y ninguna necesita cuerpo.

| Método y ruta | Uso | Respuesta |
|---|---|---|
| `POST /matches/rooms` | Crear una sala; quien la crea juega con blancas | 201; sala |
| `POST /matches/rooms/{id}/join` | Unirse con el código; el segundo jugador juega con negras | 200; sala |
| `GET /matches/rooms/{id}` | Consultar una sala | 200; sala |

`status` es `WAITING` mientras falta el segundo jugador y `READY` cuando está completa. `black` sólo aparece en las salas completas:

```json
{"id": "K7M2QX4B", "status": "READY", "white": "player-1", "black": "player-2"}
```

| Código | Errores |
|---|---|
| 401 | `INVALID_SESSION` |
| 404 | `ROOM_NOT_FOUND` |
| 409 | `ALREADY_IN_ROOM`, `ROOM_FULL` |
| 500 | `INTERNAL_ERROR` |
| 503 | `SERVICE_UNAVAILABLE` |

### Conectar a dos usuarios

Quien crea la sala comparte su código de ocho letras y números, sin caracteres que se confundan como `0` y `O`. El otro usuario se une con ese código. La plaza se asigna en una sola operación de la base de datos, así que si dos personas se unen a la vez sólo entra una. Con la sala completa, cualquiera de los dos inicia la partida en `game-service` usando el mismo código.

## game-service

Los argumentos son el puerto, el identificador de la instancia, el archivo de la base de datos, la dirección de entrada a los demás servicios y la dirección de Consul. La base de datos se crea sola si no existe.

`game-service` consulta la sesión a `players-service` y la sala a `matches-service`. Ambas consultas usan la dirección de entrada, con las rutas `/api/players/...` y `/api/matches/...`. Si alguno no responde, las rutas de partidas devuelven 503.

### Contrato HTTP

Todas las rutas de partidas exigen la cabecera `Authorization: Bearer <token>`. El identificador de la partida es el de su sala.

| Método y ruta | Uso | Respuesta |
|---|---|---|
| `PUT /games/{id}` | Un participante inicia la partida de una sala completa | 201 al crearla, 200 si ya existía; estado |
| `GET /games/{id}` | Consultar la partida | 200; estado |
| `GET /games/{id}/legal-moves?from=e2` | Consultar los destinos válidos de una pieza | 200; `version` y `destinations` |
| `POST /games/{id}/moves` | Un participante mueve en su turno | 200; estado |
| `GET /games/{id}/history` | Consultar los movimientos y la posición tras cada uno | 200; histórico |

Cuerpo de un movimiento. `expectedVersion` es la versión que veía el jugador y `promotion` (`q`, `r`, `b` o `n`) sólo se envía al coronar:

```json
{"from": "e2", "to": "e4", "expectedVersion": 0}
```

Estado de una partida. `turn` es `WHITE` o `BLACK`; `status` es `ACTIVE`, `CHECK`, `CHECKMATE` o `STALEMATE`; `position` está en FEN:

```json
{
  "id": "room-1",
  "white": "player-1",
  "black": "player-2",
  "createdAt": "2026-12-25T10:00:00Z",
  "version": 1,
  "turn": "BLACK",
  "status": "ACTIVE",
  "position": "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1"
}
```

Los errores tienen la forma `{"error": "ILLEGAL_MOVE"}` y nunca modifican la partida:

| Código | Errores |
|---|---|
| 400 | `INVALID_REQUEST` |
| 401 | `INVALID_SESSION` |
| 403 | `NOT_A_PARTICIPANT` |
| 404 | `GAME_NOT_FOUND`, `ROOM_NOT_FOUND` |
| 409 | `ROOM_NOT_READY`, `VERSION_CONFLICT`, `GAME_FINISHED`, `NOT_YOUR_TURN`, `ILLEGAL_MOVE` |
| 500 | `INTERNAL_ERROR` |
| 503 | `SERVICE_UNAVAILABLE` |

Cualquier usuario con sesión que conozca el código puede consultar la partida, pero sólo sus dos participantes pueden iniciarla o mover.

### Persistencia

La tabla `games` guarda el identificador, la versión, la fecha de actualización y la partida en JSON: jugadores, fecha de creación, posición inicial y movimientos. Al recuperarla se repiten los movimientos y se validan de nuevo. Un movimiento sólo se guarda si la versión almacenada es la inmediatamente anterior, así que de dos jugadas simultáneas se acepta una.

## chess-client

El único argumento es la dirección de entrada a los servicios. El cliente sólo usa las rutas públicas `/api/players/...`, `/api/matches/...` y `/api/games/...`.

- **Jugar:** quien crea la sala comparte el código que aparece en pantalla. El segundo jugador lo escribe y pulsa «Entrar o continuar». La partida empieza sola cuando están los dos.
- **Mover:** al pulsar una pieza se marcan sus destinos válidos, que calcula `game-service`. Al coronar se elige la pieza.
- **Recuperar una partida:** el jugador inicia sesión y vuelve a escribir el código. El cliente consulta primero la sala y, si ya tiene plaza, continúa con su color sin volver a unirse.
- **Observar:** cualquier otro usuario con el código sigue la partida en directo. No puede mover en la interfaz y `game-service` también lo rechaza.
- **Versión:** cada jugada se envía con la versión de la posición que se ve en pantalla. Si la partida ha cambiado, el servicio la rechaza y hay que volver a mover.
- **Errores:** si se pierde la conexión, la partida sigue visible con un aviso y el cliente vuelve a intentarlo.

### Arquitectura del cliente

La interfaz Swing es un adaptador de entrada que sólo conoce `AccessInteraction`, `RoomInteraction` y `GameInteraction`. Las operaciones usan el puerto de salida `ChessService`, que implementa `HttpChessService`. En las pruebas lo sustituye un doble en memoria.

Las peticiones son asíncronas y no bloquean la ventana. Cada segundo se pide el estado de la partida, y la siguiente consulta se programa sólo cuando termina la anterior. Las respuestas con una versión más antigua se descartan.

### Límites del cliente

- La sesión no se guarda en el equipo: al cerrar la ventana hay que volver a entrar.
- Hay que conservar el código, porque no existe una lista de partidas.

## Dominio de ajedrez

El núcleo de `game-service` está en `architecture` y sólo usa el JDK.

- `model`: `Board` y `Position` son inmutables; cada movimiento produce una posición nueva. `Game` guarda los movimientos y permite recorrer sus posiciones en orden.
- `domain`: `MoveValidator` combina una lista de reglas `Rule`. `LegalMoves` obtiene los movimientos válidos, `ThreatDetector` detecta casillas atacadas y jaques, y `StatusCalculator` indica si hay jaque, mate o ahogado.
- `ports.in`: contrato `Operation`, por el que se invocan los casos de uso.
- `ports.out`: lo que el núcleo necesita del exterior, como guardar partidas, consultar otros servicios o convertir datos a texto.
- `operations`: casos de uso que implementan `Operation`.

Los adaptadores siguen la misma división: `adapters.in` recibe las peticiones HTTP y `adapters.out` implementa los puertos de salida con SQLite, JSON, FEN y HTTP.

`Game` avisa a sus `Observer` antes de aceptar cada movimiento. `LegalMoveObserver` valida la jugada con la posición de ese momento; si la rechaza, la partida no cambia.

### Reglas implementadas

- Movimiento y captura de todas las piezas, y turno alterno.
- Enroque corto y largo, captura al paso y promoción a dama, torre, alfil o caballo.
- Jaque, prohibición de dejar al propio rey en jaque, jaque mate y ahogado.

### Límites

No se adjudican tablas por repetición, por la regla de los 50 movimientos ni por material insuficiente, aunque se conservan los contadores de FEN. No hay reloj ni inteligencia artificial.
