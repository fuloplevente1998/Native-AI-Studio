"""Publish the verified APK/AAB pairs from one trusted TrainPilot signing run."""
import argparse
import hashlib
import json
import os
import re
import shutil
import subprocess
import tempfile
from pathlib import Path


APK_ARTIFACT = "trainpilot-persistent-signed-apk-pair"
AAB_ARTIFACT = "trainpilot-play-internal-aab-pair"
LANGUAGES = ("hu-HU", "de-DE", "en-US", "ro")
NOTES_DIR = Path(__file__).resolve().parents[1] / "docs" / "play-release-notes"


def require(condition, message):
    if not condition:
        raise ValueError(message)


def sha256(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


VERSION_PATTERN = r"([0-9]+\.[0-9]+(?:\.[0-9]+)?)(-(?:test|rc)[0-9]+)?"


def split_version(version):
    """`1.7.5` -> ("1.7.5", ""); `1.7.5-test546` -> ("1.7.5", "-test546"). Only the Play-bound base version has notes."""
    matched = re.fullmatch(VERSION_PATTERN, version)
    require(matched is not None, "Artifact version names differ or are invalid")
    return matched.group(1), matched.group(2) or ""


def release_notes(version):
    version = split_version(version)[0]
    notes = (NOTES_DIR / f"{version}.md").read_text(encoding="utf-8").strip()
    body = "\n".join(f"<{lang}>\n([^<>]+)\n</{lang}>" for lang in LANGUAGES)
    def section(title):
        return rf"### {title}\n\n```text\n{body}\n```"

    matched = re.fullmatch(section("Telefon") + r"\n\n" + section("Wear OS"), notes)
    require(matched is not None, "Expected separate phone/Wear Play notes in the four requested languages")
    for language, description in zip(LANGUAGES * 2, matched.groups(), strict=True):
        description = description.strip()
        require(0 < len(description.encode("utf-16-le")) // 2 <= 500, f"{language} Play note exceeds 500 characters or is empty")
    return notes


def prepare(artifacts, out, repo, source, run_id):
    require(re.fullmatch(r"[a-f0-9]{40}", source), "Invalid source SHA")
    require(re.fullmatch(r"[1-9][0-9]*", run_id), "Invalid signing run ID")
    apk_root = artifacts / APK_ARTIFACT
    aab_root = artifacts / AAB_ARTIFACT
    apk = json.loads((apk_root / "app/build/outputs/apk-verification.json").read_text())
    aab = json.loads((aab_root / "app/build/outputs/play-aab-metadata.json").read_text())
    require(apk["ciCheckout"] == aab["commit"] == source, "Artifact source SHA mismatch")
    require(apk["dataLayerPairIdentityVerified"] is True, "APK pair identity was not verified")
    require(apk["applicationId"] == apk["wear"]["applicationId"] == aab["applicationId"] == "com.TrainPilot.com",
            "Application ID mismatch")
    signer = apk["signerSha256"]
    require(re.fullmatch(r"[a-f0-9]{64}", signer) and signer == apk["wear"]["signerSha256"], "APK signer mismatch")
    version = apk["versionName"]
    split_version(version)
    require(version == apk["wear"]["versionName"] == aab["versionName"], "Artifact version names differ or are invalid")
    phone_code = int(apk["versionCode"])
    wear_code = int(apk["wear"]["versionCode"])
    require(phone_code > 0 and phone_code % 100 == 0 and wear_code == phone_code + 2 and
            phone_code == aab["mobileVersionCode"] and wear_code == aab["wearVersionCode"], "Artifact version codes mismatch")
    notes = release_notes(version)
    files = {}
    for module, platform, prefix, metadata, code in (
        ("app", "phone", "mobile", apk, phone_code),
        ("wear", "wear", "wear", apk["wear"], wear_code),
    ):
        for filename, digest in (
            (apk_root / module / "build/outputs/apk/release" / f"{module}-release.apk", metadata["apkSha256"]),
            (aab_root / module / "build/outputs/bundle/release" / f"{module}-release.aab", aab[f"{prefix}AabSha256"]),
        ):
            require(filename.is_file() and filename.stat().st_size > 0 and sha256(filename) == digest,
                    f"Missing or mismatched {platform} {filename.suffix}")
            name = f"trainpilot-{platform}-{version}-{code}{filename.suffix}"
            shutil.copyfile(filename, out / name)
            files[name] = digest

    tag = f"v{version}-{phone_code // 100}-{source[:12]}"
    test_build = bool(split_version(version)[1])
    title = f"TrainPilot {version} ({phone_code // 100}) · {source[:8]}" + (" · TESZT" if test_build else "")
    asset_notes = "\n".join(f"- `{name}` · SHA-256 `{digest}`" for name, digest in files.items())
    body = (
        f"Külső verzió **{version}** · telefon `{phone_code}` · Wear OS `{wear_code}`\n\n"
        f"[Forrás `{source[:12]}`](https://github.com/{repo}/commit/{source}) · "
        f"[Ellenőrzött build](https://github.com/{repo}/actions/runs/{run_id})\n\n"
        f"## Play Console változásleírás\n\n{notes}\n\n"
        f"## Letöltések és SHA-256\n\n{asset_notes}\n"
    )
    (out / "release.md").write_text(body, encoding="utf-8")
    return tag, title, files


def gh(*arguments, input=None):
    return subprocess.run(["gh", *arguments], input=input, text=True, stdout=subprocess.PIPE, check=True).stdout


def publish(out, repo, source, tag, title, files, test_build=False):
    def releases():
        query = f'.[] | select(.tag_name == "{tag}")'
        return [json.loads(line) for line in gh("api", "--paginate", f"repos/{repo}/releases?per_page=100",
                                                "--jq", query).splitlines() if line]

    def assets(release_id):
        return json.loads(gh("api", f"repos/{repo}/releases/{release_id}/assets?per_page=100"))

    refs = json.loads(gh("api", f"repos/{repo}/git/matching-refs/tags/{tag}"))
    for ref in refs:
        if ref["ref"] == f"refs/tags/{tag}":
            require(ref["object"]["sha"] == source and ref["object"]["type"] == "commit", "Release tag points to another source")

    existing = releases()
    require(len(existing) <= 1, "Duplicate release tag")
    if existing:
        release = existing[0]
    else:
        request = {
            "tag_name": tag,
            "target_commitish": source,
            "name": title,
            "body": (out / "release.md").read_text(encoding="utf-8"),
            "draft": True,
            "prerelease": test_build,
        }
        release = json.loads(gh("api", "--method", "POST", f"repos/{repo}/releases", "--input", "-",
                                input=json.dumps(request)))

    require(release["target_commitish"] == source, "Existing release targets a different source")
    release_id = release["id"]
    uploaded = assets(release_id)
    for asset in uploaded:
        require(asset["name"] in files and asset["state"] == "uploaded" and
                asset["digest"] == "sha256:" + files[asset["name"]], "Existing asset differs from the verified artifact")
    pending = files.keys() - {asset["name"] for asset in uploaded}
    if not release["draft"]:
        require(not pending, "Existing published release is incomplete")
    else:
        for name in sorted(pending):
            upload = f"https://uploads.github.com/repos/{repo}/releases/{release_id}/assets?name={name}"
            asset = json.loads(gh("api", "--method", "POST", upload, "--input", str(out / name),
                                  "-H", "Content-Type: application/octet-stream"))
            require(asset["name"] == name and asset["state"] == "uploaded" and
                    asset["digest"] == "sha256:" + files[name], "Uploaded asset verification failed")
        actual = {asset["name"]: asset["digest"] for asset in assets(release_id) if asset["state"] == "uploaded"}
        require(actual == {name: "sha256:" + digest for name, digest in files.items()}, "Release asset verification failed")
        # A late run can be released without superseding a newer build.
        newer_release = gh("api", f"repos/{repo}/releases?per_page=100", "--paginate", "--jq",
                           f'.[] | select(.draft == false and .prerelease == false and .tag_name != "{tag}") | .target_commitish')
        latest = not test_build and (not newer_release.strip() or gh("api", f"repos/{repo}/git/ref/heads/main", "--jq", ".object.sha").strip() == source)
        published = json.loads(gh("api", "--method", "PATCH", f"repos/{repo}/releases/{release_id}",
                                      "-F", "draft=false", "-f", f"make_latest={str(latest).lower()}"))
        require(published["draft"] is False, "Release is still a draft")
    print(f"https://github.com/{repo}/releases/tag/{tag}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("artifacts", type=Path)
    parser.add_argument("--verify-only", action="store_true", help="Validate local artifacts and notes without publishing")
    args = parser.parse_args()
    repo = os.environ["GITHUB_REPOSITORY"]
    source = os.environ["SIGNING_SOURCE_SHA"]
    with tempfile.TemporaryDirectory() as folder:
        out = Path(folder)
        tag, title, files = prepare(args.artifacts, out, repo, source, os.environ["SIGNING_RUN_ID"])
        if args.verify_only:
            print(f"{tag}: verified {len(files)} release assets and eight Play notes")
        else:
            publish(out, repo, source, tag, title, files, test_build=title.endswith(" · TESZT"))


if __name__ == "__main__":
    main()
