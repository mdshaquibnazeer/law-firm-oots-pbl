# Notes for Progress Report III

Use these to fill in the report. Everything here describes the code in this folder. Check each point against your own demo before you submit, and replace anything that does not match what your group actually did.

## OOP concepts: where each one is in the code
| Concept | Where |
|---|---|
| Classes and objects | `Client`, `LegalCase`, `Appointment`, `DocumentRecord`, `User` and its subclasses |
| Encapsulation | Private fields in every model class; changes only through `update(...)`/setters that validate (`Validator`) |
| Abstraction | Abstract classes `Entity`, `User`, `Screen`, `BaseService`; interfaces `Searchable`, `Archivable` |
| Inheritance | `Entity` → all records; `User` → `Administrator`, `Lawyer`, `Staff`; `BaseService` → every service; `Screen` → every menu |
| Polymorphism | `User.canArchive()`, `canDeleteRecords()`, `canManageUsers()` overridden per role; `Searchable.matches()`; the main menu runs any `Screen` through `run()` |
| Interfaces | `Searchable` (free-text search), `Archivable` (archive instead of delete), `Io.Action` |
| Association | `LegalCase.clientId`, `Appointment.clientId/caseId/lawyerId`, `DocumentRecord.clientId/caseId` |
| Generics | `Repository<T extends Entity>` |
| Collections / streams | `Map`, `List`, `EnumMap`, `Comparator`, `stream().filter(...)` in services |
| Exception handling | Custom exceptions; `Io.guard()` turns them into plain messages; checked `SchedulingConflictException` forces the caller to decide |
| Enums | `Role`, `CaseStatus`, `AppointmentStatus`, `AppointmentType`, `DocumentCategory`, `ClientType` |
| File I/O and serialization | `DataStore` (object streams), `DocumentService` (`java.nio.file` copy into the vault) |
| Security | Salted PBKDF2 hashing (`PasswordHasher`); permission checks in services, not only in menus |

## Class relationships (for the UML diagram)
```
Entity (abstract)  ◄── User (abstract) ◄── Administrator, Lawyer, Staff
                   ◄── Client            implements Searchable, Archivable
                   ◄── LegalCase         implements Searchable, Archivable
                   ◄── Appointment       implements Searchable
                   ◄── DocumentRecord    implements Searchable
Client 1 ──── * LegalCase
Client 1 ──── * Appointment      LegalCase 0..1 ──── * Appointment
Client 1 ──── * DocumentRecord   LegalCase 0..1 ──── * DocumentRecord
User (lawyer) 1 ──── * LegalCase / Appointment
BaseService (abstract) ◄── AuthService, UserService, ClientService, CaseService, AppointmentService, DocumentService, DashboardService
Screen (abstract) ◄── ClientScreen, CaseScreen, AppointmentScreen, DocumentScreen, UserScreen
```

## Test evidence
Automated: `sh run-tests.sh` ran 28 tests with JDK 21 on the day this was prepared: **28 passed, 0 failed**. Run it yourself and keep a screenshot of your own run.

| Report test | What covers it | Result |
|---|---|---|
| Client CRUD | "Client CRUD", "Search is case-insensitive…", "Archived client…" | Passed in automated run |
| Case–client link | "Case is linked to its client…", "Case needs an existing client…" | Passed in automated run |
| Input validation | "Client validation…", "Duplicate reference number and hearing before filing…", "End before start…" | Passed in automated run |
| Appointment | "Appointment is stored…", "Overlapping appointment…", "Reschedule marks status…" | Passed in automated run |
| Document record | "Document upload stores file privately…", "Disallowed type, empty file and oversized file…" | Passed in automated run |
| Access control | "Staff cannot archive…", "Lawyer can archive but cannot manage users", "Services refuse work when nobody is signed in" | Passed in automated run |
| Error handling | "Unknown IDs raise NotFoundException…", `Io.guard()` in the screens | Passed in automated run (screens: see manual) |

Manual: one scripted run of the console (first-time setup, sign in, add client, add case, dashboard, sign out, wrong password) behaved as expected. The rest of the menus (appointments, documents, users, editing) were not driven by hand. Walk through them yourselves and write what you see before claiming them as tested.

## Still yours to fill in
- Completion percentage, team contributions, and screenshots.
- Database/ER diagram: this version stores objects in one serialized file, so describe it as an in-memory model with file persistence, as the report allows.
