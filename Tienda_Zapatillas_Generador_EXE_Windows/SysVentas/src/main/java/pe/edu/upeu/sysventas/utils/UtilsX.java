package pe.edu.upeu.sysventas.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class UtilsX {

    public URL getFile(String ruta) {
        return this.getClass().getResource("/" + ruta);
    }

    public File getFileExterno(String carpeta, String filex) {
        File newFolder = new File(carpeta);
        String ruta = newFolder.getAbsolutePath();
        Path CAMINO = Paths.get(ruta + "/" + filex);
        return CAMINO.toFile();
    }

    public File getFolderExterno(String carpeta) {
        File newFolder = new File(carpeta);
        String ruta = newFolder.getAbsolutePath();
        Path CAMINO = Paths.get(ruta + "/");
        return CAMINO.toFile();
    }

    public Properties detectLanguage(String idioma) {
        Properties props = new Properties();
        String nombre = "idiomas-" + idioma + ".properties";
        try (java.io.InputStream in = getClass().getResourceAsStream("/language/" + nombre)) {
            if (in != null) {
                props.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
                return props;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        try (java.io.InputStream in = new FileInputStream(getFileExterno("language", nombre))) {
            props.load(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8));
        } catch (IOException e) {
            System.err.println("No se pudo cargar idioma " + idioma + ": " + e.getMessage());
        }
        return props;
    }

    public String readLanguageFile() {
        Properties props = new Properties();
        try (java.io.InputStream in = getClass().getResourceAsStream("/language/SysCenterLife.properties")) {
            if (in != null) {
                props.load(in);
                return props.getProperty("syscenterlife.idioma", "es");
            }
        } catch (IOException ex) {
            System.err.println("No se pudo leer el idioma: " + ex.getMessage());
        }
        return "es";
    }
}
