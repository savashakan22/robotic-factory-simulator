# Robotic Factory Simulator

A Java 17 and Swing course project based on the Robotic Factory Simulator supplied by Télécom Paris. The project keeps the factory model in one place and runs it locally, behind a socket persistence server, or behind a Spring Boot simulation service.

## Exercise checkpoints

| Git tag | What to run |
| --- | --- |
| `exercise-1` | Import the existing Eclipse project and run `config/SimulatorApplication.launch`. Start Animation lets the two robots demonstrate parallel motion and livelock recovery. |
| `exercise-2` | Start `fr.tp.inf112.projects.robotsim.net.PersistenceServer` as a Java application. Run `config/SimulatorApplication.launch` with its `socket` argument, then use Save Canvas and Open Canvas. |
| `exercise-3` | Build with Maven, run the persistence and simulation services, and choose the `rest` viewer mode. |
| `exercise-4` | Start the Kafka and ZooKeeper containers, enable Kafka on the simulation service, and choose the `kafka` viewer mode. |

The first two checkpoints use the Eclipse build supplied with the starter project. Import the later checkpoints as Maven projects when using Eclipse.

## Build and run

Run these commands from the repository root using JDK 17 or newer and Maven 3.9. The build runs the JSON round-trip tests and packages a standalone Swing JAR and a Spring Boot JAR.

```sh
mvn clean verify
java -jar fr.tp.inf112.projects.robotsim/target/simulator-1.0-SNAPSHOT-standalone.jar local
```

Choose **Animation → Start Animation** to run the local demo. The `roundtrip` argument opens the same demo after a JSON round trip.

### Socket persistence

Start this server in a separate terminal. Its data directory is `data` by default, or pass a different directory as the first argument.

```sh
java -cp fr.tp.inf112.projects.robotsim/target/simulator-1.0-SNAPSHOT-standalone.jar fr.tp.inf112.projects.robotsim.net.PersistenceServer
```

Start the socket viewer with the demo factory loaded. Use **File → Save Canvas** to name a model and **File → Open Canvas** to select a saved one. Simulation runs in the viewer while the persistence server handles the files.

```sh
java -jar fr.tp.inf112.projects.robotsim/target/simulator-1.0-SNAPSHOT-standalone.jar socket
```

For the two-JVM socket exercise, run `fr.tp.inf112.projects.robotsim.net.SocketHello server 9091` and `fr.tp.inf112.projects.robotsim.net.SocketHello client 9091 "Hello World"` with the same classpath in separate terminals. The Eclipse launch uses `config/logging.properties` to send logs to the console and rotating XML files in the project’s `config/` folder.

### REST simulation

Keep the persistence server running. In another terminal, seed a demo model and start the simulation service.

```sh
java -jar fr.tp.inf112.projects.robotsim/target/simulator-1.0-SNAPSHOT-standalone.jar seed demo.factory
java -jar simulation-service/target/simulation-service-1.0-SNAPSHOT.jar
```

Open the REST viewer, select **File → Open Canvas → demo.factory**, then start the animation. Stop the animation before switching models. The viewer fetches snapshots periodically over HTTP.

```sh
java -jar fr.tp.inf112.projects.robotsim/target/simulator-1.0-SNAPSHOT-standalone.jar rest
```

The service exposes `GET /hello?name=Robot` for the Spring demo. For a saved ID, use `POST /simulation/{id}` to start, `GET /simulation/{id}` to fetch the current snapshot, and `DELETE /simulation/{id}` to stop. A stopped or unknown simulation returns HTTP 404 on GET.

### Kafka simulation

Start Docker, then run `docker compose up -d --wait` to start ZooKeeper and Kafka. Leave the persistence server running and restart the Spring service with Kafka enabled.

```sh
java -jar simulation-service/target/simulation-service-1.0-SNAPSHOT.jar --robotsim.kafka.enabled=true
java -jar fr.tp.inf112.projects.robotsim/target/simulator-1.0-SNAPSHOT-standalone.jar kafka
```

Run those two commands in separate terminals. Open the saved factory and start the animation. Start and Stop use HTTP. Viewer updates arrive on the factory’s Kafka topic, such as `simulation-demo.factory`. Use `docker compose down` when finished.

| Setting | Default | How to override |
| --- | --- | --- |
| Socket persistence | `127.0.0.1:9090` | Set Java properties `robotsim.persistence.host` and `robotsim.persistence.port` with `-D` on the server and viewer. Pass the same values as Spring properties to the simulation service. |
| Simulation API | `http://127.0.0.1:8080` | Set `-Drobotsim.simulation.url=…` on the viewer. Use `--server.port=…` and `--server.address=…` on the service. |
| Kafka broker | `localhost:9092` | Set `-Drobotsim.kafka.bootstrap=…` on the viewer and `--robotsim.kafka.bootstrap=…` on the service. |
