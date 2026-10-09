# Veritas | Evidentiary Decision Support Platform

Veritas is a specialized evidentiary analysis and contradiction detection platform designed to assist criminal and corporate investigators in cross-evaluating multiple witness testimonies, identifying factual discrepancies, reconstructing chronological timelines, profiling longitudinal witness consistency, and generating court-admissible PDF investigative dossiers.

---

## System Architecture

The platform is architected as three coordinated services:

```mermaid
graph TD
    A[React 18 Frontend - Port 5173] -->|REST / JWT| B[Spring Boot Backend - Port 8080]
    B -->|Proxied Inference & OCR| C[FastAPI AI Service - Port 8000]
    B -->|Persistent H2 / MySQL| D[(Veritas Database)]
    C -->|Transformer NLI| E[mDeBERTa-v3-base-xnli]
    C -->|Speech-to-Text| F[faster-whisper]
    C -->|Translation Engine| G[Universal Neural / MarianMT]
```

### 1. AI Intelligence Service (`ai-service/`, Port 8000)
- **Framework**: Python 3.12, FastAPI, Uvicorn, PyTorch, Hugging Face Transformers.
- **Contradiction NLI Engine**: Multilingual Cross-Encoder (`MoritzLaurer/mDeBERTa-v3-base-xnli-multilingual-nli-2mil7`) evaluating premise/hypothesis pairs.
- **Audio Transcription Engine**: `faster-whisper` (`base` / `small` models with CTranslate2 runtime).
- **Document Text Extraction**: Multi-format extractor supporting `.pdf` (`pdfplumber`), `.docx` (`python-docx`), and `.txt`.
- **Multilingual Translation Engine**: Dual-tier Tamil-to-English neural translation.

### 2. Core Backend Service (`backend/`, Port 8080)
- **Framework**: Java 21, Spring Boot 3.3.4, Spring Security 6 (JWT stateless authentication).
- **Database**: Persistent H2 database in MySQL compatibility mode (`./data/veritas_db`), with optional drop-in MySQL profile.
- **Contradiction Rule & Arbitration Engine**:
  - Deterministic claim extraction (subject, action/state, time normalization, location categorization, negation tracking).
  - Time inheritance (bidirectional temporal flow across multi-sentence utterances).
  - Cross-speaker and self-testimony candidate pairing.
  - Hierarchical spatial reasoning (sub-locations corroborating larger spaces rather than false positives).
  - Hybrid confidence scoring blending rule certainty with transformer NLI entailment/contradiction probabilities.
- **Timeline Reconstruction**: Chronological ordering of events with conflict flags (`[CONFLICT]`) and unspecified time warnings.
- **Witness Consistency Engine**: Multi-interview factual drift tracking computing a dynamic 0–100% consistency score with detected Changed Details, Newly Introduced Facts, and Omitted Observations.
- **PDF Dossier Generator**: OpenPDF with Windows Unicode font embedding (`Nirmala.ttf` Indic support) producing court-ready dossiers with complete sign-off blocks.
- **Audit Ledger**: Comprehensive audit logging tracking user provisioning, logins, password changes, statement additions, analysis runs, and report downloads.

### 3. Frontend Web Application (`frontend/`, Port 5173)
- **Framework**: React 18, Vite 5, TailwindCSS, Lucide React icons.
- **Dashboards**:
  - **Administration Portal**: Investigator provisioning, temporary password issuance, status toggling, and tamper-evident audit logs.
  - **Investigator Workspace**: Case lifecycle management, multi-modal testimony intake (typing, file upload, audio upload, voice dictation), contradiction matrix, chronological timeline, consistency profiles, and PDF dossier archive.
  - **Modules Matrix (`/modules`)**: Live operational capabilities and roadmap specifications for deferred modules.

---

## Translation Architecture: Honest Technical Disclosure

The Tamil-to-English translation pipeline in `ai-service/main.py` (lines 158–200) is structured as a dual-tier system:

1. **Primary Engine**: Online Universal Neural Translation via `MyMemoryTranslator` (`deep_translator`, `ta-IN` to `en-GB`, reported confidence: 0.94). This handles open-vocabulary colloquial and formal Tamil expressions accurately.
2. **Local Fallback Engine**: Local `Helsinki-NLP/opus-mt-dra-en` (MarianMT Seq2Seq PyTorch model, offline generation, reported confidence: 0.88). Activates automatically if internet connectivity is unavailable.
3. **Failure Policy**: If both engines fail, the service returns `success=False` with `errorMessage="Translation unavailable"`. The platform **never** returns fake confidence scores or echoes untranslated Tamil text as English. Both original Tamil text and English neural translations are preserved side-by-side in testimonies and PDF reports.

