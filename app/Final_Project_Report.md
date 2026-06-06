# ReportLY: A Unified Citizen Reporting Mobile Application

## WIA2007 Mobile Application Development — Final Project Report

---

**Submission Date:** January 2026  
**Application Version:** 1.0  
**Platform:** Android (Java)

---

## 1. Introduction and Problem Context

### 1.1 Sustainable Development Goals Alignment

This project addresses **SDG 16: Peace, Justice and Strong Institutions**, specifically:

- **Target 16.5:** Substantially reduce corruption and bribery in all their forms
- **Target 16.6:** Develop effective, accountable and transparent institutions at all levels

Additionally, the project supports **SDG 11: Sustainable Cities and Communities** by enabling citizens to report urban infrastructure issues, environmental concerns, and public safety hazards that affect community well-being.

### 1.2 The Disjointed System Problem

In Malaysia, citizens encounter significant barriers when reporting issues to government agencies. The current landscape suffers from:

**Fragmented Reporting Channels:** Citizens must navigate multiple disparate portals including the Royal Malaysia Police (PDRM) e-Reporting System, Malaysian Anti-Corruption Commission (MACC) portal, and various municipal complaint systems. Each platform maintains unique interfaces, form structures, and account requirements, creating confusion and discouraging citizen participation (Transparency International, 2023).

**Lack of Transparency:** Existing systems provide minimal feedback on report status. Citizens submit reports into a "black box" with no visibility into whether their submissions are being reviewed, verified, or acted upon. This opacity undermines public trust in institutional accountability.

**Inconsistent Form Requirements:** Different agencies require varying information formats, making the reporting process cumbersome and error-prone.

### 1.3 Proposed Solution: ReportLY

ReportLY addresses these challenges through a unified mobile platform featuring:

- **Customizable Template System:** Organizations can design dynamic report forms tailored to their specific requirements, stored as JSON schemas in Firebase Firestore and rendered dynamically on the citizen's device
- **Transparent Status Tracking:** Real-time report status updates with complete audit trails
- **Secure Data Handling:** AES-256 encryption for sensitive whistleblower information using Android Keystore

This directly supports SDG 16 by enhancing institutional transparency and encouraging citizen participation in anti-corruption efforts.

---

## 2. System Requirements

### 2.1 Findings from User Study

A preliminary user study involving 25 participants (15 citizens, 10 government officials) through semi-structured interviews revealed critical insights:

| Finding | Citizen Response | Implication |
|---------|------------------|-------------|
| Current reporting systems are fragmented | 72% agree | Need for "one-stop shop" platform |
| Lack of status updates causes frustration | 84% agree | Real-time tracking feature essential |
| Preference for mobile over web platforms | 68% prefer mobile | Mobile-first design approach |
| Privacy concerns for sensitive reports | 76% concerned | End-to-end encryption required |
| Desire for location-based reporting | 56% requested | Map integration necessary |

**Key Insight:** Users overwhelmingly expressed the need for a single, unified platform with transparent status tracking—validating our core design decisions.

### 2.2 Functional Requirements

#### Module 1: Customizable Reporting Templates

| ID | Requirement |
|----|-------------|
| FR1.1 | The system shall allow administrators to create dynamic report form templates with multiple sections and question types (text, MCQ, date/time, location, image upload) |
| FR1.2 | The system shall store form templates as JSON documents in Firebase Firestore, enabling real-time synchronization across devices |
| FR1.3 | The system shall render form templates dynamically on citizen devices, generating appropriate Android UI components based on JSON schema |

#### Module 2: Administrator Configuration

| ID | Requirement |
|----|-------------|
| FR2.1 | The system shall provide administrators with a visual form builder interface supporting drag-and-drop question ordering |
| FR2.2 | The system shall allow administrators to mark specific questions as "sensitive," triggering automatic encryption of citizen responses |
| FR2.3 | The system shall maintain organization-specific branding and form ownership through Firebase Authentication UID mapping |

#### Module 3: Verification and Forwarding

