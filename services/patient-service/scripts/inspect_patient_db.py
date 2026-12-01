#!/usr/bin/env python3
"""Inspect the Patient Service PostgreSQL schema using a read-only transaction."""

from __future__ import annotations

import os
import sys
from typing import Any


HOST = "localhost"
PORT = 5432
DATABASE = "patient_db"
USERNAME = "postgres"
SCHEMA = "public"
TABLE = "patients"
EXPECTED_BLOOD_GROUP_LENGTH = 20
APPLICATION_NAME = "patient-service-schema-inspector"


def _format_row(values: tuple[Any, ...]) -> str:
    return " | ".join("unlimited" if value is None else str(value) for value in values)


def _inspect(connection: Any) -> int:
    connection.execute("SET TRANSACTION READ ONLY")

    current_database = connection.execute("SELECT current_database()").fetchone()[0]
    if current_database != DATABASE:
        print("Connected database does not match the requested database.")
        return 1

    print(f"Database {DATABASE}: exists and connection is verified")

    table = connection.execute(
        """
        SELECT table_type
        FROM information_schema.tables
        WHERE table_schema = %s AND table_name = %s
        """,
        (SCHEMA, TABLE),
    ).fetchone()
    if table is None:
        print(f"Table {SCHEMA}.{TABLE}: not found")
        return 1
    print(f"Table {SCHEMA}.{TABLE}: exists ({table[0]})")

    columns = connection.execute(
        """
        SELECT ordinal_position, column_name, data_type, udt_name,
               character_maximum_length, is_nullable
        FROM information_schema.columns
        WHERE table_schema = %s AND table_name = %s
        ORDER BY ordinal_position
        """,
        (SCHEMA, TABLE),
    ).fetchall()
    print("\nColumns:")
    print("position | column | data_type | udt_name | character_length | nullable")
    for column in columns:
        print(_format_row(column))

    blood_group = next((column for column in columns if column[1] == "blood_group"), None)
    if blood_group is None:
        print("\nblood_group: column not found")
        schema_matches_entity = False
    else:
        data_type = blood_group[2]
        actual_length = blood_group[4]
        print(
            "\nblood_group: "
            f"type={data_type}, length="
            f"{'unlimited' if actual_length is None else actual_length}, "
            f"entity_length={EXPECTED_BLOOD_GROUP_LENGTH}"
        )
        schema_matches_entity = data_type in {"character varying", "character", "text"} and (
            actual_length is None or actual_length >= EXPECTED_BLOOD_GROUP_LENGTH
        )
        print(f"blood_group compatible with entity mapping: {'yes' if schema_matches_entity else 'no'}")

    constraints = connection.execute(
        """
        SELECT tc.constraint_name, tc.constraint_type, kcu.column_name,
               ccu.table_name AS referenced_table, ccu.column_name AS referenced_column
        FROM information_schema.table_constraints AS tc
        LEFT JOIN information_schema.key_column_usage AS kcu
          ON kcu.constraint_catalog = tc.constraint_catalog
         AND kcu.constraint_schema = tc.constraint_schema
         AND kcu.constraint_name = tc.constraint_name
         AND kcu.table_schema = tc.table_schema
         AND kcu.table_name = tc.table_name
        LEFT JOIN information_schema.constraint_column_usage AS ccu
          ON ccu.constraint_catalog = tc.constraint_catalog
         AND ccu.constraint_schema = tc.constraint_schema
         AND ccu.constraint_name = tc.constraint_name
         AND ccu.table_schema = tc.table_schema
         AND ccu.table_name = tc.table_name
        WHERE tc.table_schema = %s AND tc.table_name = %s
        ORDER BY tc.constraint_type, tc.constraint_name, kcu.ordinal_position
        """,
        (SCHEMA, TABLE),
    ).fetchall()
    print("\nConstraints (one row per constrained column):")
    if constraints:
        print("name | type | column | referenced_table | referenced_column")
        for constraint in constraints:
            print(_format_row(constraint))
    else:
        print("(none)")

    indexes = connection.execute(
        """
        SELECT indexname, indexdef
        FROM pg_catalog.pg_indexes
        WHERE schemaname = %s AND tablename = %s
        ORDER BY indexname
        """,
        (SCHEMA, TABLE),
    ).fetchall()
    print("\nIndexes:")
    if indexes:
        for index in indexes:
            print(_format_row(index))
    else:
        print("(none)")

    total_rows = connection.execute(
        "SELECT COUNT(*) FROM public.patients"
    ).fetchone()[0]
    print(f"\nTotal rows in {SCHEMA}.{TABLE}: {total_rows}")

    blood_group_counts = connection.execute(
        """
        SELECT blood_group::text, COUNT(*)
        FROM public.patients
        GROUP BY blood_group
        ORDER BY blood_group::text NULLS FIRST
        """
    ).fetchall()
    print("\nBlood group counts (aggregated; no patient records are selected):")
    if blood_group_counts:
        print("blood_group | count")
        for value, count in blood_group_counts:
            print(_format_row((value, count)))
    else:
        print("(no rows)")

    return 0 if schema_matches_entity else 1


def main() -> int:
    password = os.environ.get("DB_PASSWORD")
    if not password:
        print("DB_PASSWORD is not set in this process.")
        return 2

    try:
        import psycopg
    except ImportError:
        print("psycopg (psycopg3) is not installed.")
        print('Install it with: py -m pip install "psycopg[binary]"')
        return 2

    connection = None
    try:
        connection = psycopg.connect(
            host=HOST,
            port=PORT,
            dbname=DATABASE,
            user=USERNAME,
            password=password,
            connect_timeout=5,
            application_name=APPLICATION_NAME,
            autocommit=True,
        )
        with connection.transaction():
            return _inspect(connection)
    except psycopg.Error as error:
        sqlstate = getattr(error, "sqlstate", None)
        suffix = f" (SQLSTATE {sqlstate})" if sqlstate else ""
        print(f"PostgreSQL inspection failed: {type(error).__name__}{suffix}")
        return 1
    finally:
        if connection is not None:
            connection.close()


if __name__ == "__main__":
    sys.exit(main())