---

## Modules Matrix & Operational Scope

| Module | Status | Screen / Endpoint |
|---|---|---|
| **Contradiction Detection** | Operational | `/investigator?tab=contradictions` |
| **Multilingual Translation** | Operational | `/investigator?tab=statements` (Tamil to English) |
| **Timeline Builder** | Operational | `/investigator?tab=timeline` (Conflict flags & warnings) |
| **Consistency Analysis** | Operational | `/investigator?tab=consistency` (0-100% score, 3 difference lists) |
| **Voice & File Input** | Operational | `/investigator?tab=statements` (Whisper, Web Speech, PDF/DOCX) |
| **PDF Dossiers** | Operational | `/investigator?tab=reports` (`POST /api/cases/{id}/reports/download-pdf`) |
| **User Management** | Operational | `/admin?tab=users` (Admin provisioning, forced rotation) |
| **Audit Ledger** | Operational | `/admin?tab=logs` (All security and case events) |
| *Evidence Cross-Referencing* | *Coming Soon* | Deliberately deferred (Physical exhibit/badge log linking) |
| *Cross-Examination Suggestions* | *Coming Soon* | Deliberately deferred (Algorithmic question generation) |
| *Stress & Tone Indicators* | *Coming Soon* | Deliberately deferred (Acoustic paralinguistic scoring) |
| *Additional Languages* | *Coming Soon* | Deliberately deferred (Hindi, Telugu, Malayalam, Bengali) |
| *Advanced Analytics* | *Coming Soon* | Deliberately deferred (Cross-case syndicate analytics) |

---

## Installation & Setup Instructions

### Prerequisites
- **Operating System**: Windows 10/11, Linux, or macOS
- **Java**: JDK 21 (Eclipse Temurin or OpenJDK 21)
- **Node.js**: v18.x or v20.x
- **Python**: 3.12 (with PyTorch and Hugging Face packages)

### Step 1: Configure Environment Variables
Copy `.env.example` to `.env` or set the environment variables:
```bash
# Core ports
SERVER_PORT=8080
FRONTEND_PORT=5173
AI_SERVICE_PORT=8000

# Default Database (H2 file stored in ./data/veritas_db)
DB_URL=jdbc:h2:file:./data/veritas_db;MODE=MySQL;DATABASE_TO_UPPER=FALSE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;AUTO_SERVER=TRUE
DB_USERNAME=sa
DB_PASSWORD=

# Bootstrap Administrator
BOOTSTRAP_ADMIN_NAME=Lead Administrator
BOOTSTRAP_ADMIN_EMAIL=admin@gmail.com
BOOTSTRAP_ADMIN_PASSWORD=Admin@Veritas2026

# SMTP Configuration (Optional - for Gmail password reset)
SMTP_HOST=smtp.gmail.com
SMTP_PORT=587
SMTP_USERNAME=your-organization@gmail.com
SMTP_APP_PASSWORD=your-16-character-app-password
```

> **Note on SMTP**: If `SMTP_USERNAME` and `SMTP_APP_PASSWORD` are not provided, Veritas continues running safely. Forgot Password requests return `smtpConfigured: false` alongside the secure password reset link directly in the response for local development.

### Step 2: Start the AI Service
```bash
cd ai-service
py -3.12 -m venv .venv
.venv\Scripts\activate
pip install -r requirements.txt
py -3.12 -m uvicorn main:app --host 127.0.0.1 --port 8000
```
Verify health: `curl http://127.0.0.1:8000/health`

### Step 3: Start the Backend Service
```bash
cd backend
.\mvnw.cmd spring-boot:run
```
Backend will start on `http://localhost:8080`. The bootstrap administrator account is automatically initialized.

### Step 4: Start the Frontend Service
```bash
cd frontend
npm install
npm run dev -- --host
```
Frontend will be accessible at `http://localhost:5173`.

---

## Authentication & Default Credentials

| Role | Email | Password | Behavior |
|---|---|---|---|
| **System Administrator** | `admin@gmail.com` | `Admin@Veritas2026` | Full administrative control, user provisioning, audit ledger. |
| **New Investigator** | Provisioned by Admin | One-time temporary password | Prompted to set permanent password on first login. |

---

## Running Automated Verification Test

To verify the full end-to-end flow, contradiction detection, timeline ordering, consistency scoring, and court-ready PDF generation:
```bash
py -3.12 scratch/verify_all.py
```
This runs the complete "Unauthorized Server Room Access" test case with all 6 statements and confirms outputs against live database entities.
