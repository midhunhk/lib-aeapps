"""
Release steps run by .github/workflows/release.yml when a version tag is pushed.

    python scripts/release.py check v6.0.0-rc.01 [--notes FILE]
        Fails unless the tag is "v" + aeapps.version and VersionHistory.md has a dated entry
        for that version. Writes the entry to FILE as the release notes, and prints the release
        title, whether it is a pre-release and whether it becomes the latest release. In GitHub
        Actions these are also written to $GITHUB_OUTPUT.

    python scripts/release.py jitpack v6.0.0-rc.01 [--timeout MINUTES]
        Asks JitPack to build the tag and waits for the result. Fails when the build fails,
        when it does not finish in time, or when a module under modules/ was not built.

Run "check" locally before tagging to see the notes the release will get.
Uses only the Python standard library.
"""
import argparse
import io
import json
import os
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
PROPERTIES = os.path.join(ROOT, "gradle.properties")
HISTORY = os.path.join(ROOT, "VersionHistory.md")
MODULES = os.path.join(ROOT, "modules")

JITPACK = "https://jitpack.io"
JITPACK_GROUP = "com/github/midhunhk/lib-aeapps"
JITPACK_API = JITPACK + "/api/builds/com.github.midhunhk/lib-aeapps/"

# 6.0.0, 6.0.0-alpha.01, 6.0.0-beta.02, 6.0.0-rc.01
VERSION = re.compile(r"^(\d+)\.(\d+)\.(\d+)(?:-(alpha|beta|rc)\.(\d{2}))?$")
STAGE_NAMES = {"alpha": "Alpha", "beta": "Beta", "rc": "RC"}

MAJOR = re.compile(r"^##\s+Version\s+(\S+)\s*\((.+?)\)\s*$")
RELEASE = re.compile(r"^####\s+Version\s+([^\s\[]+)\s*\[(.+?)\]\s*$")


class ReleaseError(Exception):
    pass


def library_version():
    with io.open(PROPERTIES, encoding="utf-8") as f:
        for line in f:
            m = re.match(r"^\s*aeapps\.version\s*=\s*(\S+)\s*$", line)
            if m:
                return m.group(1)
    raise ReleaseError("aeapps.version is not set in gradle.properties")


def parse_version(version):
    m = VERSION.match(version)
    if not m:
        raise ReleaseError(
            "%s is not a release version. Use 6.0.0, or 6.0.0-alpha.NN, -beta.NN or -rc.NN "
            "with a two-digit counter (DEVELOPMENT.md section 5.1)" % version)
    return m


