# chess-software

Sistema de salas para jugar al ajedrez entre dos usuarios desde aplicaciones distintas, desarrollado como proyecto individual de Ingeniería del Software 2 (ULPGC).

## Objetivo

Dos personas se encuentran en una sala mediante un código, juegan una partida completa y pueden recuperarla más tarde. El servidor decide qué jugadas son válidas y conserva cada partida con sus movimientos. La interfaz muestra el tablero y envía lo que hace el jugador.

El sistema tiene tres servicios web independientes, una aplicación de escritorio y una entrada común con descubrimiento y balanceo de carga.

## Idea propia: modo espectador

Cualquier usuario con el código de una sala puede **observar la partida en directo** sin ocupar plaza ni poder mover.

- **Por qué:** en ajedrez es habitual seguir partidas ajenas, y las salas de dos plazas no lo permitían.
- **Cómo:** el espectador consulta el mismo estado e histórico que los jugadores, así que no hay una segunda versión de la partida que pueda quedar desactualizada.
- **Seguridad:** la interfaz no le deja mover y, aunque enviara la petición por su cuenta, `game-service` responde `NOT_A_PARTICIPANT`. El jugador se identifica siempre por su sesión, nunca por un dato de la petición.
- **Dónde está:** `RoomOperation.watch` y `Match.watching` en el cliente; `AddMoveOperation` y `Participants` en `game-service`.

![Un tercer usuario observa la partida](docs/images/espectador.png)

## Capturas

Pertenecen a una misma partida jugada con tres ventanas y usuarios ficticios.

**Creación de una sala**

![Sala creada, esperando al segundo jugador](docs/images/sala-creada.png)

**Unión con el código**

![El segundo jugador escribe el código](docs/images/unirse-a-sala.png)

**Tablero en juego, con los destinos válidos del caballo**

![Tablero con una pieza seleccionada](docs/images/tablero.png)

**Partida terminada y su registro de movimientos**

![Jaque mate y lista de movimientos](docs/images/partida-terminada.png)

**Reproducción de la partida terminada**

![Posición tras el movimiento 10 de 13, resaltado en la lista](docs/images/reproduccion.png)

## Requisitos y dependencias

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK
- Docker Desktop con Docker Compose, para NGINX y Consul

Maven descarga las librerías. Sus versiones se fijan una sola vez en `pom.xml`:

| Dependencia | Versión | Uso |
|---|---|---|
| Javalin | 7.2.4 | API HTTP de los servicios |
| Gson | 2.15.0 | Conversión a JSON y desde JSON |
| SQLite JDBC | 3.54.1.0 | Persistencia |
| JUnit | 5.11.4 | Pruebas |

El cliente usa Swing y `HttpClient`, incluidos en el JDK.

## Estructura del proyecto

```text
applications/
  players-service/   usuarios, jugadores y sesiones
  matches-service/   salas donde se encuentran los dos jugadores
  game-service/      dominio de ajedrez, partidas e histórico
  chess-client/      aplicación de escritorio
load-balancer/       configuración de NGINX y Consul
docs/images/         capturas
```

Cada aplicación es un módulo Maven sin dependencias de los demás y sigue la misma organización:

```text
architecture/        núcleo: sólo JDK y tipos propios
  model/             conceptos del problema
  domain/            reglas, sólo en game-service
  operations/        casos de uso
  ports/in/          cómo se invoca el núcleo
  ports/out/         lo que el núcleo necesita del exterior
infrastructure/
  Main               arranque y elección de adaptadores
  adapters/in/       HTTP en los servicios, Swing en el cliente
  adapters/out/      SQLite, JSON, FEN, HTTP y Consul
```

| Clase | Responsabilidad |
|---|---|
| `Game`, `Position`, `Board` | Partida, posición y tablero |
| `MoveValidator`, `Rule` | Validar una jugada con una lista de reglas |
| `AddMoveOperation` | Caso de uso de mover: jugador, versión, turno, regla y guardado |
| `SqliteGameStore` | Guardar y recuperar partidas |
| `JoinRoomOperation`, `SqliteRoomStore` | Asignar la segunda plaza de una sala |
| `RegisterUserOperation`, `OpenSessionOperation` | Registrar usuarios e iniciar sesión |
| `ConsulServiceRegistrar` | Registrar cada instancia al arrancar |
| `RoomOperation`, `GameOperation` | Interacciones del cliente: entrar, observar y mover |
| `GameHistory`, `Replay` | Histórico recibido y posición que se está reproduciendo |
| `MatchPanel`, `BoardPanel` | Pantalla de partida y tablero |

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
2. Consul consulta `/health` cada 5 segundos y retira de su DNS las instancias que fallan varias comprobaciones seguidas. Un fallo aislado no basta, para que un bloqueo breve de la red no deje el servicio sin instancias.
3. NGINX pregunta a ese DNS qué instancias están sanas y reparte las peticiones entre ellas, sin reiniciarse ni cambiar su configuración. Si una instancia acaba de caer y aún no se ha retirado, NGINX prueba con la otra. Usa sólo direcciones IPv4 porque la red de los contenedores no tiene salida IPv6.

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