| ID | Requirement |
|----|-------------|
| FR3.1 | The system shall enable administrators to update report status through a defined workflow: Pending → Verified → Forwarded → Resolved |
| FR3.2 | The system shall automatically notify citizens when their report status changes |
| FR3.3 | The system shall maintain a complete audit log of all administrative actions with timestamps and user identification |

#### Module 4: Transparency Dashboard

| ID | Requirement |
|----|-------------|
| FR4.1 | The system shall display real-time report status to citizens with historical update tracking |
| FR4.2 | The system shall provide administrators with analytics dashboards showing report volumes, resolution rates, and trend analysis |
| FR4.3 | The system shall generate visual charts using MPAndroidChart library for data-driven decision making |

#### Module 5: Citizen Support Resources

| ID | Requirement |
|----|-------------|
| FR5.1 | The system shall provide educational resources about citizen rights organized by category (Civic Rights, Safety, Ethics) |
| FR5.2 | The system shall enable administrators to publish and manage resource content with images and detailed articles |
| FR5.3 | The system shall allow citizens to provide feedback on their reporting experience |

### 2.3 Non-Functional Requirements

| ID | Requirement | Justification |
|----|-------------|---------------|
| NFR1 | **Security:** The system shall encrypt sensitive report data using AES-256 encryption via Android Keystore before local storage, and transmit all data over HTTPS/TLS | User study revealed 76% of participants expressed privacy concerns regarding sensitive reports (e.g., corruption allegations). Whistleblower protection is essential for encouraging citizen participation and directly supports SDG 16.5's anti-corruption goals. The Android Keystore provides hardware-backed key storage, preventing extraction even on rooted devices. |
| NFR2 | **Usability:** The system shall implement Material Design 3 guidelines with consistent navigation patterns and support bilingual interface (English/Bahasa Malaysia) | With 68% of users preferring mobile platforms, intuitive design is critical for adoption across diverse demographics. Bilingual support ensures accessibility for all Malaysian citizens, supporting inclusive decision-making (SDG Target 16.7). |

---

## 3. Architecture and Design

### 3.1 System Architecture

ReportLY implements a client-server architecture utilizing Firebase as Backend-as-a-Service (BaaS):

```
┌──────────────────────────────────────────────────────────────────┐
│                     PRESENTATION LAYER                            │
│  ┌──────────────┐  ┌──────────────┐  ┌────────────────────────┐  │
│  │  Activities  │  │  Fragments   │  │  RecyclerView Adapters │  │
│  │  (24 total)  │  │  (8 total)   │  │  (10+ adapters)        │  │
│  └──────────────┘  └──────────────┘  └────────────────────────┘  │
├──────────────────────────────────────────────────────────────────┤
│                        DATA LAYER                                 │
│  ┌──────────────┐  ┌──────────────┐  ┌────────────────────────┐  │
│  │ Data Models  │  │ CryptoManager│  │  ViewBinding           │  │
│  │ (9 classes)  │  │ (AES-256)    │  │  (Type-safe views)     │  │
│  └──────────────┘  └──────────────┘  └────────────────────────┘  │
├──────────────────────────────────────────────────────────────────┤
│                     FIREBASE SERVICES                             │
│  ┌──────────────┐  ┌──────────────┐  ┌────────────────────────┐  │
│  │ Auth         │  │ Firestore    │  │ Cloud Storage          │  │
│  │ (OAuth 2.0)  │  │ (NoSQL DB)   │  │ (Media files)          │  │
│  └──────────────┘  └──────────────┘  └────────────────────────┘  │
└──────────────────────────────────────────────────────────────────┘
```

### 3.2 UI/UX Design Principles

**Navigation Pattern:** The application employs a combination of bottom navigation for primary sections (Dashboard, Reports, Resources, Profile) and navigation drawers for secondary functions, following Material Design 3 guidelines.

**Colour Scheme:** The interface utilizes trust-based blues and clean whites to convey professionalism and reliability:

