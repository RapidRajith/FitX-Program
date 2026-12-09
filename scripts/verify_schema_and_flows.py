"""Local verification suite for FitX-Program before Android Studio installation.

Verifies:
1. Supabase SQL migrations (expected tables, RLS enablement, storage buckets, and views).
2. In-memory SQLite relational execution of Admin -> Coach -> Client hierarchy,
   unique Client IDs, 4/8/12-week plan constraints, 1-on-1 sessions, and daily gym/food logs.
3. Android Gradle version catalog (TOML) and XML manifest/resource well-formedness.
"""

from pathlib import Path
import re
import sqlite3
import tomllib
import unittest
import xml.etree.ElementTree as ET

ROOT = Path(__file__).resolve().parent.parent


class FitXPreAndroidStudioTests(unittest.TestCase):
    def test_supabase_migrations_define_expected_tables_rls_and_buckets(self):
        m1 = (ROOT / "supabase/migrations/0001_hierarchy_roles.sql").read_text(encoding="utf-8")
        m2 = (ROOT / "supabase/migrations/0002_rls_policies.sql").read_text(encoding="utf-8")
        m3 = (ROOT / "supabase/migrations/0003_storage_and_views.sql").read_text(encoding="utf-8")

        expected_tables = [
            "admins",
            "coaches",
            "clients",
            "training_plans",
            "plan_days",
            "one_on_one_sessions",
            "daily_gym_uploads",
            "daily_food_uploads",
        ]
        for table in expected_tables:
            self.assertRegex(m1, rf"CREATE TABLE IF NOT EXISTS public\.{table}\b")
            self.assertRegex(m2, rf"ALTER TABLE public\.{table} ENABLE ROW LEVEL SECURITY;")

        self.assertIn("'gym-session-media'", m3)
        self.assertIn("'daily-food-photos'", m3)
        self.assertIn("CREATE OR REPLACE VIEW public.daily_macro_summary", m3)

    def test_sqlite_hierarchy_constraints_and_daily_macro_aggregation(self):
        conn = sqlite3.connect(":memory:")
        conn.execute("PRAGMA foreign_keys = ON;")
        conn.executescript(
            """
            CREATE TABLE admins (
                id TEXT PRIMARY KEY,
                full_name TEXT NOT NULL,
                brand_name TEXT NOT NULL
            );
            CREATE TABLE coaches (
                id TEXT PRIMARY KEY,
                admin_id TEXT NOT NULL REFERENCES admins(id) ON DELETE CASCADE,
                full_name TEXT NOT NULL,
                UNIQUE (id, admin_id)
            );
            CREATE TABLE clients (
                id TEXT PRIMARY KEY,
                admin_id TEXT NOT NULL,
                coach_id TEXT NOT NULL,
                client_code TEXT UNIQUE NOT NULL,
                full_name TEXT NOT NULL,
                FOREIGN KEY (coach_id, admin_id) REFERENCES coaches(id, admin_id)
            );
            CREATE TABLE training_plans (
                id TEXT PRIMARY KEY,
                coach_id TEXT NOT NULL REFERENCES coaches(id),
                client_id TEXT NOT NULL REFERENCES clients(id),
                title TEXT NOT NULL,
                duration_weeks INTEGER NOT NULL CHECK (duration_weeks IN (4, 8, 12))
            );
            CREATE TABLE one_on_one_sessions (
                id TEXT PRIMARY KEY,
                coach_id TEXT NOT NULL REFERENCES coaches(id),
                client_id TEXT NOT NULL REFERENCES clients(id),
                scheduled_at TEXT NOT NULL,
                focus_topic TEXT NOT NULL
            );
            CREATE TABLE daily_gym_uploads (
                id TEXT PRIMARY KEY,
                client_id TEXT NOT NULL REFERENCES clients(id),
                session_date TEXT NOT NULL,
                workout_title TEXT NOT NULL,
                effort_rpe INTEGER CHECK (effort_rpe BETWEEN 1 AND 10)
            );
            CREATE TABLE daily_food_uploads (
                id TEXT PRIMARY KEY,
                client_id TEXT NOT NULL REFERENCES clients(id),
                log_date TEXT NOT NULL,
                meal_type TEXT NOT NULL CHECK (meal_type IN ('breakfast', 'lunch', 'dinner', 'snack')),
                calories INTEGER NOT NULL CHECK (calories >= 0),
                protein_g INTEGER NOT NULL CHECK (protein_g >= 0),
                carbs_g INTEGER NOT NULL CHECK (carbs_g >= 0),
                fats_g INTEGER NOT NULL CHECK (fats_g >= 0),
                water_liters REAL NOT NULL DEFAULT 0.0
            );
            CREATE VIEW daily_macro_summary AS
            SELECT
                client_id,
                log_date,
                COUNT(*) AS meal_count,
                SUM(calories) AS total_calories,
                SUM(protein_g) AS total_protein_g,
                SUM(carbs_g) AS total_carbs_g,
                SUM(fats_g) AS total_fats_g,
                SUM(water_liters) AS total_water_liters
            FROM daily_food_uploads
            GROUP BY client_id, log_date;
            """
        )

        conn.execute("INSERT INTO admins VALUES ('a1', 'Alex Mercer', 'FitX Elite')")
        conn.execute("INSERT INTO coaches VALUES ('coach1', 'a1', 'Maya Lin')")
        conn.execute("INSERT INTO clients VALUES ('c1', 'a1', 'coach1', 'FX-CL-1001', 'Jordan Blake')")

        # Duplicate client_code must fail
        with self.assertRaises(sqlite3.IntegrityError):
            conn.execute("INSERT INTO clients VALUES ('c2', 'a1', 'coach1', 'FX-CL-1001', 'Duplicate')")

        # Valid 4/8/12-week plans succeed; 6-week plan must fail
        conn.execute("INSERT INTO training_plans VALUES ('p1', 'coach1', 'c1', '8W Hypertrophy', 8)")
        with self.assertRaises(sqlite3.IntegrityError):
            conn.execute("INSERT INTO training_plans VALUES ('p2', 'coach1', 'c1', '6W Invalid', 6)")

        # 1-on-1 session + daily gym + daily food uploads
        conn.execute("INSERT INTO one_on_one_sessions VALUES ('s1', 'coach1', 'c1', '2026-12-10 18:00', 'Form check')")
        conn.execute("INSERT INTO daily_gym_uploads VALUES ('g1', 'c1', '2026-12-09', 'Upper Push', 8)")
        with self.assertRaises(sqlite3.IntegrityError):
            conn.execute("INSERT INTO daily_gym_uploads VALUES ('g2', 'c1', '2026-12-09', 'Bad RPE', 11)")

        conn.execute("INSERT INTO daily_food_uploads VALUES ('f1', 'c1', '2026-12-09', 'breakfast', 450, 38, 55, 9, 1.0)")
        conn.execute("INSERT INTO daily_food_uploads VALUES ('f2', 'c1', '2026-12-09', 'lunch', 650, 52, 70, 14, 1.5)")

        row = conn.execute(
            "SELECT meal_count, total_calories, total_protein_g, total_water_liters FROM daily_macro_summary WHERE client_id='c1' AND log_date='2026-12-09'"
        ).fetchone()
        self.assertEqual(row, (2, 1100, 90, 2.5))
        conn.close()

    def test_android_toml_and_xml_resources_are_valid(self):
        with (ROOT / "apps/android/gradle/libs.versions.toml").open("rb") as f:
            toml_data = tomllib.load(f)
        self.assertIn("versions", toml_data)
        self.assertIn("libraries", toml_data)
        self.assertIn("plugins", toml_data)

        for xml_rel in [
            "apps/android/app/src/main/AndroidManifest.xml",
            "apps/android/app/src/main/res/values/strings.xml",
            "apps/android/app/src/main/res/values/themes.xml",
        ]:
            ET.parse(ROOT / xml_rel)


if __name__ == "__main__":
    unittest.main(verbosity=2)
