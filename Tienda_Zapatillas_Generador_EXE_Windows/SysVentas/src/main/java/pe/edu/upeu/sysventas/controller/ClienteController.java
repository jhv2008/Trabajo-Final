package pe.edu.upeu.sysventas.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import pe.edu.upeu.sysventas.dto.PersonaDto;
import pe.edu.upeu.sysventas.enums.TipoDocumento;
import pe.edu.upeu.sysventas.model.Cliente;
import pe.edu.upeu.sysventas.service.IClienteService;
import pe.edu.upeu.sysventas.exception.ModelNotFoundException;
import pe.edu.upeu.sysventas.utils.ConsultaDNI;

/** Mantenimiento de clientes: Enter en DNI consulta local y, si no existe, la fuente externa. */
public class ClienteController {
    private final IClienteService servicio;
    private final ConsultaDNI consulta = new ConsultaDNI();
    @FXML private TextField txtDocumento, txtNombre, txtDireccion;
    @FXML private Label lblEstado;
    @FXML private Button btnConsultar, btnGuardar, btnEditar, btnEliminar;
    @FXML private TableView<Cliente> tabla;
    private Cliente seleccionado;
    private int secuencia = 0;

    public ClienteController(IClienteService servicio) { this.servicio = servicio; }

    @FXML public void initialize() {
        TableColumn<Cliente,String> doc = new TableColumn<>("DNI / RUC");
        doc.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDniruc()));
        TableColumn<Cliente,String> nombre = new TableColumn<>("Nombre / Razón social");
        nombre.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getNombres()));
        TableColumn<Cliente,String> dir = new TableColumn<>("Dirección");
        dir.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDireccion()));
        doc.setPrefWidth(125); nombre.setPrefWidth(260); dir.setPrefWidth(330);
        tabla.getColumns().setAll(doc, nombre, dir);
        tabla.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tabla.getSelectionModel().selectedItemProperty().addListener((obs, antes, actual) -> {
            if (actual != null) seleccionar(actual);
        });
        txtDocumento.setOnAction(e -> buscarDni());
        btnEditar.setDisable(true);
        btnEliminar.setDisable(true);
        recargar();
    }

    private void seleccionar(Cliente cliente) {
        secuencia++;
        seleccionado = cliente;
        txtDocumento.setText(cliente.getDniruc());
        txtDocumento.setEditable(false);
        txtNombre.setText(cliente.getNombres());
        txtDireccion.setText(cliente.getDireccion());
        btnEditar.setDisable(false);
        btnEliminar.setDisable(false);
        btnGuardar.setText("Actualizar");
        estado("Cliente seleccionado. Puedes editar o eliminar el registro.");
    }

    @FXML private void recargar() {
        try { tabla.setItems(FXCollections.observableArrayList(servicio.findAll())); }
        catch (RuntimeException ex) { mostrar(Alert.AlertType.ERROR, "No se pudieron cargar los clientes: " + ex.getMessage()); }
    }

    @FXML private void nuevo() {
        secuencia++;
        seleccionado = null;
        tabla.getSelectionModel().clearSelection();
        txtDocumento.setEditable(true);
        txtDocumento.setDisable(false);
        btnConsultar.setDisable(false);
        btnEditar.setDisable(true);
        btnEliminar.setDisable(true);
        btnGuardar.setText("Guardar cliente");
        txtDocumento.clear(); txtNombre.clear(); txtDireccion.clear();
        estado("Nuevo cliente: escribe el DNI y pulsa Enter para consultar.");
        txtDocumento.requestFocus();
    }

    @FXML private void editar() {
        if (seleccionado == null) { mostrar(Alert.AlertType.WARNING, "Primero selecciona un cliente en la tabla."); return; }
        txtNombre.requestFocus();
        estado("Modifica el nombre o dirección y presiona Actualizar. El DNI no cambia.");
    }

    @FXML private void buscarDni() {
        String doc = txtDocumento.getText() == null ? "" : txtDocumento.getText().trim();
        if (!doc.matches("\\d{8}|\\d{11}")) {
            estado("Ingresa un DNI de 8 dígitos o un RUC de 11 dígitos.");
            return;
        }
        if (seleccionado != null && doc.equals(seleccionado.getDniruc())) {
            estado("Cliente seleccionado. Puedes editar nombre y dirección.");
            return;
        }
        try {
            Cliente local = servicio.findById(doc);
            seleccionar(local);
            tabla.getSelectionModel().select(local); // Si no comparte identidad, el formulario ya quedó cargado.
            estado("Cliente encontrado en la base de datos local.");
            return;
        } catch (ModelNotFoundException ignored) {
            // Si no existe localmente, consultar el DNI opcionalmente por Internet.
        } catch (RuntimeException ex) {
            estado("No se pudo consultar H2: " + ex.getMessage()); return;
        }
        if (doc.length() == 11) {
            txtNombre.clear(); txtDireccion.clear();
            estado("RUC no registrado. Completa razón social y dirección manualmente.");
            txtNombre.requestFocus(); return;
        }
        final int turno = ++secuencia;
        btnConsultar.setDisable(true);
        txtDocumento.setDisable(true);
        estado("Consultando DNI en línea… Si no responde, puedes ingresar los datos manualmente.");
        Task<PersonaDto> tarea = new Task<>() {
            @Override protected PersonaDto call() { return consulta.consultarDNI(doc); }
        };
        tarea.setOnSucceeded(e -> {
            if (turno != secuencia) return;
            btnConsultar.setDisable(false); txtDocumento.setDisable(false);
            PersonaDto persona = tarea.getValue();
            if (persona == null) {
                txtNombre.requestFocus();
                estado("Sin resultados en línea. Escribe nombre y dirección manualmente.");
                return;
            }
            String nombre = String.join(" ", persona.getNombre(), persona.getApellidoPaterno(), persona.getApellidoMaterno()).trim();
            txtNombre.setText(nombre);
            txtDireccion.clear();
            txtDireccion.requestFocus();
            estado("Nombre encontrado. Completa la dirección: la consulta de DNI no la devuelve.");
        });
        tarea.setOnFailed(e -> {
            if (turno != secuencia) return;
            btnConsultar.setDisable(false); txtDocumento.setDisable(false);
            estado("No se pudo consultar. Completa nombre y dirección manualmente.");
        });
        Thread hilo = new Thread(tarea, "consulta-dni-clientes");
        hilo.setDaemon(true); hilo.start();
    }

    @FXML private void guardar() {
        String id = txtDocumento.getText() == null ? "" : txtDocumento.getText().trim();
        String nombre = txtNombre.getText() == null ? "" : txtNombre.getText().trim();
        String direccion = txtDireccion.getText() == null ? "" : txtDireccion.getText().trim();
        if (!id.matches("\\d{8}|\\d{11}") || nombre.isBlank() || direccion.isBlank()) {
            mostrar(Alert.AlertType.WARNING, "Completa DNI/RUC, nombre y dirección antes de guardar."); return;
        }
        if (nombre.length() > 60 || direccion.length() > 60) {
            mostrar(Alert.AlertType.WARNING, "Nombre y dirección permiten máximo 60 caracteres."); return;
        }
        if (seleccionado != null && !seleccionado.getDniruc().equals(id)) {
            mostrar(Alert.AlertType.WARNING, "El DNI no puede cambiar durante la edición."); return;
        }
        Cliente c = Cliente.builder().dniruc(id).nombres(nombre).repLegal(nombre)
                .direccion(direccion).tipoDocumento(id.length() == 11 ? TipoDocumento.RUC : TipoDocumento.DNI).build();
        try {
            if (seleccionado == null) {
                try { servicio.findById(id); mostrar(Alert.AlertType.WARNING, "El cliente ya existe. Selecciónalo para editar."); return; }
                catch (ModelNotFoundException ignored) {}
                servicio.save(c);
            } else servicio.update(id, c);
            recargar(); nuevo();
            mostrar(Alert.AlertType.INFORMATION, "Cliente guardado correctamente.");
        } catch (RuntimeException ex) { mostrar(Alert.AlertType.ERROR, "No se pudo guardar: " + ex.getMessage()); }
    }

    @FXML private void eliminar() {
        if (seleccionado == null) { mostrar(Alert.AlertType.WARNING, "Selecciona un cliente."); return; }
        Alert conf = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar el cliente " + seleccionado.getNombres() + "?", ButtonType.YES, ButtonType.NO);
        if (conf.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            servicio.delete(seleccionado.getDniruc());
            recargar(); nuevo();
            mostrar(Alert.AlertType.INFORMATION, "Cliente eliminado.");
        } catch (RuntimeException ex) {
            mostrar(Alert.AlertType.ERROR, "No se puede eliminar. Puede tener ventas o carritos asociados. " + ex.getMessage());
        }
    }

    private void estado(String texto) { if (lblEstado != null) lblEstado.setText(texto); }
    private void mostrar(Alert.AlertType tipo, String texto) { new Alert(tipo, texto, ButtonType.OK).showAndWait(); }
}