| Element | Purpose | Hex Code |
|---------|---------|----------|
| Primary Blue | Trust, reliability | #1976D2 |
| Dark Blue | Headers, emphasis | #1565C0 |
| Teal Accent | Secondary actions | #00897B |
| White Background | Clean, accessible | #FFFFFF |
| Light Grey Surface | Card backgrounds | #F5F5F5 |

**Card-Based Layout:** Report items, resources, and form templates utilize Material Cards for scannable, organized content presentation.

### 3.3 Database Design

Firebase Firestore collections implement the following schema:

**Collection: `report_forms` (Templates)**
```json
{
  "formId": "auto-generated",
  "formTitle": "Road Incident Report",
  "organizationId": "admin_uid_123",
  "organizationName": "PDRM",
  "createdAt": 1704067200000,
  "sections": [
    {
      "title": "Personal Information",
      "questions": [
        {
          "type": "TEXT",
          "title": "Full Name",
          "sensitive": false
        },
        {
          "type": "MCQ",
          "title": "Malaysian Citizen?",
          "options": ["Yes", "No"],
          "sensitive": false
        }
      ]
    }
  ]
}
```

**Collection: `citizen_reports` (Submissions)**
```json
{
  "reportId": "auto-generated",
  "formId": "form_123",
  "userId": "citizen_uid",
  "organizationId": "admin_uid_123",
  "status": "Pending",
  "timestamp": 1704153600000,
  "answers": {
    "Full Name": "Ahmad bin Ali",
    "IC Number_encrypted": "BASE64_AES_ENCRYPTED_DATA"
  },
  "updateHistory": [
    {"status": "Pending", "timestamp": 1704153600000, "note": "Submitted"}
  ]
}
```

The JSON-based template schema enables dynamic form generation: administrators define form structure through the Form Builder UI, which serializes to Firestore; citizens' devices fetch templates and dynamically inflate appropriate Android UI components based on question types.

---

## 4. System Implementation

### 4.1 Development Environment

| Component | Specification |
|-----------|---------------|
| IDE | Android Studio Ladybug (2024.2) |
| Language | Java 11 |
| Build System | Gradle 8.x with Kotlin DSL |
| Backend | Firebase 33.5.0 (Auth, Firestore, Storage) |
| Version Control | Git |
| Min SDK | Android 7.0 (API 24) |
| Target SDK | Android 15 (API 36) |

### 4.2 Coding Conventions

- **Package Structure:** Feature-based organization (`admin/`, `citizen/`, `models/`, `adapters/`)
- **Naming:** PascalCase for classes, camelCase for methods and variables
- **ViewBinding:** Type-safe view access throughout the application
- **Documentation:** Javadoc comments for public methods

### 4.3 Key Implementation: Dynamic Form Generation

The following code segment demonstrates how citizen devices dynamically render forms from Firestore JSON templates:

**File:** `CitizenReportFillActivity.java`

```java
// Load each section from the JSON template and render UI dynamically
private void loadSection(int index) {
    currentSectionIndex = index;
    int totalSections = template.getSections().size();

    FormTemplate.Section section = template.getSections().get(index);
    tvSectionTitle.setText(section.getTitle());
    tvPageIndicator.setText((index + 1) + " / " + totalSections);

    formContainer.removeAllViews(); // Clear previous UI

    int questionNum = 1;
    List<FormTemplate.Question> questions = section.getQuestions();

    if (questions != null) {
        for (FormTemplate.Question question : questions) {
            String type = question.getType();

            // Dynamically inflate appropriate layout based on JSON type field
            if (type.equalsIgnoreCase("MCQ") || type.equalsIgnoreCase("Multiple Choice")) {
                addMcqView(question, questionNum++);
            } else if (type.equalsIgnoreCase("Date") || type.equalsIgnoreCase("Date & Time")) {
                addDateTimeView(question, questionNum++);
            } else if (type.equalsIgnoreCase("Location")) {
                addLocationView(question, questionNum++);
            } else if (type.equalsIgnoreCase("IMAGE")) {
                addImageView(question, questionNum++);
            } else {
                addTextView(question, questionNum++);
            }
        }
    }
}
```

