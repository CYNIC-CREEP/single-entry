package icu.freefeng.singleentry.data

/** Metadata kept on this device for shares created here. Passwords are never persisted. */
data class SharedBillRecord(
    val id: String,
    val name: String,
    val rangeStart: Long,
    val rangeEnd: Long,
    val createdAt: Long,
    val expiresAt: Long,
    val entryCount: Int
)
