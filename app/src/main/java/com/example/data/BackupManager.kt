package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object BackupPreferences {
    private const val PREFS_NAME = "sics_backup_prefs"
    private const val KEY_LAST_BACKUP_MILLIS = "last_backup_millis"
    private const val KEY_LAST_BACKUP_SUMMARY = "last_backup_summary"

    fun getLastBackupMillis(context: Context): Long =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_BACKUP_MILLIS, 0L)

    fun getLastBackupSummary(context: Context): String =
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LAST_BACKUP_SUMMARY, "")
            .orEmpty()

    fun saveLastBackup(context: Context, millis: Long, summary: String) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_BACKUP_MILLIS, millis)
            .putString(KEY_LAST_BACKUP_SUMMARY, summary)
            .apply()
    }
}

data class BackupStats(
    val exportedAtMillis: Long,
    val exportedBy: String,
    val memberCount: Int,
    val transactionCount: Int,
    val pollCount: Int,
    val ruleCount: Int,
    val contactCount: Int,
    val paymentMethodCount: Int,
    val hasSettings: Boolean
) {
    val totalRecords: Int
        get() = memberCount + transactionCount + pollCount + ruleCount + contactCount + paymentMethodCount
}

data class ParsedBackup(
    val stats: BackupStats,
    val settings: SocietySettings?,
    val members: List<Member>,
    val transactions: List<LedgerTransaction>,
    val polls: List<Poll>,
    val rules: List<SocietyRule>,
    val contacts: List<SocietyContact>,
    val paymentMethods: List<PaymentMethod>
)

object SomitiBackupSerializer {
    private const val FORMAT_VERSION = 1
    private const val APP_TAG = "SICS"

