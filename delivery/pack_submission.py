"""Pack two submission ZIPs: main app and dashboard module."""
import zipfile
import os
import shutil

BASE = r"D:\Fridge"
OUT_DIR = os.path.join(BASE, "delivery", "submission")
os.makedirs(OUT_DIR, exist_ok=True)

DESKTOP = os.path.join(os.path.expanduser("~"), "Desktop")

# === Common files for both packages ===
common_docs = {
    "开发文档/冰箱管家_开发文档.docx": os.path.join(BASE, "delivery", "冰箱管家_开发文档_v2.docx"),
    "开发文档/冰箱管家_开发文档.pdf": os.path.join(BASE, "delivery", "冰箱管家_开发文档.pdf"),
    "开发文档/冰箱管家_代码问答卷.docx": os.path.join(BASE, "delivery", "冰箱管家_代码问答卷.docx"),
    "PPT/冰箱管家_答辩PPT.pptx": os.path.join(BASE, "delivery", "冰箱管家_答辩PPT.pptx"),
}

# User-recorded demo videos on Desktop (fallback to old auto recordings)
main_video = os.path.join(DESKTOP, "主app.mp4")
if not os.path.exists(main_video):
    main_video = os.path.join(BASE, "screenshots", "demo_main.mp4")
dash_video = os.path.join(DESKTOP, "数据看板.mp4")
if not os.path.exists(dash_video):
    dash_video = os.path.join(BASE, "screenshots", "demo_dashboard.mp4")

# === Main App package ===
main_files = {
    **common_docs,
    "录屏演示/demo_main.mp4": main_video,
    "APK/refrigerator_main-release.apk": os.path.join(BASE, "delivery", "pack", "apk", "refrigerator_main-release.apk"),
}

# Add source code (exclude build artifacts, .gradle, etc.)
SOURCE_EXCLUDES = {
    "build", ".gradle", ".gradle-user-home", ".android-user-home",
    "node_modules", ".git", "screenshots", "delivery",
    "__pycache__", ".idea", ".vscode",
}

def add_source_tree(zipf, src_root, arc_prefix="源代码"):
    """Add source tree to zip, excluding build artifacts."""
    for dirpath, dirnames, filenames in os.walk(src_root):
        # Filter out excluded directories
        dirnames[:] = [d for d in dirnames if d not in SOURCE_EXCLUDES]
        for fname in filenames:
            fpath = os.path.join(dirpath, fname)
            # Skip binary/large files
            ext = os.path.splitext(fname)[1].lower()
            if ext in {".apk", ".mp4", ".png", ".jpg", ".jpeg", ".gif", ".ico", ".db", ".sqlite"}:
                continue
            if os.path.getsize(fpath) > 5 * 1024 * 1024:  # skip >5MB
                continue
            arcname = os.path.join(arc_prefix, os.path.relpath(fpath, src_root))
            zipf.write(fpath, arcname)

# Also add key docs from docs/ folder
docs_dir = os.path.join(BASE, "docs")
if os.path.isdir(docs_dir):
    for fname in os.listdir(docs_dir):
        fpath = os.path.join(docs_dir, fname)
        if os.path.isfile(fpath):
            main_files[f"开发文档/docs/{fname}"] = fpath

# Git log appendix
git_log = os.path.join(BASE, "delivery", "GIT_LOG_APPENDIX.md")
if os.path.exists(git_log):
    main_files["开发文档/GIT_LOG_APPENDIX.md"] = git_log

# Create main app ZIP
main_zip_path = os.path.join(OUT_DIR, "冰箱管家_主App_谢坤_202405100130.zip")
with zipfile.ZipFile(main_zip_path, "w", zipfile.ZIP_DEFLATED) as zf:
    for arcname, fpath in main_files.items():
        if os.path.exists(fpath):
            zf.write(fpath, arcname)
            print(f"  + {arcname} ({os.path.getsize(fpath)//1024}KB)")
        else:
            print(f"  ! MISSING: {fpath}")
    # Add source code
    print("  Adding source tree...")
    add_source_tree(zf, BASE, "源代码/Fridge")

print(f"\nMain App ZIP: {main_zip_path}")
print(f"  Size: {os.path.getsize(main_zip_path) / 1024 / 1024:.1f} MB")

# === Dashboard package ===
dash_files = {
    **common_docs,
    "录屏演示/demo_dashboard.mp4": dash_video,
    "APK/dashboard_module-release.apk": os.path.join(BASE, "delivery", "pack", "apk", "dashboard_module-release.apk"),
}

# Same source and docs
for k, v in list(main_files.items()):
    if k.startswith("开发文档/") or k == "开发文档/GIT_LOG_APPENDIX.md":
        dash_files[k] = v

dash_zip_path = os.path.join(OUT_DIR, "冰箱管家_伴生看板_谢坤_202405100130.zip")
with zipfile.ZipFile(dash_zip_path, "w", zipfile.ZIP_DEFLATED) as zf:
    for arcname, fpath in dash_files.items():
        if os.path.exists(fpath):
            zf.write(fpath, arcname)
            print(f"  + {arcname} ({os.path.getsize(fpath)//1024}KB)")
        else:
            print(f"  ! MISSING: {fpath}")
    print("  Adding source tree...")
    add_source_tree(zf, BASE, "源代码/Fridge")

print(f"\nDashboard ZIP: {dash_zip_path}")
print(f"  Size: {os.path.getsize(dash_zip_path) / 1024 / 1024:.1f} MB")

print("\n=== DONE ===")
