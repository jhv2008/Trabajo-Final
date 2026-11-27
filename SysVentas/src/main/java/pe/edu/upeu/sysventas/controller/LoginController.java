package pe.edu.upeu.sysventas.controller;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Screen;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import pe.edu.upeu.sysventas.SysVentas;
import pe.edu.upeu.sysventas.components.StageManager;
import pe.edu.upeu.sysventas.components.Toast;
import pe.edu.upeu.sysventas.config.AppContext;
import pe.edu.upeu.sysventas.dto.SessionManager;
import pe.edu.upeu.sysventas.model.Usuario;
import pe.edu.upeu.sysventas.service.IUsuarioService;

@RequiredArgsConstructor
public class LoginController {

    private final IUsuarioService us;

    @FXML
    TextField txtUsuario;

    @FXML
    PasswordField txtClave;

    @FXML
    public void initialize(){
        // Se permite presionar ENTER en la contraseña para ejecutar el mismo flujo de validación.
        txtClave.setOnKeyPressed((KeyEvent e)->{
            if(e.getCode()== KeyCode.ENTER){
                autenticar(e);
            }
        });
    }

    @FXML
    public void login(ActionEvent e){
        autenticar(e);
    }

    // NUEVO: centraliza la validación para el botón y la tecla ENTER.
    // Evita consultar la base si el usuario dejó campos vacíos.
    private void autenticar(javafx.event.Event e) {
        String usuario = txtUsuario.getText() == null ? "" : txtUsuario.getText().trim();
        String clave = txtClave.getText() == null ? "" : txtClave.getText();
        Stage stage = (Stage) ((Node) e.getSource()).getScene().getWindow();

        if (usuario.isBlank() || clave.isBlank()) {
            mensaje(stage, "Ingrese usuario y contraseña.", "#FFB7C5");
            return;
        }

        try {
            us.loginUsuario(usuario, clave).ifPresentOrElse(
                    usu -> abrirPantalla(stage, usu),
                    () -> mensaje(stage, "Usuario o contraseña incorrectos.", "#FFB7C5")
            );
        } catch (RuntimeException ex) {
            mensaje(stage, "No se pudo conectar con la base de datos.", "#FFB7C5");
        }
    }

    public void mensaje(Stage stage, String msg, String color){
        double w = stage.getWidth() / 1.5, h = stage.getHeight() / 2;
        Toast.showToast(stage, msg, color,2000, w, h);
    }

    private void abrirPantalla(KeyEvent e, Usuario u){
        Stage stage=(Stage) ((Node)e.getSource()).getScene().getWindow();
        abrirPantalla(stage, u);
    }

    private void abrirPantalla(ActionEvent e, Usuario u){
        Stage stage=(Stage) ((Node)e.getSource()).getScene().getWindow();
        abrirPantalla(stage, u);
    }

    private void abrirPantalla(Stage stage, Usuario u){
        SessionManager.getInstance().setUserPerfil(u.getIdPerfil().getNombre());
        SessionManager.getInstance().setUserId(u.getIdUsuario());
        SessionManager.getInstance().setUserName(u.getUsuario());

        StageManager.setPrimaryStage(stage);

        try {
            AppContext appContext=AppContext.getInstance();
            Screen screen=Screen.getPrimary();
            FXMLLoader fxmlLoader = new FXMLLoader(SysVentas.class.getResource("/view/maingui.fxml"));
            fxmlLoader.setControllerFactory(appContext::getBean);
            Rectangle2D dimension=screen.getBounds();

            Scene scene = new Scene(fxmlLoader.load(), dimension.getWidth(), dimension.getHeight());
            scene.getStylesheets().add(getClass().getResource("/css/style.css").toExternalForm());
            scene.getStylesheets().add(getClass().getResource("/css/tienda-visual.css").toExternalForm());
            stage.setTitle("Tienda de Zapatillas - Sistema de Ventas");
            stage.setScene(scene);
            stage.setResizable(true);
            stage.setX(dimension.getMinX());
            stage.setY(dimension.getMinY());
            stage.show();
        } catch (Exception ex) {
            mensaje(stage, "No se pudo abrir el menú principal: " + ex.getMessage(), "#FFB7C5");
        }
    }

    @FXML
    public void logout(){
        Platform.exit();
        System.exit(0);
    }



}
