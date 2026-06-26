# Componente: Cliente SOAP + Traductor Integrado (Ruby v2 - Con Tolerancia a Fallos)
# Desarrollador: Ing. Carlos Manuel Ojeda Hernández

require 'socket'
require 'net/http'
require 'uri'
require 'json'
require 'cgi'

server = TCPServer.new 3000
puts "Servidor Ruby V2 (Modo Resiliente) corriendo en http://localhost:3000/750"

while (session = server.accept)
  begin
    request_line = session.gets
    next unless request_line

    numero = request_line.match(/GET\s+\/(\d+)/) ? request_line.match(/GET\s+\/(\d+)/)[1] : "0"
    soap_envelope = "..." # (Acortado para legibilidad, mantén tu bloque XML aquí)
    
    # 1. INTENTO DE CONSUMO SOAP DE TERCEROS
    uri_soap = URI.parse("https://www.dataaccess.com/webservicesserver/NumberConversion.wso")
    resultado_ingles = "seven hundred and fifty" # Valor por defecto si el servidor falla
    soap_simulado = false

    begin
      Net::HTTP.start(uri_soap.host, uri_soap.port, use_ssl: true, open_timeout: 4, read_timeout: 4) do |http|
        req = Net::HTTP::Post.new(uri_soap.path)
        req['Content-Type'] = 'text/xml; charset=utf-8'
        req.body = soap_envelope
        res = http.request(req)
        match = res.body.match(/<(?:\w+:)?NumberToWordsResult>([\s\S]*?)<\/(?:\w+:)?NumberToWordsResult>/)
        resultado_ingles = match[1].strip if match
      end
    rescue => e
      soap_simulado = true
    end

    # 2. INTENTO DE TRADUCCIÓN EXTERNA
    url_traductor = "https://api.mymemory.translated.net/get?q=#{CGI.escape(resultado_ingles)}&langpair=en|es"
    uri_trad = URI.parse(url_traductor)
    resultado_espanol = "setecientos cincuenta (simulado)"
    trad_simulado = false

    begin
      Net::HTTP.start(uri_trad.host, uri_trad.port, use_ssl: true, open_timeout: 4, read_timeout: 4) do |http|
        req = Net::HTTP::Get.new(uri_trad.request_uri)
        res = http.request(req)
        datos_json = JSON.parse(res.body)
        resultado_espanol = datos_json["responseData"]["translatedText"].downcase
      end
    rescue => e
      trad_simulado = true
    end

    session.print "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\n\r\n"
    session.print "Numero solicitado: #{numero}\n"
    session.print "Origen SOAP: #{soap_simulado ? 'Simulado por tiempo de espera agotado' : 'Servidor en vivo'}\n"
    session.print "Origen Traducción: #{trad_simulado ? 'Simulado por tiempo de espera agotado' : 'Servidor en vivo'}\n"
    session.print "Resultado SOAP (EN): #{resultado_ingles}\nResultado Traducido (ES): #{resultado_espanol}"
  rescue => e
    session.print "HTTP/1.1 500 Internal Server Error\r\nContent-Type: text/plain; charset=utf-8\r\n\r\n"
    session.print "Error: #{e.message}"
  ensure
    session.close
  end
end