from docx import Document

doc = Document(r"D:\Fridge\delivery\冰箱管家_开发文档_v2.docx")
table = doc.tables[0]

# Row 2: 姓名, Row 3: 学号, Row 4: 班级, Row 5: 指导教师
fills = {
    2: "谢坤",
    3: "202405100130",
    4: "物联网241",
    5: "邱景",
}

for row_idx, value in fills.items():
    cell = table.rows[row_idx].cells[1]
    for para in cell.paragraphs:
        for run in para.runs:
            run.text = ""
    if cell.paragraphs:
        cell.paragraphs[0].text = value
    else:
        cell.add_paragraph(value)
    print(f"Row {row_idx}: set to '{value}'")

doc.save(r"D:\Fridge\delivery\冰箱管家_开发文档_v2.docx")
print("Saved!")