## Arquitectura del sistema

```mermaid
flowchart TB
    client["chess-client<br/>Swing, una ventana por usuario"]
    subgraph docker["Contenedores"]
        consul["Consul :8500<br/>registro y salud"]
        nginx["NGINX :8090<br/>entrada y balanceo"]
    end
    subgraph services["Servicios web"]
        players1["players-service<br/>players-1 :8081"]
        players2["players-service<br/>players-2 :8084"]
        matches["matches-service<br/>matches-1 :8082"]
        game["game-service<br/>game-1 :8083"]
    end
    playersDb[("players.db")]
    matchesDb[("matches.db")]
    gamesDb[("games.db")]

    client -->|"HTTP y JSON"| nginx
    nginx -->|"/players"| players1
    nginx -->|"/players"| players2
    nginx -->|"/matches"| matches
    nginx -->|"/games"| game
    services -.->|"consultas entre servicios"| nginx
    services -.->|"registro"| consul
    consul -.->|"/health"| services
    nginx -.->|"DNS: instancias sanas"| consul
    players1 --> playersDb
    players2 --> playersDb
    matches --> matchesDb
    game --> gamesDb
```

Cada servicio es dueño de sus datos: ninguno abre la base de datos de otro ni importa sus clases. Las llamadas entre servicios también entran por NGINX, con el mismo descubrimiento y balanceo que las del cliente.

| Parte | Responsabilidad |
|---|---|
| Cliente | Mostrar tablero, salas y avisos; recoger lo que hace el usuario; pedir el estado cada segundo. No contiene reglas de ajedrez ni accede a las bases de datos. |
| Servicios | Identificar al usuario, asignar plazas, validar jugadas, controlar turnos y versiones, y guardar los datos. |

### Recorrido de una jugada

```mermaid
sequenceDiagram
    actor player as Jugador
    participant client as chess-client
    participant nginx as NGINX
    participant game as game-service
    participant players as players-service
    participant db as games.db
    player->>client: pulsa el destino
    client->>nginx: POST /api/games/{id}/moves
    nginx->>game: POST /games/{id}/moves
    game->>nginx: GET /api/players/sessions/me
    nginx->>players: GET /players/sessions/me
    players-->>game: jugador de la sesión, a través de NGINX
    game->>db: cargar la partida
    game->>game: participante, versión, turno y reglas
    game->>db: guardar si la versión es la siguiente
    game-->>client: estado nuevo o error
    Note over client: el rival y los espectadores<br/>lo reciben en su siguiente consulta
```

## Arquitectura hexagonal de los servicios

El ejemplo es `game-service`; los otros dos siguen el mismo esquema. Las flechas indican quién conoce a quién: todas llegan al núcleo y ninguna sale de él.

```mermaid
flowchart LR
    subgraph adaptersIn["infrastructure.adapters.in"]
        endpoint["OperationEndPoint<br/>JavalinContextInput<br/>FailureHandler"]
    end
    subgraph core["architecture"]
        portIn(["ports.in<br/>Operation"])
        operations["operations<br/>CreateGameOperation<br/>AddMoveOperation<br/>FindLegalMovesOperation<br/>RetrieveGameOperation"]
        domain["domain<br/>MoveValidator, Rule<br/>LegalMoves, StatusCalculator"]
        model["model<br/>Game, Position, Board, Move"]
        portOut(["ports.out<br/>GameStore, GameSerializer<br/>PlayersService, MatchesService"])
    end
    subgraph adaptersOut["infrastructure.adapters.out"]
        store["SqliteGameStore"]
        json["JsonGameSerializer<br/>FenSerializer"]
        http["HttpPlayersService<br/>HttpMatchesService"]
    end
    endpoint -->|usa| portIn
    operations -.->|implementa| portIn
    operations --> domain
    operations --> model
    domain --> model
    operations -->|usa| portOut
    store -.->|implementa| portOut
    json -.->|implementa| portOut
    http -.->|implementa| portOut
```

