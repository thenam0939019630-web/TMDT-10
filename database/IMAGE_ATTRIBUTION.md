# Nguồn Ảnh & Bản Quyền Hình Ảnh — PCGear Store

Toàn bộ ảnh sản phẩm và nhận diện thương hiệu của **PCGear Store** được lưu trữ cục bộ tại `E-CommercePlatform/src/main/resources/static/images/` (không còn phụ thuộc placeholder ngoài hay hotlink bên thứ ba).

> **Ghi chú nghiệm thu đồ án (đã được chủ dự án xác nhận ngày 28/12/2026):** Do nhiều mã linh kiện thương mại đời mới (2023–2024) không có ảnh chụp đúng từng SKU theo giấy phép mở trên Wikimedia Commons và hạn mức tạo ảnh AI đạt giới hạn sau 16 ảnh, bộ ảnh cục bộ gồm **16 ảnh minh họa studio tạo bằng AI** và **14 ảnh linh kiện thực tế có giấy phép Creative Commons từ Wikimedia Commons** (đã thay các ảnh lệch rõ rệt sang ảnh đúng chủng loại/thương hiệu). Tất cả ảnh đã được tối ưu hóa kích thước bằng công cụ `sips` trên macOS và đổi tên theo mã SKU viết thường.

## 1. Nhận diện thương hiệu (`static/images/brand/`)

