"""Pack the two course submission ZIPs: base edition (main app) and enhanced edition (main app + dashboard)."""
import zipfile
import os

BASE = r"D:\Fridge"
OUT_DIR = os.path.join(BASE, "delivery", "submission")
SUBMISSION_VIDEO_DIR = OUT_DIR
os.makedirs(OUT_DIR, exist_ok=True)

DESKTOP = os.path.join(os.path.expanduser("~"), "Desktop")

# === Common files for both packages ===
common_docs = {
    "开发文档/冰箱管家_开发文档.docx": os.path.join(BASE, "delivery", "冰箱管家_开发文档_v2.docx"),
    "开发文档/冰箱管家_开发文档.pdf": os.path.join(BASE, "delivery", "冰箱管家_开发文档.pdf"),
    "开发文档/冰箱管家_代码问答卷.docx": os.path.join(BASE, "delivery", "冰箱管家_代码问答卷.docx"),
    "PPT/冰箱管家_答辩PPT.pptx": os.path.join(BASE, "delivery", "冰箱管家_答辩PPT.pptx"),
    "开发文档/GIT_LOG_APPENDIX.md": os.path.join(BASE, "delivery", "GIT_LOG_APPENDIX.md"),
}


def first_existing(candidates):
    for path in candidates:
        if os.path.exists(path):
            return path
    return candidates[0]


# User-recorded demo videos. Prefer the copies kept in delivery/submission, then Desktop, then the old auto recordings.
main_video = first_existing([
    os.path.join(SUBMISSION_VIDEO_DIR, "_newvideo_冰箱管家_主App_谢坤_202405100130.zip.mp4"),
    os.path.join(DESKTOP, "主app.mp4"),
    os.path.join(BASE, "screenshots", "demo_main.mp4"),
])
dash_video = first_existing([
    os.path.join(SUBMISSION_VIDEO_DIR, "_newvideo_冰箱管家_伴生看板_谢坤_202405100130.zip.mp4"),
    os.path.join(DESKTOP, "数据看板.mp4"),
    os.path.join(BASE, "screenshots", "demo_dashboard.mp4"),
])

# Detailed design docs (Markdown copies inside 开发文档/docs/)
common_docs_extra = {}
docs_dir = os.path.join(BASE, "docs")
if os.path.isdir(docs_dir):
    for fname in sorted(os.listdir(docs_dir)):
        fpath = os.path.join(docs_dir, fname)
        if os.path.isfile(fpath):
            common_docs_extra[f"开发文档/docs/{fname}"] = fpath

main_apk = os.path.join(BASE, "delivery", "pack", "apk", "refrigerator_main-release.apk")
dash_apk = os.path.join(BASE, "delivery", "pack", "apk", "dashboard_module-release.apk")

# Base edition: main app only (main APK + main video)
base_files = {
    **common_docs,
    **common_docs_extra,
    "录屏演示/demo_main.mp4": main_video,
    "APK/refrigerator_main-release.apk": main_apk,
}

# Enhanced edition: main app + dashboard (both APKs + both videos)
enhanced_files = {
    **common_docs,
    **common_docs_extra,
    "录屏演示/demo_main.mp4": main_video,
    "录屏演示/demo_dashboard.mp4": dash_video,
    "APK/refrigerator_main-release.apk": main_apk,
    "APK/dashboard_module-release.apk": dash_apk,
}

# Source code exclusions: build artifacts, machine-local files, keys, logs, screenshots and delivery bundles.
SOURCE_EXCLUDES = {
    "build", ".gradle", ".gradle-user-home", ".android-user-home",
    "node_modules", ".git", "screenshots", "delivery",
    "__pycache__", ".idea", ".vscode", ".kotlin", ".ssh", ".local",
}
SOURCE_EXCLUDE_EXT = {
    ".apk", ".aab", ".mp4", ".mp3", ".png", ".jpg", ".jpeg", ".gif", ".ico",
    ".db", ".sqlite", ".jks", ".keystore", ".hprof", ".log",
}
SOURCE_EXCLUDE_FILES = {"local.properties"}


def add_source_tree(zipf, src_root, arc_prefix="源代码/Fridge", extra_root_excludes=(), base_edition=False):
    """Add source tree to zip, excluding build artifacts and sensitive local files."""
    for dirpath, dirnames, filenames in os.walk(src_root):
        rel_dir = os.path.relpath(dirpath, src_root)
        at_root = rel_dir == "."
        kept = []
        for d in dirnames:
            if d in SOURCE_EXCLUDES:
                continue
            if d.startswith(".dsh-office-"):
                continue
            if at_root and d in extra_root_excludes:
                continue
            kept.append(d)
        dirnames[:] = kept
        for fname in filenames:
            fpath = os.path.join(dirpath, fname)
            if fname in SOURCE_EXCLUDE_FILES:
                continue
            ext = os.path.splitext(fname)[1].lower()
            if ext in SOURCE_EXCLUDE_EXT:
                continue
            if os.path.getsize(fpath) > 5 * 1024 * 1024:
                continue
            arcname = os.path.join(arc_prefix, os.path.relpath(fpath, src_root))
            if base_edition and os.path.relpath(fpath, src_root) == "settings.gradle.kts":
                # Base edition ships without the dashboard module, so drop its include entry.
                with open(fpath, "r", encoding="utf-8") as f:
                    lines = f.readlines()
                lines = [line for line in lines if ":dashboard_module" not in line]
                lines.insert(1, "// 基础版提交仅包含主 App 与共享 core 模块；伴生看板见增强版提交包。\n")
                zipf.writestr(arcname, "".join(lines).encode("utf-8"))
                continue
            zipf.write(fpath, arcname)


def build_zip(name, files, base_edition=False):
    path = os.path.join(OUT_DIR, name)
    print(f"\n=== Building {name} ===")
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as zf:
        for arcname, fpath in files.items():
            if os.path.exists(fpath):
                zf.write(fpath, arcname)
                print(f"  + {arcname} ({os.path.getsize(fpath)//1024}KB)")
            else:
                print(f"  ! MISSING: {fpath}")
        print("  Adding source tree...")
        if base_edition:
            add_source_tree(zf, BASE, base_edition=True, extra_root_excludes=("dashboard_module",))
        else:
            add_source_tree(zf, BASE)
    print(f"  Size: {os.path.getsize(path) / 1024 / 1024:.1f} MB, entries: {len(zipfile.ZipFile(path).namelist())}")
    return path


build_zip("冰箱管家_基础版_谢坤_202405100130.zip", base_files, base_edition=True)
build_zip("冰箱管家_增强版_谢坤_202405100130.zip", enhanced_files)

print("\n=== DONE ===")
