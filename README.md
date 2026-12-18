# PBL1 · S11.1 · Pool de conexiones de la tienda del campus

Repo base del **"Taller de pruebas: monitoreo y recursos"** (semana 11, sesión 1) de
*Arquitectura e Ingeniería de Software para Sistemas Transaccionales (PBL)*, Universidad Icesi.
La guía del taller está en DocuPBL, en la pestaña **Taller** de la sesión.

## Qué trae

- `sql/tienda.sql`: el esquema y los datos de la tienda del campus (`cliente`, `producto` y
  `pedido`).
- `Conexiones.java`: crea un `DataSource` directo (`PGSimpleDataSource`) o uno de HikariCP.
- `DataSourceBase.java`: lo que la interfaz `DataSource` exige y un pool simple no necesita.
- `Consultas.java`: dos consultas de la tienda. Una de ellas tiene una fuga.
- `Carga.java`: lanza miles de consultas desde varios hilos y reporta tiempo, errores y
  conexiones vistas por PostgreSQL.
- `MonitorPostgres.java`: cuenta las conexiones de la tienda en `pg_stat_activity`.
- `PoolSimple.java`: el esqueleto del pool que escribes en el taller.
- `DataAccessException.java`: la excepción con la que se reportan las fallas de datos.
- En `src/test`: `PoolSimpleTest` (pasos 2 a 5), `MonitoreoTest` (paso 6) y `RetoTest` (el reto).
  Todas fallan al principio.

## Lo que necesitas

- Java 21 y Maven.
- PostgreSQL 17, con Docker o instalado.

## Preparar la base

Con Docker:

```bash
docker run --name pbl-tienda -e POSTGRES_USER=pbl -e POSTGRES_PASSWORD=pbl -e POSTGRES_DB=tienda -p 5432:5432 -d postgres:17
docker exec pbl-tienda createdb -U pbl tienda_test
docker exec -i pbl-tienda psql -U pbl -d tienda < sql/tienda.sql
docker exec -i pbl-tienda psql -U pbl -d tienda_test < sql/tienda.sql
```

Con PostgreSQL instalado:

```bash
psql -U postgres -c "CREATE USER pbl WITH PASSWORD 'pbl'"
psql -U postgres -c "CREATE DATABASE tienda OWNER pbl"
psql -U postgres -c "CREATE DATABASE tienda_test OWNER pbl"
psql -U pbl -h localhost -d tienda -f sql/tienda.sql
psql -U pbl -h localhost -d tienda_test -f sql/tienda.sql
```

Si PostgreSQL no está en `localhost:5432`, agrega `-Dtienda.servidor=host:puerto` a los
comandos de abajo.

## Correr

`Carga` recibe el modo (`directo`, `pool` o `hikari`), los hilos, las peticiones, el tamaño del
pool y, opcional, `fuga`:

```bash
mvn -q compile exec:java -Dexec.mainClass=co.edu.icesi.pbl.tienda.Carga -Dexec.args="directo 8 2000"
mvn -q compile exec:java -Dexec.mainClass=co.edu.icesi.pbl.tienda.Carga -Dexec.args="pool 8 2000 10"
mvn -q test -Dtest='PoolSimpleTest#paso2*'
```

En PowerShell, pon los parámetros entre comillas:
`mvn -q compile exec:java "-Dexec.mainClass=co.edu.icesi.pbl.tienda.Carga" "-Dexec.args=directo 8 2000"`.

Para ver los avisos de HikariCP (detección de fugas), corre sin `-q`.
