# chess-software

Sistema de salas para jugar al ajedrez entre dos usuarios, desarrollado como proyecto individual de Ingeniería del Software 2.

El proyecto está en construcción. Este documento crece con cada incremento y sólo describe lo que ya funciona.

## Requisitos

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK

## Módulos

- `applications/game-service`: servicio web de partidas. Contiene el dominio de ajedrez completo; por HTTP sólo ofrece de momento la comprobación de estado `GET /health`.

## Pruebas

```shell
mvn test
```

## Ejecutar game-service

Los argumentos son el puerto y el identificador de la instancia, que se devuelve en la cabecera `X-Node`.

```shell
mvn package
java -jar applications/game-service/target/game-service-1.0-SNAPSHOT.jar 8083 game-1
curl -i http://localhost:8083/health
```

## Dominio de ajedrez

El núcleo de `game-service` está en `architecture` y sólo usa el JDK.

- `model`: `Board` y `Position` son inmutables; cada movimiento produce una posición nueva. `Game` guarda los movimientos y permite recorrer sus posiciones en orden.
- `domain`: `MoveValidator` combina una lista de reglas `Rule`. `LegalMoves` obtiene los movimientos válidos, `ThreatDetector` detecta casillas atacadas y jaques, y `StatusCalculator` indica si hay jaque, mate o ahogado.
- `ports`: contratos para convertir una posición a texto. `FenSerializer` y `FenDeserializer` los implementan en `infrastructure/adapters` con los seis campos de FEN.

`Game` avisa a sus `Observer` antes de aceptar cada movimiento. `LegalMoveObserver` valida la jugada con la posición de ese momento; si la rechaza, la partida no cambia.

### Reglas implementadas

- Movimiento y captura de todas las piezas, y turno alterno.
- Enroque corto y largo, captura al paso y promoción a dama, torre, alfil o caballo.
- Jaque, prohibición de dejar al propio rey en jaque, jaque mate y ahogado.

### Límites

No se adjudican tablas por repetición, por la regla de los 50 movimientos ni por material insuficiente, aunque se conservan los contadores de FEN. No hay reloj ni inteligencia artificial.