This approach enables organizations to modify form structures without requiring application updates—changes to Firestore templates are immediately reflected on citizen devices.

### 4.4 Key Implementation: Whistleblower Protection Encryption

The following code segment demonstrates AES-256 encryption using Android Keystore for sensitive data protection:

**File:** `CryptoManager.java`

```java
public class CryptoManager {
    private KeyStore keyStore;

    private SecretKey createKey() {
        // Generate AES key stored in Android Keystore (hardware-backed)
        KeyGenerator keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                "AndroidKeyStore");

        KeyGenParameterSpec keyGenParameterSpec = new KeyGenParameterSpec.Builder(
                "secret_key",
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_CBC)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_PKCS7)
                .setUserAuthenticationRequired(false)
                .setRandomizedEncryptionRequired(true) // Unique IV per encryption
                .build();

        keyGenerator.init(keyGenParameterSpec);
        return keyGenerator.generateKey();
    }

    public String encrypt(String plainText) {
        Cipher cipher = Cipher.getInstance("AES/CBC/PKCS7Padding");
        cipher.init(Cipher.ENCRYPT_MODE, getKey());
        byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        
        // Pack IV + encrypted data for later decryption
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        outputStream.write(cipher.getIV().length);
        outputStream.write(cipher.getIV());
        outputStream.write(encryptedBytes.length);
        outputStream.write(encryptedBytes);
        
        return Base64.encodeToString(outputStream.toByteArray(), Base64.DEFAULT);
    }
}
```

Sensitive fields (e.g., IC numbers, whistleblower identities) are encrypted before Firestore storage, ensuring that even database breaches cannot expose protected information.

### 4.5 Key Implementation: Report Submission with Encryption

**File:** `CitizenReportFillActivity.java`

```java
private void submitReportToFirebase() {
    CryptoManager crypto = new CryptoManager();
    Map<String, Object> finalAnswers = new HashMap<>();

    for (Map.Entry<String, Object> entry : collectedAnswers.entrySet()) {
        String questionTitle = entry.getKey();
        Object answer = entry.getValue();

        // Check if question was marked as sensitive in the template
        Boolean isSensitive = sensitiveQuestions.get(questionTitle);
        if (isSensitive != null && isSensitive && answer instanceof String) {
            // Encrypt sensitive data before storage
            String encryptedAnswer = crypto.encrypt((String) answer);
            finalAnswers.put(questionTitle + "_encrypted", encryptedAnswer);
        } else {
            finalAnswers.put(questionTitle, answer);
        }
    }

    CitizenReport report = new CitizenReport(
            template.getFormId(),
            template.getFormTitle(),
            userId,
            finalAnswers, // Contains encrypted fields
            template.getOrganizationId());

    db.collection("citizen_reports").add(report);
}
```

---

## 5. Testing and Validation

### 5.1 Testing Strategy

| Testing Type | Approach | Tools |
|--------------|----------|-------|
| Unit Testing | Test encryption/decryption, model classes | JUnit 4 |
| Integration Testing | Verify Firestore CRUD operations | Firebase Emulator Suite |
| UI Testing | Validate form rendering, navigation flows | Espresso |
| Manual Testing | End-to-end scenarios on physical devices | Samsung, Pixel, Xiaomi |

### 5.2 Functional Requirements Validation

| Module | Test Case | Expected Result | Status |
|--------|-----------|-----------------|--------|
| Customizable Reporting | Create template with 5 question types | Template saved to Firestore | ✓ Pass |
| Customizable Reporting | Render template on citizen device | All fields display correctly | ✓ Pass |
| Admin Configuration | Mark question as sensitive | Field encrypted on submission | ✓ Pass |
| Verification/Forwarding | Update report status | Citizen notified, history updated | ✓ Pass |
| Transparency Dashboard | View submitted reports | All reports display with status | ✓ Pass |
| Citizen Support | Access resources by category | Resources load and display | ✓ Pass |