`Main` elige los adaptadores y `GameService` los conecta por constructor. Cambiar SQLite por otra base de datos sólo exige otra implementación de `GameStore`: las pruebas usan `InMemoryGameStore` sin tocar el núcleo. `ArchitectureTest` falla si `architecture` importa una librería externa o si un lado de adaptadores importa el otro.

## Arquitectura hexagonal del cliente

La interfaz es un adaptador de entrada y el servidor queda detrás de un puerto de salida.

```mermaid
flowchart LR
    subgraph clientIn["infrastructure.adapters.in"]
        swing["ChessView<br/>AccessPanel, LobbyPanel<br/>MatchPanel, BoardPanel<br/>ReplayControls"]
    end
    subgraph clientCore["architecture"]
        clientPortIn(["ports.in<br/>AccessInteraction<br/>RoomInteraction<br/>GameInteraction"])
        clientOperations["operations<br/>AccessOperation<br/>RoomOperation<br/>GameOperation"]
        clientModel["model<br/>Session, Room, Match<br/>GameState, Board<br/>GameHistory, Replay"]
        clientPortOut(["ports.out<br/>ChessService"])
    end
    subgraph clientOut["infrastructure.adapters.out"]
        clientHttp["HttpChessService<br/>JsonHttpClient<br/>FenBoardDeserializer"]
    end
    subgraph clientTest["Sólo en pruebas"]
        fake["FakeChessService"]
    end
    swing -->|usa| clientPortIn
    clientOperations -.->|implementa| clientPortIn
    clientOperations --> clientModel
    clientOperations -->|usa| clientPortOut
    clientHttp -.->|implementa| clientPortOut
    fake -.->|implementa| clientPortOut
```

`Replay` es inmutable: avanzar o retroceder devuelve otro `Replay` con otra posición. Las posiciones FEN llegan en una sola respuesta del histórico, así que recorrer la partida no hace más peticiones ni repite reglas de ajedrez en el cliente.

Las peticiones son asíncronas y no bloquean la ventana. Cada segundo se pide el estado de la partida, y la siguiente consulta se programa sólo cuando termina la anterior. Las respuestas con una versión más antigua se descartan.

## Dominio de ajedrez

```mermaid
classDiagram
    class Game {
        +add(Move) Game
        +add(Observer) Game
        +position() Position
        +iterator() Iterator~Position~
        +version() int
    }
    class Position {
        <<record>>
        +next(Move) Position
        +requiresPromotion(Move) boolean
    }
    class Board {
        <<record>>
        +pieceAt(Square) Optional~Piece~
        +isPathClear(Square, Square) boolean
        +next(Square, Square) Board
    }
    class State {
        <<record>>
        side
        castlingRights
        enPassantTarget
        halfmoveClock
        fullmoveNumber
    }
    class Move {
        <<record>>
        from
        to
        promotion
    }
    class Observer {
        <<interface>>
        +check(Position, Move)
    }
    class Rule {
        <<interface>>
        +isLegal(Move) boolean
    }
    class LegalMoveObserver
    class MoveValidator
    class PieceMovementRule
    class KingSafetyRule
    class ThreatDetector
    class LegalMoves
    class StatusCalculator
    class GameFactory

    Game o-- "0..*" Move
    Game o-- "1..*" Position
    Game o-- "1..*" Observer
    Position *-- Board
    Position *-- State
    Observer <|.. LegalMoveObserver
    LegalMoveObserver ..> MoveValidator
    MoveValidator o-- "1..*" Rule
    Rule <|.. PieceMovementRule
    Rule <|.. KingSafetyRule
    PieceMovementRule o-- "8" Rule : peón, caballo, alfil...
    KingSafetyRule ..> ThreatDetector
    LegalMoves ..> MoveValidator
    StatusCalculator ..> LegalMoves
    StatusCalculator ..> ThreatDetector
    GameFactory ..> Game : crea
```

- `Board` y `Position` son inmutables: cada movimiento produce una posición nueva y no altera las anteriores.
- `Game` guarda los movimientos y se puede recorrer posición a posición. Antes de aceptar una jugada avisa a sus `Observer`; `LegalMoveObserver` la valida con la posición de ese momento y, si la rechaza, la partida no cambia.
- `MoveValidator` exige que se cumplan todas las reglas; `PieceMovementRule`, que se cumpla la de alguna pieza. Añadir una regla es añadir una clase `Rule`.
- `LegalMoves` obtiene los movimientos válidos, `ThreatDetector` detecta casillas atacadas y jaques, y `StatusCalculator` indica si hay jaque, mate o ahogado.

### Reglas implementadas

