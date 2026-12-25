# chess-software

Sistema de salas para jugar al ajedrez entre dos usuarios, desarrollado como proyecto individual de Ingeniería del Software 2.

El proyecto está en construcción. Este documento crece con cada incremento y sólo describe lo que ya funciona.

## Requisitos

- JDK 27
- Maven 3.9 o posterior, ejecutándose con ese JDK

## Módulos

- `applications/game-service`: servicio web de partidas. De momento sólo ofrece la comprobación de estado `GET /health`.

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
