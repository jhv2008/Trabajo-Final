package pe.edu.upeu.sysventas.controller;


import javafx.application.Platform;
import javafx.concurrent.Task;
import pe.edu.upeu.sysventas.utils.ConsultaDNI;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import pe.edu.upeu.sysventas.components.*;
import pe.edu.upeu.sysventas.dto.ModeloDataAutocomplet;
import pe.edu.upeu.sysventas.dto.PersonaDto;
import pe.edu.upeu.sysventas.dto.SessionManager;
import pe.edu.upeu.sysventas.dto.comprobante.Comprobante;
import pe.edu.upeu.sysventas.enums.TipoDocumento;
import pe.edu.upeu.sysventas.enums.TipoProducto;
import pe.edu.upeu.sysventas.exception.ModelNotFoundException;
import pe.edu.upeu.sysventas.model.Cliente;
import pe.edu.upeu.sysventas.model.VentCarrito;
import pe.edu.upeu.sysventas.model.Venta;
import pe.edu.upeu.sysventas.model.VentaDetalle;
import pe.edu.upeu.sysventas.service.*;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Consumer;


public class VentaController {
    @FXML
    TextField autocompProducto;
    @FXML
    TextField nombreProducto, codigoPro, stockPro, cantidadPro, punitPro, preTPro, txtBaseImp, txtIgv, txtDescuento, txtImporteT;
    @FXML
    Button btnRegVenta, btnRegCarrito, btnFormCliente, btnRegCliente;
    @FXML
    TextField autocompCliente, txtDireccion;
    @FXML
    TextField razonSocial;
    @FXML private Label lblClienteEstado;
    private int turnoConsultaCliente = 0;
    @FXML
    TextField dniRuc;

    @FXML
    TableView<VentCarrito> tableView;
    AutoCompleteTextField actf;
    ModeloDataAutocomplet lastProducto;
    AutoCompleteTextField actfC;
    ModeloDataAutocomplet lastCliente;

    IProductoService ps;
    IClienteService cs;
    IVentaCarritoService daoC;
    IUsuarioService daoU;
    IVentaService daoV;
    IVentaDetalleService daoVD;
    Stage stage;
    @FXML
    private AnchorPane miContenedor;
    private final SortedSet<ModeloDataAutocomplet> entries = new TreeSet<>((ModeloDataAutocomplet o1, ModeloDataAutocomplet o2) -> o1.toString().compareTo(o2.toString()));
    private final SortedSet<ModeloDataAutocomplet> entriesC = new TreeSet<>((ModeloDataAutocomplet o1, ModeloDataAutocomplet o2) -> o1.toString().compareTo(o2.toString()));

    TipoProducto tipoProducto;


    public VentaController(IProductoService ps, IClienteService cs, IVentaCarritoService daoC, IUsuarioService daoU, IVentaService daoV, IVentaDetalleService daoVD) {
        this.ps = ps;
        this.cs = cs;
        this.daoC = daoC;
        this.daoU = daoU;
        this.daoV = daoV;
        this.daoVD = daoVD;
    }

    @FXML
    public void initialize(){

        Platform.runLater(() -> {
            stage = (Stage) miContenedor.getScene().getWindow();
            System.out.println("El título del stage es: " + stage.getTitle());
        });

        listarCliente();
        autoCompletarCliente();
        autocompCliente.setOnAction(e -> buscarClienteCdni());

        listarProducto();
        actf=new AutoCompleteTextField<>(entries, autocompProducto);
        autocompProducto.setOnKeyReleased(e->{
            lastProducto=(ModeloDataAutocomplet) actf.getLastSelectedObject();
            if(lastProducto!=null){
                System.out.println(lastProducto.getNameDysplay());
                nombreProducto.setText(lastProducto.getNameDysplay());
                codigoPro.setText(lastProducto.getIdx());
                String[] dato=lastProducto.getOtherData().split(":");
                punitPro.setText(dato[0]);
                stockPro.setText(dato[1]);
                tipoProducto=TipoProducto.valueOf(dato[2]);

            }
        });


        personalizarTabla();
        btnRegCarrito.setDisable(true);
        btnRegCliente.setDisable(false);
        for (TextField field : new TextField[]{nombreProducto, codigoPro, stockPro, punitPro, preTPro}) {
            field.setEditable(false);
        }
        cantidadPro.textProperty().addListener((obs, oldText, newText) -> calcularPT());
    }

    public void listarProducto(){
        entries.clear();
        entries.addAll(ps.listAutoCompletProducto());
    }
    public void listarCliente(){
        entriesC.clear();
        entriesC.addAll(cs.listAutoCompletCliente());
    }

