package pe.edu.upeu.sysventas.service.impl;

import pe.edu.upeu.sysventas.dto.MenuMenuItenTO;
import pe.edu.upeu.sysventas.service.IMenuMenuItemDao;

import java.util.*;

public class MenuMenuItemDaoImp implements IMenuMenuItemDao {
    @Override
    public List<MenuMenuItenTO> listaAccesos(String perfil, Properties idioma) {
        List<MenuMenuItenTO> lista = new ArrayList<>();
        lista.add(new MenuMenuItenTO("miprincipal", "/view/login.fxml",
                idioma.getProperty("menu.nombre.principal", "Principal"),
                idioma.getProperty("menuitem.nombre.salir", "Cerrar sesión"), "Salir", "C"));
        lista.add(new MenuMenuItenTO("miproducto", "/view/main_producto.fxml",
                idioma.getProperty("menu.nombre.producto", "Productos"),
                idioma.getProperty("menuitem.nombre.producto", "Inventario"), "Gestión de zapatillas", "T"));
        lista.add(new MenuMenuItenTO("micliente", "/view/main_cliente.fxml",
                "Clientes", "Registrar / Consultar", "Gestión de clientes", "T"));
        lista.add(new MenuMenuItenTO("miventa", "/view/main_venta.fxml",
                "Ventas", "Registrar venta", "Ventas", "T"));
        lista.add(new MenuMenuItenTO("mireporte", "/view/main_reporte.fxml",
                "Reportes", "Resumen diario", "Reporte de ventas", "T"));
        lista.add(new MenuMenuItenTO("miclave", "/view/cambiar_clave.fxml",
                "Mi cuenta", "Cambiar contraseña", "Actualizar clave", "T"));
        List<MenuMenuItenTO> accesoReal = new ArrayList<>();
        accesoReal.add(lista.get(0));
        switch (perfil) {
            case "Root", "Administrador" -> {
                accesoReal.add(lista.get(1)); // Productos
                accesoReal.add(lista.get(2)); // Clientes
                accesoReal.add(lista.get(3)); // Venta
                accesoReal.add(lista.get(4)); // Reporte
            }
            case "Reporte" -> accesoReal.add(lista.get(4)); // Solo reporte y su cuenta
            default -> throw new IllegalArgumentException("Perfil sin permisos: " + perfil);
        }
        accesoReal.add(lista.get(5)); // Cada usuario puede cambiar su contraseña
        return accesoReal;

    }

    @Override
    public Map<String, String[]> accesosAutorizados(List<MenuMenuItenTO> accesos) {
        Map<String, String[]> menuConfig = new HashMap<>();
        for (MenuMenuItenTO menu : accesos) {
            menuConfig.put("mi" + menu.getIdNombreObj(),  new String[]{menu.getRutaFile(), menu.getNombreTab(),menu.getTipoTab() });
        }
        return menuConfig;
    }

    @Override
    public int[] contarMenuMunuItem(List<MenuMenuItenTO> data) {
        int menui = 0, menuitem = 0;
        String menuN = "";
        for (MenuMenuItenTO mmiItem : data) {
            if (!mmiItem.getMenunombre().equals(menuN)) {
                menuN = mmiItem.getMenunombre();
                menui++;
            }
            if (!mmiItem.getMenuitemnombre().equals("")) {
                menuitem++;
            }
        }
        return new int[]{menui, menuitem};
    }
}
