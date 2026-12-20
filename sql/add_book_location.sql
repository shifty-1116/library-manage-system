-- 图书表添加「馆藏位置」字段（如已存在可跳过 ALTER 步骤）
-- 适用于 SQL Server，数据库：Uni_2_library

USE Uni_2_library;
GO

IF NOT EXISTS (
    SELECT 1
    FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_NAME = N'Books' AND COLUMN_NAME = N'location'
)
BEGIN
    ALTER TABLE Books ADD location NVARCHAR(200) NULL;
    PRINT N'已添加 Books.location 列';
END
ELSE
BEGIN
    PRINT N'Books.location 列已存在，跳过添加';
END
GO

-- 为现有图书填充示例馆藏位置（按 book_no 更新，可按需修改）
UPDATE Books SET location = N'第一书架第一排' WHERE book_no = N'B001' AND (location IS NULL OR LTRIM(RTRIM(location)) = N'');
UPDATE Books SET location = N'第一书架第二排' WHERE book_no = N'B002' AND (location IS NULL OR LTRIM(RTRIM(location)) = N'');
UPDATE Books SET location = N'第一书架第三排' WHERE book_no = N'B003' AND (location IS NULL OR LTRIM(RTRIM(location)) = N'');
UPDATE Books SET location = N'第一书架第四排' WHERE book_no = N'B004' AND (location IS NULL OR LTRIM(RTRIM(location)) = N'');
UPDATE Books SET location = N'第一书架第五排' WHERE book_no = N'B005' AND (location IS NULL OR LTRIM(RTRIM(location)) = N'');
UPDATE Books SET location = N'第二书架第一排' WHERE book_no = N'B006' AND (location IS NULL OR LTRIM(RTRIM(location)) = N'');
GO

-- 验证
SELECT id, book_no, name, location FROM Books ORDER BY id;
GO
