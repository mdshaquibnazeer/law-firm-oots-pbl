# Brief — Multi-Firm Client & Practice Management System for Lawyers (Java)

An enterprise multi-firm Java application for managing law firms, lawyers, clients, legal cases, appointments, and documents, with role-based access control, rich glassmorphic web interface, and persistent disk storage.

Course: Object Oriented Techniques using Java (CCSE0355), NIET Greater Noida.

---

## Quick Start & Local Run

### Windows (PowerShell)
```powershell
.\build.bat          # Compiles pure JDK sources into ./out
.\run-tests.bat      # Runs all 28 automated self-tests (all pass)
.\run-web.bat        # Starts local web UI at http://localhost:8080
.\run.bat            # Starts the CLI console version
```

### Windows (Command Prompt - CMD)
```cmd
build.bat            # Compiles pure JDK sources into ./out
run-tests.bat        # Runs all 28 automated self-tests (all pass)
run-web.bat          # Starts local web UI at http://localhost:8080
run.bat              # Starts the CLI console version
```

### Linux / macOS / Git Bash
```bash
sh build.sh        # Compiles into ./out
sh run-tests.sh    # Runs all 28 automated self-tests
sh run-web.sh      # Starts local web UI at http://localhost:8080
sh run.sh          # Starts the CLI console version
```

Web application URL: 👉 **http://localhost:8080**

---

## Credentials Reference

### 🔴 Super Administrator (Full System Control)
- **Email:** `nazeershaquib844@gmail.com`
- **Password:** `ABcd@1234`
- **Capabilities:** Full control to create, modify, delete, and view all 15 law firms, all users, global analytics (cases per firm/admin, lawyers per firm, new registrations), and cross-firm approvals.

### 🏢 15 Pre-Seeded Law Firms & Admin Accounts
Default password for all firm admins: **`Admin@1234`**

| # | Law Firm Name | City / Location | Practice Area | Firm Admin Name | Login Email |
|---|---|---|---|---|---|
| 1 | **Sharma & Associates** | Connaught Place, New Delhi | Corporate Law | Rajesh Sharma | `rajesh@sharmalaw.in` |
| 2 | **Patel Legal Solutions** | SG Highway, Ahmedabad | Civil Litigation | Priya Patel | `priya@patellegal.in` |
| 3 | **Gupta & Partners** | Park Street, Kolkata | Criminal Defense | Arun Gupta | `arun@guptapartners.in` |
| 4 | **Reddy Law Chambers** | Banjara Hills, Hyderabad | Family Law | Lakshmi Reddy | `lakshmi@reddylaw.in` |
| 5 | **Khan & Khan Advocates** | Hazratganj, Lucknow | Property Law | Imran Khan | `imran@khankhan.in` |
| 6 | **Desai Legal Associates** | Nariman Point, Mumbai | Intellectual Property | Meera Desai | `meera@desailegal.in` |
| 7 | **Singh Law Firm** | Sector 17, Chandigarh | Taxation & Finance | Harpreet Singh | `harpreet@singhlaw.in` |
| 8 | **Nair & Associates** | MG Road, Kochi | Maritime & Admiralty | Suresh Nair | `suresh@nairassoc.in` |
| 9 | **Joshi Legal Services** | FC Road, Pune | Labor & Employment | Anita Joshi | `anita@joshilegal.in` |
| 10 | **Chatterjee & Co.** | Salt Lake, Kolkata | Banking & Securities | Siddharth Chatterjee | `siddharth@chatterjeeco.in` |
| 11 | **Iyer Law Office** | T Nagar, Chennai | Constitutional Law | Venkatesh Iyer | `venkatesh@iyerlaw.in` |
| 12 | **Mishra & Associates** | Gomti Nagar, Lucknow | Environmental Law | Deepak Mishra | `deepak@mishralaw.in` |
| 13 | **Kapoor Legal Advisors** | Rajouri Garden, Delhi | Real Estate Law | Neha Kapoor | `neha@kapoorlaw.in` |
| 14 | **Verma & Verma** | Civil Lines, Jaipur | Insurance Law | Rohit Verma | `rohit@vermaverma.in` |
| 15 | **Bose Legal Chamber** | Esplanade, Kolkata | International Trade | Amitabh Bose | `amitabh@boselegal.in` |

### ⚖️ Lawyers
- **Adv. Vikram Mehta** (`vikram@sharmalaw.in` / `Lawyer@1234`) — Approved
- **Adv. Kavita Rao** (`kavita@sharmalaw.in` / `Lawyer@1234`) — Approved
- **Adv. Nitin Agarwal** (`nitin@patellegal.in` / `Lawyer@1234`) — Approved
- **Adv. Tarun Bakshi** (`tarun@sharmalaw.in` / `Lawyer@1234`) — ⏳ Pending Approval
- **Adv. Ritu Chawla** (`ritu@patellegal.in` / `Lawyer@1234`) — ⏳ Pending Approval

### 👤 Clients
- **Dr. Arishta Saxena** (`arishta.s@gmail.com` / `Client@1234`)
- **Apex Logistics Pvt. Ltd.** (`contact@apexlogistics.in` / `Client@1234`)
- **Vikramaditya Oberoi** (`v.oberoi@outlook.com` / `Client@1234`)

---

## Core Features & Multi-Firm Workflows

1. **Lawyer Registration & Approval Workflow:**
   - Lawyers register by choosing a target law firm.
   - The firm admin receives a notification badge (`🔔`) and reviews the applicant on the **Approvals** screen.
   - Pending lawyers cannot log in until approved.
2. **Client Case Registration & Lawyer Assignment:**
   - Clients sign in, select their lawyer, and register a case.
   - Both the assigned attorney and the firm administrator receive notifications and can track the matter.
3. **Appointment Scheduling with Conflict Detection:**
   - Overlap prevention prevents double-booking lawyers.
   - Notifications dispatched to both the lawyer and firm admin.
4. **Super Admin Dashboard:**
   - Visual caseload distribution across firms and administrators.
   - Team sizes per firm and pending applicant queues.
5. **Aesthetics:**
   - Warm white and brown glassmorphism with frosted glass backdrop filters, smooth cards, and responsive layout.
