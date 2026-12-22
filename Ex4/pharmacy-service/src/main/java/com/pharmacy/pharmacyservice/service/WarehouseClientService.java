package com.pharmacy.pharmacyservice.service;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class WarehouseClientService {

    public static final String FALLBACK_MESSAGE =
            "Không thể kết nối kho tổng. Hệ thống sẽ sử dụng dữ liệu tồn kho cục bộ để tiếp tục giao dịch";

    private static final Logger logger = LoggerFactory.getLogger(WarehouseClientService.class);

    // Local cached stock per branch used during fallback
    private static final Map<String, Integer> LOCAL_STOCK_CACHE = Map.of(
            "PARA500", 45,
            "VITC1000", 30,
            "AMOX500", 20
    );

    private final RestTemplate restTemplate;

    @Value("${warehouse.service.url:http://localhost:8085}")
    private String warehouseServiceUrl;

    public WarehouseClientService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @CircuitBreaker(name = "warehouseCB", fallbackMethod = "checkWarehouseStockFallback")
    @SuppressWarnings("unchecked")
    public Map<String, Object> checkWarehouseStock(String medicineCode) {
        String url = warehouseServiceUrl + "/api/v1/warehouse/stock/" + medicineCode;
        logger.info("Checking central warehouse stock at {}", url);
        return restTemplate.getForEntity(url, Map.class).getBody();
    }

    @CircuitBreaker(name = "warehouseCB", fallbackMethod = "checkWarehouseFallback")
    @SuppressWarnings("unchecked")
    public Map<String, Object> checkWarehouseStatus() {
        String url = warehouseServiceUrl + "/api/v1/warehouse/stock/PARA500";
        return restTemplate.getForEntity(url, Map.class).getBody();
    }

    public Map<String, Object> checkWarehouseFallback(Exception e) {
        logger.warn("Warehouse fallback triggered: {}", e.getMessage());
        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("source", "LOCAL_CACHE");
        fallback.put("availableForSale", true);
        fallback.put("localInventory", LOCAL_STOCK_CACHE);
        fallback.put("message", FALLBACK_MESSAGE);
        return fallback;
    }

    public Map<String, Object> checkWarehouseStockFallback(String medicineCode, Exception e) {
        logger.warn("Warehouse fallback triggered for medicineCode={}: {}", medicineCode, e.getMessage());
        String code = medicineCode.toUpperCase();
        int localQuantity = LOCAL_STOCK_CACHE.getOrDefault(code, 10);

        Map<String, Object> fallback = new LinkedHashMap<>();
        fallback.put("medicineCode", code);
        fallback.put("localQuantity", localQuantity);
        fallback.put("source", "LOCAL_CACHE");
        fallback.put("availableForSale", localQuantity > 0);
        fallback.put("message", FALLBACK_MESSAGE);
        return fallback;
    }
}
