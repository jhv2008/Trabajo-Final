package pe.edu.upeu.sysventas.controller;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;
import javafx.application.Platform;
import javafx.beans.Observable;
import javafx.collections.FXCollections;
import javafx.collections.ObservableArray;
import javafx.collections.ObservableList;
import javafx.event.Event;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Stage;
import lombok.RequiredArgsConstructor;
import pe.edu.upeu.sysventas.components.ColumnInfo;
import pe.edu.upeu.sysventas.components.TableViewHelper;
import pe.edu.upeu.sysventas.components.Toast;
import pe.edu.upeu.sysventas.components.ToltipCustom;
import pe.edu.upeu.sysventas.dto.ComboBoxOption;
import pe.edu.upeu.sysventas.enums.TipoProducto;
import pe.edu.upeu.sysventas.model.Producto;
import pe.edu.upeu.sysventas.service.ICategoriaService;
import pe.edu.upeu.sysventas.service.IMarcaService;
import pe.edu.upeu.sysventas.service.IProductoService;
import pe.edu.upeu.sysventas.service.IUnidadMedidaService;

import java.util.*;
import java.util.function.Consumer;

@RequiredArgsConstructor
public class ProductoController {
    private final IMarcaService ms;
    private final ICategoriaService cs;
    private final IProductoService ps;
    private final IUnidadMedidaService us;

    @FXML
    ComboBox<ComboBoxOption> cbxTipoProducto, cbxMarca,
            cbxCategoria, cbxUnidMedida;

    @FXML
    TextField txtNombreProducto, txtPUnit, txtPUnitOld, txtUtilidad, txtStock, txtStockOld, txtTalla;



    @FXML
    TableView<Producto> tableView;
    @FXML TextField txtFiltroDato;
    private String filtroMarca = "";
    ObservableList<Producto> listaProducto;
    Producto formulario;
    Long idProductoCE=0L;
    Stage stage;
    @FXML
    Label lbnMsg;
    @FXML
    AnchorPane miContenedor;
    private Validator validator;
    private final ToltipCustom ttc=new ToltipCustom();

    @FXML public void initialize(){
        cbxTipoProducto.getItems().addAll(ps.listarTipoProducto());
        cbxMarca.getItems().addAll(ms.listarCombobox());
        cbxCategoria.getItems().addAll(cs.listarCombobox());
        cbxUnidMedida.getItems().addAll(us.listarCombobox());

        ValidatorFactory factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();

        TableViewHelper<Producto> tableViewHelper=new TableViewHelper<>();
        LinkedHashMap<String, ColumnInfo> columns=new LinkedHashMap<>();
        columns.put("ID Pro.", new ColumnInfo("idProducto", 60.0));
        columns.put("Tipo Producto", new ColumnInfo("tipoProducto", 150.0));
        columns.put("Nombre Producto", new ColumnInfo("nombre", 200.0));
        columns.put("Talla", new ColumnInfo("talla", 85.0));
        columns.put("Stock", new ColumnInfo("stock", 85.0));
        columns.put("P. Unitario", new ColumnInfo("pu", 150.0));
        columns.put("Utilidad", new ColumnInfo("utilidad", 100.0));
        columns.put("Marca", new ColumnInfo("idMarca.nombre", 200.0));
        columns.put("Categoria", new ColumnInfo("idCategoria.nombre", 200.0));
        Consumer<Producto> updateAction=producto -> {
            editForm(producto);
        };

        Consumer<Producto> deleteAction = this::eliminarProducto;

        tableViewHelper.addColumnsInOrderWithSize(tableView, columns, updateAction, deleteAction);
        tableView.setTableMenuButtonVisible(true);
        if (txtFiltroDato != null) txtFiltroDato.setOnAction(e -> listar());
        listar();
    }

    @FXML public void editarSeleccionado() {
        Producto actual = tableView.getSelectionModel().getSelectedItem();
        if (actual == null) {
            new Alert(Alert.AlertType.INFORMATION, "Selecciona primero una zapatilla de la tabla.").showAndWait();
            return;
        }
        editForm(actual);
        txtNombreProducto.requestFocus();
    }

    @FXML public void eliminarSeleccionado() {
        Producto actual = tableView.getSelectionModel().getSelectedItem();
        if (actual == null) {
            new Alert(Alert.AlertType.INFORMATION, "Selecciona primero una zapatilla de la tabla.").showAndWait();
            return;
        }
        eliminarProducto(actual);
    }

    private void eliminarProducto(Producto producto) {
        Alert confirmacion = new Alert(Alert.AlertType.CONFIRMATION,
                "¿Eliminar la zapatilla " + producto.getNombre() + " talla " + producto.getTalla() + "?",
                ButtonType.YES, ButtonType.NO);
        if (confirmacion.showAndWait().orElse(ButtonType.NO) != ButtonType.YES) return;
        try {
            ps.delete(producto.getIdProducto());
            listar();
            new Alert(Alert.AlertType.INFORMATION, "Producto eliminado correctamente.").showAndWait();
        } catch (RuntimeException ex) {
            new Alert(Alert.AlertType.ERROR,
                    "No se pudo eliminar. Puede tener ventas o carritos asociados: " + ex.getMessage()).showAndWait();
        }
    }

