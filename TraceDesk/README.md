# TraceDesk — Final Offline Edition

TraceDesk is a Java desktop application for managing lost-and-found activity on a university campus. It uses Java Swing, JDBC, SQLite, object-oriented design, and an MVC-style architecture.

This finalized edition is **fully offline during normal use**. Email notifications, SMTP configuration, Firebase, cloud synchronization, cloud credentials, and their settings screens have been removed. A user's optional email address remains only as local contact information; TraceDesk never sends email.

## Main features

- Secure local authentication with PBKDF2 password hashing and unique salts
- Forced replacement of the default administrator password
- Administrator, Staff, and User roles with service-layer permission checks
- Role-specific offline portal and dashboard
- Add, edit, search, filter, claim, reopen, and delete lost/found records
- Local item photographs with validation, resizing, preview, replacement, and deletion
- Rule-based possible-match scoring
- In-app notification center with read/unread status and duplicate prevention
- Optional Windows/system-tray alerts
- User-account management
- CSV and text-report export
- Manual ZIP backups and automatic background backups
- Local SQLite database with migrations for earlier TraceDesk databases
- Input validation, prepared SQL statements, transactions, exception handling, and background threads

## Requirements

- Windows 10 or Windows 11
- JDK 17 or newer—not only a JRE
- `java` and `javac` available on the Windows `PATH`

Maven is optional. On the first run, `run.bat` uses Maven when available. Otherwise, it uses Windows PowerShell to download the three required JAR files into `lib` and compiles with the JDK directly. Internet access is needed only for that first dependency download when the JAR files are not already cached. Once the JARs are present, all TraceDesk functions work offline.

## Run TraceDesk

Keep these together in one folder:

```text
TraceDesk/
├── run.bat
├── pom.xml
├── README.md
├── lib/
└── src/
```

Then double-click:

```text
run.bat
```

The launcher checks JDK 17+, prepares dependencies, compiles the source, and starts:

```text
com.tracedesk.Main
```

## First login

```text
Username: admin
Password: Admin@123
```

TraceDesk requires the default administrator password to be changed immediately.

## Roles

### Administrator

Full access to records, claims, reopening, deletion, exports, backups, user management, local preferences, and notifications.

### Staff

Can add and edit records, process claims, reopen items, export data, create backups, and use notifications. Staff cannot manage user accounts or administrator-only preferences.

### User

Can report lost/found items, view/search records, edit their own reports, attach photos, view possible matches, and use personal notifications. Users cannot perform administrative actions.

## Generated folders

TraceDesk creates these automatically when required:

```text
data/       SQLite database and managed item photographs
backups/    automatic and manual ZIP backups
exports/    CSV and text reports
target/     compiled classes and build output
```

The main database is:

```text
data/tracedesk.db
```

## Photos

Supported image files are selected through the Java file chooser. TraceDesk verifies that the file is a readable image, limits source size and pixel count, resizes large images, converts managed copies to JPEG, and stores their relative paths in SQLite.

## Notifications

Notifications are stored locally for the intended TraceDesk account. They cover possible matches, claim status, account activity, and system events. Windows/system-tray alerts can be enabled or disabled from **Preferences**. No email, SMS, web service, or cloud connection is used.

## Backups

A backup is a ZIP archive containing:

- `tracedesk.db`
- Managed item photographs, when present

Manual backups are available from the dashboard. The automatic backup interval is configurable in Preferences. Restore only while TraceDesk is closed.

## Source structure

```text
src/main/java/com/tracedesk/
├── Main.java
├── app/
├── controller/
├── db/
├── model/
├── service/
├── util/
└── view/
```

## Java and OOP concepts demonstrated

- Java fundamentals and event-driven programming
- Classes, objects, constructors, methods, collections, records, and enums
- Encapsulation and information hiding
- Abstract class: `Item`
- Inheritance: `LostItem` and `FoundItem`
- Method overriding and runtime polymorphism
- Interface: `Exportable`
- Class relationships and composition
- Swing graphical user interface
- MVC-style separation
- JDBC and SQLite
- Prepared statements and transactions
- File I/O, images, CSV/TXT export, and ZIP backup
- Exception handling and validation
- Threads, daemon workers, timers, and `SwingWorker`
- Password hashing and role-based authorization

## Reset the application

To start with a completely new database:

1. Close TraceDesk.
2. Back up anything important.
3. Delete the `data` folder.
4. Run `run.bat` again.

This permanently removes existing users, records, claims, photos, notifications, and preferences.

## Troubleshooting

### Java or javac was not found

Install a full JDK 17 or newer and verify:

```bat
java -version
javac -version
```

### Maven was not found

That is not fatal. `run.bat` automatically uses its PowerShell/JDK fallback.

### Dependency download failed

Connect to the internet, confirm Windows PowerShell is available, and run `run.bat` again. If a partial or damaged JAR exists, delete the `.jar` and `.part` files inside `lib`, then retry.

### Start-up reports that SQLite JDBC is missing

Run the project through `run.bat` so the launcher can prepare the required libraries and classpath.