    public void autoCompletarCliente(){
        actfC=new AutoCompleteTextField<>(entriesC, autocompCliente);
        autocompCliente.setOnKeyReleased(e->{
            lastCliente=(ModeloDataAutocomplet) actfC.getLastSelectedObject();
            if(lastCliente!=null){
                System.out.println(lastCliente.getNameDysplay());
                razonSocial.setText(lastCliente.getNameDysplay());
                dniRuc.setText(lastCliente.getIdx());
                try { txtDireccion.setText(cs.findById(lastCliente.getIdx()).getDireccion()); }
                catch (RuntimeException ignored) {}
                listar();
            }else {
                btnRegCliente.setDisable(true);
                limpiarFormCliente();
            }
        });
    }




    private void notificar(String texto) {
        new Alert(Alert.AlertType.INFORMATION, texto, ButtonType.OK).showAndWait();
    }

    private void error(String texto) {
        new Alert(Alert.AlertType.ERROR, texto, ButtonType.OK).showAndWait();
    }


@FXML
public void buscarClienteCdni() {
    String dni = autocompCliente.getText() == null ? "" : autocompCliente.getText().trim();
    if (!dni.matches("\\d{8}|\\d{11}")) {
        if (lastCliente != null && dni.equals(lastCliente.getNameDysplay())) {
            dni = lastCliente.getIdx();
        } else {
            estadoCliente("Escribe un DNI de 8 dígitos o RUC de 11 y pulsa Enter.");
            return;
        }
    }
    final String documento = dni;
    dniRuc.setText(documento);
    try {
        Cliente existente = cs.findById(documento);
        razonSocial.setText(existente.getNombres());
        txtDireccion.setText(existente.getDireccion());
        btnRegCliente.setDisable(true);
        listar();
        estadoCliente("Cliente encontrado en H2. Ya puedes agregar productos.");
        return;
    } catch (ModelNotFoundException ignored) {
        razonSocial.clear(); txtDireccion.clear();
    } catch (RuntimeException ex) {
        error("No se pudo consultar H2: " + ex.getMessage()); return;
    }
    btnRegCliente.setDisable(false);
    if (documento.length() == 11) {
        estadoCliente("RUC nuevo: completa razón social y dirección y guarda el cliente.");
        razonSocial.requestFocus(); return;
    }
    final int turno = ++turnoConsultaCliente;
    btnFormCliente.setDisable(true);
    estadoCliente("Consultando nombre en línea… Puedes completar los datos manualmente si falla.");
    Task<PersonaDto> tarea = new Task<>() {
        @Override protected PersonaDto call() { return new ConsultaDNI().consultarDNI(documento); }
    };
    tarea.setOnSucceeded(e -> {
        if (turno != turnoConsultaCliente || !documento.equals(autocompCliente.getText().trim())) return;
        btnFormCliente.setDisable(false);
        PersonaDto persona = tarea.getValue();
        if (persona == null) {
            estadoCliente("No hubo respuesta en línea. Ingresa nombre y dirección manualmente.");
            razonSocial.requestFocus(); return;
        }
        razonSocial.setText((persona.getNombre() + " " + persona.getApellidoPaterno() + " " + persona.getApellidoMaterno()).trim());
        txtDireccion.requestFocus();
        estadoCliente("Nombre encontrado. Completa la dirección del cliente antes de guardar.");
    });
    tarea.setOnFailed(e -> {
        if (turno != turnoConsultaCliente) return;
        btnFormCliente.setDisable(false);
        estadoCliente("No se pudo consultar por Internet. Completa nombre y dirección manualmente.");
    });
    Thread hilo = new Thread(tarea, "consulta-dni-venta");
    hilo.setDaemon(true); hilo.start();
}

private void estadoCliente(String mensaje) {
    if (lblClienteEstado != null) lblClienteEstado.setText(mensaje);
}

    public void limpiarFormCliente() {
        razonSocial.clear();
        dniRuc.clear();
        txtDireccion.clear();
    }

    @FXML
    public void guardarCliente() {
        String dni = dniRuc.getText().trim();
        String nombre = razonSocial.getText().trim();
        String direccion = txtDireccion.getText().trim();
        if (!dni.matches("\\d{8}|\\d{11}") || nombre.isBlank() || direccion.isBlank()) {
            error("Indica DNI/RUC válido, nombre y dirección del cliente.");
            return;
        }
        if (nombre.length() > 60 || direccion.length() > 60) {
            error("Nombre y dirección no deben superar 60 caracteres.");
            return;
        }
        try {
            try {
                cs.findById(dni);
                error("El cliente ya está registrado; usa Buscar para seleccionarlo.");
                return;
            } catch (ModelNotFoundException ignored) {}
            Cliente nuevo = Cliente.builder()
                    .dniruc(dni).nombres(nombre).repLegal(nombre)
                    .tipoDocumento(dni.length() == 11 ? TipoDocumento.RUC : TipoDocumento.DNI)
                    .direccion(direccion).build();
            cs.save(nuevo);
            autocompCliente.setText(dni);
            btnRegCliente.setDisable(true);
            listarCliente();
            listar();
            estadoCliente("Cliente guardado. Ya puedes registrar la venta.");
            notificar("Cliente registrado correctamente.");
        } catch (RuntimeException ex) {
            error("No se pudo guardar el cliente: " + ex.getMessage());
        }
    }

