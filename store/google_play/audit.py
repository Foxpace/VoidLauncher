"""Check the bundle produced by Gradle against the permissions reviewed for Play."""

import re
import xml.etree.ElementTree as ET
from pathlib import Path
from zipfile import ZipFile

BUILD = Path(__file__).resolve().parents[2] / "app/build"
PACKAGE = "com.tomasrepcik.voidlauncher"
ANDROID = "{http://schemas.android.com/apk/res/android}"
PERMISSIONS = {"REQUEST_DELETE_PACKAGES"}


def audit():
    manifest = BUILD / "intermediates/bundle_manifest/release"
    root = ET.parse(manifest / "processApplicationManifestReleaseForBundle/AndroidManifest.xml").getroot()
    if root.get("package") != PACKAGE or root.find("application").get(ANDROID + "allowBackup") != "false":
        raise SystemExit("Review the package name and backup settings")
    permissions = {item.get(ANDROID + "name") for item in root.findall("uses-permission")}
    expected = {"android.permission." + name for name in PERMISSIONS}
    expected.add(PACKAGE + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION")
    if permissions != expected:
        raise SystemExit(f"Review permission changes in the Play declarations: {permissions ^ expected}")

    with ZipFile(BUILD / "outputs/bundle/release/app-release.aab") as bundle:
        packed = bundle.read("base/manifest/AndroidManifest.xml")
        if any(name.encode() not in packed for name in permissions):
            raise SystemExit("The AAB and merged release manifest differ")
        libraries = bundle.read("BUNDLE-METADATA/com.android.tools.build.libraries/dependencies.pb")
        if re.search(rb"firebase-analytics|crashlytics|play-services-ads|billingclient", libraries):
            raise SystemExit("Review the new SDKs against Play Data safety and ads declarations")
    print("Release package, backup settings, permissions and SDK checks passed")


if __name__ == "__main__":
    audit()
