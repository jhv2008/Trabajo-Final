package pe.edu.upeu.sysventas.controller;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import pe.edu.upeu.sysventas.dto.SessionManager;
import pe.edu.upeu.sysventas.service.IUsuarioService;

public class CambiarClaveController {
    private final IUsuarioService usuarios;
    @FXML private PasswordField actual, nueva, repetida;

    public CambiarClaveController(IUsuarioService usuarios) { this.usuarios = usuarios; }

    @FXML private void guardar() {
        if (!nueva.getText().equals(repetida.getText())) {
            aviso(Alert.AlertType.WARNING, "La confirmación de la contraseña no coincide."); return;
        }
        try {
            boolean ok = usuarios.cambiarClave(SessionManager.getInstance().getUserId(),
                    actual.getText(), nueva.getText());
            if (ok) {
                actual.clear(); nueva.clear(); repetida.clear();
                aviso(Alert.AlertType.INFORMATION, "Contraseña actualizada. Úsala al volver a iniciar sesión.");
            } else aviso(Alert.AlertType.ERROR, "La contraseña actual es incorrecta.");
        } catch (RuntimeException ex) {
            aviso(Alert.AlertType.ERROR, ex.getMessage());
        }
    }

    private void aviso(Alert.AlertType tipo, String texto) {
        new Alert(tipo, texto, ButtonType.OK).showAndWait();
    }
}
