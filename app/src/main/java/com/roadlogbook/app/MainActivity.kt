package com.roadlogbook.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class LogEntry(val id: Long, val kind: String, val title: String, val detail: String, val amount: Double, val odometer: Long, val date: String)

private class RoadDatabase(context: Context) : SQLiteOpenHelper(context, "roadlogbook.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE vehicle(id INTEGER PRIMARY KEY, name TEXT NOT NULL, registration TEXT, baseline INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE TABLE records(id INTEGER PRIMARY KEY AUTOINCREMENT, kind TEXT NOT NULL, title TEXT NOT NULL, detail TEXT, amount REAL NOT NULL DEFAULT 0, odometer INTEGER NOT NULL DEFAULT 0, date TEXT NOT NULL)")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) { }
    fun vehicle(): Array<String>? = readableDatabase.rawQuery("SELECT name, registration, baseline FROM vehicle ORDER BY id LIMIT 1", null).use { c ->
        if (c.moveToFirst()) arrayOf(c.getString(0), c.getString(1) ?: "", c.getString(2)) else null
    }
    fun saveVehicle(name: String, registration: String, baseline: Long) {
        val values = ContentValues().apply { put("name", name); put("registration", registration); put("baseline", baseline) }
        writableDatabase.delete("vehicle", null, null); writableDatabase.insertOrThrow("vehicle", null, values)
    }
    fun add(kind: String, title: String, detail: String, amount: Double, odometer: Long) {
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
    fun csv(): String = buildString {
        append("id,type,title,details,amount,odometer,date\n")
        records().asReversed().forEach { e ->
            val fields = listOf(e.id.toString(), e.kind, e.title, e.detail, e.amount.toString(), e.odometer.toString(), e.date)
            append(fields.joinToString(",") { "\"" + it.replace("\"", "\"\"") + "\"" }).append('\n')
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { RoadLogbookApp() } }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RoadLogbookApp() {
    val context = LocalContext.current
    val db = remember { RoadDatabase(context) }
    var vehicle by remember { mutableStateOf(db.vehicle()) }
    var records by remember { mutableStateOf(db.records()) }
    var tab by remember { mutableStateOf("overview") }
    var dialog by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    fun refresh() { vehicle = db.vehicle(); records = db.records() }
    val currency = remember { java.text.NumberFormat.getCurrencyInstance(Locale.getDefault()) }
    Scaffold(
        topBar = { TopAppBar(title = { Text("RoadLogbook", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = {
            if (tab != "overview") FloatingActionButton(onClick = { dialog = tab }) { Text("+") }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            ScrollableTabRow(selectedTabIndex = listOf("overview","trips","fuel","service","expenses").indexOf(tab).coerceAtLeast(0)) {
                listOf("overview" to "Home", "trips" to "Trips", "fuel" to "Fuel", "service" to "Service", "expenses" to "Costs").forEach { (key,label) ->
                    Tab(selected = tab == key, onClick = { tab = key }, text = { Text(label) })
                }
            }
            Spacer(Modifier.height(12.dp))
            when (tab) {
                "overview" -> {
                    Text("Your vehicle, in control", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text("Offline vehicle records • stored on this device", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                    ElevatedCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Text("MY VEHICLE", style = MaterialTheme.typography.labelLarge)
                            if (vehicle == null) {
                                Text("No vehicle added", style = MaterialTheme.typography.titleLarge)
                                Text("Add your vehicle to start recording mileage, fuel and maintenance.")
                            } else {
                                Text(vehicle!![0], style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(vehicle!![1])
                                Text("Odometer baseline: ${vehicle!![2]} km")
                            }
                            Spacer(Modifier.height(8.dp))
                            Button(onClick = { dialog = "vehicle" }) { Text(if (vehicle == null) "Add vehicle" else "Edit vehicle") }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SummaryCard("Trips", records.count { it.kind == "trips" }.toString(), Modifier.weight(1f))
                        SummaryCard("Fuel logs", records.count { it.kind == "fuel" }.toString(), Modifier.weight(1f))
                        SummaryCard("Services", records.count { it.kind == "service" }.toString(), Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Recent activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    EntryList(records.take(5), currency) { id -> db.delete(id); refresh() }
                    TextButton(onClick = { shareCsv(context, db.csv()) }) { Text("Export records (CSV)") }
                }
                else -> {
                    val subset = records.filter { it.kind == tab }
                    Text(when(tab) { "trips" -> "Trip & mileage log"; "fuel" -> "Fuel fill-ups"; "service" -> "Service history"; else -> "Vehicle expenses" }, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    if (tab == "fuel") {
                        val fuel = subset.sortedBy { it.odometer }
                        val economy = if (fuel.size >= 2) {
                            val litres = fuel.drop(1).sumOf { it.amount }
                            val distance = fuel.last().odometer - fuel.first().odometer
                            if (distance > 0 && litres > 0) String.format(Locale.getDefault(), "%.1f L/100 km", litres * 100 / distance) else "—"
                        } else "Add two odometer readings to estimate consumption"
                        Text("Consumption estimate: $economy", style = MaterialTheme.typography.bodyMedium)
                    }
                    if (tab == "expenses") Text("Total: ${currency.format(subset.sumOf { it.amount })}", style = MaterialTheme.typography.titleMedium)
                    EntryList(subset, currency) { id -> db.delete(id); refresh() }
                    if (subset.isEmpty()) Text("No records yet. Tap + to add your first entry.", Modifier.padding(vertical = 24.dp))
                }
            }
        }
    }
    if (dialog != null) {
        if (dialog == "vehicle") VehicleDialog(vehicle, onDismiss = { dialog = null }, onSave = { name, reg, odo ->
            if (name.isBlank() || odo < 0) error = "Enter a vehicle name and a valid odometer value."
            else { db.saveVehicle(name.trim(), reg.trim(), odo); dialog = null; error = null; refresh() }
        })
        else RecordDialog(dialog!!, onDismiss = { dialog = null }, onSave = { title, detail, amount, odo ->
            if (title.isBlank() || amount < 0 || odo < 0) error = "Enter a title and non-negative amount and odometer."
            else { db.add(dialog!!, title.trim(), detail.trim(), amount, odo); dialog = null; error = null; refresh() }
        })
    }
    error?.let { message -> AlertDialog(onDismissRequest = { error = null }, confirmButton = { TextButton(onClick = { error = null }) { Text("OK") } }, title = { Text("Check entry") }, text = { Text(message) }) }
}

@Composable
private fun SummaryCard(label: String, value: String, modifier: Modifier) {
    ElevatedCard(modifier) { Column(Modifier.padding(12.dp)) { Text(value, style = MaterialTheme.typography.headlineSmall); Text(label, style = MaterialTheme.typography.labelMedium) } }
}

@Composable
private fun EntryList(entries: List<LogEntry>, currency: java.text.NumberFormat, onDelete: (Long) -> Unit) {
    LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(entries, key = { it.id }) { entry ->
            ElevatedCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(Modifier.weight(1f)) {
                        Text(entry.title, fontWeight = FontWeight.SemiBold)
                        if (entry.detail.isNotBlank()) Text(entry.detail, style = MaterialTheme.typography.bodySmall)
                        Text("${entry.date} • ${entry.odometer} km", style = MaterialTheme.typography.labelSmall)
                        if (entry.amount > 0) Text(currency.format(entry.amount), style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { onDelete(entry.id) }) { Text("Delete") }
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
    AlertDialog(onDismissRequest = onDismiss, title = { Text("Vehicle profile") }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(name, { name = it }, label = { Text("Vehicle name / model") }, singleLine = true)
            OutlinedTextField(reg, { reg = it }, label = { Text("Registration (optional)") }, singleLine = true)
            OutlinedTextField(odo, { odo = it }, label = { Text("Current odometer (km)") }, singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = { onSave(name,reg,odo.toLongOrNull() ?: -1) }) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

@Composable
private fun RecordDialog(kind: String, onDismiss: () -> Unit, onSave: (String,String,Double,Long) -> Unit) {
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("0") }
    var odo by remember { mutableStateOf("0") }
    val heading = when(kind) { "trips" -> "Record trip"; "fuel" -> "Log fuel"; "service" -> "Add service"; else -> "Add expense" }
    AlertDialog(onDismissRequest = onDismiss, title = { Text(heading) }, text = {
        Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(title, { title = it }, label = { Text(if (kind == "trips") "Trip destination / purpose" else "Description") }, singleLine = true)
            OutlinedTextField(detail, { detail = it }, label = { Text(if (kind == "fuel") "Fuel type / litres" else "Notes (optional)") })
            OutlinedTextField(amount, { amount = it }, label = { Text(if (kind == "fuel") "Litres filled" else "Amount / cost") }, singleLine = true)
            OutlinedTextField(odo, { odo = it }, label = { Text("Odometer (km)") }, singleLine = true)
        }
    }, confirmButton = { TextButton(onClick = { onSave(title,detail,amount.toDoubleOrNull() ?: -1.0,odo.toLongOrNull() ?: -1) }) { Text("Save") } }, dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } })
}

private fun shareCsv(context: Context, csv: String) {
    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(android.content.Intent.EXTRA_SUBJECT, "RoadLogbook export")
        putExtra(android.content.Intent.EXTRA_TEXT, csv)
    }
    context.startActivity(android.content.Intent.createChooser(intent, "Export records"))
}
