"""Contract tests for the CI comparison, using the APK baseline as fixture input."""
import json
import unittest
from verify_room_v1 import ARCHIVED, BASELINE, verify, verify_export


def fixture():
    entities = {}
    for sql in BASELINE.read_text(encoding="utf-8").splitlines():
        fields = sql.split("`")
        if sql.startswith("CREATE TABLE "):
            name = fields[1]
            entities[name] = dict(tableName=name, createSql=sql.replace(name, "${TABLE_NAME}", 1), indices=[])
        else:
            name, table = fields[1], fields[3]
            entities[table]["indices"].append(dict(name=name, createSql=sql.replace(
                f"ON `{table}`", "ON `${TABLE_NAME}`")))
    return dict(formatVersion=1, database=dict(version=1, identityHash="test", entities=list(entities.values())))


class SchemaComparisonTest(unittest.TestCase):
    def test_release_structure(self):
        schema = fixture()
        schema["database"]["entities"].reverse()
        verify(schema)

    def test_export_identity_matters_even_with_unchanged_sql(self):
        schema = json.loads(ARCHIVED.read_text(encoding="utf-8"))
        verify_export(schema)
        schema["database"]["identityHash"] = "changed"
        with self.assertRaisesRegex(ValueError, "identity differs"):
            verify_export(schema)

    def test_removed_index(self):
        schema = fixture()
        schema["database"]["entities"][0]["indices"].pop()
        with self.assertRaisesRegex(ValueError, "index_programs_sortOrder"):
            verify(schema)

    def test_column_change(self):
        schema = fixture()
        entity = schema["database"]["entities"][0]
        entity["createSql"] = entity["createSql"].replace("`nameHu` TEXT", "`nameHu` INTEGER")
        with self.assertRaisesRegex(ValueError, "programs"):
            verify(schema)

    def test_changed_version(self):
        schema = fixture()
        schema["database"]["version"] = 2
        with self.assertRaisesRegex(ValueError, "version"):
            verify(schema)


if __name__ == "__main__":
    unittest.main()
