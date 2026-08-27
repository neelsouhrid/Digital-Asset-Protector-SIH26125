# 🛡️ Digital Asset Protector (Asset Vault) — SIH 2026 (PS-125)

[![Polygon Amoy](https://img.shields.io/badge/Blockchain-Polygon%20Amoy%20Testnet-8247E5?logo=polygon&logoColor=white)](https://polygonscan.com/)
[![Android SDK](https://img.shields.io/badge/Platform-Android%20Native%20(Kotlin)-3DDC84?logo=android&logoColor=white)](https://developer.android.com/)
[![Supabase](https://img.shields.io/badge/Backend-Supabase%20(PostgreSQL)-3FCF8E?logo=supabase&logoColor=white)](https://supabase.com/)
[![Google Gemini](https://img.shields.io/badge/AI-Google%20Gemini%20Pro-8E75B5?logo=google-gemini&logoColor=white)](https://ai.google.dev/)

Welcome to the official repository for **Digital Asset Protector** (also known as **Asset Vault**), created for **Smart India Hackathon 2026 (SIH 2026)**. 

Digital Asset Protector is an enterprise-grade, decentralized mobile ecosystem designed to secure digital intellectual property (images, documents, media) directly from the creator's device. By bridging W3C Decentralized Identifiers (DIDs), Soulbound Tokens (SBTs), Role-Based Access Control (RBAC), and AI-driven perceptual hashing, the platform makes IP theft mathematically verifiable and physically impossible to execute unauthorized viewing.

---

## ✨ Key Features

### 1. 🆔 W3C Decentralized Identifiers (DIDs) & Soulbound Tokens (SBTs)
* On registration, users are assigned a deterministic, W3C-compliant DID (`did:dap:80002:0x...`).
* A non-transferable **Soulbound Token (SBT)** is minted on the Polygon Amoy blockchain via the `IdentityRegistry` smart contract, anchoring user credentials to an immutable on-chain identity.

### 2. 🔐 4-Tier Role-Based Access Control (RBAC)
* Features strict governance across four distinct roles: **User**, **Auditor**, **Manager**, and **Admin**.
* Admins can dynamically assign clearance roles, review audit logs, manage support tickets, and execute authorized override transfers via a dedicated **Admin Panel**.

### 3. 🛡️ Asset Clearance & Transferability Policies
* **Clearance Levels:** Asset creators and admins can set minimum clearance requirements (`User`, `Auditor`, `Manager`, `Admin`). Assets above a user's clearance level are automatically hidden and restricted.
* **Transferability Controls:** Assets can be flagged as `Transferable` or `Non-Transferable (Restricted)`, instantly restricting unauthorized transfer requests for sensitive files.

### 4. ⚡ Zero-Knowledge Asset Registration & Local pHash
* Raw media files never leave the device unencrypted. The app generates a 64-bit Perceptual Hash (pHash) locally on-device, capturing the visual essence of the asset.
* Unlike fragile cryptographic hashes (SHA-256), pHash detects cropped or slightly altered copies across the network.

### 5. ⛓️ Immutable Polygon Blockchain Provenance
* Asset ownership is anchored to the **Polygon Amoy Testnet** via the `ProvenanceRegistry` smart contract.
* Supports **Primary Ownership**, **Collaborative Ownership** (shared multi-user viewing rights), and cryptographically verified **Ownership Transfers**.

### 6. 🗺️ Geospatial Anti-Counterfeiting & Sightings Map
* An interactive **osmdroid / OpenStreetMap** tracking interface.
* If an unauthorized copy or sighting occurs, the exact GPS location, device hash, and timestamp are plotted on a live heat map for real-time leak detection.

### 7. 🤖 Gemini AI Dispute Resolution & Web3 Assistant
* **Automated Dispute Resolution:** When ownership disputes arise, Google Gemini AI analyzes EXIF camera metadata, on-chain timestamps, and claimant proofs to auto-resolve or escalate tickets to human admins.
* **In-App AI Assistant:** A built-in Gemini Chatbot guides non-technical users through Web3 concepts, wallet balances, and platform navigation.

### 8. 👁️ Real-time On-Device Enforcement (Accessibility Service)
* Uses Android Accessibility Services to monitor screen activity at the OS level. If a non-owner attempts to view a protected asset or take a screenshot, the app dynamically applies a frosted-glass blur overlay.

### 9. ⛽ Gasless UX & Deterministic Wallet Generation
* Deterministic Web3 wallet generation from authenticated Google/Supabase accounts.
* Automated POL token faucet ensures users never manage seed phrases or manually pay gas fees.

### 10. 🌐 Multi-Language Support
* Native localization for **English, Hindi, Bengali, Marathi, Telugu**, and more to ensure global accessibility for creators across India and worldwide.

---

## 🏗️ Architecture & Tech Stack

| Layer | Technologies Used |
|---|---|
| **Android Mobile App** | Kotlin, Android SDK, ViewBinding, Accessibility Services API, Room DB, osmdroid |
| **Blockchain (Web3)** | Solidity, Web3j, Polygon Amoy Testnet (Chain ID 80002), Alchemy RPC |
| **Smart Contracts** | `IdentityRegistry.sol` (Soulbound DIDs), `ProvenanceRegistry.sol` (NFT Assets & Provenance) |
| **Backend & Database** | Supabase (PostgreSQL, Row-Level Security, Realtime Sync, Edge Functions) |
| **Cloud Processing** | Python, FastAPI, Google Cloud Run (Perceptual Hash API) |
| **AI & ML Infrastructure** | Google Gemini Pro API, Perceptual Hashing (pHash) |
| **Cryptography & Storage** | Android `EncryptedSharedPreferences`, Cloudinary, Supabase Storage |

---

## 🌿 Repository Structure (Branch Guide)

This repository is organized into targeted branches based on module specialization:

* 📱 **[`main` branch](https://github.com/neelsouhrid/Digital-Asset-Protector-SIH26125/tree/main):** Complete source code for the **Android Native Application (Kotlin)**, UI components, RBAC controls, and on-device security.
* ⛓️ **[`Blockchain` branch](https://github.com/neelsouhrid/Digital-Asset-Protector-SIH26125/tree/Blockchain):** **Solidity Smart Contracts** (`IdentityRegistry.sol`, `ProvenanceRegistry.sol`), Hardhat deployment scripts, and contract ABIs.

---

## 📥 Getting Started & Installation

### Prerequisites
* Android Studio Hedgehog (2023.1.1) or newer
* JDK 17
* Android Device / Emulator running Android 7.0+ (API 24+)

### Building from Source
1. Clone the repository:
   ```bash
   git clone https://github.com/neelsouhrid/Digital-Asset-Protector-SIH26125.git
   cd Digital-Asset-Protector-SIH26125
   ```
2. Open the project in Android Studio.
3. Add your environment variables in `local.properties`:
   ```properties
   SUPABASE_URL=https://your-project.supabase.co
   SUPABASE_KEY=your-supabase-anon-key
   SUPABASE_SERVICE_KEY=your-supabase-service-key
   GEMINI_API_KEY=your-gemini-api-key
   ```
4. Build and run the project (`assembleDebug`).

---

## 📥 Download & Try it Out

You can download the latest compiled APK (v1.0.0) directly from our GitHub Releases page!

> **[⬇️ Download the Latest Android APK Here](https://github.com/neelsouhrid/Digital-Asset-Protector-SIH26125/releases/latest)**

---

## 📄 License & Team

Developed for **Smart India Hackathon 2026 (Problem Statement PS-125)** by Team **Thunderstack**.

* **Repository Lead:** Souhrid Pal (`neelsouhrid@gmail.com`)
