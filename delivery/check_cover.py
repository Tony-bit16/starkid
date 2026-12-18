from docx import Document
doc = Document(r"D:\Fridge\delivery\冰箱管家_开发文档_v2.docx")
table = doc.tables[0]
for i, row in enumerate(table.rows):
    c0 = row.cells[0].text.strip()
    c1 = row.cells[1].text.strip()
    print(f"Row {i}: [{repr(c0)}] -> [{repr(c1)}]")
