# ReportLY

**A unified, secure citizen reporting mobile application for Android.**

ReportLY lets Malaysian citizens report civil issues (e.g. potholes, infrastructure damage) and sensitive misconduct (e.g. corruption, bribery) through a single mobile app, instead of juggling fragmented government portals. Fields marked "sensitive" (name, IC number, phone) are encrypted by a Firebase Cloud Function before being stored, so identity data is never written to the database in plaintext, and every report can be tracked in real time through a transparent status workflow.

The project aligns with **UN SDG 16 (Peace, Justice and Strong Institutions)** and **SDG 11 (Sustainable Cities and Communities)**.

---

## Key Features

### For Citizens
- **One unified reporting platform** — submit to any participating organization (PDRM, MACC, municipal councils) from one app.
- **Dynamic report forms** — forms are defined by organizations and rendered on-device from JSON templates (text, multiple choice, date/time, location, image upload).
- **Whistleblower protection** — fields marked "sensitive" (name, IC number, phone) are encrypted by a server-side Firebase Cloud Function and stored as ciphertext, keeping identity data out of the database in plaintext.
- **Transparent status tracking** — follow each report through `Pending → Verified → Forwarded → Resolved` with a full update history.
- **Location reporting** — pick incident locations on a map (OpenStreetMap / osmdroid) or via GPS.
- **Notifications** — get notified when a report's status changes.
- **Citizen resources** — educational articles about citizen rights, organized by category.
- **Feedback** — share feedback on the reporting experience.

### For Administrators / Organizations
- **Visual form builder** — create custom report templates with multiple sections and question types; mark questions as sensitive to trigger encryption.
- **Report management** — review, verify, forward, and resolve submitted reports.
- **Analytics dashboard** — report volumes, resolution rates, and trends visualized with MPAndroidChart.
- **Resource management** — publish and manage citizen support articles with images.
- **User management** — manage citizen and admin accounts.
- **Audit log** — a complete, timestamped trail of all administrative actions.

---

## Tech Stack

| Layer | Technology |
|-------|-----------|
| Platform | Android Native (Java 11) |
| UI | XML layouts, Material Design 3, ViewBinding, ConstraintLayout |
| Backend (BaaS) | Google Firebase 33.5.0 |
| Authentication | Firebase Auth + Google Play Services Auth (OAuth 2.0) |
| Database | Cloud Firestore (NoSQL) |
| Media storage | Firebase Cloud Storage |
| Encryption | Firebase Cloud Functions (server-side `encryptText` / `decryptText` callables) |
| Maps | osmdroid (OpenStreetMap) + Play Services Location |
| Charts | MPAndroidChart |
| Image loading | Glide |
| Build | Gradle (Kotlin DSL) |

---

## Architecture

ReportLY uses a client–server architecture with Firebase as the backend.

```
┌──────────────────────────────────────────────────────────┐
│  PRESENTATION   Activities · Fragments · RecyclerAdapters │
├──────────────────────────────────────────────────────────┤
│  DATA           Models · CryptoManager · Repositories     │
├──────────────────────────────────────────────────────────┤
│  FIREBASE       Auth · Firestore · Cloud Storage · Functions │
└──────────────────────────────────────────────────────────┘
```

### Package structure (`app/src/main/java/com/example/reportly/`)
```
admin/          Admin screens — dashboard, form builder, report review, analytics, audit log
citizen/        Citizen screens — dashboard, report filling, tracking, resources, map picker
adapters/       RecyclerView adapters
models/          Data models + CryptoManager (calls encryption Cloud Functions)
repositories/   Data access (repository pattern)
utils/          AuditManager, FuzzySearch, TimeZoneUtil
```

### Security model
1. On submit, `CryptoManager` sends each field flagged as sensitive to the `encryptText` **Firebase Cloud Function** (region `asia-southeast1`) over HTTPS/TLS.
2. The function encrypts the value with a shared secret key held server-side and returns a Base64 ciphertext string.
3. The ciphertext is stored in Firestore under a `<question>_encrypted` key — the plaintext identity value is never written to the database.
4. Authorized admins decrypt on demand via the matching `decryptText` callable function.
5. A direct Firestore breach therefore exposes only ciphertext for protected identity fields, not the underlying values.

> **Note:** Encryption is performed server-side by Cloud Functions, not on-device. The key lives with the backend, so this protects data at rest in Firestore rather than providing end-to-end / zero-knowledge encryption.

This design targets the **Whistleblower Protection Act 2010**, **MACC Act 2009 (Sec. 65)**, and **PDPA 2010** requirements that motivated the project.

---

## Getting Started

### Prerequisites
- Android Studio (Ladybug 2024.2 or newer)
- JDK 11
- An Android device or emulator running **Android 7.0 (API 24)** or higher

### Firebase setup
This app requires a Firebase project. A `google-services.json` is included for the original project; to run against your own backend:

1. Create a project in the [Firebase Console](https://console.firebase.google.com/).
2. Add an Android app with the package name `com.example.reportly`.
3. Enable **Authentication** (Email/Password + Google), **Cloud Firestore**, and **Cloud Storage**.
4. Download your `google-services.json` and place it in the `app/` directory.

### Build & run
```bash
# Clone the repository
git clone <repo-url>
cd citizen-reporting-app-master

# Build a debug APK
./gradlew assembleDebug        # macOS / Linux
gradlew.bat assembleDebug      # Windows

# Or install directly to a connected device
./gradlew installDebug
```
You can also open the project in Android Studio and run it on a device/emulator.

---

## Project Configuration

| Setting | Value |
|---------|-------|
| Application ID | `com.example.reportly` |
| Min SDK | 24 (Android 7.0) |
| Target / Compile SDK | 36 (Android 15) |
| Version | 1.0 |

### Permissions
- `INTERNET`, `ACCESS_NETWORK_STATE` — Firebase connectivity
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` — map / GPS reporting

---

## Data Model (Firestore)

**`report_forms`** — admin-defined templates
```json
{
  "formId": "auto-generated",
  "formTitle": "Road Incident Report",
  "organizationId": "admin_uid_123",
  "organizationName": "PDRM",
  "sections": [
    { "title": "Personal Information",
      "questions": [
        { "type": "TEXT", "title": "Full Name", "sensitive": false },
        { "type": "TEXT", "title": "IC Number", "sensitive": true }
      ] }
  ]
}
```

**`citizen_reports`** — submissions
```json
{
  "reportId": "auto-generated",
  "formId": "form_123",
  "userId": "citizen_uid",
  "organizationId": "admin_uid_123",
  "status": "Pending",
  "answers": {
    "Full Name": "Ahmad bin Ali",
    "IC Number_encrypted": "BASE64_AES_ENCRYPTED_DATA"
  },
  "updateHistory": [
    { "status": "Pending", "timestamp": 1704153600000, "note": "Submitted" }
  ]
}
```

---

## Testing

| Type | Tools |
|------|-------|
| Unit | JUnit 4 |
| UI | Espresso |
| Integration | Firebase Emulator Suite |

```bash
./gradlew test                 # unit tests
./gradlew connectedAndroidTest # instrumented tests (device/emulator required)
```

---

## Context

ReportLY was developed as the **WIA2007 Mobile Application Development** final project. See [`app/Final_Project_Report.md`](app/Final_Project_Report.md) for the full report, including the user study, requirements, and design rationale.

---

## License

Academic project — no formal license specified.
