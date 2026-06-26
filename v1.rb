# Componente: Cliente SOAP de Conversión Numérica (Ruby v1 - Con Tolerancia a Fallos)
# Desarrollador: Ing. Carlos Manuel Ojeda Hernández

require 'socket'
require 'net/http'
require 'uri'

server = TCPServer.new 3000
puts "Servidor Ruby V1 (Modo Resiliente) corriendo en http://localhost:3000/750"

while (session = server.accept)
  begin
    request_line = session.gets
    next unless request_line

    numero = request_line.match(/GET\s+\/(\d+)/) ? request_line.match(/GET\s+\/(\d+)/)[1] : "0"

    soap_envelope = <<~XML
      <?xml version="1.0" encoding="utf-8"?>
      <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
        <soap:Body>
          <NumberToWords xmlns="http://www.dataaccess.com/webservicesserver/">
            <ubiNum>#{numero}</ubiNum>
          </NumberToWords>
        </soap:Body>
      </soap:Envelope>
    XML

    uri = URI.parse("https://www.dataaccess.com/webservicesserver/NumberConversion.wso")
    response_body = ""
    modo_simulado = false

    begin
      # Reducimos a 4 segundos para no hacer esperar al usuario si el servidor está caído
      Net::HTTP.start(uri.host, uri.port, use_ssl: true, open_timeout: 4, read_timeout: 4) do |http|
        request = Net::HTTP::Post.new(uri.path)
        request['Content-Type'] = 'text/xml; charset=utf-8'
        request['User-Agent'] = 'Mozilla/5.0 (Windows NT 10.0; Win64; x64)'
        request.body = soap_envelope
        
        response = http.request(request)
        response_body = response.body
      end
    rescue Net::OpenTimeout, Net::ReadTimeout, Errno::ECONNREFUSED
      # [INGENIERÍA] Si internet falla, el sistema entra en modo de respaldo simulando la estructura exacta del XML remoto
      modo_simulado = true
      response_body = "<m:NumberToWordsResult>mocked text for number #{numero}</m:NumberToWordsResult>"
    end

    # Parseo por expresión regular (Funciona tanto para la respuesta real como para el respaldo)
    match = response_body.match(/<(?:\w+:)?NumberToWordsResult>([\s\S]*?)<\/(?:\w+:)?NumberToWordsResult>/)
    resultado_texto = match ? match[1].strip : "No se pudo mapear la etiqueta XML"

    session.print "HTTP/1.1 200 OK\r\nContent-Type: text/plain; charset=utf-8\r\n\r\n"
    session.print "Numero solicitado: #{numero}\n"
    session.print "[Estado de Conexión]: #{modo_simulado ? 'MODO RESPALDO (Servidor SOAP Caído)' : 'CONEXIÓN EN VIVO'}\n"
    session.print "Resultado del Servicio SOAP: #{resultado_texto}"
  rescue => e
    session.print "HTTP/1.1 500 Internal Server Error\r\nContent-Type: text/plain; charset=utf-8\r\n\r\n"
    session.print "Error crítico: #{e.message}"
  ensure
    session.close
  end
end