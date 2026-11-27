package pe.edu.upeu.sysventas.service;

import pe.edu.upeu.sysventas.model.VentCarrito;

import java.util.List;

public interface IVentaCarritoService extends ICrudGenericoService<VentCarrito, Long>{
    List<VentCarrito> listaCarritoCliente(String dni);
    List<VentCarrito> listaCarritoUsuario(String dni, Long usuarioId);
    void deleteCarAll(String dniruc);
}
