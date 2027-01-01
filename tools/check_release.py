"""Children's app checks on the release build (run by CI after building; also fine to run locally).

  python -I tools/check_release.py

- The release app asks for no permissions except those listed in store/allowed-permissions.txt (none by default).
- No ads, tracking, Play services or in-app review libraries are in the build (Play Families policy). The one
  exception is Google Analytics for Firebase and the libraries it needs ([ANALYTICS]); the advertising ID library
  stays blocked.
- The bundle is at most 25 MB.
"""
import glob, os, re, subprocess, sys
from pathlib import Path

sys.stdout.reconfigure(encoding="utf-8")
ROOT = Path(__file__).resolve().parent.parent
BLOCKED = re.compile(r"firebase|play-services|com\.google\.android\.gms|com\.google\.android\.play|admob|"
                     r"facebook|appsflyer|adjust|mixpanel|amplitude|segment|crashlytics|sentry|onesignal", re.I)
# Google Analytics for Firebase and what it pulls in. Nothing for ads: play-services-ads-identifier is excluded in
# app/build.gradle.kts, and any line with "ads" in it stays blocked.
# Exact names only: each must be followed by its version (":" or " -> ") or the end of the line.
ANALYTICS = re.compile(r"(com\.google\.firebase:firebase-(analytics|bom|common|common-ktx|components|annotations|"
                       r"encoders|encoders-json|encoders-proto|installations|installations-interop|"
                       r"measurement-connector)|com\.google\.android\.gms:play-services-(measurement|measurement-api|"
                       r"measurement-base|measurement-impl|measurement-sdk|measurement-sdk-api|base|basement|tasks|"
                       r"stats)|org\.jetbrains\.kotlinx:kotlinx-coroutines-play-services)(?=:| |$)")
MAX_MB = 25


def fail(msg):
    print(f"::error::{msg}")
    sys.exit(1)


def aapt2():
    home = os.environ.get("ANDROID_HOME") or os.environ.get("ANDROID_SDK_ROOT")
    if not home:
        lp = ROOT / "local.properties"
        if lp.exists():
            m = re.search(r"sdk\.dir=(.*)", lp.read_text())
            home = m and m.group(1).replace("\\:", ":").replace("\\\\", "\\")
    tools = sorted(glob.glob(os.path.join(home or "", "build-tools", "*", "aapt2*")))
    return tools[-1] if tools else None


def main():
    apk = ROOT / "app/build/outputs/apk/release/app-release.apk"
    if not apk.exists():
        unsigned = ROOT / "app/build/outputs/apk/release/app-release-unsigned.apk"
        apk = unsigned if unsigned.exists() else apk
    if not apk.exists():
        fail("No release APK: run ./gradlew assembleRelease first.")
    tool = aapt2()
    if not tool:
        fail("aapt2 not found (Android SDK build-tools).")
    out = subprocess.run([tool, "dump", "permissions", str(apk)], capture_output=True, text=True, check=True).stdout
    perms = [l.split("name='")[1].split("'")[0] for l in out.splitlines() if "uses-permission" in l and "name='" in l]
    # Android adds this one to every app built for API 33+; it can't be used outside the app itself.
    perms = [p for p in perms if not p.endswith(".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")]
    listed = (ROOT / "store/allowed-permissions.txt").read_text(encoding="utf-8").splitlines()
    allowed = {l.strip() for l in listed if l.strip() and not l.startswith("#")}
    extra = [p for p in perms if p not in allowed]
    if extra:
        fail("The release app asks for permissions it isn't meant to: " + ", ".join(extra) + ". Remove them in "
             "app/src/main/AndroidManifest.xml (tools:node=\"remove\"), or, if the app truly needs one, list it in "
             "store/allowed-permissions.txt and explain it in the privacy policy.")
    print("permissions: " + (", ".join(perms) or "none"))

    gradlew = "gradlew.bat" if os.name == "nt" else "./gradlew"
    r = subprocess.run([str(ROOT / gradlew) if os.name == "nt" else gradlew, "-q", ":app:dependencies",
                        "--configuration", "releaseRuntimeClasspath"], cwd=ROOT, capture_output=True, text=True)
    deps = r.stdout
    # An empty or failed listing would let anything through: fail instead of passing unchecked.
    if r.returncode != 0 or "androidx.compose" not in deps:
        fail("Could not list the release libraries (gradlew :app:dependencies failed), so they were not checked.\n"
             + r.stderr[-1500:])
    bad = sorted({m.group(0) for line in deps.splitlines() if not ANALYTICS.search(line) or "ads" in line
                  for m in BLOCKED.finditer(line)})
    if bad:
        fail("Blocked libraries in the release build: " + ", ".join(bad) + " (ads, tracking and Play services are "
             "not allowed in this children's app).")
    print("libraries: no ads or tracking (Google Analytics for Firebase only)")

    aab = ROOT / "app/build/outputs/bundle/release/app-release.aab"
    if not aab.exists():
        fail("No release bundle: run ./gradlew bundleRelease first, so its size can be checked.")
    mb = aab.stat().st_size / 1e6
    if mb > MAX_MB:
        fail(f"The bundle is {mb:.1f} MB; the limit is {MAX_MB} MB.")
    print(f"bundle: {mb:.1f} MB")


if __name__ == "__main__":
    main()
