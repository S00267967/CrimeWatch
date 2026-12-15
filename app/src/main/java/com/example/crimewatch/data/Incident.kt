package com.example.crimewatch.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/*
 * ROOM ENTITY
 * One row in the "incidents" table = one incident report made by the user.
 */
@Entity(tableName = "incidents")
data class Incident(
    // Room creates the id automatically when a new report is inserted
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val category: String,
    val description: String,
    // Free-text location for now (e.g. "Main Street car park")
    val location: String,
    // When the report was first created, stored as epoch milliseconds
    val reportedAt: Long = System.currentTimeMillis(),
    // Full path of the photo taken with CameraX, or null if the report has no photo.
    // The image file itself lives in the app's private storage (filesDir/photos).
    val photoPath: String? = null
)

/*
 * The fixed list of categories a user can pick from on the report form.
 * Kept in one place so the form and any filtering use the same values.
 */
object IncidentCategories {
    val all = listOf(
        "Theft",
        "Vandalism",
        "Assault",
        "Suspicious activity",
        "Anti-social behaviour",
        "Other"
    )
}

