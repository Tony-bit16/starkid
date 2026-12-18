"""Inspect the development document template structure."""
from docx import Document

doc = Document(r"C:\Users\谢坤\Desktop\开发文档模板.docx")

print("=== PARAGRAPHS ===")
for i, p in enumerate(doc.paragraphs):
    style = p.style.name if p.style else "None"
    text = p.text[:100] if p.text else ""
    if text.strip() or "Heading" in style or "Title" in style:
        print(f"[{i}] style={style} | {text}")

print("\n=== TABLES ===")
for ti, table in enumerate(doc.tables):
    print(f"\nTable {ti}: {len(table.rows)} rows x {len(table.columns)} cols")
    for ri, row in enumerate(table.rows):
        cells = [cell.text[:30] for cell in row.cells]
        print(f"  Row {ri}: {cells}")
        if ri > 5:
            print(f"  ... ({len(table.rows) - 6} more rows)")
            break

print("\n=== SECTIONS ===")
for si, section in enumerate(doc.sections):
    print(f"Section {si}: width={section.page_width}, height={section.page_height}, "
          f"left_margin={section.left_margin}, top_margin={section.top_margin}")