| Tập tin | Mô tả | Nguồn & Giấy phép |
| --- | --- | --- |
| `pcgear-logo.svg` | Logo vector chính thức & Favicon của PCGear Store | Thiết kế SVG gốc cho dự án PCGear Store (nội bộ, không phụ thuộc tài nguyên ngoài) |
| `hero-pcgear-rig.jpg` | Ảnh banner dàn PC Gaming tùy biến trang chủ | Wikimedia Commons — [File:Ricer gaming PC with CPU watercooler.jpg](https://commons.wikimedia.org/wiki/File:Ricer_gaming_PC_with_CPU_watercooler.jpg), tác giả: Benlisquare, giấy phép [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) (đã giảm kích thước bằng `sips`) |

## 2. Ảnh minh họa studio tạo bằng AI (16 sản phẩm)

- **Công cụ & mô hình tạo ảnh:** Subagent tạo ảnh tích hợp (`image-generator`, model `gemini-nano-banana-3`), tạo ngày **28/12/2026** riêng cho đồ án PCGear Store, sau đó nén JPEG tối ưu kích thước (tối đa 800px) bằng `sips`.
- **Phạm vi sử dụng:** Ảnh minh họa sản phẩm theo từng loại linh kiện phục vụ giao diện đồ án học thuật, không tuyên bố là ảnh chụp thương mại của nhà sản xuất.

1. `cpu-int-13400f.jpg` — Minh họa CPU LGA1700 (`CPU-INT-13400F`)
2. `cpu-int-14700k.jpg` — Minh họa CPU LGA1700 cao cấp (`CPU-INT-14700K`)
3. `gpu-asu-4060d.jpg` — Minh họa VGA 2 quạt đen (`GPU-ASU-4060D`)
4. `gpu-gig-4080sg.jpg` — Minh họa VGA 3 quạt cao cấp (`GPU-GIG-4080SG`)
5. `gpu-sap-7700xt.jpg` — Minh họa VGA 2 quạt viền đỏ (`GPU-SAP-7700XT`)
6. `mb-asu-b760md4.jpg` — Minh họa Mainboard Micro-ATX (`MB-ASU-B760MD4`)
7. `mb-msi-z790am.jpg` — Minh họa Mainboard ATX bạc/đen (`MB-MSI-Z790AM`)
8. `mb-gig-b650ma.jpg` — Minh họa Mainboard Micro-ATX tối màu (`MB-GIG-B650MA`)
9. `ram-kin-16d4.jpg` — Minh họa kit 2 thanh RAM DDR4 đen (`RAM-KIN-16D4`)
10. `ram-cor-32d5.jpg` — Minh họa kit 2 thanh RAM DDR5 nhôm đen (`RAM-COR-32D5`)
11. `ram-gsk-32d5n.jpg` — Minh họa kit 2 thanh RAM DDR5 LED RGB (`RAM-GSK-32D5N`)
12. `hdd-sea-2tb.jpg` — Minh họa ổ cứng HDD 3.5" (`HDD-SEA-2TB`)
13. `hdd-wd-4tb.jpg` — Minh họa ổ cứng HDD 3.5" viền xanh (`HDD-WD-4TB`)
14. `psu-cm-650b.jpg` — Minh họa nguồn ATX 650W (`PSU-CM-650B`)
15. `case-nzx-h5f.jpg` — Minh họa vỏ Case Mid Tower mặt lưới kính cường lực (`CASE-NZX-H5F`)
16. `clr-dc-ak400d.jpg` — Minh họa tản nhiệt khí hiển thị nhiệt độ (`CLR-DC-AK400D`)

## 3. Ảnh linh kiện thực tế có giấy phép Creative Commons từ Wikimedia Commons (14 sản phẩm)

Tất cả ảnh dưới đây đều được tải qua MediaWiki API từ Wikimedia Commons, kiểm tra giấy phép Creative Commons trước khi tải, đổi tên theo SKU và nén tối ưu kích thước bằng `sips`.

| Tập tin | SKU sử dụng | Tệp nguồn Wikimedia Commons | Tác giả | Giấy phép | Ghi chú đối khớp |
| --- | --- | --- | --- | --- | --- |
| `cpu-amd-7600.jpg` | `CPU-AMD-7600` (Ryzen 5 7600 AM5) | [File:AMD Ryzen 9 9950X.jpg](https://commons.wikimedia.org/wiki/File:AMD_Ryzen_9_9950X.jpg) | 4300streetcar | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | Ảnh CPU AMD Ryzen chuẩn Socket AM5 (minh họa cùng nền tảng AM5) |
| `cpu-amd-7800x3d.jpg` | `CPU-AMD-7800X3D` (Ryzen 7 7800X3D) | [File:AMD Ryzen 7 5800X3D.jpg](https://commons.wikimedia.org/wiki/File:AMD_Ryzen_7_5800X3D.jpg) | Phiarc | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Ảnh minh họa dòng AMD Ryzen 7 X3D |
| `gpu-msi-4070sv.jpg` | `GPU-MSI-4070SV` (MSI RTX 4070 Super Ventus) | [File:MSI GeForce RTX 3070 VENTUS 3X OC.jpg](https://commons.wikimedia.org/wiki/File:MSI_GeForce_RTX_3070_VENTUS_3X_OC.jpg) | TheStriker | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | Ảnh minh họa cùng dòng MSI GeForce RTX Ventus đen |
| `mb-asu-b650ef.jpg` | `MB-ASU-B650EF` (ASUS ROG Strix B650E-F) | [File:Asus-ROG-Strix-Z390-F-Gaming-Motherboard 20201120 DSC6025.jpg](https://commons.wikimedia.org/wiki/File:Asus-ROG-Strix-Z390-F-Gaming-Motherboard_20201120_DSC6025.jpg) | PantheraLeo1359531 | [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/) | Ảnh minh họa cùng dòng ASUS ROG Strix ATX |
| `ssd-sam-980p1t.jpg` | `SSD-SAM-980P1T` (Samsung 980 PRO 1TB) | [File:SAMSUNG M.2 NVMe SSD 990 PRO 4TB.jpg](https://commons.wikimedia.org/wiki/File:SAMSUNG_M.2_NVMe_SSD_990_PRO_4TB.jpg) | Dinkun Chen | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Ảnh minh họa cùng dòng Samsung M.2 NVMe PRO |
| `ssd-wd-850x2t.jpg` | `SSD-WD-850X2T` (WD Black SN850X 2TB) | [File:WesterDigital-Black-NVMe-SSD.jpg](https://commons.wikimedia.org/wiki/File:WesterDigital-Black-NVMe-SSD.jpg) | Kent Madsen | [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0/) | Ảnh minh họa cùng dòng WD Black NVMe |
| `ssd-kin-nv2500.jpg` | `SSD-KIN-NV2500` (Kingston NV2 500GB) | [File:2023 Dysk SSD Kingston NV2 2TB.jpg](https://commons.wikimedia.org/wiki/File:2023_Dysk_SSD_Kingston_NV2_2TB.jpg) | Jacek Halicki | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Đúng dòng Kingston NV2 M.2 NVMe (khác dung lượng tem) |
| `psu-cor-rm750e.jpg` | `PSU-COR-RM750E` (Corsair RM750e 750W) | [File:Full modular ATX power supply unit.jpg](https://commons.wikimedia.org/wiki/File:Full_modular_ATX_power_supply_unit.jpg) | Project Kei | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Ảnh minh họa nguồn ATX Full Modular |
| `psu-sea-gx850.jpg` | `PSU-SEA-GX850` (Seasonic Focus GX-850) | [File:ATX Computer power supply unit.jpg](https://commons.wikimedia.org/wiki/File:ATX_Computer_power_supply_unit.jpg) | Dmitry Makeev | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Ảnh minh họa nguồn máy tính ATX |
| `case-dc-ch370.jpg` | `CASE-DC-CH370` (DeepCool CH370) | [File:ATX computer case - left - 2018-05-18.jpg](https://commons.wikimedia.org/wiki/File:ATX_computer_case_-_left_-_2018-05-18.jpg) | Bretwa | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Ảnh minh họa vỏ case PC |
| `clr-tr-pa120se.jpg` | `CLR-TR-PA120SE` (Thermalright PA120 SE) | [File:CPU-cooler-08 hg.jpg](https://commons.wikimedia.org/wiki/File:CPU-cooler-08_hg.jpg) | Hannes Grobe | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Ảnh minh họa tản nhiệt khí ống đồng |
| `clr-nzx-k240.jpg` | `CLR-NZX-K240` (NZXT Kraken 240 AIO) | [File:Corsair H100i 240mm CPU cooler. On MSI Z590 Torpedo motherboard. (51987363353).jpg](https://commons.wikimedia.org/wiki/File:Corsair_H100i_240mm_CPU_cooler._On_MSI_Z590_Torpedo_motherboard._(51987363353).jpg) | Chi Ho Chan | [CC BY 2.0](https://creativecommons.org/licenses/by/2.0/) | Ảnh minh họa tản nhiệt nước AIO 240mm |
| `acc-tg-kryo1g.jpg` | `ACC-TG-KRYO1G` (Thermal Grizzly Kryonaut 1g) | [File:2023 Thermal Grizzly Kryonaut.jpg](https://commons.wikimedia.org/wiki/File:2023_Thermal_Grizzly_Kryonaut.jpg) | Jacek Halicki | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Đúng sản phẩm Thermal Grizzly Kryonaut |
| `acc-cor-ar120.jpg` | `ACC-COR-AR120` (Corsair AR120 RGB) | [File:2023 Corsair SP120 RGB Elite.jpg](https://commons.wikimedia.org/wiki/File:2023_Corsair_SP120_RGB_Elite.jpg) | Jacek Halicki | [CC BY-SA 4.0](https://creativecommons.org/licenses/by-sa/4.0/) | Ảnh minh họa cùng dòng quạt case Corsair 120mm RGB |
