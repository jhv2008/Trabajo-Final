package pe.edu.upeu.sysventas.controller;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import pe.edu.upeu.sysventas.model.Venta;
import pe.edu.upeu.sysventas.repository.VentaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

/** Read-only sales report (suitable for the Reporte role). */
public class ReporteController {
    private final VentaRepository repository;
    @FXML private DatePicker fecha;   //fechas del calendario
    //Profesor, para seleccionar las fechas utilizamos un componente de JavaFX llamado DatePicker. Este permite elegir una fecha desde un calendario. Después, al presionar Consultar, el sistema recupera las ventas correspondientes desde nuestra base de datos H2.
    @FXML private Label resumen;
    @FXML private TableView<Venta> tabla;

    public ReporteController(VentaRepository repository) { this.repository = repository; }

    @FXML public void initialize() {
        TableColumn<Venta,String> numero = new TableColumn<>("Número");
        numero.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getSerie() + "-" + c.getValue().getNumDoc()));
        TableColumn<Venta,String> cliente = new TableColumn<>("Cliente");
        cliente.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getDniruc().getNombres()));
        TableColumn<Venta,String> total = new TableColumn<>("Total S/");
        total.setCellValueFactory(c -> new SimpleStringProperty(
                String.format(Locale.ROOT, "%.2f", c.getValue().getPrecioTotal())));
        numero.setPrefWidth(180); cliente.setPrefWidth(300); total.setPrefWidth(140);
        tabla.getColumns().setAll(numero,cliente,total);
        fecha.setValue(LocalDate.now());
        actualizar();
    }
//aqui se va actualizar
    @FXML private void actualizar() {
        if (fecha.getValue() == null) return;
        try {
            List<Venta> ventas = repository.listarPorFecha(fecha.getValue());
            tabla.setItems(FXCollections.observableArrayList(ventas));
            double suma = ventas.stream().mapToDouble(Venta::getPrecioTotal).sum();
            resumen.setText(String.format(Locale.ROOT, "%d venta(s) | Ingresos: S/ %.2f", ventas.size(), suma));
        } catch (RuntimeException ex) {
            new Alert(Alert.AlertType.ERROR, "No se pudo cargar el reporte: " + ex.getMessage()).showAndWait();
        }
    }
}
