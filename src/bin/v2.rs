use std::io::{Read, Write};
use std::net::{TcpListener, TcpStream};
use std::time::Duration;

fn handle_client(mut stream: TcpStream) {
    let mut buffer = [0; 1024];
    if stream.read(&mut buffer).is_err() { return; }
    let request_str = String::from_utf8_lossy(&buffer);

    let first_line = request_str.lines().next().unwrap_or("");
    let parts: Vec<&str> = first_line.split_whitespace().collect();
    let mut numero = "0";
    if parts.len() > 1 && parts[1].len() > 1 { numero = &parts[1][1..]; }

    let soap_envelope = format!("<?xml version=\"1.0\" encoding=\"utf-8\"?><soap:Envelope xmlns:soap=\"http://schemas.xmlsoap.org/soap/envelope/\"><soap:Body><NumberToWords xmlns=\"http://www.dataaccess.com/webservicesserver/\"><ubiNum>{}</ubiNum></NumberToWords></soap:Body></soap:Envelope>", numero);
    
    // Agente corregido sintácticamente
    let agent = ureq::AgentBuilder::new().timeout(Duration::from_secs(4)).build();
    let mut resultado_ingles = String::from("seven hundred and fifty");
    let mut soap_simulado = true;

    // 1. PIPELINE: CONSUMO SOAP
    if let Ok(res) = agent.post("https://www.dataaccess.com/webservicesserver/NumberConversion.wso").set("Content-Type", "text/xml; charset=utf-8").send_string(&soap_envelope) {
        if let Ok(body) = res.into_string() {
            if let Some(start_idx) = body.find("NumberToWordsResult>") {
                let real_start = start_idx + "NumberToWordsResult>".len();
                if let Some(end_idx) = body[real_start..].find("</") {
                    resultado_ingles = body[real_start..real_start + end_idx].trim().to_string();
                    soap_simulado = false;
                }
            }
        }
    }

    // 2. PIPELINE: TRADUCCIÓN EXTERNA (Extracción express sobre JSON nativo plano)
    let mut resultado_espanol = String::from("setecientos cincuenta (simulado)");
    let mut trad_simulado = true;
    let url_trad = format!("https://api.mymemory.translated.net/get?q={}&langpair=en|es", resultado_ingles);

    if let Ok(res) = agent.get(&url_trad).set("User-Agent", "Mozilla/5.0").call() {
        if let Ok(body) = res.into_string() {
            if let Some(start_idx) = body.find("\"translatedText\":\"") {
                let real_start = start_idx + "\"translatedText\":\"".len();
                if let Some(end_idx) = body[real_start..].find("\"") {
                    resultado_espanol = body[real_start..real_start + end_idx].to_lowercase();
                    trad_simulado = false;
                }
            }
        }
    }

    let respuesta_final = format!(
        "Número solicitado: {}\nOrigen SOAP: {} | Origen Traducción: {}\nResultado SOAP (EN): {}\nResultado Traducido (ES): {}",
        numero, 
        if soap_simulado { "Simulado" } else { "En vivo" },
        if trad_simulado { "Simulado" } else { "En vivo" },
        resultado_ingles, resultado_espanol
    );

    let response = format!("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: {}\r\n\r\n{}", respuesta_final.len(), respuesta_final);
    let _ = stream.write_all(response.as_bytes());
}

fn main() {
    let listener = TcpListener::bind("127.0.0.1:3000").unwrap();
    println!("Servidor Rust V2 (Traducción) corriendo en http://localhost:3000/750");
    for stream in listener.incoming() { if let Ok(s) = stream { handle_client(s); } }
}