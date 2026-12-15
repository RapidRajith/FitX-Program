package com.fitx.program.data.local

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.content.contentValuesOf
import androidx.core.database.sqlite.transaction
import com.fitx.program.domain.model.AdminProfile
import com.fitx.program.domain.model.ClientProfile
import com.fitx.program.domain.model.CoachProfile
import com.fitx.program.domain.model.DailyFoodUpload
import com.fitx.program.domain.model.DailyGymUpload
import com.fitx.program.domain.model.MealType
import com.fitx.program.domain.model.OneOnOneSession
import com.fitx.program.domain.model.PlanDuration
import com.fitx.program.domain.model.SessionStatus
import com.fitx.program.domain.model.TrainingPlan

internal class FitXDatabase(context: Context, name: String = "fitx.db") :
    SQLiteOpenHelper(context.applicationContext, name, null, 1), FitXLocalStore {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE admins (
                id TEXT PRIMARY KEY NOT NULL, full_name TEXT NOT NULL,
                brand_name TEXT NOT NULL, email TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE coaches (
                id TEXT PRIMARY KEY NOT NULL, admin_id TEXT NOT NULL REFERENCES admins(id),
                full_name TEXT NOT NULL, specialty TEXT NOT NULL, email TEXT NOT NULL,
                is_active INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE clients (
                id TEXT PRIMARY KEY NOT NULL, admin_id TEXT NOT NULL REFERENCES admins(id),
                coach_id TEXT NOT NULL REFERENCES coaches(id), client_code TEXT NOT NULL UNIQUE,
                full_name TEXT NOT NULL, goal TEXT NOT NULL, requirements_notes TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE training_plans (
                id TEXT PRIMARY KEY NOT NULL, coach_id TEXT NOT NULL REFERENCES coaches(id),
                client_id TEXT NOT NULL REFERENCES clients(id), title TEXT NOT NULL,
                duration_weeks INTEGER NOT NULL CHECK (duration_weeks IN (4, 8, 12)),
                goal_focus TEXT NOT NULL, start_date TEXT NOT NULL, current_week INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE one_on_one_sessions (
                id TEXT PRIMARY KEY NOT NULL, coach_id TEXT NOT NULL REFERENCES coaches(id),
                client_id TEXT NOT NULL REFERENCES clients(id), scheduled_at TEXT NOT NULL,
                duration_minutes INTEGER NOT NULL, focus_topic TEXT NOT NULL,
                client_requirements TEXT NOT NULL, meeting_location TEXT NOT NULL, status TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE daily_gym_uploads (
                id TEXT PRIMARY KEY NOT NULL, client_id TEXT NOT NULL REFERENCES clients(id),
                session_date TEXT NOT NULL, workout_title TEXT NOT NULL, exercises_summary TEXT NOT NULL,
                duration_minutes INTEGER NOT NULL, effort_rpe INTEGER NOT NULL CHECK (effort_rpe BETWEEN 1 AND 10),
                media_uri TEXT, notes TEXT NOT NULL, coach_feedback TEXT NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE daily_food_uploads (
                id TEXT PRIMARY KEY NOT NULL, client_id TEXT NOT NULL REFERENCES clients(id),
                log_date TEXT NOT NULL, meal_type TEXT NOT NULL, food_items TEXT NOT NULL,
                calories INTEGER NOT NULL, protein_g INTEGER NOT NULL, carbs_g INTEGER NOT NULL,
                fats_g INTEGER NOT NULL, water_liters REAL NOT NULL, photo_uri TEXT,
                notes TEXT NOT NULL, coach_feedback TEXT NOT NULL
            )
        """.trimIndent())
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        error("Missing FitX database migration from $oldVersion to $newVersion")
    }

    override fun loadOrSeed(seed: FitXLocalData): FitXLocalData = writableDatabase.transaction {
        val admin = readRows("admins") {
            AdminProfile(text("id"), text("full_name"), text("brand_name"), text("email"))
        }.singleOrNull()
        if (admin == null) {
            insertOrThrow("admins", null, contentValuesOf(
                "id" to seed.admin.id,
                "full_name" to seed.admin.fullName,
                "brand_name" to seed.admin.brandName,
                "email" to seed.admin.email
            ))
            seed.coaches.forEach(::save)
            seed.clients.forEach(::save)
            seed.plans.asReversed().forEach(::save)
            seed.sessions.asReversed().forEach(::save)
            seed.gymUploads.asReversed().forEach(::save)
            seed.foodUploads.asReversed().forEach(::save)
            return@transaction seed
        }

        FitXLocalData(
            admin = admin,
            coaches = readRows("coaches") {
                CoachProfile(text("id"), text("admin_id"), text("full_name"), text("specialty"),
                    text("email"), integer("is_active") != 0)
            },
            clients = readRows("clients") {
                ClientProfile(text("id"), text("admin_id"), text("coach_id"), text("client_code"),
                    text("full_name"), text("goal"), text("requirements_notes"))
            },
            plans = readRows("training_plans", newestFirst = true) {
                val weeks = integer("duration_weeks")
                TrainingPlan(text("id"), text("coach_id"), text("client_id"), text("title"),
                    PlanDuration.entries.single { it.weeks == weeks }, text("goal_focus"),
                    text("start_date"), integer("current_week"))
            },
            sessions = readRows("one_on_one_sessions", newestFirst = true) {
                OneOnOneSession(text("id"), text("coach_id"), text("client_id"), text("scheduled_at"),
                    integer("duration_minutes"), text("focus_topic"), text("client_requirements"),
                    text("meeting_location"), SessionStatus.valueOf(text("status")))
            },
            gymUploads = readRows("daily_gym_uploads", newestFirst = true) {
                DailyGymUpload(text("id"), text("client_id"), text("session_date"), text("workout_title"),
                    text("exercises_summary"), integer("duration_minutes"), integer("effort_rpe"),
                    nullableText("media_uri"), text("notes"), text("coach_feedback"))
            },
            foodUploads = readRows("daily_food_uploads", newestFirst = true) {
                DailyFoodUpload(text("id"), text("client_id"), text("log_date"),
                    MealType.valueOf(text("meal_type")), text("food_items"), integer("calories"),
                    integer("protein_g"), integer("carbs_g"), integer("fats_g"),
                    getDouble(getColumnIndexOrThrow("water_liters")), nullableText("photo_uri"),
                    text("notes"), text("coach_feedback"))
            }
        )
    }

    override fun save(coach: CoachProfile) = writeRow("coaches", coach.id, contentValuesOf(
        "admin_id" to coach.adminId, "full_name" to coach.fullName, "specialty" to coach.specialty,
        "email" to coach.email, "is_active" to coach.isActive
    ))

    override fun save(client: ClientProfile) = writeRow("clients", client.id, contentValuesOf(
        "admin_id" to client.adminId, "coach_id" to client.coachId, "client_code" to client.clientCode,
        "full_name" to client.fullName, "goal" to client.goal, "requirements_notes" to client.requirementsNotes
    ))

    override fun save(plan: TrainingPlan) = writeRow("training_plans", plan.id, contentValuesOf(
        "coach_id" to plan.coachId, "client_id" to plan.clientId, "title" to plan.title,
        "duration_weeks" to plan.duration.weeks, "goal_focus" to plan.goalFocus,
        "start_date" to plan.startDate, "current_week" to plan.currentWeek
    ))

    override fun save(session: OneOnOneSession) = writeRow("one_on_one_sessions", session.id, contentValuesOf(
        "coach_id" to session.coachId, "client_id" to session.clientId,
        "scheduled_at" to session.scheduledDateTime, "duration_minutes" to session.durationMinutes,
        "focus_topic" to session.focusTopic, "client_requirements" to session.clientRequirements,
        "meeting_location" to session.location, "status" to session.status.name
    ))

    override fun save(upload: DailyGymUpload) = writeRow("daily_gym_uploads", upload.id, contentValuesOf(
        "client_id" to upload.clientId, "session_date" to upload.date, "workout_title" to upload.workoutTitle,
        "exercises_summary" to upload.exercisesSummary, "duration_minutes" to upload.durationMinutes,
        "effort_rpe" to upload.effortRpe, "media_uri" to upload.mediaUri, "notes" to upload.notes,
        "coach_feedback" to upload.coachFeedback
    ))

    override fun save(upload: DailyFoodUpload) = writeRow("daily_food_uploads", upload.id, contentValuesOf(
        "client_id" to upload.clientId, "log_date" to upload.date, "meal_type" to upload.mealType.name,
        "food_items" to upload.foodItems, "calories" to upload.calories, "protein_g" to upload.proteinGrams,
        "carbs_g" to upload.carbsGrams, "fats_g" to upload.fatsGrams, "water_liters" to upload.waterLiters,
        "photo_uri" to upload.photoUri, "notes" to upload.notes, "coach_feedback" to upload.coachFeedback
    ))

    private fun writeRow(table: String, id: String, values: ContentValues) {
        writableDatabase.transaction {
            if (update(table, values, "id = ?", arrayOf(id)) == 0) {
                values.put("id", id)
                insertOrThrow(table, null, values)
            }
        }
    }

    private fun <T> SQLiteDatabase.readRows(
        table: String,
        newestFirst: Boolean = false,
        read: Cursor.() -> T
    ): List<T> {
        val order = if (newestFirst) "rowid DESC" else "rowid ASC"
        return query(table, null, null, null, null, null, order).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.read())
            }
        }
    }

    private fun Cursor.text(column: String): String = getString(getColumnIndexOrThrow(column))
    private fun Cursor.nullableText(column: String): String? = getString(getColumnIndexOrThrow(column))
    private fun Cursor.integer(column: String): Int = getInt(getColumnIndexOrThrow(column))
}
