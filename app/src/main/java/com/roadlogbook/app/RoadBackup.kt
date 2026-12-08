package com.roadlogbook.app

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Versioned, self-contained offline backup. Parsing and validation complete before
 * the first write; restore then replaces all three data areas in one SQLite transaction.
 */
internal object RoadBackup {
    private const val FORMAT = "roadlogbook-backup"
    private const val VERSION = 1
    private val recordKinds = setOf("trips", "fuel", "service", "expenses")

    fun export(database: RoadDatabase): String {
        val root = JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("createdAt", java.time.Instant.now().toString())
        val vehicles = JSONArray()
        database.readableDatabase.rawQuery(
            "SELECT id,name,registration,baseline FROM vehicle ORDER BY id", null
        ).use { c ->
            while (c.moveToNext()) {
                vehicles.put(JSONObject()
                    .put("id", c.getLong(0))
                    .put("name", c.getString(1))
                    .put("registration", if (c.isNull(2)) JSONObject.NULL else c.getString(2))
                    .put("baseline", c.getLong(3)))
            }
        }
        val records = JSONArray()
        database.readableDatabase.rawQuery(
            "SELECT id,kind,title,detail,amount,odometer,date FROM records ORDER BY id", null
        ).use { c ->
            while (c.moveToNext()) {
                records.put(JSONObject()
                    .put("id", c.getLong(0))
                    .put("kind", c.getString(1))
                    .put("title", c.getString(2))
                    .put("detail", if (c.isNull(3)) JSONObject.NULL else c.getString(3))
                    .put("amount", c.getDouble(4))
                    .put("odometer", c.getLong(5))
                    .put("date", c.getString(6)))
            }
        }
        val maintenance = JSONArray()
        database.readableDatabase.rawQuery(
            "SELECT id,title,last_completed_date,last_completed_odometer,interval_days,interval_km,active FROM maintenance ORDER BY id", null
        ).use { c ->
            while (c.moveToNext()) {
                maintenance.put(JSONObject()
                    .put("id", c.getLong(0))
                    .put("title", c.getString(1))
                    .put("lastCompletedDate", c.getString(2))
                    .put("lastCompletedOdometerKm", c.getLong(3))
                    .put("intervalDays", if (c.isNull(4)) JSONObject.NULL else c.getLong(4))
                    .put("intervalKm", if (c.isNull(5)) JSONObject.NULL else c.getLong(5))
                    .put("active", c.getInt(6) == 1))
            }
        }
        return root.put("vehicles", vehicles).put("records", records)
            .put("maintenance", maintenance).toString(2)
    }