- Movimiento y captura de todas las piezas, y turno alterno.
- Enroque corto y largo, captura al paso y promoción a dama, torre, alfil o caballo.
- Jaque, prohibición de dejar al propio rey en jaque, jaque mate y ahogado.

Es un subconjunto de las reglas oficiales. La partida sólo termina por jaque mate o por ahogado; lo que queda fuera se indica en [Límites conocidos](#límites-conocidos).

## Modelo de datos

Cada servicio crea su propia base de datos SQLite. Las líneas discontinuas unen datos de servicios distintos: son identificadores, no claves ajenas.

```mermaid
erDiagram
    players ||--|| users : "identidad de"
    users ||--o{ sessions : abre
    players ||..o{ rooms : "blancas o negras"
    rooms ||..o| games : "mismo id"
    players {
        text id PK
        text alias UK
    }
    users {
        text id PK
        text player_id FK
        text password_hash
        integer active
    }
    sessions {
        text token PK
        text user_id FK
        text created_at
    }
    rooms {
        text id PK
        text white
        text black
        text created_at
    }
    games {
        text id PK
        integer version
        text game
        text updated_at
    }
```

La columna `game` contiene la partida en JSON: jugadores, fecha de creación, posición inicial en FEN y movimientos en orden.

```json
{
  "id": "K7M2QX4B",
  "white": "player-1",
  "black": "player-2",
  "createdAt": "2026-12-25T10:00:00Z",
  "initialPosition": "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1",
  "moves": ["e2e4", "e7e5"]
}
```

Al recuperarla se repiten los movimientos y se validan de nuevo. No se guarda el turno ni el resultado porque se obtienen de los movimientos. La versión es el número de movimientos: uno nuevo sólo se guarda si la versión almacenada es la inmediatamente anterior, así que de dos jugadas simultáneas se acepta una.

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

## matches-service

Los argumentos son el puerto, el identificador de la instancia, el archivo de la base de datos, la dirección de entrada a los demás servicios, que se usa para validar la sesión en `players-service`, y la dirección de Consul.

### Contrato HTTP

Todas las rutas de salas exigen la cabecera `Authorization: Bearer <token>` y ninguna necesita cuerpo.

| Método y ruta | Uso | Respuesta |
|---|---|---|
| `POST /matches/rooms` | Crear una sala; quien la crea juega con blancas | 201; sala |
| `POST /matches/rooms/{id}/join` | Unirse con el código; el segundo jugador juega con negras | 200; sala |
| `GET /matches/rooms/{id}` | Consultar una sala | 200; sala |

`black` sólo aparece cuando la sala está completa, es decir, cuando ya tiene segundo jugador:

```json
{"id": "K7M2QX4B", "white": "player-1", "black": "player-2"}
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

## chess-client

El único argumento es la dirección de entrada a los servicios. El cliente sólo usa las rutas públicas `/api/players/...`, `/api/matches/...` y `/api/games/...`.

- **Jugar:** quien crea la sala comparte el código que aparece en pantalla. El segundo jugador lo escribe y pulsa «Entrar o continuar». La partida empieza sola cuando están los dos.
- **Mover:** al pulsar una pieza se marcan sus destinos válidos, que calcula `game-service`. Al coronar se elige la pieza.
- **Recuperar una partida:** el jugador inicia sesión y vuelve a escribir el código. El cliente consulta primero la sala y, si ya tiene plaza, continúa con su color sin volver a unirse.
- **Observar:** cualquier otro usuario con el código sigue la partida en directo. No puede mover en la interfaz y `game-service` también lo rechaza.
- **Reproducir:** al terminar la partida aparecen botones para ir al inicio, al movimiento anterior, al siguiente y al final. También sirven las teclas Inicio, izquierda, derecha y Fin. Al pulsar un movimiento de la lista, de blancas o de negras, se salta a su posición y queda resaltado. Pueden usarlo los jugadores y los espectadores, y vuelve a estar disponible al entrar otra vez con el código.
- **Versión:** cada jugada se envía con la versión de la posición que se ve en pantalla. Si la partida ha cambiado, el servicio la rechaza y hay que volver a mover.
- **Errores:** si se pierde la conexión, la partida sigue visible con un aviso y el cliente vuelve a intentarlo.

## Verificación

### Pruebas automáticas

```shell
mvn test
```

Son 280 y no necesitan Docker ni otros servicios. GitHub Actions las repite en cada publicación.

| Módulo | Pruebas | Qué comprueban |
|---|---|---|
| `game-service` | 147 | Reglas, conteo de jugadas legales frente a valores conocidos, FEN, casos de uso, API, persistencia y reinicio |
| `players-service` | 46 | Registro, sesiones, baja, contraseñas y API |
| `matches-service` | 26 | Salas, uniones simultáneas y API |
| `chess-client` | 61 | Código de sala, interacciones, reproducción e interfaz con un doble del servidor, y adaptador HTTP |

Los dobles de prueba sustituyen puertos sin cambiar el núcleo: `InMemoryGameStore` por SQLite y `FakeChessService` por los servicios web.

### Prueba completa

Se ha ejecutado desde un clon limpio, con los comandos de este documento y tres ventanas:

1. Tres usuarios se registran. El primero crea una sala, el segundo se une con el código y el tercero observa.
2. Se juegan movimientos y las tres ventanas muestran la misma posición. Los clics del espectador no tienen efecto.
3. A mitad de partida se matan los cuatro procesos Java. Las ventanas avisan y siguen mostrando el tablero.
4. Se arrancan de nuevo con los mismos archivos. Las tres ventanas continúan con todos los movimientos y la sesión abierta.
5. La partida termina en jaque mate. Un jugador cierra su ventana, vuelve a entrar con el código y la recupera con su color.
6. El histórico devuelve los trece movimientos y la posición tras cada uno.
7. Los tres recorren la partida terminada hacia atrás y hacia delante, también pulsando cada movimiento de la lista, cada uno a su ritmo y sin modificarla.

### Peticiones rechazadas

Respuestas obtenidas en esa misma ejecución. Tras las cinco primeras, la partida seguía en la versión 0 y en la posición inicial:

| Petición | Respuesta |
|---|---|
| Mover el peón de e2 a e5 | 409 `ILLEGAL_MOVE` |
| Mover con negras en el turno de blancas | 409 `NOT_YOUR_TURN` |
| Mover como espectador | 403 `NOT_A_PARTICIPANT` |
| Mover sin indicar el destino | 400 `INVALID_REQUEST` |
| Enviar un JSON incompleto | 400 `INVALID_REQUEST` |
| Mover con una versión antigua | 409 `VERSION_CONFLICT` |
| Mover en una partida terminada | 409 `GAME_FINISHED` |
| Iniciar la partida sin segundo jugador | 409 `ROOM_NOT_READY` |
| Unirse a una sala completa | 409 `ROOM_FULL` |
| Consultar una sala o una partida que no existe | 404 `ROOM_NOT_FOUND`, `GAME_NOT_FOUND` |
| Consultar una partida sin sesión | 401 `INVALID_SESSION` |

## Límites conocidos

**Reglas**

- No se adjudican tablas por repetición, por las reglas de los 50 y los 75 movimientos ni por material insuficiente. Los contadores de FEN se actualizan en cada jugada, pero no terminan la partida.
- No hay reloj, abandono, oferta de tablas ni inteligencia artificial.

**Usuarios y seguridad**

- Las sesiones no caducan: duran hasta cerrarlas o dar de baja al usuario.
- No hay recuperación de contraseña ni límite de intentos.
- La comunicación local es HTTP sin cifrar. No se deben usar contraseñas reales.

**Persistencia y concurrencia**

- Cada base de datos es un archivo SQLite del equipo. Admite varias instancias en la misma máquina, no en máquinas distintas.
- Las salas y las partidas no se borran.
- Si dos jugadas llegan a la vez, una se guarda y la otra recibe `VERSION_CONFLICT`.

**Comunicación**

- El cliente pregunta por cambios cada segundo, así que una jugada puede tardar ese tiempo en verse.
- Si un servicio no responde, los que dependen de él contestan 503 hasta que vuelve.

**Cliente**

- La sesión no se guarda en el equipo: al cerrar la ventana hay que volver a entrar.
- Hay que conservar el código, porque no existe una lista de partidas.

**Infraestructura**

- Consul funciona en modo de desarrollo y no guarda los registros. Si se reinicia, hay que arrancar de nuevo los servicios.
- Sólo `players-service` tiene réplica, y ambas instancias comparten un archivo del mismo equipo. Protege de la caída de un proceso, no de la del equipo.
- Un servicio que se recupera tarda unos 10 segundos en volver a recibir peticiones.
- `host.docker.internal` requiere Docker Desktop.
- En Windows se han observado bloqueos ocasionales de la red local, normalmente de unos 10 segundos, aunque se ha llegado a observar uno de unos 40. Mientras duran, el cliente avisa y conserva el tablero; después continúa solo. Conviene arrancar los servicios con antelación y comprobar que responden.
