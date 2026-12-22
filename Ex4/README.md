# Bài tập 4 (SS09): Phương án dự phòng Fallback khi mất kết nối kho tổng

## Nội dung chính
- Đăng ký `fallbackMethod = "checkWarehouseFallback"` vào `@CircuitBreaker(name = "warehouseCB")` trong `WarehouseClientService`.
- Khi `warehouse-service` sập hoặc mạch `warehouseCB` đang `OPEN`, hàm `checkWarehouseFallback` tự động lấy số lượng tồn kho cục bộ từ bộ nhớ đệm (`LOCAL_CACHE`), trả về HTTP `200 OK` cho phép quầy thuốc tiếp tục bán hàng kèm thông báo:
  `"Không thể kết nối kho tổng. Hệ thống sẽ sử dụng dữ liệu tồn kho cục bộ để tiếp tục giao dịch"`.

## Cách chạy và kiểm tra
1. Khởi động `config-server` (8888) và `pharmacy-service` (8084). Giữ `warehouse-service` (8085) ở trạng thái tắt.
2. Gọi `GET http://localhost:8084/api/v1/pharmacy/stock/PARA500`.
3. Nhận về JSON HTTP `200 OK` gồm `localQuantity`, `source: "LOCAL_CACHE"`, `availableForSale: true` và thông báo fallback rõ ràng thay vì lỗi `500`.