    fun restore(database: RoadDatabase, json: String) {
        val root = JSONObject(json)
        require(root.optString("format") == FORMAT) { "This is not a RoadLogBook backup." }
        require(root.optInt("version", -1) == VERSION) { "Unsupported backup version." }
        val vehicles = root.getJSONArray("vehicles")
        val records = root.getJSONArray("records")
        val maintenance = root.getJSONArray("maintenance")

        val parsedVehicles = (0 until vehicles.length()).map { i ->
            val item = vehicles.getJSONObject(i)
            val id = positiveId(item, "id")
            val name = requiredText(item, "name")
            val registration = nullableText(item, "registration")
            val baseline = nonNegativeLong(item, "baseline")
            Triple(id, name, registration) to baseline
        }
        require(parsedVehicles.map { it.first.first }.distinct().size == parsedVehicles.size) { "Duplicate vehicle IDs." }
        require(parsedVehicles.size <= 1) { "This app supports one vehicle profile per backup." }

        val parsedRecords = (0 until records.length()).map { i ->
            val item = records.getJSONObject(i)
            val id = positiveId(item, "id")
            val kind = requiredText(item, "kind")
            require(kind in recordKinds) { "Unknown record category." }
            val title = requiredText(item, "title")
            val detail = nullableText(item, "detail")
            val amount = finiteNonNegative(item, "amount")
            val odometer = nonNegativeLong(item, "odometer")
            val date = requiredText(item, "date")
            LocalDate.parse(date)
            RecordBackupRow(id, kind, title, detail, amount, odometer, date)
        }
        require(parsedRecords.map { it.id }.distinct().size == parsedRecords.size) { "Duplicate record IDs." }

        val parsedMaintenance = (0 until maintenance.length()).map { i ->
            val item = maintenance.getJSONObject(i)
            val id = positiveId(item, "id")
            val title = requiredText(item, "title")
            val date = requiredText(item, "lastCompletedDate")
            LocalDate.parse(date)
            val odo = nonNegativeLong(item, "lastCompletedOdometerKm")
            val days = nullablePositiveLong(item, "intervalDays")
            val km = nullablePositiveLong(item, "intervalKm")
            require(days != null || km != null) { "A maintenance interval must contain days or kilometres." }
            require(item.has("active") && !item.isNull("active")) { "Missing maintenance status." }
            val activeValue = item.get("active")
            require(activeValue is Boolean) { "Invalid maintenance status." }
            MaintenanceBackupRow(id, title, date, odo, days, km, activeValue)
        }
        require(parsedMaintenance.map { it.id }.distinct().size == parsedMaintenance.size) { "Duplicate maintenance IDs." }

        val db = database.writableDatabase
        db.beginTransaction()
        try {
            db.delete("vehicle", null, null)
            db.delete("records", null, null)
            db.delete("maintenance", null, null)
            parsedVehicles.forEach { (identity, baseline) ->
                val (id, name, registration) = identity
                val values = ContentValues().apply {
                    put("id", id); put("name", name); put("baseline", baseline)
                    if (registration == null) putNull("registration") else put("registration", registration)
                }
                db.insertOrThrow("vehicle", null, values)
            }
            parsedRecords.forEach { row ->
                val values = ContentValues().apply {
                    put("id", row.id); put("kind", row.kind); put("title", row.title)
                    if (row.detail == null) putNull("detail") else put("detail", row.detail)
                    put("amount", row.amount); put("odometer", row.odometer); put("date", row.date)
                }
                db.insertOrThrow("records", null, values)
            }
            parsedMaintenance.forEach { row ->
                val values = ContentValues().apply {
                    put("id", row.id); put("title", row.title)
                    put("last_completed_date", row.date)
                    put("last_completed_odometer", row.odometer)
                    if (row.intervalDays == null) putNull("interval_days") else put("interval_days", row.intervalDays)
                    if (row.intervalKm == null) putNull("interval_km") else put("interval_km", row.intervalKm)
                    put("active", if (row.active) 1 else 0)
                }
                db.insertOrThrow("maintenance", null, values)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private data class RecordBackupRow(val id: Long, val kind: String, val title: String, val detail: String?, val amount: Double, val odometer: Long, val date: String)
    private data class MaintenanceBackupRow(val id: Long, val title: String, val date: String, val odometer: Long, val intervalDays: Long?, val intervalKm: Long?, val active: Boolean)

    private fun positiveId(item: JSONObject, key: String): Long {
        val value = nonNegativeLong(item, key)
        require(value > 0) { "Invalid $key." }
        return value
    }
    private fun nonNegativeLong(item: JSONObject, key: String): Long {
        require(item.has(key) && !item.isNull(key)) { "Missing $key." }
        val value = item.get(key)
        require(value is Number) { "Invalid $key." }
        val exact = runCatching { java.math.BigDecimal(value.toString()).longValueExact() }
            .getOrNull()
        require(exact != null && exact >= 0L) { "Invalid $key." }
        return exact
    }
    private fun finiteNonNegative(item: JSONObject, key: String): Double {
        require(item.has(key) && !item.isNull(key)) { "Missing $key." }
        val value = item.get(key)
        require(value is Number) { "Invalid $key." }
        val number = value.toDouble()
        require(number.isFinite() && number >= 0.0) { "Invalid $key." }
        return number
    }
    private fun requiredText(item: JSONObject, key: String): String {
        require(item.has(key) && !item.isNull(key) && item.get(key) is String) { "Missing or invalid $key." }
        return item.getString(key).also { require(it.isNotBlank()) { "Empty $key." } }
    }
    private fun nullableText(item: JSONObject, key: String): String? {
        require(item.has(key)) { "Missing $key." }
        if (item.isNull(key)) return null
        require(item.get(key) is String) { "Invalid $key." }
        return item.getString(key)
    }
    private fun nullablePositiveLong(item: JSONObject, key: String): Long? {
        require(item.has(key)) { "Missing $key." }
        if (item.isNull(key)) return null
        return nonNegativeLong(item, key).also { require(it > 0) { "Invalid $key." } }
    }
}
