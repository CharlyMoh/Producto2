use std::io::{Read, Write};
use std::net::{TcpListener, TcpStream};
use std::time::Duration;

fn handle_client(mut stream: TcpStream) {
    let mut buffer = [0; 1024];
    if stream.read(&mut buffer).is_err() { return; }
    let request_str = String::from_utf8_lossy(&buffer);

    // Extraer el número de la URL (ej: GET /750 HTTP/1.1)
    let first_line = request_str.lines().next().unwrap_or("");
    let parts: Vec<&str> = first_line.split_whitespace().collect();
    let mut numero = "0";
    if parts.len() > 1 && parts[1].len() > 1 {
        numero = &parts[1][1..];
    }

    let soap_envelope = format!(
        "<?xml version=\"1.0\" encoding=\"utf-8\"?>\
        <soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\">\
          <soap:Body>\
            <NumberToWords xmlns=\"http://www.dataaccess.com/webservicesserver/\">\
              <ubiNum>{}</ubiNum>\
            </NumberToWords>\
          </soap:Body>\
        </soap:Envelope>", numero
    );

    // Ejecución síncrona con Agent de ureq y timeout de 4 segundos
    let agent = ureq::AgentBuilder::new().timeout(Duration::from_secs(4)).build();
    let mut xml_body = String::new();
    let mut modo_respaldo = false;

    match agent.post("https://www.dataaccess.com/webservicesserver/NumberConversion.wso")
        .set("Content-Type", "text/xml; charset=utf-8")
        .send_string(&soap_envelope) 
    {
        Ok(response) => {
            xml_body = response.into_string().unwrap_or_default();
        },
        Err(_) => {
            modo_respaldo = true;
            xml_body = format!("<m:NumberToWordsResult>mocked text for {}</m:NumberToWordsResult>", numero);
        }
    }

    // Parseo seguro de etiquetas XML sin dependencias externas usando slices de cadenas
    let mut resultado_texto = "No se pudo mapear la etiqueta XML";
    if let Some(start_idx) = xml_body.find("NumberToWordsResult>") {
        let real_start = start_idx + "NumberToWordsResult>".len();
        if let Some(end_idx) = xml_body[real_start..].find("</") {
            resultado_texto = xml_body[real_start..real_start + end_idx].trim();
        }
    }

    let estado = if modo_respaldo { "MODO RESPALDO (Servidor SOAP caído)" } else { "CONEXIÓN EN VIVO" };
    let respuesta_final = format!(
        "Número solicitado: {}\n[Estado]: {}\nResultado del Servicio SOAP: {}", 
        numero, estado, resultado_texto
    );

    let response = format!(
        "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: {}\r\n\r\n{}",
        respuesta_final.len(), respuesta_final
    );
    let _ = stream.write_all(response.as_bytes());
}

fn main() {
    let listener = TcpListener::bind("127.0.0.1:3000").unwrap();
    println!("Servidor Rust V1 corriendo exitosamente en http://localhost:3000/750");
    for stream in listener.incoming() {
        if let Ok(s) = stream { handle_client(s); }
    }
}