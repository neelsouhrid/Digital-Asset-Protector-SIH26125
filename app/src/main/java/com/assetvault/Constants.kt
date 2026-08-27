package com.assetvault

object Constants {
    const val CLOUD_RUN_BASE_URL =
        "https://phash-api-343477732259.asia-south1.run.app/"
    const val POLYGON_RPC_URL =
        "https://polygon-amoy.drpc.org"
    const val CHAIN_ID = 80002L
    const val GOOGLE_WEB_CLIENT_ID =
        "343477732259-g0jt8lr9kgqsevu2uvf8p9pb8551ussl.apps.googleusercontent.com"

    // ── Smart Contract Addresses ─────────────────────────────────────────────
    // TODO: Replace these with your newly deployed contract addresses from:
    //   npx hardhat run scripts/deploy.js --network amoy
    // Until then, the old simple ProvenanceRegistry address is used as fallback.

    /** IdentityRegistry (Soulbound DID) */
    const val IDENTITY_REGISTRY_ADDRESS = "0x7438dCFDCCe2662b2b0F602ade6F5d1DA32EAd9d"

    /** ProvenanceRegistry (Asset registration, requires verified DID) */
    const val PROVENANCE_REGISTRY_ADDRESS = "0x75960d0E3b85b3ddfFE2ADfA82ceaF65a5179311"

    /** Backward-compat alias — points to ProvenanceRegistry */
    const val CONTRACT_ADDRESS = PROVENANCE_REGISTRY_ADDRESS

    // ── DID Configuration ────────────────────────────────────────────────────
    /** W3C DID method for this project: did:dap:<chainId>:<walletAddress> */
    const val DID_METHOD = "dap"
    const val DID_PREFIX = "did:$DID_METHOD:$CHAIN_ID"

    // ── Polygonscan Explorer ─────────────────────────────────────────────────
    const val AMOY_EXPLORER_BASE = "https://amoy.polygonscan.com"
    const val AMOY_TX_URL = "$AMOY_EXPLORER_BASE/tx/"
    const val AMOY_ADDRESS_URL = "$AMOY_EXPLORER_BASE/address/"
    const val AMOY_API_BASE = "https://api-amoy.polygonscan.com/api"
}
