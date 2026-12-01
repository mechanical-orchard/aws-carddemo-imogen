package carddemo.web;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/** The application starts: every bean can be created and wired with the default configuration. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
class CarddemoWebApplicationContextTest {

    @Test
    void contextLoads() {}
}
