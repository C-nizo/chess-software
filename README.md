# chess-software

Sistema de salas para jugar al ajedrez entre dos usuarios, desarrollado como proyecto individual de Ingeniería del Software 2.

El proyecto está en construcción. Este documento crece con cada incremento y sólo describe lo que ya funciona.

## Requisitos

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK

## Módulos

- `applications/players-service`: servicio web de usuarios, jugadores y sesiones.
- `applications/game-service`: servicio web de partidas. Contiene el dominio de ajedrez, guarda las partidas en SQLite y valida cada jugada.

## Pruebas

```shell
mvn test
```

## Ejecutar players-service

Los argumentos son el puerto, el identificador de la instancia y el archivo de la base de datos, que se crea sola si no existe. Varias instancias pueden compartir el mismo archivo en la misma máquina.

```shell
mvn package
java -jar applications/players-service/target/players-service-1.0-SNAPSHOT.jar 8081 players-1 data/players.db
curl -i http://localhost:8081/health
```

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

## Ejecutar game-service

Los argumentos son el puerto, el identificador de la instancia, el archivo de la base de datos y la dirección de entrada a los demás servicios. La base de datos se crea sola si no existe.

```shell
mvn package
java -jar applications/game-service/target/game-service-1.0-SNAPSHOT.jar 8083 game-1 data/games.db http://localhost:8090
curl -i http://localhost:8083/health
```

`game-service` consulta la sesión a `players-service` y la sala a `matches-service`, que todavía no está implementado. Hasta entonces no se pueden iniciar partidas.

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
