# 🌊 FloatChat — AI-Powered Conversational Access to ARGO Ocean Data

**SIH25040 | Smart India Hackathon**

FloatChat is an AI-powered platform that provides conversational access to oceanographic data collected by the **ARGO float network**.

Users can ask questions in English, हिन्दी or தமிழ், such as:

- "Show sea temperature near Chennai."
- "Compare Bay of Bengal temperatures between 2023 and 2025."
- "Show salinity levels in the Arabian Sea."

FloatChat transforms oceanographic data into meaningful answers, visualizations, maps and insights.

Explore the ARGO float network using interactive maps, advanced filters, heat maps, depth profiles and Temperature-Salinity (T-S) diagrams. Generate PDF reports and manage users and datasets through an administrator dashboard.

---

## 🏗️ System Architecture

```text
Browser
   |
   v
React Frontend (Vite)
   |
   v
Spring Boot REST API
   |
   +-----------> PostgreSQL Database
   |             (Flyway migrations)
   |
   +-----------> Python AI Service
                  (FastAPI + NLU + Insights)
                       |
                       v
                  PostgreSQL
                  (Read-only access)

Ingestion CLI
   |
   +-----------> Argovis API / CSV
                       |
                       v
               Spring Boot API
               /admin/datasets/upload
                       |
                       v
                  PostgreSQL
```

**Architecture principles:**

- Spring Boot manages authentication, database writes and API operations.
- The Python AI service processes queries and generates data-driven insights.
- PostgreSQL stores ARGO floats, profiles and measurements.
- The ingestion CLI imports validated data through the backend's dataset upload API.

---

## 🚀 Quick Start — Demo

### Prerequisites

- Docker
- Docker Compose
- Git

### 1. Clone the repository

```bash
git clone https://github.com/pradhatchanapanchalingam08/FloatchatAI.git
cd FloatchatAI
```

### 2. Start the demo

```bash
make demo
```

This runs:

```bash
docker compose --env-file docker/.env.demo up --build -d
```

### 3. Open FloatChat

```text
http://localhost:8088
```

### Demo Login Credentials

| Role | Email | Password |
|---|---|---|
| Admin | floatchat2025ai@gmail.com | float@2025 |
| Researcher | researcher@floatchat.in | Password@123 |
| Student | student@floatchat.in | Password@123 |

The demo includes a bundled **synthetic sample dataset** containing 24 floats from 2023–2025, with a built-in warming trend.

Run the automated smoke test:

```bash
make smoke
```

---

## ☁️ Production-Style Deployment

Create the environment configuration:

```bash
cp docker/.env.example docker/.env
```

Configure the following environment variables:

- `POSTGRES_PASSWORD`
- `JWT_SECRET`
- `ADMIN_EMAIL`
- `ADMIN_PASSWORD`

Generate a secure JWT secret:

```bash
openssl rand -base64 48
```

Start the application:

```bash
make up
```

Production deployment does not use demo accounts, bundled sample data or default secrets.

For deployment configuration, refer to:

- `docs/DEPLOYMENT.md`
- `docs/DATA.md`

Load real ARGO data through **Admin → Datasets** or the ingestion CLI.

---

## ✨ Features

| Module | Features |
|---|---|
| Authentication & Roles | JWT authentication, BCrypt password hashing, Admin / Researcher / Student roles, login rate limiting and user management |
| AI Chat | Temperature, salinity and pressure queries, year comparisons, depth profiles, float listing, forecasting and anomaly detection |
| Multilingual Support | English, Hindi and Tamil questions and localized answers |
| Explorer | Region, ocean, float ID, date and depth filters |
| Data Visualization | Time-series charts, depth profiles, T-S diagrams and depth-month heat maps |
| Interactive Map | Leaflet GIS, status-coloured markers, float search and profile history |
| Dashboard | KPIs, 12-month trends, floats per region and recent queries |
| Reports | PDF reports containing statistics, charts, AI insights, location plots and float information |
| Admin Panel | User management, dataset import, usage analytics and audit logs |
| Export | CSV and PNG export, saved dashboards |
| Platform | Dark/light theme, responsive interface, Flyway migrations, OpenAPI documentation and health probes |

---

## 🧠 AI and Data Processing

FloatChat uses a Python-based FastAPI service for natural-language understanding and oceanographic data insights.

Supported query categories include:

- Sea temperature
- Salinity
- Pressure
- Year-wise comparisons
- Depth profiles
- ARGO float information
- Forecasting
- Anomaly detection

The system interprets regions, years, depths and float IDs to retrieve relevant measurements.

The NLU pipeline is rule-based and deterministic by design. Optional LLM integration can rephrase computed results without replacing the underlying data calculations.

---

## 📊 Data Ingestion

FloatChat supports real ARGO data ingestion through:

- Argovis API
- CSV uploads
- Command-line ingestion tools

CSV data is validated before being imported through the Spring Boot backend.

**Supported CSV columns:**

```text
wmo_id
cycle
date
latitude
longitude
depth_m
pressure_dbar
temperature_c
salinity_psu
```

The backend provides a single validated write path for imported datasets.

---

## 📁 Repository Structure

```text
FloatchatAI/
│
├── frontend/       React 19 + Vite + TypeScript + Tailwind
│
├── backend