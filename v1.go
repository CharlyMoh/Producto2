package main

import (
	"bytes"
	"fmt"
	"io"
	"net/http"
	"regexp"
	"strings"
	"time"
)

func handlerV1(w http.ResponseWriter, r *http.Request) {
	// Extraer el número directamente de la URL (ej: http://localhost:3000/750 -> "750")
	parts := strings.Split(r.URL.Path, "/")
	numero := "0"
	if len(parts) > 1 && parts[1] != "" {
		numero = parts[1]
	}

	soapEnvelope := fmt.Sprintf(`<?xml version="1.0" encoding="utf-8"?>
<soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
  <soap:Body>
    <NumberToWords xmlns="http://www.dataaccess.com/webservicesserver/">
      <ubiNum>%s</ubiNum>
    </NumberToWords>
  </soap:Body>
</soap:Envelope>`, numero)

	// Configurar cliente con Timeout estricto de 4 segundos para evitar bloqueos
	client := &http.Client{Timeout: 4 * time.Second}
	req, _ := http.NewRequest("POST", "https://www.dataaccess.com/webservicesserver/NumberConversion.wso", bytes.NewBufferString(soapEnvelope))
	req.Header.Set("Content-Type", "text/xml; charset=utf-8")
	req.Header.Set("User-Agent", "Mozilla/5.0 (Go-Client)")

	var xmlBody string
	modoRespaldo := false

	resp, err := client.Do(req)
	if err != nil {
		// [INGENIERÍA] Tolerancia a fallos: Si el servidor remoto falla, simulamos la respuesta XML
		modoRespaldo = true
		xmlBody = fmt.Sprintf("<m:NumberToWordsResult>mocked text for %s</m:NumberToWordsResult>", numero)
	} else {
		defer resp.Body.Close()
		bodyBytes, _ := io.ReadAll(resp.Body)
		xmlBody = string(bodyBytes)
	}

	// Expresión regular tolerante a namespaces para extraer el nodo de texto
	re := regexp.MustCompile(`<(?:\w+:)?NumberToWordsResult>([\s\S]*?)</(?:\w+:)?NumberToWordsResult>`)
	match := re.FindStringSubmatch(xmlBody)

	resultadoTexto := "No se pudo mapear la etiqueta XML"
	if len(match) > 1 {
		resultadoTexto = strings.TrimSpace(match[1])
	}

	w.Header().Set("Content-Type", "text/plain; charset=utf-8")
	fmt.Fprintf(w, "Número solicitado: %s\n", numero)
	if modoRespaldo {
		fmt.Fprintln(w, "[Estado]: MODO RESPALDO (Servidor SOAP remoto no disponible)")
	} else {
		fmt.Fprintln(w, "[Estado]: CONEXIÓN EN VIVO")
	}
	fmt.Fprintf(w, "Resultado del Servicio SOAP: %s", resultadoTexto)
}

func main() {
	http.HandleFunc("/", handlerV1)
	fmt.Println("Servidor Go V1 corriendo en http://localhost:3000/750")
	http.ListenAndServe(":3000", nil)
}