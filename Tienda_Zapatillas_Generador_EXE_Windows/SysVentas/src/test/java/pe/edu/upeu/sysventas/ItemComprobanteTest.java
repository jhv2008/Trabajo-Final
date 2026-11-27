package pe.edu.upeu.sysventas;

import org.junit.jupiter.api.Test;
import pe.edu.upeu.sysventas.dto.comprobante.ItemComprobante;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;

class ItemComprobanteTest {
    @Test void subtotalNoMultiplicaDosVeces() {
        ItemComprobante item = new ItemComprobante("Zapatillas", 2.0, new BigDecimal("100.00"));
        assertEquals(new BigDecimal("200.00"), item.getSubtotal());
    }
}