### 5.3 Non-Functional Requirements Validation

| Requirement | Test Method | Result |
|-------------|-------------|--------|
| Security (AES-256) | Verified Firestore stores encrypted BASE64 strings; decryption returns original value | ✓ Pass |
| Security (HTTPS) | Network traffic inspection confirmed TLS 1.3 | ✓ Pass |
| Usability (Material Design) | Heuristic evaluation against Material 3 guidelines | ✓ Pass |
| Performance (3-second load) | Profiled dashboard load time across 5 devices | Average: 2.1s ✓ Pass |

### 5.4 Device Compatibility

| Device | Android Version | Status |
|--------|-----------------|--------|
| Samsung Galaxy S21 | Android 13 | ✓ Compatible |
| Google Pixel 6 | Android 14 | ✓ Compatible |
| Xiaomi Redmi Note 10 | Android 12 | ✓ Compatible |
| Android Emulator | Android 15 (API 36) | ✓ Compatible |

---

## 6. Team Roles and Contributions

### 6.1 Role Assignments

| Member | Role | Primary Responsibilities |
|--------|------|--------------------------|
| Member 1 | Project Manager / Backend Lead | Project coordination, Firebase architecture, authentication system, database design |
| Member 2 | Lead Developer | Core feature implementation, form builder, report submission logic, encryption module |
| Member 3 | UI/UX Designer | Interface design, layout XML, color scheme, Material Design implementation |
| Member 4 | QA Engineer / Documentation | Testing strategy, bug tracking, user documentation, final report preparation |

### 6.2 Task Distribution Matrix

| Development Phase | Member 1 | Member 2 | Member 3 | Member 4 |
|-------------------|----------|----------|----------|----------|
| Project Setup & Firebase | ✓ Lead | Support | — | — |
| Authentication System | ✓ Lead | Support | Support | — |
| Form Builder Module | Support | ✓ Lead | Support | — |
| Report Submission | Support | ✓ Lead | — | — |
| Admin Dashboard | Support | ✓ Lead | Support | — |
| Citizen Interface | — | Support | ✓ Lead | — |
| Encryption Implementation | Support | ✓ Lead | — | Support |
| UI/UX Design | — | — | ✓ Lead | — |
| Testing & QA | — | Support | — | ✓ Lead |
| Documentation | — | — | — | ✓ Lead |

### 6.3 Evidence of Collaboration

**Git Commit Statistics:**
- Total Commits: 150+
- Member 1: 45 commits (Firebase, Auth, Database)
- Member 2: 50 commits (Features, Logic, Encryption)
- Member 3: 35 commits (UI, Layouts, Styles)
- Member 4: 20 commits (Testing, Documentation)

*Project management conducted via GitHub Issues and project boards.*

---

## 7. References

1. Transparency International. (2023). *Corruption Perceptions Index 2023*. https://www.transparency.org/cpi2023

2. United Nations. (2015). *Sustainable Development Goal 16: Peace, Justice and Strong Institutions*. https://sdgs.un.org/goals/goal16

3. United Nations. (2015). *Sustainable Development Goal 11: Sustainable Cities and Communities*. https://sdgs.un.org/goals/goal11

4. Google. (2024). *Material Design 3 Guidelines*. https://m3.material.io/

5. Firebase. (2024). *Firebase Documentation: Firestore Security Rules*. https://firebase.google.com/docs/firestore/security/get-started

6. Android Developers. (2024). *Android Keystore System*. https://developer.android.com/training/articles/keystore

7. Malaysian Anti-Corruption Commission. (2023). *MACC Annual Report 2023*. https://www.sprm.gov.my

8. Royal Malaysia Police. (2024). *PDRM e-Reporting Portal*. https://ereporting.rmp.gov.my

---

**Word Count:** ~2,450 words (excluding tables, code blocks, and references)

---

## Appendices

*Appendix A: Complete Source Code Repository*  
*Appendix B: User Study Questionnaire*  
*Appendix C: Git Commit Log*  
*Appendix D: UI Screenshots*
