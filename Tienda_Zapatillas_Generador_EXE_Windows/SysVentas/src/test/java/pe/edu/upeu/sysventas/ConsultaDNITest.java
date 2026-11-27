package pe.edu.upeu.sysventas;

import org.junit.jupiter.api.Test;
import pe.edu.upeu.sysventas.utils.ConsultaDNI;
import static org.junit.jupiter.api.Assertions.*;

class ConsultaDNITest {
    @Test void rechazaDocumentosInvalidosSinConsultarInternet() {
        ConsultaDNI consulta = new ConsultaDNI();
        assertNull(consulta.consultarDNI(null));
        assertNull(consulta.consultarDNI("123"));
        assertNull(consulta.consultarDNI("12345678901"));
        assertNull(consulta.consultarDNI("abcdefgh"));
    }
}