    fun exportToJson(
        exportedBy: String,
        settings: SocietySettings,
        members: List<Member>,
        transactions: List<LedgerTransaction>,
        polls: List<Poll>,
        rules: List<SocietyRule>,
        contacts: List<SocietyContact>,
        paymentMethods: List<PaymentMethod>
    ): String {
        val root = JSONObject().apply {
            put("app", APP_TAG)
            put("formatVersion", FORMAT_VERSION)
            put("exportedAtMillis", System.currentTimeMillis())
            put("exportedBy", exportedBy)

            put("settings", JSONObject().apply {
                put("societyName", settings.societyName)
                put("tagline", settings.tagline)
                put("address", settings.address)
                put("logoBase64", settings.logoBase64)
                put("openingDeposit", settings.openingDeposit)
                put("openingExpense", settings.openingExpense)
            })

            put("members", JSONArray().apply {
                members.forEach { m ->
                    put(JSONObject().apply {
                        put("id", m.id)
                        put("memberCode", m.memberCode)
                        put("fullName", m.fullName)
                        put("email", m.email)
                        put("phone", m.phone)
                        put("phoneKey", m.phoneKey)
                        put("designation", m.designation)
                        put("shareCount", m.effectiveShareCount)
                        put("monthlyTarget", m.effectiveMonthlyTarget)
                        put("totalDeposited", m.totalDeposited)
                        put("nidOrBirthReg", m.nidOrBirthReg)
                        put("idDocImageBase64", m.idDocImageBase64)
                        put("photoBase64", m.photoBase64)
                        put("status", m.status)
                        put("note", m.note)
                    })
                }
            })

            put("transactions", JSONArray().apply {
                transactions.forEach { tx ->
                    put(JSONObject().apply {
                        put("id", tx.id)
                        put("type", tx.type)
                        put("category", tx.category)
                        put("title", tx.title)
                        put("amount", tx.amount)
                        put("fineAmount", tx.fineAmount)
                        put("dateMillis", tx.dateMillis)
                        put("submittedAtMillis", tx.submittedAtMillis)
                        put("memberId", tx.memberId)
                        put("memberName", tx.memberName)
                        put("memberEmail", tx.memberEmail)
                        put("paymentKind", tx.paymentKind)
                        put("paymentMethod", tx.paymentMethod)
                        put("receivedBy", tx.receivedBy)
                        put("investmentId", tx.investmentId)
                        put("isReturnable", tx.isReturnable)
                        put("returnedAmount", tx.returnedAmount)
                        put("archived", tx.archived)
                    })
                }
            })

            put("polls", JSONArray().apply {
                polls.forEach { p ->
                    put(JSONObject().apply {
                        put("id", p.id)
                        put("question", p.question)
                        put("options", JSONArray().apply { p.options.forEach { put(it) } })
                        put("status", p.status)
                    })
                }
            })

            put("rules", JSONArray().apply {
                rules.forEach { r ->
                    put(JSONObject().apply {
                        put("id", r.id)
                        put("title", r.title)
                        put("body", r.body)
                        put("category", r.category)
                        put("orderIndex", r.orderIndex)
                    })
                }
            })

            put("contacts", JSONArray().apply {
                contacts.forEach { c ->
                    put(JSONObject().apply {
                        put("id", c.id)
                        put("name", c.name)
                        put("designation", c.designation)
                        put("phone", c.phone)
                        put("whatsappPhone", c.whatsappPhone)
                        put("photoBase64", c.photoBase64)
                        put("orderIndex", c.orderIndex)
                    })
                }
            })

            put("paymentMethods", JSONArray().apply {
                paymentMethods.forEach { pm ->
                    put(JSONObject().apply {
                        put("id", pm.id)
                        put("methodType", pm.methodType)
                        put("label", pm.label)
                        put("accountName", pm.accountName)
                        put("accountNumber", pm.accountNumber)
                        put("branchName", pm.branchName)
                        put("instruction", pm.instruction)
                        put("orderIndex", pm.orderIndex)
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun parseAndInspect(rawJson: String): Result<ParsedBackup> = runCatching {
        require(rawJson.isNotBlank()) { "ব্যাকআপ ফাইলটি খালি।" }
        val root = JSONObject(rawJson)
        val appTag = root.optString("app", "")
        require(appTag == APP_TAG) { "এটি বৈধ SICS ব্যাকআপ ফাইল নয়।" }
        val version = root.optInt("formatVersion", 0)
        require(version == FORMAT_VERSION) { "অসমর্থিত ব্যাকআপ সংস্করণ ($version)।" }

        val exportedAtMillis = root.optLong("exportedAtMillis", 0L)
        val exportedBy = root.optString("exportedBy", "")

        val settingsObj = root.optJSONObject("settings")
        val settings = settingsObj?.let { s ->
            SocietySettings(
                societyName = s.optString("societyName", "SICS").ifBlank { "SICS" },
                tagline = s.optString("tagline", ""),
                address = s.optString("address", ""),
                logoBase64 = s.optString("logoBase64", ""),
                openingDeposit = s.optLong("openingDeposit", 0L).coerceAtLeast(0L),
                openingExpense = s.optLong("openingExpense", 0L).coerceAtLeast(0L)
            )
        }

        val members = root.optJSONArray("members")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                Member(
                    id = o.optString("id", ""),
                    memberCode = o.optString("memberCode", ""),
                    fullName = o.optString("fullName", ""),
                    email = o.optString("email", ""),
                    phone = o.optString("phone", ""),
                    phoneKey = o.optString("phoneKey", ""),
                    designation = o.optString("designation", "সদস্য").ifBlank { "সদস্য" },
                    shareCount = o.optLong("shareCount", 1L).coerceAtLeast(1L),
                    monthlyTarget = o.optLong("monthlyTarget", SHARE_UNIT_PRICE).coerceAtLeast(0L),
                    totalDeposited = o.optLong("totalDeposited", 0L).coerceAtLeast(0L),
                    nidOrBirthReg = o.optString("nidOrBirthReg", ""),
                    idDocImageBase64 = o.optString("idDocImageBase64", ""),
                    photoBase64 = o.optString("photoBase64", ""),
                    status = o.optString("status", "active").let { if (it == "inactive") "inactive" else "active" },
                    note = o.optString("note", "")
                )
            }
        }.orEmpty()

        val transactions = root.optJSONArray("transactions")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val txType = o.optString("type", "income").let { if (it == "expense") "expense" else "income" }
                val defaultKind = if (txType == "expense") "general" else "monthly"
                val rawKind = o.optString("paymentKind", defaultKind)
                val safeKind = if (rawKind in setOf("monthly", "advance", "loan", "loan_return", "general", "investment", "late_fine")) {
                    rawKind
                } else defaultKind
                val rawMethod = o.optString("paymentMethod", "")
                val safeMethod = if (rawMethod in setOf("", "hand_cash", "bank", "bkash", "nagad")) rawMethod else ""
                LedgerTransaction(
                    id = o.optString("id", ""),
                    type = txType,
                    category = o.optString("category", "অন্যান্য"),
                    title = o.optString("title", ""),
                    amount = o.optLong("amount", 0L).coerceAtLeast(0L),
                    fineAmount = o.optLong("fineAmount", 0L).coerceAtLeast(0L),
                    dateMillis = o.optLong("dateMillis", System.currentTimeMillis()),
                    submittedAtMillis = o.optLong("submittedAtMillis", 0L).coerceAtLeast(0L),
                    memberId = o.optString("memberId", ""),
                    memberName = o.optString("memberName", ""),
                    memberEmail = o.optString("memberEmail", ""),
                    paymentKind = safeKind,
                    paymentMethod = safeMethod,
                    receivedBy = o.optString("receivedBy", ""),
                    investmentId = o.optString("investmentId", ""),
                    isReturnable = o.optBoolean("isReturnable", false),
                    returnedAmount = o.optLong("returnedAmount", 0L).coerceAtLeast(0L),
                    archived = o.optBoolean("archived", false)
                )
            }
        }.orEmpty()

        val polls = root.optJSONArray("polls")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val optsArr = o.optJSONArray("options")
                val opts = if (optsArr != null) {
                    List(optsArr.length()) { j -> optsArr.optString(j, "") }.filter { it.isNotBlank() }
                } else emptyList()
                Poll(
                    id = o.optString("id", ""),
                    question = o.optString("question", ""),
                    options = opts,
                    status = o.optString("status", "active").let { if (it == "closed") "closed" else "active" }
                )
            }
        }.orEmpty()

        val rules = root.optJSONArray("rules")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SocietyRule(
                    id = o.optString("id", ""),
                    title = o.optString("title", ""),
                    body = o.optString("body", ""),
                    category = o.optString("category", ""),
                    orderIndex = o.optLong("orderIndex", i.toLong()).coerceAtLeast(0L)
                )
            }
        }.orEmpty()

