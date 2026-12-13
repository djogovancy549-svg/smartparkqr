package com.example.data.remote

import com.example.domain.model.BankAccountInfo

/**
 * Konfigurasi internal endpoint Google Apps Script & rekening resmi top-up SmartPark QR.
 */
object AppsScriptConfig {
    const val DEPLOYED_WEB_APP_URL: String =
        "https://script.google.com/macros/s/AKfycbxSvTEmOBhELcLD7dW1lF7O70ryRMSe51ZFPb2pUMaUFsED-UrMTBZhcj-CI6ktwQJf/exec"
    const val DEFAULT_PIN: String = "123456"
    const val PORTAL_USER: String = "parkqr"
    const val PORTAL_PASS: String = "smart2026"

    val OFFICIAL_BANK_ACCOUNTS: List<BankAccountInfo> = listOf(
        BankAccountInfo(
            bankName = "Bank BRI",
            accountNumber = "0123-01-004567-56-8",
            accountHolder = "CV Enam Bintan Indonesia (6*IND.CV)",
        ),
        BankAccountInfo(
            bankName = "Bank Mandiri",
            accountNumber = "140-00-1987654-3",
            accountHolder = "CV Enam Bintan Indonesia (6*IND.CV)",
        ),
        BankAccountInfo(
            bankName = "Bank BCA",
            accountNumber = "8290-5512-90",
            accountHolder = "CV Enam Bintan Indonesia (6*IND.CV)",
        ),
    )
}
