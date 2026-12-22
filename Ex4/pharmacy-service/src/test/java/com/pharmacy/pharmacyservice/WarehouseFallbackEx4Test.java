package com.pharmacy.pharmacyservice;

import com.pharmacy.pharmacyservice.service.WarehouseClientService;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class WarehouseFallbackEx4Test {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CircuitBreakerRegistry circuitBreakerRegistry;

    @MockBean
    private RestTemplate restTemplate;

    @BeforeEach
    void resetCircuit() {
        circuitBreakerRegistry.circuitBreaker("warehouseCB").reset();
    }

    @Test
    void returnsLocalStockCacheAndFriendlyMessageWhenWarehouseDown() throws Exception {
        String url = "http://localhost:8085/api/v1/warehouse/stock/PARA500";
        when(restTemplate.getForEntity(url, Map.class))
                .thenThrow(new ResourceAccessException("Connection refused"));

        mockMvc.perform(get("/api/v1/pharmacy/stock/PARA500"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.medicineCode").value("PARA500"))
                .andExpect(jsonPath("$.localQuantity").value(45))
                .andExpect(jsonPath("$.source").value("LOCAL_CACHE"))
                .andExpect(jsonPath("$.availableForSale").value(true))
                .andExpect(jsonPath("$.message").value(WarehouseClientService.FALLBACK_MESSAGE));
    }

    @Test
    void statusEndpointUsesParameterlessFallbackMethod() throws Exception {
        String url = "http://localhost:8085/api/v1/warehouse/stock/PARA500";
        when(restTemplate.getForEntity(url, Map.class))
                .thenThrow(new ResourceAccessException("Connection refused"));

        mockMvc.perform(get("/api/v1/pharmacy/stock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("LOCAL_CACHE"))
                .andExpect(jsonPath("$.message").value(WarehouseClientService.FALLBACK_MESSAGE));
    }
}