def changelog_entry(version):
    """Returns (codename, date, lines) of the VersionHistory.md entry for version."""
    codename = None
    found = None
    lines = []
    with io.open(HISTORY, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\r\n")
            if found is not None:
                if line.startswith("#"):
                    break
                lines.append(line)
                continue
            m = MAJOR.match(line)
            if m:
                codename = m.group(2)
                continue
            m = RELEASE.match(line)
            if m and m.group(1) == version:
                found = m.group(2)
    if found is None:
        raise ReleaseError(
            'VersionHistory.md has no "#### Version %s [Mon YYYY]" entry. Rename the '
            "[Unreleased] entry to this version and date before tagging" % version)
    if found.strip().lower() == "unreleased":
        raise ReleaseError(
            "The VersionHistory.md entry for %s is still marked [Unreleased]; "
            "give it the release month, as in [Jan 2027]" % version)
    while lines and not lines[-1].strip():
        lines.pop()
    while lines and not lines[0].strip():
        lines.pop(0)
    if not lines:
        raise ReleaseError("The VersionHistory.md entry for %s lists no changes" % version)
    return codename, found, lines


def release_title(codename, version):
    m = parse_version(version)
    base = "%s.%s.%s" % m.group(1, 2, 3)
    if m.group(4):
        base += " %s %s" % (STAGE_NAMES[m.group(4)], m.group(5))
    return "%s %s" % (codename, base) if codename else base


def stable_tags():
    try:
        out = subprocess.run(["git", "tag", "--list", "v*"], cwd=ROOT, capture_output=True,
                             text=True, check=True).stdout
    except (OSError, subprocess.CalledProcessError):
        return []
    versions = []
    for tag in out.split():
        m = VERSION.match(tag[1:])
        if m and not m.group(4):
            versions.append(tuple(int(n) for n in m.group(1, 2, 3)))
    return versions


def is_latest(version):
    """A stable release becomes "Latest" unless a newer stable release exists (5.1.x patches
    made after 6.0.0 must not take the label)."""
    m = parse_version(version)
    if m.group(4):
        return False
    mine = tuple(int(n) for n in m.group(1, 2, 3))
    return all(mine >= other for other in stable_tags())


def write_outputs(values):
    path = os.environ.get("GITHUB_OUTPUT")
    if path:
        with io.open(path, "a", encoding="utf-8") as f:
            for key, value in values.items():
                f.write("%s=%s\n" % (key, value))


def check(tag, notes_path):
    if not tag.startswith("v"):
        raise ReleaseError('The tag %s must start with "v"' % tag)
    version = tag[1:]
    expected = library_version()
    if version != expected:
        raise ReleaseError(
            "The tag %s does not match aeapps.version %s in gradle.properties. Delete the tag "
            "(git push origin :refs/tags/%s), fix the version or the tag, and push the tag again"
            % (tag, expected, tag))
    m = parse_version(version)
    codename, date, lines = changelog_entry(version)
    values = {
        "version": version,
        "title": release_title(codename, version),
        "prerelease": "true" if m.group(4) else "false",
        "latest": "true" if is_latest(version) else "false",
    }
    if notes_path:
        with io.open(notes_path, "w", encoding="utf-8", newline="\n") as f:
            f.write("## Changelog\n\n" + "\n".join(lines) + "\n")
    write_outputs(values)
    for key, value in values.items():
        print("%s: %s" % (key, value))
    print("notes: %d lines from the %s entry dated %s" % (len(lines), version, date))


def get_json(url):
    request = urllib.request.Request(url, headers={"User-Agent": "lib-aeapps-release"})
    with urllib.request.urlopen(request, timeout=60) as response:
        return json.loads(response.read().decode("utf-8"))


def request_build(tag):
    """JitPack builds a tag the first time one of its files is requested. The request may be
    held open while the build runs, so a timeout here is expected and ignored."""
    url = "%s/%s/%s/build.log" % (JITPACK, JITPACK_GROUP, tag)
    request = urllib.request.Request(url, headers={"User-Agent": "lib-aeapps-release"})
    try:
        with urllib.request.urlopen(request, timeout=30) as response:
            response.read(1)
    except (urllib.error.URLError, OSError):
        pass


def expected_modules():
    return sorted(name for name in os.listdir(MODULES)
                  if os.path.isfile(os.path.join(MODULES, name, "build.gradle.kts")))


def jitpack(tag, timeout_minutes):
    log_url = "%s/%s/%s/build.log" % (JITPACK, JITPACK_GROUP, tag)
    print("Requesting the JitPack build of %s" % tag)
    request_build(tag)
    deadline = time.time() + timeout_minutes * 60
    status = None
    while True:
        try:
            build = get_json(JITPACK_API + tag)
        except (urllib.error.URLError, OSError, ValueError) as e:
            print("JitPack did not answer (%s); trying again" % e)
            build = {}
        status = str(build.get("status", "")).lower()
        if status == "ok":
            break
        # Anything else ("none", or a building state) means wait
        if "error" in status or "fail" in status:
            raise ReleaseError("The JitPack build of %s failed (status %s). Read the log: %s"
                               % (tag, build.get("status"), log_url))
        if time.time() > deadline:
            raise ReleaseError("The JitPack build of %s did not finish in %d minutes (status %s). "
                               "Read the log: %s" % (tag, timeout_minutes, status or "unknown",
                                                     log_url))
        if status == "none":
            request_build(tag)
        time.sleep(30)
    built = sorted(build.get("modules") or [])
    missing = [name for name in expected_modules() if name not in built]
    print("JitPack built %d modules: %s" % (len(built), ", ".join(built)))
    print("Log: %s" % log_url)
    if missing:
        raise ReleaseError("JitPack did not build: %s. Read the log: %s"
                           % (", ".join(missing), log_url))


def main():
    parser = argparse.ArgumentParser(description=__doc__,
                                     formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    check_parser = commands.add_parser("check", help="check the tag and write the release notes")
    check_parser.add_argument("tag")
    check_parser.add_argument("--notes", help="file to write the release notes to")
    jitpack_parser = commands.add_parser("jitpack", help="build the tag on JitPack and wait")
    jitpack_parser.add_argument("tag")
    jitpack_parser.add_argument("--timeout", type=int, default=30, help="minutes to wait")
    args = parser.parse_args()
    try:
        if args.command == "check":
            check(args.tag, args.notes)
        else:
            jitpack(args.tag, args.timeout)
    except ReleaseError as e:
        if os.environ.get("GITHUB_ACTIONS"):
            print("::error::%s" % e)
        else:
            print("error: %s" % e, file=sys.stderr)
        sys.exit(1)


if __name__ == "__main__":
    main()
