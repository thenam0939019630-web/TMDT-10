-- ============================================================================
-- PCGear Store - Phase 8 Non-Destructive Product Image Migration
-- Thay the anh placeholder (placehold.co) cua 30 san pham mau sang anh cuc bo
-- duoc luu tai static/images/products/<sku-lowercase>.jpg.
--
-- An toan & Idempotent:
-- - KHONG DROP, KHONG RESET, KHONG XOA du lieu PCGearDB hay Assignment_1.
-- - Chi cap nhat 30 SKU mau dang dung placeholder hoac chua dung anh cuc bo.
-- ============================================================================
USE PCGearDB;
GO

SET NOCOUNT ON;

;WITH LocalImages(sku, img_url) AS (
    SELECT 'CPU-INT-13400F', N'/images/products/cpu-int-13400f.jpg' UNION ALL
    SELECT 'CPU-INT-14700K', N'/images/products/cpu-int-14700k.jpg' UNION ALL
    SELECT 'CPU-AMD-7600',   N'/images/products/cpu-amd-7600.jpg'   UNION ALL
    SELECT 'CPU-AMD-7800X3D',N'/images/products/cpu-amd-7800x3d.jpg'UNION ALL
    SELECT 'GPU-ASU-4060D',  N'/images/products/gpu-asu-4060d.jpg'  UNION ALL
    SELECT 'GPU-MSI-4070SV', N'/images/products/gpu-msi-4070sv.jpg' UNION ALL
    SELECT 'GPU-GIG-4080SG', N'/images/products/gpu-gig-4080sg.jpg' UNION ALL
    SELECT 'GPU-SAP-7700XT', N'/images/products/gpu-sap-7700xt.jpg' UNION ALL
    SELECT 'MB-ASU-B760MD4', N'/images/products/mb-asu-b760md4.jpg' UNION ALL
    SELECT 'MB-MSI-Z790AM',  N'/images/products/mb-msi-z790am.jpg'  UNION ALL
    SELECT 'MB-GIG-B650MA',  N'/images/products/mb-gig-b650ma.jpg'  UNION ALL
    SELECT 'MB-ASU-B650EF',  N'/images/products/mb-asu-b650ef.jpg'  UNION ALL
    SELECT 'RAM-KIN-16D4',   N'/images/products/ram-kin-16d4.jpg'   UNION ALL
    SELECT 'RAM-COR-32D5',   N'/images/products/ram-cor-32d5.jpg'   UNION ALL
    SELECT 'RAM-GSK-32D5N',  N'/images/products/ram-gsk-32d5n.jpg'  UNION ALL
    SELECT 'SSD-SAM-980P1T', N'/images/products/ssd-sam-980p1t.jpg' UNION ALL
    SELECT 'SSD-WD-850X2T',  N'/images/products/ssd-wd-850x2t.jpg'  UNION ALL
    SELECT 'SSD-KIN-NV2500', N'/images/products/ssd-kin-nv2500.jpg' UNION ALL
    SELECT 'HDD-SEA-2TB',    N'/images/products/hdd-sea-2tb.jpg'    UNION ALL
    SELECT 'HDD-WD-4TB',     N'/images/products/hdd-wd-4tb.jpg'     UNION ALL
    SELECT 'PSU-CM-650B',    N'/images/products/psu-cm-650b.jpg'    UNION ALL
    SELECT 'PSU-COR-RM750E', N'/images/products/psu-cor-rm750e.jpg' UNION ALL
    SELECT 'PSU-SEA-GX850',  N'/images/products/psu-sea-gx850.jpg'  UNION ALL
    SELECT 'CASE-NZX-H5F',   N'/images/products/case-nzx-h5f.jpg'   UNION ALL
    SELECT 'CASE-DC-CH370',  N'/images/products/case-dc-ch370.jpg'  UNION ALL
    SELECT 'CLR-DC-AK400D',  N'/images/products/clr-dc-ak400d.jpg'  UNION ALL
    SELECT 'CLR-TR-PA120SE', N'/images/products/clr-tr-pa120se.jpg' UNION ALL
    SELECT 'CLR-NZX-K240',   N'/images/products/clr-nzx-k240.jpg'   UNION ALL
    SELECT 'ACC-TG-KRYO1G',  N'/images/products/acc-tg-kryo1g.jpg'  UNION ALL
    SELECT 'ACC-COR-AR120',  N'/images/products/acc-cor-ar120.jpg'
)
UPDATE p
SET p.thumbnail_url = li.img_url,
    p.updated_at = SYSDATETIME()
