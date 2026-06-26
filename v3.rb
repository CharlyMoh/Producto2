# Componente: Convertidor Numérico Nativo a Letras (Ruby v3)
# Desarrollador: Ing. Carlos Manuel Ojeda Hernández

require 'socket'

# Algoritmo nativo de conversión aritmética en español
def numero_a_letras(num)
  n = num.to_i
  return "cero" if n == 0

  unidades = ["", "uno", "dos", "tres", "cuatro", "cinco", "seis", "siete", "ocho", "nueve"]
  decenas = ["", "diez", "veinte", "treinta", "cuarenta", "cincuenta", "sesenta", "setenta", "ochenta", "noventa"]
  especiales = {
    11 => "once", 12 => "doce", 13 => "trece", 14 => "catorce", 15 => "quince",
    16 => "dieciséis", 17 => "diecisiete", 18 => "dieciocho", 19 => "diecinueve",
    21 => "veintiuno", 22 => "veintidós", 23 => "veintitrés", 24 => "veinticuatro",
    25 => "veinticinco", 26 => "veintiséis", 27 => "veintissiete", 28 => "veintiocho", 29 => "veintinueve"
  }
  centenas = ["", "cien", "doscientos", "trescientos", "cuatrocientos", "quinientos", "seiscientos", "setecientos", "ochocientos", "novecientos"]

  return unidades[n] if n < 10
  return especiales[n] if especiales.key?(n)

  if n < 100
    u = n % 10
    d = n / 10
    return u == 0 ? decenas[d] : "#{decenas[d]} y #{unidades[u]}"
  end

  if n < 1000
    resto = n % 100
    c = n / 100
    if c == 1 && resto > 0
      return "ciento #{numero_a_letras(resto)}"
    end
    return resto == 0 ? centenas[c] : "#{centenas[c]} #{numero_a_letras(resto)}"
  end

  if n < 1000000
    resto = n % 1000
    m = n / 1000
    prefijo_mil = m == 1 ? "mil" : "#{numero_a_letras(m)} mil"
    return resto == 0 ? prefijo_mil : "#{prefijo_mil} #{numero_a_letras(resto)}"
  end

  "Número fuera de rango (Soporta hasta 999,999)"
end

server = TCPServer.new 3000
puts "Servidor Ruby V3 (Conversión Nativa) corriendo en http://localhost:3000/452"

while (session = server.accept)
  begin
    request_line = session.gets
    next unless request_line

    numero_url = request_line.match(/GET\s+\/(\d+)/) ? request_line.match(/GET\s+\/(\d+)/)[1] : "0"
    resultado_letras = numero_a_letras(numero_url)

    session.print "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\n\r\n"
    session.print "Numero solicitado: #{numero_url}\nConvertido a letras (ES): #{resultado_letras}"
  ensure
    session.close
  end
end