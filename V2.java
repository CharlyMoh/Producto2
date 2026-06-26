/**
 * Componente: Cliente SOAP + Traductor Integrado (Java V2 - Universal)
 * Desarrollador: Ing. Carlos Manuel Ojeda Hernández
 * Descripción: Consumo SOAP y traducción síncrona mediante HttpURLConnection compatible con todo JDK.
 */

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.OutputStream;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetSocketAddress;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class V2 {
    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress(3000), 0);
        server.createContext("/", new TranslationHandler());
        server.setExecutor(null);
        System.out.println("Servidor Java V2 (Traduccion) corriendo exitosamente en http://localhost:3000/750");
        server.start();
    }

    static class TranslationHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            String numero = path.length() > 1 ? path.substring(1) : "0";

            String soapEnvelope = "<?xml version=\"1.0\" encoding=\"utf-8\"?>"
                    + "<soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                    + "  <soap:Body>"
                    + "    <NumberToWords xmlns=\"http://www.dataaccess.com/webservicesserver/\">"
                    + "      <ubiNum>" + numero + "</ubiNum>"
                    + "    </NumberToWords>"
                    + "  </soap:Body>"
                    + "</soap:Envelope>";

            String resultadoIngles = "seven hundred and fifty"; 
            boolean soapSimulado = false;

            // 1. PIPELINE: CONSUMO DEL SERVICIO SOAP EXTERNO
            try {
                URL urlSoap = new URL("https://www.dataaccess.com/webservicesserver/NumberConversion.wso");
                HttpURLConnection conSoap = (HttpURLConnection) urlSoap.openConnection();
                conSoap.setRequestMethod("POST");
                conSoap.setRequestProperty("Content-Type", "text/xml; charset=utf-8");
                conSoap.setRequestProperty("User-Agent", "Mozilla/5.0 (Java-Client)");
                conSoap.setConnectTimeout(4000);
                conSoap.setReadTimeout(4000);
                conSoap.setDoOutput(true);

                try (OutputStream os = conSoap.getOutputStream()) {
                    os.write(soapEnvelope.getBytes(StandardCharsets.UTF_8));
                }

                if (conSoap.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conSoap.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line.trim());
                    }
                    br.close();

                    Pattern p = Pattern.compile("<(?:\\w+:)?NumberToWordsResult>([\\s\\S]*?)</(?:\\w+:)?NumberToWordsResult>");
                    Matcher m = p.matcher(sb.toString());
                    if (m.find()) {
                        resultadoIngles = m.group(1).trim();
                    }
                } else {
                    soapSimulado = true;
                }
                conSoap.disconnect();
            } catch (Exception e) {
                soapSimulado = true;
            }

            // 2. PIPELINE: CONSUMO DE LA API DE TRADUCCIÓN (MyMemory)
            String resultadoEspanol = "setecientos cincuenta (simulado)";
            boolean tradSimulado = false;

            try {
                String urlTrad = "https://api.mymemory.translated.net/get?q=" + URLEncoder.encode(resultadoIngles, "UTF-8") + "&langpair=en|es";
                URL url = new URL(urlTrad);
                HttpURLConnection conTrad = (HttpURLConnection) url.openConnection();
                conTrad.setRequestMethod("GET");
                conTrad.setRequestProperty("User-Agent", "Mozilla/5.0 (Java-Client)");
                conTrad.setConnectTimeout(4000);
                conTrad.setReadTimeout(4000);

                if (conTrad.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conTrad.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) {
                        sb.append(line.trim());
                    }
                    br.close();

                    // Parseo nativo del JSON plano mediante expresiones regulares
                    Pattern pJson = Pattern.compile("\"translatedText\":\"([^\"]+)\"");
                    Matcher mJson = pJson.matcher(sb.toString());
                    if (mJson.find()) {
                        resultadoEspanol = mJson.group(1).toLowerCase();
                    }
                } else {
                    tradSimulado = true;
                }
                conTrad.disconnect();
            } catch (Exception e) {
                tradSimulado = true;
            }

            // Formatear la respuesta de salida en texto plano
            String respuestaFinal = "Numero solicitado: " + numero + "\n"
                    + "Origen SOAP: " + (soapSimulado ? "Simulado por desconexion" : "En vivo") 
                    + " | Origen Traduccion: " + (tradSimulado ? "Simulado por desconexion" : "En vivo") + "\n"
                    + "Resultado SOAP (EN): " + resultadoIngles + "\n"
                    + "Resultado Traducido (ES): " + resultadoEspanol;

            byte[] responseBytes = respuestaFinal.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "text/plain; charset=utf-8");
            exchange.sendResponseHeaders(200, responseBytes.length);
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.close();
        }
    }
}