        val contacts = root.optJSONArray("contacts")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                SocietyContact(
                    id = o.optString("id", ""),
                    name = o.optString("name", ""),
                    designation = o.optString("designation", ""),
                    phone = o.optString("phone", ""),
                    whatsappPhone = o.optString("whatsappPhone", ""),
                    photoBase64 = o.optString("photoBase64", ""),
                    orderIndex = o.optLong("orderIndex", i.toLong()).coerceAtLeast(0L)
                )
            }
        }.orEmpty()

        val paymentMethods = root.optJSONArray("paymentMethods")?.let { arr ->
            List(arr.length()) { i ->
                val o = arr.getJSONObject(i)
                val rawType = o.optString("methodType", "other").lowercase()
                val safeType = if (rawType in setOf("bank", "bkash", "nagad", "rocket", "other")) rawType else "other"
                PaymentMethod(
                    id = o.optString("id", ""),
                    methodType = safeType,
                    label = o.optString("label", ""),
                    accountName = o.optString("accountName", ""),
                    accountNumber = o.optString("accountNumber", ""),
                    branchName = o.optString("branchName", ""),
                    instruction = o.optString("instruction", ""),
                    orderIndex = o.optLong("orderIndex", i.toLong()).coerceAtLeast(0L)
                )
            }
        }.orEmpty()

        val stats = BackupStats(
            exportedAtMillis = exportedAtMillis,
            exportedBy = exportedBy,
            memberCount = members.size,
            transactionCount = transactions.size,
            pollCount = polls.size,
            ruleCount = rules.size,
            contactCount = contacts.size,
            paymentMethodCount = paymentMethods.size,
            hasSettings = settings != null
        )

        ParsedBackup(
            stats = stats,
            settings = settings,
            members = members,
            transactions = transactions,
            polls = polls,
            rules = rules,
            contacts = contacts,
            paymentMethods = paymentMethods
        )
    }
}