    public void personalizarTabla(){
        TableViewHelper<VentCarrito> tableViewHelper = new TableViewHelper<>();
        LinkedHashMap<String, ColumnInfo> columns = new LinkedHashMap<>();
        columns.put("ID Prod", new ColumnInfo("idProducto.idProducto", 100.0)); // Columna visible "Columna 1" mapea al campo "campo1"
        columns.put("Nombre Producto", new ColumnInfo("nombreProducto", 300.0)); // Columna visible "Columna 1" mapea al campo "campo1"
        columns.put("Cantidad", new ColumnInfo("cantidad", 60.0)); // Columna visible "Columna 2" mapea al campo "campo2"
        columns.put("P.Unitario", new ColumnInfo("punitario", 100.0)); // Columna visible "Columna 2" mapea al campo "campo2"
        columns.put("P.Total", new ColumnInfo("ptotal", 100.0)); // Columna visible "Columna 2" mapea al campo "campo2"

        Consumer<VentCarrito> updateAction = (VentCarrito ventCarrito) -> { System.out.println("Actualizar: " + ventCarrito); };
        Consumer<VentCarrito> deleteAction = (VentCarrito ventCarrito) -> {deleteReg(ventCarrito); };

        tableViewHelper.addColumnsInOrderWithSize(tableView, columns,updateAction, deleteAction );

        tableView.setTableMenuButtonVisible(true);
    }

    public void listar(){
        tableView.getItems().clear();
        List<VentCarrito> lista=daoC.listaCarritoUsuario(dniRuc.getText(), SessionManager.getInstance().getUserId());
        double impoTotal = 0, igv = 0;
        for (VentCarrito dato: lista){
            impoTotal += Double.parseDouble(String.valueOf(dato.getPtotal()));
        }
        txtImporteT.setText(String.valueOf(impoTotal));
        double pv = impoTotal / 1.18;
        txtBaseImp.setText(String.valueOf(Math.round(pv * 100.0) / 100.0));
        txtIgv.setText(String.valueOf(Math.round((pv * 0.18) * 100.0) / 100.0));
        tableView.getItems().addAll(lista);
    }

    public void editVenCarrito(VentCarrito obj) {
        System.out.println(obj.getDniruc());
    }

