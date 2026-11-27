package pe.edu.upeu.sysventas.service.impl;

import pe.edu.upeu.sysventas.model.Usuario;
import pe.edu.upeu.sysventas.repository.ICrudGenericoRepository;
import pe.edu.upeu.sysventas.repository.UsuarioRepository;
import pe.edu.upeu.sysventas.service.IUsuarioService;

import java.util.Optional;

public class UsuarioServiceImp extends CrudGenericoServiceImp<Usuario,Long> implements IUsuarioService {
    private final UsuarioRepository repo;
    public UsuarioServiceImp(UsuarioRepository repo) {
        this.repo = repo;
    }
    @Override
    protected ICrudGenericoRepository<Usuario, Long> getRepo() {
        return repo;
    }

    @Override
    public boolean cambiarClave(Long usuarioId, String actual, String nueva) {
        if (nueva == null || nueva.length() < 10 || nueva.length() > 128)
            throw new IllegalArgumentException("La nueva contraseña debe tener entre 10 y 128 caracteres.");
        if (nueva.equals(actual)) throw new IllegalArgumentException("La nueva contraseña debe ser diferente.");
        return repo.cambiarClave(usuarioId, actual, nueva);
    }

    @Override
    public Optional<Usuario> loginUsuario(String usuario, String clave) {
        return repo.findByUsuarioAndClave(usuario, clave);
    }


}
