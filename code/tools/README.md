# tools

## sql_to_drawio.py — sinh ERD draw.io từ script SQL Server

Đọc các khối `CREATE TABLE` / `ALTER TABLE ... ADD` trong file DDL SQL Server và xuất ra file `.drawio` (XML không nén) để mở bằng draw.io / diagrams.net.

```bash
# mặc định: đọc code/sqlBshoes.sql -> ghi doc/erd_generated_from_sql.drawio
python code/tools/sql_to_drawio.py

# chỉ định file vào/ra
python code/tools/sql_to_drawio.py --sql path/to/schema.sql --out path/to/erd.drawio
```

Chỉ cần Python 3, không cài thêm thư viện. Khi chạy xong, script in ra số bảng, số cột và số quan hệ, ví dụ:
`24 tables, 262 columns, 37 relationships (37 edges drawn) -> ...`.
Cảnh báo (FK trỏ tới bảng không có trong script, v.v.) được in ra stderr với tiền tố `WARN:`.

### Kết quả
- Mỗi bảng là một shape *Table* (giống Entity Relation > Table của draw.io). Header màu xanh `#12A96B`, font Arial, giống `doc/erd_thuc_the_chuc_nang.drawio`.
- Mỗi cột là một dòng gồm `PK` / `FK` / `UQ` | tên cột | kiểu dữ liệu. Cột PK có nền xanh nhạt và tên in đậm, gạch chân. Cột FK có chữ màu đỏ `#F25B6A`. Hậu tố `NN` nghĩa là NOT NULL.
- Mỗi FK là một đường ERD (`entityRelationEdgeStyle`) nối từ dòng cột FK sang dòng cột được tham chiếu:
  - phía bảng con: `ERmany`, hoặc `ERzeroToOne` nếu cột FK cũng là PK/UNIQUE (quan hệ 1-1);
  - phía bảng cha: `ERmandOne` nếu cột FK là NOT NULL, ngược lại là `ERzeroToOne`.
- Bố cục: bảng được gom theo nhóm liên thông. Trong mỗi nhóm, bảng được xếp thành từng cột theo độ sâu phụ thuộc FK: bảng cha ở bên trái, bảng con ở bên phải. Cột nào cao quá ~1500px thì tự xuống cột mới. Các bảng không có quan hệ nào nằm ở cuối, bên phải.

### Cú pháp hỗ trợ
- Tên dạng `[x]`, `"x"`, `dbo.x`, `db.dbo.x`; comment `--` và `/* */` (kể cả lồng nhau); dấu phân cách `GO` và `;`.
- `IDENTITY(1,1)`, `NVARCHAR(MAX)`, `DECIMAL(18,2)`, `DEFAULT (...)` có ngoặc lồng, chuỗi chứa `(`, `,`, `''`.
- Ràng buộc trên từng cột: `PRIMARY KEY`, `UNIQUE`, `NOT NULL`, `[CONSTRAINT x] [FOREIGN KEY] REFERENCES t(c)`.
- Ràng buộc cấp bảng: `[CONSTRAINT x] PRIMARY KEY [CLUSTERED] (...)`, `UNIQUE (...)`, `FOREIGN KEY (...) REFERENCES t(...) [ON DELETE/UPDATE ...]`, FK nhiều cột.
- `ALTER TABLE t [WITH CHECK|NOCHECK] ADD CONSTRAINT ... FOREIGN KEY/PRIMARY KEY/UNIQUE ...` và `ALTER TABLE t ADD <cột mới>`.
- Cột tính toán (`col AS (...)`) hiển thị với kiểu `computed`.
- Bỏ qua: `INSERT`, `VIEW`, `FUNCTION`, `PROCEDURE`, bảng tạm `#tmp`, biến bảng, ràng buộc `CHECK` / `DEFAULT` / `INDEX`.

### Chưa hỗ trợ
- `ALTER TABLE ... DROP COLUMN/CONSTRAINT`, `ALTER COLUMN` (bị bỏ qua, nên sơ đồ vẫn giữ trạng thái trước khi drop). `DROP TABLE` cũng bị bỏ qua, nhưng nếu `CREATE TABLE` lại cùng tên thì định nghĩa mới sẽ ghi đè.
- `CREATE TABLE` sinh bằng SQL động (`EXEC('...')`) hoặc nằm trong chuỗi.
- Với FK nhiều cột, đường nối chỉ gắn vào dòng của cột đầu tiên.
- Kiểu dữ liệu do người dùng định nghĩa có tham số lạ, ví dụ `xml(schema_collection)`. Kiểu tên vẫn được đọc, chỉ phần tham số bị bỏ.
