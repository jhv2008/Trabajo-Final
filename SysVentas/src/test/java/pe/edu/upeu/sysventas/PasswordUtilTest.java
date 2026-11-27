package pe.edu.upeu.sysventas;

import org.junit.jupiter.api.Test;
import pe.edu.upeu.sysventas.utils.PasswordUtil;
import static org.junit.jupiter.api.Assertions.*;

class PasswordUtilTest {
    @Test void validaYProtegeContrasenas() {
        String hashed = PasswordUtil.hash("clave-segura-de-prueba");
        assertTrue(PasswordUtil.isHashed(hashed));
        assertTrue(PasswordUtil.matches("clave-segura-de-prueba", hashed));
        assertFalse(PasswordUtil.matches("incorrecta", hashed));
        assertNotEquals(hashed, PasswordUtil.hash("clave-segura-de-prueba"));
        assertTrue(PasswordUtil.matches("legado", "legado"));
    }
}
