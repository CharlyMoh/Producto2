use std::io::{Read, Write};
use std::net::{TcpListener, TcpStream};

fn numero_a_letras_rust(n: i64) -> String {
    if n == 0 { return "cero".to_string(); }

    let unidades = ["", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve"];
    let decenas = ["", "diez", "veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"];
    let centenas = ["", "cien", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos", "setecientos", "ochocientos", "novecientos"];

    if n < 10 { return unidades[n as usize].to_string(); }

    match n {
        11 => return "once".to_string(), 12 => return "doce".to_string(), 13 => return "trece".to_string(),
        14 => return "catorce".to_string(), 15 => return "quince".to_string(), 16 => return "dieciséis".to_string(),
        17 => return "diecisiete".to_string(), 18 => return "dieciocho".to_string(), 19 => return "diecinueve".to_string(),
        20 => return "veinte".to_string(), 22 => return "veintidós".to_string(), 23 => return "veintitrés".to_string(),
        26 => return "veintiséis".to_string(),
        21..=29 => return format!("veinti{}", unidades[(n % 10) as usize]),
        _ => {}
    }

    if n < 100 {
        let u = n % 10;
        let d = n / 10;
        return if u == 0 { decenas[d as usize].to_string() } else { format!("{} y {}", decenas[d as usize], unidades[u as usize]) };
    }

    if n < 1000 {
        let resto = n % 100;
        let c = n / 100;
        if c == 1 && resto > 0 { return format!("ciento {}", numero_a_letras_rust(resto)); }
        return if resto == 0 { centenas[c as usize].to_string() } else { format!("{} {}", centenas[c as usize], numero_a_letras_rust(resto)) };
    }

    if n < 1000000 {
        let resto = n % 1000;
        let m = n / 1000;
        let prefijo_mil = if m == 1 { "mil".to_string() } else { format!("{} mil", numero_a_letras_rust(m)) };
        return if resto == 0 { prefijo_mil } else { format!("{} {}", prefijo_mil, numero_a_letras_rust(resto)) };
    }

    "Número fuera de rango".to_string()
}

fn handle_client(mut stream: TcpStream) {
    let mut buffer = [0; 1024];
    if stream.read(&mut buffer).is_err() { return; }
    let request_str = String::from_utf8_lossy(&buffer);

    let first_line = request_str.lines().next().unwrap_or("");
    let parts: Vec<&str> = first_line.split_whitespace().collect();
    let mut numero_str = "0";
    if parts.len() > 1 && parts[1].len() > 1 { numero_str = &parts[1][1..]; }

    let resultado_letras = match numero_str.parse::<i64>() {
        Ok(num) if num >= 0 => numero_a_letras_rust(num),
        _ => "Error: Proporcione un número entero positivo válido.".to_string()
    };

    let respuesta_final = format!("Número solicitado: {}\nConvertido a letras (ES): {}", numero_str, resultado_letras);
    let response = format!("HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: {}\r\n\r\n{}", respuesta_final.len(), respuesta_final);
    let _ = stream.write_all(response.as_bytes());
}

fn main() {
    let listener = TcpListener::bind("127.0.0.1:3000").unwrap();
    println!("Servidor Rust V3 (Conversión Nativa) corriendo en http://localhost:3000/452");
    for stream in listener.incoming() { if let Ok(s) = stream { handle_client(s); } }
}