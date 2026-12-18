"""Fill personal info into the development document cover table."""
from docx import Document

doc = Document(r"D:\Fridge\delivery\冰箱管家_开发文档_v2.docx")

# Table 0 is the cover info table (8 rows x 2 cols)
table = doc.tables[0]
info_map = {
    "课程名称": "Android 移动终端应用开发技术 / 移动互联网应用开发实战",
    "项目名称": "冰箱管家（主 App + 伴生看板模块）",
    "姓名": "谢坤",
    "学号": "202405100130",
    "班级": "物联网241",
    "指导教师": "邱景",
    "提交日期": "2026年12月",
}

for row in table.rows:
    label = row.cells[0].text.strip()
    for key, value in info_map.items():
        if key in label:
            # Clear existing content and set new value
            for para in row.cells[1].paragraphs:
                for run in para.runs:
                    run.text = ""
            if row.cells[1].paragraphs:
                row.cells[1].paragraphs[0].text = value
            else:
                row.cells[1].add_paragraph(value)
            print(f"Filled: {label} -> {value}")
            break

doc.save(r"D:\Fridge\delivery\冰箱管家_开发文档_v2.docx")
print("Done!")
