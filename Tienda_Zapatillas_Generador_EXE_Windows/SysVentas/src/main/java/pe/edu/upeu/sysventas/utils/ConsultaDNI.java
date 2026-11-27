package pe.edu.upeu.sysventas.utils;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import pe.edu.upeu.sysventas.dto.PersonaDto;
import java.io.IOException;

/** Consulta pública opcional: únicamente nombre y apellidos. No incluye dirección.
 *  Un sitio externo puede dejar de responder; en ese caso el ingreso sigue siendo manual.
 */
public class ConsultaDNI {
    public PersonaDto consultarDNI(String dni) {
        if (dni == null || !dni.matches("\\d{8}")) return null;
        String url = "https://eldni.com/pe/buscar-datos-por-dni";
        try {
            Connection.Response inicio = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0")
                    .timeout(7000)
                    .followRedirects(true)
                    .method(Connection.Method.GET).execute();
            String token = inicio.parse().select("input[name=_token]").attr("value");
            if (token.isBlank()) return null;
            Connection.Response resultado = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0")
                    .timeout(7000)
                    .followRedirects(true)
                    .cookies(inicio.cookies())
                    .data("_token", token)
                    .data("dni", dni)
                    .method(Connection.Method.POST)
                    .execute();
            Document pagina = resultado.parse();
            Element fila = pagina.select("table tbody tr").first();
            if (fila == null) return null;
            Elements datos = fila.select("td");
            if (datos.size() < 4) return null;
            String nombre = datos.get(1).text().trim();
            String paterno = datos.get(2).text().trim();
            String materno = datos.get(3).text().trim();
            if (nombre.isBlank() || (paterno.isBlank() && materno.isBlank())) return null;
            return new PersonaDto(dni, nombre, paterno, materno);
        } catch (IOException | RuntimeException ex) {
            return null;  // Un fallo externo no impide el registro manual.
        }
    }
}
