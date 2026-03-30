package examen1;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Predicate;
import javax.swing.JOptionPane;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class Examen1 {
    private static final String INPUT_XML_PATH = "C:\\Users\\sroja\\OneDrive\\Escritorio\\Examen1\\competidores_atletismo.xml";

    public static void main(String[] args) {
        List<Competidor> competidores = Collections.synchronizedList(new ArrayList<>());

        Thread lector = new Thread(() -> {
            try {
                cargarCompetidoresDesdeXML(INPUT_XML_PATH, competidores);
            } catch (Exception e) {
                e.printStackTrace();
            }
        });
        lector.start();

        try {
            lector.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }

        CountDownLatch latch = new CountDownLatch(4);
        ExecutorService ejecutor = Executors.newFixedThreadPool(4);

        ejecutor.submit(() -> {
            generarXML("Archivo1.xml", competidores, c -> "H".equalsIgnoreCase(c.getGenero()));
            latch.countDown();
        });

        ejecutor.submit(() -> {
            generarXML("Archivo2.xml", competidores, c -> "M".equalsIgnoreCase(c.getGenero()));
            latch.countDown();
        });

        ejecutor.submit(() -> {
            generarXML("Archivo3.xml", competidores, c -> "CARTAGO".equalsIgnoreCase(c.getProvincia()));
            latch.countDown();
        });

        ejecutor.submit(() -> {
            generarXML("Archivo4.xml", competidores, c -> !"CARTAGO".equalsIgnoreCase(c.getProvincia()));
            latch.countDown();
        });

        ejecutor.shutdown();

        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        System.out.println("Archivos generados exitosamente.");
        preguntarAbrirArchivo("Archivo1.xml");
    }

    private static void cargarCompetidoresDesdeXML(String rutaXml, List<Competidor> lista) throws Exception {
        DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
        DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
        Document doc = dBuilder.parse(new File(rutaXml));
        doc.getDocumentElement().normalize();

        NodeList nodeList = doc.getElementsByTagName("COMPETIDOR");
        for (int i = 0; i < nodeList.getLength(); i++) {
            Node nodo = nodeList.item(i);
            if (nodo.getNodeType() == Node.ELEMENT_NODE) {
                Element elemento = (Element) nodo;
                String nombre = obtenerTexto(elemento, "NOMBRE");
                String genero = obtenerTexto(elemento, "GENERO");
                String provincia = obtenerTexto(elemento, "PROVINCIA");
                lista.add(new Competidor(nombre, genero, provincia));
            }
        }
    }

    private static String obtenerTexto(Element elemento, String tag) {
        NodeList e = elemento.getElementsByTagName(tag);
        return (e.getLength() > 0) ? e.item(0).getTextContent().trim() : "";
    }

    private static void generarXML(String nombreArchivo, List<Competidor> competidores, Predicate<Competidor> filtro) {
        try {
            DocumentBuilderFactory dbFactory = DocumentBuilderFactory.newInstance();
            DocumentBuilder dBuilder = dbFactory.newDocumentBuilder();
            Document doc = dBuilder.newDocument();

            Element root = doc.createElement("COMPETIDORES");
            doc.appendChild(root);

            for (Competidor c : competidores) {
                if (filtro.test(c)) {
                    Element competidor = doc.createElement("COMPETIDOR");
                    root.appendChild(competidor);

                    Element nombre = doc.createElement("NOMBRE");
                    nombre.setTextContent(c.getNombre());
                    competidor.appendChild(nombre);

                    Element genero = doc.createElement("GENERO");
                    genero.setTextContent(c.getGenero());
                    competidor.appendChild(genero);

                    Element provincia = doc.createElement("PROVINCIA");
                    provincia.setTextContent(c.getProvincia());
                    competidor.appendChild(provincia);
                }
            }

            TransformerFactory transformerFactory = TransformerFactory.newInstance();
            Transformer transformer = transformerFactory.newTransformer();
            DOMSource source = new DOMSource(doc);
            StreamResult result = new StreamResult(new File(nombreArchivo));
            transformer.transform(source, result);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void preguntarAbrirArchivo(String archivo) {
        int opcion = JOptionPane.showConfirmDialog(null, "¿Desea abrir un archivo generado?", "Abrir Archivo", JOptionPane.YES_NO_OPTION);
        if (opcion == JOptionPane.YES_OPTION) {
            try {
                Desktop.getDesktop().open(new File(archivo));
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}

class Competidor {
    private final String nombre;
    private final String genero;
    private final String provincia;

    public Competidor(String nombre, String genero, String provincia) {
        this.nombre = nombre;
        this.genero = genero;
        this.provincia = provincia;
    }

    public String getNombre() { return nombre; }
    public String getGenero() { return genero; }
    public String getProvincia() { return provincia; }
}
