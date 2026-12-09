package com.roadlogbook.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal data class LogEntry(val id: Long, val kind: String, val title: String, val detail: String, val amount: Double, val odometer: Long, val date: String)

internal fun isValidRecordInput(title: String, amount: Double, odometerKm: Long): Boolean =
    title.isNotBlank() && amount.isFinite() && amount >= 0.0 && odometerKm >= 0L
internal data class MaintenanceEntry(
    val id: Long,
    val title: String,
    val lastCompletedDate: String,
    val lastCompletedOdometerKm: Long,
    val intervalDays: Long?,
    val intervalKm: Long?,
    val active: Boolean
)

internal class RoadDatabase(context: Context) : SQLiteOpenHelper(context, "roadlogbook.db", null, 2) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE vehicle(id INTEGER PRIMARY KEY, name TEXT NOT NULL, registration TEXT, baseline INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE records(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, title TEXT NOT NULL, detail TEXT, amount REAL NOT NULL DEFAULT 0, odometer INTEGER NOT NULL DEFAULT 0, date TEXT NOT NULL)")
        createMaintenanceTable(db)
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) createMaintenanceTable(db)
    }
    private fun createMaintenanceTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS maintenance(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                last_completed_date TEXT NOT NULL,
                last_completed_odometer INTEGER NOT NULL DEFAULT 0,
                interval_days INTEGER,
                interval_km INTEGER,
                active INTEGER NOT NULL DEFAULT 1
            )""".trimIndent()
        )
    }
    fun maintenanceEntries(): List<MaintenanceEntry> =
        readableDatabase.rawQuery(
            "SELECT id,title,last_completed_date,last_completed_odometer,interval_days,interval_km,active FROM maintenance WHERE active=1 ORDER BY title COLLATE NOCASE",
            null
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(
                    MaintenanceEntry(
                        id = c.getLong(0),
                        title = c.getString(1),
                        lastCompletedDate = c.getString(2),
                        lastCompletedOdometerKm = c.getLong(3),
                        intervalDays = if (c.isNull(4)) null else c.getLong(4),
                        intervalKm = if (c.isNull(5)) null else c.getLong(5),
                        active = c.getInt(6) == 1
                    )
                )
            }
        }
    fun addMaintenance(title: String, completedDate: String, completedOdometerKm: Long, intervalDays: Long?, intervalKm: Long?) {
        require(title.isNotBlank() && completedOdometerKm >= 0)
        require(intervalDays == null || intervalDays > 0)
        require(intervalKm == null || intervalKm > 0)
        require(intervalDays != null || intervalKm != null)
        val values = ContentValues().apply {
            put("title", title.trim())
            put("last_completed_date", completedDate)
            put("last_completed_odometer", completedOdometerKm)
            if (intervalDays == null) putNull("interval_days") else put("interval_days", intervalDays)
            if (intervalKm == null) putNull("interval_km") else put("interval_km", intervalKm)
            put("active", 1)
        }
        writableDatabase.insertOrThrow("maintenance", null, values)
    }
    fun markMaintenanceCompleted(id: Long, completedDate: String, completedOdometerKm: Long) {
        require(completedOdometerKm >= 0)
        val values = ContentValues().apply {
            put("last_completed_date", completedDate)
            put("last_completed_odometer", completedOdometerKm)
        }
        check(writableDatabase.update("maintenance", values, "id=? AND active=1", arrayOf(id.toString())) == 1) {
            "Maintenance record no longer exists."
        }
    }
    fun archiveMaintenance(id: Long) {
        val values = ContentValues().apply { put("active", 0) }
        writableDatabase.update("maintenance", values, "id=?", arrayOf(id.toString()))
    }
    fun vehicle(): Array<String>? = readableDatabase.rawQuery("SELECT name, registration, baseline FROM vehicle ORDER BY id LIMIT 1", null).use { c ->
        if (c.moveToFirst()) arrayOf(c.getString(0), c.getString(1) ?: "", c.getString(2)) else null
    }
    fun saveVehicle(name: String, registration: String, baseline: Long) {
        require(name.isNotBlank() && baseline >= 0)
        val values = ContentValues().apply { put("name", name); put("registration", registration); put("baseline", baseline) }
        writableDatabase.delete("vehicle", null, null); writableDatabase.insertOrThrow("vehicle", null, values)
    }
    fun add(kind: String, title: String, detail: String, amount: Double, odometer: Long) {
        require(kind in setOf("trips", "fuel", "service", "expenses"))
        require(title.isNotBlank() && amount.isFinite() && amount >= 0.0 && odometer >= 0L)
        val values = ContentValues().apply {
            put("kind", kind); put("title", title); put("detail", detail); put("amount", amount)
            put("odometer", odometer); put("date", SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date()))
        }
        writableDatabase.insertOrThrow("records", null, values)
    }
    fun records(kind: String? = null): List<LogEntry> {
        val sql = if (kind == null) "SELECT id,kind,title,detail,amount,odometer,date FROM records ORDER BY id DESC" else "SELECT id,kind,title,detail,amount,odometer,date FROM records WHERE kind=? ORDER BY id DESC"
        return readableDatabase.rawQuery(sql, if (kind == null) null else arrayOf(kind)).use { c ->
            buildList { while (c.moveToNext()) add(LogEntry(c.getLong(0), c.getString(1), c.getString(2), c.getString(3) ?: "", c.getDouble(4), c.getLong(5), c.getString(6))) }
        }
    }
    fun delete(id: Long) { writableDatabase.delete("records", "id=?", arrayOf(id.toString())) }
    fun csv(): String = CsvExport.records(records())
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MaintenanceReminderScheduler.schedule(this)
        setContent { MaterialTheme { RoadLogbookApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoadLogbookApp() {
    val context = LocalContext.current
    val db = remember { RoadDatabase(context) }
    DisposableEffect(db) {
        onDispose { db.close() }
    }
    var vehicle by remember { mutableStateOf(db.vehicle()) }
    var records by remember { mutableStateOf(db.records()) }
    var maintenance by remember { mutableStateOf(db.maintenanceEntries()) }
    var tab by remember { mutableStateOf("overview") }
    var dialog by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingRestore by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<LogEntry?>(null) }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { }
    val backupExportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openOutputStream(uri)?.bufferedWriter(Charsets.UTF_8)?.use { it.write(RoadBackup.export(db)) }
                ?: error("Unable to open the selected backup destination.")
        }.onFailure { error = context.getString(R.string.backup_export_error, it.message ?: context.getString(R.string.write_file_error)) }
    }
    val backupImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            context.contentResolver.openInputStream(uri)?.use { BackupInput.readUtf8(it) }
                ?: error("Unable to read the selected backup file.")
        }.onSuccess { pendingRestore = it }
            .onFailure { error = context.getString(R.string.backup_read_error, it.message ?: context.getString(R.string.invalid_file)) }
    }
    fun refresh() { vehicle = db.vehicle(); records = db.records(); maintenance = db.maintenanceEntries() }
    val currency = remember { java.text.NumberFormat.getCurrencyInstance(Locale.getDefault()) }
    Scaffold(
        topBar = {
            TopAppBar(title = {
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Image(painter = painterResource(R.drawable.roadlogbook_logo), contentDescription = stringResource(R.string.app_name), modifier = Modifier.size(36.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold)
                }
            })
        },
        floatingActionButton = {
            if (tab != "overview") FloatingActionButton(onClick = { dialog = tab }) { Text("+") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp).verticalScroll(rememberScrollState())) {
            ScrollableTabRow(selectedTabIndex = listOf("overview","trips","fuel","service","expenses","maintenance").indexOf(tab).coerceAtLeast(0)) {
                listOf("overview" to context.getString(R.string.home), "trips" to context.getString(R.string.trips), "fuel" to context.getString(R.string.fuel), "service" to context.getString(R.string.service), "expenses" to context.getString(R.string.costs), "maintenance" to context.getString(R.string.maintenance)).forEach { (key,label) ->
                    Tab(selected = tab == key, onClick = { tab = key }, text = { Text(label) })
                }
            }
            Spacer(Modifier.height(12.dp))
            when (tab) {
                "overview" -> {
                    Text(stringResource(R.string.headline), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.offline), style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text(stringResource(R.string.my_vehicle), style = MaterialTheme.typography.labelLarge)
                            if (vehicle == null) {
                                Text(stringResource(R.string.no_vehicle), style = MaterialTheme.typography.titleLarge)
                                Text(stringResource(R.string.add_vehicle_body))
                            } else {
                                Text(vehicle!![0], style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(vehicle!![1])
                                Text(stringResource(R.string.vehicle_baseline, vehicle!![2]))
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { dialog = "vehicle" }) { Text(if (vehicle == null) stringResource(R.string.add_vehicle) else stringResource(R.string.edit_vehicle)) }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryCard(stringResource(R.string.trips), records.count { it.kind == "trips" }.toString(), Modifier.weight(1f))
                        SummaryCard(stringResource(R.string.fuel_logs), records.count { it.kind == "fuel" }.toString(), Modifier.weight(1f))
                        SummaryCard(stringResource(R.string.services), records.count { it.kind == "service" }.toString(), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(stringResource(R.string.recent_activity), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    EntryList(records.take(5), currency) { id -> pendingDelete = records.firstOrNull { it.id == id } }
                    TextButton(onClick = { shareCsv(context, db.csv()) }) { Text(stringResource(R.string.export_csv)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { backupExportLauncher.launch("RoadLogBook-backup.json") }) { Text(stringResource(R.string.create_backup)) }
                        OutlinedButton(onClick = { backupImportLauncher.launch(arrayOf("application/json", "text/*")) }) { Text(stringResource(R.string.restore_backup)) }
                    }
                }
                "maintenance" -> {
                    val currentOdometer = maxOf(
                        vehicle?.getOrNull(2)?.toLongOrNull() ?: 0L,
                        records.maxOfOrNull { it.odometer } ?: 0L
                    )
                    Text(stringResource(R.string.maintenance_schedule), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.maintenance_desc))
                    Spacer(Modifier.height(8.dp))
                    if (maintenance.isEmpty()) {
                        Text(stringResource(R.string.no_schedules), Modifier.padding(vertical = 24.dp))
                    } else {
                        MaintenanceList(
                            entries = maintenance,
                            currentOdometerKm = currentOdometer,
                            onComplete = { entry ->
                                db.markMaintenanceCompleted(
                                    entry.id,
                                    java.time.LocalDate.now().toString(),
                                    currentOdometer
                                )
                                MaintenanceReminderScheduler.cancelNotification(context, entry.id)
                                refresh()
                            },
                            onArchive = { entry ->
                                db.archiveMaintenance(entry.id)
                                MaintenanceReminderScheduler.cancelNotification(context, entry.id)
                                MaintenanceReminderScheduler.schedule(context)
                                refresh()
                            }
                        )
                    }
                }
                else -> {
                    val subset = records.filter { it.kind == tab }
                    Text(stringResource(when(tab) { "trips" -> R.string.trip_heading; "fuel" -> R.string.fuel_heading; "service" -> R.string.service_heading; else -> R.string.expenses_heading }), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (tab == "fuel") {
                        val fuel = subset.map { FuelReading(it.odometer, it.amount) }
                        val economy = FuelEconomy.litresPer100Km(fuel)
                            ?.let { context.getString(R.string.fuel_economy_format, it) }
                            ?: context.getString(R.string.fuel_hint)
                        Text(stringResource(R.string.consumption, economy), style = MaterialTheme.typography.bodyMedium)
                    }
                    if (tab == "expenses") Text(stringResource(R.string.total, currency.format(subset.sumOf { it.amount })), style = MaterialTheme.typography.titleMedium)
                    EntryList(subset, currency) { id -> pendingDelete = records.firstOrNull { it.id == id } }
                    if (subset.isEmpty()) Text(stringResource(R.string.no_records), Modifier.padding(vertical = 24.dp))
                }
            }
        }
    }
    if (dialog != null) {
        if (dialog == "maintenance") {
            val currentOdometer = maxOf(
                vehicle?.getOrNull(2)?.toLongOrNull() ?: 0L,
                records.maxOfOrNull { it.odometer } ?: 0L
            )
            MaintenanceDialog(
                currentOdometerKm = currentOdometer,
                onDismiss = { dialog = null },
                onSave = { title, completedDate, completedOdometer, intervalDays, intervalKm ->
                    try {
                        db.addMaintenance(title, completedDate, completedOdometer, intervalDays, intervalKm)
                        MaintenanceReminderScheduler.schedule(context)
                        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        dialog = null
                        error = null
                        refresh()
                    } catch (e: IllegalArgumentException) {
                        error = e.message ?: context.getString(R.string.check_interval)
                    }
                }
            )
        }
        else if (dialog == "vehicle") VehicleDialog(vehicle, onDismiss = { dialog = null }, onSave = { name, reg, odo ->
            if (name.isBlank() || odo < 0) error = context.getString(R.string.valid_vehicle)
            else { db.saveVehicle(name.trim(), reg.trim(), odo); dialog = null; error = null; refresh() }
        })
        else RecordDialog(dialog!!, onDismiss = { dialog = null }, onSave = { title, detail, amount, odo ->
            if (!isValidRecordInput(title, amount, odo)) error = context.getString(R.string.valid_title)
            else { db.add(dialog!!, title.trim(), detail.trim(), amount, odo); dialog = null; error = null; refresh() }
        })
    }
    pendingRestore?.let { backupJson ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(stringResource(R.string.replace_title)) },
            text = { Text(stringResource(R.string.replace_body)) },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { RoadBackup.restore(db, backupJson) }
                        .onSuccess {
                            pendingRestore = null
                            error = null
                            refresh()
                            MaintenanceReminderScheduler.cancelAllNotifications(context)
                            MaintenanceReminderScheduler.schedule(context)
                            if (Build.VERSION.SDK_INT >= 33 &&
                                db.maintenanceEntries().isNotEmpty() &&
                                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                        .onFailure { error = context.getString(R.string.backup_restore_error, it.message ?: context.getString(R.string.invalid_backup)) }
                }) { Text(stringResource(R.string.replace_data)) }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text(stringResource(R.string.cancel)) } }
        )
    }
    pendingDelete?.let { selected ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.delete_record_title)) },
            text = { Text(stringResource(R.string.delete_record_body, selected.title)) },
            confirmButton = {
                TextButton(onClick = {
                    db.delete(selected.id)
                    pendingDelete = null
                    refresh()
                }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
    error?.let { message -> AlertDialog(onDismissRequest = { error = null }, confirmButton = { TextButton(onClick = { error = null }) { Text(stringResource(R.string.ok)) } }, title = { Text(stringResource(R.string.app_error)) }, text = { Text(message) }) }
}

@Composable
private fun MaintenanceList(
    entries: List<MaintenanceEntry>,
    currentOdometerKm: Long,
    onComplete: (MaintenanceEntry) -> Unit,
    onArchive: (MaintenanceEntry) -> Unit
) {
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(entries, key = { it.id }) { entry ->
            val rule = runCatching {
                MaintenanceRule(
                    title = entry.title,
                    lastCompletedDate = java.time.LocalDate.parse(entry.lastCompletedDate),
                    lastCompletedOdometerKm = entry.lastCompletedOdometerKm,
                    intervalDays = entry.intervalDays,
                    intervalKm = entry.intervalKm
                )
            }.getOrNull()
            val assessment = rule?.let {
                MaintenanceSchedule.assess(it, java.time.LocalDate.now(), currentOdometerKm)
            }
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(entry.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(stringResource(R.string.last_completed, formatDisplayDate(entry.lastCompletedDate, Locale.getDefault()), entry.lastCompletedOdometerKm))
                    Text(
                        when (assessment?.status) {
                            MaintenanceStatus.OVERDUE -> stringResource(R.string.overdue)
                            MaintenanceStatus.DUE_SOON -> stringResource(R.string.due_soon)
                            MaintenanceStatus.UPCOMING -> stringResource(R.string.upcoming)
                            null -> stringResource(R.string.check_schedule)
                        },
                        color = when (assessment?.status) {
                            MaintenanceStatus.OVERDUE -> MaterialTheme.colorScheme.error
                            MaintenanceStatus.DUE_SOON -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        fontWeight = FontWeight.Bold
                    )
                    assessment?.let {
                        val remaining = buildList {
                            it.daysRemaining?.let { days -> add(stringResource(R.string.remaining_days, days)) }
                            it.kilometresRemaining?.let { km -> add(stringResource(R.string.remaining_km, km)) }
                        }
                        if (remaining.isNotEmpty()) Text(stringResource(R.string.remaining_label, remaining.joinToString(" / ")))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onComplete(entry) }) { Text(stringResource(R.string.mark_completed)) }
                        TextButton(onClick = { onArchive(entry) }) { Text(stringResource(R.string.archive)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceDialog(
    currentOdometerKm: Long,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, Long?, Long?) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var completedDate by remember { mutableStateOf(java.time.LocalDate.now().toString()) }
    var completedOdometer by remember { mutableStateOf(currentOdometerKm.toString()) }
    var intervalDays by remember { mutableStateOf("") }
    var intervalKm by remember { mutableStateOf("") }
    var validation by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_interval)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(title, { title = it }, label = { Text(stringResource(R.string.maintenance_item)) }, singleLine = true)
                OutlinedTextField(completedDate, { completedDate = it }, label = { Text(stringResource(R.string.last_completed_date)) }, singleLine = true)
                OutlinedTextField(completedOdometer, { completedOdometer = it }, label = { Text(stringResource(R.string.last_completed_odo)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(intervalDays, { intervalDays = it }, label = { Text(stringResource(R.string.repeat_days)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                OutlinedTextField(intervalKm, { intervalKm = it }, label = { Text(stringResource(R.string.repeat_km)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                validation?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val dateValid = runCatching { java.time.LocalDate.parse(completedDate) }.isSuccess
                val odo = completedOdometer.toLongOrNull()
                val days = if (intervalDays.isBlank()) null else intervalDays.toLongOrNull()
                val km = if (intervalKm.isBlank()) null else intervalKm.toLongOrNull()
                when {
                    title.isBlank() -> validation = context.getString(R.string.enter_item)
                    !dateValid -> validation = context.getString(R.string.valid_date)
                    odo == null || odo < 0 -> validation = context.getString(R.string.valid_odo)
                    intervalDays.isNotBlank() && (days == null || days <= 0) -> validation = context.getString(R.string.valid_days)
                    intervalKm.isNotBlank() && (km == null || km <= 0) -> validation = context.getString(R.string.valid_km)
                    days == null && km == null -> validation = context.getString(R.string.enter_interval)
                    else -> onSave(title.trim(), completedDate, odo, days, km)
                }
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } }
    )
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier) {
    ElevatedCard(modifier) { Column(Modifier.padding(12.dp)) { Text(value, style = MaterialTheme.typography.headlineSmall); Text(label, style = MaterialTheme.typography.labelMedium) } }
}

@Composable
private fun EntryList(entries: List<LogEntry>, currency: java.text.NumberFormat, onDelete: (Long) -> Unit) {
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 360.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(entries, key = { it.id }) { entry ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, fontWeight = FontWeight.SemiBold)
                        if (entry.detail.isNotBlank()) Text(entry.detail, style = MaterialTheme.typography.bodySmall)
                        Text(stringResource(R.string.entry_date_odo, formatDisplayDate(entry.date, Locale.getDefault()), entry.odometer), style = MaterialTheme.typography.labelSmall)
                        if (entry.amount > 0) Text(currency.format(entry.amount), style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { onDelete(entry.id) }) { Text(stringResource(R.string.delete)) }
                }
            }
        }
    }
}

@Composable
private fun VehicleDialog(vehicle: Array<String>?, onDismiss: () -> Unit, onSave: (String,String,Long) -> Unit) {
    var name by remember { mutableStateOf(vehicle?.get(0) ?: "") }
    var reg by remember { mutableStateOf(vehicle?.get(1) ?: "") }
    var odo by remember { mutableStateOf(vehicle?.get(2) ?: "0") }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(stringResource(R.string.vehicle_profile)) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text(stringResource(R.string.vehicle_name)) }, singleLine = true)
            OutlinedTextField(reg, { reg = it }, label = { Text(stringResource(R.string.registration)) }, singleLine = true)
            OutlinedTextField(odo, { odo = it }, label = { Text(stringResource(R.string.current_odo)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
    }, confirmButton = { TextButton(onClick = { onSave(name,reg,odo.toLongOrNull() ?: -1) }) { Text(stringResource(R.string.save)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

@Composable
private fun RecordDialog(kind: String, onDismiss: () -> Unit, onSave: (String,String,Double,Long) -> Unit) {
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("0") }
    var odo by remember { mutableStateOf("0") }
    val heading = when(kind) { "trips" -> stringResource(R.string.record_trip_heading); "fuel" -> stringResource(R.string.log_fuel_heading); "service" -> stringResource(R.string.add_service_heading); else -> stringResource(R.string.add_expense) }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(heading) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text(if (kind == "trips") stringResource(R.string.trip_title) else stringResource(R.string.description)) }, singleLine = true)
            OutlinedTextField(detail, { detail = it }, label = { Text(if (kind == "fuel") stringResource(R.string.fuel_type) else stringResource(R.string.notes)) })
            OutlinedTextField(amount, { amount = it }, label = { Text(if (kind == "fuel") stringResource(R.string.litres_filled) else stringResource(R.string.amount_cost)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            OutlinedTextField(odo, { odo = it }, label = { Text(stringResource(R.string.odometer)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        }
    }, confirmButton = { TextButton(onClick = { onSave(title,detail,amount.toDoubleOrNull() ?: -1.0,odo.toLongOrNull() ?: -1) }) { Text(stringResource(R.string.save)) } }, dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } })
}

private fun shareCsv(context: Context, csv: String) {
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(android.content.Intent.EXTRA_SUBJECT, context.getString(R.string.csv_subject))
        putExtra(android.content.Intent.EXTRA_TEXT, csv)
    }
    context.startActivity(android.content.Intent.createChooser(intent, context.getString(R.string.export_csv)))
}
