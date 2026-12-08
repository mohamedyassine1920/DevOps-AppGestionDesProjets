package tn.esprit.backend;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class BackendApplicationTests {

    @Test
    void applicationClassIsAccessible() {
        BackendApplication app = new BackendApplication();
        assertNotNull(app);
    }
}