    @FXML public void mostrarTodos() {
        filtroMarca = "";
        if (txtFiltroDato != null) txtFiltroDato.clear();
        listar();
    }

    public void filtrarMarca(String marca) {
        filtroMarca = marca == null ? "" : marca;
        listar();
    }

    public void listar(){
        try {
            tableView.getItems().clear();
            String query = txtFiltroDato == null ? "" : txtFiltroDato.getText().trim().toLowerCase(Locale.ROOT);
            listaProducto = FXCollections.observableArrayList(ps.findAll().stream()
                    .filter(p -> filtroMarca.isBlank() || (p.getIdMarca() != null
                            && p.getIdMarca().getNombre() != null
                            && p.getIdMarca().getNombre().equalsIgnoreCase(filtroMarca)))
                    .filter(p -> query.isBlank()
                            || (p.getNombre() != null && p.getNombre().toLowerCase(Locale.ROOT).contains(query))
                            || (p.getIdMarca() != null && p.getIdMarca().getNombre() != null
                                && p.getIdMarca().getNombre().toLowerCase(Locale.ROOT).contains(query)))
                    .toList());
            tableView.getItems().addAll(listaProducto);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @FXML
    public void onGuardar(Event e) {
        try {
            formulario = new Producto();
            formulario.setNombre(txtNombreProducto.getText().trim());
            formulario.setTalla(txtTalla.getText().trim());
            if (!formulario.getTalla().matches("3[5-9]|4[0-7]")) {
                throw new IllegalArgumentException("La talla debe estar entre 35 y 47 (ej.: 38).");
            }
            formulario.setPu(leerNumero(txtPUnit, false));
            formulario.setPuold(leerNumero(txtPUnitOld, true));
            formulario.setUtilidad(leerNumero(txtUtilidad, true));
            formulario.setStock(leerNumero(txtStock, false));
            formulario.setStockold(leerNumero(txtStockOld, true));
            if (formulario.getStock() != Math.rint(formulario.getStock()) || formulario.getStockold() != Math.rint(formulario.getStockold())) {
                throw new IllegalArgumentException("Las existencias deben ser números enteros de pares.");
            }
            String idxTP = cbxTipoProducto.getSelectionModel().getSelectedItem() == null ? ""
                    : cbxTipoProducto.getSelectionModel().getSelectedItem().getKey();
            formulario.setTipoProducto(idxTP.isEmpty() ? null : TipoProducto.valueOf(idxTP));
            String idxM = cbxMarca.getSelectionModel().getSelectedItem() == null ? "0"
                    : cbxMarca.getSelectionModel().getSelectedItem().getKey();
            formulario.setIdMarca(idxM.equals("0") ? null : ms.findById(Long.parseLong(idxM)));
            String idxC = cbxCategoria.getSelectionModel().getSelectedItem() == null ? "0"
                    : cbxCategoria.getSelectionModel().getSelectedItem().getKey();
            formulario.setIdCategoria(idxC.equals("0") ? null : cs.findById(Long.parseLong(idxC)));
            String idxUM = cbxUnidMedida.getSelectionModel().getSelectedItem() == null ? "0"
                    : cbxUnidMedida.getSelectionModel().getSelectedItem().getKey();
            formulario.setIdUnidad(idxUM.equals("0") ? null : us.findById(Long.parseLong(idxUM)));
            Set<ConstraintViolation<Producto>> violaciones = validator.validate(formulario);
            List<ConstraintViolation<Producto>> ordenadas = violaciones.stream()
                    .sorted(Comparator.comparing(v -> v.getPropertyPath().toString())).toList();
            if (!ordenadas.isEmpty()) mostrarErroresValidacion(ordenadas);
            else procesarFormulario();
        } catch (RuntimeException ex) {
            lbnMsg.setText("Datos inválidos: " + ex.getMessage());
            lbnMsg.setStyle("-fx-text-fill: red; -fx-font-size: 14px;");
        }
    }

    private double leerNumero(TextField campo, boolean admiteVacio) {
        String dato = campo.getText() == null ? "" : campo.getText().trim().replace(',', '.');
        if (dato.isEmpty() && admiteVacio) return 0.0;
        try {
            double valor = Double.parseDouble(dato);
            if (!Double.isFinite(valor) || valor < 0) throw new NumberFormatException();
            return valor;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Revisa el número de " + campo.getPromptText());
        }
    }

    public void clearForm() {
        txtNombreProducto.clear();
        txtTalla.clear();
        cbxTipoProducto.getSelectionModel().clearSelection();
        txtPUnit.clear(); txtPUnitOld.clear();
        txtUtilidad.clear(); txtStock.clear(); txtStockOld.clear();
        cbxMarca.getSelectionModel().clearSelection();
        cbxCategoria.getSelectionModel().clearSelection();
        cbxUnidMedida.getSelectionModel().clearSelection();
        idProductoCE = 0L;
        //limpiarError();
    }

    public void editForm(Producto producto) {
        txtNombreProducto.setText(producto.getNombre());
        txtTalla.setText("Sin especificar".equals(producto.getTalla()) ? "" : producto.getTalla());

        txtPUnit.setText(producto.getPu().toString());
        txtPUnitOld.setText(producto.getPuold().toString());
        txtUtilidad.setText(producto.getUtilidad().toString());
        txtStock.setText(producto.getStock().toString());
        txtStockOld.setText(producto.getStockold().toString());

        cbxTipoProducto.getSelectionModel().select(
                cbxTipoProducto.getItems().stream()
                        .filter(m -> m.getKey().equals(producto.getTipoProducto().name()))
                        .findFirst().orElse(null));

        cbxMarca.getSelectionModel().select(
                cbxMarca.getItems().stream()
                        .filter(m -> Long.parseLong(m.getKey()) == producto.getIdMarca().getIdMarca())
                        .findFirst().orElse(null));
        cbxCategoria.getSelectionModel().select(
                cbxCategoria.getItems().stream()
                        .filter(c -> Long.parseLong(c.getKey()) == producto.getIdCategoria().getIdCategoria())
                        .findFirst().orElse(null));
        cbxUnidMedida.getSelectionModel().select(
                cbxUnidMedida.getItems().stream()
                        .filter(u -> Long.parseLong(u.getKey()) == producto.getIdUnidad().getIdUnidad())
                        .findFirst().orElse(null));
        idProductoCE = producto.getIdProducto();
        //limpiarError();
    }

    private void mostrarErroresValidacion(List<ConstraintViolation<Producto>> violaciones) {
        limpiarError();
        Map<String, Control> campos = new LinkedHashMap<>();
        campos.put("nombre", txtNombreProducto);
        campos.put("talla", txtTalla);
        campos.put("tipoProducto", cbxTipoProducto);
        campos.put("pu", txtPUnit);
        campos.put("puold", txtPUnitOld);
        campos.put("utilidad", txtUtilidad);
        campos.put("stock", txtStock);
        campos.put("stockold", txtStockOld);
        campos.put("idMarca", cbxMarca);
        campos.put("idCategoria", cbxCategoria);
        campos.put("idUnidad", cbxUnidMedida);

        LinkedHashMap<String, String> erroresOrdenados = new LinkedHashMap<>();
        final Control[] primerCtrl = {null};
        for (String campo : campos.keySet()) {
            violaciones.stream()
                    .filter(v -> v.getPropertyPath().toString().equals(campo))
                    .findFirst().ifPresent(v -> {

                        erroresOrdenados.put(campo, v.getMessage());

                        Control c = campos.get(campo);
                        if (c != null && !c.getStyleClass().contains("text-field-error")){
                            //c.getStyleClass().add("text-field-error");
                            if (c != null) ttc.marcarError(c, v.getMessage().trim());
                        }
                        if (primerCtrl[0] == null) primerCtrl[0] = c;
                    });
        }
        if (!erroresOrdenados.isEmpty()) {
            lbnMsg.setText(erroresOrdenados.entrySet().iterator().next().getValue());
            lbnMsg.setStyle("-fx-text-fill: red; -fx-font-size: 16px;");
            if (primerCtrl[0] != null) Platform.runLater(primerCtrl[0]::requestFocus);
        }
    }

    private void procesarFormulario() {
        stage = (Stage) miContenedor.getScene().getWindow();
        lbnMsg.setText("Formulario válido");
        lbnMsg.setStyle("-fx-text-fill: green; -fx-font-size: 16px;");
        limpiarError();
        double w = stage.getWidth() / 1.5, h = stage.getHeight() / 2;
        try {
            boolean duplicado = ps.findAll().stream().anyMatch(p ->
                    (idProductoCE == null || !idProductoCE.equals(p.getIdProducto()))
                    && p.getNombre().equalsIgnoreCase(formulario.getNombre())
                    && p.getTalla().equalsIgnoreCase(formulario.getTalla())
                    && p.getIdMarca().getIdMarca().equals(formulario.getIdMarca().getIdMarca()));
            if (duplicado) {
                throw new IllegalArgumentException("Ya existe el mismo modelo, marca y talla en el inventario.");
            }
            if (idProductoCE > 0L) {
                formulario.setIdProducto(idProductoCE);
                ps.update(idProductoCE, formulario);
                Toast.showToast(stage, "Se actualizó correctamente", 2000, w, h);
            } else {
                ps.save(formulario);
                Toast.showToast(stage, "Se guardó correctamente", 2000, w, h);
            }
            clearForm(); listar();
        } catch (RuntimeException ex) {
            new Alert(Alert.AlertType.ERROR, "Error al guardar producto: " + ex.getMessage()).showAndWait();
        }
    }

    public void limpiarError() {
        List.of(txtNombreProducto,
                        cbxTipoProducto, txtTalla,
                        txtPUnit, txtPUnitOld, txtUtilidad,
                        txtStock, txtStockOld, cbxMarca, cbxCategoria, cbxUnidMedida)
                .forEach(c -> {c.getStyleClass().remove("text-field-error");
                    ttc.limpiarCampo(c);
                });
    }

}
