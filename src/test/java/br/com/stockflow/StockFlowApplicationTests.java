package br.com.stockflow;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:stockflow-test;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "spring.secretkey=stockflow-test-key-with-more-than-32-bytes",
        "spring.tempo_expiracao=60"
})
class StockFlowApplicationTests {

    @Test
    void contextoInicia() {
    }
}
