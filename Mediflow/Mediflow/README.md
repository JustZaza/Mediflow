# 🏥 MediFlow: Clinic and Pharmacy Management System

MediFlow is a web-based staff system for a clinic and its pharmacy, built with **Java, Spring Boot and MySQL**. It follows a patient from the front desk to the doctor to the pharmacy, and enforces business rules in code so that records stay consistent: no negative stock, no expired medicine dispensed, no double-booked doctors.

It is an internal system, not a public website: only clinic staff sign in (receptionist, doctor, pharmacist).

> 🚧 **Status:** the core workflow runs end to end in the browser. Server-side role enforcement, automated tests and an admin screen are still to do (see the [Roadmap](#️-roadmap)).

---

## 📸 Screenshots

| Receptionist | Doctor | Pharmacist |
| --- | --- | --- |
| `docs/screenshots/reception.png` | `docs/screenshots/doctor.png` | `docs/screenshots/pharmacy.png` |

---

## 🔄 The workflow

1. 🧑‍💼 **Receptionist** registers patients, books appointments and checks patients in to a priority queue (Emergency, High or Normal).
2. 🧑‍⚕️ **Doctor** sees their own queue, calls the next patient, records symptoms, diagnosis and notes, writes a prescription, and can email a summary to the patient.
3. 💊 **Pharmacist** sees pending prescriptions, dispenses them, and watches stock levels, low-stock alerts and expiry dates.

---

## ✨ Features

- 🔐 **Login with roles:** BCrypt-hashed passwords, session-based sign-in, and a separate dashboard for each role.
- 🧑‍🤝‍🧑 **Patients:** register, search, edit and delete (a patient who already has appointments or records can't be deleted).
- 📅 **Appointments:** book, reschedule, cancel and delete, with double-booking prevention per doctor.
- 🚦 **Priority queue:** built on a `java.util.PriorityQueue`: Emergency before High before Normal, then by check-in order. Each doctor only sees and calls the patients booked with them.
- 🩺 **Consultations and prescriptions:** record findings and prescribe in one screen; patient history is searchable.
- ⚙️ **Transactional dispensing engine:** dispensing is one database transaction using first-expiry-first-out (FEFO) batch selection, so a failed step never leaves stock or records half-updated.
- 🛡️ **Business-rule validation:** rejects dispensing beyond available stock or from an expired batch, and booking a doctor who already has that time slot.
- 📦 **Inventory:** stock per batch with expiry dates, plus low-stock and expiring-soon indicators.
- ✉️ **Email to patient:** doctors can email the consultation notes and prescription (SMTP; needs your own mail credentials, see below). The recipient address is shown for confirmation before sending, and all text is HTML-escaped.
- 🖥️ **Front end:** a single-page HTML/CSS/JavaScript app with a dashboard per role, live search, edit and delete dialogs, light and dark themes, and a mobile layout.

---

## 🛠️ Tech Stack

| Area | Technology |
| --- | --- |
| ☕ Language | Java (developed on JDK 24; Java 17+ required) |
| 🌱 Framework | Spring Boot 3.5 (REST controllers, sessions, mail) |
| 🗄️ Database | MySQL 8, accessed with JDBC and prepared statements |
| 🔑 Security | jBCrypt password hashing |
| 🖥️ Front end | HTML, CSS and vanilla JavaScript (served by Spring from `src/main/resources/static`) |
| 📦 Build tool | Maven |
| 🧪 Testing | JUnit 5 (business-rule tests) |

---

## 🧱 Architecture

```
Browser (index.html)  ──HTTP/JSON──▶  Controller  ──▶  Service  ──▶  DAO  ──JDBC──▶  MySQL
                                      (REST API)      (rules)       (SQL)
```

- **Model:** plain Java classes for patients, appointments, queue entries, prescriptions, inventory and so on.
- **DAO:** all SQL lives here, using `PreparedStatement` so user input is never concatenated into queries.
- **Service:** the business rules (stock, expiry, conflicts, validation) and transactions.
- **Controller:** thin REST endpoints that call the services.

---

## 📏 Business Rules

Enforced in the application and the database:

1. 🚫 Stock can never go negative. A dispense that exceeds available stock is rejected.
2. ⏳ Expired medicine can never be dispensed; the earliest-expiring batch is used first.
3. 🔒 A doctor cannot be double-booked for the same time slot.
4. 🔁 Dispensing updates all affected records in one transaction. If any step fails, everything is rolled back.
5. 🗂️ A patient with appointments or medical records cannot be deleted, and only cancelled appointments can be deleted.

---

## 🚀 Getting Started

### 📋 Prerequisites

- Java 17 or newer
- MySQL 8
- Maven
- IntelliJ IDEA (or any Java IDE)

### ⚙️ Setup

1. **Clone the repository**

   ```bash
   git clone https://github.com/JustZaza/Mediflow.git
   cd Mediflow
   ```

2. **Create the database and load the schema**

   ```bash
   mysql -u root -p -e "CREATE DATABASE mediflow;"
   mysql -u root -p mediflow < database/schema.sql
   ```

3. **Add sample data** (optional, for trying it out): `seed.sql`, then `test-patients.sql` and `test-medicines-inventory.sql` if you have them in the repo. These contain fictional data only.

4. **Create staff accounts.** Passwords must be stored as BCrypt hashes: generate one with the `HashDemo` class in `com.mediflow.demo` and insert users with the roles `RECEPTIONIST`, `DOCTOR` and `PHARMACIST` (doctors also need a row in `doctors`). Never commit real passwords.

5. **Configure credentials with environment variables** (do **not** put passwords in `application.properties`):

   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/mediflow
   spring.datasource.username=${DB_USER}
   spring.datasource.password=${DB_PASS}

   # only needed for the email feature
   spring.mail.host=smtp.gmail.com
   spring.mail.port=587
   spring.mail.username=${MAIL_USER}
   spring.mail.password=${MAIL_PASS}
   mediflow.mail.from=${MAIL_USER}
   ```

   In IntelliJ: **Run > Edit Configurations > Environment variables**, for example `DB_USER=root;DB_PASS=...;MAIL_USER=...;MAIL_PASS=...`.
   For testing email without sending real messages, use a free [Mailtrap](https://mailtrap.io) inbox. For Gmail you need an App password (not your normal password).

6. **Run it.** Run `MediFlowApplication` from your IDE, then open **http://localhost:8080/** and sign in.

---

## 🌐 REST API

All endpoints are under `/api` and use JSON. Errors return `{"error": "message"}` with status 400, 401, 403 or 409.

| Area | Method | Endpoint | Description |
| --- | --- | --- | --- |
| Auth | POST | `/api/auth/login`, `/api/auth/logout` | Sign in and out (session cookie) |
| Patients | GET, POST | `/api/patients` | List and register (server generates the patient code) |
| Patients | PUT, DELETE | `/api/patients/{id}` | Edit and delete |
| Doctors | GET | `/api/doctors` | List doctors |
| Appointments | GET, POST | `/api/appointments?date=` | List a day's appointments and book |
| Appointments | PUT, DELETE | `/api/appointments/{id}` | Reschedule and delete |
| Appointments | POST | `/api/appointments/{id}/cancel` | Cancel |
| Queue | GET | `/api/queue` | Today's queue |
| Queue | POST | `/api/queue/check-in`, `/api/queue/next` | Check a patient in; call the signed-in doctor's next patient |
| Clinical | POST | `/api/consultations` | Save a consultation and prescription |
| Clinical | GET | `/api/medical-records`, `/api/prescriptions` | History and prescriptions |
| Clinical | POST | `/api/medical-records/{id}/email` | Email the summary to the patient |
| Pharmacy | POST | `/api/prescriptions/{id}/dispense` | Dispense (transactional) |
| Pharmacy | GET | `/api/dispensing`, `/api/inventory`, `/api/medicines` | Dispensing log, stock batches, medicines |

---

## 🧪 Testing

- ✅ **JUnit tests** (`src/test/java/.../PharmacyServiceTest`) cover duplicate patients, double-booked appointments, and dispensing rules (reject over-stock dispense, valid dispense reduces stock and marks the prescription dispensed).
- 📝 A structured test plan covers the main workflows and the business rules above.
- 🔜 More tests are planned for the queue ordering, validation and the REST layer.

Run the tests with `mvn test`.

---

## 📖 Documentation

The `docs/` folder holds the design and API notes:

- 📝 Functional requirements and system design
- 🗂️ Database schema (`database/schema.sql`)
- 🔌 API contract and backend guides

---

## 📁 Project Structure

```
MediFlow/
├── database/
│   ├── schema.sql
│   ├── seed.sql
│   └── queries.sql
├── docs/
├── src/
│   ├── main/
│   │   ├── java/com/mediflow/
│   │   │   ├── controller/    REST endpoints
│   │   │   ├── service/       business rules and transactions
│   │   │   ├── dao/           SQL access
│   │   │   ├── model/         data classes
│   │   │   ├── exception/     custom exceptions and the API error handler
│   │   │   ├── database/      connection handling
│   │   │   ├── util/          password hashing, validation
│   │   │   └── MediFlowApplication.java
│   │   └── resources/
│   │       ├── static/index.html    the web front end
│   │       └── application.properties
│   └── test/java/com/mediflow/PharmacyServiceTest.java
├── pom.xml
└── README.md
```

---

## 🗺️ Roadmap

- [x] Core modules and transactional dispensing engine
- [x] Business-rule validation
- [x] Spring Boot REST API with session login
- [x] Web front end with role-based dashboards, search, edit and delete
- [x] Per-doctor queues
- [x] Email consultation summaries to patients
- [ ] Server-side role enforcement (Spring Security with CSRF protection)
- [ ] Run each consultation as one `@Transactional` unit
- [ ] More automated tests (queue, validation, REST layer)
- [ ] Admin screen (user management) and reports (low stock, expiring batches, daily patients)
- [ ] Patient contact consent before sending email
- [ ] Dockerfile

---

## 🔒 Security notes

- Passwords are stored as BCrypt hashes and database/mail credentials come from environment variables, not from the repository.
- Role checks are currently strongest on dispensing, consultations and the doctor queue; full server-side enforcement on every endpoint is on the roadmap.
- This is a learning and portfolio project using **fictional test data only**. Do not use it with real patient information as it stands.

---

## 👩‍💻 Author

**Azande Chamu**

- 🔗 LinkedIn: [linkedin.com/in/azandechamu](https://linkedin.com/in/azandechamu)
- 💻 GitHub: [github.com/JustZaza](https://github.com/JustZaza)