FROM dbo.products p
JOIN LocalImages li ON li.sku = p.sku
WHERE p.thumbnail_url LIKE N'https://placehold.co/%'
   OR p.thumbnail_url IS NULL
   OR p.thumbnail_url = N'';

;WITH LocalImages(sku, img_url) AS (
    SELECT 'CPU-INT-13400F', N'/images/products/cpu-int-13400f.jpg' UNION ALL
    SELECT 'CPU-INT-14700K', N'/images/products/cpu-int-14700k.jpg' UNION ALL
    SELECT 'CPU-AMD-7600',   N'/images/products/cpu-amd-7600.jpg'   UNION ALL
    SELECT 'CPU-AMD-7800X3D',N'/images/products/cpu-amd-7800x3d.jpg'UNION ALL
    SELECT 'GPU-ASU-4060D',  N'/images/products/gpu-asu-4060d.jpg'  UNION ALL
    SELECT 'GPU-MSI-4070SV', N'/images/products/gpu-msi-4070sv.jpg' UNION ALL
    SELECT 'GPU-GIG-4080SG', N'/images/products/gpu-gig-4080sg.jpg' UNION ALL
    SELECT 'GPU-SAP-7700XT', N'/images/products/gpu-sap-7700xt.jpg' UNION ALL
    SELECT 'MB-ASU-B760MD4', N'/images/products/mb-asu-b760md4.jpg' UNION ALL
    SELECT 'MB-MSI-Z790AM',  N'/images/products/mb-msi-z790am.jpg'  UNION ALL
    SELECT 'MB-GIG-B650MA',  N'/images/products/mb-gig-b650ma.jpg'  UNION ALL
    SELECT 'MB-ASU-B650EF',  N'/images/products/mb-asu-b650ef.jpg'  UNION ALL
    SELECT 'RAM-KIN-16D4',   N'/images/products/ram-kin-16d4.jpg'   UNION ALL
    SELECT 'RAM-COR-32D5',   N'/images/products/ram-cor-32d5.jpg'   UNION ALL
    SELECT 'RAM-GSK-32D5N',  N'/images/products/ram-gsk-32d5n.jpg'  UNION ALL
    SELECT 'SSD-SAM-980P1T', N'/images/products/ssd-sam-980p1t.jpg' UNION ALL
    SELECT 'SSD-WD-850X2T',  N'/images/products/ssd-wd-850x2t.jpg'  UNION ALL
    SELECT 'SSD-KIN-NV2500', N'/images/products/ssd-kin-nv2500.jpg' UNION ALL
    SELECT 'HDD-SEA-2TB',    N'/images/products/hdd-sea-2tb.jpg'    UNION ALL
    SELECT 'HDD-WD-4TB',     N'/images/products/hdd-wd-4tb.jpg'     UNION ALL
    SELECT 'PSU-CM-650B',    N'/images/products/psu-cm-650b.jpg'    UNION ALL
    SELECT 'PSU-COR-RM750E', N'/images/products/psu-cor-rm750e.jpg' UNION ALL
    SELECT 'PSU-SEA-GX850',  N'/images/products/psu-sea-gx850.jpg'  UNION ALL
    SELECT 'CASE-NZX-H5F',   N'/images/products/case-nzx-h5f.jpg'   UNION ALL
    SELECT 'CASE-DC-CH370',  N'/images/products/case-dc-ch370.jpg'  UNION ALL
    SELECT 'CLR-DC-AK400D',  N'/images/products/clr-dc-ak400d.jpg'  UNION ALL
    SELECT 'CLR-TR-PA120SE', N'/images/products/clr-tr-pa120se.jpg' UNION ALL
    SELECT 'CLR-NZX-K240',   N'/images/products/clr-nzx-k240.jpg'   UNION ALL
    SELECT 'ACC-TG-KRYO1G',  N'/images/products/acc-tg-kryo1g.jpg'  UNION ALL
    SELECT 'ACC-COR-AR120',  N'/images/products/acc-cor-ar120.jpg'
)
UPDATE pi
SET pi.image_url = li.img_url
FROM dbo.product_images pi
JOIN dbo.products p ON p.id = pi.product_id
JOIN LocalImages li ON li.sku = p.sku
WHERE pi.image_url LIKE N'https://placehold.co/%'
   OR pi.image_url IS NULL
   OR pi.image_url = N'';

SELECT COUNT(*) AS remaining_placeholders
FROM dbo.products
WHERE thumbnail_url LIKE N'https://placehold.co/%';
GO
