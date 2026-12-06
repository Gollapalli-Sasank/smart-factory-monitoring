package com.smartfactory;

import com.smartfactory.service.FactoryService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FactoryMetricsTest {

    @Test
    void testOeeCalculation() {
        double oee = FactoryService.calculateOee(90.0, 95.0, 98.0);
        assertEquals(83.79, oee, 0.01);
    }
}