    public void deleteReg(VentCarrito obj) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirmación");
        alert.setHeaderText("Confirmar acción");
        alert.setContentText("¿Estás seguro de que deseas eliminar este elemento?");
        Optional<ButtonType> result = alert.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            daoC.delete(obj.getIdCarrito());
            Stage stage = StageManager.getPrimaryStage();
            double with=stage.getMaxWidth()/2;
            Toast.showToast(stage, "¡Acción completada!", 2000, with, 50);
            listar();
        } else {
            System.out.println("Acción cancelada");
        }
    }

    @FXML
    private void calcularPT() {
        btnRegCarrito.setDisable(true);
        preTPro.clear();
        try {
            if (codigoPro.getText().isBlank()) return;
            double cantidad = Double.parseDouble(cantidadPro.getText().trim());
            double precio = Double.parseDouble(punitPro.getText().trim());
            if (!Double.isFinite(cantidad) || cantidad <= 0 || cantidad != Math.rint(cantidad)
                    || !Double.isFinite(precio) || precio <= 0) return;
            double stock = Double.parseDouble(stockPro.getText());
            if (cantidad > stock) return;
            double importe = Math.round(cantidad * precio * 100.0) / 100.0;
            preTPro.setText(String.format(Locale.ROOT, "%.2f", importe));
            btnRegCarrito.setDisable(false);
        } catch (RuntimeException ignored) {
            // The user may still be editing the amount.
        }
    }

    private void limpiarProducto() {
        autocompProducto.clear();
        nombreProducto.clear();
        codigoPro.clear();
        stockPro.clear();
        cantidadPro.clear();
        punitPro.clear();
        preTPro.clear();
        lastProducto = null;
        btnRegCarrito.setDisable(true);
    }

    @FXML
    private void registarPCarrito() {
        try {
            String dni = dniRuc.getText().trim();
            if (dni.isEmpty()) throw new IllegalArgumentException("Selecciona un cliente registrado antes de agregar productos.");
            cs.findById(dni);
            if (codigoPro.getText().isBlank()) throw new IllegalArgumentException("Selecciona una zapatilla.");
            long id = Long.parseLong(codigoPro.getText());
            pe.edu.upeu.sysventas.model.Producto producto = ps.findById(id);
            double cantidad = Double.parseDouble(cantidadPro.getText().trim());
            if (!Double.isFinite(cantidad) || cantidad <= 0 || cantidad != Math.rint(cantidad))
                throw new IllegalArgumentException("La cantidad debe ser un número entero positivo de pares.");
            if (producto.getPu() == null || !Double.isFinite(producto.getPu()) || producto.getPu() <= 0)
                throw new IllegalArgumentException("El producto no tiene un precio válido.");
            List<VentCarrito> carro = daoC.listaCarritoUsuario(dni, SessionManager.getInstance().getUserId());
            VentCarrito existente = carro.stream().filter(item ->
                    item.getIdProducto().getIdProducto() == id).findFirst().orElse(null);
            double acumulado = cantidad + (existente == null ? 0 : existente.getCantidad());
            if (acumulado > producto.getStock())
                throw new IllegalArgumentException("Stock insuficiente: hay " + producto.getStock() + " pares disponibles.");
            double importe = Math.round(acumulado * producto.getPu() * 100.0) / 100.0;
            if (existente != null) {
                existente.setCantidad(acumulado);
                existente.setPunitario(producto.getPu());
                existente.setPtotal(importe);
                daoC.update(existente.getIdCarrito(), existente);
            } else {
                VentCarrito item = VentCarrito.builder()
                        .dniruc(dni).idProducto(producto).nombreProducto(producto.getNombre())
                        .cantidad(cantidad).punitario(producto.getPu())
                        .ptotal(Math.round(cantidad * producto.getPu() * 100.0) / 100.0)
                        .estado(1)
                        .idUsuario(daoU.findById(SessionManager.getInstance().getUserId()))
                        .tipoProducto(producto.getTipoProducto()).build();
                daoC.save(item);
            }
            listar();
            limpiarProducto();
            notificar("Producto agregado al carrito.");
        } catch (RuntimeException ex) {
            error("No se pudo agregar la zapatilla: " + ex.getMessage());
        }
    }

    @FXML
    public void registrarVenta() {
        btnRegVenta.setDisable(true);
        try {
            String dni = dniRuc.getText().trim();
            if (dni.isEmpty()) throw new IllegalArgumentException("Selecciona un cliente para vender.");
            Cliente cliente = cs.findById(dni);
            List<VentCarrito> carro = daoC.listaCarritoUsuario(dni, SessionManager.getInstance().getUserId());
            if (carro.isEmpty()) throw new IllegalArgumentException("No hay productos en el carrito.");
            Venta nueva = Venta.builder().dniruc(cliente)
                    .idUsuario(daoU.findById(SessionManager.getInstance().getUserId()))
                    .fechaGener(LocalDate.now()).build();
            Venta guardada = daoV.registrarVentaConCarrito(nueva);
            listar();
            listarProducto(); // stock available is now different
            notificar("Venta registrada correctamente: " + guardada.getSerie() + "-" + guardada.getNumDoc());
            // Printing is optional from the voucher viewer; no automatic printer attempts.
            try {
                mostrarVisorComprobante(daoV.generarComprobante(guardada));
            } catch (RuntimeException ex) {
                error("La venta se guardó, pero el visor de comprobantes falló: " + ex.getMessage());
            }
        } catch (RuntimeException ex) {
            error("No se registró la venta: " + ex.getMessage());
        } finally {
            btnRegVenta.setDisable(false);
        }
    }

    public void mostrarVisorComprobante(Comprobante boleta) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/view/main_comprobante.fxml"));
            Parent visorRoot = loader.load();
            MainComprobanteController controller = loader.getController();
            controller.pasarDatos(boleta);
            Alert alert = new Alert(Alert.AlertType.NONE);
            alert.setTitle("Visualizar Comprobante");
            alert.setHeaderText(null);
            if (visorRoot instanceof javafx.scene.layout.Region) {
                ((javafx.scene.layout.Region) visorRoot).setPrefSize(800, 600);
            }
            StackPane stackPane = new StackPane(visorRoot);
            alert.getDialogPane().setContent(stackPane);
            ButtonType closeButton = new ButtonType("Cerrar");
            alert.getButtonTypes().add(closeButton);
            alert.setOnCloseRequest(event -> alert.close());
            alert.showAndWait().ifPresent(response -> {
                if (response == closeButton) {
                    alert.close();
                }
            });
        } catch (Exception ex) {
            error("No se pudo abrir el comprobante: " + ex.getMessage());
        }
    }

}
