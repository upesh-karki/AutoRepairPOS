# Vehicle Repair Tracker

Offline, local-only vehicle repair tracking application. All data is stored as Excel (.xlsx) files—one file per vehicle (4-digit vehicle number). No database, no cloud, no internet required.

## Requirements

- **Java 17** or later
- **Maven 3.6+**

## Build

```bash
mvn clean package
```

This produces a single executable JAR: `target/vehicle-repair-tracker.jar`.

## Run

### Option 1: Run the executable JAR

```bash
java -jar target/vehicle-repair-tracker.jar
```

The app will:
1. Start a local web server on **http://localhost:8765**
2. Open your default browser to that URL
3. Use a data directory in the current working folder: `./VehicleRepairData/`

### Option 2: Custom data directory (application.properties)

Edit `src/main/resources/application.properties` and set the path where Excel files should be stored:

```properties
vehicle.repair.data.dir=C:/VehicleRepairData
```

Use forward slashes or escaped backslashes (`C:\\VehicleRepairData`). After building the JAR, this path is used by default.

### Option 3: Override via system property

```bash
java -Dvehicle.repair.data.dir=C:\VehicleRepairData -jar target/vehicle-repair-tracker.jar
```

The system property overrides `application.properties`. The folder is created automatically if it does not exist.

### Option 4: Run from Maven (development)

```bash
mvn compile exec:java -Dexec.mainClass="com.autorepair.Main"
```

(Add `exec-maven-plugin` to your `pom.xml` if needed, or run the `Main` class from your IDE.)

## Usage

1. **Search** – Enter a 4-digit vehicle number. If found, you see the vehicle and repair history. If not found, you can create a new vehicle.
2. **Vehicle** – View customer info, permanent notes, and list of repairs. Add a new repair or open an existing one.
3. **New repair** – Date/time, mechanic, discount (flat or percent), amount paid/owed, parts table (add/remove rows), and notes. Totals update as you type.
4. **Lock** – Check “Job Locked” and save to make a repair read-only. Use “Unlock to Edit” to allow edits again.
5. **Receipt** – Open the receipt view for a repair (print-friendly). Use Print or Back.

## Data storage

- **Location**: Set in `application.properties` as `vehicle.repair.data.dir`, or override with `-Dvehicle.repair.data.dir` (default: `VehicleRepairData` in the current directory).
- **Files**: One Excel file per vehicle. Filename = 4-digit vehicle number, e.g. `1234.xlsx`.
- **Safety**: Writes go to a temp file, then the original is backed up as `.xlsx.bak` and replaced. Only one file is written at a time to avoid corruption on crash or power loss.

## Project structure

- `src/main/java/com/autorepair/` – Java source
  - `Main.java` – Entry point, starts server and opens browser
  - `AppConfig.java` – Data directory configuration
  - `model/` – Vehicle, Repair, Part
  - `service/` – ExcelService (Excel read/write), VehicleService (business logic)
  - `web/` – WebServer (routes), TemplateRenderer (Pebble HTML)
- `src/main/resources/`
  - `templates/` – Pebble HTML templates
  - `static/` – CSS

## License

Use and modify as needed for your project.
