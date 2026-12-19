"""Compare the KSP export with the released TrainPilot 1.7.16 SQLite structure."""
import json
import sqlite3
from pathlib import Path

APP = Path(__file__).resolve().parents[1] / "app"
BASELINE = APP / "src/test/resources/trainpilot-room-v1.sql"
EXPORT = APP / "build/room-schemas/com.repforge.app.data.db.TrainPilotDatabase/1.json"
ARCHIVED = APP / "schemas" / EXPORT.parent.name / EXPORT.name


def structure(statements):
    db = sqlite3.connect(":memory:")
    try:
        # Only the compiler's table/index definitions, never its setup or application data.
        db.execute("PRAGMA foreign_keys=ON")
        for statement in statements:
            if not statement.startswith(("CREATE TABLE ", "CREATE INDEX ", "CREATE UNIQUE INDEX ")):
                raise ValueError("Unexpected Room schema statement")
            db.execute(statement)
        return {name: " ".join(sql.split()) for name, sql in db.execute(
            "SELECT name, sql FROM sqlite_master WHERE name NOT LIKE 'sqlite_%' AND sql IS NOT NULL"
        )}
    finally:
        db.close()


def verify(schema):
    database = schema["database"]
    if schema["formatVersion"] != 1 or database["version"] != 1 or not database["identityHash"]:
        raise ValueError("Unexpected Room schema version or missing identity")
    statements = []
    for entity in database["entities"]:
        table = entity["tableName"]
        statements.append(entity["createSql"].replace("${TABLE_NAME}", table))
        for index in entity.get("indices", []):
            statements.append(index["createSql"].replace("${TABLE_NAME}", table)
                              .replace("${INDEX_NAME}", index["name"]))
    expected = structure(BASELINE.read_text(encoding="utf-8").splitlines())
    actual = structure(statements)
    changed = sorted(name for name in actual.keys() | expected.keys()
                     if actual.get(name) != expected.get(name))
    if changed or database.get("views"):
        raise ValueError(f"Room v1 differs from 1.7.16, review version and migration: {changed}")
    print(f"Room v1 matches the released schema ({len(actual)} tables and indexes).")


def verify_export(schema):
    archived = json.loads(ARCHIVED.read_text(encoding="utf-8"))
    verify(archived)
    verify(schema)
    if schema["database"]["identityHash"] != archived["database"]["identityHash"]:
        raise ValueError("Room v1 identity differs from the archived KSP export")


if __name__ == "__main__":
    verify_export(json.loads(EXPORT.read_text(encoding="utf-8")))
